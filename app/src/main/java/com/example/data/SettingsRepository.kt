package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.skDialerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sk_dialer_settings"
)

data class DialerSettings(
    val onboardingCompleted: Boolean = false,
    val dtmfTonesEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val lastDialedNumber: String = "",
    val previouslyRequestedPermissions: Set<String> = emptySet()
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DTMF_TONES_ENABLED = booleanPreferencesKey("dtmf_tones_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val LAST_DIALED_NUMBER = stringPreferencesKey("last_dialed_number")
        val REQUESTED_PERMISSIONS = stringSetPreferencesKey("requested_permissions")
    }

    val settingsFlow: Flow<DialerSettings> = context.skDialerDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            DialerSettings(
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                dtmfTonesEnabled = prefs[Keys.DTMF_TONES_ENABLED] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                lastDialedNumber = prefs[Keys.LAST_DIALED_NUMBER] ?: "",
                previouslyRequestedPermissions = prefs[Keys.REQUESTED_PERMISSIONS] ?: emptySet()
            )
        }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.skDialerDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setDtmfTonesEnabled(enabled: Boolean) {
        context.skDialerDataStore.edit { prefs ->
            prefs[Keys.DTMF_TONES_ENABLED] = enabled
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.skDialerDataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun setLastDialedNumber(number: String) {
        context.skDialerDataStore.edit { prefs ->
            prefs[Keys.LAST_DIALED_NUMBER] = number
        }
    }

    suspend fun markPermissionRequested(permission: String) {
        context.skDialerDataStore.edit { prefs ->
            val current = prefs[Keys.REQUESTED_PERMISSIONS] ?: emptySet()
            prefs[Keys.REQUESTED_PERMISSIONS] = current + permission
        }
    }
}
