package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Subtle locomotive cab windshield frame drawn over the 3D view when CameraMode.CAB is active.
 */
@Composable
fun CabWindshieldOverlay(
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height
    val pillarColor = Color(0xFF0D141C)

    // Left corner pillar
    val leftPillar = Path().apply {
      moveTo(0f, 0f)
      lineTo(w * 0.06f, 0f)
      lineTo(w * 0.03f, h)
      lineTo(0f, h)
      close()
    }
    drawPath(leftPillar, pillarColor)

    // Right corner pillar
    val rightPillar = Path().apply {
      moveTo(w, 0f)
      lineTo(w * 0.94f, 0f)
      lineTo(w * 0.97f, h)
      lineTo(w, h)
      close()
    }
    drawPath(rightPillar, pillarColor)

    // Top sun visor bar
    drawLine(
      color = pillarColor,
      start = Offset(0f, h * 0.015f),
      end = Offset(w, h * 0.015f),
      strokeWidth = h * 0.06f,
    )

    // Subtle center windshield divider mullion (classic WAP-7 dual-pane cab!)
    drawLine(
      color = Color(0xCC111923),
      start = Offset(w * 0.5f, 0f),
      end = Offset(w * 0.5f, h * 0.62f),
      strokeWidth = w * 0.016f,
    )

    // Parked wiper blades
    drawLine(
      color = Color(0xAA0C1116),
      start = Offset(w * 0.28f, h * 0.66f),
      end = Offset(w * 0.19f, h * 0.44f),
      strokeWidth = 5f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = Color(0xAA0C1116),
      start = Offset(w * 0.72f, h * 0.66f),
      end = Offset(w * 0.81f, h * 0.44f),
      strokeWidth = 5f,
      cap = StrokeCap.Round,
    )

    // Subtle glare hairline along top brow
    drawLine(
      color = accentColor.copy(alpha = 0.35f),
      start = Offset(w * 0.08f, h * 0.048f),
      end = Offset(w * 0.92f, h * 0.048f),
      strokeWidth = 3f,
      cap = StrokeCap.Round,
    )
  }
}
