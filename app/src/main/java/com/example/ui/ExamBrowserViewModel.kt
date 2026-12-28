package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DeviceTelemetry
import com.example.data.DeviceTelemetryMonitor
import com.example.data.ExamConstants
import com.example.data.ExamPreferencesRepository
import com.example.data.ExamSettings
import com.example.data.PortalHealthChecker
import com.example.data.ServerCheckState
import com.example.data.ThemePreference
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppScreen {
    SPLASH,
    HOME,
    EXAM,
}

data class ExamSessionState(
    val isActive: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val focusLostCount: Int = 0,
    val showFocusWarningBanner: Boolean = false,
    val currentUrl: String = ExamConstants.DEFAULT_EXAM_URL,
    val pageTitle: String = "LMS Kebun Ilmu",
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val blockedDomainMessage: String? = null,
    val sslErrorMessage: String? = null,
    val isImmersive: Boolean = false,
    val isLockTaskActive: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
)

class ExamBrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepository = ExamPreferencesRepository(application)
    private val telemetryMonitor = DeviceTelemetryMonitor(application)
    private val healthChecker = PortalHealthChecker()

    val settings: StateFlow<ExamSettings> = preferencesRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ExamSettings(),
        )

    val telemetry: StateFlow<DeviceTelemetry> = telemetryMonitor.telemetryFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = DeviceTelemetry(),
        )

    private val _currentScreen = MutableStateFlow(AppScreen.SPLASH)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _serverCheck = MutableStateFlow<ServerCheckState>(ServerCheckState.Idle)
    val serverCheck: StateFlow<ServerCheckState> = _serverCheck.asStateFlow()

    private val _examSession = MutableStateFlow(ExamSessionState())
    val examSession: StateFlow<ExamSessionState> = _examSession.asStateFlow()

    private var timerJob: Job? = null
    private var wentBackgroundDuringExam = false

    init {
        viewModelScope.launch {
            delay(1750L)
            if (_currentScreen.value == AppScreen.SPLASH) {
                _currentScreen.value = AppScreen.HOME
            }
        }
        checkPortalConnection()
    }

    fun skipSplash() {
        if (_currentScreen.value == AppScreen.SPLASH) {
            _currentScreen.value = AppScreen.HOME
        }
    }

    fun startExamSession() {
        val targetUrl = settings.value.portalUrl
        wentBackgroundDuringExam = false
        _examSession.value = ExamSessionState(
            isActive = true,
            currentUrl = targetUrl,
            isLoading = true,
            progress = 10,
        )
        _currentScreen.value = AppScreen.EXAM
        startTimer()
    }

    fun exitExamSession() {
        stopTimer()
        wentBackgroundDuringExam = false
        _examSession.update {
            ExamSessionState(
                isActive = false,
                currentUrl = settings.value.portalUrl,
            )
        }
        _currentScreen.value = AppScreen.HOME
    }

    fun onExamPaused() {
        if (_examSession.value.isActive) {
            wentBackgroundDuringExam = true
        }
    }

    fun onExamResumed() {
        if (_examSession.value.isActive && wentBackgroundDuringExam) {
            wentBackgroundDuringExam = false
            _examSession.update {
                it.copy(
                    focusLostCount = it.focusLostCount + 1,
                    showFocusWarningBanner = true,
                )
            }
        }
    }

    fun dismissFocusWarning() {
        _examSession.update { it.copy(showFocusWarningBanner = false) }
    }

    fun setLockTaskActive(active: Boolean) {
        _examSession.update { it.copy(isLockTaskActive = active) }
    }

    fun toggleImmersiveMode() {
        _examSession.update { it.copy(isImmersive = !it.isImmersive) }
    }

    fun onPageStarted(url: String) {
        _examSession.update {
            it.copy(
                currentUrl = url,
                isLoading = true,
                errorMessage = null,
                sslErrorMessage = null,
            )
        }
    }

    fun onPageFinished(url: String, title: String?, canGoBack: Boolean, canGoForward: Boolean) {
        _examSession.update {
            it.copy(
                currentUrl = url,
                pageTitle = title?.takeIf { t -> t.isNotBlank() } ?: "LMS Kebun Ilmu",
                isLoading = false,
                progress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
            )
        }
    }

    fun onProgressChanged(progress: Int) {
        _examSession.update {
            it.copy(
                progress = progress.coerceIn(0, 100),
                isLoading = progress < 100,
            )
        }
    }

    fun onNavigationStateChanged(canGoBack: Boolean, canGoForward: Boolean) {
        _examSession.update { it.copy(canGoBack = canGoBack, canGoForward = canGoForward) }
    }

    fun onWebError(message: String) {
        _examSession.update {
            it.copy(
                isLoading = false,
                errorMessage = message,
            )
        }
    }

    fun onSslError(message: String) {
        _examSession.update {
            it.copy(
                isLoading = false,
                sslErrorMessage = message,
            )
        }
    }

    fun onBlockedExternalUrl(url: String) {
        val host = runCatching { Uri.parse(url).host ?: url }.getOrDefault(url)
        _examSession.update {
            it.copy(blockedDomainMessage = "Akses ke $host diblokir selama mode ujian.")
        }
    }

    fun dismissBlockedMessage() {
        _examSession.update { it.copy(blockedDomainMessage = null) }
    }

    fun dismissSslError() {
        _examSession.update { it.copy(sslErrorMessage = null) }
    }

    fun isAllowedUrl(url: String): Boolean {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme == "about" || scheme == "data" || scheme == "blob") return true
        if (scheme != "https") return false
        val host = uri.host?.lowercase() ?: return false

        val configuredHost = runCatching { Uri.parse(settings.value.portalUrl).host?.lowercase() }
            .getOrNull()

        if (configuredHost != null && (host == configuredHost || host.endsWith(".$configuredHost"))) {
            return true
        }
        if (ExamConstants.BASE_ALLOWED_HOSTS.any { host == it || host.endsWith(".$it") }) {
            return true
        }
        if (settings.value.allowGoogleForms &&
            ExamConstants.GOOGLE_FORM_HOSTS.any { host == it || host.endsWith(".$it") }
        ) {
            return true
        }
        return false
    }

    fun checkPortalConnection() {
        viewModelScope.launch {
            _serverCheck.value = ServerCheckState.Checking
            _serverCheck.value = healthChecker.pingPortal(settings.value.portalUrl)
        }
    }

    fun updateScreenPinning(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateSettings { it.copy(enableScreenPinning = enabled) }
        }
    }

    fun updateSecureFlag(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateSettings { it.copy(enableSecureFlag = enabled) }
        }
    }

    fun updateKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateSettings { it.copy(enableKeepScreenOn = enabled) }
        }
    }

    fun updateAntiCopy(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateSettings { it.copy(enableAntiCopy = enabled) }
        }
    }

    fun updateAllowGoogleForms(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateSettings { it.copy(allowGoogleForms = enabled) }
        }
    }

    fun updateShowBottomBar(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateSettings { it.copy(showBottomBar = enabled) }
        }
    }

    fun updatePortalUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.startsWith("https://")) {
            viewModelScope.launch {
                preferencesRepository.updateSettings { it.copy(portalUrl = trimmed) }
                checkPortalConnection()
            }
        }
    }

    fun resetPortalUrl() {
        updatePortalUrl(ExamConstants.DEFAULT_EXAM_URL)
    }

    fun updateSupervisorPin(pin: String) {
        val digitsOnly = pin.filter { it.isDigit() }.take(6)
        viewModelScope.launch {
            preferencesRepository.updateSettings { it.copy(supervisorPin = digitsOnly) }
        }
    }

    fun cycleThemePreference() {
        viewModelScope.launch {
            preferencesRepository.updateSettings { current ->
                val next = when (current.themePreference) {
                    ThemePreference.SYSTEM -> ThemePreference.LIGHT
                    ThemePreference.LIGHT -> ThemePreference.DARK
                    ThemePreference.DARK -> ThemePreference.SYSTEM
                }
                current.copy(themePreference = next)
            }
        }
    }

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch {
            preferencesRepository.updateSettings { it.copy(themePreference = preference) }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _examSession.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1L) }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopTimer()
    }
}

fun formatElapsed(seconds: Long): String {
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return String.format("%02d:%02d:%02d", hrs, mins, secs)
}
