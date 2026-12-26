package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.GameUiState
import com.example.game.model.SignalAspect
import com.example.game.model.TrackLane
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LhbCrimson
import com.example.ui.theme.LhbCrimsonLight
import com.example.ui.theme.MistGrey
import com.example.ui.theme.RailBorder
import com.example.ui.theme.RailSlateDeep
import com.example.ui.theme.RailSlateGlass
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SignalYellow
import kotlin.math.abs

/**
 * Full-screen tactile driving HUD engineered for zero clutter and effortless thumb control
 * on both portrait and landscape phones/tablets.
 */
@Composable
fun DrivingHud(
  state: GameUiState,
  onThrottleChange: (Int) -> Unit,
  onBrakeChange: (Float) -> Unit,
  onEmergencyToggle: () -> Unit,
  onSwitchTrack: (TrackLane) -> Unit,
  onHornChange: (Boolean) -> Unit,
  onCycleCamera: () -> Unit,
  onToggleHeadlight: () -> Unit,
  onToggleMute: () -> Unit,
  onPause: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current

  Box(
    modifier = modifier
      .fillMaxSize()
      .windowInsetsPadding(WindowInsets.safeDrawing),
  ) {
    // ── TOP TELEMETRY & SIGNAL STRIP ─────────────────────────────────────────
    Column(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Indian Railways Yellow/Black Station Departure Pill + Signal Aspect
        Surface(
          color = RailSlateGlass,
          shape = RoundedCornerShape(14.dp),
          border = androidx.compose.foundation.BorderStroke(1.dp, RailBorder),
          modifier = Modifier.weight(1f, fill = false),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            SignalAspectLight(aspect = state.currentSignal)

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(SignalYellow)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                  Text(
                    text = state.nextStationCode,
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontFamily = BarlowCondensed,
                      fontWeight = FontWeight.Bold,
                      fontSize = 11.sp,
                    ),
                    color = RailSlateDeep,
                  )
                }
                Text(
                  text = state.nextStationName,
                  style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                  color = CreamWhite,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              val distText = when {
                state.inStopZone -> "STOP ZONE · BRAKE!"
                state.distanceToStationM < 0f -> "OVERSHOT ${abs(state.distanceToStationM).toInt()}m"
                else -> "${state.distanceToStationM.toInt()}m · STOP ${state.stationProgressIndex + 1}/${state.totalStops}"
              }
              Text(
                text = "$distText  ·  PTS ${state.score}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (state.inStopZone) SignalGreen else MistGrey,
                maxLines = 1,
              )
            }
          }
        }

        Spacer(Modifier.width(6.dp))

        // Compact Icon Controls (48dp touch targets!)
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(RailSlateGlass)
            .border(1.dp, RailBorder, RoundedCornerShape(14.dp)),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onCycleCamera,
            modifier = Modifier.testTag("camera_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Videocam,
              contentDescription = stringResource(R.string.cd_camera),
              tint = SignalYellow,
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = onToggleHeadlight,
            modifier = Modifier.testTag("headlight_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.LightMode,
              contentDescription = stringResource(R.string.cd_headlight),
              tint = if (state.headlightOn) SignalYellow else MistGrey,
              modifier = Modifier.size(19.dp),
            )
          }
          IconButton(
            onClick = onToggleMute,
            modifier = Modifier.testTag("hud_mute_button"),
          ) {
            Icon(
              imageVector = if (state.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
              contentDescription = stringResource(R.string.cd_audio),
              tint = if (state.isMuted) MistGrey else CreamWhite,
              modifier = Modifier.size(19.dp),
            )
          }
          IconButton(
            onClick = onPause,
            modifier = Modifier.testTag("pause_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Pause,
              contentDescription = stringResource(R.string.cd_pause),
              tint = CreamWhite,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      // Slim route progress bar
      LinearProgressIndicator(
        progress = { state.routeProgress },
        color = SignalYellow,
        trackColor = Color(0x55162436),
        modifier = Modifier
          .fillMaxWidth()
          .height(3.dp)
          .clip(RoundedCornerShape(2.dp)),
      )

      // Urgent Hazard / Whistle / Stop Zone Alerts
      val switchWarn = state.switchWarningText
      if (switchWarn != null) {
        AlertPill(
          text = switchWarn,
          bg = SignalRed.copy(alpha = 0.92f),
          textColor = CreamWhite,
          icon = Icons.Rounded.Warning,
        )
      } else if (state.inStopZone) {
        AlertPill(
          text = "STOP ZONE — BRING TRAIN TO 0 KM/H",
          bg = SignalGreen.copy(alpha = 0.92f),
          textColor = RailSlateDeep,
        )
      } else if (state.whistlePromptActive) {
        AlertPill(
          text = "W/L CROSSING AHEAD — BLOW HORN!",
          bg = SignalYellow.copy(alpha = 0.92f),
          textColor = RailSlateDeep,
          icon = Icons.Rounded.Campaign,
        )
      } else if (state.overspeeding) {
        AlertPill(
          text = "OVERSPEED — LIMIT ${state.speedLimitKmh.toInt()} KM/H",
          bg = SignalAmber.copy(alpha = 0.92f),
          textColor = RailSlateDeep,
          icon = Icons.Rounded.Warning,
        )
      }

      // Animated Event Toast Banner
      AnimatedVisibility(
        visible = state.banner != null && switchWarn == null,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = Modifier.align(Alignment.CenterHorizontally),
      ) {
        state.banner?.let { b ->
          val accent = when {
            b.isWarning -> SignalRed
            b.isPositive -> SignalGreen
            else -> SignalYellow
          }
          Surface(
            color = RailSlateGlass,
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, accent),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = b.message,
                style = MaterialTheme.typography.labelLarge.copy(
                  fontSize = 15.sp,
                  letterSpacing = 1.sp,
                ),
                color = accent,
              )
              if (b.subMessage.isNotBlank()) {
                Text(
                  text = b.subMessage,
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                  color = CreamWhite,
                )
              }
            }
          }
        }
      }
    }

    // ── BOTTOM LOCO PILOT CONTROL DESK ───────────────────────────────────────
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(
            listOf(Color.Transparent, Color(0xCC09121D), Color(0xEE070E17)),
          ),
        )
        .padding(horizontal = 10.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Row 1: Speedometer + Horn + Track Switcher
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        SpeedometerGauge(
          speedKmh = state.speedKmh,
          maxSpeedKmh = state.selectedLoco.maxSpeedKmh,
          limitKmh = state.speedLimitKmh,
          overspeeding = state.overspeeding,
        )

        // Press-and-Hold Authentic Dual-Tone Horn
        val hornBg = if (state.isHornActive) SignalYellow else if (state.whistlePromptActive) Color(0xFF4A3B08) else RailSlateGlass
        val hornBorder = if (state.isHornActive || state.whistlePromptActive) SignalYellow else RailBorder
        val hornText = if (state.isHornActive) RailSlateDeep else SignalYellow
        Box(
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(hornBg)
            .border(1.5.dp, hornBorder, RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
              detectTapGestures(
                onPress = {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  onHornChange(true)
                  try {
                    tryAwaitRelease()
                  } finally {
                    onHornChange(false)
                  }
                },
              )
            }
            .padding(horizontal = 16.dp)
            .testTag("horn_button"),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Campaign,
              contentDescription = stringResource(R.string.cd_horn),
              tint = hornText,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = stringResource(R.string.label_horn),
              style = MaterialTheme.typography.labelLarge,
              color = hornText,
            )
          }
        }

        // Left / Right Track Turnout Switch Buttons
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(RailSlateGlass)
            .border(1.dp, RailBorder, RoundedCornerShape(16.dp))
            .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          SwitchLaneButton(
            label = "L",
            active = state.targetLane == TrackLane.LEFT,
            isLeft = true,
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onSwitchTrack(TrackLane.LEFT)
            },
            modifier = Modifier.testTag("switch_left_button"),
          )
          SwitchLaneButton(
            label = "R",
            active = state.targetLane == TrackLane.RIGHT,
            isLeft = false,
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onSwitchTrack(TrackLane.RIGHT)
            },
            modifier = Modifier.testTag("switch_right_button"),
          )
        }
      }

      // Row 2: Throttle Notches (N · 1 · 2 · 3 · 4 · 5)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(RailSlateGlass)
          .border(1.dp, RailBorder, RoundedCornerShape(14.dp))
          .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = stringResource(R.string.label_throttle),
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = MistGrey,
          modifier = Modifier.width(28.dp),
        )
        for (notch in 0..5) {
          val active = state.throttleNotch == notch && !state.emergencyBrake
          val lit = notch in 1..state.throttleNotch && !state.emergencyBrake
          val bg = when {
            active && notch == 0 -> Color(0xFF33475E)
            active -> SignalGreen
            lit -> SignalGreen.copy(alpha = 0.35f)
            else -> Color(0xFF152231)
          }
          Box(
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .height(48.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(bg)
              .border(
                width = if (active) 1.5.dp else 1.dp,
                color = if (active) CreamWhite else RailBorder.copy(alpha = 0.5f),
                shape = RoundedCornerShape(10.dp),
              )
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onThrottleChange(notch)
              }
              .testTag("throttle_notch_$notch"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = if (notch == 0) "N" else "$notch",
              style = MaterialTheme.typography.labelLarge.copy(fontSize = 18.sp),
              color = if (active && notch > 0) RailSlateDeep else CreamWhite,
            )
          }
        }
      }

      // Row 3: Progressive Air Brake Slider + Emergency Brake
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(RailSlateGlass)
          .border(1.dp, RailBorder, RoundedCornerShape(14.dp))
          .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.label_brake),
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = if (state.brakeLevel > 0.1f) SignalAmber else MistGrey,
        )
        Slider(
          value = if (state.emergencyBrake) 1f else state.brakeLevel,
          onValueChange = onBrakeChange,
          colors = SliderDefaults.colors(
            thumbColor = if (state.emergencyBrake || state.brakeLevel > 0.6f) SignalRed else SignalAmber,
            activeTrackColor = if (state.emergencyBrake) SignalRed else SignalAmber,
            inactiveTrackColor = Color(0xFF233447),
          ),
          modifier = Modifier
            .weight(1f)
            .testTag("brake_slider"),
        )
        Box(
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (state.emergencyBrake) SignalRed else LhbCrimson.copy(alpha = 0.72f))
            .border(1.dp, if (state.emergencyBrake) CreamWhite else SignalRed, RoundedCornerShape(10.dp))
            .clickable {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              onEmergencyToggle()
            }
            .padding(horizontal = 12.dp)
            .testTag("emergency_brake_button"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = stringResource(R.string.label_emerg),
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
            color = CreamWhite,
          )
        }
      }
    }
  }
}

@Composable
private fun SignalAspectLight(aspect: SignalAspect) {
  Column(
    modifier = Modifier
      .clip(RoundedCornerShape(8.dp))
      .background(Color(0xFF0A0F15))
      .border(1.dp, Color(0xFF334458), RoundedCornerShape(8.dp))
      .padding(horizontal = 4.dp, vertical = 4.dp),
    verticalArrangement = Arrangement.spacedBy(3.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    val off = Color(0xFF252D36)
    Box(Modifier.size(8.dp).clip(CircleShape).background(if (aspect == SignalAspect.RED) SignalRed else off))
    Box(Modifier.size(8.dp).clip(CircleShape).background(if (aspect == SignalAspect.YELLOW) SignalAmber else off))
    Box(Modifier.size(8.dp).clip(CircleShape).background(if (aspect == SignalAspect.GREEN) SignalGreen else off))
  }
}

@Composable
private fun SpeedometerGauge(
  speedKmh: Float,
  maxSpeedKmh: Float,
  limitKmh: Float,
  overspeeding: Boolean,
) {
  val accent = if (overspeeding) SignalRed else SignalYellow
  Box(
    modifier = Modifier
      .size(width = 104.dp, height = 66.dp)
      .clip(RoundedCornerShape(16.dp))
      .background(RailSlateGlass)
      .border(1.dp, if (overspeeding) SignalRed else RailBorder, RoundedCornerShape(16.dp)),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
      val startAngle = 155f
      val sweepTotal = 230f
      val stroke = Stroke(width = 7f, cap = StrokeCap.Round)
      val arcSize = Size(size.width, size.width)
      val topLeft = Offset(0f, (size.height - size.width * 0.48f).coerceAtLeast(0f) * 0.25f)

      // Track background arc
      drawArc(
        color = Color(0xFF24364B),
        startAngle = startAngle,
        sweepAngle = sweepTotal,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = stroke,
      )
      // Current speed sweep
      val frac = (speedKmh / maxSpeedKmh).coerceIn(0f, 1f)
      drawArc(
        color = accent,
        startAngle = startAngle,
        sweepAngle = sweepTotal * frac,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = stroke,
      )
      // Limit tick marker
      val limitFrac = (limitKmh / maxSpeedKmh).coerceIn(0f, 1f)
      drawArc(
        color = SignalGreen,
        startAngle = startAngle + sweepTotal * limitFrac - 3f,
        sweepAngle = 6f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = 10f, cap = StrokeCap.Butt),
      )
    }
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(top = 12.dp),
    ) {
      Text(
        text = "${speedKmh.toInt()}",
        style = MaterialTheme.typography.headlineMedium.copy(
          fontFamily = JetBrainsMono,
          fontSize = 24.sp,
          fontWeight = FontWeight.Bold,
        ),
        color = if (overspeeding) SignalRed else CreamWhite,
      )
      Text(
        text = "KM/H · L${limitKmh.toInt()}",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
        color = MistGrey,
      )
    }
  }
}

@Composable
private fun SwitchLaneButton(
  label: String,
  active: Boolean,
  isLeft: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .size(width = 50.dp, height = 48.dp)
      .clip(RoundedCornerShape(12.dp))
      .background(if (active) LhbCrimsonLight else Color(0xFF152231))
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      if (isLeft) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
          contentDescription = stringResource(R.string.cd_switch_left),
          tint = CreamWhite,
          modifier = Modifier.size(18.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
        color = CreamWhite,
      )
      if (!isLeft) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
          contentDescription = stringResource(R.string.cd_switch_right),
          tint = CreamWhite,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun AlertPill(
  text: String,
  bg: Color,
  textColor: Color,
  icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(bg)
      .padding(horizontal = 12.dp, vertical = 7.dp),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = textColor,
        modifier = Modifier.size(16.dp),
      )
      Spacer(Modifier.width(6.dp))
    }
    Text(
      text = text,
      style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, letterSpacing = 0.8.sp),
      color = textColor,
    )
  }
}
