package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "lexia_prefs")

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK
}

sealed interface LegalConsentState {
    data object Loading : LegalConsentState
    data class Loaded(val accepted: Boolean, val version: String?) : LegalConsentState
}

class UserPreferencesStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val DAILY_REMINDER = booleanPreferencesKey("daily_reminder")
        val LEGAL_CONSENT_ACCEPTED = booleanPreferencesKey("legal_consent_accepted")
        val LEGAL_CONSENT_VERSION = stringPreferencesKey("legal_consent_version")
    }

    val themePreference: Flow<ThemePreference> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemePreference.SYSTEM.name
        enumValues<ThemePreference>().firstOrNull { it.name == raw } ?: ThemePreference.SYSTEM
    }

    val biometricLockLocal: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.BIOMETRIC_LOCK] ?: false
    }

    val dailyReminderLocal: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.DAILY_REMINDER] ?: true
    }

    val legalConsentAccepted: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.LEGAL_CONSENT_ACCEPTED] ?: false
    }

    val legalConsentVersion: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[Keys.LEGAL_CONSENT_VERSION]
    }

    val legalConsentState: Flow<LegalConsentState> = context.dataStore.data.map { prefs ->
        LegalConsentState.Loaded(
            accepted = prefs[Keys.LEGAL_CONSENT_ACCEPTED] ?: false,
            version = prefs[Keys.LEGAL_CONSENT_VERSION]
        )
    }

    suspend fun setThemePreference(pref: ThemePreference) {
        context.dataStore.edit { it[Keys.THEME_MODE] = pref.name }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setDailyReminder(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DAILY_REMINDER] = enabled }
    }

    suspend fun setLegalConsent(accepted: Boolean, version: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LEGAL_CONSENT_ACCEPTED] = accepted
            prefs[Keys.LEGAL_CONSENT_VERSION] = version
        }
    }
}
