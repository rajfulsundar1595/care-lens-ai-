package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.careLensDataStore: DataStore<Preferences> by preferencesDataStore(name = "carelens_prefs")

class CareLensPreferences(context: Context) {
    private val dataStore = context.applicationContext.careLensDataStore

    private object Keys {
        val STEP_SENSOR_ENABLED = booleanPreferencesKey("step_sensor_enabled")
        val HAS_ENTERED_APP = booleanPreferencesKey("has_entered_app")
    }

    val stepSensorEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.STEP_SENSOR_ENABLED] ?: false
    }

    val hasEnteredApp: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.HAS_ENTERED_APP] ?: false
    }

    suspend fun setStepSensorEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.STEP_SENSOR_ENABLED] = enabled
        }
    }

    suspend fun setHasEnteredApp(entered: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.HAS_ENTERED_APP] = entered
        }
    }
}
