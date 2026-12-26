package com.example.game.engine

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved vertex buffer format:
 *   position (3f: x, y, z)
 *   normal   (3f: nx, ny, nz)
 *   color    (3f: r, g, b)
 * Total stride = 9 floats = 36 bytes.
 */
class RailMesh(private val data: FloatArray, val vertexCount: Int) {
  private var buffer: FloatBuffer? = null
  private var vboId: Int = 0

  fun upload() {
    if (vboId != 0) return
    val bb = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder())
    val fb = bb.asFloatBuffer().apply {
      put(data)
      position(0)
    }
    buffer = fb
    val ids = IntArray(1)
    GLES20.glGenBuffers(1, ids, 0)
    vboId = ids[0]
    if (vboId != 0) {
      GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
      GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.size * 4, fb, GLES20.GL_STATIC_DRAW)
      GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }
  }

  fun draw(posLoc: Int, normLoc: Int, colorLoc: Int) {
    if (vertexCount == 0) return
    val stride = 9 * 4
    if (vboId != 0) {
      GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
      GLES20.glEnableVertexAttribArray(posLoc)
      GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, stride, 0)
      GLES20.glEnableVertexAttribArray(normLoc)
      GLES20.glVertexAttribPointer(normLoc, 3, GLES20.GL_FLOAT, false, stride, 3 * 4)
      GLES20.glEnableVertexAttribArray(colorLoc)
      GLES20.glVertexAttribPointer(colorLoc, 3, GLES20.GL_FLOAT, false, stride, 6 * 4)
      GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
      GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }
  }

  fun release() {
    if (vboId != 0) {
      GLES20.glDeleteBuffers(1, intArrayOf(vboId), 0)
      vboId = 0
    }
    buffer = null
  }
}

/**
 * Procedural 3D mesh builder with flat-shaded crisp geometry for locomotives,
 * coaches, stations, trees, viaducts, and catenary gantries.
 */
class MeshBuilder(initialFloats: Int = 4096) {
  private var arr = FloatArray(initialFloats)
  private var size = 0

  private fun ensure(extra: Int) {
    if (size + extra > arr.size) {
      val next = IntArray(1)
      next[0] = (arr.size * 2).coerceAtLeast(size + extra)
      arr = arr.copyOf(next[0])
    }
  }

  private fun pushVertex(
    x: Float, y: Float, z: Float,
    nx: Float, ny: Float, nz: Float,
    c: Rgb,
  ) {
    ensure(9)
    arr[size++] = x
    arr[size++] = y
    arr[size++] = z
    arr[size++] = nx
    arr[size++] = ny
    arr[size++] = nz
    arr[size++] = c.r
    arr[size++] = c.g
    arr[size++] = c.b
  }

  fun addTri(
    ax: Float, ay: Float, az: Float,
    bx: Float, by: Float, bz: Float,
    cx: Float, cy: Float, cz: Float,
    color: Rgb,
    customNormal: Triple<Float, Float, Float>? = null,
  ) {
    val nx: Float
    val ny: Float
    val nz: Float
    if (customNormal != null) {
      nx = customNormal.first; ny = customNormal.second; nz = customNormal.third
    } else {
      val ux = bx - ax; val uy = by - ay; val uz = bz - az
      val vx = cx - ax; val vy = cy - ay; val vz = cz - az
      var rx = uy * vz - uz * vy
      var ry = uz * vx - ux * vz
      var rz = ux * vy - uy * vx
      val len = sqrt(rx * rx + ry * ry + rz * rz).coerceAtLeast(1e-6f)
      nx = rx / len; ny = ry / len; nz = rz / len
    }
    pushVertex(ax, ay, az, nx, ny, nz, color)
    pushVertex(bx, by, bz, nx, ny, nz, color)
    pushVertex(cx, cy, cz, nx, ny, nz, color)
  }

  /** Counter-clockwise quad facing outward. */
  fun addQuad(
    ax: Float, ay: Float, az: Float,
    bx: Float, by: Float, bz: Float,
    cx: Float, cy: Float, cz: Float,
    dx: Float, dy: Float, dz: Float,
    color: Rgb,
  ) {
    addTri(ax, ay, az, bx, by, bz, cx, cy, cz, color)
    addTri(ax, ay, az, cx, cy, cz, dx, dy, dz, color)
  }

  /** Axis-aligned box centered at (cx, cy, cz) with full dimensions (w, h, d). */
  fun addBox(
    cx: Float, cy: Float, cz: Float,
    w: Float, h: Float, d: Float,
    color: Rgb,
    topColor: Rgb = color,
    frontColor: Rgb = color,
    backColor: Rgb = color,
    sideColor: Rgb = color,
    bottomColor: Rgb = color,
  ) {
    val hx = w * 0.5f
    val hy = h * 0.5f
    val hz = d * 0.5f
    val x0 = cx - hx; val x1 = cx + hx
    val y0 = cy - hy; val y1 = cy + hy
    val z0 = cz - hz; val z1 = cz + hz

    // +Z front
    addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, frontColor)
    // -Z back
    addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, backColor)
    // +X right
    addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, sideColor)
    // -X left
    addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, sideColor)
    // +Y top
    addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, topColor)
    // -Y bottom
    addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, bottomColor)
  }

  /**
   * Tapered wedge / aerodynamic nose box from backZ (full width/height) to frontZ (tapered).
   */
  fun addTaperedNose(
    cx: Float, yBottom: Float, yTopBack: Float, yTopFront: Float,
    zBack: Float, zFront: Float,
    halfWBack: Float, halfWFront: Float,
    sideColor: Rgb, topColor: Rgb, frontColor: Rgb,
  ) {
    val bx0 = cx - halfWBack; val bx1 = cx + halfWBack
    val fx0 = cx - halfWFront; val fx1 = cx + halfWFront
    // Front
    addQuad(fx0, yBottom, zFront, fx1, yBottom, zFront, fx1, yTopFront, zFront, fx0, yTopFront, zFront, frontColor)
    // Top sloped
    addQuad(bx0, yTopBack, zBack, fx0, yTopFront, zFront, fx1, yTopFront, zFront, bx1, yTopBack, zBack, topColor)
    // Right side
    addQuad(bx1, yBottom, zBack, bx1, yTopBack, zBack, fx1, yTopFront, zFront, fx1, yBottom, zFront, sideColor)
    // Left side
    addQuad(bx0, yBottom, zBack, fx0, yBottom, zFront, fx0, yTopFront, zFront, bx0, yTopBack, zBack, sideColor)
    // Bottom
    addQuad(bx0, yBottom, zBack, bx1, yBottom, zBack, fx1, yBottom, zFront, fx0, yBottom, zFront, sideColor)
  }

  /** Vertical cylinder centered at (cx, y0..y1, cz). */
  fun addCylinderY(
    cx: Float, y0: Float, y1: Float, cz: Float,
    radiusBottom: Float, radiusTop: Float = radiusBottom,
    segments: Int = 8,
    color: Rgb,
    capTop: Boolean = true,
  ) {
    val step = (Math.PI * 2.0 / segments).toFloat()
    for (i in 0 until segments) {
      val a0 = i * step
      val a1 = (i + 1) * step
      val c0 = cos(a0); val s0 = sin(a0)
      val c1 = cos(a1); val s1 = sin(a1)
      val bx0 = cx + c0 * radiusBottom; val bz0 = cz + s0 * radiusBottom
      val bx1 = cx + c1 * radiusBottom; val bz1 = cz + s1 * radiusBottom
      val tx0 = cx + c0 * radiusTop; val tz0 = cz + s0 * radiusTop
      val tx1 = cx + c1 * radiusTop; val tz1 = cz + s1 * radiusTop
      addQuad(bx0, y0, bz0, bx1, y0, bz1, tx1, y1, tz1, tx0, y1, tz0, color)
      if (capTop) {
        addTri(cx, y1, cz, tx1, y1, tz1, tx0, y1, tz0, color)
      }
    }
  }

  /** Wheel disc aligned with X axis (rolls around X). */
  fun addWheelX(cx: Float, cy: Float, cz: Float, radius: Float, width: Float, segments: Int = 10, color: Rgb) {
    val hw = width * 0.5f
    val step = (Math.PI * 2.0 / segments).toFloat()
    for (i in 0 until segments) {
      val a0 = i * step
      val a1 = (i + 1) * step
      val y0 = cy + cos(a0) * radius; val z0 = cz + sin(a0) * radius
      val y1 = cy + cos(a1) * radius; val z1 = cz + sin(a1) * radius
      // Tread
      addQuad(cx - hw, y0, z0, cx + hw, y0, z0, cx + hw, y1, z1, cx - hw, y1, z1, color)
      // Outer cap (+X)
      addTri(cx + hw, cy, cz, cx + hw, y0, z0, cx + hw, y1, z1, color)
      // Outer cap (-X)
      addTri(cx - hw, cy, cz, cx - hw, y1, z1, cx - hw, y0, z0, color)
    }
  }

  /** Beam connecting two 3D points (great for pantograph diamond arms & cantilevers). */
  fun addBeam(
    ax: Float, ay: Float, az: Float,
    bx: Float, by: Float, bz: Float,
    thickness: Float, color: Rgb,
  ) {
    val h = thickness * 0.5f
    addQuad(ax - h, ay, az, bx - h, by, bz, bx + h, by, bz, ax + h, ay, az, color)
    addQuad(ax, ay - h, az, bx, by - h, bz, bx, by + h, bz, ax, ay + h, az, color)
    addQuad(ax, ay, az - h, bx, by, bz - h, bx, by, bz + h, ax, ay, az + h, color)
  }

  fun build(): RailMesh {
    val copy = arr.copyOf(size)
    return RailMesh(copy, size / 9)
  }
}
