package com.example.ui.thai

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ThaiDateUtils
import com.example.ui.MainUiState
import com.example.ui.MainViewModel
import com.example.ui.components.CompactDropdownField
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.StatusPlaceholderCard
import com.example.ui.theme.PassedGreen
import com.example.ui.theme.PassedGreenContainer
import com.example.ui.theme.PassedGreenContainerDark
import com.example.ui.theme.RetroAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThaiReadingScreen(
  uiState: MainUiState,
  viewModel: MainViewModel,
  modifier: Modifier = Modifier,
) {
  var showDatePicker by remember { mutableStateOf(false) }
  var showRetroConfirm by remember { mutableStateOf(false) }

  BackHandler(enabled = uiState.thaiSubTab == ThaiReadingSubTab.SUMMARY) {
    viewModel.setThaiSubTab(ThaiReadingSubTab.RECORD)
  }

  val accent = MaterialTheme.colorScheme.tertiary
  val onAccent = MaterialTheme.colorScheme.onTertiary
  val roomOptions = remember(uiState.roomOrder) { uiState.roomOrder.map { it to it } }

  val triggerSave: () -> Unit = {
    if (uiState.isThaiRetroactiveDate) {
      showRetroConfirm = true
    } else {
      viewModel.submitThaiReadingResults()
    }
  }

  Box(modifier = modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Sub-tab switcher: บันทึก vs สรุปผล
      Row(
        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ThaiSubTabButton(
          label = stringResource(R.string.thai_subtab_record),
          icon = Icons.Rounded.EditNote,
          selected = uiState.thaiSubTab == ThaiReadingSubTab.RECORD,
          activeColor = accent,
          activeContentColor = onAccent,
          onClick = { viewModel.setThaiSubTab(ThaiReadingSubTab.RECORD) },
          modifier = Modifier.weight(1f).testTag("thai_subtab_record"),
        )
        ThaiSubTabButton(
          label = stringResource(R.string.thai_subtab_summary),
          icon = Icons.Rounded.BarChart,
          selected = uiState.thaiSubTab == ThaiReadingSubTab.SUMMARY,
          activeColor = accent,
          activeContentColor = onAccent,
          onClick = { viewModel.setThaiSubTab(ThaiReadingSubTab.SUMMARY) },
          modifier = Modifier.weight(1f).testTag("thai_subtab_summary"),
        )
      }

      if (uiState.thaiSubTab == ThaiReadingSubTab.SUMMARY) {
        ThaiSummarySection(
          uiState = uiState,
          onSelectRoom = { viewModel.setThaiSummaryRoom(it) },
          onDeleteRecord = { viewModel.deleteThaiReadingRecord(it) },
          modifier = Modifier.weight(1f),
        )
      } else {
        LazyColumn(
          modifier = Modifier.weight(1f).fillMaxWidth(),
          contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 92.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Room, Date & Cloud Status Card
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
                    selectedLabel = uiState.thaiSelectedRoom,
                    placeholder = stringResource(R.string.select_room_placeholder),
                    options = roomOptions,
                    onSelect = { viewModel.selectThaiRoom(it) },
                    modifier = Modifier.weight(1f),
                    enabled = !uiState.isInitializing,
                    testTag = "thai_room_dropdown",
                  )
                  FilledTonalIconButton(
                    onClick = { viewModel.loadInitData(restoreLastRoom = false) },
                    enabled = !uiState.isInitializing,
                    colors =
                      IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                      ),
                    modifier = Modifier.testTag("thai_refresh_roster_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Refresh,
                      contentDescription = stringResource(R.string.action_refresh),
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
                        .testTag("thai_date_button"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = stringResource(R.string.date_label),
                        tint = if (uiState.isThaiRetroactiveDate) RetroAmber else accent,
                        modifier = Modifier.size(20.dp),
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(
                        text = ThaiDateUtils.formatThaiDateLabel(uiState.thaiDate),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (uiState.isThaiRetroactiveDate) RetroAmber else MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }
                  if (uiState.isThaiRetroactiveDate) {
                    OutlinedButton(
                      onClick = { viewModel.resetThaiDate() },
                      shape = MaterialTheme.shapes.small,
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                      modifier = Modifier.testTag("thai_reset_today_button"),
                    ) {
                      Text(text = stringResource(R.string.action_today), style = MaterialTheme.typography.labelMedium)
                    }
                  }
                }

                Spacer(modifier = Modifier.height(10.dp))
                ThaiCloudBadge(
                  recordCount = uiState.thaiRecords.size,
                  error = uiState.thaiCloudError,
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = "เกณฑ์หน้า: เล่ม 1–4 (เล่มละ 45 หน้า) • หนังสือ (200 หน้า) • รวม 380 หน้า",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          when {
            uiState.isInitializing -> {
              item {
                StatusPlaceholderCard(title = stringResource(R.string.label_loading), isLoading = true)
              }
            }
            uiState.roomOrder.isEmpty() -> {
              item {
                StatusPlaceholderCard(
                  title = "ยังไม่มีรายชื่อห้องเรียน กรุณาตั้งค่า URL โรงเรียนหรือกดรีเฟรช",
                  icon = Icons.Rounded.Groups,
                )
              }
            }
            uiState.thaiSelectedRoom.isBlank() -> {
              item {
                StatusPlaceholderCard(
                  title = stringResource(R.string.thai_select_room_prompt),
                  icon = Icons.Rounded.AutoStories,
                )
              }
            }
            uiState.thaiDrafts.isEmpty() -> {
              item {
                StatusPlaceholderCard(
                  title = stringResource(R.string.no_students),
                  icon = Icons.Rounded.Groups,
                )
              }
            }
            else -> {
              itemsIndexed(
                items = uiState.thaiDrafts,
                key = { idx, d -> "thai_${uiState.thaiSelectedRoom}_${idx}_${d.name}" },
              ) { idx, draft ->
                ThaiStudentCard(
                  index = idx,
                  draft = draft,
                  onBookChange = { viewModel.updateThaiBookType(idx, it) },
                  onPageChange = { viewModel.updateThaiPage(idx, it) },
                  onQuickIncrement = { viewModel.incrementThaiPage(idx) },
                  onPassedChange = { viewModel.updateThaiPassed(idx, it) },
                )
              }
            }
          }
        }
      }
    }

    // Sticky bottom Save button when recording
    if (uiState.thaiSubTab == ThaiReadingSubTab.RECORD && uiState.thaiSelectedRoom.isNotBlank() && uiState.thaiDrafts.isNotEmpty()) {
      val filledCount = remember(uiState.thaiDrafts) { uiState.thaiDrafts.count { it.pageText.isNotBlank() } }
      Surface(
        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
      ) {
        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
          Button(
            onClick = triggerSave,
            enabled = !uiState.isSavingThai,
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("thai_save_button"),
          ) {
            if (uiState.isSavingThai) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.5.dp,
                color = onAccent,
              )
            } else {
              Icon(imageVector = Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            val btnText =
              if (filledCount > 0) "${stringResource(R.string.thai_save_button)} ($filledCount คน)"
              else stringResource(R.string.thai_save_button)
            Text(text = btnText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }

  if (showDatePicker) {
    val todayMillis = remember { ThaiDateUtils.isoToEpochMillis(ThaiDateUtils.todayIso()) }
    val datePickerState =
      rememberDatePickerState(
        initialSelectedDateMillis = ThaiDateUtils.isoToEpochMillis(uiState.thaiDate),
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
              viewModel.setThaiDate(ThaiDateUtils.epochMillisToIso(millis))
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

  if (showRetroConfirm) {
    ConfirmActionDialog(
      title = stringResource(R.string.retro_confirm_title),
      message = "ยืนยันบันทึกภาษาไทยย้อนหลังเป็น ${ThaiDateUtils.formatThaiDateLabel(uiState.thaiDate)} หรือไม่?",
      confirmLabel = stringResource(R.string.action_confirm),
      onConfirm = { viewModel.submitThaiReadingResults() },
      onDismiss = { showRetroConfirm = false },
    )
  }
}

@Composable
private fun ThaiSubTabButton(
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
private fun ThaiCloudBadge(
  recordCount: Int,
  error: String?,
) {
  val dark = isSystemInDarkTheme()
  val hasError = !error.isNullOrBlank()
  val bgColor =
    if (hasError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
    else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = if (dark) 0.55f else 0.7f)
  val tint =
    if (hasError) MaterialTheme.colorScheme.error
    else if (dark) Color(0xFF7DD3FC) else Color(0xFF0369A1)

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = bgColor,
    border = BorderStroke(1.dp, tint.copy(alpha = 0.28f)),
    modifier = Modifier.fillMaxWidth().testTag("thai_cloud_status_card"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Icon(
          imageVector = if (hasError) Icons.Rounded.ErrorOutline else Icons.Rounded.CloudDone,
          contentDescription = null,
          tint = tint,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (hasError) "คลาวด์ Firebase ขัดข้องชั่วคราว" else stringResource(R.string.thai_cloud_badge),
          style = MaterialTheme.typography.labelMedium,
          color = tint,
          fontWeight = FontWeight.SemiBold,
        )
      }
      if (!hasError) {
        Text(
          text = "$recordCount รายการ",
          style = MaterialTheme.typography.labelSmall,
          color = tint,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun ThaiStudentCard(
  index: Int,
  draft: ThaiStudentDraft,
  onBookChange: (String) -> Unit,
  onPageChange: (String) -> Unit,
  onQuickIncrement: () -> Unit,
  onPassedChange: (Boolean) -> Unit,
) {
  val latest = draft.latest
  val isPassedLatest = latest?.passed == true
  val maxPage = ThaiReadingConstants.maxPagesFor(draft.bookType)
  val parsedPage = draft.pageText.toIntOrNull()
  val isOverMax = parsedPage != null && (parsedPage < 1 || parsedPage > maxPage)
  val dark = isSystemInDarkTheme()
  val passedBg = if (dark) PassedGreenContainerDark else PassedGreenContainer
  val passedAccent = if (dark) Color(0xFF34D399) else PassedGreen

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = if (isPassedLatest) passedBg else MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        width = 1.dp,
        color =
          when {
            isOverMax -> MaterialTheme.colorScheme.error
            isPassedLatest -> passedAccent.copy(alpha = 0.45f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
          },
      ),
    modifier = Modifier.fillMaxWidth().testTag("thai_student_card_$index"),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${index + 1}. ${draft.name}",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(2.dp))
          if (latest == null) {
            Text(
              text = stringResource(R.string.label_never_recorded),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            val latestMax = ThaiReadingConstants.maxPagesFor(latest.bookType)
            val pct = ThaiReadingConstants.progressPercent(latest.bookType, latest.page.toInt())
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = "ล่าสุด: ${latest.bookType} หน้า ${latest.page}/$latestMax • $pct%",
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
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
              progress = { ThaiReadingConstants.progressFraction(latest.bookType, latest.page.toInt()) },
              modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
              color = MaterialTheme.colorScheme.tertiary,
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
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
          label = stringResource(R.string.thai_book_label),
          selectedLabel = draft.bookType,
          options =
            ThaiReadingConstants.BOOKS.map { spec ->
              spec.label to "${spec.label} (${spec.maxPages} หน้า)"
            },
          onSelect = onBookChange,
          modifier = Modifier.weight(0.42f),
          testTag = "thai_book_$index",
        )
        OutlinedTextField(
          value = draft.pageText,
          onValueChange = onPageChange,
          label = { Text(stringResource(R.string.label_page)) },
          placeholder = { Text("1-$maxPage") },
          isError = isOverMax,
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.weight(0.24f).testTag("thai_page_$index"),
        )
        Surface(
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.tertiaryContainer,
          modifier =
            Modifier
              .height(48.dp)
              .clickable(onClick = onQuickIncrement)
              .testTag("thai_plus_one_$index"),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp),
          ) {
            Text(
              text = "+1",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
          }
        }
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.weight(0.2f),
        ) {
          Checkbox(
            checked = draft.passed,
            onCheckedChange = onPassedChange,
            colors = CheckboxDefaults.colors(checkedColor = PassedGreen),
            modifier = Modifier.testTag("thai_pass_$index"),
          )
          Text(
            text = stringResource(R.string.label_passed),
            style = MaterialTheme.typography.labelSmall,
            color = if (draft.passed) passedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      if (isOverMax) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "${draft.bookType} กรอกได้ตั้งแต่หน้า 1 ถึง $maxPage เท่านั้น",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.error,
        )
      }
    }
  }
}
