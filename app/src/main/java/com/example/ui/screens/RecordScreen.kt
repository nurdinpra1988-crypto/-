package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import com.example.data.QuranConstants
import com.example.data.StudentReadingDraft
import com.example.data.ThaiDateUtils
import com.example.ui.MainUiState
import com.example.ui.MainViewModel
import com.example.ui.RecordMode
import com.example.ui.components.CompactDropdownField
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.StatusPlaceholderCard
import com.example.ui.components.TextPromptDialog
import com.example.ui.theme.JointOrange
import com.example.ui.theme.JointOrangeContainer
import com.example.ui.theme.JointOrangeContainerDark
import com.example.ui.theme.PassedGreen
import com.example.ui.theme.PassedGreenContainer
import com.example.ui.theme.PassedGreenContainerDark
import com.example.ui.theme.RetroAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordScreen(
  uiState: MainUiState,
  viewModel: MainViewModel,
  modifier: Modifier = Modifier,
) {
  var showDatePicker by remember { mutableStateOf(false) }
  var showCreateJointDialog by remember { mutableStateOf(false) }
  var showRenameJointDialog by remember { mutableStateOf(false) }
  var showDeleteJointDialog by remember { mutableStateOf(false) }
  var showRetroSaveDialog by remember { mutableStateOf(false) }
  var removeJointCandidate by remember { mutableStateOf<String?>(null) }

  val roomOptions =
    remember(uiState.roomOrder, uiState.jointOrder) {
      buildList {
        uiState.roomOrder.forEach { add(it to it) }
        uiState.jointOrder.forEach { add(it to "ห้องร่วม: $it") }
        add(QuranConstants.PREMIUM_ROOM to "★ ${QuranConstants.PREMIUM_ROOM}")
      }
    }

  val selectedRoomLabel =
    when {
      uiState.selectedRoom.isBlank() -> ""
      uiState.isPremiumRoom -> "★ ${uiState.selectedRoom}"
      uiState.isJointRoom -> "ห้องร่วม: ${uiState.selectedRoom}"
      else -> uiState.selectedRoom
    }

  val saveLabel =
    when {
      uiState.isPremiumRoom -> stringResource(R.string.save_premium)
      uiState.recordMode == RecordMode.GOAL && !uiState.isJointRoom -> stringResource(R.string.save_goal)
      else -> stringResource(R.string.save_read)
    }

  val triggerSave: () -> Unit = {
    if (uiState.isRetroactiveDate) {
      showRetroSaveDialog = true
    } else {
      when {
        uiState.isPremiumRoom -> viewModel.submitPremiumResults()
        uiState.recordMode == RecordMode.GOAL && !uiState.isJointRoom -> viewModel.submitGoals()
        else -> viewModel.submitReadingResults()
      }
    }
  }

  Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Room & Date Control Card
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
              CompactDropdownField(
                label = stringResource(R.string.select_room),
                selectedLabel = selectedRoomLabel,
                placeholder = stringResource(R.string.select_room_placeholder),
                options = roomOptions,
                onSelect = { viewModel.selectRoom(it) },
                modifier = Modifier.weight(1f),
                enabled = !uiState.isInitializing,
                testTag = "room_dropdown",
              )
              val dark = isSystemInDarkTheme()
              FilledTonalButton(
                onClick = { showCreateJointDialog = true },
                shape = MaterialTheme.shapes.small,
                colors =
                  ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (dark) JointOrangeContainerDark else JointOrangeContainer,
                    contentColor = if (dark) Color(0xFFFDBA74) else JointOrange,
                  ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                modifier = Modifier.testTag("new_joint_button"),
              ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = stringResource(R.string.new_joint_room),
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier =
                  Modifier
                    .weight(1f)
                    .clickable { showDatePicker = true }
                    .testTag("record_date_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = stringResource(R.string.date_label),
                    tint = if (uiState.isRetroactiveDate) RetroAmber else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = ThaiDateUtils.formatThaiDateLabel(uiState.recordDate),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (uiState.isRetroactiveDate) RetroAmber else MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
              if (uiState.isRetroactiveDate) {
                OutlinedButton(
                  onClick = { viewModel.resetRecordDate() },
                  shape = MaterialTheme.shapes.small,
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                  modifier = Modifier.testTag("reset_today_button"),
                ) {
                  Text(text = stringResource(R.string.action_today), style = MaterialTheme.typography.labelMedium)
                }
              }
            }

            uiState.statusBanner?.let { banner ->
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = banner,
                style = MaterialTheme.typography.labelMedium,
                color = if (uiState.isOfflineCache) RetroAmber else MaterialTheme.colorScheme.primary,
              )
            }

            Spacer(modifier = Modifier.height(8.dp))
            CloudSyncStatusStrip(
              pendingCount = uiState.pendingCloudCount,
              totalCount = uiState.totalCloudRecords,
              isSyncing = uiState.isSyncingPending,
              cloudError = uiState.cloudError,
              onRetrySync = { viewModel.syncPendingToSheet() },
            )
          }
        }
      }

      // Mode Toggle (only for regular rooms)
      if (uiState.selectedRoom.isNotBlank() && !uiState.isPremiumRoom && !uiState.isJointRoom) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ModeButton(
              label = stringResource(R.string.mode_read),
              icon = Icons.Rounded.MenuBook,
              selected = uiState.recordMode == RecordMode.READ,
              activeColor = MaterialTheme.colorScheme.primary,
              activeContentColor = MaterialTheme.colorScheme.onPrimary,
              onClick = { viewModel.setRecordMode(RecordMode.READ) },
              modifier = Modifier.weight(1f).testTag("mode_read_button"),
            )
            ModeButton(
              label = stringResource(R.string.mode_goal),
              icon = Icons.Rounded.TrackChanges,
              selected = uiState.recordMode == RecordMode.GOAL,
              activeColor = MaterialTheme.colorScheme.tertiary,
              activeContentColor = MaterialTheme.colorScheme.onTertiary,
              onClick = { viewModel.setRecordMode(RecordMode.GOAL) },
              modifier = Modifier.weight(1f).testTag("mode_goal_button"),
            )
          }
        }
      }

      // Joint Room Management Card
      if (uiState.isJointRoom) {
        item {
          JointRoomManagerCard(
            uiState = uiState,
            onAddStudent = { home, name -> viewModel.addJointStudent(home, name) },
            onAddAll = { home -> viewModel.addJointRoomAll(home) },
            onRename = { showRenameJointDialog = true },
            onDelete = { showDeleteJointDialog = true },
          )
        }
      }

      // Main Body by Mode
      when {
        uiState.isInitializing -> {
          item {
            StatusPlaceholderCard(title = stringResource(R.string.label_loading), isLoading = true)
          }
        }
        uiState.selectedRoom.isBlank() -> {
          item {
            StatusPlaceholderCard(
              title = stringResource(R.string.select_room_prompt),
              icon = Icons.Rounded.MenuBook,
            )
          }
        }
        uiState.isPremiumRoom -> {
          item {
            PremiumModeSection(
              uiState = uiState,
              onAddStudent = { room, name -> viewModel.addPremiumStudent(room, name) },
              onRemoveStudent = { name -> viewModel.removePremiumStudent(name) },
              onUpdateSurah = { idx, no -> viewModel.updatePremiumSurah(idx, no) },
              onUpdateAyah = { idx, ayah -> viewModel.updatePremiumAyah(idx, ayah) },
              onUpdateDone = { idx, done -> viewModel.updatePremiumDone(idx, done) },
            )
          }
        }
        uiState.recordMode == RecordMode.GOAL && !uiState.isJointRoom -> {
          item {
            GoalModeSection(
              uiState = uiState,
              onSelectCategory = { viewModel.selectGoalCategory(it) },
              onToggleCell = { s, item, checked -> viewModel.toggleGoalCell(s, item, checked) },
              onToggleAllForItem = { item, checked -> viewModel.toggleGoalItemForAll(item, checked) },
            )
          }
        }
        uiState.isLoadingRoom -> {
          item {
            StatusPlaceholderCard(title = stringResource(R.string.label_loading), isLoading = true)
          }
        }
        uiState.roomError != null -> {
          item {
            StatusPlaceholderCard(
              title = uiState.roomError,
              icon = Icons.Rounded.ErrorOutline,
              isError = true,
            )
          }
        }
        uiState.readingDrafts.isEmpty() -> {
          item {
            StatusPlaceholderCard(
              title = if (uiState.isJointRoom) stringResource(R.string.joint_empty) else stringResource(R.string.no_students),
              icon = Icons.Rounded.Groups,
            )
          }
        }
        else -> {
          itemsIndexed(
            items = uiState.readingDrafts,
            key = { idx, d -> "${uiState.selectedRoom}_${idx}_${d.name}" },
          ) { idx, draft ->
            ReadingStudentCard(
              index = idx,
              draft = draft,
              isJointRoom = uiState.isJointRoom,
              onTypeChange = { viewModel.updateReadingType(idx, it) },
              onPageChange = { viewModel.updateReadingPage(idx, it) },
              onPassedChange = { viewModel.updateReadingPassed(idx, it) },
              onRemoveFromJoint = { removeJointCandidate = draft.name },
            )
          }
        }
      }
    }

    // Sticky bottom Save Action Bar when a room is selected
    if (uiState.selectedRoom.isNotBlank()) {
      Surface(
        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
      ) {
        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
          val saveContainerColor =
            when {
              uiState.isPremiumRoom -> Color(0xFF7E22CE)
              uiState.recordMode == RecordMode.GOAL && !uiState.isJointRoom -> MaterialTheme.colorScheme.tertiary
              else -> MaterialTheme.colorScheme.primary
            }
          val saveContentColor =
            when {
              uiState.isPremiumRoom -> Color.White
              uiState.recordMode == RecordMode.GOAL && !uiState.isJointRoom -> MaterialTheme.colorScheme.onTertiary
              else -> MaterialTheme.colorScheme.onPrimary
            }
          Button(
            onClick = triggerSave,
            enabled = !uiState.isSaving && !uiState.isLoadingRoom,
            shape = MaterialTheme.shapes.medium,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = saveContainerColor,
                contentColor = saveContentColor,
              ),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_results_button"),
          ) {
            if (uiState.isSaving) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.5.dp,
                color = saveContentColor,
              )
            } else {
              Icon(imageVector = Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = saveLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }

  // Date Picker Dialog (disallows future dates)
  if (showDatePicker) {
    val todayMillis = remember { ThaiDateUtils.isoToEpochMillis(ThaiDateUtils.todayIso()) }
    val datePickerState =
      rememberDatePickerState(
        initialSelectedDateMillis = ThaiDateUtils.isoToEpochMillis(uiState.recordDate),
        selectableDates =
          object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
              return utcTimeMillis <= todayMillis + 86_400_000L
            }
          },
      )
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { millis ->
              viewModel.setRecordDate(ThaiDateUtils.epochMillisToIso(millis))
            }
            showDatePicker = false
          }
        ) {
          Text(text = stringResource(R.string.action_confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text(text = stringResource(R.string.action_cancel))
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  if (showCreateJointDialog) {
    TextPromptDialog(
      title = stringResource(R.string.joint_create_title),
      label = stringResource(R.string.joint_name_hint),
      confirmLabel = stringResource(R.string.action_add),
      onConfirm = { viewModel.createJointRoom(it) },
      onDismiss = { showCreateJointDialog = false },
    )
  }

  if (showRenameJointDialog) {
    TextPromptDialog(
      title = stringResource(R.string.joint_rename_title),
      label = stringResource(R.string.joint_name_hint),
      initialValue = uiState.selectedRoom,
      confirmLabel = stringResource(R.string.action_confirm),
      onConfirm = { viewModel.renameJointRoom(it) },
      onDismiss = { showRenameJointDialog = false },
    )
  }

  if (showDeleteJointDialog) {
    ConfirmActionDialog(
      title = "ลบห้องร่วม",
      message = "ต้องการลบห้องร่วม \"${uiState.selectedRoom}\" หรือไม่?",
      confirmLabel = stringResource(R.string.action_delete),
      isDestructive = true,
      onConfirm = { viewModel.deleteJointRoom() },
      onDismiss = { showDeleteJointDialog = false },
    )
  }

  removeJointCandidate?.let { name ->
    ConfirmActionDialog(
      title = "นำนักเรียนออกจากห้องร่วม",
      message = "ต้องการนำ \"$name\" ออกจาก ${uiState.selectedRoom} หรือไม่?",
      confirmLabel = stringResource(R.string.action_delete),
      isDestructive = true,
      onConfirm = { viewModel.removeJointStudent(name) },
      onDismiss = { removeJointCandidate = null },
    )
  }

  if (showRetroSaveDialog) {
    ConfirmActionDialog(
      title = stringResource(R.string.retro_confirm_title),
      message = "ยืนยันบันทึกย้อนหลังเป็น ${ThaiDateUtils.formatThaiDateLabel(uiState.recordDate)} หรือไม่?",
      confirmLabel = stringResource(R.string.action_confirm),
      onConfirm = {
        when {
          uiState.isPremiumRoom -> viewModel.submitPremiumResults()
          uiState.recordMode == RecordMode.GOAL && !uiState.isJointRoom -> viewModel.submitGoals()
          else -> viewModel.submitReadingResults()
        }
      },
      onDismiss = { showRetroSaveDialog = false },
    )
  }
}

@Composable
private fun ModeButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  activeColor: Color,
  activeContentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = MaterialTheme.shapes.small,
    color = if (selected) activeColor else MaterialTheme.colorScheme.surfaceVariant,
    modifier = modifier.height(48.dp).clickable(onClick = onClick),
  ) {
    Row(
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 12.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) activeContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = if (selected) activeContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun JointRoomManagerCard(
  uiState: MainUiState,
  onAddStudent: (homeRoom: String, name: String) -> Unit,
  onAddAll: (homeRoom: String) -> Unit,
  onRename: () -> Unit,
  onDelete: () -> Unit,
) {
  val candidates = uiState.jointData?.candidates.orEmpty()
  val candidateRooms = uiState.roomOrder.filter { candidates.containsKey(it) }
  var selectedHome by remember(candidateRooms) { mutableStateOf(candidateRooms.firstOrNull().orEmpty()) }
  val studentList = candidates[selectedHome].orEmpty()
  var selectedStudent by remember(selectedHome, studentList) { mutableStateOf(studentList.firstOrNull().orEmpty()) }
  var confirmAddAll by remember { mutableStateOf(false) }

  val dark = isSystemInDarkTheme()
  val orangeBg = if (dark) JointOrangeContainerDark else JointOrangeContainer.copy(alpha = 0.72f)
  val orangeAccent = if (dark) Color(0xFFFDBA74) else JointOrange

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = orangeBg,
    border = BorderStroke(1.dp, orangeAccent.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = Icons.Rounded.GroupAdd, contentDescription = null, tint = orangeAccent, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = stringResource(R.string.joint_title),
          style = MaterialTheme.typography.titleMedium,
          color = orangeAccent,
          fontWeight = FontWeight.Bold,
        )
      }
      val hint = uiState.jointData?.hint.orEmpty()
      if (hint.isNotBlank()) {
        Text(text = hint, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      if (candidateRooms.isNotEmpty()) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CompactDropdownField(
            label = "ห้อง",
            selectedLabel = selectedHome,
            options = candidateRooms.map { it to "$it (${candidates[it]?.size ?: 0})" },
            onSelect = { selectedHome = it },
            modifier = Modifier.weight(0.42f),
            testTag = "joint_home_room_dropdown",
          )
          CompactDropdownField(
            label = "นักเรียน",
            selectedLabel = selectedStudent,
            options = studentList.map { it to it },
            onSelect = { selectedStudent = it },
            modifier = Modifier.weight(0.58f),
            testTag = "joint_student_dropdown",
          )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = { onAddStudent(selectedHome, selectedStudent) },
            enabled = selectedHome.isNotBlank() && selectedStudent.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = JointOrange, contentColor = Color.White),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.weight(1f).testTag("joint_add_one_button"),
          ) {
            Text(text = stringResource(R.string.action_add), style = MaterialTheme.typography.labelLarge)
          }
          OutlinedButton(
            onClick = { confirmAddAll = true },
            enabled = selectedHome.isNotBlank(),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.weight(1f).testTag("joint_add_all_button"),
          ) {
            Text(text = stringResource(R.string.action_add_all), style = MaterialTheme.typography.labelLarge, color = orangeAccent)
          }
        }
      }

      if (uiState.isCustomJointRoom) {
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TextButton(onClick = onRename, modifier = Modifier.testTag("joint_rename_button")) {
            Icon(imageVector = Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = stringResource(R.string.action_rename), style = MaterialTheme.typography.labelMedium)
          }
          TextButton(onClick = onDelete, modifier = Modifier.testTag("joint_delete_button")) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = stringResource(R.string.action_delete),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }
  }

  if (confirmAddAll) {
    ConfirmActionDialog(
      title = "เพิ่มนักเรียนทั้งห้อง",
      message = "เพิ่มนักเรียนทั้งหมดของ $selectedHome เข้า ${uiState.selectedRoom} หรือไม่?",
      confirmLabel = stringResource(R.string.action_confirm),
      onConfirm = { onAddAll(selectedHome) },
      onDismiss = { confirmAddAll = false },
    )
  }
}

@Composable
private fun ReadingStudentCard(
  index: Int,
  draft: StudentReadingDraft,
  isJointRoom: Boolean,
  onTypeChange: (String) -> Unit,
  onPageChange: (String) -> Unit,
  onPassedChange: (Boolean) -> Unit,
  onRemoveFromJoint: () -> Unit,
) {
  val latest = draft.latest
  val isPassedLatest = latest?.passed == true
  val maxPage = QuranConstants.LEVEL_MAX_PAGES[draft.type]
  val dark = isSystemInDarkTheme()
  val passedBg = if (dark) PassedGreenContainerDark else PassedGreenContainer
  val passedAccent = if (dark) Color(0xFF34D399) else PassedGreen
  val orangeAccent = if (dark) Color(0xFFFDBA74) else JointOrange

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = if (isPassedLatest) passedBg else MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (isPassedLatest) passedAccent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
      ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "${index + 1}. ${draft.name}",
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (isJointRoom) {
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "(${draft.homeRoom})",
                style = MaterialTheme.typography.labelSmall,
                color = orangeAccent,
              )
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
          when {
            !draft.latestLoaded ->
              Text(
                text = stringResource(R.string.label_loading),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            latest == null ->
              Text(
                text = stringResource(R.string.label_never_recorded),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            else ->
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = "ล่าสุด: ${latest.type} หน้า ${latest.page} (${latest.ts})",
                  style = MaterialTheme.typography.labelSmall,
                  color = passedAccent,
                  fontWeight = FontWeight.Medium,
                )
                if (latest.passed) {
                  Spacer(modifier = Modifier.width(6.dp))
                  Surface(color = PassedGreen, shape = RoundedCornerShape(4.dp)) {
                    Row(
                      modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp),
                      )
                      Spacer(modifier = Modifier.width(2.dp))
                      Text(
                        text = stringResource(R.string.label_passed),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                      )
                    }
                  }
                }
              }
          }
        }
        if (isJointRoom) {
          IconButton(onClick = onRemoveFromJoint, modifier = Modifier.testTag("joint_remove_$index")) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = stringResource(R.string.action_delete),
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CompactDropdownField(
          label = stringResource(R.string.label_type),
          selectedLabel = draft.type,
          options = QuranConstants.READING_TYPE_OPTIONS.map { it to it },
          onSelect = onTypeChange,
          modifier = Modifier.weight(0.5f),
          testTag = "reading_type_$index",
        )
        OutlinedTextField(
          value = draft.pageText,
          onValueChange = onPageChange,
          label = { Text(stringResource(R.string.label_page)) },
          placeholder = { Text(if (maxPage != null) "1-$maxPage" else "") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.weight(0.28f).testTag("reading_page_$index"),
        )
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.weight(0.22f),
        ) {
          Checkbox(
            checked = draft.passed,
            onCheckedChange = onPassedChange,
            colors = CheckboxDefaults.colors(checkedColor = PassedGreen),
            modifier = Modifier.testTag("reading_pass_$index"),
          )
          Text(
            text = stringResource(R.string.label_passed),
            style = MaterialTheme.typography.labelSmall,
            color = if (draft.passed) passedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun CloudSyncStatusStrip(
  pendingCount: Int,
  totalCount: Int,
  isSyncing: Boolean,
  cloudError: String?,
  onRetrySync: () -> Unit,
) {
  val dark = isSystemInDarkTheme()
  val hasPending = pendingCount > 0
  val hasError = !cloudError.isNullOrBlank()

  val bgColor =
    when {
      hasError -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
      hasPending -> if (dark) JointOrangeContainerDark else JointOrangeContainer.copy(alpha = 0.72f)
      else -> if (dark) PassedGreenContainerDark else PassedGreenContainer.copy(alpha = 0.75f)
    }
  val accentColor =
    when {
      hasError -> MaterialTheme.colorScheme.error
      hasPending -> if (dark) Color(0xFFFDBA74) else JointOrange
      else -> if (dark) Color(0xFF34D399) else PassedGreen
    }
  val labelText =
    when {
      hasError -> "คลาวด์ Firebase ขัดข้องชั่วคราว"
      hasPending -> "บันทึกในคลาวด์แล้ว • รอซิงก์ชีต $pendingCount รายการ"
      totalCount > 0 -> "คลาวด์ Firebase ซิงก์ครบ ($totalCount รายการ)"
      else -> "คลาวด์ Firebase พร้อมใช้งาน"
    }

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = bgColor,
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f)),
    modifier = Modifier.fillMaxWidth().testTag("cloud_sync_status_card"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Icon(
          imageVector =
            when {
              hasError -> Icons.Rounded.ErrorOutline
              hasPending -> Icons.Rounded.CloudQueue
              else -> Icons.Rounded.CloudDone
            },
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = labelText,
          style = MaterialTheme.typography.labelMedium,
          color = accentColor,
          fontWeight = FontWeight.SemiBold,
        )
      }
      if (hasPending) {
        TextButton(
          onClick = onRetrySync,
          enabled = !isSyncing,
          modifier = Modifier.testTag("sync_pending_sheet_button"),
        ) {
          if (isSyncing) {
            CircularProgressIndicator(
              modifier = Modifier.size(14.dp),
              strokeWidth = 2.dp,
              color = accentColor,
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.Sync,
              contentDescription = "ซิงก์รายการที่ค้างขึ้นชีต",
              tint = accentColor,
              modifier = Modifier.size(16.dp),
            )
          }
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "ซิงก์ชีต",
            style = MaterialTheme.typography.labelMedium,
            color = accentColor,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}
