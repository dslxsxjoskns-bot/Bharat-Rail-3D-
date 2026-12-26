package com.example.game.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.model.CameraMode
import com.example.game.model.GamePhase
import com.example.game.model.LocomotiveType
import com.example.game.model.RouteDef
import com.example.game.model.SignalAspect
import com.example.game.model.TrackLane
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Full-screen OpenGL ES 2.0 renderer for Bharat Rail 3D.
 * Renders sky gradient, atmospheric distance fog, curved double-track broad gauge,
 * overhead catenary gantries, articulated trains, passing oncoming trains, stations,
 * signals, level crossings, viaduct bridges, tunnels, hills, and headlight beams.
 */
class RailwayGLRenderer(
  private val engine: GameEngine,
  private val onFrameTick: (dtSeconds: Float) -> Unit,
) : GLSurfaceView.Renderer {

  private var worldProgram = 0
  private var skyProgram = 0

  // World shader locations
  private var uMvp = 0
  private var uModel = 0
  private var uNormalMat = 0
  private var uSunDir = 0
  private var uSunColor = 0
  private var uSkyAmbient = 0
  private var uGroundAmbient = 0
  private var uFogColor = 0
  private var uFogStart = 0
  private var uFogEnd = 0
  private var uCamPos = 0
  private var uEmissive = 0
  private var uUnlit = 0
  private var uAlpha = 0
  private var aPos = 0
  private var aNorm = 0
  private var aColor = 0

  // Sky shader locations
  private var skyAPos = 0
  private var skyTop = 0
  private var skyMid = 0
  private var skyHorizon = 0
  private var skySunColor = 0
  private var skySunPos = 0
  private var skySunGlow = 0
  private var skyQuad: FloatBuffer? = null

  private val assets = RailModels3D.AssetBank()

  // Reusable scratch matrices (zero GC per frame)
  private val projMatrix = FloatArray(16)
  private val viewMatrix = FloatArray(16)
  private val vpMatrix = FloatArray(16)
  private val modelMatrix = FloatArray(16)
  private val mvpMatrix = FloatArray(16)
  private val normalMat3 = FloatArray(9)

  // Dynamic curved track strip buffer (rebuilt efficiently near camera)
  private var trackFloatArray = FloatArray(9 * 6 * 900)
  private var trackBuffer: FloatBuffer? = null
  private var trackVertexCount = 0

  private var lastFrameNs = 0L

  override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
    GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    GLES20.glDepthFunc(GLES20.GL_LEQUAL)
    GLES20.glEnable(GLES20.GL_BLEND)
    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
    GLES20.glDisable(GLES20.GL_CULL_FACE) // Safe for open roofs & thin beams

    worldProgram = RailShaders.compileProgram(RailShaders.WORLD_VERTEX_SHADER, RailShaders.WORLD_FRAGMENT_SHADER)
    uMvp = GLES20.glGetUniformLocation(worldProgram, "uMVP")
    uModel = GLES20.glGetUniformLocation(worldProgram, "uModel")
    uNormalMat = GLES20.glGetUniformLocation(worldProgram, "uNormalMatrix")
    uSunDir = GLES20.glGetUniformLocation(worldProgram, "uSunDir")
    uSunColor = GLES20.glGetUniformLocation(worldProgram, "uSunColor")
    uSkyAmbient = GLES20.glGetUniformLocation(worldProgram, "uSkyAmbient")
    uGroundAmbient = GLES20.glGetUniformLocation(worldProgram, "uGroundAmbient")
    uFogColor = GLES20.glGetUniformLocation(worldProgram, "uFogColor")
    uFogStart = GLES20.glGetUniformLocation(worldProgram, "uFogStart")
    uFogEnd = GLES20.glGetUniformLocation(worldProgram, "uFogEnd")
    uCamPos = GLES20.glGetUniformLocation(worldProgram, "uCameraPos")
    uEmissive = GLES20.glGetUniformLocation(worldProgram, "uEmissive")
    uUnlit = GLES20.glGetUniformLocation(worldProgram, "uUnlit")
    uAlpha = GLES20.glGetUniformLocation(worldProgram, "uAlpha")
    aPos = GLES20.glGetAttribLocation(worldProgram, "aPosition")
    aNorm = GLES20.glGetAttribLocation(worldProgram, "aNormal")
    aColor = GLES20.glGetAttribLocation(worldProgram, "aColor")

    skyProgram = RailShaders.compileProgram(RailShaders.SKY_VERTEX_SHADER, RailShaders.SKY_FRAGMENT_SHADER)
    skyAPos = GLES20.glGetAttribLocation(skyProgram, "aPos")
    skyTop = GLES20.glGetUniformLocation(skyProgram, "uTopColor")
    skyMid = GLES20.glGetUniformLocation(skyProgram, "uMidColor")
    skyHorizon = GLES20.glGetUniformLocation(skyProgram, "uHorizonColor")
    skySunColor = GLES20.glGetUniformLocation(skyProgram, "uSunColor")
    skySunPos = GLES20.glGetUniformLocation(skyProgram, "uSunPos")
    skySunGlow = GLES20.glGetUniformLocation(skyProgram, "uSunGlow")

    val quadVerts = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
    skyQuad = ByteBuffer.allocateDirect(quadVerts.size * 4)
      .order(ByteOrder.nativeOrder())
      .asFloatBuffer().apply {
        put(quadVerts)
        position(0)
      }

    trackBuffer = ByteBuffer.allocateDirect(trackFloatArray.size * 4)
      .order(ByteOrder.nativeOrder())
      .asFloatBuffer()

    assets.initAll()
    lastFrameNs = System.nanoTime()
  }

  override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
    GLES20.glViewport(0, 0, width, height)
    val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
    val fov = if (aspect < 0.85f) 64f else 54f // Wider vertical FOV on portrait phones!
    Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.4f, 440f)
  }

  override fun onDrawFrame(gl: GL10?) {
    val now = System.nanoTime()
    val dt = if (lastFrameNs == 0L) 0.016f else ((now - lastFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
    lastFrameNs = now
    onFrameTick(dt)

    val route = engine.route
    val atmo = route.atmosphere
    val trainZ = engine.trainZ
    val trainX = engine.trainLaneX
    val baseTrackX = RailMath.trackCurveX(trainZ, route.seed)
    val baseTrackY = RailMath.trackElevationY(trainZ, route.seed)
    val locoYaw = RailMath.trackTangentYawDeg(trainZ, route.seed)

    GLES20.glClearColor(atmo.fogColor.r, atmo.fogColor.g, atmo.fogColor.b, 1f)
    GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

    // 1. Sky gradient backdrop
    drawSky(route)

    // 2. Setup camera based on active phase & CameraMode
    val shake = engine.shakeIntensity
    val shakeX = if (shake > 0.001f) sin(now * 0.00004).toFloat() * shake * 0.65f else 0f
    val shakeY = if (shake > 0.001f) cos(now * 0.000053).toFloat() * shake * 0.45f else 0f

    val camX: Float
    val camY: Float
    val camZ: Float
    val lookX: Float
    val lookY: Float
    val lookZ: Float

    val inHome = engine.phase == GamePhase.HOME
    if (inHome) {
      // Dramatic low hero sweeping orbit showing locomotive + coaches rushing down Konkan curves!
      val t = engine.attractTime
      val sideOffset = 8.5f + sin(t * 0.25f) * 2.2f
      val aheadZ = trainZ + 22f
      camX = RailMath.trackCurveX(aheadZ, route.seed) + trainX + sideOffset
      camY = RailMath.trackElevationY(aheadZ, route.seed) + 5.6f + sin(t * 0.3f) * 0.8f
      camZ = aheadZ
      lookX = baseTrackX + trainX
      lookY = baseTrackY + 2.6f
      lookZ = trainZ - 4f
    } else {
      when (engine.cameraMode) {
        CameraMode.CHASE -> {
          val cz = trainZ - 20f
          camX = RailMath.trackCurveX(cz, route.seed) + trainX * 0.72f + shakeX
          camY = RailMath.trackElevationY(cz, route.seed) + 7.6f + shakeY
          camZ = cz
          val lz = trainZ + 38f
          lookX = RailMath.trackCurveX(lz, route.seed) + trainX * 0.5f
          lookY = RailMath.trackElevationY(lz, route.seed) + 2.3f
          lookZ = lz
        }
        CameraMode.CAB -> {
          val yawRad = Math.toRadians(locoYaw.toDouble())
          val noseDist = 7.4f
          camX = baseTrackX + trainX + sin(yawRad).toFloat() * noseDist + shakeX * 0.5f
          camY = baseTrackY + 3.25f + shakeY * 0.5f
          camZ = trainZ + cos(yawRad).toFloat() * noseDist
          val lz = trainZ + 70f
          lookX = RailMath.trackCurveX(lz, route.seed) + trainX * 0.8f
          lookY = RailMath.trackElevationY(lz, route.seed) + 2.2f
          lookZ = lz
        }
        CameraMode.RAILFAN -> {
          val cz = trainZ - 14f
          camX = RailMath.trackCurveX(cz, route.seed) + trainX + 9.4f + shakeX
          camY = RailMath.trackElevationY(cz, route.seed) + 4.4f + shakeY
          camZ = cz
          val lz = trainZ + 12f
          lookX = RailMath.trackCurveX(lz, route.seed) + trainX
          lookY = RailMath.trackElevationY(lz, route.seed) + 2.5f
          lookZ = lz
        }
      }
    }

    RailMath.setLookAt(viewMatrix, camX, camY, camZ, lookX, lookY, lookZ)
    Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

    // 3. Bind lit world shader
    GLES20.glUseProgram(worldProgram)
    GLES20.glUniform3f(uSunDir, atmo.sunDirX, atmo.sunDirY, atmo.sunDirZ)
    GLES20.glUniform3f(uSunColor, atmo.sunColor.r, atmo.sunColor.g, atmo.sunColor.b)
    GLES20.glUniform3f(uSkyAmbient, atmo.skyAmbient.r, atmo.skyAmbient.g, atmo.skyAmbient.b)
    GLES20.glUniform3f(uGroundAmbient, atmo.groundAmbient.r, atmo.groundAmbient.g, atmo.groundAmbient.b)
    GLES20.glUniform3f(uFogColor, atmo.fogColor.r, atmo.fogColor.g, atmo.fogColor.b)
    GLES20.glUniform1f(uFogStart, atmo.fogStart)
    GLES20.glUniform1f(uFogEnd, atmo.fogEnd)
    GLES20.glUniform3f(uCamPos, camX, camY, camZ)
    GLES20.glUniform3f(uEmissive, 0f, 0f, 0f)
    GLES20.glUniform1f(uUnlit, 0f)
    GLES20.glUniform1f(uAlpha, 1f)

    // 4. Draw dynamic curved double-track + ballast + terrain bands + sleepers
    drawDynamicCorridor(route, trainZ)

    // 5. Draw distant mountain ridges
    drawHills(route, trainZ)

    // 6. Draw viaduct bridges & tunnels
    drawBridgesAndTunnels(route, trainZ)

    // 7. Draw OHE catenary gantries & roadside flora
    drawCatenaryAndTrees(route, trainZ)

    // 8. Draw stations, footbridges, nameboards, passengers
    drawStations(route, trainZ)

    // 9. Draw signals, whistle boards, level crossings, and turnout barricades
    drawEvents(route, trainZ)

    // 10. Draw player articulated locomotive & coaches
    drawPlayerTrain(route, trainZ, trainX)

    // 11. Draw oncoming express/freight trains
    drawOncomingTrains(route, trainZ)

    // 12. Draw additive headlight beam cone when headlight is on (especially striking in dusk/tunnels!)
    val inTunnel = route.tunnelRanges.any { trainZ in it }
    if (engine.headlightOn && (atmo.isDuskOrNight || inTunnel || engine.cameraMode == CameraMode.CAB || !inHome)) {
      val beamAlpha = if (atmo.isDuskOrNight || inTunnel) 0.28f else 0.10f
      GLES20.glDepthMask(false)
      GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
      GLES20.glUniform1f(uUnlit, 1f)
      GLES20.glUniform1f(uAlpha, beamAlpha)
      drawTransformed(
        assets.headlightBeam,
        x = baseTrackX + trainX,
        y = baseTrackY + 0.05f,
        z = trainZ + 7.5f,
        yawDeg = locoYaw,
      )
      GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
      GLES20.glDepthMask(true)
      GLES20.glUniform1f(uUnlit, 0f)
      GLES20.glUniform1f(uAlpha, 1f)
    }
  }

  private fun drawSky(route: RouteDef) {
    val atmo = route.atmosphere
    GLES20.glDisable(GLES20.GL_DEPTH_TEST)
    GLES20.glUseProgram(skyProgram)
    GLES20.glUniform3f(skyTop, atmo.skyTop.r, atmo.skyTop.g, atmo.skyTop.b)
    GLES20.glUniform3f(skyMid, atmo.skyMid.r, atmo.skyMid.g, atmo.skyMid.b)
    GLES20.glUniform3f(skyHorizon, atmo.skyHorizon.r, atmo.skyHorizon.g, atmo.skyHorizon.b)
    GLES20.glUniform3f(skySunColor, atmo.sunColor.r, atmo.sunColor.g, atmo.sunColor.b)
    GLES20.glUniform2f(skySunPos, atmo.sunPosX, atmo.sunPosY)
    GLES20.glUniform1f(skySunGlow, atmo.sunGlow)

    skyQuad?.let { fb ->
      fb.position(0)
      GLES20.glEnableVertexAttribArray(skyAPos)
      GLES20.glVertexAttribPointer(skyAPos, 2, GLES20.GL_FLOAT, false, 0, fb)
      GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
      GLES20.glDisableVertexAttribArray(skyAPos)
    }
    GLES20.glEnable(GLES20.GL_DEPTH_TEST)
  }

  private fun drawDynamicCorridor(route: RouteDef, centerZ: Float) {
    val step = 12f
    val startZ = floor((centerZ - 140f) / step) * step
    val endZ = centerZ + 330f
    var idx = 0

    fun pushVert(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, r: Float, g: Float, b: Float) {
      if (idx + 9 > trackFloatArray.size) return
      trackFloatArray[idx++] = x
      trackFloatArray[idx++] = y
      trackFloatArray[idx++] = z
      trackFloatArray[idx++] = nx
      trackFloatArray[idx++] = ny
      trackFloatArray[idx++] = nz
      trackFloatArray[idx++] = r
      trackFloatArray[idx++] = g
      trackFloatArray[idx++] = b
    }

    fun pushQuad(
      x0: Float, y0: Float, z0: Float,
      x1: Float, y1: Float, z1: Float,
      x2: Float, y2: Float, z2: Float,
      x3: Float, y3: Float, z3: Float,
      c: Rgb,
    ) {
      pushVert(x0, y0, z0, 0f, 1f, 0f, c.r, c.g, c.b)
      pushVert(x1, y1, z1, 0f, 1f, 0f, c.r, c.g, c.b)
      pushVert(x2, y2, z2, 0f, 1f, 0f, c.r, c.g, c.b)
      pushVert(x0, y0, z0, 0f, 1f, 0f, c.r, c.g, c.b)
      pushVert(x2, y2, z2, 0f, 1f, 0f, c.r, c.g, c.b)
      pushVert(x3, y3, z3, 0f, 1f, 0f, c.r, c.g, c.b)
    }

    val ballastColor = Rgb(0.36f, 0.34f, 0.32f)
    val sleeperColor = Rgb(0.46f, 0.43f, 0.39f)
    val railColor = Rgb(0.76f, 0.79f, 0.84f)
    val atmo = route.atmosphere
    val wireColor = Rgb(0.18f, 0.20f, 0.24f)

    var z = startZ
    while (z < endZ) {
      val zNext = z + step
      val x0 = RailMath.trackCurveX(z, route.seed)
      val x1 = RailMath.trackCurveX(zNext, route.seed)
      val y0 = RailMath.trackElevationY(z, route.seed)
      val y1 = RailMath.trackElevationY(zNext, route.seed)
      val onBridge = route.bridgeRanges.any { z in it }
      val band = ((z / step).toInt() and 1) == 0
      val terr = if (band) atmo.terrainMain else atmo.terrainBand
      val gorgeDrop = if (onBridge) -12f else -0.35f

      // Wide ground plane left & right
      pushQuad(x0 - 190f, y0 + gorgeDrop, z, x0 - 4.8f, y0 + gorgeDrop, z, x1 - 4.8f, y1 + gorgeDrop, zNext, x1 - 190f, y1 + gorgeDrop, zNext, terr)
      pushQuad(x0 + 4.8f, y0 + gorgeDrop, z, x0 + 190f, y0 + gorgeDrop, z, x1 + 190f, y1 + gorgeDrop, zNext, x1 + 4.8f, y1 + gorgeDrop, zNext, terr)

      // Gravel ballast bed supporting double tracks
      pushQuad(x0 - 5.1f, y0 - 0.14f, z, x0 + 5.1f, y0 - 0.14f, z, x1 + 5.1f, y1 - 0.14f, zNext, x1 - 5.1f, y1 - 0.14f, zNext, ballastColor)

      // Twin broad-gauge steel rails + concrete sleepers per track lane
      for (lane in TrackLane.entries) {
        val lx0 = x0 + lane.xOffset
        val lx1 = x1 + lane.xOffset
        // Two rails (1.676m broad gauge!)
        for (railOff in listOf(-0.84f, 0.84f)) {
          pushQuad(
            lx0 + railOff - 0.08f, y0 + 0.02f, z,
            lx0 + railOff + 0.08f, y0 + 0.02f, z,
            lx1 + railOff + 0.08f, y1 + 0.02f, zNext,
            lx1 + railOff - 0.08f, y1 + 0.02f, zNext,
            railColor,
          )
        }
        // Overhead OHE contact wire line
        pushQuad(
          lx0 - 0.04f, y0 + 5.72f, z,
          lx0 + 0.04f, y0 + 5.72f, z,
          lx1 + 0.04f, y1 + 5.72f, zNext,
          lx1 - 0.04f, y1 + 5.72f, zNext,
          wireColor,
        )
        // Sleepers every 3m
        var sz = z
        while (sz < zNext) {
          val sx = RailMath.trackCurveX(sz, route.seed) + lane.xOffset
          val sy = RailMath.trackElevationY(sz, route.seed) - 0.04f
          pushQuad(
            sx - 1.32f, sy, sz - 0.18f,
            sx + 1.32f, sy, sz - 0.18f,
            sx + 1.32f, sy, sz + 0.18f,
            sx - 1.32f, sy, sz + 0.18f,
            sleeperColor,
          )
          sz += 3f
        }
      }

      z = zNext
    }

    trackVertexCount = idx / 9
    val fb = trackBuffer ?: return
    fb.clear()
    fb.put(trackFloatArray, 0, idx)
    fb.position(0)

    Matrix.setIdentityM(modelMatrix, 0)
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
    RailMath.computeNormalMatrix3(modelMatrix, normalMat3)

    GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
    GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
    GLES20.glUniformMatrix3fv(uNormalMat, 1, false, normalMat3, 0)

    val stride = 9 * 4
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    fb.position(0)
    GLES20.glEnableVertexAttribArray(aPos)
    GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, fb)
    fb.position(3)
    GLES20.glEnableVertexAttribArray(aNorm)
    GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, stride, fb)
    fb.position(6)
    GLES20.glEnableVertexAttribArray(aColor)
    GLES20.glVertexAttribPointer(aColor, 3, GLES20.GL_FLOAT, false, stride, fb)
    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, trackVertexCount)
  }

  private fun drawHills(route: RouteDef, centerZ: Float) {
    val spacing = 95f
    val startZ = floor((centerZ - 120f) / spacing) * spacing
    var z = startZ
    while (z < centerZ + 360f) {
      val idx = abs((z / spacing).toInt())
      val cx = RailMath.trackCurveX(z, route.seed)
      val cy = RailMath.trackElevationY(z, route.seed)
      val hScale = 24f + (idx * 19 % 28)
      val wScale = 38f + (idx * 23 % 34)
      val sideOffset = 78f + (idx * 17 % 38)
      drawTransformed(assets.hillPeak, cx - sideOffset, cy - 2f, z, 0f, wScale, hScale, wScale)
      drawTransformed(assets.hillPeak, cx + sideOffset + 12f, cy - 2f, z + 35f, 45f, wScale * 1.15f, hScale * 0.9f, wScale)
      z += spacing
    }
  }

  private fun drawBridgesAndTunnels(route: RouteDef, centerZ: Float) {
    for (range in route.bridgeRanges) {
      var bz = range.start
      while (bz <= range.endInclusive) {
        if (bz in (centerZ - 130f)..(centerZ + 330f)) {
          val x = RailMath.trackCurveX(bz, route.seed)
          val y = RailMath.trackElevationY(bz, route.seed)
          val yaw = RailMath.trackTangentYawDeg(bz, route.seed)
          drawTransformed(assets.viaductPier, x, y, bz, yaw)
        }
        bz += 22f
      }
    }
    for (range in route.tunnelRanges) {
      var tz = range.start
      while (tz <= range.endInclusive) {
        if (tz in (centerZ - 130f)..(centerZ + 330f)) {
          val x = RailMath.trackCurveX(tz, route.seed)
          val y = RailMath.trackElevationY(tz, route.seed)
          val yaw = RailMath.trackTangentYawDeg(tz, route.seed)
          drawTransformed(assets.tunnelArch, x, y, tz, yaw)
        }
        tz += 18f
      }
    }
  }

  private fun drawCatenaryAndTrees(route: RouteDef, centerZ: Float) {
    val mastStep = 36f
    val startZ = floor((centerZ - 120f) / mastStep) * mastStep
    val treeMesh = if (route.atmosphere.usePalms) assets.palmTree else assets.canopyTree

    var z = startZ
    while (z < centerZ + 320f) {
      val cx = RailMath.trackCurveX(z, route.seed)
      val cy = RailMath.trackElevationY(z, route.seed)
      val yaw = RailMath.trackTangentYawDeg(z, route.seed)
      val inTunnel = route.tunnelRanges.any { z in it }

      if (!inTunnel) {
        drawTransformed(assets.oheMast, cx, cy, z, yaw)
      }

      // Skip trees inside bridges, tunnels, or stations
      val inBridge = route.bridgeRanges.any { z in it }
      val nearStation = route.stations.any { abs(z - it.distanceZ) < 92f }
      if (!inTunnel && !inBridge && !nearStation) {
        val h = abs((z * 0.37f).toInt())
        val leftDist = 11f + (h % 14)
        val rightDist = 12f + ((h * 3) % 16)
        val scale = 0.85f + ((h % 5) * 0.14f)
        drawTransformed(treeMesh, cx - leftDist, cy - 0.3f, z + 6f, (h * 41 % 360).toFloat(), scale, scale, scale)
        drawTransformed(treeMesh, cx + rightDist, cy - 0.3f, z - 8f, (h * 73 % 360).toFloat(), scale * 1.1f, scale * 1.1f, scale * 1.1f)
      }
      z += mastStep
    }
  }

  private fun drawStations(route: RouteDef, centerZ: Float) {
    for (st in route.stations) {
      if (st.distanceZ !in (centerZ - 240f)..(centerZ + 380f)) continue
      val side = st.platformSide.toFloat()
      val platOff = side * 7.8f

      // 7 platform sections = ~154m authentic Indian Railways platform!
      for (i in -3..3) {
        val sz = st.distanceZ + i * 22f
        val x = RailMath.trackCurveX(sz, route.seed)
        val y = RailMath.trackElevationY(sz, route.seed)
        val yaw = RailMath.trackTangentYawDeg(sz, route.seed)
        drawTransformed(assets.stationSection, x + platOff, y, sz, yaw)
        if (i % 2 == 0) {
          drawTransformed(assets.passengerCluster, x + platOff - side * 0.8f, y, sz, yaw)
        }
      }
      // Station overhead footbridge
      val fx = RailMath.trackCurveX(st.distanceZ + 12f, route.seed)
      val fy = RailMath.trackElevationY(st.distanceZ + 12f, route.seed)
      val fyaw = RailMath.trackTangentYawDeg(st.distanceZ + 12f, route.seed)
      drawTransformed(assets.footbridge, fx, fy, st.distanceZ + 12f, fyaw)

      // Yellow-black station nameboards at both ends & middle
      for (bOff in listOf(-52f, 0f, 52f)) {
        val bz = st.distanceZ + bOff
        val bx = RailMath.trackCurveX(bz, route.seed)
        val by = RailMath.trackElevationY(bz, route.seed)
        val byaw = RailMath.trackTangentYawDeg(bz, route.seed)
        drawTransformed(assets.stationBoard, bx + platOff - side * 1.1f, by, bz, byaw)
      }

      // Stop marker beacon glow at exact target zone
      val stopX = RailMath.trackCurveX(st.distanceZ, route.seed)
      val stopY = RailMath.trackElevationY(st.distanceZ, route.seed)
      GLES20.glUniform1f(uUnlit, 1f)
      GLES20.glUniform3f(uEmissive, 0.2f, 0.95f, 0.45f)
      drawTransformed(assets.glowDisc, stopX + side * 4.8f, stopY + 1.8f, st.distanceZ, fyaw, 2.2f, 2.2f, 1f)
      GLES20.glUniform3f(uEmissive, 0f, 0f, 0f)
      GLES20.glUniform1f(uUnlit, 0f)
    }
  }

  private fun drawEvents(route: RouteDef, centerZ: Float) {
    // 1. Signals with glowing aspect lens
    for (sig in engine.signals) {
      if (sig.distanceZ !in (centerZ - 100f)..(centerZ + 330f)) continue
      val side = if (sig.lane == TrackLane.LEFT) -4.6f else 4.6f
      val x = RailMath.trackCurveX(sig.distanceZ, route.seed) + side
      val y = RailMath.trackElevationY(sig.distanceZ, route.seed)
      val yaw = RailMath.trackTangentYawDeg(sig.distanceZ, route.seed)
      drawTransformed(assets.signalPole, x, y, sig.distanceZ, yaw)

      val aspect = if (sig.lane == engine.targetLane) engine.computeCurrentSignal() else sig.aspect
      val (er, eg, eb, ly) = when (aspect) {
        SignalAspect.GREEN -> Quadruple(0.1f, 1.0f, 0.38f, 4.92f)
        SignalAspect.YELLOW -> Quadruple(1.0f, 0.78f, 0.1f, 5.45f)
        SignalAspect.RED -> Quadruple(1.0f, 0.18f, 0.18f, 5.98f)
      }
      GLES20.glUniform1f(uUnlit, 1f)
      GLES20.glUniform3f(uEmissive, er, eg, eb)
      drawTransformed(assets.glowDisc, x, y + ly, sig.distanceZ - 0.18f, yaw, 1.15f, 1.15f, 1f)
      GLES20.glUniform3f(uEmissive, 0f, 0f, 0f)
      GLES20.glUniform1f(uUnlit, 0f)
    }

    // 2. Whistle boards & level crossings
    for (wb in engine.whistleBoards) {
      if (wb.distanceZ !in (centerZ - 100f)..(centerZ + 330f)) continue
      val x = RailMath.trackCurveX(wb.distanceZ, route.seed)
      val y = RailMath.trackElevationY(wb.distanceZ, route.seed)
      val yaw = RailMath.trackTangentYawDeg(wb.distanceZ, route.seed)
      drawTransformed(assets.whistleBoard, x - 5.4f, y, wb.distanceZ, yaw)
      if (wb.hasLevelCrossing) {
        drawTransformed(assets.crossingGate, x, y, wb.distanceZ + 12f, yaw)
      }
    }

    // 3. Track-work turnout hazard barricades
    for (t in engine.turnouts) {
      if (t.endZ < centerZ - 80f || t.startZ > centerZ + 340f) continue
      val pulse = 0.55f + 0.45f * sin(engine.attractTime * 8f).toFloat()
      val x = RailMath.trackCurveX(t.startZ, route.seed) + t.blockedLane.xOffset
      val y = RailMath.trackElevationY(t.startZ, route.seed)
      val yaw = RailMath.trackTangentYawDeg(t.startZ, route.seed)
      drawTransformed(assets.hazardBarricade, x, y, t.startZ, yaw)
      GLES20.glUniform1f(uUnlit, 1f)
      GLES20.glUniform3f(uEmissive, pulse, pulse * 0.42f, 0f)
      drawTransformed(assets.glowDisc, x, y + 2.2f, t.startZ - 0.25f, yaw, 1.4f, 1.4f, 1f)
      GLES20.glUniform3f(uEmissive, 0f, 0f, 0f)
      GLES20.glUniform1f(uUnlit, 0f)
    }
  }

  private fun drawPlayerTrain(route: RouteDef, trainZ: Float, laneX: Float) {
    val locoMesh = when (engine.loco) {
      LocomotiveType.WAP7 -> assets.wap7
      LocomotiveType.VANDE_BHARAT -> assets.vandeBharatLoco
      LocomotiveType.WDP4D -> assets.wdp4d
    }
    val coachMesh = when (engine.loco) {
      LocomotiveType.WAP7 -> assets.lhbCoach
      LocomotiveType.VANDE_BHARAT -> assets.vbCoach
      LocomotiveType.WDP4D -> assets.icfCoach
    }

    val locoX = RailMath.trackCurveX(trainZ, route.seed) + laneX
    val locoY = RailMath.trackElevationY(trainZ, route.seed)
    val locoYaw = RailMath.trackTangentYawDeg(trainZ, route.seed)

    // Skip drawing cab exterior in first-person CAB view so driver looks cleanly out the windshield!
    if (engine.cameraMode != CameraMode.CAB || engine.phase == GamePhase.HOME) {
      drawTransformed(locoMesh, locoX, locoY, trainZ, locoYaw)
      drawTransformed(assets.bogie, locoX, locoY, trainZ + 4.4f, locoYaw)
      drawTransformed(assets.bogie, locoX, locoY, trainZ - 4.4f, locoYaw)

      // Glowing twin headlights on locomotive nose
      if (engine.headlightOn) {
        GLES20.glUniform1f(uUnlit, 1f)
        GLES20.glUniform3f(uEmissive, 1.0f, 0.96f, 0.78f)
        drawTransformed(assets.glowDisc, locoX, locoY + 2.28f, trainZ + 7.9f, locoYaw, 1.25f, 0.9f, 1f)
        GLES20.glUniform3f(uEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(uUnlit, 0f)
      }
    }

    // Trailing articulated passenger coaches following the curved rails
    val coachCount = engine.loco.coachCount
    var cursorZ = trainZ - 17.6f
    for (i in 0 until coachCount) {
      val cx = RailMath.trackCurveX(cursorZ, route.seed) + laneX
      val cy = RailMath.trackElevationY(cursorZ, route.seed)
      val yaw = RailMath.trackTangentYawDeg(cursorZ, route.seed)
      drawTransformed(coachMesh, cx, cy, cursorZ, yaw)
      drawTransformed(assets.bogie, cx, cy, cursorZ + 5.8f, yaw)
      drawTransformed(assets.bogie, cx, cy, cursorZ - 5.8f, yaw)
      cursorZ -= 18.2f
    }
  }

  private fun drawOncomingTrains(route: RouteDef, centerZ: Float) {
    for (ot in engine.oncomingTrains) {
      if (ot.z !in (centerZ - 120f)..(centerZ + 340f)) continue
      val lx = RailMath.trackCurveX(ot.z, route.seed) + ot.lane.xOffset
      val ly = RailMath.trackElevationY(ot.z, route.seed)
      val yaw = RailMath.trackTangentYawDeg(ot.z, route.seed) + 180f

      val headLoco = if (ot.isFreight) assets.wdp4d else assets.wap7
      val wagon = if (ot.isFreight) assets.freightWagon else assets.icfCoach
      val count = if (ot.isFreight) 6 else 4
      val stepLen = if (ot.isFreight) 12.8f else 18.2f

      drawTransformed(headLoco, lx, ly, ot.z, yaw)
      // Oncoming bright headlight glow
      GLES20.glUniform1f(uUnlit, 1f)
      GLES20.glUniform3f(uEmissive, 1.0f, 0.92f, 0.65f)
      drawTransformed(assets.glowDisc, lx, ly + 2.3f, ot.z - 8.1f, yaw, 1.6f, 1.2f, 1f)
      GLES20.glUniform3f(uEmissive, 0f, 0f, 0f)
      GLES20.glUniform1f(uUnlit, 0f)

      var wz = ot.z + 15.2f
      for (i in 0 until count) {
        val wx = RailMath.trackCurveX(wz, route.seed) + ot.lane.xOffset
        val wy = RailMath.trackElevationY(wz, route.seed)
        val wyaw = RailMath.trackTangentYawDeg(wz, route.seed) + 180f
        drawTransformed(wagon, wx, wy, wz, wyaw)
        wz += stepLen
      }
    }
  }

  private fun drawTransformed(
    mesh: RailMesh,
    x: Float, y: Float, z: Float,
    yawDeg: Float,
    sx: Float = 1f, sy: Float = 1f, sz: Float = 1f,
  ) {
    Matrix.setIdentityM(modelMatrix, 0)
    Matrix.translateM(modelMatrix, 0, x, y, z)
    if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
    if (sx != 1f || sy != 1f || sz != 1f) Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
    RailMath.computeNormalMatrix3(modelMatrix, normalMat3)

    GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
    GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
    GLES20.glUniformMatrix3fv(uNormalMat, 1, false, normalMat3, 0)

    mesh.draw(aPos, aNorm, aColor)
  }

  private data class Quadruple(val a: Float, val b: Float, val c: Float, val d: Float)
}
