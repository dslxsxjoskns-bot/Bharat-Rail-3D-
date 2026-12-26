package com.example.game.audio

import com.example.game.model.LocomotiveType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RailwayAudioEngineTest {

  @Test
  fun hornTargetVolumeRespectsActiveAndTunnelState() {
    assertEquals(0f, RailwayAudioEngine.computeHornTargetVolume(hornActive = false, inTunnel = false), 0.001f)
    assertEquals(0f, RailwayAudioEngine.computeHornTargetVolume(hornActive = false, inTunnel = true), 0.001f)
    val openVol = RailwayAudioEngine.computeHornTargetVolume(hornActive = true, inTunnel = false)
    val tunnelVol = RailwayAudioEngine.computeHornTargetVolume(hornActive = true, inTunnel = true)
    assertTrue("Expected louder horn in tunnel", tunnelVol > openVol)
    assertTrue("Expected valid volume range", tunnelVol in 0.8f..1.0f)
  }

  @Test
  fun dieselIdlesWhileElectricIsSilentAtFullStop() {
    val dieselIdle = RailwayAudioEngine.computeChugVolume(
      loco = LocomotiveType.WDP4D,
      speedKmh = 0f,
      throttleNotch = 0,
      inTunnel = false,
    )
    val wap7Stop = RailwayAudioEngine.computeChugVolume(
      loco = LocomotiveType.WAP7,
      speedKmh = 0f,
      throttleNotch = 0,
      inTunnel = false,
    )
    val vbStop = RailwayAudioEngine.computeChugVolume(
      loco = LocomotiveType.VANDE_BHARAT,
      speedKmh = 0f,
      throttleNotch = 0,
      inTunnel = false,
    )
    assertTrue("Expected WDP-4D diesel idle rumble > 0", dieselIdle > 0.1f)
    assertEquals(0f, wap7Stop, 0.001f)
    assertEquals(0f, vbStop, 0.001f)
  }

  @Test
  fun chugRateIncreasesWithSpeedAndStaysClamped() {
    LocomotiveType.entries.forEach { loco ->
      val slowRate = RailwayAudioEngine.computeChugRate(loco, speedKmh = 15f, throttleNotch = 1, inTunnel = false)
      val fastRate = RailwayAudioEngine.computeChugRate(loco, speedKmh = loco.maxSpeedKmh, throttleNotch = 5, inTunnel = false)
      val tunnelRate = RailwayAudioEngine.computeChugRate(loco, speedKmh = 80f, throttleNotch = 3, inTunnel = true)
      val openRate = RailwayAudioEngine.computeChugRate(loco, speedKmh = 80f, throttleNotch = 3, inTunnel = false)

      assertTrue("Expected faster chug rate at high speed for $loco", fastRate > slowRate)
      assertTrue("Expected slight pitch drop in tunnel for $loco", tunnelRate < openRate)
      assertTrue(slowRate in RailwayAudioEngine.MIN_PLAYBACK_RATE..RailwayAudioEngine.MAX_PLAYBACK_RATE)
      assertTrue(fastRate in RailwayAudioEngine.MIN_PLAYBACK_RATE..RailwayAudioEngine.MAX_PLAYBACK_RATE)
    }
  }

  @Test
  fun airBrakeHissScalesWithSpeedAndBrakeLevel() {
    assertEquals(0f, RailwayAudioEngine.computeBrakeVolume(speedKmh = 2f, brakeLevel = 1f), 0.001f)
    assertEquals(0f, RailwayAudioEngine.computeBrakeVolume(speedKmh = 80f, brakeLevel = 0.05f), 0.001f)
    val lightBrake = RailwayAudioEngine.computeBrakeVolume(speedKmh = 60f, brakeLevel = 0.35f)
    val hardBrake = RailwayAudioEngine.computeBrakeVolume(speedKmh = 60f, brakeLevel = 0.95f)
    assertTrue("Expected harder brake hiss louder than light brake", hardBrake > lightBrake)
    assertTrue("Expected bounded brake volume", hardBrake in 0f..0.7f)
  }
}
