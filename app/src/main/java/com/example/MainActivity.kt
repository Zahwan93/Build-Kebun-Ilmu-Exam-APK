package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ThemePreference
import com.example.ui.AppScreen
import com.example.ui.ExamBrowserViewModel
import com.example.ui.screens.ExamBrowserScreen
import com.example.ui.screens.ExitExamDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsBottomSheet
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.KebunIlmuTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ExamBrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
            val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
            val serverCheck by viewModel.serverCheck.collectAsStateWithLifecycle()
            val examSession by viewModel.examSession.collectAsStateWithLifecycle()

            var showSettingsSheet by remember { mutableStateOf(false) }
            var showExitDialog by remember { mutableStateOf(false) }

            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (settings.themePreference) {
                ThemePreference.SYSTEM -> systemDark
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }
            val forceLightBarIcons = currentScreen == AppScreen.SPLASH || currentScreen == AppScreen.EXAM

            KebunIlmuTheme(
                darkTheme = useDarkTheme,
                forceDarkStatusIcons = forceLightBarIcons,
            ) {
                Crossfade(
                    targetState = currentScreen,
                    animationSpec = tween(durationMillis = 360),
                    label = "screenCrossfade",
                ) { screen ->
                    when (screen) {
                        AppScreen.SPLASH -> {
                            SplashScreen(onContinue = viewModel::skipSplash)
                        }

                        AppScreen.HOME -> {
                            HomeScreen(
                                settings = settings,
                                telemetry = telemetry,
                                serverCheck = serverCheck,
                                isDarkTheme = useDarkTheme,
                                onStartExam = viewModel::startExamSession,
                                onCheckServer = viewModel::checkPortalConnection,
                                onToggleTheme = {
                                    viewModel.setThemePreference(
                                        if (useDarkTheme) ThemePreference.LIGHT else ThemePreference.DARK
                                    )
                                },
                                onOpenSettings = { showSettingsSheet = true },
                                onToggleScreenPinning = viewModel::updateScreenPinning,
                                onToggleSecureFlag = viewModel::updateSecureFlag,
                                onToggleKeepScreenOn = viewModel::updateKeepScreenOn,
                                onToggleAntiCopy = viewModel::updateAntiCopy,
                            )
                        }

                        AppScreen.EXAM -> {
                            ExamBrowserScreen(
                                settings = settings,
                                telemetry = telemetry,
                                session = examSession,
                                isAllowedUrl = viewModel::isAllowedUrl,
                                onPageStarted = viewModel::onPageStarted,
                                onPageFinished = viewModel::onPageFinished,
                                onProgressChanged = viewModel::onProgressChanged,
                                onNavigationStateChanged = viewModel::onNavigationStateChanged,
                                onWebError = viewModel::onWebError,
                                onSslError = viewModel::onSslError,
                                onBlockedUrl = viewModel::onBlockedExternalUrl,
                                onDismissBlockedMessage = viewModel::dismissBlockedMessage,
                                onDismissFocusWarning = viewModel::dismissFocusWarning,
                                onDismissSslError = viewModel::dismissSslError,
                                onToggleImmersive = viewModel::toggleImmersiveMode,
                                onSetLockTaskActive = viewModel::setLockTaskActive,
                                onExamPaused = viewModel::onExamPaused,
                                onExamResumed = viewModel::onExamResumed,
                                onRequestExit = { showExitDialog = true },
                            )
                        }
                    }
                }

                if (showSettingsSheet) {
                    SettingsBottomSheet(
                        settings = settings,
                        onDismiss = { showSettingsSheet = false },
                        onUpdateUrl = { url ->
                            viewModel.updatePortalUrl(url)
                        },
                        onResetUrl = viewModel::resetPortalUrl,
                        onUpdatePin = viewModel::updateSupervisorPin,
                        onToggleGoogleForms = viewModel::updateAllowGoogleForms,
                        onToggleBottomBar = viewModel::updateShowBottomBar,
                        onSelectTheme = viewModel::setThemePreference,
                    )
                }

                if (showExitDialog && currentScreen == AppScreen.EXAM) {
                    ExitExamDialog(
                        session = examSession,
                        requiredPin = settings.supervisorPin,
                        onDismiss = { showExitDialog = false },
                        onConfirmExit = {
                            showExitDialog = false
                            viewModel.exitExamSession()
                        },
                    )
                }
            }
        }
    }
}
