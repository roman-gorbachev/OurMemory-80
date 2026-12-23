package com.gorman.ourmemoryapp.ui.game.ui

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.gorman.ourmemoryapp.R
import com.gorman.ourmemoryapp.domain.game.model.GameProgress
import com.gorman.ourmemoryapp.ui.game.bridge.GameBridgeEncoder
import com.gorman.ourmemoryapp.ui.game.bridge.GameBridgeProtocol
import com.gorman.ourmemoryapp.ui.game.bridge.GameHostConfig
import com.gorman.ourmemoryapp.ui.game.bridge.GameSafeArea
import com.gorman.ourmemoryapp.ui.game.bridge.ParsedBridgeMessage
import com.gorman.ourmemoryapp.ui.game.bridge.VeteranMediaPathHandler
import com.gorman.ourmemoryapp.ui.game.models.GameWebUiState
import com.gorman.ourmemoryapp.ui.game.viewmodels.GameWebViewModel
import com.gorman.ourmemoryapp.ui.theme.LocalDarkTheme
import com.gorman.ourmemoryapp.ui.theme.MemoryNight
import com.gorman.ourmemoryapp.ui.theme.MemoryPaperLow
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GameWebScreen(
    onBackClick: () -> Unit,
    onVeteranOpen: (String) -> Unit,
    onOpenMemoryRoute: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    viewModel: GameWebViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val hostConfig = rememberGameHostConfig()
    val backgroundColor = if (hostConfig.isDarkTheme) MemoryNight else MemoryPaperLow
    val view = LocalView.current
    val currentConfig by rememberUpdatedState(hostConfig)
    val currentActions = rememberUpdatedGameActions(
        onClose = onBackClick,
        onVeteranOpen = onVeteranOpen,
        onOpenMemoryRoute = onOpenMemoryRoute,
        onOpenLeaderboard = onOpenLeaderboard
    )
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    val backController = rememberBackController(onFallbackBack = currentActions.onClose)
    val sendToWeb = rememberWebSender { webViewRef }

    GameWebEffects(
        uiState = uiState,
        reloadNonce = reloadNonce,
        hostConfig = hostConfig,
        progress = progress,
        backController = backController,
        onTimeout = viewModel::onLoadFailed,
        sendToWeb = sendToWeb
    )

    val webAlpha by animateFloatAsState(
        targetValue = if (uiState == GameWebUiState.Ready) VISIBLE_ALPHA else HIDDEN_ALPHA,
        label = "gameWebAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        if (uiState != GameWebUiState.Error) {
            GameWebViewContainer(
                reloadNonce = reloadNonce,
                backgroundArgb = backgroundColor.toArgb(),
                mediaPathHandler = rememberMediaPathHandler(viewModel),
                onWebViewReady = { webViewRef = it },
                onIncomingMessage = { raw ->
                    handleIncomingBridgeMessage(
                        raw = raw,
                        context = BridgeMessageContext(
                            config = currentConfig,
                            view = view,
                            viewModel = viewModel,
                            backController = backController,
                            actions = currentActions,
                            sendToWeb = sendToWeb
                        )
                    )
                },
                onRenderGone = viewModel::onLoadFailed,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(webAlpha)
            )
        }
        if (uiState == GameWebUiState.Loading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
        if (uiState == GameWebUiState.Error) {
            GameErrorContent(
                onRetry = {
                    webViewRef = null
                    reloadNonce += 1
                    viewModel.onRetry()
                },
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun rememberWebSender(webViewProvider: () -> WebView?): (String) -> Unit {
    val provider by rememberUpdatedState(webViewProvider)
    return remember {
        val sender: (String) -> Unit = { envelopeJson ->
            val target = provider()
            target?.post {
                target.evaluateJavascript(GameBridgeEncoder.buildReceiveJsCall(envelopeJson), null)
            }
        }
        sender
    }
}

@Composable
private fun rememberMediaPathHandler(viewModel: GameWebViewModel): VeteranMediaPathHandler {
    val context = LocalContext.current
    return remember(context, viewModel) {
        VeteranMediaPathHandler(
            context = context,
            ioDispatcher = viewModel.ioDispatcher,
            resolvePortraitUrl = viewModel::resolvePortraitUrl
        )
    }
}

@Composable
private fun rememberUpdatedGameActions(
    onClose: () -> Unit,
    onVeteranOpen: (String) -> Unit,
    onOpenMemoryRoute: () -> Unit,
    onOpenLeaderboard: () -> Unit
): GameHostActions {
    val close by rememberUpdatedState(onClose)
    val veteran by rememberUpdatedState(onVeteranOpen)
    val route by rememberUpdatedState(onOpenMemoryRoute)
    val leaderboard by rememberUpdatedState(onOpenLeaderboard)
    return remember {
        GameHostActions(
            onClose = { close() },
            onVeteranOpen = { veteran(it) },
            onOpenMemoryRoute = { route() },
            onOpenLeaderboard = { leaderboard() }
        )
    }
}

@Composable
private fun GameWebEffects(
    uiState: GameWebUiState,
    reloadNonce: Int,
    hostConfig: GameHostConfig,
    progress: GameProgress?,
    backController: BackBridgeController,
    onTimeout: () -> Unit,
    sendToWeb: (String) -> Unit
) {
    BackHandler(enabled = uiState == GameWebUiState.Ready) {
        backController.requestBack(sendToWeb)
    }

    LaunchedEffect(uiState, reloadNonce) {
        if (uiState == GameWebUiState.Loading) {
            delay(INIT_TIMEOUT_MILLIS)
            onTimeout()
        }
    }

    LaunchedEffect(hostConfig, uiState) {
        if (uiState == GameWebUiState.Ready) {
            sendToWeb(GameBridgeEncoder.encodeConfigChanged(hostConfig))
        }
    }

    LaunchedEffect(progress, uiState) {
        if (uiState == GameWebUiState.Ready && progress != null) {
            sendToWeb(GameBridgeEncoder.encodeProgressUpdated(progress))
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> sendToWeb(GameBridgeEncoder.encodeLifecycle(false))
                Lifecycle.Event.ON_RESUME -> sendToWeb(GameBridgeEncoder.encodeLifecycle(true))
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

@Composable
private fun rememberBackController(onFallbackBack: () -> Unit): BackBridgeController {
    val scope = rememberCoroutineScope()
    val fallback by rememberUpdatedState(onFallbackBack)
    return remember(scope) {
        BackBridgeController(
            launchTimeout = { requestId, onExpired ->
                scope.launch {
                    delay(BACK_TIMEOUT_MILLIS)
                    onExpired(requestId)
                }
            },
            onFallbackBack = { fallback() }
        )
    }
}

@Composable
private fun rememberGameHostConfig(): GameHostConfig {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val configuration = LocalConfiguration.current
    val insets = WindowInsets.safeDrawing
    val topDp = (insets.getTop(density) / density.density).toInt()
    val bottomDp = (insets.getBottom(density) / density.density).toInt()
    val leftDp = (insets.getLeft(density, layoutDirection) / density.density).toInt()
    val rightDp = (insets.getRight(density, layoutDirection) / density.density).toInt()
    val locale = configuration.locales[0]?.language.orEmpty()
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }
    return remember(isDark, density.fontScale, locale, topDp, bottomDp, leftDp, rightDp, reducedMotion) {
        GameHostConfig(
            isDarkTheme = isDark,
            fontScale = density.fontScale,
            locale = locale,
            safeArea = GameSafeArea(top = topDp, bottom = bottomDp, left = leftDp, right = rightDp),
            reducedMotion = reducedMotion
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun GameWebViewContainer(
    reloadNonce: Int,
    backgroundArgb: Int,
    mediaPathHandler: VeteranMediaPathHandler,
    onWebViewReady: (WebView?) -> Unit,
    onIncomingMessage: (String) -> Unit,
    onRenderGone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnIncoming by rememberUpdatedState(onIncomingMessage)
    val currentOnRenderGone by rememberUpdatedState(onRenderGone)
    val context = LocalContext.current
    val webView = remember(reloadNonce) {
        createConfiguredWebView(
            context = context,
            backgroundArgb = backgroundArgb,
            mediaPathHandler = mediaPathHandler,
            onIncomingMessage = { currentOnIncoming(it) },
            onRenderGone = { currentOnRenderGone() }
        )
    }

    DisposableEffect(webView) {
        onWebViewReady(webView)
        webView.loadUrl(GameBridgeProtocol.GAME_ENTRY_URL)
        onDispose {
            onWebViewReady(null)
            webView.stopLoading()
            webView.destroy()
        }
    }

    AndroidView(
        factory = { webView },
        update = { it.setBackgroundColor(backgroundArgb) },
        modifier = modifier
    )
}

@SuppressLint("SetJavaScriptEnabled")
private fun createConfiguredWebView(
    context: Context,
    backgroundArgb: Int,
    mediaPathHandler: VeteranMediaPathHandler,
    onIncomingMessage: (String) -> Unit,
    onRenderGone: () -> Unit
): WebView {
    val assetsHandler = WebViewAssetLoader.AssetsPathHandler(context)
    val assetLoader = WebViewAssetLoader.Builder()
        .addPathHandler(GameBridgeProtocol.ASSET_PATH_PREFIX) { path ->
            assetsHandler.handle("${GameBridgeProtocol.ASSET_DIRECTORY}/$path")
        }
        .addPathHandler(GameBridgeProtocol.MEDIA_PATH_PREFIX, mediaPathHandler)
        .build()

    return WebView(context).apply {
        setBackgroundColor(backgroundArgb)
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = false
            allowFileAccess = false
            allowContentAccess = false
            javaScriptCanOpenWindowsAutomatically = false
            mediaPlaybackRequiresUserGesture = false
            textZoom = FIXED_TEXT_ZOOM
        }
        webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                !GameBridgeProtocol.isAllowedNavigationUrl(request.url?.toString())

            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                onRenderGone()
                return true
            }
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            WebViewCompat.addWebMessageListener(
                this,
                GameBridgeProtocol.BRIDGE_NAME,
                setOf(GameBridgeProtocol.ALLOWED_ORIGIN)
            ) { _, message, sourceOrigin, isMainFrame, _ ->
                if (isMainFrame && GameBridgeProtocol.isAllowedOrigin(sourceOrigin.toString())) {
                    message.data?.let(onIncomingMessage)
                }
            }
        }
    }
}

private fun handleIncomingBridgeMessage(raw: String, context: BridgeMessageContext) {
    val parsed = GameBridgeProtocol.parseIncoming(raw) as? ParsedBridgeMessage.Valid ?: return
    val envelope = parsed.envelope
    when (envelope.type) {
        GameBridgeProtocol.TYPE_WEB_READY ->
            context.viewModel.onWebReady(context.config, envelope.id, context.sendToWeb)
        GameBridgeProtocol.TYPE_WEB_SAVE_PROGRESS -> {
            val progress = GameBridgeProtocol.parseSaveProgress(envelope) ?: return
            context.viewModel.onSaveProgress(progress, envelope.id, context.sendToWeb)
        }
        GameBridgeProtocol.TYPE_WEB_REQUEST_HEROES -> {
            val ids = GameBridgeProtocol.parseRequestedVeteranIds(envelope)
            context.viewModel.onRequestHeroes(ids, envelope.id, context.sendToWeb)
        }
        GameBridgeProtocol.TYPE_WEB_OPEN_VETERAN ->
            GameBridgeProtocol.parseOpenVeteranId(envelope)?.let(context.actions.onVeteranOpen)
        GameBridgeProtocol.TYPE_WEB_OPEN_MEMORY_ROUTE -> context.actions.onOpenMemoryRoute()
        GameBridgeProtocol.TYPE_WEB_OPEN_LEADERBOARD -> context.actions.onOpenLeaderboard()
        GameBridgeProtocol.TYPE_WEB_BACK_RESULT ->
            context.backController.onResult(envelope.id, GameBridgeProtocol.parseBackHandled(envelope))
        GameBridgeProtocol.TYPE_WEB_CLOSE -> context.actions.onClose()
        GameBridgeProtocol.TYPE_WEB_HAPTIC -> performHaptic(context.view, GameBridgeProtocol.parseHapticKind(envelope))
    }
}

private fun performHaptic(view: View, kind: String?) {
    val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        when (kind) {
            GameBridgeProtocol.HAPTIC_SUCCESS -> HapticFeedbackConstants.CONFIRM
            GameBridgeProtocol.HAPTIC_ERROR -> HapticFeedbackConstants.REJECT
            else -> HapticFeedbackConstants.CLOCK_TICK
        }
    } else {
        when (kind) {
            GameBridgeProtocol.HAPTIC_ERROR -> HapticFeedbackConstants.LONG_PRESS
            else -> HapticFeedbackConstants.VIRTUAL_KEY
        }
    }
    view.performHapticFeedback(constant)
}

@Composable
private fun GameErrorContent(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ERROR_SPACING),
        modifier = modifier.padding(ERROR_PADDING)
    ) {
        Text(
            text = stringResource(R.string.game_load_error_msg),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Button(onClick = onRetry) {
            Text(text = stringResource(R.string.retry))
        }
    }
}

private fun isReducedMotionEnabled(context: Context): Boolean {
    val scale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        DEFAULT_ANIMATOR_SCALE
    )
    return scale == ZERO_ANIMATOR_SCALE
}

private class BackBridgeController(
    private val launchTimeout: (String, (String) -> Unit) -> Job,
    private val onFallbackBack: () -> Unit
) {
    private var sequence = 0
    private var pendingId: String? = null
    private var timeoutJob: Job? = null

    fun requestBack(sendToWeb: (String) -> Unit) {
        val requestId = "h_${++sequence}"
        pendingId = requestId
        timeoutJob?.cancel()
        sendToWeb(GameBridgeEncoder.encodeBackPressed(requestId))
        timeoutJob = launchTimeout(requestId) { expiredId ->
            if (pendingId == expiredId) {
                pendingId = null
                onFallbackBack()
            }
        }
    }

    fun onResult(requestId: String?, handled: Boolean) {
        if (requestId == null || requestId != pendingId) return
        pendingId = null
        timeoutJob?.cancel()
        if (!handled) onFallbackBack()
    }
}

private data class GameHostActions(
    val onClose: () -> Unit,
    val onVeteranOpen: (String) -> Unit,
    val onOpenMemoryRoute: () -> Unit,
    val onOpenLeaderboard: () -> Unit
)

private data class BridgeMessageContext(
    val config: GameHostConfig,
    val view: View,
    val viewModel: GameWebViewModel,
    val backController: BackBridgeController,
    val actions: GameHostActions,
    val sendToWeb: (String) -> Unit
)

private const val FIXED_TEXT_ZOOM = 100
private const val INIT_TIMEOUT_MILLIS = 5000L
private const val BACK_TIMEOUT_MILLIS = 300L
private const val VISIBLE_ALPHA = 1f
private const val HIDDEN_ALPHA = 0f
private const val DEFAULT_ANIMATOR_SCALE = 1f
private const val ZERO_ANIMATOR_SCALE = 0f
private val ERROR_SPACING = 16.dp
private val ERROR_PADDING = 24.dp
