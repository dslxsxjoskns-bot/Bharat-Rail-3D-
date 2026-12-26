package com.example.game.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.game.engine.Rgb

enum class LocomotiveType(
  val id: String,
  val displayName: String,
  val shortTag: String,
  val subtitle: String,
  val maxSpeedKmh: Float,
  val accelFactor: Float,
  val brakeFactor: Float,
  val primaryColor: Color,
  val stripeColor: Color,
  val coachCount: Int,
  val isElectric: Boolean,
) {
  WAP7(
    id = "wap7",
    displayName = "WAP-7 Rajdhani",
    shortTag = "WAP-7",
    subtitle = "Electric · LHB Express",
    maxSpeedKmh = 135f,
    accelFactor = 1.05f,
    brakeFactor = 1.05f,
    primaryColor = Color(0xFFF2F5F9),
    stripeColor = Color(0xFFD32F2F),
    coachCount = 5,
    isElectric = true,
  ),
  VANDE_BHARAT(
    id = "vande_bharat",
    displayName = "Vande Bharat",
    shortTag = "VB-18",
    subtitle = "EMU · High-Speed Bullet",
    maxSpeedKmh = 160f,
    accelFactor = 1.38f,
    brakeFactor = 1.28f,
    primaryColor = Color(0xFFFFFFFF),
    stripeColor = Color(0xFF1565C0),
    coachCount = 6,
    isElectric = true,
  ),
  WDP4D(
    id = "wdp4d",
    displayName = "WDP-4D Konkan",
    shortTag = "WDP-4D",
    subtitle = "Diesel-Electric · Heavy",
    maxSpeedKmh = 115f,
    accelFactor = 0.88f,
    brakeFactor = 0.92f,
    primaryColor = Color(0xFF00798C),
    stripeColor = Color(0xFFFFC107),
    coachCount = 5,
    isElectric = false,
  ),
}

enum class SignalAspect(val label: String, val speedLimitKmh: Float) {
  GREEN("CLEAR", 160f),
  YELLOW("CAUTION", 75f),
  RED("STOP", 0f),
}

enum class CameraMode(val label: String) {
  CHASE("CHASE"),
  CAB("CAB"),
  RAILFAN("HERO"),
}

enum class GamePhase {
  HOME,
  PLAYING,
  PAUSED,
  BOARDING,
  COMPLETED,
  GAME_OVER,
}

enum class TrackLane(val xOffset: Float) {
  LEFT(-2.35f),
  RIGHT(2.35f),
}

@Immutable
data class RouteAtmosphere(
  val skyTop: Rgb,
  val skyMid: Rgb,
  val skyHorizon: Rgb,
  val sunColor: Rgb,
  val sunPosX: Float,
  val sunPosY: Float,
  val sunGlow: Float,
  val sunDirX: Float,
  val sunDirY: Float,
  val sunDirZ: Float,
  val skyAmbient: Rgb,
  val groundAmbient: Rgb,
  val fogColor: Rgb,
  val fogStart: Float,
  val fogEnd: Float,
  val terrainMain: Rgb,
  val terrainBand: Rgb,
  val hillColor: Rgb,
  val hillFarColor: Rgb,
  val foliageDark: Rgb,
  val foliageLight: Rgb,
  val usePalms: Boolean,
  val isDuskOrNight: Boolean,
)

@Immutable
data class StationDef(
  val name: String,
  val code: String,
  val distanceZ: Float,
  val platformSide: Int, // -1 left, +1 right
)

@Immutable
data class RouteDef(
  val id: String,
  val seed: Int,
  val name: String,
  val subtitle: String,
  val distanceLabel: String,
  val totalDistanceM: Float,
  val stations: List<StationDef>,
  val atmosphere: RouteAtmosphere,
  val bridgeRanges: List<ClosedFloatingPointRange<Float>>,
  val tunnelRanges: List<ClosedFloatingPointRange<Float>>,
  val accentColor: Color,
)

data class SignalEvent(
  val id: Int,
  val distanceZ: Float,
  val lane: TrackLane,
  var aspect: SignalAspect,
  var passed: Boolean = false,
  var penaltyApplied: Boolean = false,
)

data class TurnoutEvent(
  val id: Int,
  val startZ: Float,
  val endZ: Float,
  val blockedLane: TrackLane,
  val isOncomingHazard: Boolean,
  var cleared: Boolean = false,
)

data class WhistleBoardEvent(
  val id: Int,
  val distanceZ: Float,
  var blown: Boolean = false,
  var passed: Boolean = false,
  val hasLevelCrossing: Boolean = true,
)

data class OncomingTrain(
  val id: Int,
  var z: Float,
  val lane: TrackLane,
  val speedMps: Float,
  val isFreight: Boolean,
  var hornTriggered: Boolean = false,
  var passedPlayer: Boolean = false,
)

@Immutable
data class HudBanner(
  val message: String,
  val subMessage: String,
  val isPositive: Boolean,
  val isWarning: Boolean,
  val timestampMs: Long,
)

@Immutable
data class GameUiState(
  val phase: GamePhase = GamePhase.HOME,
  val selectedRouteIndex: Int = 0,
  val selectedLoco: LocomotiveType = LocomotiveType.WAP7,
  val speedKmh: Float = 0f,
  val speedLimitKmh: Float = 130f,
  val throttleNotch: Int = 0, // 0..5
  val brakeLevel: Float = 0f, // 0..1
  val emergencyBrake: Boolean = false,
  val currentLane: TrackLane = TrackLane.LEFT,
  val targetLane: TrackLane = TrackLane.LEFT,
  val isSwitchingTrack: Boolean = false,
  val switchWarningText: String? = null,
  val currentSignal: SignalAspect = SignalAspect.GREEN,
  val nextStationName: String = "",
  val nextStationCode: String = "",
  val distanceToStationM: Float = 0f,
  val stationProgressIndex: Int = 0,
  val totalStops: Int = 0,
  val inStopZone: Boolean = false,
  val boardingProgress: Float = 0f,
  val routeProgress: Float = 0f,
  val score: Int = 0,
  val bestScore: Int = 0,
  val perfectStops: Int = 0,
  val whistlesBlown: Int = 0,
  val topSpeedKmh: Float = 0f,
  val safetyPercent: Int = 100,
  val starsEarned: Int = 0,
  val endReason: String = "",
  val cameraMode: CameraMode = CameraMode.CHASE,
  val headlightOn: Boolean = true,
  val isHornActive: Boolean = false,
  val isMuted: Boolean = false,
  val whistlePromptActive: Boolean = false,
  val banner: HudBanner? = null,
  val overspeeding: Boolean = false,
  val inTunnel: Boolean = false,
  val onBridge: Boolean = false,
  val completedRouteIds: Set<String> = emptySet(),
)
