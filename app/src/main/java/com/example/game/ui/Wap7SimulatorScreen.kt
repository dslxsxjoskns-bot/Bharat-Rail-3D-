package com.example.game.ui

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.view.View
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.game.audio.RailwayAudioEngine
import com.example.game.audio.Wap7AudioBridge
import com.example.game.data.GamePreferencesRepository

private const val SIMULATOR_ASSET_URL = "file:///android_asset/wap7_sim.html"
private const val SIMULATOR_BG_HEX = "#080c14"

/**
 * Full-screen offline WebView host for the WAP-7 30594 Push-Pull 3D simulator,
 * wired to the native MediaPlayer-based [RailwayAudioEngine] and Android TTS.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Wap7SimulatorScreen(modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val density = LocalDensity.current
  val layoutDirection = LocalLayoutDirection.current

  val bridge = remember(context) {
    val prefs = GamePreferencesRepository(context)
    val audio = RailwayAudioEngine(context)
    Wap7AudioBridge(context, audio, prefs)
  }

  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var pageLoaded by remember { mutableStateOf(false) }

  // Convert exact system-bar & display-cutout insets to CSS px (dp) for the WebView HUD
  val safeInsets = WindowInsets.safeDrawing
  val insetTopDp = with(density) { safeInsets.getTop(this).toDp().value }
  val insetBottomDp = with(density) { safeInsets.getBottom(this).toDp().value }
  val insetLeftDp = with(density) { safeInsets.getLeft(this, layoutDirection).toDp().value }
  val insetRightDp = with(density) { safeInsets.getRight(this, layoutDirection).toDp().value }

  LaunchedEffect(pageLoaded, webViewRef, insetTopDp, insetRightDp, insetBottomDp, insetLeftDp) {
    if (pageLoaded) {
      val js = "window.__setSafeInsets && window.__setSafeInsets(" +
        "${insetTopDp.toInt()},${insetRightDp.toInt()},${insetBottomDp.toInt()},${insetLeftDp.toInt()});"
      webViewRef?.evaluateJavascript(js, null)
    }
  }

  // Handle Android Back button by toggling the in-game pause overlay cleanly
  BackHandler(enabled = pageLoaded) {
    webViewRef?.evaluateJavascript(
      "(function(){return window.__androidTogglePause?window.__androidTogglePause():false;})()",
      null,
    )
  }

  DisposableEffect(lifecycleOwner, bridge) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE -> {
          bridge.onAppPaused(true)
          webViewRef?.onPause()
          webViewRef?.pauseTimers()
        }
        Lifecycle.Event.ON_RESUME -> {
          webViewRef?.resumeTimers()
          webViewRef?.onResume()
          bridge.onAppPaused(false)
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      webViewRef?.apply {
        stopLoading()
        removeJavascriptInterface("AndroidAudio")
        destroy()
      }
      webViewRef = null
      bridge.release()
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xFF080C14)),
  ) {
    AndroidView(
      factory = { ctx ->
        WebView(ctx).apply {
          setBackgroundColor(AndroidColor.parseColor(SIMULATOR_BG_HEX))
          setLayerType(View.LAYER_TYPE_HARDWARE, null)
          isHorizontalScrollBarEnabled = false
          isVerticalScrollBarEnabled = false
          overScrollMode = View.OVER_SCROLL_NEVER

          settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            allowContentAccess = false
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
          }

          addJavascriptInterface(bridge, "AndroidAudio")

          webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
              view: WebView?,
              request: WebResourceRequest?,
            ): Boolean {
              val url = request?.url?.toString().orEmpty()
              return !url.startsWith("file:///android_asset/")
            }

            override fun onPageFinished(view: WebView?, url: String?) {
              super.onPageFinished(view, url)
              pageLoaded = true
              val js = "window.__setSafeInsets && window.__setSafeInsets(" +
                "${insetTopDp.toInt()},${insetRightDp.toInt()},${insetBottomDp.toInt()},${insetLeftDp.toInt()});"
              view?.evaluateJavascript(js, null)
            }
          }

          webViewRef = this
          loadUrl(SIMULATOR_ASSET_URL)
        }
      },
      modifier = Modifier
        .fillMaxSize()
        .testTag("wap7_simulator_webview"),
    )
  }
}
