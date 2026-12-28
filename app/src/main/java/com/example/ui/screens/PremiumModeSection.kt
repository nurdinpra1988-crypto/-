package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.MainUiState
import com.example.ui.components.CompactDropdownField
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.StatusPlaceholderCard
import com.example.ui.theme.PremiumPurple
import com.example.ui.theme.PremiumPurpleContainer
import com.example.ui.theme.PremiumPurpleContainerDark

@Composable
fun PremiumModeSection(
  uiState: MainUiState,
  onAddStudent: (homeRoom: String, studentName: String) -> Unit,
  onRemoveStudent: (studentName: String) -> Unit,
  onUpdateSurah: (index: Int, surahNo: Int) -> Unit,
  onUpdateAyah: (index: Int, ayahText: String) -> Unit,
  onUpdateDone: (index: Int, done: Boolean) -> Unit,
) {
  var selectedRoom by remember(uiState.roomOrder) {
    mutableStateOf(uiState.roomOrder.firstOrNull().orEmpty())
  }
  val studentsInRoom = uiState.rooms[selectedRoom].orEmpty()
  var selectedStudent by remember(selectedRoom, studentsInRoom) {
    mutableStateOf(studentsInRoom.firstOrNull().orEmpty())
  }
  var removeCandidate by remember { mutableStateOf<String?>(null) }

  val dark = isSystemInDarkTheme()
  val purpleBg = if (dark) PremiumPurpleContainerDark else PremiumPurpleContainer.copy(alpha = 0.72f)
  val purpleAccent = if (dark) Color(0xFFD8B4FE) else PremiumPurple

  // Header box for adding students to Premium memorization class
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = purpleBg,
    border = BorderStroke(1.dp, purpleAccent.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.Star,
          contentDescription = null,
          tint = purpleAccent,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = stringResource(R.string.premium_title),
          style = MaterialTheme.typography.titleMedium,
          color = purpleAccent,
          fontWeight = FontWeight.Bold,
        )
      }
      Text(
        text = stringResource(R.string.premium_subtitle),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CompactDropdownField(
          label = "ห้อง",
          selectedLabel = selectedRoom,
          options = uiState.roomOrder.map { it to it },
          onSelect = { selectedRoom = it },
          modifier = Modifier.weight(0.4f),
          testTag = "premium_room_dropdown",
        )
        CompactDropdownField(
          label = "นักเรียน",
          selectedLabel = selectedStudent,
          options = studentsInRoom.map { it to it },
          onSelect = { selectedStudent = it },
          modifier = Modifier.weight(0.6f),
          testTag = "premium_student_dropdown",
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      Button(
        onClick = { onAddStudent(selectedRoom, selectedStudent) },
        enabled = selectedRoom.isNotBlank() && selectedStudent.isNotBlank() && !uiState.isSaving,
        colors = ButtonDefaults.buttonColors(containerColor = PremiumPurple, contentColor = Color.White),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth().testTag("premium_add_button"),
      ) {
        Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = stringResource(R.string.premium_add_btn), style = MaterialTheme.typography.labelLarge)
      }
    }
  }

  Spacer(modifier = Modifier.height(12.dp))

  when {
    uiState.isLoadingPremium -> StatusPlaceholderCard(title = stringResource(R.string.label_loading), isLoading = true)
    uiState.premiumError != null ->
      StatusPlaceholderCard(title = uiState.premiumError, icon = Icons.Rounded.ErrorOutline, isError = true)
    uiState.premiumDrafts.isEmpty() ->
      StatusPlaceholderCard(title = stringResource(R.string.joint_empty), icon = Icons.Rounded.Star)
    else -> {
      val surahOptions =
        uiState.surahs.map { s ->
          val suffix = if (s.ayahCount > 0) " (${s.ayahCount} อายัต)" else ""
          s.number.toString() to "${s.number}. ${s.name}$suffix"
        }

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        uiState.premiumDrafts.forEachIndexed { idx, draft ->
          val currentSurah = uiState.surahs.find { it.number == draft.selectedSurahNo }
          val latest = draft.latest
          val hintText =
            if (latest != null) {
              "ล่าสุด: ซ.${latest.surahNo} ${latest.surahName} อ.${latest.ayah}${if (latest.done) " ✓" else ""} (${latest.got}/37)"
            } else {
              stringResource(R.string.label_never_recorded)
            }

          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${idx + 1}. ${draft.name} (${draft.homeRoom})",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = hintText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (latest != null) purpleAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(
                  onClick = { removeCandidate = draft.name },
                  modifier = Modifier.testTag("premium_remove_$idx"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              CompactDropdownField(
                label = stringResource(R.string.premium_label_surah),
                selectedLabel =
                  currentSurah?.let {
                    val suffix = if (it.ayahCount > 0) " (${it.ayahCount})" else ""
                    "${it.number}. ${it.name}$suffix"
                  } ?: "${draft.selectedSurahNo}",
                options = surahOptions,
                onSelect = { it.toIntOrNull()?.let { no -> onUpdateSurah(idx, no) } },
                testTag = "premium_surah_$idx",
              )

              Spacer(modifier = Modifier.height(8.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                OutlinedTextField(
                  value = draft.ayahText,
                  onValueChange = { onUpdateAyah(idx, it) },
                  label = { Text(stringResource(R.string.premium_label_ayah)) },
                  placeholder = {
                    val maxAyah = currentSurah?.ayahCount ?: 0
                    if (maxAyah > 0) Text("1-$maxAyah")
                  },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  shape = MaterialTheme.shapes.small,
                  modifier = Modifier.weight(1f).testTag("premium_ayah_$idx"),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Checkbox(
                    checked = draft.done,
                    onCheckedChange = { onUpdateDone(idx, it) },
                    colors = CheckboxDefaults.colors(checkedColor = PremiumPurple),
                    modifier = Modifier.testTag("premium_done_$idx"),
                  )
                  Text(
                    text = stringResource(R.string.premium_label_done),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  removeCandidate?.let { name ->
    ConfirmActionDialog(
      title = "นำนักเรียนออก",
      message = "ต้องการนำ \"$name\" ออกจากชั้นท่องพรีเมียมหรือไม่?",
      confirmLabel = stringResource(R.string.action_delete),
      isDestructive = true,
      onConfirm = { onRemoveStudent(name) },
      onDismiss = { removeCandidate = null },
    )
  }
}
