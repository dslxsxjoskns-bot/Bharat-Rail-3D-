package com.example.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.GameUiState
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MistGrey
import com.example.ui.theme.RailBorder
import com.example.ui.theme.RailSlateCard
import com.example.ui.theme.RailSlateDeep
import com.example.ui.theme.RailSlateGlass
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SignalYellow

@Composable
fun BoardingOverlay(
  state: GameUiState,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = RailSlateGlass,
      shape = RoundedCornerShape(20.dp),
      border = androidx.compose.foundation.BorderStroke(2.dp, SignalGreen),
      modifier = Modifier
        .widthIn(max = 320.dp)
        .padding(20.dp),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = state.nextStationName,
          style = MaterialTheme.typography.headlineMedium,
          color = SignalYellow,
        )
        Text(
          text = stringResource(R.string.label_boarding),
          style = MaterialTheme.typography.labelSmall,
          color = CreamWhite,
        )
        LinearProgressIndicator(
          progress = { state.boardingProgress },
          color = SignalGreen,
          trackColor = Color(0xFF203247),
          modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp)),
        )
      }
    }
  }
}

@Composable
fun PauseOverlay(
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onDepot: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xAA070E17)),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = RailSlateCard,
      shape = RoundedCornerShape(22.dp),
      border = androidx.compose.foundation.BorderStroke(1.5.dp, RailBorder),
      modifier = Modifier
        .widthIn(max = 340.dp)
        .fillMaxWidth()
        .padding(20.dp),
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = stringResource(R.string.label_paused),
          style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp),
          color = SignalYellow,
        )
        Button(
          onClick = onResume,
          colors = ButtonDefaults.buttonColors(containerColor = SignalYellow, contentColor = RailSlateDeep),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resume_button"),
        ) {
          Text(stringResource(R.string.cta_resume), style = MaterialTheme.typography.labelLarge)
        }
        OutlinedButton(
          onClick = onRestart,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("restart_button"),
        ) {
          Text(stringResource(R.string.cta_restart), style = MaterialTheme.typography.labelLarge, color = CreamWhite)
        }
        OutlinedButton(
          onClick = onDepot,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("depot_button"),
        ) {
          Text(stringResource(R.string.cta_depot), style = MaterialTheme.typography.labelLarge, color = MistGrey)
        }
      }
    }
  }
}

@Composable
fun ResultOverlay(
  state: GameUiState,
  isSuccess: Boolean,
  onPrimary: () -> Unit,
  onRetry: () -> Unit,
  onDepot: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xC2060D15)),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = RailSlateCard,
      shape = RoundedCornerShape(24.dp),
      border = androidx.compose.foundation.BorderStroke(2.dp, if (isSuccess) SignalYellow else SignalRed),
      modifier = Modifier
        .widthIn(max = 380.dp)
        .fillMaxWidth()
        .padding(20.dp),
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = if (isSuccess) stringResource(R.string.label_journey_complete) else stringResource(R.string.label_game_over),
          style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp),
          color = if (isSuccess) SignalYellow else SignalRed,
        )

        if (isSuccess) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 1..3) {
              Icon(
                imageVector = if (i <= state.starsEarned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = null,
                tint = SignalYellow,
                modifier = Modifier.size(34.dp),
              )
            }
          }
        }

        Text(
          text = state.endReason,
          style = MaterialTheme.typography.bodyMedium,
          color = MistGrey,
          textAlign = TextAlign.Center,
        )

        // Score Box
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0E1A28))
            .border(1.dp, RailBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "${state.score}",
            style = MaterialTheme.typography.displayMedium.copy(
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.Bold,
              fontSize = 34.sp,
            ),
            color = CreamWhite,
          )
          Text(
            text = "${stringResource(R.string.label_best_score)}: ${state.bestScore}",
            style = MaterialTheme.typography.labelSmall,
            color = SignalYellow,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            StatChip(stringResource(R.string.label_perfect_stops), "${state.perfectStops}")
            StatChip(stringResource(R.string.label_whistles), "${state.whistlesBlown}")
            StatChip(stringResource(R.string.label_safety), "${state.safetyPercent}%")
            StatChip(stringResource(R.string.label_top_speed), "${state.topSpeedKmh.toInt()}")
          }
        }

        Spacer(Modifier.height(2.dp))

        Button(
          onClick = if (isSuccess) onPrimary else onRetry,
          colors = ButtonDefaults.buttonColors(containerColor = SignalYellow, contentColor = RailSlateDeep),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("result_primary_button"),
        ) {
          Text(
            text = if (isSuccess) stringResource(R.string.cta_next_route) else stringResource(R.string.cta_retry),
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = BarlowCondensed, fontSize = 18.sp),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onRetry,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Text(stringResource(R.string.cta_restart), style = MaterialTheme.typography.labelLarge, color = CreamWhite)
          }
          OutlinedButton(
            onClick = onDepot,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Text(stringResource(R.string.cta_depot), style = MaterialTheme.typography.labelLarge, color = MistGrey)
          }
        }
      }
    }
  }
}

@Composable
private fun StatChip(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono, fontSize = 14.sp),
      color = CreamWhite,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
      color = MistGrey,
    )
  }
}
