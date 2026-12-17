package com.hisabkitab.app.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hisabkitab.app.models.BackupHistoryEntry
import com.hisabkitab.app.utilities.BackupSerializer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

interface BackupHistorySource {
    val historyEntries: Flow<List<BackupHistoryEntry>>
    suspend fun getAllOnce(): List<BackupHistoryEntry>
    suspend fun addOrUpdate(entry: BackupHistoryEntry)
    suspend fun removeById(entryId: String)
}

private val Context.hisabKitabBackupHistoryDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "hisabkitab_backup_history"
)

class BackupHistoryDataStore(private val context: Context) : BackupHistorySource {

    private object Keys {
        val HISTORY_JSON = stringPreferencesKey("backup_history_entries_json")
    }

    override val historyEntries: Flow<List<BackupHistoryEntry>> =
        context.hisabKitabBackupHistoryDataStore.data.map { prefs ->
            BackupSerializer.decodeHistoryEntries(prefs[Keys.HISTORY_JSON].orEmpty())
                .sortedByDescending { it.createdAtMillis }
        }

    override suspend fun getAllOnce(): List<BackupHistoryEntry> = historyEntries.first()

    override suspend fun addOrUpdate(entry: BackupHistoryEntry) {
        context.hisabKitabBackupHistoryDataStore.edit { prefs ->
            val current = BackupSerializer.decodeHistoryEntries(prefs[Keys.HISTORY_JSON].orEmpty())
            val updated = (current.filterNot { it.id == entry.id } + entry)
                .sortedByDescending { it.createdAtMillis }
                .take(MAX_HISTORY_ENTRIES)
            prefs[Keys.HISTORY_JSON] = BackupSerializer.encodeHistoryEntries(updated)
        }
    }

    override suspend fun removeById(entryId: String) {
        context.hisabKitabBackupHistoryDataStore.edit { prefs ->
            val current = BackupSerializer.decodeHistoryEntries(prefs[Keys.HISTORY_JSON].orEmpty())
            val updated = current.filterNot { it.id == entryId }
            prefs[Keys.HISTORY_JSON] = BackupSerializer.encodeHistoryEntries(updated)
        }
    }

    companion object {
        private const val MAX_HISTORY_ENTRIES = 50
    }
}
