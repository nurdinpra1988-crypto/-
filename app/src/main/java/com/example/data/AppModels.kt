package com.example.data

object QuranConstants {
  const val PREMIUM_ROOM = "ท่องพรีเมียม"

  val READING_TYPE_OPTIONS =
    listOf(
      "พยัญชนะ",
      "กีรออาตี1",
      "กีรออาตี2",
      "กีรออาตี3",
      "กีรออาตี4",
      "กีรออาตี5",
      "อัลกุรอาน",
      "คอตัม1",
      "คอตัม2",
      "คอตัม3",
      "คอตัม4",
      "คอตัม5",
    )

  val LEVEL_MAX_PAGES: Map<String, Int> =
    mapOf(
      "พยัญชนะ" to 30,
      "กีรออาตี1" to 44,
      "กีรออาตี2" to 44,
      "กีรออาตี3" to 44,
      "กีรออาตี4" to 44,
      "กีรออาตี5" to 44,
      "อัลกุรอาน" to 604,
      "คอตัม1" to 604,
      "คอตัม2" to 604,
      "คอตัม3" to 604,
      "คอตัม4" to 604,
      "คอตัม5" to 604,
    )

  fun defaultTypeForRoom(room: String): String {
    val grade = room.split("/").firstOrNull().orEmpty()
    if (grade.startsWith("อ.")) return "พยัญชนะ"
    val match = Regex("^ป\\.([1-5])$").find(grade)
    return if (match != null) "กีรออาตี${match.groupValues[1]}" else "อัลกุรอาน"
  }

  fun normalizeRoomKey(room: String): String = room.trim().replace("-", "/")
}

data class SurahInfo(
  val number: Int,
  val name: String,
  val ayahCount: Int,
)

data class InitPayload(
  val rooms: Map<String, List<String>>,
  val roomOrder: List<String>,
  val jointOrder: List<String>,
  val customJoint: List<String>,
  val surahs: List<SurahInfo>,
)

data class LatestReading(
  val type: String,
  val page: Int,
  val ts: String,
  val passed: Boolean,
)

data class StudentReadingDraft(
  val name: String,
  val homeRoom: String,
  val type: String,
  val pageText: String = "",
  val passed: Boolean = false,
  val latest: LatestReading? = null,
  val latestLoaded: Boolean = false,
)

data class ReadingSubmitItem(
  val name: String,
  val type: String,
  val page: String,
  val passed: Boolean,
)

data class ActionResult(
  val success: Boolean,
  val count: Int = 0,
  val name: String = "",
  val error: String = "",
)

data class GoalItem(
  val id: String,
  val label: String,
)

data class GoalMenuGroup(
  val title: String,
  val note: String,
  val auto: Boolean,
  val items: List<GoalItem>,
)

data class GoalDataResponse(
  val grade: String,
  val acYear: String,
  val menu: List<GoalMenuGroup>,
  val state: Map<String, Map<String, Boolean>>,
)

data class GoalChangeItem(
  val name: String,
  val item: String,
  val passed: Boolean,
)

data class JointStudentEntry(
  val name: String,
  val room: String,
)

data class JointDataResponse(
  val hint: String,
  val roster: List<JointStudentEntry>,
  val candidates: Map<String, List<String>>,
)

data class PremiumLatest(
  val surahNo: Int,
  val surahName: String,
  val ayah: String,
  val done: Boolean,
  val got: Int,
)

data class PremiumStudentDraft(
  val name: String,
  val homeRoom: String,
  val selectedSurahNo: Int,
  val ayahText: String = "",
  val done: Boolean = false,
  val latest: PremiumLatest? = null,
)

data class PremiumSubmitItem(
  val name: String,
  val surah: Int,
  val ayah: String,
  val done: Boolean,
)

data class TopReaderItem(
  val name: String,
  val room: String,
  val latestType: String,
  val latestPage: String,
  val progressPct: String,
  val count: Int,
)

data class StatsSection(
  val title: String,
  val headers: List<String>,
  val rows: List<List<String>>,
)

data class SchoolStatsResponse(
  val acYear: String,
  val read: List<StatsSection>,
  val goal: List<StatsSection>,
)

data class PortfolioHistoryRow(
  val date: String,
  val room: String,
  val type: String,
  val pageStr: String,
  val pct: String,
  val passed: Boolean,
)

data class PortfolioSummaryRow(
  val label: String,
  val type: String,
  val pageStr: String,
  val pct: String,
  val passed: Boolean,
)

data class PortfolioGoalGroup(
  val title: String,
  val passed: Int,
  val total: Int,
)

data class PortfolioGoals(
  val room: String,
  val acYear: String,
  val pct: String,
  val groups: List<PortfolioGoalGroup>,
)

data class PortfolioData(
  val studentName: String,
  val latestRoom: String,
  val latestType: String,
  val latestPageStr: String,
  val latestPassed: Boolean,
  val totalSessions: Int,
  val overallProgress: String,
  val history: List<PortfolioHistoryRow>,
  val byAcademicYear: List<PortfolioSummaryRow>,
  val byMonth: List<PortfolioSummaryRow>,
  val goals: PortfolioGoals?,
)
