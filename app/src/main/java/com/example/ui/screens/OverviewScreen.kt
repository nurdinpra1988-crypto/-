package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StatsSection
import com.example.ui.MainUiState
import com.example.ui.OverviewKind
import com.example.ui.components.StatusPlaceholderCard

@Composable
fun OverviewScreen(
  uiState: MainUiState,
  onSelectKind: (OverviewKind) -> Unit,
  onOpenOverallSheet: () -> Unit,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val stats = uiState.schoolStats
  val sections =
    when (uiState.overviewKind) {
      OverviewKind.READ -> stats?.read.orEmpty()
      OverviewKind.GOAL -> stats?.goal.orEmpty()
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilterChip(
              selected = uiState.overviewKind == OverviewKind.READ,
              onClick = { onSelectKind(OverviewKind.READ) },
              label = { Text(stringResource(R.string.overview_read)) },
              leadingIcon = { Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
              modifier = Modifier.testTag("overview_read_chip"),
            )
            FilterChip(
              selected = uiState.overviewKind == OverviewKind.GOAL,
              onClick = { onSelectKind(OverviewKind.GOAL) },
              label = { Text(stringResource(R.string.overview_goal)) },
              leadingIcon = { Icon(Icons.Rounded.TrackChanges, contentDescription = null, modifier = Modifier.size(18.dp)) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                ),
              modifier = Modifier.testTag("overview_goal_chip"),
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedButton(
              onClick = onOpenOverallSheet,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
              modifier = Modifier.weight(1f).testTag("overview_sheet_button"),
            ) {
              Icon(Icons.Rounded.GridOn, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.action_open_overall_sheet), style = MaterialTheme.typography.labelMedium)
            }
            FilledTonalButton(
              onClick = onRefresh,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
              modifier = Modifier.weight(1f).testTag("overview_refresh_button"),
            ) {
              Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.action_refresh), style = MaterialTheme.typography.labelMedium)
            }
          }
          if (stats != null && stats.acYear.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "ปีการศึกษา ${stats.acYear}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    when {
      uiState.isLoadingOverview -> {
        item { StatusPlaceholderCard(title = stringResource(R.string.label_loading), isLoading = true) }
      }
      uiState.overviewError != null -> {
        item { StatusPlaceholderCard(title = uiState.overviewError, icon = Icons.Rounded.ErrorOutline, isError = true) }
      }
      sections.isEmpty() -> {
        item { StatusPlaceholderCard(title = stringResource(R.string.overview_empty), icon = Icons.Rounded.Assessment) }
      }
      else -> {
        items(sections) { section ->
          StatsTableCard(section = section)
        }
      }
    }
  }
}

@Composable
private fun StatsTableCard(section: StatsSection) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text(
        text = section.title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      Spacer(modifier = Modifier.height(10.dp))
      if (section.rows.isEmpty()) {
        Text(
          text = stringResource(R.string.overview_empty),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
          // Header row
          Row(
            modifier =
              Modifier
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(vertical = 8.dp, horizontal = 6.dp),
          ) {
            section.headers.forEachIndexed { colIdx, header ->
              Text(
                text = header,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                textAlign = if (colIdx == 0) TextAlign.Start else TextAlign.Center,
                modifier = Modifier.width(if (colIdx == 0) 136.dp else 84.dp).padding(horizontal = 4.dp),
              )
            }
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          section.rows.forEachIndexed { rIdx, row ->
            Row(
              modifier =
                Modifier
                  .background(
                    if (rIdx % 2 == 0) MaterialTheme.colorScheme.surface
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                  )
                  .padding(vertical = 8.dp, horizontal = 6.dp),
            ) {
              row.forEachIndexed { colIdx, value ->
                Text(
                  text = value,
                  style = MaterialTheme.typography.labelMedium,
                  textAlign = if (colIdx == 0) TextAlign.Start else TextAlign.Center,
                  modifier = Modifier.width(if (colIdx == 0) 136.dp else 84.dp).padding(horizontal = 4.dp),
                )
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
          }
        }
      }
    }
  }
}
