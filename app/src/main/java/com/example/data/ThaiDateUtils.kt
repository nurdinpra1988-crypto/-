package com.example.data

import java.util.Calendar
import java.util.Locale

object ThaiDateUtils {
  private val MONTHS_SHORT =
    listOf("ม.ค.", "ก.พ.", "มี.ค.", "เม.ย.", "พ.ค.", "มิ.ย.", "ก.ค.", "ส.ค.", "ก.ย.", "ต.ค.", "พ.ย.", "ธ.ค.")
  private val DAYS_TH = listOf("อาทิตย์", "จันทร์", "อังคาร", "พุธ", "พฤหัสบดี", "ศุกร์", "เสาร์")

  fun todayIso(): String {
    val cal = Calendar.getInstance()
    return formatIso(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
  }

  fun formatIso(year: Int, monthOneBased: Int, day: Int): String =
    String.format(Locale.US, "%04d-%02d-%02d", year, monthOneBased, day)

  fun isoToEpochMillis(iso: String): Long {
    val parts = iso.split("-")
    if (parts.size != 3) return System.currentTimeMillis()
    val cal =
      Calendar.getInstance().apply {
        set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt(), 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }
    return cal.timeInMillis
  }

  fun epochMillisToIso(millis: Long): String {
    val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
    return formatIso(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
  }

  fun headerBadge(): String {
    val cal = Calendar.getInstance()
    val month = cal.get(Calendar.MONTH)
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val beYear = cal.get(Calendar.YEAR) + 543
    val acYear = if (month < 4) beYear - 1 else beYear
    return "$day ${MONTHS_SHORT[month]} ${beYear % 100} (ปี ${acYear % 100})"
  }

  fun formatThaiDateLabel(iso: String): String {
    val parts = iso.split("-")
    if (parts.size != 3) return iso
    val y = parts[0].toIntOrNull() ?: return iso
    val m = (parts[1].toIntOrNull() ?: 1) - 1
    val d = parts[2].toIntOrNull() ?: 1
    val cal = Calendar.getInstance().apply { set(y, m, d, 12, 0, 0) }
    val dayName = DAYS_TH[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
    val isHoliday = cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY || cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
    val prefix = if (iso == todayIso()) "วันนี้ — " else "ย้อนหลัง — "
    val suffix = if (isHoliday) " (วันหยุด)" else ""
    return "${prefix}วัน${dayName}ที่ $d ${MONTHS_SHORT.getOrElse(m) { "" }} ${y + 543}$suffix"
  }

  fun formatPrintTimestamp(): String {
    val cal = Calendar.getInstance()
    return "พิมพ์เมื่อ ${cal.get(Calendar.DAY_OF_MONTH)} ${MONTHS_SHORT[cal.get(Calendar.MONTH)]} ${cal.get(Calendar.YEAR) + 543}"
  }

  fun isToday(iso: String): Boolean = iso == todayIso()
}
