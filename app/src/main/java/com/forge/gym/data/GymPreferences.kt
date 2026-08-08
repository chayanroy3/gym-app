package com.forge.gym.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "gym_preferences")

data class GymSettings(
    val reminder: String = "Hi {name}, your gym membership payment is due on {date}.",
    val monthlyPlan: String = "1500",
    val quarterlyPlan: String = "4000",
    val darkMode: Boolean = false,
)

class GymPreferences(private val context: Context) {
    private object Keys {
        val reminder = stringPreferencesKey("reminder")
        val monthlyPlan = stringPreferencesKey("monthly_plan")
        val quarterlyPlan = stringPreferencesKey("quarterly_plan")
        val darkMode = booleanPreferencesKey("dark_mode")
    }

    val settings: Flow<GymSettings> = context.dataStore.data.map { prefs ->
        GymSettings(
            reminder = prefs[Keys.reminder] ?: GymSettings().reminder,
            monthlyPlan = prefs[Keys.monthlyPlan] ?: GymSettings().monthlyPlan,
            quarterlyPlan = prefs[Keys.quarterlyPlan] ?: GymSettings().quarterlyPlan,
            darkMode = prefs[Keys.darkMode] ?: false,
        )
    }

    suspend fun updateReminder(value: String) {
        context.dataStore.edit { it[Keys.reminder] = value }
    }

    suspend fun updatePlans(monthly: String, quarterly: String) {
        context.dataStore.edit {
            it[Keys.monthlyPlan] = monthly
            it[Keys.quarterlyPlan] = quarterly
        }
    }

    suspend fun updateDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.darkMode] = enabled }
    }
}

