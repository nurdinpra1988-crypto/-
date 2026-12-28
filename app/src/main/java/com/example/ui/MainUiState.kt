package com.example.ui

import com.example.data.GoalMenuGroup
import com.example.data.JointDataResponse
import com.example.data.PortfolioData
import com.example.data.PremiumStudentDraft
import com.example.data.QuranConstants
import com.example.data.SchoolStatsResponse
import com.example.data.StudentReadingDraft
import com.example.data.SurahInfo
import com.example.data.ThaiDateUtils
import com.example.data.TopReaderItem

import com.example.data.firebase.ThaiReadingRecord
import com.example.ui.thai.ThaiReadingSubTab
import com.example.ui.thai.ThaiStudentDraft

enum class AppModule {
  QURAN,
  THAI,
}

enum class MainTab {
  RECORD,
  LEADERBOARD,
  OVERVIEW,
  PORTFOLIO,
}

enum class RecordMode {
  READ,
  GOAL,
}

enum class OverviewKind {
  READ,
  GOAL,
}

enum class PortfolioView {
  ALL,
  YEAR,
  MONTH,
}

data class MainUiState(
  val activeModule: AppModule = AppModule.QURAN,
  val selectedTab: MainTab = MainTab.RECORD,
  val apiUrl: String = "",
  val showSetupDialog: Boolean = false,
  val isInitializing: Boolean = false,
  val isSaving: Boolean = false,
  val isOfflineCache: Boolean = false,
  val statusBanner: String? = null,
  val snackbarMessage: String? = null,
  val externalUrlToOpen: String? = null,
  val pendingCloudCount: Int = 0,
  val totalCloudRecords: Int = 0,
  val isSyncingPending: Boolean = false,
  val cloudError: String? = null,

  // School master data
  val rooms: Map<String, List<String>> = emptyMap(),
  val roomOrder: List<String> = emptyList(),
  val jointOrder: List<String> = emptyList(),
  val customJoint: List<String> = emptyList(),
  val surahs: List<SurahInfo> = emptyList(),

  // Record tab state
  val selectedRoom: String = "",
  val recordDate: String = ThaiDateUtils.todayIso(),
  val recordMode: RecordMode = RecordMode.READ,
  val isLoadingRoom: Boolean = false,
  val readingDrafts: List<StudentReadingDraft> = emptyList(),
  val roomError: String? = null,

  // Joint room state
  val jointData: JointDataResponse? = null,

  // Goal mode state
  val isLoadingGoals: Boolean = false,
  val goalGrade: String = "",
  val goalAcYear: String = "",
  val goalMenu: List<GoalMenuGroup> = emptyList(),
  val selectedGoalIndex: Int = 0,
  val goalState: Map<String, Map<String, Boolean>> = emptyMap(),
  val goalEdits: Map<String, Boolean> = emptyMap(),
  val goalError: String? = null,

  // Premium mode state
  val isLoadingPremium: Boolean = false,
  val premiumDrafts: List<PremiumStudentDraft> = emptyList(),
  val premiumError: String? = null,

  // Leaderboard tab state
  val isLoadingLeaderboard: Boolean = false,
  val leaderboard: List<TopReaderItem> = emptyList(),
  val leaderboardError: String? = null,

  // Overview tab state
  val isLoadingOverview: Boolean = false,
  val overviewKind: OverviewKind = OverviewKind.READ,
  val schoolStats: SchoolStatsResponse? = null,
  val overviewError: String? = null,

  // Portfolio tab state
  val portfolioQuery: String = "",
  val isSearchingPortfolio: Boolean = false,
  val portfolioData: PortfolioData? = null,
  val portfolioView: PortfolioView = PortfolioView.ALL,
  val portfolioError: String? = null,

  // Thai reading module state (direct Firebase Firestore)
  val thaiSubTab: ThaiReadingSubTab = ThaiReadingSubTab.RECORD,
  val thaiSelectedRoom: String = "",
  val thaiSummaryRoom: String = "",
  val thaiDate: String = ThaiDateUtils.todayIso(),
  val thaiDrafts: List<ThaiStudentDraft> = emptyList(),
  val thaiRecords: List<ThaiReadingRecord> = emptyList(),
  val isSavingThai: Boolean = false,
  val thaiCloudError: String? = null,
) {
  val isPremiumRoom: Boolean get() = selectedRoom == QuranConstants.PREMIUM_ROOM
  val isJointRoom: Boolean get() = jointOrder.contains(selectedRoom)
  val isCustomJointRoom: Boolean get() = customJoint.contains(selectedRoom)
  val isRetroactiveDate: Boolean get() = !ThaiDateUtils.isToday(recordDate)
  val isThaiRetroactiveDate: Boolean get() = !ThaiDateUtils.isToday(thaiDate)
}
