package com.example.game.engine

import com.example.game.model.CameraMode
import com.example.game.model.GamePhase
import com.example.game.model.GameUiState
import com.example.game.model.HudBanner
import com.example.game.model.LocomotiveType
import com.example.game.model.OncomingTrain
import com.example.game.model.RouteDef
import com.example.game.model.RouteDefinitions
import com.example.game.model.SignalAspect
import com.example.game.model.SignalEvent
import com.example.game.model.TrackLane
import com.example.game.model.TurnoutEvent
import com.example.game.model.WhistleBoardEvent
import kotlin.math.abs
import kotlin.random.Random

/**
 * Authoritative 60Hz simulation engine for Bharat Rail 3D.
 * Thread-safe snapshot fields allow the OpenGL ES 2.0 renderer to read smooth
 * interpolated state at display refresh rate without lock contention.
 */
class GameEngine(
  private val onStationChime: () -> Unit = {},
  private val onBonusDing: () -> Unit = {},
  private val onSignalBell: () -> Unit = {},
) {
  // Public volatile snapshot read directly by the GL thread
  @Volatile var phase: GamePhase = GamePhase.HOME
    private set
  @Volatile var route: RouteDef = RouteDefinitions.routes.first()
    private set
  @Volatile var loco: LocomotiveType = LocomotiveType.WAP7
    private set
  @Volatile var trainZ: Float = 0f
    private set
  @Volatile var trainLaneX: Float = TrackLane.LEFT.xOffset
    private set
  @Volatile var trainSpeedMps: Float = 0f
    private set
  @Volatile var wheelAngleRad: Float = 0f
    private set
  @Volatile var cameraMode: CameraMode = CameraMode.CHASE
    private set
  @Volatile var headlightOn: Boolean = true
    private set
  @Volatile var hornActive: Boolean = false
    private set
  @Volatile var shakeIntensity: Float = 0f
    private set
  @Volatile var isBrakingHard: Boolean = false
    private set
  @Volatile var attractTime: Float = 0f
    private set
  @Volatile var boardingOpenDoors: Float = 0f
    private set

  // Live world events read by renderer
  @Volatile var signals: List<SignalEvent> = emptyList()
    private set
  @Volatile var turnouts: List<TurnoutEvent> = emptyList()
    private set
  @Volatile var whistleBoards: List<WhistleBoardEvent> = emptyList()
    private set
  @Volatile var oncomingTrains: List<OncomingTrain> = emptyList()
    private set

  // Mutable simulation vars
  private var selectedRouteIndex = 0
  private var throttleNotch = 0
  private var brakeLevel = 0f
  private var emergencyBrake = false
  private var currentLane = TrackLane.LEFT
  @Volatile var targetLane: TrackLane = TrackLane.LEFT
    private set
  private var laneTransitionProgress = 1f
  private var laneStartX = TrackLane.LEFT.xOffset
  private var stationIndex = 0
  private var boardingTimer = 0f
  private var score = 0
  private var bestScore = 0
  private var perfectStops = 0
  private var whistlesBlown = 0
  private var topSpeedKmh = 0f
  private var safetyPercent = 100
  private var overspeedPenaltyTimer = 0f
  private var hornHoldTimer = 0f
  private var banner: HudBanner? = null
  private var endReason = ""
  private var starsEarned = 0
  private var completedRoutes: Set<String> = emptySet()
  private var nextOncomingId = 1
  private var oncomingSpawnCooldown = 10f
  private var rng = Random(42)
  private var missedStationTimer = 0f
  private var redSignalGrace = false

  fun initPreferences(best: Int, locoId: String, completed: Set<String>) {
    bestScore = best
    completedRoutes = completed
    loco = LocomotiveType.entries.find { it.id == locoId } ?: LocomotiveType.WAP7
  }

  fun selectRoute(index: Int) {
    selectedRouteIndex = index.coerceIn(0, RouteDefinitions.routes.lastIndex)
    route = RouteDefinitions.routes[selectedRouteIndex]
  }

  fun selectLoco(type: LocomotiveType) {
    loco = type
  }

  fun startJourney() {
    route = RouteDefinitions.routes[selectedRouteIndex]
    rng = Random(route.seed * 131 + 17)
    phase = GamePhase.PLAYING
    trainZ = 20f
    trainSpeedMps = 4f
    throttleNotch = 2
    brakeLevel = 0f
    emergencyBrake = false
    currentLane = TrackLane.LEFT
    targetLane = TrackLane.LEFT
    trainLaneX = TrackLane.LEFT.xOffset
    laneStartX = TrackLane.LEFT.xOffset
    laneTransitionProgress = 1f
    stationIndex = 0
    boardingTimer = 0f
    boardingOpenDoors = 0f
    score = 0
    perfectStops = 0
    whistlesBlown = 0
    topSpeedKmh = 0f
    safetyPercent = 100
    overspeedPenaltyTimer = 0f
    shakeIntensity = 0f
    endReason = ""
    starsEarned = 0
    missedStationTimer = 0f
    oncomingSpawnCooldown = 5f
    buildRouteEvents()
    showBanner("DEPARTING", "Follow signals & blow horn at W/L boards", positive = true, warning = false)
  }

  private fun buildRouteEvents() {
    val sigList = mutableListOf<SignalEvent>()
    val turnList = mutableListOf<TurnoutEvent>()
    val wbList = mutableListOf<WhistleBoardEvent>()
    var sigId = 1
    var turnId = 1
    var wbId = 1

    var prevZ = 0f
    route.stations.forEachIndexed { idx, st ->
      val segmentLen = st.distanceZ - prevZ
      // Whistle boards & level crossings along segment
      val wbZ1 = prevZ + segmentLen * 0.28f
      val wbZ2 = prevZ + segmentLen * 0.62f
      wbList.add(WhistleBoardEvent(wbId++, wbZ1, hasLevelCrossing = true))
      if (idx > 0) wbList.add(WhistleBoardEvent(wbId++, wbZ2, hasLevelCrossing = idx % 2 == 1))

      // Turnout maintenance hazard zone on one track between stations
      if (segmentLen > 900f) {
        val tStart = prevZ + segmentLen * 0.42f
        val blocked = if (idx % 2 == 0) TrackLane.LEFT else TrackLane.RIGHT
        turnList.add(
          TurnoutEvent(
            id = turnId++,
            startZ = tStart,
            endZ = tStart + 210f,
            blockedLane = blocked,
            isOncomingHazard = false,
          ),
        )
      }

      // Approach signals before every station
      sigList.add(SignalEvent(sigId++, st.distanceZ - 580f, TrackLane.LEFT, SignalAspect.YELLOW))
      sigList.add(SignalEvent(sigId++, st.distanceZ - 580f, TrackLane.RIGHT, SignalAspect.YELLOW))
      sigList.add(SignalEvent(sigId++, st.distanceZ - 260f, TrackLane.LEFT, SignalAspect.GREEN))
      sigList.add(SignalEvent(sigId++, st.distanceZ - 260f, TrackLane.RIGHT, SignalAspect.GREEN))

      prevZ = st.distanceZ
    }

    // Add a couple mid-route green/yellow signals
    sigList.add(SignalEvent(sigId++, 460f, TrackLane.LEFT, SignalAspect.GREEN))
    sigList.add(SignalEvent(sigId++, 460f, TrackLane.RIGHT, SignalAspect.GREEN))
    sigList.sortBy { it.distanceZ }

    signals = sigList
    turnouts = turnList
    whistleBoards = wbList
    oncomingTrains = emptyList()
  }

  fun setThrottle(notch: Int) {
    throttleNotch = notch.coerceIn(0, 5)
    if (throttleNotch > 0 && emergencyBrake) {
      emergencyBrake = false
    }
  }

  fun setBrake(level: Float) {
    brakeLevel = level.coerceIn(0f, 1f)
    if (brakeLevel > 0.25f) {
      // Auto-cut throttle slightly on heavy braking for real driver feel
      if (throttleNotch > 1 && brakeLevel > 0.55f) {
        throttleNotch = 0
      }
    }
  }

  fun toggleEmergencyBrake() {
    emergencyBrake = !emergencyBrake
    if (emergencyBrake) {
      throttleNotch = 0
      brakeLevel = 1f
      shakeIntensity = 0.25f
      showBanner("EMERGENCY BRAKE", "Full air dump engaged", positive = false, warning = true)
    } else {
      brakeLevel = 0f
    }
  }

  fun switchTrack(lane: TrackLane) {
    if (phase != GamePhase.PLAYING) return
    if (targetLane == lane) return
    if (trainSpeedMps < 1f) {
      showBanner("STATIONARY", "Release brakes to clear turnout", positive = false, warning = true)
      return
    }
    laneStartX = trainLaneX
    targetLane = lane
    laneTransitionProgress = 0f
    currentLane = lane
    shakeIntensity = 0.08f
    showBanner("TRACK SWITCH", "Diverging to ${lane.name} line", positive = true, warning = false)
  }

  fun setHornActive(active: Boolean) {
    hornActive = active
    if (active && phase == GamePhase.PLAYING) {
      checkWhistleBonus()
    }
  }

  private fun checkWhistleBonus() {
    val hit = whistleBoards.firstOrNull { wb ->
      !wb.blown && wb.distanceZ - trainZ in -20f..220f
    }
    if (hit != null) {
      hit.blown = true
      whistlesBlown++
      score += 150
      onBonusDing()
      showBanner("WHISTLE BONUS +150", "Level crossing warned!", positive = true, warning = false)
    }
  }

  fun cycleCamera() {
    cameraMode = when (cameraMode) {
      CameraMode.CHASE -> CameraMode.CAB
      CameraMode.CAB -> CameraMode.RAILFAN
      CameraMode.RAILFAN -> CameraMode.CHASE
    }
  }

  fun toggleHeadlight() {
    headlightOn = !headlightOn
  }

  fun pause() {
    if (phase == GamePhase.PLAYING || phase == GamePhase.BOARDING) {
      phase = GamePhase.PAUSED
      hornActive = false
    }
  }

  fun resume() {
    if (phase == GamePhase.PAUSED) {
      phase = if (boardingTimer > 0f) GamePhase.BOARDING else GamePhase.PLAYING
    }
  }

  fun goHome() {
    phase = GamePhase.HOME
    hornActive = false
    throttleNotch = 0
    brakeLevel = 0f
    emergencyBrake = false
    boardingTimer = 0f
    boardingOpenDoors = 0f
  }

  fun nextRouteAndStart() {
    selectRoute((selectedRouteIndex + 1) % RouteDefinitions.routes.size)
    startJourney()
  }

  private fun showBanner(message: String, sub: String, positive: Boolean, warning: Boolean) {
    banner = HudBanner(message, sub, positive, warning, System.currentTimeMillis())
  }

  /** Called every frame by the game loop with clamped dtSeconds (<= 0.05s). */
  fun update(dt: Float) {
    val step = dt.coerceIn(0f, 0.05f)
    attractTime += step
    shakeIntensity = (shakeIntensity - step * 0.85f).coerceAtLeast(0f)

    // Clear old banners after 2.6s
    banner?.let {
      if (System.currentTimeMillis() - it.timestampMs > 2600L) {
        banner = null
      }
    }

    when (phase) {
      GamePhase.HOME -> {
        // Live 3D attract mode: cruise smoothly down the chosen route!
        trainSpeedMps = 22f
        trainZ += trainSpeedMps * step
        if (trainZ > route.totalDistanceM - 400f) trainZ = 50f
        trainLaneX = TrackLane.LEFT.xOffset
        wheelAngleRad += (trainSpeedMps / 0.52f) * step
      }

      GamePhase.PAUSED, GamePhase.COMPLETED, GamePhase.GAME_OVER -> {
        hornActive = false
      }

      GamePhase.BOARDING -> {
        boardingTimer -= step
        boardingOpenDoors = (1f - (boardingTimer / 2.6f)).coerceIn(0f, 1f)
        if (boardingTimer <= 0f) {
          boardingOpenDoors = 0f
          stationIndex++
          if (stationIndex >= route.stations.size) {
            completeJourney()
          } else {
            phase = GamePhase.PLAYING
            throttleNotch = 0
            brakeLevel = 0f
            emergencyBrake = false
            showBanner(
              "ALL ABOARD!",
              "Next stop: ${route.stations[stationIndex].name}",
              positive = true,
              warning = false,
            )
          }
        }
      }

      GamePhase.PLAYING -> updatePlaying(step)
    }
  }

  private fun updatePlaying(step: Float) {
    if (hornActive) {
      hornHoldTimer += step
      if (hornHoldTimer > 0.15f) checkWhistleBonus()
    } else {
      hornHoldTimer = 0f
    }

    val speedKmh = trainSpeedMps * 3.6f
    val activeLimit = computeCurrentSpeedLimit()
    val maxSpeedMps = loco.maxSpeedKmh / 3.6f

    // Physics: notch traction force vs aerodynamic/rolling drag vs dynamic+air brakes
    val tractionAccel = (throttleNotch / 5f) * 3.6f * loco.accelFactor
    val brakeDecel = (if (emergencyBrake) 9.8f else brakeLevel * 6.2f) * loco.brakeFactor
    val dragDecel = 0.08f + trainSpeedMps * 0.022f + (trainSpeedMps * trainSpeedMps) * 0.0007f

    val netAccel = tractionAccel - brakeDecel - dragDecel
    trainSpeedMps = (trainSpeedMps + netAccel * step).coerceIn(0f, maxSpeedMps)
    isBrakingHard = (brakeLevel > 0.55f || emergencyBrake) && trainSpeedMps > 3f

    if (isBrakingHard) {
      shakeIntensity = maxOf(shakeIntensity, 0.035f)
    }

    trainZ += trainSpeedMps * step
    wheelAngleRad += (trainSpeedMps / 0.52f) * step

    val newSpeedKmh = trainSpeedMps * 3.6f
    if (newSpeedKmh > topSpeedKmh) topSpeedKmh = newSpeedKmh

    // Smooth lane transition curve (S-curve turnout glide)
    if (laneTransitionProgress < 1f) {
      val switchRate = (0.65f + (trainSpeedMps / 28f) * 0.65f).coerceIn(0.65f, 1.35f)
      laneTransitionProgress = (laneTransitionProgress + step * switchRate).coerceAtMost(1f)
      val smooth = laneTransitionProgress * laneTransitionProgress * (3f - 2f * laneTransitionProgress)
      trainLaneX = RailMath.lerp(laneStartX, targetLane.xOffset, smooth)
    }

    // Check overspeed penalty
    if (newSpeedKmh > activeLimit + 6f) {
      overspeedPenaltyTimer += step
      if (overspeedPenaltyTimer > 1.2f) {
        overspeedPenaltyTimer = 0f
        safetyPercent = (safetyPercent - 3).coerceAtLeast(10)
        shakeIntensity = 0.1f
        showBanner("OVERSPEED!", "Slow to ${activeLimit.toInt()} km/h", positive = false, warning = true)
      }
    } else {
      overspeedPenaltyTimer = 0f
    }

    // Track distance bonus points while moving safely
    if (newSpeedKmh > 25f && newSpeedKmh <= activeLimit + 6f) {
      score += (newSpeedKmh * step * 0.14f).toInt()
    }

    // Check whistle board missed
    whistleBoards.forEach { wb ->
      if (!wb.passed && trainZ > wb.distanceZ + 18f) {
        wb.passed = true
        if (!wb.blown && wb.hasLevelCrossing) {
          safetyPercent = (safetyPercent - 4).coerceAtLeast(10)
        }
      }
    }

    // Check signal passing
    signals.forEach { sig ->
      if (!sig.passed && trainZ > sig.distanceZ + 4f) {
        sig.passed = true
        if (sig.lane == targetLane && sig.aspect == SignalAspect.YELLOW && newSpeedKmh > 82f) {
          safetyPercent = (safetyPercent - 6).coerceAtLeast(10)
          onSignalBell()
          showBanner("CAUTION VIOLATION", "Keep under 75 km/h at Yellow", positive = false, warning = true)
        } else if (sig.lane == targetLane && sig.aspect == SignalAspect.YELLOW) {
          score += 100
        }
      }
    }

    // Check turnout track-work hazard collision
    turnouts.forEach { t ->
      if (!t.cleared && trainZ >= t.startZ && trainZ <= t.endZ) {
        if (abs(trainLaneX - t.blockedLane.xOffset) < 1.35f) {
          t.cleared = true
          if (trainSpeedMps > 6f) {
            safetyPercent = (safetyPercent - 30).coerceAtLeast(0)
            score = (score - 300).coerceAtLeast(0)
            shakeIntensity = 0.65f
            emergencyBrake = true
            throttleNotch = 0
            brakeLevel = 1f
            trainSpeedMps *= 0.35f
            onSignalBell()
            if (safetyPercent <= 0) {
              triggerGameOver("Track obstruction collision! Switch tracks earlier.")
              return
            }
            showBanner("TRACK WORK HIT!", "Emergency stop — -30% safety", positive = false, warning = true)
          }
        }
      } else if (!t.cleared && trainZ > t.endZ + 10f) {
        t.cleared = true
        score += 200
        onBonusDing()
        showBanner("CLEAR PASS +200", "Turnout navigated safely", positive = true, warning = false)
      }
    }

    // Update oncoming trains on adjacent track
    updateOncomingTrains(step)

    // Check current target station stop zone
    val nextSt = route.stations.getOrNull(stationIndex)
    if (nextSt != null) {
      val dist = nextSt.distanceZ - trainZ
      // In stop zone when within -35m to +75m of platform center
      if (dist in -38f..68f && trainSpeedMps < 0.85f && throttleNotch == 0) {
        val accuracy = abs(dist)
        val bonus: Int
        val title: String
        val sub: String
        if (accuracy <= 18f) {
          bonus = 500
          perfectStops++
          title = "PERFECT STOP! +500"
          sub = "Spot-on at ${nextSt.name}"
        } else if (accuracy <= 42f) {
          bonus = 300
          title = "GOOD STOP! +300"
          sub = "Arrived at ${nextSt.name}"
        } else {
          bonus = 150
          title = "STOPPED +150"
          sub = "Slightly off marker"
        }
        score += bonus
        trainSpeedMps = 0f
        boardingTimer = 2.6f
        boardingOpenDoors = 0.01f
        phase = GamePhase.BOARDING
        onStationChime()
        showBanner(title, sub, positive = true, warning = false)
      } else if (dist < -95f) {
        // Overshot the station!
        missedStationTimer += step
        if (missedStationTimer > 0.4f) {
          missedStationTimer = 0f
          safetyPercent = (safetyPercent - 12).coerceAtLeast(10)
          stationIndex++
          onSignalBell()
          showBanner("STATION OVERSHOT", "Brakes applied too late!", positive = false, warning = true)
          if (stationIndex >= route.stations.size) {
            completeJourney()
          }
        }
      }
    }
  }

  private fun updateOncomingTrains(step: Float) {
    oncomingSpawnCooldown -= step
    if (oncomingSpawnCooldown <= 0f && oncomingTrains.size < 2) {
      val otherLane = if (targetLane == TrackLane.LEFT) TrackLane.RIGHT else TrackLane.LEFT
      val distAhead = 280f + rng.nextFloat() * 140f
      // Don't spawn inside a station stop
      val nearStation = route.stations.any { abs((trainZ + distAhead) - it.distanceZ) < 160f }
      if (!nearStation) {
        val isFreight = rng.nextBoolean()
        oncomingTrains = oncomingTrains + OncomingTrain(
          id = nextOncomingId++,
          z = trainZ + distAhead,
          lane = otherLane,
          speedMps = if (isFreight) 16f else 28f,
          isFreight = isFreight,
        )
        oncomingSpawnCooldown = 14f + rng.nextFloat() * 10f
      } else {
        oncomingSpawnCooldown = 4f
      }
    }

    val remaining = mutableListOf<OncomingTrain>()
    oncomingTrains.forEach { ot ->
      ot.z -= ot.speedMps * step
      if (!ot.passedPlayer && ot.z < trainZ - 12f) {
        ot.passedPlayer = true
        // Subtle aerodynamic whoosh camera shake when passing fast express!
        shakeIntensity = maxOf(shakeIntensity, 0.06f)
      }
      if (ot.z > trainZ - 160f) {
        remaining.add(ot)
      }
    }
    oncomingTrains = remaining
  }

  private fun completeJourney() {
    val safetyBonus = safetyPercent * 5
    score += safetyBonus
    if (score > bestScore) bestScore = score
    completedRoutes = completedRoutes + route.id
    starsEarned = when {
      safetyPercent >= 85 && perfectStops >= 2 -> 3
      safetyPercent >= 65 -> 2
      else -> 1
    }
    endReason = "Completed ${route.name} with $perfectStops perfect stops!"
    phase = GamePhase.COMPLETED
    onStationChime()
  }

  private fun triggerGameOver(reason: String) {
    if (score > bestScore) bestScore = score
    endReason = reason
    starsEarned = 0
    phase = GamePhase.GAME_OVER
    hornActive = false
  }

  fun computeCurrentSignal(): SignalAspect {
    val nextSt = route.stations.getOrNull(stationIndex)
    val aheadHazard = turnouts.firstOrNull {
      !it.cleared && it.blockedLane == targetLane && it.startZ - trainZ in 0f..360f
    }
    if (aheadHazard != null) return SignalAspect.RED
    if (nextSt != null && nextSt.distanceZ - trainZ in 60f..380f) {
      return SignalAspect.YELLOW
    }
    return SignalAspect.GREEN
  }

  fun computeCurrentSpeedLimit(): Float {
    val sig = computeCurrentSignal()
    val sigLimit = when (sig) {
      SignalAspect.GREEN -> loco.maxSpeedKmh
      SignalAspect.YELLOW -> 75f
      SignalAspect.RED -> 55f
    }
    val nextSt = route.stations.getOrNull(stationIndex)
    val stationLimit = if (nextSt != null && nextSt.distanceZ - trainZ in -20f..220f) 65f else loco.maxSpeedKmh
    return minOf(loco.maxSpeedKmh, sigLimit, stationLimit)
  }

  fun snapshotUiState(isMuted: Boolean): GameUiState {
    val nextSt = route.stations.getOrNull(stationIndex)
    val distToSt = if (nextSt != null) (nextSt.distanceZ - trainZ) else 0f
    val inStopZone = nextSt != null && distToSt in -38f..68f
    val sig = computeCurrentSignal()
    val limit = computeCurrentSpeedLimit()
    val spd = trainSpeedMps * 3.6f

    val approachingHazard = turnouts.firstOrNull {
      !it.cleared && it.blockedLane == targetLane && it.startZ - trainZ in -10f..380f
    }
    val switchWarn = if (approachingHazard != null) {
      val freeLane = if (approachingHazard.blockedLane == TrackLane.LEFT) "RIGHT" else "LEFT"
      "WORK AHEAD · SWITCH $freeLane (${(approachingHazard.startZ - trainZ).toInt().coerceAtLeast(0)}m)"
    } else null

    val whistlePrompt = whistleBoards.any { !it.blown && it.distanceZ - trainZ in 0f..210f }
    val inTunnel = route.tunnelRanges.any { trainZ in it }
    val onBridge = route.bridgeRanges.any { trainZ in it }

    return GameUiState(
      phase = phase,
      selectedRouteIndex = selectedRouteIndex,
      selectedLoco = loco,
      speedKmh = spd,
      speedLimitKmh = limit,
      throttleNotch = throttleNotch,
      brakeLevel = brakeLevel,
      emergencyBrake = emergencyBrake,
      currentLane = currentLane,
      targetLane = targetLane,
      isSwitchingTrack = laneTransitionProgress < 1f,
      switchWarningText = switchWarn,
      currentSignal = sig,
      nextStationName = nextSt?.name ?: route.stations.last().name,
      nextStationCode = nextSt?.code ?: route.stations.last().code,
      distanceToStationM = distToSt,
      stationProgressIndex = stationIndex,
      totalStops = route.stations.size,
      inStopZone = inStopZone,
      boardingProgress = boardingOpenDoors,
      routeProgress = (trainZ / route.totalDistanceM).coerceIn(0f, 1f),
      score = score,
      bestScore = bestScore,
      perfectStops = perfectStops,
      whistlesBlown = whistlesBlown,
      topSpeedKmh = topSpeedKmh,
      safetyPercent = safetyPercent,
      starsEarned = starsEarned,
      endReason = endReason,
      cameraMode = cameraMode,
      headlightOn = headlightOn,
      isHornActive = hornActive,
      isMuted = isMuted,
      whistlePromptActive = whistlePrompt,
      banner = banner,
      overspeeding = spd > limit + 5f,
      inTunnel = inTunnel,
      onBridge = onBridge,
      completedRouteIds = completedRoutes,
    )
  }
}
