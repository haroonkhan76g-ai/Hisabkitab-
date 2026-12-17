package com.hisabkitab.app.repositories

import com.hisabkitab.app.models.DashboardCardType
import com.hisabkitab.app.models.DashboardCustomizationSnapshot
import com.hisabkitab.app.models.DashboardLayoutConfig
import com.hisabkitab.app.models.DashboardLayoutDefaults
import com.hisabkitab.app.models.DashboardLayoutResult
import com.hisabkitab.app.models.DashboardQuickActionType
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.settings.DashboardCustomizationSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

class DashboardCustomizationRepository(
    private val store: DashboardCustomizationSource,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val idGenerator: () -> String = { "layout_${UUID.randomUUID().toString().take(8)}" }
) {
    private val operationMutex = Mutex()

    val snapshot: Flow<DashboardCustomizationSnapshot> = store.snapshot

    val activeLayout: Flow<DashboardLayoutConfig> = store.snapshot.map { it.activeLayout }

    val preferredLanguage: Flow<ReportLanguage> = store.snapshot.map { it.preferredLanguage }

    suspend fun getSnapshot(): DashboardCustomizationSnapshot = store.readSnapshot()

    suspend fun createLayout(
        name: String,
        sourceLayoutId: String? = null,
        activateAfterCreate: Boolean = true
    ): DashboardLayoutResult = operationMutex.withLock {
        val cleanName = name.trim()
        val validationError = validateLayoutName(cleanName)
        if (validationError != null) return@withLock DashboardLayoutResult.ValidationError(validationError)

        val current = store.readSnapshot()
        if (current.layouts.size >= DashboardLayoutDefaults.MAX_SAVED_LAYOUTS) {
            return@withLock DashboardLayoutResult.ValidationError(
                "You can save up to ${DashboardLayoutDefaults.MAX_SAVED_LAYOUTS} dashboard layouts."
            )
        }
        if (current.layouts.any { it.name.equals(cleanName, ignoreCase = true) }) {
            return@withLock DashboardLayoutResult.ValidationError(
                "A dashboard layout with this name already exists."
            )
        }

        val now = clock()
        val source = sourceLayoutId?.let { srcId ->
            current.layouts.firstOrNull { it.id == srcId }
        }
        val newId = generateUniqueLayoutId(current.layouts)
        val created = if (source != null) {
            source.copy(
                id = newId,
                name = cleanName,
                isDefault = false,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        } else {
            DashboardLayoutDefaults.createDefaultLayout(
                id = newId,
                name = cleanName,
                isDefault = false,
                nowMillis = now
            )
        }

        val updatedSnapshot = store.mutateSnapshot { snap ->
            snap.copy(
                activeLayoutId = if (activateAfterCreate) created.id else snap.activeLayoutId,
                layouts = snap.layouts + created
            )
        }
        val saved = updatedSnapshot.layouts.firstOrNull { it.id == created.id } ?: created
        DashboardLayoutResult.Success(saved, "Dashboard layout created.")
    }

    suspend fun duplicateLayout(
        layoutId: String,
        customName: String? = null,
        activateDuplicate: Boolean = true
    ): DashboardLayoutResult = operationMutex.withLock {
        val current = store.readSnapshot()
        val source = current.layouts.firstOrNull { it.id == layoutId }
            ?: return@withLock DashboardLayoutResult.NotFound

        if (current.layouts.size >= DashboardLayoutDefaults.MAX_SAVED_LAYOUTS) {
            return@withLock DashboardLayoutResult.ValidationError(
                "You can save up to ${DashboardLayoutDefaults.MAX_SAVED_LAYOUTS} dashboard layouts."
            )
        }

        val candidateName = customName?.trim()?.takeIf { it.isNotEmpty() }
            ?: suggestCopyName(source.name, current.layouts)
        val validationError = validateLayoutName(candidateName)
        if (validationError != null) return@withLock DashboardLayoutResult.ValidationError(validationError)
        if (current.layouts.any { it.name.equals(candidateName, ignoreCase = true) }) {
            return@withLock DashboardLayoutResult.ValidationError(
                "A dashboard layout with this name already exists."
            )
        }

        val now = clock()
        val newId = generateUniqueLayoutId(current.layouts)
        val duplicated = source.copy(
            id = newId,
            name = candidateName,
            isDefault = false,
            createdAtMillis = now,
            updatedAtMillis = now
        )

        val updated = store.mutateSnapshot { snap ->
            snap.copy(
                activeLayoutId = if (activateDuplicate) duplicated.id else snap.activeLayoutId,
                layouts = snap.layouts + duplicated
            )
        }
        val saved = updated.layouts.firstOrNull { it.id == duplicated.id } ?: duplicated
        DashboardLayoutResult.Success(saved, "Dashboard layout duplicated.")
    }

    suspend fun renameLayout(
        layoutId: String,
        newName: String
    ): DashboardLayoutResult = operationMutex.withLock {
        val cleanName = newName.trim()
        val validationError = validateLayoutName(cleanName)
        if (validationError != null) return@withLock DashboardLayoutResult.ValidationError(validationError)

        val current = store.readSnapshot()
        current.layouts.firstOrNull { it.id == layoutId }
            ?: return@withLock DashboardLayoutResult.NotFound

        if (current.layouts.any { it.id != layoutId && it.name.equals(cleanName, ignoreCase = true) }) {
            return@withLock DashboardLayoutResult.ValidationError(
                "Another dashboard layout already uses that name."
            )
        }

        val now = clock()
        val updated = store.mutateSnapshot { snap ->
            snap.copy(
                layouts = snap.layouts.map { layout ->
                    if (layout.id == layoutId) {
                        layout.copy(name = cleanName, updatedAtMillis = now)
                    } else {
                        layout
                    }
                }
            )
        }
        val renamed = updated.layouts.firstOrNull { it.id == layoutId } ?: return@withLock DashboardLayoutResult.NotFound
        DashboardLayoutResult.Success(renamed, "Layout renamed.")
    }

    suspend fun deleteLayout(layoutId: String): DashboardLayoutResult = operationMutex.withLock {
        val current = store.readSnapshot()
        val target = current.layouts.firstOrNull { it.id == layoutId }
            ?: return@withLock DashboardLayoutResult.NotFound

        if (current.layouts.size <= 1) {
            return@withLock DashboardLayoutResult.ValidationError(
                "At least one dashboard layout must remain saved."
            )
        }

        val now = clock()
        val remaining = current.layouts.filterNot { it.id == layoutId }
        val normalizedRemaining = if (target.isDefault || remaining.none { it.isDefault }) {
            remaining.mapIndexed { idx, layout ->
                if (idx == 0) layout.copy(isDefault = true, updatedAtMillis = now) else layout.copy(isDefault = false)
            }
        } else {
            remaining
        }
        val nextActiveId = if (current.activeLayoutId == layoutId) {
            normalizedRemaining.firstOrNull { it.isDefault }?.id ?: normalizedRemaining.first().id
        } else {
            current.activeLayoutId
        }

        store.mutateSnapshot { snap ->
            snap.copy(
                activeLayoutId = nextActiveId,
                layouts = normalizedRemaining
            )
        }
        DashboardLayoutResult.Success(target, "Layout deleted.")
    }

    suspend fun switchActiveLayout(layoutId: String): DashboardLayoutResult = operationMutex.withLock {
        val current = store.readSnapshot()
        val target = current.layouts.firstOrNull { it.id == layoutId }
            ?: return@withLock DashboardLayoutResult.NotFound

        store.mutateSnapshot { snap ->
            snap.copy(activeLayoutId = layoutId)
        }
        DashboardLayoutResult.Success(target, "Active layout switched.")
    }

    suspend fun setDefaultLayout(layoutId: String): DashboardLayoutResult = operationMutex.withLock {
        val current = store.readSnapshot()
        current.layouts.firstOrNull { it.id == layoutId }
            ?: return@withLock DashboardLayoutResult.NotFound

        val now = clock()
        val updated = store.mutateSnapshot { snap ->
            snap.copy(
                layouts = snap.layouts.map { layout ->
                    val shouldBeDefault = layout.id == layoutId
                    if (layout.isDefault != shouldBeDefault) {
                        layout.copy(isDefault = shouldBeDefault, updatedAtMillis = now)
                    } else {
                        layout
                    }
                }
            )
        }
        val updatedTarget = updated.layouts.firstOrNull { it.id == layoutId }
            ?: return@withLock DashboardLayoutResult.NotFound
        DashboardLayoutResult.Success(updatedTarget, "Default layout updated.")
    }

    suspend fun resetLayout(layoutId: String): DashboardLayoutResult = operationMutex.withLock {
        val current = store.readSnapshot()
        current.layouts.firstOrNull { it.id == layoutId }
            ?: return@withLock DashboardLayoutResult.NotFound

        val now = clock()
        val updated = store.mutateSnapshot { snap ->
            snap.copy(
                layouts = snap.layouts.map { layout ->
                    if (layout.id == layoutId) {
                        layout.copy(
                            cardOrder = DashboardLayoutDefaults.defaultCardOrder,
                            hiddenCards = DashboardLayoutDefaults.defaultHiddenCards,
                            quickActionOrder = DashboardLayoutDefaults.defaultQuickActionOrder,
                            hiddenQuickActions = DashboardLayoutDefaults.defaultHiddenQuickActions,
                            updatedAtMillis = now
                        )
                    } else {
                        layout
                    }
                }
            )
        }
        val resetTarget = updated.layouts.firstOrNull { it.id == layoutId }
            ?: return@withLock DashboardLayoutResult.NotFound
        DashboardLayoutResult.Success(resetTarget, "Layout restored to default configuration.")
    }

    suspend fun setCardVisibility(
        layoutId: String,
        card: DashboardCardType,
        visible: Boolean
    ): DashboardLayoutResult = operationMutex.withLock {
        val current = store.readSnapshot()
        val target = current.layouts.firstOrNull { it.id == layoutId }
            ?: return@withLock DashboardLayoutResult.NotFound

        if (!visible && target.visibleCardsInOrder.size <= 1 && card in target.visibleCardsInOrder) {
            return@withLock DashboardLayoutResult.ValidationError(
                "Keep at least one card visible on the dashboard."
            )
        }

        val now = clock()
        val updated = store.mutateSnapshot { snap ->
            snap.copy(
                layouts = snap.layouts.map { layout ->
                    if (layout.id == layoutId) {
                        val nextHidden = if (visible) {
                            layout.hiddenCards - card
                        } else {
                            layout.hiddenCards + card
                        }
                        layout.copy(hiddenCards = nextHidden, updatedAtMillis = now)
                    } else {
                        layout
                    }
                }
            )
        }
        val saved = updated.layouts.firstOrNull { it.id == layoutId } ?: return@withLock DashboardLayoutResult.NotFound
        DashboardLayoutResult.Success(saved, "Card visibility updated.")
    }

    suspend fun updateCardOrder(
        layoutId: String,
        orderedCards: List<DashboardCardType>
    ): DashboardLayoutResult = operationMutex.withLock {
        val current = store.readSnapshot()
        current.layouts.firstOrNull { it.id == layoutId }
            ?: return@withLock DashboardLayoutResult.NotFound

        val sanitizedOrder = DashboardLayoutDefaults.sanitizeCardOrder(orderedCards)
        val now = clock()
        val updated = store.mutateSnapshot { snap ->
            snap.copy(
                layouts = snap.layouts.map { layout ->
                    if (layout.id == layoutId) {
                        layout.copy(cardOrder = sanitizedOrder, updatedAtMillis = now)
                    } else {
                        layout
                    }
                }
            )
        }
        val saved = updated.layouts.firstOrNull { it.id == layoutId } ?: return@withLock DashboardLayoutResult.NotFound
        DashboardLayoutResult.Success(saved, "Card order saved.")
    }

    suspend fun reorderVisibleCardsOnHome(
        layoutId: String,
        reorderedVisibleCards: List<DashboardCardType>
    ): DashboardLayoutResult = operationMutex.withLock {
        val current = store.readSnapshot()
        val existing = current.layouts.firstOrNull { it.id == layoutId }
            ?: return@withLock DashboardLayoutResult.NotFound

        val cleanVisible = reorderedVisibleCards.distinct().filter { it !in existing.hiddenCards }
        val remainingHidden = existing.cardOrder.filter { it !in cleanVisible }
        val combinedOrder = DashboardLayoutDefaults.sanitizeCardOrder(cleanVisible + remainingHidden)

        val now = clock()
        val updated = store.mutateSnapshot { snap ->
            snap.copy(
                layouts = snap.layouts.map { layout ->
                    if (layout.id == layoutId) {
                        layout.copy(cardOrder = combinedOrder, updatedAtMillis = now)
                    } else {
                        layout
                    }
                }
            )
        }
        val saved = updated.layouts.firstOrNull { it.id == layoutId } ?: return@withLock DashboardLayoutResult.NotFound
        DashboardLayoutResult.Success(saved, "Dashboard arrangement saved.")
    }

    suspend fun setQuickActionVisibility(
        layoutId: String,
        action: DashboardQuickActionType,
        visible: Boolean
    ): DashboardLayoutResult = operationMutex.withLock {
        val current = store.readSnapshot()
        val existing = current.layouts.firstOrNull { it.id == layoutId }
            ?: return@withLock DashboardLayoutResult.NotFound

        if (!visible && existing.visibleQuickActionsInOrder.size <= 1 && action in existing.visibleQuickActionsInOrder) {
            return@withLock DashboardLayoutResult.ValidationError(
                "Keep at least one quick action visible."
            )
        }

        val now = clock()
        val updated = store.mutateSnapshot { snap ->
            snap.copy(
                layouts = snap.layouts.map { layout ->
                    if (layout.id == layoutId) {
                        val nextHidden = if (visible) {
                            layout.hiddenQuickActions - action
                        } else {
                            layout.hiddenQuickActions + action
                        }
                        layout.copy(hiddenQuickActions = nextHidden, updatedAtMillis = now)
                    } else {
                        layout
                    }
                }
            )
        }
        val saved = updated.layouts.firstOrNull { it.id == layoutId } ?: return@withLock DashboardLayoutResult.NotFound
        DashboardLayoutResult.Success(saved, "Quick actions updated.")
    }

    suspend fun updateQuickActionOrder(
        layoutId: String,
        orderedActions: List<DashboardQuickActionType>
    ): DashboardLayoutResult = operationMutex.withLock {
        val current = store.readSnapshot()
        current.layouts.firstOrNull { it.id == layoutId }
            ?: return@withLock DashboardLayoutResult.NotFound

        val sanitizedOrder = DashboardLayoutDefaults.sanitizeQuickActionOrder(orderedActions)
        val now = clock()
        val updated = store.mutateSnapshot { snap ->
            snap.copy(
                layouts = snap.layouts.map { layout ->
                    if (layout.id == layoutId) {
                        layout.copy(quickActionOrder = sanitizedOrder, updatedAtMillis = now)
                    } else {
                        layout
                    }
                }
            )
        }
        val saved = updated.layouts.firstOrNull { it.id == layoutId } ?: return@withLock DashboardLayoutResult.NotFound
        DashboardLayoutResult.Success(saved, "Quick action order saved.")
    }

    suspend fun setLanguage(language: ReportLanguage) {
        operationMutex.withLock {
            store.mutateSnapshot { snap ->
                snap.copy(preferredLanguage = language)
            }
        }
    }

    suspend fun toggleLanguage(): ReportLanguage = operationMutex.withLock {
        var nextLang = ReportLanguage.ENGLISH
        store.mutateSnapshot { snap ->
            nextLang = if (snap.preferredLanguage == ReportLanguage.ENGLISH) {
                ReportLanguage.URDU
            } else {
                ReportLanguage.ENGLISH
            }
            snap.copy(preferredLanguage = nextLang)
        }
        nextLang
    }

    private fun validateLayoutName(name: String): String? {
        if (name.isEmpty()) return "Layout name cannot be empty."
        if (name.length > DashboardLayoutDefaults.MAX_LAYOUT_NAME_LENGTH) {
            return "Layout name must be ${DashboardLayoutDefaults.MAX_LAYOUT_NAME_LENGTH} characters or fewer."
        }
        return null
    }

    private fun generateUniqueLayoutId(existing: List<DashboardLayoutConfig>): String {
        val existingIds = existing.map { it.id }.toSet()
        var candidate = idGenerator()
        var guard = 0
        while (candidate in existingIds || candidate.isBlank()) {
            guard++
            candidate = "layout_${clock()}_$guard"
        }
        return candidate
    }

    private fun suggestCopyName(baseName: String, existing: List<DashboardLayoutConfig>): String {
        val existingNames = existing.map { it.name.lowercase() }.toSet()
        val rawFirst = "$baseName Copy".take(DashboardLayoutDefaults.MAX_LAYOUT_NAME_LENGTH).trim()
        if (rawFirst.lowercase() !in existingNames) return rawFirst

        for (i in 2..99) {
            val suffix = " ($i)"
            val candidate = (baseName.take(DashboardLayoutDefaults.MAX_LAYOUT_NAME_LENGTH - suffix.length).trim() + suffix)
            if (candidate.lowercase() !in existingNames) return candidate
        }
        return "Layout ${existing.size + 1}"
    }
}
