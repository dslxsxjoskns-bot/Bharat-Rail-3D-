package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.RailwayViewModel
import com.example.game.model.CameraMode
import com.example.game.model.GamePhase
import com.example.game.model.RouteDefinitions

@Composable
fun RailwayApp(viewModel: RailwayViewModel = viewModel()) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val lifecycleOwner = LocalLifecycleOwner.current

  DisposableEffect(lifecycleOwner, viewModel) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE -> viewModel.onAppPaused(true)
        Lifecycle.Event.ON_RESUME -> viewModel.onAppPaused(false)
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  // Handle back button smoothly inside active gameplay & overlays
  BackHandler(enabled = state.phase != GamePhase.HOME) {
    when (state.phase) {
      GamePhase.PLAYING, GamePhase.BOARDING -> viewModel.pause()
      GamePhase.PAUSED -> viewModel.resume()
      GamePhase.COMPLETED, GamePhase.GAME_OVER -> viewModel.goHome()
      GamePhase.HOME -> Unit
    }
  }

  val routeAccent = RouteDefinitions.routes.getOrNull(state.selectedRouteIndex)?.accentColor
    ?: com.example.ui.theme.SignalYellow

  Box(modifier = Modifier.fillMaxSize()) {
    // Persistent full-screen live 3D OpenGL ES 2.0 railway world
    Railway3DView(
      engine = viewModel.engine,
      onFrameTick = viewModel::onFrameTick,
      modifier = Modifier.fillMaxSize(),
    )

    // Subtle locomotive windshield frame when in first-person CAB view
    if (state.phase != GamePhase.HOME && state.cameraMode == CameraMode.CAB) {
      CabWindshieldOverlay(accentColor = routeAccent)
    }

    // Active UI phase overlay
    when (state.phase) {
      GamePhase.HOME -> HomeOverlay(
        state = state,
        onSelectRoute = viewModel::selectRoute,
        onSelectLoco = viewModel::selectLoco,
        onToggleMute = viewModel::toggleMute,
        onStart = viewModel::startJourney,
      )

      GamePhase.PLAYING -> DrivingHud(
        state = state,
        onThrottleChange = viewModel::setThrottle,
        onBrakeChange = viewModel::setBrake,
        onEmergencyToggle = viewModel::toggleEmergencyBrake,
        onSwitchTrack = viewModel::switchTrack,
        onHornChange = viewModel::setHornActive,
        onCycleCamera = viewModel::cycleCamera,
        onToggleHeadlight = viewModel::toggleHeadlight,
        onToggleMute = viewModel::toggleMute,
        onPause = viewModel::pause,
      )

      GamePhase.BOARDING -> {
        DrivingHud(
          state = state,
          onThrottleChange = viewModel::setThrottle,
          onBrakeChange = viewModel::setBrake,
          onEmergencyToggle = viewModel::toggleEmergencyBrake,
          onSwitchTrack = viewModel::switchTrack,
          onHornChange = viewModel::setHornActive,
          onCycleCamera = viewModel::cycleCamera,
          onToggleHeadlight = viewModel::toggleHeadlight,
          onToggleMute = viewModel::toggleMute,
          onPause = viewModel::pause,
        )
        BoardingOverlay(state = state)
      }

      GamePhase.PAUSED -> PauseOverlay(
        onResume = viewModel::resume,
        onRestart = viewModel::startJourney,
        onDepot = viewModel::goHome,
      )

      GamePhase.COMPLETED -> ResultOverlay(
        state = state,
        isSuccess = true,
        onPrimary = viewModel::nextRouteAndStart,
        onRetry = viewModel::startJourney,
        onDepot = viewModel::goHome,
      )

      GamePhase.GAME_OVER -> ResultOverlay(
        state = state,
        isSuccess = false,
        onPrimary = viewModel::startJourney,
        onRetry = viewModel::startJourney,
        onDepot = viewModel::goHome,
      )
    }
  }
}
