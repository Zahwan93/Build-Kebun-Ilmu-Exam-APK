package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.R
import com.example.data.DeviceTelemetry
import com.example.data.ExamSettings
import com.example.data.NetworkType
import com.example.ui.ExamSessionState
import com.example.ui.components.KebunLogoBadge
import com.example.ui.formatElapsed
import com.example.ui.theme.BrandBrightEmerald
import com.example.ui.theme.ExamBarBackground
import com.example.ui.theme.ExamBarBorder
import com.example.ui.theme.GoldDarkSecondary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusWarning
import kotlinx.coroutines.delay

private const val ANTI_COPY_JS = """
(function() {
  if (window.__kebunAntiCopyApplied) return;
  window.__kebunAntiCopyApplied = true;
  var style = document.createElement('style');
  style.innerHTML = '* { -webkit-user-select: none !important; user-select: none !important; -webkit-touch-callout: none !important; } input, textarea, [contenteditable="true"] { -webkit-user-select: text !important; user-select: text !important; -webkit-touch-callout: default !important; }';
  if (document.head) { document.head.appendChild(style); }
  document.addEventListener('contextmenu', function(e) {
    var t = e.target;
    if (t && (t.tagName === 'INPUT' || t.tagName === 'TEXTAREA' || t.isContentEditable)) return;
    e.preventDefault();
  }, true);
  document.addEventListener('copy', function(e) {
    var t = e.target;
    if (t && (t.tagName === 'INPUT' || t.tagName === 'TEXTAREA')) return;
    e.preventDefault();
  }, true);
})();
"""

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ExamBrowserScreen(
    settings: ExamSettings,
    telemetry: DeviceTelemetry,
    session: ExamSessionState,
    isAllowedUrl: (String) -> Boolean,
    onPageStarted: (String) -> Unit,
    onPageFinished: (String, String?, Boolean, Boolean) -> Unit,
    onProgressChanged: (Int) -> Unit,
    onNavigationStateChanged: (Boolean, Boolean) -> Unit,
    onWebError: (String) -> Unit,
    onSslError: (String) -> Unit,
    onBlockedUrl: (String) -> Unit,
    onDismissBlockedMessage: () -> Unit,
    onDismissFocusWarning: () -> Unit,
    onDismissSslError: () -> Unit,
    onToggleImmersive: () -> Unit,
    onSetLockTaskActive: (Boolean) -> Unit,
    onExamPaused: () -> Unit,
    onExamResumed: () -> Unit,
    onRequestExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var filePathCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = filePathCallback
        filePathCallback = null
        if (callback == null) return@rememberLauncherForActivityResult
        val uris = if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            when {
                data?.clipData != null -> Array(data.clipData!!.itemCount) { idx ->
                    data.clipData!!.getItemAt(idx).uri
                }
                data?.data != null -> arrayOf(data.data!!)
                else -> null
            }
        } else {
            null
        }
        callback.onReceiveValue(uris)
    }

    // Apply FLAG_SECURE, FLAG_KEEP_SCREEN_ON, and Screen Pinning (Lock Task) during Exam Mode
    DisposableEffect(settings.enableSecureFlag, settings.enableKeepScreenOn, settings.enableScreenPinning) {
        val window = activity?.window
        if (settings.enableSecureFlag) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        if (settings.enableKeepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        if (settings.enableScreenPinning && activity != null) {
            val started = runCatching {
                activity.startLockTask()
                true
            }.getOrDefault(false)
            onSetLockTaskActive(started)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (activity != null) {
                runCatching { activity.stopLockTask() }
            }
            onSetLockTaskActive(false)
        }
    }

    // Handle immersive fullscreen toggle
    LaunchedEffect(session.isImmersive) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (session.isImmersive) {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val window = activity?.window ?: return@onDispose
            val controller = WindowCompat.getInsetsController(window, view)
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Monitor focus loss / app switching
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> onExamPaused()
                Lifecycle.Event.ON_RESUME -> onExamResumed()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Auto-dismiss blocked link toast
    LaunchedEffect(session.blockedDomainMessage) {
        if (session.blockedDomainMessage != null) {
            delay(3200L)
            onDismissBlockedMessage()
        }
    }

    // Safe Back Handling: navigate inside WebView or prompt exit confirmation
    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onRequestExit()
        }
    }

    // Destroy WebView cleanly on exit
    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ExamBarBackground)
            .windowInsetsPadding(WindowInsets.ime),
    ) {
        // Collapsible / Compact Top Exam Status Bar
        AnimatedVisibility(
            visible = !session.isImmersive,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            ExamTopStatusBar(
                telemetry = telemetry,
                elapsedSeconds = session.elapsedSeconds,
                isLockActive = session.isLockTaskActive || settings.enableScreenPinning,
                focusLostCount = session.focusLostCount,
                onRefresh = { webViewRef?.reload() },
                onToggleImmersive = onToggleImmersive,
                onExitClick = onRequestExit,
            )
        }

        // Loading progress indicator
        if (session.isLoading && session.progress < 100) {
            LinearProgressIndicator(
                progress = { (session.progress / 100f).coerceIn(0.05f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = BrandBrightEmerald,
                trackColor = ExamBarBorder,
            )
        }

        // Main WebView Container
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.White),
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("exam_webview"),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        val wv = this
                        wv.setBackgroundColor(android.graphics.Color.WHITE)
                        wv.settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            loadWithOverviewMode = true
                            useWideViewPort = true
                            builtInZoomControls = true
                            displayZoomControls = false
                            setSupportZoom(true)
                            setSupportMultipleWindows(false)
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            allowFileAccess = false
                            allowContentAccess = true
                            cacheMode = WebSettings.LOAD_DEFAULT
                            userAgentString = "$userAgentString KebunIlmuExamBrowser/1.0"
                        }

                        CookieManager.getInstance().apply {
                            setAcceptCookie(true)
                            setAcceptThirdPartyCookies(wv, true)
                        }

                        if (settings.enableAntiCopy) {
                            isLongClickable = false
                            setOnLongClickListener { true }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): Boolean {
                                val targetUrl = request?.url?.toString() ?: return false
                                return if (isAllowedUrl(targetUrl)) {
                                    false
                                } else {
                                    onBlockedUrl(targetUrl)
                                    true
                                }
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                if (url != null) onPageStarted(url)
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                if (settings.enableAntiCopy) {
                                    view?.evaluateJavascript(ANTI_COPY_JS, null)
                                }
                                onPageFinished(
                                    url ?: settings.portalUrl,
                                    view?.title,
                                    view?.canGoBack() ?: false,
                                    view?.canGoForward() ?: false,
                                )
                            }

                            override fun doUpdateVisitedHistory(
                                view: WebView?,
                                url: String?,
                                isReload: Boolean,
                            ) {
                                super.doUpdateVisitedHistory(view, url, isReload)
                                onNavigationStateChanged(
                                    view?.canGoBack() ?: false,
                                    view?.canGoForward() ?: false,
                                )
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?,
                            ) {
                                super.onReceivedError(view, request, error)
                                if (request?.isForMainFrame == true) {
                                    onWebError(
                                        error?.description?.toString()?.takeIf { it.isNotBlank() }
                                            ?: "Gagal memuat halaman ujian. Periksa koneksi internet Anda."
                                    )
                                }
                            }

                            override fun onReceivedHttpError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                errorResponse: WebResourceResponse?,
                            ) {
                                super.onReceivedHttpError(view, request, errorResponse)
                                if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 200) >= 500) {
                                    onWebError("Server sedang mengalami gangguan (kode ${errorResponse?.statusCode}).")
                                }
                            }

                            override fun onReceivedSslError(
                                view: WebView?,
                                handler: SslErrorHandler?,
                                error: SslError?,
                            ) {
                                // Strict security: never bypass invalid SSL certificates
                                handler?.cancel()
                                onSslError("Sertifikat keamanan halaman tidak valid. Koneksi dibatalkan demi keamanan ujian.")
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                super.onProgressChanged(view, newProgress)
                                onProgressChanged(newProgress)
                            }

                            override fun onShowFileChooser(
                                webView: WebView?,
                                callback: ValueCallback<Array<Uri>>?,
                                params: FileChooserParams?,
                            ): Boolean {
                                filePathCallback?.onReceiveValue(null)
                                filePathCallback = callback
                                val intent = runCatching { params?.createIntent() }.getOrNull()
                                    ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                                        addCategory(Intent.CATEGORY_OPENABLE)
                                        type = "*/*"
                                    }
                                return try {
                                    fileChooserLauncher.launch(intent)
                                    true
                                } catch (e: Exception) {
                                    filePathCallback?.onReceiveValue(null)
                                    filePathCallback = null
                                    false
                                }
                            }
                        }

                        loadUrl(settings.portalUrl)
                        webViewRef = this
                    }
                },
                update = { wv ->
                    if (settings.enableAntiCopy) {
                        wv.isLongClickable = false
                        wv.setOnLongClickListener { true }
                    } else {
                        wv.isLongClickable = true
                        wv.setOnLongClickListener(null)
                    }
                },
            )

            // Floating restore button when immersive fullscreen is active
            if (session.isImmersive) {
                Surface(
                    onClick = onToggleImmersive,
                    color = ExamBarBackground.copy(alpha = 0.86f),
                    shape = CircleShape,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(12.dp)
                        .border(1.dp, ExamBarBorder, CircleShape)
                        .testTag("exit_immersive_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FullscreenExit,
                            contentDescription = stringResource(R.string.cd_fullscreen),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = formatElapsed(session.elapsedSeconds),
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandBrightEmerald,
                        )
                    }
                }
            }

            // Focus loss warning banner
            androidx.compose.animation.AnimatedVisibility(
                visible = session.showFocusWarningBanner,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(12.dp),
            ) {
                Surface(
                    color = Color(0xFF451A03),
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, StatusWarning.copy(alpha = 0.7f), RoundedCornerShape(16.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = GoldDarkSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Peringatan Fokus (${session.focusLostCount}x)",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                            )
                            Text(
                                text = "Anda terdeteksi keluar dari layar ujian. Harap tetap fokus.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                        }
                        IconButton(onClick = onDismissFocusWarning) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Tutup peringatan",
                                tint = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Blocked external URL banner
            androidx.compose.animation.AnimatedVisibility(
                visible = session.blockedDomainMessage != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(14.dp),
            ) {
                Surface(
                    color = Color(0xFF2B0F12),
                    shape = CircleShape,
                    shadowElevation = 6.dp,
                    modifier = Modifier.border(1.dp, StatusDanger.copy(alpha = 0.6f), CircleShape),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = null,
                            tint = Color(0xFFFCA5A5),
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = session.blockedDomainMessage ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Offline / Error Overlay
            if (session.errorMessage != null || session.sslErrorMessage != null) {
                val message = session.sslErrorMessage ?: session.errorMessage ?: "Terjadi kesalahan."
                val isSsl = session.sslErrorMessage != null
                WebErrorOverlay(
                    message = message,
                    isSslError = isSsl,
                    onRetry = {
                        onDismissSslError()
                        webViewRef?.loadUrl(settings.portalUrl)
                    },
                    onExit = onRequestExit,
                )
            }
        }

        // Bottom Exam Control Bar
        AnimatedVisibility(
            visible = settings.showBottomBar && !session.isImmersive,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            ExamBottomBar(
                canGoBack = session.canGoBack,
                canGoForward = session.canGoForward,
                currentUrl = session.currentUrl,
                onBack = { webViewRef?.goBack() },
                onForward = { webViewRef?.goForward() },
                onHome = { webViewRef?.loadUrl(settings.portalUrl) },
                onReload = { webViewRef?.reload() },
                onExit = onRequestExit,
            )
        }
    }
}

@Composable
private fun ExamTopStatusBar(
    telemetry: DeviceTelemetry,
    elapsedSeconds: Long,
    isLockActive: Boolean,
    focusLostCount: Int,
    onRefresh: () -> Unit,
    onToggleImmersive: () -> Unit,
    onExitClick: () -> Unit,
) {
    Surface(
        color = ExamBarBackground,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Brand logo & shield
                KebunLogoBadge(
                    size = 34.dp,
                    shape = RoundedCornerShape(10.dp),
                    backgroundColor = Color.White,
                    borderColor = BrandBrightEmerald.copy(alpha = 0.6f),
                    borderWidth = 1.dp,
                    innerPadding = 3.dp,
                )
                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = "Kebun Ilmu",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isLockActive) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = stringResource(R.string.cd_security_shield),
                                tint = BrandBrightEmerald,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        if (focusLostCount > 0) {
                            Surface(
                                color = StatusWarning.copy(alpha = 0.25f),
                                shape = CircleShape,
                            ) {
                                Text(
                                    text = "!$focusLostCount",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = GoldDarkSecondary,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }

                    // Live telemetry strip
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Timer
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = BrandBrightEmerald,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = formatElapsed(elapsedSeconds),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontSize = 10.sp,
                                ),
                                color = Color.White.copy(alpha = 0.9f),
                            )
                        }

                        // Network dot + icon
                        val netIcon = when (telemetry.networkType) {
                            NetworkType.WIFI -> Icons.Rounded.Wifi
                            NetworkType.CELLULAR -> Icons.Rounded.SignalCellularAlt
                            NetworkType.ETHERNET -> Icons.Rounded.Wifi
                            NetworkType.OFFLINE -> Icons.Rounded.WifiOff
                        }
                        Icon(
                            imageVector = netIcon,
                            contentDescription = telemetry.networkType.label,
                            tint = if (telemetry.networkType.isOnline) BrandBrightEmerald else Color(0xFFF87171),
                            modifier = Modifier.size(13.dp),
                        )

                        // Battery
                        val battColor = when {
                            telemetry.isCharging -> BrandBrightEmerald
                            telemetry.batteryPercent >= 25 -> Color.White.copy(alpha = 0.85f)
                            telemetry.batteryPercent >= 15 -> GoldDarkSecondary
                            else -> Color(0xFFF87171)
                        }
                        val battIcon = when {
                            telemetry.isCharging -> Icons.Rounded.BatteryChargingFull
                            telemetry.batteryPercent >= 80 -> Icons.Rounded.BatteryFull
                            telemetry.batteryPercent >= 20 -> Icons.Rounded.BatteryStd
                            else -> Icons.Rounded.BatteryAlert
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = battIcon,
                                contentDescription = null,
                                tint = battColor,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "${telemetry.batteryPercent}%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontSize = 10.sp,
                                ),
                                color = battColor,
                            )
                        }
                    }
                }

                // Action buttons (48dp touch targets!)
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("exam_refresh_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(
                    onClick = onToggleImmersive,
                    modifier = Modifier.testTag("exam_fullscreen_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = stringResource(R.string.cd_fullscreen),
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(21.dp),
                    )
                }

                IconButton(
                    onClick = onExitClick,
                    modifier = Modifier.testTag("exam_exit_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                        contentDescription = stringResource(R.string.cd_exit_exam),
                        tint = Color(0xFFFCA5A5),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(ExamBarBorder),
            )
        }
    }
}

@Composable
private fun ExamBottomBar(
    canGoBack: Boolean,
    canGoForward: Boolean,
    currentUrl: String,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onReload: () -> Unit,
    onExit: () -> Unit,
) {
    Surface(
        color = ExamBarBackground,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(ExamBarBorder),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onBack,
                    enabled = canGoBack,
                    modifier = Modifier.testTag("exam_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = if (canGoBack) Color.White else Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(21.dp),
                    )
                }

                IconButton(
                    onClick = onForward,
                    enabled = canGoForward,
                    modifier = Modifier.testTag("exam_forward_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = stringResource(R.string.cd_forward),
                        tint = if (canGoForward) Color.White else Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(21.dp),
                    )
                }

                // Secure host chip
                val hostLabel = remember(currentUrl) {
                    runCatching { Uri.parse(currentUrl).host ?: "lmskebunilmu.github.io" }
                        .getOrDefault("lmskebunilmu.github.io")
                }
                Surface(
                    color = ExamBarBorder.copy(alpha = 0.65f),
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                        .clickable(onClick = onReload),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = BrandBrightEmerald,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = hostLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontSize = 10.sp,
                            ),
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                IconButton(
                    onClick = onHome,
                    modifier = Modifier.testTag("exam_home_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = stringResource(R.string.cd_home_lms),
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(21.dp),
                    )
                }

                IconButton(
                    onClick = onExit,
                    modifier = Modifier.testTag("exam_bottom_exit_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                        contentDescription = stringResource(R.string.cd_exit_exam),
                        tint = Color(0xFFFCA5A5),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun WebErrorOverlay(
    message: String,
    isSslError: Boolean,
    onRetry: () -> Unit,
    onExit: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        if (isSslError) StatusDanger.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isSslError) Icons.Rounded.Security else Icons.Rounded.WifiOff,
                    contentDescription = null,
                    tint = if (isSslError) StatusDanger else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(36.dp),
                )
            }

            Text(
                text = if (isSslError) "Koneksi Tidak Aman" else "Tidak Dapat Memuat Halaman",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onExit,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Kembali")
                }
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_reload))
                }
            }
        }
    }
}
