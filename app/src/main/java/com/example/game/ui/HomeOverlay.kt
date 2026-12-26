package com.example.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.GameUiState
import com.example.game.model.LocomotiveType
import com.example.game.model.RouteDef
import com.example.game.model.RouteDefinitions
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LhbCrimsonLight
import com.example.ui.theme.MistGrey
import com.example.ui.theme.RailBorder
import com.example.ui.theme.RailNavy
import com.example.ui.theme.RailSlateDeep
import com.example.ui.theme.RailSlateGlass
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalYellow

/**
 * Floating depot & launch overlay over the live 3D attract-mode railway scene.
 * Keeps the upper/middle 3D viewport wide open so the locomotive shines on first launch!
 */
@Composable
fun HomeOverlay(
  state: GameUiState,
  onSelectRoute: (Int) -> Unit,
  onSelectLoco: (LocomotiveType) -> Unit,
  onToggleMute: () -> Unit,
  onStart: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          0f to Color(0x990A1420),
          0.32f to Color(0x180A1420),
          0.62f to Color(0x450A1420),
          1f to Color(0xE808111B),
        ),
      )
      .windowInsetsPadding(WindowInsets.safeDrawing),
  ) {
    // Top Brand Header + Best Score + Mute
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Column {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // Iconic yellow/black enamel accent bar
          Box(
            modifier = Modifier
              .size(width = 6.dp, height = 38.dp)
              .clip(RoundedCornerShape(3.dp))
              .background(
                Brush.verticalGradient(listOf(SignalYellow, LhbCrimsonLight)),
              ),
          )
          Column {
            Text(
              text = stringResource(R.string.title_brand),
              style = MaterialTheme.typography.displayMedium.copy(
                fontFamily = BarlowCondensed,
                fontSize = 36.sp,
                letterSpacing = 2.sp,
              ),
              color = CreamWhite,
            )
            Text(
              text = stringResource(R.string.title_sub),
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMono,
                letterSpacing = 1.8.sp,
              ),
              color = SignalYellow,
            )
          }
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (state.bestScore > 0) {
          Surface(
            color = RailSlateGlass,
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, SignalYellow.copy(alpha = 0.55f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = SignalYellow,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "${state.bestScore}",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                color = CreamWhite,
              )
            }
          }
        }

        Surface(
          color = RailSlateGlass,
          shape = CircleShape,
          border = androidx.compose.foundation.BorderStroke(1.dp, RailBorder),
        ) {
          IconButton(
            onClick = onToggleMute,
            modifier = Modifier.testTag("home_mute_button"),
          ) {
            Icon(
              imageVector = if (state.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
              contentDescription = stringResource(R.string.cd_audio),
              tint = if (state.isMuted) MistGrey else SignalYellow,
            )
          }
        }
      }
    }

    // Bottom Selection Deck anchored cleanly at the bottom
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .widthIn(max = 640.dp)
        .fillMaxWidth()
        .padding(bottom = 14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Route Picker
      SectionHeader(text = stringResource(R.string.section_route))
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        itemsIndexed(RouteDefinitions.routes) { index, route ->
          RouteCard(
            route = route,
            selected = state.selectedRouteIndex == index,
            completed = state.completedRouteIds.contains(route.id),
            onClick = { onSelectRoute(index) },
            modifier = Modifier.testTag("route_card_${route.id}"),
          )
        }
      }

      // Locomotive Picker
      SectionHeader(text = stringResource(R.string.section_loco))
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        itemsIndexed(LocomotiveType.entries) { _, loco ->
          LocoCard(
            loco = loco,
            selected = state.selectedLoco == loco,
            onClick = { onSelectLoco(loco) },
            modifier = Modifier.testTag("loco_card_${loco.id}"),
          )
        }
      }

      // Primary Launch CTA
      Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Button(
          onClick = onStart,
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = SignalYellow,
            contentColor = RailSlateDeep,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .testTag("depart_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(28.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.cta_drive),
            style = MaterialTheme.typography.headlineMedium.copy(
              fontFamily = BarlowCondensed,
              fontSize = 24.sp,
              letterSpacing = 1.6.sp,
              fontWeight = FontWeight.Bold,
            ),
          )
        }
      }
    }
  }
}

@Composable
private fun SectionHeader(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelSmall.copy(
      fontFamily = JetBrainsMono,
      letterSpacing = 1.6.sp,
    ),
    color = MistGrey,
    modifier = Modifier.padding(horizontal = 18.dp),
  )
}

@Composable
private fun RouteCard(
  route: RouteDef,
  selected: Boolean,
  completed: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val borderColor = if (selected) SignalYellow else RailBorder.copy(alpha = 0.7f)
  val bg = if (selected) RailNavy.copy(alpha = 0.94f) else RailSlateGlass

  Column(
    modifier = modifier
      .width(208.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(bg)
      .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(route.accentColor),
        )
        Text(
          text = route.distanceLabel,
          style = MaterialTheme.typography.labelSmall,
          color = route.accentColor,
        )
      }
      if (completed) {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = "Completed",
          tint = SignalGreen,
          modifier = Modifier.size(16.dp),
        )
      }
    }
    Text(
      text = route.name,
      style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
      color = CreamWhite,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = route.subtitle,
      style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
      color = MistGrey,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun LocoCard(
  loco: LocomotiveType,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val borderColor = if (selected) SignalYellow else RailBorder.copy(alpha = 0.7f)
  val bg = if (selected) RailNavy.copy(alpha = 0.94f) else RailSlateGlass

  Row(
    modifier = modifier
      .width(178.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(bg)
      .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Mini Indian Railways Livery Swatch
    Box(
      modifier = Modifier
        .size(width = 14.dp, height = 42.dp)
        .clip(RoundedCornerShape(4.dp))
        .background(loco.primaryColor),
    ) {
      Box(
        modifier = Modifier
          .align(Alignment.Center)
          .fillMaxWidth()
          .height(14.dp)
          .background(loco.stripeColor),
      )
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Train,
          contentDescription = null,
          tint = if (selected) SignalYellow else MistGrey,
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = loco.shortTag,
          style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp),
          color = CreamWhite,
        )
      }
      Text(
        text = loco.subtitle,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.sp),
        color = MistGrey,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Speed,
          contentDescription = null,
          tint = SignalYellow,
          modifier = Modifier.size(12.dp),
        )
        Text(
          text = "${loco.maxSpeedKmh.toInt()} KM/H",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
          color = SignalYellow,
        )
      }
    }
  }
}
