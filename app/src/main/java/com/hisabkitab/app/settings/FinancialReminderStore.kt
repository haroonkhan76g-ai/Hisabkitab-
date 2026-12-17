package com.hisabkitab.app.settings

import android.content.Context
import com.hisabkitab.app.models.FinancialReminderRecord
import com.hisabkitab.app.models.FinancialReminderRepeat
import com.hisabkitab.app.models.FinancialReminderStatus
import com.hisabkitab.app.models.FinancialReminderVaultSnapshot
import com.hisabkitab.app.models.NotificationCategory
import com.hisabkitab.app.models.NotificationDeliveryStatus
import com.hisabkitab.app.models.NotificationHistoryEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

interface FinancialReminderStorage {
    val reminders: Flow<List<FinancialReminderRecord>>
    val history: Flow<List<NotificationHistoryEntry>>
    suspend fun readSnapshot(): FinancialReminderVaultSnapshot
    suspend fun mutateSnapshot(
        transform: (FinancialReminderVaultSnapshot) -> FinancialReminderVaultSnapshot
    ): FinancialReminderVaultSnapshot
}

class FileFinancialReminderStore(
    private val storageFile: File
) : FinancialReminderStorage {

    constructor(context: Context) : this(
        File(context.applicationContext.filesDir, FILE_NAME)
    )

    private val mutex = Mutex()
    private val snapshotFlow = MutableStateFlow(readFromDisk())

    override val reminders: Flow<List<FinancialReminderRecord>> = snapshotFlow
        .asStateFlow()
        .map { snap -> snap.reminders.sortedBy { it.scheduledAtMillis } }

    override val history: Flow<List<NotificationHistoryEntry>> = snapshotFlow
        .asStateFlow()
        .map { snap -> snap.history.sortedByDescending { it.timestampMillis } }

    override suspend fun readSnapshot(): FinancialReminderVaultSnapshot = mutex.withLock {
        snapshotFlow.value
    }

    override suspend fun mutateSnapshot(
        transform: (FinancialReminderVaultSnapshot) -> FinancialReminderVaultSnapshot
    ): FinancialReminderVaultSnapshot = mutex.withLock {
        val current = snapshotFlow.value
        val updated = transform(current).let { next ->
            next.copy(
                history = next.history
                    .sortedByDescending { it.timestampMillis }
                    .take(MAX_HISTORY_ENTRIES)
            )
        }
        writeToDisk(updated)
        snapshotFlow.value = updated
        updated
    }

    private fun readFromDisk(): FinancialReminderVaultSnapshot {
        if (!storageFile.exists()) return FinancialReminderVaultSnapshot()
        return runCatching {
            val raw = storageFile.readText()
            if (raw.isBlank()) FinancialReminderVaultSnapshot()
            else decodeSnapshot(JSONObject(raw))
        }.getOrDefault(FinancialReminderVaultSnapshot())
    }

    private fun writeToDisk(snapshot: FinancialReminderVaultSnapshot) {
        storageFile.parentFile?.mkdirs()
        val tmpFile = File(storageFile.parentFile, "${storageFile.name}.tmp")
        tmpFile.writeText(encodeSnapshot(snapshot).toString())
        if (!tmpFile.renameTo(storageFile)) {
            storageFile.writeText(tmpFile.readText())
            tmpFile.delete()
        }
    }

    private fun encodeSnapshot(snap: FinancialReminderVaultSnapshot): JSONObject {
        return JSONObject().apply {
            put("nextReminderId", snap.nextReminderId)
            put("nextHistoryId", snap.nextHistoryId)
            put("reminders", JSONArray().apply {
                snap.reminders.forEach { rec ->
                    put(
                        JSONObject().apply {
                            put("id", rec.id)
                            put("title", rec.title)
                            put("description", rec.description ?: JSONObject.NULL)
                            put("scheduledAtMillis", rec.scheduledAtMillis)
                            put("repeatFrequency", rec.repeatFrequency.name)
                            put("status", rec.status.name)
                            put("snoozedUntilMillis", rec.snoozedUntilMillis ?: JSONObject.NULL)
                            put("soundEnabled", rec.soundEnabled)
                            put("lastTriggeredForMillis", rec.lastTriggeredForMillis ?: JSONObject.NULL)
                            put("lastNotifiedAtMillis", rec.lastNotifiedAtMillis ?: JSONObject.NULL)
                            put("lastDeliveryStatus", rec.lastDeliveryStatus.name)
                            put("createdAtMillis", rec.createdAtMillis)
                            put("updatedAtMillis", rec.updatedAtMillis)
                        }
                    )
                }
            })
            put("history", JSONArray().apply {
                snap.history.forEach { h ->
                    put(
                        JSONObject().apply {
                            put("id", h.id)
                            put("category", h.category.name)
                            put("sourceId", h.sourceId)
                            put("title", h.title)
                            put("summaryText", h.summaryText)
                            put("isRedactedForPrivacy", h.isRedactedForPrivacy)
                            put("deliveryStatus", h.deliveryStatus.name)
                            put("channelId", h.channelId)
                            put("timestampMillis", h.timestampMillis)
                        }
                    )
                }
            })
        }
    }

    private fun decodeSnapshot(obj: JSONObject): FinancialReminderVaultSnapshot {
        val remArray = obj.optJSONArray("reminders") ?: JSONArray()
        val remindersList = buildList {
            for (i in 0 until remArray.length()) {
                val r = remArray.optJSONObject(i) ?: continue
                add(
                    FinancialReminderRecord(
                        id = r.getLong("id"),
                        title = r.getString("title"),
                        description = if (r.isNull("description")) null else r.optString("description"),
                        scheduledAtMillis = r.getLong("scheduledAtMillis"),
                        repeatFrequency = runCatching {
                            FinancialReminderRepeat.valueOf(r.optString("repeatFrequency"))
                        }.getOrDefault(FinancialReminderRepeat.ONE_TIME),
                        status = runCatching {
                            FinancialReminderStatus.valueOf(r.optString("status"))
                        }.getOrDefault(FinancialReminderStatus.PENDING),
                        snoozedUntilMillis = if (r.isNull("snoozedUntilMillis")) null else r.optLong("snoozedUntilMillis"),
                        soundEnabled = r.optBoolean("soundEnabled", true),
                        lastTriggeredForMillis = if (r.isNull("lastTriggeredForMillis")) null else r.optLong("lastTriggeredForMillis"),
                        lastNotifiedAtMillis = if (r.isNull("lastNotifiedAtMillis")) null else r.optLong("lastNotifiedAtMillis"),
                        lastDeliveryStatus = runCatching {
                            NotificationDeliveryStatus.valueOf(r.optString("lastDeliveryStatus"))
                        }.getOrDefault(NotificationDeliveryStatus.NOT_APPLICABLE),
                        createdAtMillis = r.optLong("createdAtMillis"),
                        updatedAtMillis = r.optLong("updatedAtMillis")
                    )
                )
            }
        }
        val histArray = obj.optJSONArray("history") ?: JSONArray()
        val historyList = buildList {
            for (i in 0 until histArray.length()) {
                val h = histArray.optJSONObject(i) ?: continue
                add(
                    NotificationHistoryEntry(
                        id = h.getLong("id"),
                        category = runCatching {
                            NotificationCategory.valueOf(h.optString("category"))
                        }.getOrDefault(NotificationCategory.FINANCIAL_REMINDERS),
                        sourceId = h.optLong("sourceId"),
                        title = h.optString("title"),
                        summaryText = h.optString("summaryText"),
                        isRedactedForPrivacy = h.optBoolean("isRedactedForPrivacy", false),
                        deliveryStatus = runCatching {
                            NotificationDeliveryStatus.valueOf(h.optString("deliveryStatus"))
                        }.getOrDefault(NotificationDeliveryStatus.POSTED),
                        channelId = h.optString("channelId"),
                        timestampMillis = h.optLong("timestampMillis")
                    )
                )
            }
        }
        return FinancialReminderVaultSnapshot(
            nextReminderId = obj.optLong("nextReminderId", 1L).coerceAtLeast(1L),
            nextHistoryId = obj.optLong("nextHistoryId", 1L).coerceAtLeast(1L),
            reminders = remindersList,
            history = historyList
        )
    }

    companion object {
        private const val FILE_NAME = "hisabkitab_financial_reminders.json"
        const val MAX_HISTORY_ENTRIES = 200
    }
}

class InMemoryFinancialReminderStore(
    initial: FinancialReminderVaultSnapshot = FinancialReminderVaultSnapshot()
) : FinancialReminderStorage {
    private val mutex = Mutex()
    private val snapshotFlow = MutableStateFlow(initial)

    override val reminders: Flow<List<FinancialReminderRecord>> = snapshotFlow
        .asStateFlow()
        .map { snap -> snap.reminders.sortedBy { it.scheduledAtMillis } }

    override val history: Flow<List<NotificationHistoryEntry>> = snapshotFlow
        .asStateFlow()
        .map { snap -> snap.history.sortedByDescending { it.timestampMillis } }

    override suspend fun readSnapshot(): FinancialReminderVaultSnapshot = mutex.withLock {
        snapshotFlow.value
    }

    override suspend fun mutateSnapshot(
        transform: (FinancialReminderVaultSnapshot) -> FinancialReminderVaultSnapshot
    ): FinancialReminderVaultSnapshot = mutex.withLock {
        val updated = transform(snapshotFlow.value).let { next ->
            next.copy(
                history = next.history
                    .sortedByDescending { it.timestampMillis }
                    .take(FileFinancialReminderStore.MAX_HISTORY_ENTRIES)
            )
        }
        snapshotFlow.value = updated
        updated
    }
}
