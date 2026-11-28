package com.examready.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "examready_prefs")

data class LocalUserPreferences(
    val language: String = "en",
    val largeText: Boolean = false,
    val keepLoggedIn: Boolean = true,
    val quietHoursEnabled: Boolean = true,
    val studyReminderEnabled: Boolean = true,
    val missedDayReminderEnabled: Boolean = true,
    val studyReminderTime: String = "18:00",
    val testReminder1Day: Boolean = true,
    val testReminder1Hour: Boolean = true,
    val weeklySummaryEmail: Boolean = false,
    val quickRecallEnabled: Boolean = true,
    val quickRecallDailyMax: Int = 2,
    val autoUpdateGuessPaper: Boolean = true,
    val notificationsShownToday: Int = 0,
    val onboardedUid: String = ""
)

class UserPreferencesDataStore(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val LARGE_TEXT = booleanPreferencesKey("large_text")
        val KEEP_LOGGED_IN = booleanPreferencesKey("keep_logged_in")
        val QUIET_HOURS = booleanPreferencesKey("quiet_hours")
        val STUDY_REMINDER_ENABLED = booleanPreferencesKey("study_reminder_enabled")
        val MISSED_DAY_REMINDER = booleanPreferencesKey("missed_day_reminder")
        val STUDY_REMINDER_TIME = stringPreferencesKey("study_reminder_time")
        val TEST_REMINDER_1D = booleanPreferencesKey("test_reminder_1d")
        val TEST_REMINDER_1H = booleanPreferencesKey("test_reminder_1h")
        val WEEKLY_SUMMARY = booleanPreferencesKey("weekly_summary")
        val QUICK_RECALL_ENABLED = booleanPreferencesKey("quick_recall_enabled")
        val QUICK_RECALL_MAX = intPreferencesKey("quick_recall_max")
        val AUTO_GUESS_UPDATE = booleanPreferencesKey("auto_guess_update")
        val ONBOARDED_UID = stringPreferencesKey("onboarded_uid")
    }

    val preferences: Flow<LocalUserPreferences> = context.dataStore.data.map { prefs ->
        LocalUserPreferences(
            language = prefs[Keys.LANGUAGE] ?: "en",
            largeText = prefs[Keys.LARGE_TEXT] ?: false,
            keepLoggedIn = prefs[Keys.KEEP_LOGGED_IN] ?: true,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS] ?: true,
            studyReminderEnabled = prefs[Keys.STUDY_REMINDER_ENABLED] ?: true,
            missedDayReminderEnabled = prefs[Keys.MISSED_DAY_REMINDER] ?: true,
            studyReminderTime = prefs[Keys.STUDY_REMINDER_TIME] ?: "18:00",
            testReminder1Day = prefs[Keys.TEST_REMINDER_1D] ?: true,
            testReminder1Hour = prefs[Keys.TEST_REMINDER_1H] ?: true,
            weeklySummaryEmail = prefs[Keys.WEEKLY_SUMMARY] ?: false,
            quickRecallEnabled = prefs[Keys.QUICK_RECALL_ENABLED] ?: true,
            quickRecallDailyMax = prefs[Keys.QUICK_RECALL_MAX] ?: 2,
            autoUpdateGuessPaper = prefs[Keys.AUTO_GUESS_UPDATE] ?: true,
            onboardedUid = prefs[Keys.ONBOARDED_UID] ?: ""
        )
    }

    suspend fun setLanguage(language: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun setLargeText(large: Boolean) {
        context.dataStore.edit { it[Keys.LARGE_TEXT] = large }
    }

    suspend fun setKeepLoggedIn(keep: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_LOGGED_IN] = keep }
    }

    suspend fun updateReminderSettings(
        studyEnabled: Boolean,
        missedDayEnabled: Boolean,
        reminderTime: String,
        test1Day: Boolean,
        test1Hour: Boolean,
        weeklyEmail: Boolean,
        quietHours: Boolean,
        quickRecallEnabled: Boolean,
        quickRecallMax: Int
    ) {
        context.dataStore.edit {
            it[Keys.STUDY_REMINDER_ENABLED] = studyEnabled
            it[Keys.MISSED_DAY_REMINDER] = missedDayEnabled
            it[Keys.STUDY_REMINDER_TIME] = reminderTime
            it[Keys.TEST_REMINDER_1D] = test1Day
            it[Keys.TEST_REMINDER_1H] = test1Hour
            it[Keys.WEEKLY_SUMMARY] = weeklyEmail
            it[Keys.QUIET_HOURS] = quietHours
            it[Keys.QUICK_RECALL_ENABLED] = quickRecallEnabled
            it[Keys.QUICK_RECALL_MAX] = quickRecallMax
        }
    }

    suspend fun setAutoUpdateGuessPaper(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_GUESS_UPDATE] = enabled }
    }

    suspend fun setOnboardedUid(uid: String) {
        context.dataStore.edit { it[Keys.ONBOARDED_UID] = uid }
    }
}
