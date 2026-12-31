package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "study_pro_session")

data class UserSession(
    val userId: Long = -1L,
    val role: String = "NONE", // NONE, STUDENT, ADMIN
    val preferredLanguage: String = "English",
    val darkMode: Boolean = false,
    val targetExamDate: String = "15 Oct 2027",
    val weeklyGoalHours: Int = 20,
    val remindersEnabled: Boolean = true
)

class SessionManager(private val context: Context) {
    private object Keys {
        val USER_ID = longPreferencesKey("user_id")
        val ROLE = stringPreferencesKey("role")
        val LANGUAGE = stringPreferencesKey("language")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val TARGET_EXAM_DATE = stringPreferencesKey("target_exam_date")
        val WEEKLY_GOAL_HOURS = intPreferencesKey("weekly_goal_hours")
        val REMINDERS = booleanPreferencesKey("reminders_enabled")
    }

    val sessionFlow: Flow<UserSession> = context.sessionDataStore.data.map { prefs ->
        UserSession(
            userId = prefs[Keys.USER_ID] ?: -1L,
            role = prefs[Keys.ROLE] ?: "NONE",
            preferredLanguage = prefs[Keys.LANGUAGE] ?: "English",
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            targetExamDate = prefs[Keys.TARGET_EXAM_DATE] ?: "15 Oct 2027",
            weeklyGoalHours = prefs[Keys.WEEKLY_GOAL_HOURS] ?: 20,
            remindersEnabled = prefs[Keys.REMINDERS] ?: true
        )
    }

    suspend fun saveStudentSession(studentId: Long) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.USER_ID] = studentId
            prefs[Keys.ROLE] = "STUDENT"
        }
    }

    suspend fun saveAdminSession(adminId: Long) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.USER_ID] = adminId
            prefs[Keys.ROLE] = "ADMIN"
        }
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.USER_ID] = -1L
            prefs[Keys.ROLE] = "NONE"
        }
    }

    suspend fun updateLanguage(language: String) {
        context.sessionDataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun updateDarkMode(enabled: Boolean) {
        context.sessionDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun updateStudySettings(examDate: String, weeklyGoalHours: Int, reminders: Boolean) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.TARGET_EXAM_DATE] = examDate
            prefs[Keys.WEEKLY_GOAL_HOURS] = weeklyGoalHours
            prefs[Keys.REMINDERS] = reminders
        }
    }
}
