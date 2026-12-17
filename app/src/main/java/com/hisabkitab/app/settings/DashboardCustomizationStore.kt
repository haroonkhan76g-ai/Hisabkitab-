package com.hisabkitab.app.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hisabkitab.app.models.DashboardCardType
import com.hisabkitab.app.models.DashboardCustomizationSnapshot
import com.hisabkitab.app.models.DashboardLayoutConfig
import com.hisabkitab.app.models.DashboardLayoutDefaults
import com.hisabkitab.app.models.DashboardQuickActionType
import com.hisabkitab.app.models.ReportLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

interface DashboardCustomizationSource {
    val snapshot: Flow<DashboardCustomizationSnapshot>
    suspend fun readSnapshot(): DashboardCustomizationSnapshot
    suspend fun mutateSnapshot(
        transform: (DashboardCustomizationSnapshot) -> DashboardCustomizationSnapshot
    ): DashboardCustomizationSnapshot
}

private val Context.dashboardLayoutsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "hisabkitab_dashboard_layouts"
)

class DataStoreDashboardCustomizationStore(
    private val context: Context
) : DashboardCustomizationSource {

    private object Keys {
        val CONFIG_JSON = stringPreferencesKey("dashboard_layout_config_json")
        val PREFERRED_LANGUAGE = stringPreferencesKey("dashboard_preferred_language")
    }

    private val mutex = Mutex()

    override val snapshot: Flow<DashboardCustomizationSnapshot> = context.dashboardLayoutsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            decodePreferences(prefs)
        }

    override suspend fun readSnapshot(): DashboardCustomizationSnapshot = mutex.withLock {
        decodePreferences(context.dashboardLayoutsDataStore.data.first())
    }

    override suspend fun mutateSnapshot(
        transform: (DashboardCustomizationSnapshot) -> DashboardCustomizationSnapshot
    ): DashboardCustomizationSnapshot = mutex.withLock {
        var result = DashboardLayoutDefaults.createDefaultSnapshot()
        context.dashboardLayoutsDataStore.edit { prefs ->
            val current = decodePreferences(prefs)
            val updated = DashboardLayoutDefaults.sanitizeSnapshot(transform(current))
            prefs[Keys.CONFIG_JSON] = DashboardCustomizationSerializer.encode(updated)
            prefs[Keys.PREFERRED_LANGUAGE] = updated.preferredLanguage.name
            result = updated
        }
        result
    }

    private fun decodePreferences(prefs: Preferences): DashboardCustomizationSnapshot {
        val lang = runCatching {
            val raw = prefs[Keys.PREFERRED_LANGUAGE]
            if (raw.isNullOrBlank()) ReportLanguage.ENGLISH else ReportLanguage.valueOf(raw)
        }.getOrDefault(ReportLanguage.ENGLISH)

        val jsonRaw = prefs[Keys.CONFIG_JSON]
        val decoded = DashboardCustomizationSerializer.decodeOrNull(jsonRaw)
            ?: DashboardLayoutDefaults.createDefaultSnapshot()

        val merged = if (prefs.contains(Keys.PREFERRED_LANGUAGE)) {
            decoded.copy(preferredLanguage = lang)
        } else {
            decoded
        }
        return DashboardLayoutDefaults.sanitizeSnapshot(merged)
    }
}

class InMemoryDashboardCustomizationStore(
    initialSnapshot: DashboardCustomizationSnapshot = DashboardLayoutDefaults.createDefaultSnapshot()
) : DashboardCustomizationSource {
    private val mutex = Mutex()
    private val state = MutableStateFlow(DashboardLayoutDefaults.sanitizeSnapshot(initialSnapshot))

    override val snapshot: Flow<DashboardCustomizationSnapshot> = state.asStateFlow()

    override suspend fun readSnapshot(): DashboardCustomizationSnapshot = mutex.withLock {
        state.value
    }

    override suspend fun mutateSnapshot(
        transform: (DashboardCustomizationSnapshot) -> DashboardCustomizationSnapshot
    ): DashboardCustomizationSnapshot = mutex.withLock {
        val next = DashboardLayoutDefaults.sanitizeSnapshot(transform(state.value))
        state.value = next
        next
    }
}

object DashboardCustomizationSerializer {
    private const val SCHEMA_VERSION = 1

    fun encode(snapshot: DashboardCustomizationSnapshot): String {
        val root = JSONObject().apply {
            put("schemaVersion", SCHEMA_VERSION)
            put("activeLayoutId", snapshot.activeLayoutId)
            put("preferredLanguage", snapshot.preferredLanguage.name)
            put("layouts", JSONArray().apply {
                snapshot.layouts.forEach { layout ->
                    put(
                        JSONObject().apply {
                            put("id", layout.id)
                            put("name", layout.name)
                            put("cardOrder", JSONArray().apply {
                                layout.cardOrder.forEach { put(it.storageKey) }
                            })
                            put("hiddenCards", JSONArray().apply {
                                layout.hiddenCards.forEach { put(it.storageKey) }
                            })
                            put("quickActionOrder", JSONArray().apply {
                                layout.quickActionOrder.forEach { put(it.storageKey) }
                            })
                            put("hiddenQuickActions", JSONArray().apply {
                                layout.hiddenQuickActions.forEach { put(it.storageKey) }
                            })
                            put("isDefault", layout.isDefault)
                            put("createdAtMillis", layout.createdAtMillis)
                            put("updatedAtMillis", layout.updatedAtMillis)
                        }
                    )
                }
            })
        }
        return root.toString()
    }

    fun decodeOrNull(rawJson: String?): DashboardCustomizationSnapshot? {
        if (rawJson.isNullOrBlank()) return null
        return runCatching {
            val root = JSONObject(rawJson)
            val layoutsArray = root.optJSONArray("layouts") ?: return null
            if (layoutsArray.length() == 0) return null

            val language = runCatching {
                ReportLanguage.valueOf(root.optString("preferredLanguage", ReportLanguage.ENGLISH.name))
            }.getOrDefault(ReportLanguage.ENGLISH)

            val parsedLayouts = buildList {
                for (i in 0 until layoutsArray.length()) {
                    val obj = layoutsArray.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").trim()
                    val name = obj.optString("name", "").trim()
                    if (id.isEmpty() || name.isEmpty()) continue

                    val cardOrderArr = obj.optJSONArray("cardOrder")
                    val parsedCards = buildList {
                        if (cardOrderArr != null) {
                            for (j in 0 until cardOrderArr.length()) {
                                DashboardCardType.fromStorageKey(cardOrderArr.optString(j))?.let { add(it) }
                            }
                        }
                    }

                    val hiddenCardsArr = obj.optJSONArray("hiddenCards")
                    val parsedHiddenCards = buildSet {
                        if (hiddenCardsArr != null) {
                            for (j in 0 until hiddenCardsArr.length()) {
                                DashboardCardType.fromStorageKey(hiddenCardsArr.optString(j))?.let { add(it) }
                            }
                        }
                    }

                    val actionOrderArr = obj.optJSONArray("quickActionOrder")
                    val parsedActions = buildList {
                        if (actionOrderArr != null) {
                            for (j in 0 until actionOrderArr.length()) {
                                DashboardQuickActionType.fromStorageKey(actionOrderArr.optString(j))?.let { add(it) }
                            }
                        }
                    }

                    val hiddenActionsArr = obj.optJSONArray("hiddenQuickActions")
                    val parsedHiddenActions = buildSet {
                        if (hiddenActionsArr != null) {
                            for (j in 0 until hiddenActionsArr.length()) {
                                DashboardQuickActionType.fromStorageKey(hiddenActionsArr.optString(j))?.let { add(it) }
                            }
                        }
                    }

                    add(
                        DashboardLayoutConfig(
                            id = id,
                            name = name,
                            cardOrder = DashboardLayoutDefaults.sanitizeCardOrder(parsedCards),
                            hiddenCards = parsedHiddenCards,
                            quickActionOrder = DashboardLayoutDefaults.sanitizeQuickActionOrder(parsedActions),
                            hiddenQuickActions = parsedHiddenActions,
                            isDefault = obj.optBoolean("isDefault", false),
                            createdAtMillis = obj.optLong("createdAtMillis", 0L),
                            updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
                        )
                    )
                }
            }

            if (parsedLayouts.isEmpty()) return null

            DashboardLayoutDefaults.sanitizeSnapshot(
                DashboardCustomizationSnapshot(
                    activeLayoutId = root.optString("activeLayoutId", parsedLayouts.first().id),
                    preferredLanguage = language,
                    layouts = parsedLayouts
                )
            )
        }.getOrNull()
    }
}
