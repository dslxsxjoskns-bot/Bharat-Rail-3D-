package com.example.game.engine

import android.opengl.GLES20

/**
 * Hand-crafted GLSL ES 2.0 shaders:
 *  - Lit world shader with directional sun, hemisphere ambient, soft specular sheen,
 *    exponential atmospheric distance fog, and optional unlit emissive tint.
 *  - Sky gradient dome shader with sun/moon disc glow.
 */
object RailShaders {

  const val WORLD_VERTEX_SHADER = """
    uniform mat4 uMVP;
    uniform mat4 uModel;
    uniform mat3 uNormalMatrix;

    attribute vec3 aPosition;
    attribute vec3 aNormal;
    attribute vec3 aColor;

    varying vec3 vColor;
    varying vec3 vNormal;
    varying vec3 vWorldPos;

    void main() {
      vec4 worldPos = uModel * vec4(aPosition, 1.0);
      vWorldPos = worldPos.xyz;
      vNormal = normalize(uNormalMatrix * aNormal);
      vColor = aColor;
      gl_Position = uMVP * vec4(aPosition, 1.0);
    }
  """

  const val WORLD_FRAGMENT_SHADER = """
    precision mediump float;

    uniform vec3 uSunDir;
    uniform vec3 uSunColor;
    uniform vec3 uSkyAmbient;
    uniform vec3 uGroundAmbient;
    uniform vec3 uFogColor;
    uniform float uFogStart;
    uniform float uFogEnd;
    uniform vec3 uCameraPos;
    uniform vec3 uEmissive;
    uniform float uUnlit;
    uniform float uAlpha;

    varying vec3 vColor;
    varying vec3 vNormal;
    varying vec3 vWorldPos;

    void main() {
      vec3 base = vColor;
      vec3 lit;
      if (uUnlit > 0.5) {
        lit = base + uEmissive;
      } else {
        vec3 n = normalize(vNormal);
        vec3 l = normalize(uSunDir);
        float ndl = max(dot(n, l), 0.0);
        // Hemisphere ambient for rich shadow fill (sky above, warm bounce below)
        float hemi = n.y * 0.5 + 0.5;
        vec3 ambient = mix(uGroundAmbient, uSkyAmbient, hemi);
        // Subtle specular highlight for metallic rails & loco roof
        vec3 v = normalize(uCameraPos - vWorldPos);
        vec3 h = normalize(l + v);
        float spec = pow(max(dot(n, h), 0.0), 22.0) * 0.16;
        lit = base * (ambient + uSunColor * ndl) + uSunColor * spec + uEmissive;
      }

      float dist = length(vWorldPos - uCameraPos);
      float fogFactor = clamp((dist - uFogStart) / max(uFogEnd - uFogStart, 1.0), 0.0, 1.0);
      fogFactor = fogFactor * fogFactor;
      vec3 finalRgb = mix(lit, uFogColor, fogFactor);
      gl_FragColor = vec4(finalRgb, uAlpha);
    }
  """

  const val SKY_VERTEX_SHADER = """
    attribute vec2 aPos;
    varying vec2 vUv;
    void main() {
      vUv = aPos * 0.5 + 0.5;
      gl_Position = vec4(aPos, 0.9999, 1.0);
    }
  """

  const val SKY_FRAGMENT_SHADER = """
    precision mediump float;

    uniform vec3 uTopColor;
    uniform vec3 uMidColor;
    uniform vec3 uHorizonColor;
    uniform vec3 uSunColor;
    uniform vec2 uSunPos;
    uniform float uSunGlow;

    varying vec2 vUv;

    void main() {
      float h = clamp((vUv.y - 0.34) / 0.66, 0.0, 1.0);
      vec3 col;
      if (h < 0.35) {
        col = mix(uHorizonColor, uMidColor, h / 0.35);
      } else {
        col = mix(uMidColor, uTopColor, (h - 0.35) / 0.65);
      }
      // Subtle sun / twilight orb
      vec2 d = (vUv - uSunPos) * vec2(1.0, 1.35);
      float dist = length(d);
      float halo = exp(-dist * 7.5) * uSunGlow;
      float disc = smoothstep(0.068, 0.052, dist) * uSunGlow;
      col += uSunColor * (halo * 0.45 + disc * 0.9);
      gl_FragColor = vec4(col, 1.0);
    }
  """

  fun compileProgram(vsSrc: String, fsSrc: String): Int {
    val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsSrc)
    val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSrc)
    val program = GLES20.glCreateProgram()
    GLES20.glAttachShader(program, vs)
    GLES20.glAttachShader(program, fs)
    GLES20.glLinkProgram(program)
    val status = IntArray(1)
    GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0)
    if (status[0] == 0) {
      val log = GLES20.glGetProgramInfoLog(program)
      GLES20.glDeleteProgram(program)
      throw RuntimeException("Shader link failed: $log")
    }
    return program
  }

  private fun compileShader(type: Int, src: String): Int {
    val shader = GLES20.glCreateShader(type)
    GLES20.glShaderSource(shader, src)
    GLES20.glCompileShader(shader)
    val status = IntArray(1)
    GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
    if (status[0] == 0) {
      val log = GLES20.glGetShaderInfoLog(shader)
      GLES20.glDeleteShader(shader)
      throw RuntimeException("Shader compile failed: $log")
    }
    return shader
  }
}
