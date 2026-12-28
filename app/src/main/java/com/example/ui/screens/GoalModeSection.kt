package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GoalMenuGroup
import com.example.ui.MainUiState
import com.example.ui.components.CompactDropdownField
import com.example.ui.components.StatusPlaceholderCard
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.PassedGreen
import com.example.ui.theme.PassedGreenContainer
import com.example.ui.theme.PassedGreenContainerDark

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalModeSection(
  uiState: MainUiState,
  onSelectCategory: (Int) -> Unit,
  onToggleCell: (studentName: String, itemId: String, checked: Boolean) -> Unit,
  onToggleAllForItem: (itemId: String, checked: Boolean) -> Unit,
) {
  if (uiState.isLoadingGoals) {
    StatusPlaceholderCard(title = stringResource(R.string.label_loading), isLoading = true)
    return
  }
  val error = uiState.goalError
  if (error != null) {
    StatusPlaceholderCard(title = error, icon = Icons.Rounded.ErrorOutline, isError = true)
    return
  }
  val group: GoalMenuGroup? = uiState.goalMenu.getOrNull(uiState.selectedGoalIndex)
  if (group == null) {
    StatusPlaceholderCard(title = stringResource(R.string.overview_empty), icon = Icons.Rounded.Info)
    return
  }

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      val options =
        uiState.goalMenu.mapIndexed { idx, m -> idx.toString() to "${idx + 1}. ${m.title}" }
      CompactDropdownField(
        label = stringResource(R.string.select_goal),
        selectedLabel = "${uiState.selectedGoalIndex + 1}. ${group.title}",
        options = options,
        onSelect = { it.toIntOrNull()?.let(onSelectCategory) },
        testTag = "goal_category_dropdown",
      )
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "ชั้น ${uiState.goalGrade}  |  ปี ${uiState.goalAcYear}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (group.auto) {
          Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            shape = RoundedCornerShape(6.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = stringResource(R.string.goal_auto_badge),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            }
          }
        }
      }
      if (group.note.isNotBlank()) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = group.note,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.tertiary,
        )
      }
      if (!group.auto && uiState.readingDrafts.isNotEmpty() && group.items.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "ติ๊กทั้งห้องอย่างรวดเร็ว:",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          group.items.forEach { item ->
            val allChecked =
              uiState.readingDrafts.all { draft ->
                val key = "${draft.name}||${item.id}"
                uiState.goalEdits[key] ?: (uiState.goalState[draft.name]?.get(item.id) == true)
              }
            TextButton(onClick = { onToggleAllForItem(item.id, !allChecked) }) {
              Text(
                text = "${if (allChecked) "ล้าง" else "ทั้งหมด"}: ${item.label}",
                style = MaterialTheme.typography.labelSmall,
              )
            }
          }
        }
      }
    }
  }

  Spacer(modifier = Modifier.height(10.dp))

  val dark = isSystemInDarkTheme()
  val passedBg = if (dark) PassedGreenContainerDark else PassedGreenContainer
  val passedAccent = if (dark) Color(0xFF34D399) else PassedGreen

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    uiState.readingDrafts.forEachIndexed { idx, student ->
      val passedCount =
        group.items.count { item ->
          val key = "${student.name}||${item.id}"
          uiState.goalEdits[key] ?: (uiState.goalState[student.name]?.get(item.id) == true)
        }
      val isAllPassed = group.items.isNotEmpty() && passedCount == group.items.size

      Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isAllPassed) passedBg else MaterialTheme.colorScheme.surface,
        border =
          if (isAllPassed) BorderStroke(1.dp, passedAccent.copy(alpha = 0.45f))
          else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "${idx + 1}. ${student.name}",
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f),
            )
            Surface(
              color =
                if (isAllPassed) PassedGreen
                else MaterialTheme.colorScheme.tertiaryContainer,
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = "$passedCount/${group.items.size}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isAllPassed) Color.White else MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            group.items.forEach { item ->
              val key = "${student.name}||${item.id}"
              val checked = uiState.goalEdits[key] ?: (uiState.goalState[student.name]?.get(item.id) == true)
              FilterChip(
                selected = checked,
                enabled = !group.auto,
                onClick = { onToggleCell(student.name, item.id, !checked) },
                label = {
                  Text(text = item.label, style = MaterialTheme.typography.labelMedium)
                },
                leadingIcon = {
                  Icon(
                    imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = passedAccent.copy(alpha = 0.2f),
                    selectedLabelColor = passedAccent,
                    selectedLeadingIconColor = passedAccent,
                  ),
              )
            }
          }
        }
      }
    }
  }
}
