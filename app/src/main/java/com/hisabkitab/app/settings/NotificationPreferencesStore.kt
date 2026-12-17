package com.hisabkitab.app.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hisabkitab.app.models.NotificationPreferences
import com.hisabkitab.app.models.ReportLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

interface NotificationPreferencesSource {
    val preferences: Flow<NotificationPreferences>
    fun currentSnapshot(): NotificationPreferences
    suspend fun update(transform: (NotificationPreferences) -> NotificationPreferences)
}

private val Context.notificationPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "hisabkitab_notifications"
)

class NotificationPreferencesStore(
    private val context: Context
) : NotificationPreferencesSource {

    private object Keys {
        val ALL_ENABLED = booleanPreferencesKey("notif_all_enabled")
        val BUDGET_ENABLED = booleanPreferencesKey("notif_budget_enabled")
        val RECURRING_ENABLED = booleanPreferencesKey("notif_recurring_enabled")
        val FINANCIAL_REMINDERS_ENABLED = booleanPreferencesKey("notif_financial_reminders_enabled")
        val SECURITY_ENABLED = booleanPreferencesKey("notif_security_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("notif_sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("notif_vibration_enabled")
        val HIDE_SENSITIVE = booleanPreferencesKey("notif_hide_sensitive_content")
        val CATCH_UP_MISSED = booleanPreferencesKey("notif_catch_up_missed")
        val DEFAULT_SNOOZE_MINUTES = intPreferencesKey("notif_default_snooze_minutes")
        val DEFAULT_REMINDER_HOUR = intPreferencesKey("notif_default_reminder_hour")
        val DEFAULT_REMINDER_MINUTE = intPreferencesKey("notif_default_reminder_minute")
        val PREFERRED_LANGUAGE = stringPreferencesKey("notif_preferred_language")
    }

    @Volatile
    private var cachedSnapshot: NotificationPreferences = NotificationPreferences()

    @Volatile
    private var hasLoadedOnce: Boolean = false

    override val preferences: Flow<NotificationPreferences> =
        context.notificationPreferencesDataStore.data.map { prefs ->
            val mapped = mapPreferences(prefs)
            cachedSnapshot = mapped
            hasLoadedOnce = true
            mapped
        }

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { preferences.first() }
        }
    }

    override fun currentSnapshot(): NotificationPreferences {
        if (hasLoadedOnce) return cachedSnapshot
        return runCatching {
            runBlocking(Dispatchers.IO) { preferences.first() }
        }.getOrElse { cachedSnapshot }
    }

    override suspend fun update(transform: (NotificationPreferences) -> NotificationPreferences) {
        context.notificationPreferencesDataStore.edit { prefs ->
            val current = mapPreferences(prefs)
            val updated = transform(current)
            cachedSnapshot = updated
            hasLoadedOnce = true
            prefs[Keys.ALL_ENABLED] = updated.allNotificationsEnabled
            prefs[Keys.BUDGET_ENABLED] = updated.budgetAlertsEnabled
            prefs[Keys.RECURRING_ENABLED] = updated.recurringRemindersEnabled
            prefs[Keys.FINANCIAL_REMINDERS_ENABLED] = updated.financialRemindersEnabled
            prefs[Keys.SECURITY_ENABLED] = updated.securityNotificationsEnabled
            prefs[Keys.SOUND_ENABLED] = updated.soundEnabled
            prefs[Keys.VIBRATION_ENABLED] = updated.vibrationEnabled
            prefs[Keys.HIDE_SENSITIVE] = updated.hideSensitiveContent
            prefs[Keys.CATCH_UP_MISSED] = updated.catchUpMissedReminders
            prefs[Keys.DEFAULT_SNOOZE_MINUTES] = updated.defaultSnoozeMinutes.coerceIn(1, 10_080)
            prefs[Keys.DEFAULT_REMINDER_HOUR] = updated.defaultReminderHour.coerceIn(0, 23)
            prefs[Keys.DEFAULT_REMINDER_MINUTE] = updated.defaultReminderMinute.coerceIn(0, 59)
            prefs[Keys.PREFERRED_LANGUAGE] = updated.preferredLanguage.name
        }
    }

    private fun mapPreferences(prefs: Preferences): NotificationPreferences {
        val rawLang = prefs[Keys.PREFERRED_LANGUAGE] ?: ReportLanguage.ENGLISH.name
        val language = runCatching { ReportLanguage.valueOf(rawLang) }
            .getOrDefault(ReportLanguage.ENGLISH)
        return NotificationPreferences(
            allNotificationsEnabled = prefs[Keys.ALL_ENABLED] ?: true,
            budgetAlertsEnabled = prefs[Keys.BUDGET_ENABLED] ?: true,
            recurringRemindersEnabled = prefs[Keys.RECURRING_ENABLED] ?: true,
            financialRemindersEnabled = prefs[Keys.FINANCIAL_REMINDERS_ENABLED] ?: true,
            securityNotificationsEnabled = prefs[Keys.SECURITY_ENABLED] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            hideSensitiveContent = prefs[Keys.HIDE_SENSITIVE] ?: false,
            catchUpMissedReminders = prefs[Keys.CATCH_UP_MISSED] ?: true,
            defaultSnoozeMinutes = (prefs[Keys.DEFAULT_SNOOZE_MINUTES] ?: 15).coerceIn(1, 10_080),
            defaultReminderHour = (prefs[Keys.DEFAULT_REMINDER_HOUR] ?: 9).coerceIn(0, 23),
            defaultReminderMinute = (prefs[Keys.DEFAULT_REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
            preferredLanguage = language
        )
    }
}

class InMemoryNotificationPreferencesSource(
    initial: NotificationPreferences = NotificationPreferences()
) : NotificationPreferencesSource {
    private val state = MutableStateFlow(initial)
    override val preferences: Flow<NotificationPreferences> = state
    override fun currentSnapshot(): NotificationPreferences = state.value
    override suspend fun update(transform: (NotificationPreferences) -> NotificationPreferences) {
        state.value = transform(state.value)
    }
}
