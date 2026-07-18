package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "work_hours_settings")

class PreferencesManager(private val context: Context) {
    companion object {
        val DEFAULT_MORNING_HOURS = doublePreferencesKey("default_morning_hours")
        val DEFAULT_AFTERNOON_HOURS = doublePreferencesKey("default_afternoon_hours")
        val REFRESH_CYCLE = stringPreferencesKey("refresh_cycle") // "weekly", "monthly", "manual"
    }

    val defaultMorningHours: Flow<Double> = context.dataStore.data.map { preferences ->
        preferences[DEFAULT_MORNING_HOURS] ?: 4.0
    }

    val defaultAfternoonHours: Flow<Double> = context.dataStore.data.map { preferences ->
        preferences[DEFAULT_AFTERNOON_HOURS] ?: 4.0
    }

    val refreshCycle: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[REFRESH_CYCLE] ?: "weekly"
    }

    suspend fun saveDefaultMorningHours(hours: Double) {
        context.dataStore.edit { preferences ->
            preferences[DEFAULT_MORNING_HOURS] = hours
        }
    }

    suspend fun saveDefaultAfternoonHours(hours: Double) {
        context.dataStore.edit { preferences ->
            preferences[DEFAULT_AFTERNOON_HOURS] = hours
        }
    }

    suspend fun saveRefreshCycle(cycle: String) {
        context.dataStore.edit { preferences ->
            preferences[REFRESH_CYCLE] = cycle
        }
    }
}
