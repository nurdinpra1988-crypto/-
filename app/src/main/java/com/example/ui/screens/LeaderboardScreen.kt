package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TopReaderItem
import com.example.ui.MainUiState
import com.example.ui.components.StatusPlaceholderCard
import com.example.ui.theme.MedalBronze
import com.example.ui.theme.MedalGold
import com.example.ui.theme.MedalSilver

@Composable
fun LeaderboardScreen(
  uiState: MainUiState,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = MedalGold,
            modifier = Modifier.size(26.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.leaderboard_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        FilledTonalButton(
          onClick = onRefresh,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.testTag("leaderboard_refresh_button"),
        ) {
          Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(text = stringResource(R.string.action_refresh), style = MaterialTheme.typography.labelMedium)
        }
      }
    }

    when {
      uiState.isLoadingLeaderboard -> {
        item { StatusPlaceholderCard(title = stringResource(R.string.label_loading), isLoading = true) }
      }
      uiState.leaderboardError != null -> {
        item { StatusPlaceholderCard(title = uiState.leaderboardError, icon = Icons.Rounded.ErrorOutline, isError = true) }
      }
      uiState.leaderboard.isEmpty() -> {
        item { StatusPlaceholderCard(title = stringResource(R.string.leaderboard_empty), icon = Icons.Rounded.EmojiEvents) }
      }
      else -> {
        itemsIndexed(uiState.leaderboard) { idx, item ->
          TopReaderCard(rank = idx + 1, item = item)
        }
      }
    }
  }
}

@Composable
private fun TopReaderCard(
  rank: Int,
  item: TopReaderItem,
) {
  val dark = isSystemInDarkTheme()
  val (bgColor, badgeColor) =
    when (rank) {
      1 -> (if (dark) Color(0xFF422C08) else Color(0xFFFEF3C7)) to MedalGold
      2 -> (if (dark) Color(0xFF28313D) else Color(0xFFE2E8F0)) to MedalSilver
      3 -> (if (dark) Color(0xFF3E220E) else Color(0xFFFFEDD5)) to MedalBronze
      else -> MaterialTheme.colorScheme.surface to MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
    }
  val titleColor = MaterialTheme.colorScheme.onSurface
  val subColor = MaterialTheme.colorScheme.onSurfaceVariant
  val pctFloat = (item.progressPct.toFloatOrNull() ?: 0f).coerceIn(0f, 100f) / 100f

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = bgColor,
    border =
      BorderStroke(
        1.dp,
        if (rank <= 3) badgeColor.copy(alpha = 0.5f)
        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
      ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.size(38.dp).clip(CircleShape).background(badgeColor),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = rank.toString(),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = if (rank <= 3) Color.White else MaterialTheme.colorScheme.primary,
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = item.name,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          color = titleColor,
        )
        Text(
          text = "ห้อง ${item.room}  •  ${item.latestType} หน้า ${item.latestPage}",
          style = MaterialTheme.typography.labelMedium,
          color = subColor,
        )
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
          progress = { pctFloat },
          modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
          color = if (rank == 1) MedalGold else MaterialTheme.colorScheme.primary,
          trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = "${item.progressPct}%",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "${item.count} ครั้ง",
          style = MaterialTheme.typography.labelSmall,
          color = subColor,
        )
      }
    }
  }
}
