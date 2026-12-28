package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.examDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kebun_ilmu_exam_prefs"
)

object ExamConstants {
    const val DEFAULT_EXAM_URL = "https://lmskebunilmu.github.io/LMS/login.html"
    const val BRAND_LOGO_URL = "https://zahwan93.github.io/Kebun-Ilmu-Matematika-SMP/logo.png"
    const val APP_VERSION = "1.0.0"

    val BASE_ALLOWED_HOSTS = setOf(
        "lmskebunilmu.github.io",
        "zahwan93.github.io",
        "cdn.jsdelivr.net",
        "cdnjs.cloudflare.com",
        "fonts.googleapis.com",
        "fonts.gstatic.com",
    )

    val GOOGLE_FORM_HOSTS = setOf(
        "docs.google.com",
        "forms.gle",
        "drive.google.com",
        "accounts.google.com",
        "lh3.googleusercontent.com",
    )
}

enum class ThemePreference(val storageValue: String, val label: String) {
    SYSTEM("system", "Sistem"),
    LIGHT("light", "Terang"),
    DARK("dark", "Gelap");

    companion object {
        fun fromStorage(value: String?): ThemePreference =
            entries.firstOrNull { it.storageValue == value } ?: SYSTEM
    }
}

data class ExamSettings(
    val portalUrl: String = ExamConstants.DEFAULT_EXAM_URL,
    val enableScreenPinning: Boolean = true,
    val enableSecureFlag: Boolean = false,
    val enableKeepScreenOn: Boolean = true,
    val enableAntiCopy: Boolean = true,
    val allowGoogleForms: Boolean = true,
    val showBottomBar: Boolean = true,
    val supervisorPin: String = "",
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
) {
    val hasSupervisorPin: Boolean get() = supervisorPin.isNotBlank()
}

class ExamPreferencesRepository(private val context: Context) {

    private object Keys {
        val PORTAL_URL = stringPreferencesKey("portal_url")
        val SCREEN_PINNING = booleanPreferencesKey("enable_screen_pinning")
        val SECURE_FLAG = booleanPreferencesKey("enable_secure_flag_v2")
        val KEEP_SCREEN_ON = booleanPreferencesKey("enable_keep_screen_on")
        val ANTI_COPY = booleanPreferencesKey("enable_anti_copy")
        val ALLOW_GOOGLE_FORMS = booleanPreferencesKey("allow_google_forms")
        val SHOW_BOTTOM_BAR = booleanPreferencesKey("show_bottom_bar")
        val SUPERVISOR_PIN = stringPreferencesKey("supervisor_pin")
        val THEME_PREF = stringPreferencesKey("theme_preference")
    }

    val settingsFlow: Flow<ExamSettings> = context.examDataStore.data.map { prefs ->
        ExamSettings(
            portalUrl = prefs[Keys.PORTAL_URL]?.takeIf { it.startsWith("https://") }
                ?: ExamConstants.DEFAULT_EXAM_URL,
            enableScreenPinning = prefs[Keys.SCREEN_PINNING] ?: true,
            enableSecureFlag = prefs[Keys.SECURE_FLAG] ?: false,
            enableKeepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            enableAntiCopy = prefs[Keys.ANTI_COPY] ?: true,
            allowGoogleForms = prefs[Keys.ALLOW_GOOGLE_FORMS] ?: true,
            showBottomBar = prefs[Keys.SHOW_BOTTOM_BAR] ?: true,
            supervisorPin = prefs[Keys.SUPERVISOR_PIN] ?: "",
            themePreference = ThemePreference.fromStorage(prefs[Keys.THEME_PREF]),
        )
    }

    suspend fun updateSettings(transform: (ExamSettings) -> ExamSettings) {
        context.examDataStore.edit { prefs ->
            val current = ExamSettings(
                portalUrl = prefs[Keys.PORTAL_URL]?.takeIf { it.startsWith("https://") }
                    ?: ExamConstants.DEFAULT_EXAM_URL,
                enableScreenPinning = prefs[Keys.SCREEN_PINNING] ?: true,
                enableSecureFlag = prefs[Keys.SECURE_FLAG] ?: false,
                enableKeepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
                enableAntiCopy = prefs[Keys.ANTI_COPY] ?: true,
                allowGoogleForms = prefs[Keys.ALLOW_GOOGLE_FORMS] ?: true,
                showBottomBar = prefs[Keys.SHOW_BOTTOM_BAR] ?: true,
                supervisorPin = prefs[Keys.SUPERVISOR_PIN] ?: "",
                themePreference = ThemePreference.fromStorage(prefs[Keys.THEME_PREF]),
            )
            val updated = transform(current)
            prefs[Keys.PORTAL_URL] = updated.portalUrl
            prefs[Keys.SCREEN_PINNING] = updated.enableScreenPinning
            prefs[Keys.SECURE_FLAG] = updated.enableSecureFlag
            prefs[Keys.KEEP_SCREEN_ON] = updated.enableKeepScreenOn
            prefs[Keys.ANTI_COPY] = updated.enableAntiCopy
            prefs[Keys.ALLOW_GOOGLE_FORMS] = updated.allowGoogleForms
            prefs[Keys.SHOW_BOTTOM_BAR] = updated.showBottomBar
            prefs[Keys.SUPERVISOR_PIN] = updated.supervisorPin
            prefs[Keys.THEME_PREF] = updated.themePreference.storageValue
        }
    }
}
