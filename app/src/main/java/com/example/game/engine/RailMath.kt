package com.example.game.engine

import android.opengl.Matrix
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight 3D math and RGB color helper for the OpenGL ES 2.0 renderer.
 */
data class Rgb(val r: Float, val g: Float, val b: Float)

object RailMath {
  /**
   * Computes smooth lateral track curvature offset at distance Z along the route.
   * Creates rolling, authentic broad-gauge curves instead of a flat dead-straight rail!
   */
  fun trackCurveX(worldZ: Float, routeSeed: Int): Float {
    val freq1 = when (routeSeed) {
      0 -> 0.0024f // Konkan sweeping coastal curves
      1 -> 0.0014f // Northern Rajdhani wide high-speed bends
      else -> 0.0033f // Deccan Ghat dramatic mountain curves
    }
    val amp1 = when (routeSeed) {
      0 -> 18f
      1 -> 11f
      else -> 24f
    }
    val freq2 = freq1 * 2.1f
    val amp2 = amp1 * 0.35f
    return sin(worldZ * freq1).toFloat() * amp1 + sin(worldZ * freq2 + 1.2f).toFloat() * amp2
  }

  /** Derivative dX/dZ for orienting locomotives, coaches, signals, and masts tangent to rails. */
  fun trackTangentYawDeg(worldZ: Float, routeSeed: Int): Float {
    val eps = 1.5f
    val x0 = trackCurveX(worldZ - eps, routeSeed)
    val x1 = trackCurveX(worldZ + eps, routeSeed)
    val dx = x1 - x0
    val dz = 2f * eps
    return Math.toDegrees(kotlin.math.atan2(dx.toDouble(), dz.toDouble())).toFloat()
  }

  /**
   * Elevation profile along the route (smooth gentle grades).
   */
  fun trackElevationY(worldZ: Float, routeSeed: Int): Float {
    return when (routeSeed) {
      0 -> (sin(worldZ * 0.0018f) * 1.4f).toFloat()
      1 -> 0f
      else -> (sin(worldZ * 0.0022f) * 2.6f + cos(worldZ * 0.0009f) * 1.8f).toFloat()
    }
  }

  fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

  fun lerpRgb(a: Rgb, b: Rgb, t: Float): Rgb {
    val k = t.coerceIn(0f, 1f)
    return Rgb(
      r = a.r + (b.r - a.r) * k,
      g = a.g + (b.g - a.g) * k,
      b = a.b + (b.b - a.b) * k,
    )
  }

  fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
  }

  fun computeNormalMatrix3(mv: FloatArray, out9: FloatArray) {
    // Upper-left 3x3 works cleanly for rigid + uniform-scale transforms; fallback transpose-safe copy
    out9[0] = mv[0]; out9[1] = mv[1]; out9[2] = mv[2]
    out9[3] = mv[4]; out9[4] = mv[5]; out9[5] = mv[6]
    out9[6] = mv[8]; out9[7] = mv[9]; out9[8] = mv[10]
  }

  fun setLookAt(
    rm: FloatArray,
    eyeX: Float, eyeY: Float, eyeZ: Float,
    centerX: Float, centerY: Float, centerZ: Float,
    upX: Float = 0f, upY: Float = 1f, upZ: Float = 0f,
  ) {
    Matrix.setLookAtM(rm, 0, eyeX, eyeY, eyeZ, centerX, centerY, centerZ, upX, upY, upZ)
  }
}
