package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.game.audio.RailwayAudioEngine
import com.example.game.data.GamePreferencesRepository
import com.example.game.engine.GameEngine
import com.example.game.model.GamePhase
import com.example.game.model.GameUiState
import com.example.game.model.LocomotiveType
import com.example.game.model.TrackLane
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RailwayViewModel(application: Application) : AndroidViewModel(application) {
  private val prefs = GamePreferencesRepository(application)
  val audio = RailwayAudioEngine(application)
  val engine = GameEngine(
    onStationChime = { audio.triggerStationChime() },
    onBonusDing = { audio.triggerBonusDing() },
    onSignalBell = { audio.triggerSignalBell() },
  )

  private val _uiState = MutableStateFlow(GameUiState())
  val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

  private var muted = prefs.isMuted()
  private var lastUiPushMs = 0L
  private var lastPhase = GamePhase.HOME

  init {
    engine.initPreferences(
      best = prefs.getBestScore(),
      locoId = prefs.getSelectedLocoId(),
      completed = prefs.getCompletedRoutes(),
    )
    audio.isMuted = muted
    audio.locoType = engine.loco
    audio.start()
    pushUiState()
  }

  /** Called from the GL frame loop (~60Hz). Runs physics every frame, throttles UI snapshots to ~20Hz. */
  fun onFrameTick(dtSeconds: Float) {
    engine.update(dtSeconds)

    // Keep MediaPlayer audio engine synced to live physics (volatile writes only)
    audio.isPlayingGame = engine.phase == GamePhase.PLAYING || engine.phase == GamePhase.BOARDING
    audio.speedKmh = engine.trainSpeedMps * 3.6f
    audio.throttleNotch = if (engine.phase == GamePhase.PLAYING) uiState.value.throttleNotch else 0
    audio.brakeLevel = if (engine.isBrakingHard) 0.9f else uiState.value.brakeLevel
    audio.hornActive = engine.hornActive
    audio.inTunnel = engine.route.tunnelRanges.any { engine.trainZ in it }
    audio.locoType = engine.loco

    // Save progress on completion / game over transitions
    if (engine.phase != lastPhase) {
      lastPhase = engine.phase
      val snapshot = engine.snapshotUiState(muted)
      if (snapshot.phase == GamePhase.COMPLETED) {
        prefs.markRouteCompleted(engine.route.id)
        prefs.saveBestScore(snapshot.score)
      } else if (snapshot.phase == GamePhase.GAME_OVER) {
        prefs.saveBestScore(snapshot.score)
      }
      _uiState.value = snapshot
      lastUiPushMs = System.currentTimeMillis()
      return
    }

    val now = System.currentTimeMillis()
    if (now - lastUiPushMs >= 50L) {
      lastUiPushMs = now
      _uiState.value = engine.snapshotUiState(muted)
    }
  }

  private fun pushUiState() {
    _uiState.value = engine.snapshotUiState(muted)
  }

  fun selectRoute(index: Int) {
    engine.selectRoute(index)
    pushUiState()
  }

  fun selectLoco(type: LocomotiveType) {
    engine.selectLoco(type)
    prefs.setSelectedLocoId(type.id)
    audio.locoType = type
    pushUiState()
  }

  fun startJourney() {
    engine.startJourney()
    pushUiState()
  }

  fun setThrottle(notch: Int) {
    engine.setThrottle(notch)
    pushUiState()
  }

  fun setBrake(level: Float) {
    engine.setBrake(level)
    pushUiState()
  }

  fun toggleEmergencyBrake() {
    engine.toggleEmergencyBrake()
    pushUiState()
  }

  fun switchTrack(lane: TrackLane) {
    engine.switchTrack(lane)
    pushUiState()
  }

  fun setHornActive(active: Boolean) {
    engine.setHornActive(active)
    audio.hornActive = active
    pushUiState()
  }

  fun cycleCamera() {
    engine.cycleCamera()
    pushUiState()
  }

  fun toggleHeadlight() {
    engine.toggleHeadlight()
    pushUiState()
  }

  fun toggleMute() {
    muted = !muted
    audio.isMuted = muted
    prefs.setMuted(muted)
    pushUiState()
  }

  fun pause() {
    engine.pause()
    pushUiState()
  }

  fun resume() {
    engine.resume()
    pushUiState()
  }

  fun goHome() {
    engine.goHome()
    pushUiState()
  }

  fun nextRouteAndStart() {
    engine.nextRouteAndStart()
    pushUiState()
  }

  fun onAppPaused(paused: Boolean) {
    audio.appPaused = paused
    if (paused) {
      engine.setHornActive(false)
      audio.hornActive = false
    }
  }

  override fun onCleared() {
    audio.stop()
    super.onCleared()
  }
}
