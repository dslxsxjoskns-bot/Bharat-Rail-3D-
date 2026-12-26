package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.game.model.LocomotiveType
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs

/**
 * MediaPlayer-based authentic Indian Railways audio engine.
 *
 * Plays seamlessly looped dual-tone air horns, speed- & notch-modulated train chugging
 * and steel rail-joint loops, pressurized air-brake hiss, and station/signal effects
 * from bundled `res/raw/` WAV assets.
 *
 * All binder IPC calls (`setVolume`, `setPlaybackParams`, `start`, `pause`) run on a
 * dedicated daemon thread (~30 Hz) so the 60 Hz OpenGL loop only writes volatile fields.
 */
class RailwayAudioEngine(private val context: Context) {
  private val appContext = context.applicationContext
  private val running = AtomicBoolean(false)
  private var workerThread: Thread? = null

  private val hornPlayers = HashMap<LocomotiveType, PlayerSlot>(3)
  private val chugPlayers = HashMap<LocomotiveType, PlayerSlot>(3)
  private var airBrakePlayer: PlayerSlot? = null
  private var stationChimePlayer: PlayerSlot? = null
  private var bonusDingPlayer: PlayerSlot? = null
  private var signalBellPlayer: PlayerSlot? = null

  // Lock-free telemetry written from GL / UI threads
  @Volatile var isMuted: Boolean = false
  @Volatile var isPlayingGame: Boolean = false
  @Volatile var appPaused: Boolean = false
  @Volatile var speedKmh: Float = 0f
  @Volatile var throttleNotch: Int = 0
  @Volatile var brakeLevel: Float = 0f
  @Volatile var hornActive: Boolean = false
  @Volatile var inTunnel: Boolean = false
  @Volatile var locoType: LocomotiveType = LocomotiveType.WAP7
  @Volatile var hornToneOverride: LocomotiveType? = null

  private val chimeTrigger = AtomicInteger(0)
  private val bonusTrigger = AtomicInteger(0)
  private val signalBellTrigger = AtomicInteger(0)

  private val gameAudioAttributes: AudioAttributes = AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_GAME)
    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
    .build()

  fun start() {
    if (running.getAndSet(true)) return
    workerThread = Thread({
      initPlayers()
      updateLoop()
    }, "BharatRailMediaAudio").apply {
      isDaemon = true
      start()
    }
  }

  fun stop() {
    running.set(false)
    workerThread?.interrupt()
    workerThread = null
    releaseAllPlayers()
  }

  fun triggerStationChime() {
    chimeTrigger.incrementAndGet()
  }

  fun triggerBonusDing() {
    bonusTrigger.incrementAndGet()
  }

  fun triggerSignalBell() {
    signalBellTrigger.incrementAndGet()
  }

  private fun initPlayers() {
    try {
      hornPlayers[LocomotiveType.WAP7] = createLoopingPlayer(
        com.example.R.raw.horn_wap7,
        looping = true,
      )
      hornPlayers[LocomotiveType.VANDE_BHARAT] = createLoopingPlayer(
        com.example.R.raw.horn_vande_bharat,
        looping = true,
      )
      hornPlayers[LocomotiveType.WDP4D] = createLoopingPlayer(
        com.example.R.raw.horn_wdp4d,
        looping = true,
      )

      chugPlayers[LocomotiveType.WAP7] = createLoopingPlayer(
        com.example.R.raw.chug_electric_loop,
        looping = true,
      )
      chugPlayers[LocomotiveType.VANDE_BHARAT] = createLoopingPlayer(
        com.example.R.raw.chug_vande_bharat_loop,
        looping = true,
      )
      chugPlayers[LocomotiveType.WDP4D] = createLoopingPlayer(
        com.example.R.raw.chug_diesel_loop,
        looping = true,
      )

      airBrakePlayer = createLoopingPlayer(
        com.example.R.raw.sfx_air_brake,
        looping = true,
      )
      stationChimePlayer = createLoopingPlayer(
        com.example.R.raw.sfx_station_chime,
        looping = false,
      )
      bonusDingPlayer = createLoopingPlayer(
        com.example.R.raw.sfx_bonus_ding,
        looping = false,
      )
      signalBellPlayer = createLoopingPlayer(
        com.example.R.raw.sfx_signal_bell,
        looping = false,
      )
    } catch (_: Throwable) {
      // Gracefully ignore media init issues on headless JVMs / emulators
    }
  }

  private fun createLoopingPlayer(resId: Int, looping: Boolean): PlayerSlot {
    val mp = MediaPlayer()
    return try {
      mp.setAudioAttributes(gameAudioAttributes)
      appContext.resources.openRawResourceFd(resId)?.use { afd ->
        mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
      } ?: run {
        mp.release()
        return PlayerSlot(null, prepared = false)
      }
      mp.isLooping = looping
      mp.setVolume(0f, 0f)
      mp.setOnErrorListener { _, _, _ -> true }
      mp.prepare()
      PlayerSlot(mp, prepared = true)
    } catch (_: Throwable) {
      try {
        mp.release()
      } catch (_: Throwable) {
      }
      PlayerSlot(null, prepared = false)
    }
  }

  private fun releaseAllPlayers() {
    hornPlayers.values.forEach { it.release() }
    hornPlayers.clear()
    chugPlayers.values.forEach { it.release() }
    chugPlayers.clear()
    airBrakePlayer?.release()
    airBrakePlayer = null
    stationChimePlayer?.release()
    stationChimePlayer = null
    bonusDingPlayer?.release()
    bonusDingPlayer = null
    signalBellPlayer?.release()
    signalBellPlayer = null
  }

  private fun updateLoop() {
    var lastChime = chimeTrigger.get()
    var lastBonus = bonusTrigger.get()
    var lastBell = signalBellTrigger.get()

    var hornEnv = 0f
    var activeHornLoco: LocomotiveType = locoType
    var chugEnv = 0f
    var activeChugLoco: LocomotiveType = locoType
    var brakeEnv = 0f

    var lastTickNs = System.nanoTime()

    while (running.get()) {
      val nowNs = System.nanoTime()
      val dt = ((nowNs - lastTickNs) / 1_000_000_000f).coerceIn(0.01f, 0.1f)
      lastTickNs = nowNs

      val silenced = isMuted || appPaused
      val gameplayActive = isPlayingGame && !silenced
      val speed = speedKmh.coerceAtLeast(0f)
      val notch = throttleNotch.coerceIn(0, 5)
      val brake = brakeLevel.coerceIn(0f, 1f)
      val loco = locoType
      val tunnel = inTunnel
      val hornWanted = hornActive && !silenced

      // ── 1. Dual-Tone Air Horn (press-and-hold with pneumatic envelope) ──
      val hornLoco = hornToneOverride ?: loco
      if (hornWanted && activeHornLoco != hornLoco) {
        // Instantly silence previous loco horn if tone changed
        hornPlayers[activeHornLoco]?.pauseAndRewind()
        activeHornLoco = hornLoco
        hornEnv = 0f
      } else if (hornWanted) {
        activeHornLoco = hornLoco
      }

      val hornTarget = computeHornTargetVolume(hornWanted, tunnel)
      val hornRateMs = if (hornWanted) 0.040f else 0.19f
      hornEnv = approach(hornEnv, hornTarget, dt / hornRateMs)

      val hornPitch = if (tunnel) 0.96f else 1.0f
      hornPlayers.forEach { (type, slot) ->
        if (type == activeHornLoco && hornEnv > 0.015f && !silenced) {
          slot.ensurePlaying()
          slot.setVolumeIfChanged(hornEnv)
          slot.setSpeedIfChanged(hornPitch)
        } else if (slot.isPlayingSafe()) {
          slot.pauseAndRewind()
        }
      }

      // ── 2. Train Chugging & Track-Joint Cadence Loop ────────────────────
      if (activeChugLoco != loco) {
        chugPlayers[activeChugLoco]?.pauseSafe()
        activeChugLoco = loco
        chugEnv = 0f
      }

      val chugTargetVol = if (gameplayActive) {
        computeChugVolume(loco, speed, notch, tunnel)
      } else {
        0f
      }
      chugEnv = approach(chugEnv, chugTargetVol, dt * 3.8f)

      val chugRate = computeChugRate(loco, speed, notch, tunnel)
      chugPlayers.forEach { (type, slot) ->
        if (type == activeChugLoco && gameplayActive && chugEnv > 0.015f) {
          slot.ensurePlaying()
          slot.setVolumeIfChanged(chugEnv)
          slot.setSpeedIfChanged(chugRate)
        } else if (slot.isPlayingSafe()) {
          slot.pauseSafe()
        }
      }

      // ── 3. Compressed Air Brake Hiss Loop ───────────────────────────────
      val brakeTargetVol = if (gameplayActive) {
        computeBrakeVolume(speed, brake)
      } else {
        0f
      }
      brakeEnv = approach(brakeEnv, brakeTargetVol, dt * 6.5f)
      airBrakePlayer?.let { slot ->
        if (gameplayActive && brakeEnv > 0.015f) {
          slot.ensurePlaying()
          slot.setVolumeIfChanged(brakeEnv)
          slot.setSpeedIfChanged(0.95f + brake * 0.16f)
        } else if (slot.isPlayingSafe()) {
          slot.pauseSafe()
        }
      }

      // ── 4. One-Shot Railway SFX ─────────────────────────────────────────
      val chimeNow = chimeTrigger.get()
      if (chimeNow != lastChime) {
        lastChime = chimeNow
        if (!silenced) stationChimePlayer?.playOneShot(0.85f)
      }
      val bonusNow = bonusTrigger.get()
      if (bonusNow != lastBonus) {
        lastBonus = bonusNow
        if (!silenced) bonusDingPlayer?.playOneShot(0.75f)
      }
      val bellNow = signalBellTrigger.get()
      if (bellNow != lastBell) {
        lastBell = bellNow
        if (!silenced) signalBellPlayer?.playOneShot(0.78f)
      }

      try {
        Thread.sleep(TICK_INTERVAL_MS)
      } catch (_: InterruptedException) {
        break
      }
    }
  }

  private fun approach(current: Float, target: Float, maxDelta: Float): Float {
    return when {
      current < target -> (current + maxDelta).coerceAtMost(target)
      current > target -> (current - maxDelta).coerceAtLeast(target)
      else -> current
    }
  }

  /** Wrapper guarding every MediaPlayer call against IllegalStateException / emulator quirks. */
  private class PlayerSlot(
    private val player: MediaPlayer?,
    private val prepared: Boolean,
  ) {
    private var lastVol = -1f
    private var lastSpeed = -1f

    fun isPlayingSafe(): Boolean {
      val mp = player ?: return false
      if (!prepared) return false
      return try {
        mp.isPlaying
      } catch (_: Throwable) {
        false
      }
    }

    fun ensurePlaying() {
      val mp = player ?: return
      if (!prepared) return
      try {
        if (!mp.isPlaying) {
          mp.start()
        }
      } catch (_: Throwable) {
      }
    }

    fun pauseSafe() {
      val mp = player ?: return
      if (!prepared) return
      try {
        if (mp.isPlaying) {
          mp.pause()
        }
      } catch (_: Throwable) {
      }
    }

    fun pauseAndRewind() {
      val mp = player ?: return
      if (!prepared) return
      try {
        if (mp.isPlaying) {
          mp.pause()
        }
        mp.seekTo(0)
        mp.setVolume(0f, 0f)
        lastVol = 0f
      } catch (_: Throwable) {
      }
    }

    fun setVolumeIfChanged(vol: Float) {
      val mp = player ?: return
      if (!prepared) return
      val clamped = vol.coerceIn(0f, 1f)
      if (abs(clamped - lastVol) < VOLUME_DEADBAND) return
      try {
        mp.setVolume(clamped, clamped)
        lastVol = clamped
      } catch (_: Throwable) {
      }
    }

    fun setSpeedIfChanged(speed: Float) {
      val mp = player ?: return
      if (!prepared) return
      val clamped = speed.coerceIn(MIN_PLAYBACK_RATE, MAX_PLAYBACK_RATE)
      if (abs(clamped - lastSpeed) < RATE_DEADBAND) return
      try {
        if (mp.isPlaying) {
          mp.playbackParams = mp.playbackParams.setSpeed(clamped)
          lastSpeed = clamped
        }
      } catch (_: Throwable) {
        // Software decoders on some emulators may reject aggressive speed changes
      }
    }

    fun playOneShot(volume: Float) {
      val mp = player ?: return
      if (!prepared) return
      try {
        mp.setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
        lastVol = volume
        if (mp.isPlaying) {
          mp.pause()
        }
        mp.seekTo(0)
        mp.start()
      } catch (_: Throwable) {
      }
    }

    fun release() {
      val mp = player ?: return
      try {
        if (prepared && mp.isPlaying) {
          mp.stop()
        }
      } catch (_: Throwable) {
      }
      try {
        mp.release()
      } catch (_: Throwable) {
      }
    }
  }

  companion object {
    private const val TICK_INTERVAL_MS = 33L
    private const val VOLUME_DEADBAND = 0.02f
    private const val RATE_DEADBAND = 0.04f
    internal const val MIN_PLAYBACK_RATE = 0.55f
    internal const val MAX_PLAYBACK_RATE = 2.00f

    internal fun computeHornTargetVolume(hornActive: Boolean, inTunnel: Boolean): Float {
      if (!hornActive) return 0f
      return if (inTunnel) 1.0f else 0.90f
    }

    internal fun computeChugVolume(
      loco: LocomotiveType,
      speedKmh: Float,
      throttleNotch: Int,
      inTunnel: Boolean,
    ): Float {
      val speedNorm = (speedKmh / loco.maxSpeedKmh).coerceIn(0f, 1f)
      val notchNorm = (throttleNotch / 5f).coerceIn(0f, 1f)
      val base = when (loco) {
        LocomotiveType.WDP4D -> {
          // Diesel locomotive keeps a warm idle rumble even while stopped
          0.16f + speedNorm * 0.50f + notchNorm * 0.22f
        }
        LocomotiveType.WAP7 -> {
          if (speedKmh < 1.0f && throttleNotch == 0) 0f
          else 0.14f + speedNorm * 0.58f + notchNorm * 0.12f
        }
        LocomotiveType.VANDE_BHARAT -> {
          if (speedKmh < 1.0f && throttleNotch == 0) 0f
          else 0.10f + speedNorm * 0.56f + notchNorm * 0.10f
        }
      }
      val tunnelBoost = if (inTunnel && base > 0f) 1.18f else 1.0f
      return (base * tunnelBoost).coerceIn(0f, 0.95f)
    }

    internal fun computeChugRate(
      loco: LocomotiveType,
      speedKmh: Float,
      throttleNotch: Int,
      inTunnel: Boolean,
    ): Float {
      val speedNorm = (speedKmh / loco.maxSpeedKmh).coerceIn(0f, 1f)
      val notchNorm = (throttleNotch / 5f).coerceIn(0f, 1f)
      val raw = when (loco) {
        LocomotiveType.WDP4D -> 0.56f + speedNorm * 1.02f + notchNorm * 0.22f
        LocomotiveType.WAP7 -> 0.62f + speedNorm * 1.20f + notchNorm * 0.08f
        LocomotiveType.VANDE_BHARAT -> 0.68f + speedNorm * 1.24f + notchNorm * 0.06f
      }
      val tunnelShift = if (inTunnel) 0.97f else 1.0f
      return (raw * tunnelShift).coerceIn(MIN_PLAYBACK_RATE, MAX_PLAYBACK_RATE)
    }

    internal fun computeBrakeVolume(speedKmh: Float, brakeLevel: Float): Float {
      if (speedKmh <= 3.5f || brakeLevel <= 0.15f) return 0f
      val speedScale = ((speedKmh - 3.5f) / 45f).coerceIn(0.25f, 1f)
      return (brakeLevel.coerceIn(0f, 1f) * speedScale * 0.68f).coerceIn(0f, 0.68f)
    }
  }
}
