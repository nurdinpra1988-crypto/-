package com.example.ui.thai

import com.example.data.firebase.ThaiReadingRecord

enum class ThaiReadingSubTab {
  RECORD,
  SUMMARY,
}

data class ThaiBookSpec(
  val label: String,
  val maxPages: Int,
  val cumulativeOffset: Int,
)

object ThaiReadingConstants {
  val BOOKS: List<ThaiBookSpec> =
    listOf(
      ThaiBookSpec(label = "เล่ม 1", maxPages = 45, cumulativeOffset = 0),
      ThaiBookSpec(label = "เล่ม 2", maxPages = 45, cumulativeOffset = 45),
      ThaiBookSpec(label = "เล่ม 3", maxPages = 45, cumulativeOffset = 90),
      ThaiBookSpec(label = "เล่ม 4", maxPages = 45, cumulativeOffset = 135),
      ThaiBookSpec(label = "หนังสือ", maxPages = 200, cumulativeOffset = 180),
    )

  val BOOK_LABELS: List<String> = BOOKS.map { it.label }

  const val TOTAL_PAGES: Int = 380 // 45*4 + 200

  fun maxPagesFor(bookType: String): Int {
    return BOOKS.firstOrNull { it.label == bookType }?.maxPages ?: 45
  }

  fun cumulativePages(bookType: String, page: Int): Int {
    val spec = BOOKS.firstOrNull { it.label == bookType } ?: return page.coerceAtLeast(0)
    return (spec.cumulativeOffset + page.coerceIn(0, spec.maxPages)).coerceIn(0, TOTAL_PAGES)
  }

  fun progressFraction(bookType: String, page: Int): Float {
    return cumulativePages(bookType, page).toFloat() / TOTAL_PAGES.toFloat()
  }

  fun progressPercent(bookType: String, page: Int): Int {
    return (progressFraction(bookType, page) * 100f).toInt().coerceIn(0, 100)
  }

  fun bookIndex(bookType: String): Int {
    return BOOKS.indexOfFirst { it.label == bookType }.takeIf { it >= 0 } ?: 0
  }
}

data class ThaiStudentDraft(
  val name: String,
  val room: String,
  val bookType: String = "เล่ม 1",
  val pageText: String = "",
  val passed: Boolean = false,
  val latest: ThaiReadingRecord? = null,
)
