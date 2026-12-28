package com.example.ui.thai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ThaiDateUtils
import com.example.data.firebase.ThaiReadingRecord
import com.example.ui.MainUiState
import com.example.ui.components.CompactDropdownField
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.StatusPlaceholderCard
import com.example.ui.theme.PassedGreen

@Composable
fun ThaiSummarySection(
  uiState: MainUiState,
  onSelectRoom: (String) -> Unit,
  onDeleteRecord: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var historyStudentKey by remember { mutableStateOf<Pair<String, String>?>(null) }
  var deleteCandidate by remember { mutableStateOf<ThaiReadingRecord?>(null) }

  val allRoomsLabel = stringResource(R.string.thai_all_rooms)
  val roomFilterOptions =
    remember(uiState.roomOrder, uiState.thaiRecords, allRoomsLabel) {
      val knownRooms = (uiState.roomOrder + uiState.thaiRecords.map { it.room }).filter { it.isNotBlank() }.distinct()
      buildList {
        add("" to allRoomsLabel)
        knownRooms.forEach { add(it to it) }
      }
    }

  val filteredRecords =
    remember(uiState.thaiRecords, uiState.thaiSummaryRoom) {
      if (uiState.thaiSummaryRoom.isBlank()) uiState.thaiRecords
      else uiState.thaiRecords.filter { it.room == uiState.thaiSummaryRoom }
    }

  val groupedStudents =
    remember(filteredRecords) {
      filteredRecords
        .groupBy { it.room to it.studentName }
        .entries
        .map { (key, list) ->
          val sorted = list.sortedWith(compareByDescending<ThaiReadingRecord> { it.date }.thenByDescending { it.createdAt?.seconds ?: 0L })
          Triple(key.first, key.second, sorted)
        }
        .sortedWith(
          compareByDescending<Triple<String, String, List<ThaiReadingRecord>>> {
            val latest = it.third.first()
            ThaiReadingConstants.cumulativePages(latest.bookType, latest.page.toInt())
          }.thenBy { it.second }
        )
    }

  val passedCount = remember(filteredRecords) { filteredRecords.count { it.passed } }
  val avgProgress =
    remember(groupedStudents) {
      if (groupedStudents.isEmpty()) 0
      else {
        groupedStudents
          .map { (_, _, recs) ->
            val lt = recs.first()
            ThaiReadingConstants.progressPercent(lt.bookType, lt.page.toInt())
          }
          .average()
          .toInt()
      }
    }

  LazyColumn(
    modifier = modifier.fillMaxWidth(),
    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Filter & KPI Card
    item {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          CompactDropdownField(
            label = "กรองตามห้องเรียน",
            selectedLabel = uiState.thaiSummaryRoom.ifBlank { allRoomsLabel },
            options = roomFilterOptions,
            onSelect = onSelectRoom,
            modifier = Modifier.fillMaxWidth(),
            testTag = "thai_summary_room_dropdown",
          )
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            SummaryStatTile(
              label = "นักเรียน",
              value = "${groupedStudents.size}",
              accent = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.weight(1f),
            )
            SummaryStatTile(
              label = "บันทึกทั้งหมด",
              value = "${filteredRecords.size}",
              accent = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
            SummaryStatTile(
              label = "ผ่านแล้ว",
              value = "$passedCount",
              accent = PassedGreen,
              modifier = Modifier.weight(1f),
            )
            SummaryStatTile(
              label = "เฉลี่ย",
              value = "$avgProgress%",
              accent = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    if (groupedStudents.isEmpty()) {
      item {
        StatusPlaceholderCard(
          title = stringResource(R.string.thai_no_records),
          icon = Icons.Rounded.AutoStories,
        )
      }
    } else {
      items(
        items = groupedStudents,
        key = { (room, name, _) -> "sum_${room}_$name" },
      ) { (room, name, records) ->
        val latest = records.first()
        val maxPage = ThaiReadingConstants.maxPagesFor(latest.bookType)
        val pct = ThaiReadingConstants.progressPercent(latest.bookType, latest.page.toInt())
        val dark = isSystemInDarkTheme()
        val passedTint = if (dark) Color(0xFF34D399) else PassedGreen

        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
          modifier =
            Modifier
              .fillMaxWidth()
              .clickable { historyStudentKey = room to name }
              .testTag("thai_summary_student_${room}_$name"),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = name,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "$room • บันทึก ${records.size} ครั้ง • ล่าสุด ${ThaiDateUtils.formatThaiDateLabel(latest.date)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(8.dp),
              ) {
                Text(
                  text = "${latest.bookType} • ${latest.page}/$maxPage",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              LinearProgressIndicator(
                progress = { ThaiReadingConstants.progressFraction(latest.bookType, latest.page.toInt()) },
                modifier = Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(4.dp)),
                color = if (latest.passed) passedTint else MaterialTheme.colorScheme.tertiary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
              )
              Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (latest.passed) passedTint else MaterialTheme.colorScheme.tertiary,
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "แตะเพื่อดูประวัติและจัดการรายการ",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }

  historyStudentKey?.let { (room, name) ->
    val studentRecords =
      uiState.thaiRecords
        .filter { it.room == room && it.studentName == name }
        .sortedWith(compareByDescending<ThaiReadingRecord> { it.date }.thenByDescending { it.createdAt?.seconds ?: 0L })

    AlertDialog(
      onDismissRequest = { historyStudentKey = null },
      title = {
        Column {
          Text(text = name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(text = "$room • ${stringResource(R.string.thai_history_title)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      },
      text = {
        if (studentRecords.isEmpty()) {
          Text(text = stringResource(R.string.thai_no_records))
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().height((studentRecords.size * 64).coerceAtMost(320).dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            items(items = studentRecords, key = { it.id.ifBlank { "${it.date}_${it.bookType}_${it.page}" } }) { rec ->
              val maxP = ThaiReadingConstants.maxPagesFor(rec.bookType)
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = "${rec.bookType} หน้า ${rec.page}/$maxP",
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                    )
                    if (rec.passed) {
                      Spacer(modifier = Modifier.width(6.dp))
                      Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.label_passed),
                        tint = PassedGreen,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                  Text(
                    text = ThaiDateUtils.formatThaiDateLabel(rec.date),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(
                  onClick = { deleteCandidate = rec },
                  modifier = Modifier.testTag("thai_delete_record_${rec.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { historyStudentKey = null }) {
          Text(text = "ปิด")
        }
      },
    )
  }

  deleteCandidate?.let { rec ->
    ConfirmActionDialog(
      title = "ลบรายการบันทึก",
      message = "ต้องการลบ \"${rec.studentName} • ${rec.bookType} หน้า ${rec.page}\" หรือไม่?",
      confirmLabel = stringResource(R.string.action_delete),
      isDestructive = true,
      onConfirm = {
        onDeleteRecord(rec.id)
        deleteCandidate = null
      },
      onDismiss = { deleteCandidate = null },
    )
  }
}

@Composable
private fun SummaryStatTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = accent.copy(alpha = 0.1f),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = accent,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
