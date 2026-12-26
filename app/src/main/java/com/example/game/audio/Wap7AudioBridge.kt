package com.example.game.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.webkit.JavascriptInterface
import com.example.game.data.GamePreferencesRepository
import com.example.game.model.LocomotiveType
import java.util.Locale

/**
 * Thread-safe @JavascriptInterface bridge connecting the offline WAP-7 30594 3D WebView
 * simulator to the native MediaPlayer-based [RailwayAudioEngine] and Android [TextToSpeech].
 */
class Wap7AudioBridge(
  context: Context,
  private val audio: RailwayAudioEngine,
  private val prefs: GamePreferencesRepository,
) {
  private val appContext = context.applicationContext
  private val mainHandler = Handler(Looper.getMainLooper())

  @Volatile private var muted: Boolean = prefs.isMuted()
  @Volatile private var ttsReady: Boolean = false
  private var tts: TextToSpeech? = null

  init {
    audio.isMuted = muted
    audio.locoType = LocomotiveType.WAP7
    audio.start()
    initTts()
  }

  private fun initTts() {
    try {
      tts = TextToSpeech(appContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
          val lang = Locale.Builder().setLanguage("en").setRegion("IN").build()
          val res = tts?.setLanguage(lang)
          if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.language = Locale.ENGLISH
          }
          tts?.setSpeechRate(0.92f)
          ttsReady = true
        }
      }
    } catch (_: Throwable) {
      ttsReady = false
    }
  }

  @JavascriptInterface
  fun isMuted(): Boolean = muted

  @JavascriptInterface
  fun setMuted(value: Boolean) {
    muted = value
    audio.isMuted = value
    prefs.setMuted(value)
    if (value) {
      audio.hornActive = false
      stopSpeech()
    }
  }

  @JavascriptInterface
  fun setPlaying(playing: Boolean) {
    audio.isPlayingGame = playing
    if (!playing) {
      audio.hornActive = false
    }
  }

  @JavascriptInterface
  fun setHorn(active: Boolean, mode: String?) {
    if (muted) {
      audio.hornActive = false
      return
    }
    audio.hornToneOverride = if (mode == "hi") {
      LocomotiveType.VANDE_BHARAT
    } else {
      LocomotiveType.WAP7
    }
    audio.hornActive = active
  }

  @JavascriptInterface
  fun updateTelemetry(
    speedKmh: Double,
    throttlePct: Double,
    pantoUp: Boolean,
    emergencyBrake: Boolean,
    onBridge: Boolean,
  ) {
    val safeSpeed = if (speedKmh.isFinite()) speedKmh.toFloat().coerceIn(0f, 340f) else 0f
    val safeThrottle = if (throttlePct.isFinite()) throttlePct.toFloat().coerceIn(0f, 100f) else 0f
    audio.locoType = LocomotiveType.WAP7
    audio.speedKmh = safeSpeed
    audio.throttleNotch = if (pantoUp && !emergencyBrake) {
      ((safeThrottle / 100f) * 5f).toInt().coerceIn(0, 5)
    } else {
      0
    }
    audio.brakeLevel = when {
      emergencyBrake && safeSpeed > 2f -> 1f
      !pantoUp && safeSpeed > 10f -> 0.25f
      else -> 0f
    }
    // Slight bridge reverberation boost via acoustic resonance flag
    audio.inTunnel = onBridge
  }

  @JavascriptInterface
  fun onTrackSwitch() {
    if (!muted) {
      audio.triggerBonusDing()
    }
  }

  @JavascriptInterface
  fun onEmergencyBrake() {
    if (!muted) {
      audio.triggerSignalBell()
    }
  }

  @JavascriptInterface
  fun onOncomingPass() {
    if (!muted) {
      audio.triggerBonusDing()
    }
  }

  @JavascriptInterface
  fun onStationChime() {
    if (!muted) {
      audio.triggerStationChime()
    }
  }

  @JavascriptInterface
  fun announceStation(stationName: String?) {
    if (muted) return
    audio.triggerStationChime()
    val clean = stationName
      ?.replace(Regex("[^A-Za-z0-9\\s.,'-]"), "")
      ?.trim()
      ?.take(60)
      .orEmpty()
    if (clean.isEmpty() || !ttsReady) return
    mainHandler.postDelayed({
      if (!muted && !audio.appPaused) {
        try {
          tts?.speak(
            "Attention please. WAP-7 Express is arriving at $clean.",
            TextToSpeech.QUEUE_FLUSH,
            null,
            "station_announce",
          )
        } catch (_: Throwable) {
        }
      }
    }, 520L)
  }

  fun onAppPaused(paused: Boolean) {
    audio.appPaused = paused
    if (paused) {
      audio.hornActive = false
      stopSpeech()
    }
  }

  private fun stopSpeech() {
    mainHandler.removeCallbacksAndMessages(null)
    try {
      tts?.stop()
    } catch (_: Throwable) {
    }
  }

  fun release() {
    stopSpeech()
    audio.stop()
    try {
      tts?.shutdown()
    } catch (_: Throwable) {
    }
    tts = null
    ttsReady = false
  }
}
