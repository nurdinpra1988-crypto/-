package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppsScriptApiClient
import com.example.data.GoalChangeItem
import com.example.data.InitPayload
import com.example.data.LatestReading
import com.example.data.LocalPreferences
import com.example.data.PremiumStudentDraft
import com.example.data.PremiumSubmitItem
import com.example.data.QuranConstants
import com.example.data.ReadingSubmitItem
import com.example.data.StudentReadingDraft
import com.example.data.ThaiDateUtils
import com.example.data.firebase.FirestoreReadingRepository
import com.example.data.firebase.GoalRecord
import com.example.data.firebase.PremiumRecord
import com.example.data.firebase.ReadingRecord
import com.example.data.firebase.ThaiReadingRecord
import com.example.ui.thai.ThaiReadingConstants
import com.example.ui.thai.ThaiReadingSubTab
import com.example.ui.thai.ThaiStudentDraft
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class MainViewModel(
  private val prefs: LocalPreferences,
  private val firestoreRepo: FirestoreReadingRepository,
  private val currentUserId: String,
  private val api: AppsScriptApiClient = AppsScriptApiClient(),
) : ViewModel() {

  private val _uiState = MutableStateFlow(MainUiState(apiUrl = prefs.apiUrl))
  val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

  private var cloudReadingRecords: List<ReadingRecord> = emptyList()
  private var cloudGoalRecords: List<GoalRecord> = emptyList()
  private var cloudPremiumRecords: List<PremiumRecord> = emptyList()

  init {
    if (currentUserId.isNotBlank()) {
      viewModelScope.launch {
        firestoreRepo
          .observeReadingRecords(currentUserId)
          .catch { error ->
            val firestoreError =
              generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            _uiState.update { it.copy(cloudError = rootError.message) }
          }
          .collect { records ->
            cloudReadingRecords =
              records.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            updateCloudCounts()
          }
      }
      viewModelScope.launch {
        firestoreRepo
          .observeGoalRecords(currentUserId)
          .catch { error ->
            val firestoreError =
              generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            _uiState.update { it.copy(cloudError = rootError.message) }
          }
          .collect { records ->
            cloudGoalRecords =
              records.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            updateCloudCounts()
          }
      }
      viewModelScope.launch {
        firestoreRepo
          .observePremiumRecords(currentUserId)
          .catch { error ->
            val firestoreError =
              generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            _uiState.update { it.copy(cloudError = rootError.message) }
          }
          .collect { records ->
            cloudPremiumRecords =
              records.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            updateCloudCounts()
          }
      }
      viewModelScope.launch {
        firestoreRepo
          .observeThaiReadingRecords(currentUserId)
          .catch { error ->
            val firestoreError =
              generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            _uiState.update { it.copy(thaiCloudError = rootError.message) }
          }
          .collect { records ->
            val sorted =
              records.sortedWith(
                compareByDescending<ThaiReadingRecord> { it.date }
                  .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
              )
            _uiState.update { state ->
              val updatedDrafts =
                state.thaiDrafts.map { draft ->
                  val lt = sorted.firstOrNull { it.room == draft.room && it.studentName == draft.name }
                  draft.copy(latest = lt)
                }
              state.copy(
                thaiRecords = sorted,
                thaiDrafts = updatedDrafts,
                thaiCloudError = null,
              )
            }
          }
      }
    }
    val savedUrl = prefs.apiUrl
    if (savedUrl.isBlank()) {
      _uiState.update { it.copy(showSetupDialog = true) }
    } else {
      loadInitData(restoreLastRoom = true)
    }
  }

  private fun updateCloudCounts() {
    val total = cloudReadingRecords.size + cloudGoalRecords.size + cloudPremiumRecords.size
    val pending =
      cloudReadingRecords.count { !it.sheetSynced } +
        cloudGoalRecords.count { !it.sheetSynced } +
        cloudPremiumRecords.count { !it.sheetSynced }
    _uiState.update {
      it.copy(
        pendingCloudCount = pending,
        totalCloudRecords = total,
        cloudError = null,
      )
    }
  }

  fun syncPendingToSheet() {
    val apiUrl = _uiState.value.apiUrl
    if (apiUrl.isBlank()) {
      _uiState.update { it.copy(showSetupDialog = true) }
      return
    }
    if (_uiState.value.isSyncingPending) return

    val pendingReadings = cloudReadingRecords.filter { !it.sheetSynced && it.id.isNotBlank() }
    val pendingGoals = cloudGoalRecords.filter { !it.sheetSynced && it.id.isNotBlank() }
    val pendingPremium = cloudPremiumRecords.filter { !it.sheetSynced && it.id.isNotBlank() }
    if (pendingReadings.isEmpty() && pendingGoals.isEmpty() && pendingPremium.isEmpty()) {
      _uiState.update { it.copy(snackbarMessage = "ข้อมูลทั้งหมดซิงก์ขึ้นชีตเรียบร้อยแล้ว") }
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(isSyncingPending = true) }
      var syncedCount = 0
      var failedGroups = 0

      pendingReadings.groupBy { it.room to it.date }.forEach { (key, list) ->
        val (room, dateIso) = key
        val items =
          list.map { r ->
            ReadingSubmitItem(
              name = r.studentName,
              type = r.type,
              page = r.page.toString(),
              passed = r.passed,
            )
          }
        try {
          val res = api.submitResults(apiUrl, room, dateIso, items)
          if (res.success) {
            firestoreRepo.markReadingRecordsSynced(list.map { it.id })
            syncedCount += list.size
          } else {
            failedGroups++
          }
        } catch (_: Exception) {
          failedGroups++
        }
      }

      pendingGoals.groupBy { it.room to it.date }.forEach { (key, list) ->
        val (room, dateIso) = key
        val items = list.map { g -> GoalChangeItem(name = g.studentName, item = g.itemId, passed = g.passed) }
        try {
          val res = api.saveGoals(apiUrl, room, dateIso, items)
          if (res.success) {
            firestoreRepo.markGoalRecordsSynced(list.map { it.id })
            syncedCount += list.size
          } else {
            failedGroups++
          }
        } catch (_: Exception) {
          failedGroups++
        }
      }

      pendingPremium.groupBy { it.date }.forEach { (dateIso, list) ->
        val items =
          list.map { p ->
            PremiumSubmitItem(
              name = p.studentName,
              surah = p.surahNo.toInt(),
              ayah = p.ayah.toString(),
              done = p.done,
            )
          }
        try {
          val res = api.submitPremium(apiUrl, dateIso, items)
          if (res.success) {
            firestoreRepo.markPremiumRecordsSynced(list.map { it.id })
            syncedCount += list.size
          } else {
            failedGroups++
          }
        } catch (_: Exception) {
          failedGroups++
        }
      }

      val msg =
        when {
          failedGroups == 0 -> "ซิงก์ขึ้น Google Sheet สำเร็จ $syncedCount รายการ"
          syncedCount > 0 -> "ซิงก์สำเร็จ $syncedCount รายการ (บางชุดชีตกำลังยุ่ง กดลองใหม่ได้)"
          else -> "Google Sheet กำลังยุ่ง ข้อมูลยังปลอดภัยในคลาวด์ Firebase"
        }
      _uiState.update { it.copy(isSyncingPending = false, snackbarMessage = msg) }
    }
  }

  fun openSetupDialog() {
    _uiState.update { it.copy(showSetupDialog = true) }
  }

  fun closeSetupDialog() {
    _uiState.update { it.copy(showSetupDialog = false) }
  }

  fun saveApiUrl(rawUrl: String): Boolean {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank()) return false
    val url =
      when {
        trimmed.startsWith("https://") && trimmed.contains("script.google.com") -> trimmed
        !trimmed.contains("/") && !trimmed.contains(" ") && trimmed.length >= 20 ->
          "https://script.google.com/macros/s/$trimmed/exec"
        else -> return false
      }
    prefs.apiUrl = url
    _uiState.update { it.copy(apiUrl = url, showSetupDialog = false) }
    loadInitData(restoreLastRoom = true)
    return true
  }

  fun consumeSnackbar() {
    _uiState.update { it.copy(snackbarMessage = null) }
  }

  fun consumeExternalUrl() {
    _uiState.update { it.copy(externalUrlToOpen = null) }
  }

  fun selectTab(tab: MainTab) {
    _uiState.update { it.copy(selectedTab = tab) }
    val state = _uiState.value
    if (state.apiUrl.isBlank()) return
    when (tab) {
      MainTab.LEADERBOARD -> if (state.leaderboard.isEmpty() && !state.isLoadingLeaderboard) loadLeaderboard()
      MainTab.OVERVIEW -> if (state.schoolStats == null && !state.isLoadingOverview) loadSchoolOverview()
      else -> Unit
    }
  }

  fun loadInitData(restoreLastRoom: Boolean = false) {
    val url = _uiState.value.apiUrl
    if (url.isBlank()) {
      _uiState.update { it.copy(showSetupDialog = true) }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isInitializing = true, statusBanner = "กำลังโหลดข้อมูลโรงเรียน…", isOfflineCache = false) }
      try {
        val (payload, rawJson) = api.initApp(url)
        prefs.cachedInitJson = rawJson
        applyInitPayload(payload, offline = false, restoreLastRoom = restoreLastRoom)
      } catch (e: Exception) {
        val cached = prefs.cachedInitJson
        if (cached.isNotBlank()) {
          try {
            val payload = api.parseInitPayload(JSONObject(cached))
            applyInitPayload(payload, offline = true, restoreLastRoom = restoreLastRoom)
          } catch (_: Exception) {
            _uiState.update {
              it.copy(
                isInitializing = false,
                statusBanner = null,
                snackbarMessage = "โหลดข้อมูลไม่สำเร็จ: ${e.message}",
              )
            }
          }
        } else {
          _uiState.update {
            it.copy(
              isInitializing = false,
              statusBanner = null,
              snackbarMessage = "โหลดข้อมูลไม่สำเร็จ: ${e.message}",
            )
          }
        }
      }
    }
  }

  private fun applyInitPayload(payload: InitPayload, offline: Boolean, restoreLastRoom: Boolean) {
    _uiState.update {
      it.copy(
        isInitializing = false,
        rooms = payload.rooms,
        roomOrder = payload.roomOrder,
        jointOrder = payload.jointOrder,
        customJoint = payload.customJoint,
        surahs = payload.surahs,
        isOfflineCache = offline,
        statusBanner = if (offline) "ใช้งานข้อมูลแคช (ออฟไลน์)" else "พร้อมใช้งาน",
      )
    }
    if (restoreLastRoom) {
      val last = prefs.lastRoom
      val valid =
        last == QuranConstants.PREMIUM_ROOM ||
          payload.roomOrder.contains(last) ||
          payload.jointOrder.contains(last)
      if (valid) {
        selectRoom(last)
      }
    }
    if (_uiState.value.thaiSelectedRoom.isBlank() && payload.roomOrder.isNotEmpty()) {
      selectThaiRoom(payload.roomOrder.first())
    }
  }

  fun setRecordDate(isoDate: String) {
    val today = ThaiDateUtils.todayIso()
    val safeDate = if (isoDate > today) today else isoDate
    _uiState.update { it.copy(recordDate = safeDate) }
    val state = _uiState.value
    if (state.recordMode == RecordMode.GOAL && !state.isPremiumRoom && !state.isJointRoom && state.selectedRoom.isNotBlank()) {
      loadGoalData()
    }
  }

  fun resetRecordDate() {
    setRecordDate(ThaiDateUtils.todayIso())
  }

  fun selectRoom(room: String) {
    prefs.lastRoom = room
    _uiState.update {
      it.copy(
        selectedRoom = room,
        roomError = null,
        goalError = null,
        premiumError = null,
        readingDrafts = emptyList(),
        jointData = null,
        goalEdits = emptyMap(),
      )
    }
    if (room.isBlank()) return
    val state = _uiState.value
    when {
      room == QuranConstants.PREMIUM_ROOM -> loadPremium()
      state.jointOrder.contains(room) -> {
        _uiState.update { it.copy(recordMode = RecordMode.READ) }
        loadJointRoom(room)
      }
      else -> {
        loadRegularRoom(room)
        if (state.recordMode == RecordMode.GOAL) {
          loadGoalData()
        }
      }
    }
  }

  fun setRecordMode(mode: RecordMode) {
    _uiState.update { it.copy(recordMode = mode) }
    val state = _uiState.value
    if (mode == RecordMode.GOAL && state.selectedRoom.isNotBlank() && !state.isPremiumRoom && !state.isJointRoom) {
      loadGoalData()
    }
  }

  private fun getStudentsFromCache(room: String): List<String>? {
    val map = _uiState.value.rooms
    val norm = QuranConstants.normalizeRoomKey(room)
    map[room]?.let { return it }
    map[norm]?.let { return it }
    return map.entries.firstOrNull { QuranConstants.normalizeRoomKey(it.key) == norm }?.value
  }

  private fun loadRegularRoom(room: String) {
    val cached = getStudentsFromCache(room)
    if (!cached.isNullOrEmpty()) {
      val drafts =
        cached.map { name ->
          StudentReadingDraft(
            name = name,
            homeRoom = room,
            type = QuranConstants.defaultTypeForRoom(room),
          )
        }
      _uiState.update { it.copy(readingDrafts = drafts, isLoadingRoom = false) }
      loadLatestHints(room, applyType = true)
      return
    }
    val url = _uiState.value.apiUrl
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingRoom = true, roomError = null) }
      try {
        val fetched = api.getStudentsByRoom(url, room)
        if (_uiState.value.selectedRoom != room) return@launch
        val drafts =
          fetched.map { name ->
            StudentReadingDraft(
              name = name,
              homeRoom = room,
              type = QuranConstants.defaultTypeForRoom(room),
            )
          }
        _uiState.update { state ->
          state.copy(
            rooms = state.rooms + (room to fetched),
            readingDrafts = drafts,
            isLoadingRoom = false,
          )
        }
        loadLatestHints(room, applyType = true)
      } catch (e: Exception) {
        _uiState.update { it.copy(isLoadingRoom = false, roomError = e.message) }
      }
    }
  }

  private fun latestFromCloud(room: String): Map<String, LatestReading> {
    return cloudReadingRecords
      .filter { it.room == room }
      .groupBy { it.studentName }
      .mapValues { (_, list) ->
        val r = list.first()
        LatestReading(type = r.type, page = r.page.toInt(), ts = r.date, passed = r.passed)
      }
  }

  private fun loadLatestHints(room: String, applyType: Boolean) {
    val cloudHints = latestFromCloud(room)
    if (cloudHints.isNotEmpty()) {
      _uiState.update { state ->
        state.copy(
          readingDrafts =
            state.readingDrafts.map { draft ->
              val lt = cloudHints[draft.name]
              if (lt != null) {
                draft.copy(
                  latest = lt,
                  latestLoaded = true,
                  type = if (applyType && lt.type.isNotBlank()) lt.type else draft.type,
                )
              } else draft
            }
        )
      }
    }
    val url = _uiState.value.apiUrl
    viewModelScope.launch {
      try {
        val sheetMap = api.getLatestByRoom(url, room)
        if (_uiState.value.selectedRoom != room) return@launch
        val mergedCloud = latestFromCloud(room)
        _uiState.update { state ->
          state.copy(
            readingDrafts =
              state.readingDrafts.map { draft ->
                val latest = mergedCloud[draft.name] ?: sheetMap[draft.name]
                draft.copy(
                  latest = latest,
                  latestLoaded = true,
                  type = if (applyType && latest != null && latest.type.isNotBlank()) latest.type else draft.type,
                )
              }
          )
        }
      } catch (_: Exception) {
        _uiState.update { state ->
          state.copy(readingDrafts = state.readingDrafts.map { it.copy(latestLoaded = true) })
        }
      }
    }
  }

  fun updateReadingType(index: Int, newType: String) {
    _uiState.update { state ->
      state.copy(
        readingDrafts =
          state.readingDrafts.mapIndexed { idx, draft ->
            if (idx == index) draft.copy(type = newType) else draft
          }
      )
    }
  }

  fun updateReadingPage(index: Int, pageText: String) {
    val digitsOnly = pageText.filter { it.isDigit() }
    _uiState.update { state ->
      state.copy(
        readingDrafts =
          state.readingDrafts.mapIndexed { idx, draft ->
            if (idx == index) draft.copy(pageText = digitsOnly) else draft
          }
      )
    }
  }

  fun updateReadingPassed(index: Int, passed: Boolean) {
    _uiState.update { state ->
      state.copy(
        readingDrafts =
          state.readingDrafts.mapIndexed { idx, draft ->
            if (idx == index) draft.copy(passed = passed) else draft
          }
      )
    }
  }

  fun submitReadingResults() {
    val state = _uiState.value
    val room = state.selectedRoom
    if (room.isBlank()) {
      _uiState.update { it.copy(snackbarMessage = "กรุณาเลือกห้องเรียนก่อน") }
      return
    }
    val entries =
      state.readingDrafts
        .filter { it.pageText.isNotBlank() }
        .map { draft ->
          draft to ReadingSubmitItem(name = draft.name, type = draft.type, page = draft.pageText, passed = draft.passed)
        }
    if (entries.isEmpty()) {
      _uiState.update { it.copy(snackbarMessage = "กรุณาระบุหน้าที่อ่านอย่างน้อย 1 คน") }
      return
    }
    val items = entries.map { it.second }
    val dateIso = state.recordDate
    val apiUrl = state.apiUrl
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true, statusBanner = "กำลังบันทึกขึ้น Firebase Firestore…") }
      val cloudResult = firestoreRepo.saveReadingBatch(room, dateIso, entries)
      if (cloudResult.isFailure) {
        val errMsg = cloudResult.exceptionOrNull()?.message ?: "เกิดข้อผิดพลาด"
        _uiState.update {
          it.copy(
            isSaving = false,
            statusBanner = null,
            snackbarMessage = "บันทึกไม่สำเร็จ: $errMsg",
          )
        }
        return@launch
      }

      val createdIds = cloudResult.getOrNull().orEmpty()
      val updatedMap =
        items.associate { item ->
          item.name to
            LatestReading(
              type = item.type,
              page = item.page.toIntOrNull() ?: 1,
              ts = dateIso,
              passed = item.passed,
            )
        }
      _uiState.update { s ->
        s.copy(
          isSaving = false,
          statusBanner = "บันทึกคลาวด์สำเร็จ ${items.size} รายการ",
          snackbarMessage = "บันทึกผลการอ่านขึ้นคลาวด์สำเร็จ ${items.size} รายการ",
          readingDrafts =
            s.readingDrafts.map { draft ->
              val updated = updatedMap[draft.name]
              draft.copy(
                pageText = "",
                passed = false,
                latest = updated ?: draft.latest,
                latestLoaded = true,
              )
            },
        )
      }

      // Non-blocking best-effort mirror to school Google Sheet so 100 concurrent teachers never freeze
      if (apiUrl.isNotBlank()) {
        launch {
          try {
            val res = api.submitResults(apiUrl, room, dateIso, items)
            if (res.success && createdIds.isNotEmpty()) {
              firestoreRepo.markReadingRecordsSynced(createdIds)
            }
          } catch (_: Exception) {
            // Safely queued in Firestore with sheetSynced = false
          }
        }
      }
    }
  }

  // ===== Joint Rooms =====
  private fun loadJointRoom(room: String) {
    val url = _uiState.value.apiUrl
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingRoom = true, roomError = null) }
      try {
        val res = api.getJointData(url, room)
        if (_uiState.value.selectedRoom != room) return@launch
        val drafts =
          res.roster.map { entry ->
            StudentReadingDraft(
              name = entry.name,
              homeRoom = entry.room,
              type = QuranConstants.defaultTypeForRoom(entry.room),
            )
          }
        _uiState.update { it.copy(isLoadingRoom = false, jointData = res, readingDrafts = drafts) }
        if (drafts.isNotEmpty()) {
          loadLatestHints(room, applyType = true)
        }
      } catch (e: Exception) {
        _uiState.update { it.copy(isLoadingRoom = false, roomError = e.message) }
      }
    }
  }

  fun addJointStudent(homeRoom: String, studentName: String) {
    val state = _uiState.value
    val jointRoom = state.selectedRoom
    if (jointRoom.isBlank() || homeRoom.isBlank() || studentName.isBlank()) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val r = api.addJointStudent(state.apiUrl, jointRoom, homeRoom, studentName)
        _uiState.update { it.copy(isSaving = false, snackbarMessage = if (r.success) "เพิ่ม $studentName แล้ว" else r.error) }
        if (r.success) loadJointRoom(jointRoom)
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false, snackbarMessage = "เพิ่มไม่สำเร็จ: ${e.message}") }
      }
    }
  }

  fun addJointRoomAll(homeRoom: String) {
    val state = _uiState.value
    val jointRoom = state.selectedRoom
    if (jointRoom.isBlank() || homeRoom.isBlank()) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val r = api.addJointRoomAll(state.apiUrl, jointRoom, homeRoom)
        _uiState.update { it.copy(isSaving = false, snackbarMessage = if (r.success) "เพิ่มนักเรียนห้อง $homeRoom แล้ว" else r.error) }
        if (r.success) loadJointRoom(jointRoom)
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false, snackbarMessage = "เพิ่มไม่สำเร็จ: ${e.message}") }
      }
    }
  }

  fun removeJointStudent(studentName: String) {
    val state = _uiState.value
    val jointRoom = state.selectedRoom
    if (jointRoom.isBlank()) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val r = api.removeJointStudent(state.apiUrl, jointRoom, studentName)
        _uiState.update { it.copy(isSaving = false, snackbarMessage = if (r.success) "นำออกแล้ว" else r.error) }
        if (r.success) loadJointRoom(jointRoom)
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false, snackbarMessage = "นำออกไม่สำเร็จ: ${e.message}") }
      }
    }
  }

  fun createJointRoom(name: String) {
    val trimmed = name.trim()
    if (trimmed.isBlank()) return
    val url = _uiState.value.apiUrl
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val r = api.createJointRoom(url, trimmed)
        if (r.success && r.name.isNotBlank()) {
          _uiState.update { state ->
            state.copy(
              isSaving = false,
              customJoint = (state.customJoint + r.name).distinct(),
              jointOrder = (state.jointOrder + r.name).distinct(),
              snackbarMessage = "สร้างห้องร่วม ${r.name} แล้ว",
            )
          }
          selectRoom(r.name)
        } else {
          _uiState.update { it.copy(isSaving = false, snackbarMessage = r.error.ifBlank { "สร้างไม่สำเร็จ" }) }
        }
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false, snackbarMessage = "สร้างไม่สำเร็จ: ${e.message}") }
      }
    }
  }

  fun renameJointRoom(newName: String) {
    val state = _uiState.value
    val oldName = state.selectedRoom
    val trimmed = newName.trim()
    if (oldName.isBlank() || trimmed.isBlank() || trimmed == oldName) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val r = api.renameJointRoom(state.apiUrl, oldName, trimmed)
        if (r.success && r.name.isNotBlank()) {
          _uiState.update { s ->
            s.copy(
              isSaving = false,
              customJoint = s.customJoint.map { if (it == oldName) r.name else it },
              jointOrder = s.jointOrder.map { if (it == oldName) r.name else it },
              snackbarMessage = "เปลี่ยนชื่อเป็น ${r.name} แล้ว",
            )
          }
          selectRoom(r.name)
        } else {
          _uiState.update { it.copy(isSaving = false, snackbarMessage = r.error.ifBlank { "เปลี่ยนชื่อไม่สำเร็จ" }) }
        }
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false, snackbarMessage = "เปลี่ยนชื่อไม่สำเร็จ: ${e.message}") }
      }
    }
  }

  fun deleteJointRoom() {
    val state = _uiState.value
    val oldName = state.selectedRoom
    if (oldName.isBlank()) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val r = api.deleteJointRoom(state.apiUrl, oldName)
        if (r.success) {
          prefs.lastRoom = ""
          _uiState.update { s ->
            s.copy(
              isSaving = false,
              customJoint = s.customJoint.filter { it != oldName },
              jointOrder = s.jointOrder.filter { it != oldName },
              selectedRoom = "",
              readingDrafts = emptyList(),
              jointData = null,
              snackbarMessage = "ลบห้องร่วมแล้ว",
            )
          }
        } else {
          _uiState.update { it.copy(isSaving = false, snackbarMessage = r.error.ifBlank { "ลบไม่สำเร็จ" }) }
        }
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false, snackbarMessage = "ลบไม่สำเร็จ: ${e.message}") }
      }
    }
  }

  // ===== Goal Mode =====
  fun loadGoalData() {
    val state = _uiState.value
    val room = state.selectedRoom
    if (room.isBlank() || state.isPremiumRoom || state.isJointRoom) return
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingGoals = true, goalError = null) }
      try {
        val res = api.getGoalData(state.apiUrl, room, state.recordDate)
        if (_uiState.value.selectedRoom != room) return@launch
        val safeIndex = state.selectedGoalIndex.coerceIn(0, (res.menu.size - 1).coerceAtLeast(0))
        _uiState.update {
          it.copy(
            isLoadingGoals = false,
            goalGrade = res.grade,
            goalAcYear = res.acYear,
            goalMenu = res.menu,
            selectedGoalIndex = safeIndex,
            goalState = res.state,
            goalEdits = emptyMap(),
          )
        }
      } catch (e: Exception) {
        _uiState.update { it.copy(isLoadingGoals = false, goalError = e.message) }
      }
    }
  }

  fun selectGoalCategory(index: Int) {
    _uiState.update { it.copy(selectedGoalIndex = index) }
  }

  fun toggleGoalCell(studentName: String, itemId: String, checked: Boolean) {
    val key = "$studentName||$itemId"
    _uiState.update { state ->
      state.copy(goalEdits = state.goalEdits + (key to checked))
    }
  }

  fun toggleGoalItemForAll(itemId: String, checked: Boolean) {
    val students = _uiState.value.readingDrafts.map { it.name }
    _uiState.update { state ->
      val updated = state.goalEdits.toMutableMap()
      students.forEach { name -> updated["$name||$itemId"] = checked }
      state.copy(goalEdits = updated)
    }
  }

  fun submitGoals() {
    val state = _uiState.value
    val room = state.selectedRoom
    if (room.isBlank()) return
    val changes =
      state.goalEdits.mapNotNull { (key, passed) ->
        val parts = key.split("||")
        if (parts.size == 2) GoalChangeItem(parts[0], parts[1], passed) else null
      }
    if (changes.isEmpty()) {
      _uiState.update { it.copy(snackbarMessage = "ยังไม่มีการเปลี่ยนแปลง") }
      return
    }
    val dateIso = state.recordDate
    val apiUrl = state.apiUrl
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true, statusBanner = "กำลังบันทึกเป้าหมายขึ้นคลาวด์…") }
      val cloudResult = firestoreRepo.saveGoalBatch(room, dateIso, changes)
      if (cloudResult.isFailure) {
        val errMsg = cloudResult.exceptionOrNull()?.message ?: "เกิดข้อผิดพลาด"
        _uiState.update { it.copy(isSaving = false, statusBanner = null, snackbarMessage = "บันทึกไม่สำเร็จ: $errMsg") }
        return@launch
      }
      val createdIds = cloudResult.getOrNull().orEmpty()
      _uiState.update { s ->
        val mergedState = s.goalState.toMutableMap()
        changes.forEach { ch ->
          val current = mergedState[ch.name]?.toMutableMap() ?: mutableMapOf()
          current[ch.item] = ch.passed
          mergedState[ch.name] = current
        }
        s.copy(
          isSaving = false,
          goalState = mergedState,
          goalEdits = emptyMap(),
          statusBanner = "บันทึกเป้าหมายขึ้นคลาวด์สำเร็จ ${changes.size} รายการ",
          snackbarMessage = "บันทึกเป้าหมายสำเร็จ ${changes.size} รายการ",
        )
      }
      if (apiUrl.isNotBlank()) {
        launch {
          try {
            val res = api.saveGoals(apiUrl, room, dateIso, changes)
            if (res.success && createdIds.isNotEmpty()) {
              firestoreRepo.markGoalRecordsSynced(createdIds)
            }
          } catch (_: Exception) {
            // Safely stored in Firestore
          }
        }
      }
    }
  }

  // ===== Premium Mode =====
  private fun loadPremium() {
    val url = _uiState.value.apiUrl
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingPremium = true, premiumError = null) }
      try {
        val rosterDeferred = async { api.getPremiumRoster(url) }
        val latestDeferred = async { api.getPremiumLatest(url) }
        val roster = rosterDeferred.await()
        val latestMap = latestDeferred.await()
        val drafts =
          roster.map { entry ->
            val lt = latestMap[entry.name]
            PremiumStudentDraft(
              name = entry.name,
              homeRoom = entry.room,
              selectedSurahNo = lt?.surahNo ?: 1,
              latest = lt,
            )
          }
        _uiState.update { it.copy(isLoadingPremium = false, premiumDrafts = drafts) }
      } catch (e: Exception) {
        _uiState.update { it.copy(isLoadingPremium = false, premiumError = e.message) }
      }
    }
  }

  fun updatePremiumSurah(index: Int, surahNo: Int) {
    _uiState.update { state ->
      state.copy(
        premiumDrafts =
          state.premiumDrafts.mapIndexed { idx, draft ->
            if (idx == index) draft.copy(selectedSurahNo = surahNo) else draft
          }
      )
    }
  }

  fun updatePremiumAyah(index: Int, ayahText: String) {
    val digits = ayahText.filter { it.isDigit() }
    _uiState.update { state ->
      state.copy(
        premiumDrafts =
          state.premiumDrafts.mapIndexed { idx, draft ->
            if (idx == index) draft.copy(ayahText = digits) else draft
          }
      )
    }
  }

  fun updatePremiumDone(index: Int, done: Boolean) {
    _uiState.update { state ->
      state.copy(
        premiumDrafts =
          state.premiumDrafts.mapIndexed { idx, draft ->
            if (idx == index) draft.copy(done = done) else draft
          }
      )
    }
  }

  fun addPremiumStudent(homeRoom: String, studentName: String) {
    val url = _uiState.value.apiUrl
    if (homeRoom.isBlank() || studentName.isBlank()) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val r = api.addPremiumStudent(url, homeRoom, studentName)
        _uiState.update { it.copy(isSaving = false, snackbarMessage = if (r.success) "เพิ่ม $studentName แล้ว" else r.error) }
        if (r.success) loadPremium()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false, snackbarMessage = "เพิ่มไม่สำเร็จ: ${e.message}") }
      }
    }
  }

  fun removePremiumStudent(studentName: String) {
    val url = _uiState.value.apiUrl
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      try {
        val r = api.removePremiumStudent(url, studentName)
        _uiState.update { it.copy(isSaving = false, snackbarMessage = if (r.success) "นำออกแล้ว" else r.error) }
        if (r.success) loadPremium()
      } catch (e: Exception) {
        _uiState.update { it.copy(isSaving = false, snackbarMessage = "นำออกไม่สำเร็จ: ${e.message}") }
      }
    }
  }

  fun submitPremiumResults() {
    val state = _uiState.value
    val records =
      state.premiumDrafts
        .filter { it.ayahText.isNotBlank() }
        .map {
          PremiumSubmitItem(
            name = it.name,
            surah = it.selectedSurahNo,
            ayah = it.ayahText,
            done = it.done,
          )
        }
    if (records.isEmpty()) {
      _uiState.update { it.copy(snackbarMessage = "กรุณากรอกอายัตอย่างน้อย 1 คน") }
      return
    }
    val dateIso = state.recordDate
    val apiUrl = state.apiUrl
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true, statusBanner = "กำลังบันทึกการท่องพรีเมียมขึ้นคลาวด์…") }
      val cloudResult = firestoreRepo.savePremiumBatch(dateIso, records)
      if (cloudResult.isFailure) {
        val errMsg = cloudResult.exceptionOrNull()?.message ?: "เกิดข้อผิดพลาด"
        _uiState.update { it.copy(isSaving = false, statusBanner = null, snackbarMessage = "บันทึกไม่สำเร็จ: $errMsg") }
        return@launch
      }
      val createdIds = cloudResult.getOrNull().orEmpty()
      _uiState.update { s ->
        s.copy(
          isSaving = false,
          statusBanner = "บันทึกการท่องพรีเมียมขึ้นคลาวด์สำเร็จ ${records.size} รายการ",
          snackbarMessage = "บันทึกการท่องพรีเมียมสำเร็จ ${records.size} รายการ",
          premiumDrafts = s.premiumDrafts.map { it.copy(ayahText = "", done = false) },
        )
      }
      if (apiUrl.isNotBlank()) {
        launch {
          try {
            val res = api.submitPremium(apiUrl, dateIso, records)
            if (res.success && createdIds.isNotEmpty()) {
              firestoreRepo.markPremiumRecordsSynced(createdIds)
            }
          } catch (_: Exception) {
            // Safely stored in Firestore
          }
        }
      }
    }
  }

  // ===== Leaderboard =====
  fun loadLeaderboard() {
    val url = _uiState.value.apiUrl
    if (url.isBlank()) return
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingLeaderboard = true, leaderboardError = null) }
      try {
        val list = api.getTopReaders(url)
        _uiState.update { it.copy(isLoadingLeaderboard = false, leaderboard = list) }
      } catch (e: Exception) {
        _uiState.update { it.copy(isLoadingLeaderboard = false, leaderboardError = e.message) }
      }
    }
  }

  // ===== Overview =====
  fun loadSchoolOverview() {
    val url = _uiState.value.apiUrl
    if (url.isBlank()) return
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingOverview = true, overviewError = null) }
      try {
        val stats = api.getSchoolStats(url)
        _uiState.update { it.copy(isLoadingOverview = false, schoolStats = stats) }
      } catch (e: Exception) {
        _uiState.update { it.copy(isLoadingOverview = false, overviewError = e.message) }
      }
    }
  }

  fun setOverviewKind(kind: OverviewKind) {
    _uiState.update { it.copy(overviewKind = kind) }
  }

  // ===== Portfolio =====
  fun updatePortfolioQuery(query: String) {
    _uiState.update { it.copy(portfolioQuery = query) }
  }

  fun setPortfolioView(view: PortfolioView) {
    _uiState.update { it.copy(portfolioView = view) }
  }

  fun searchPortfolio() {
    val state = _uiState.value
    val q = state.portfolioQuery.trim()
    if (q.isBlank()) {
      _uiState.update { it.copy(snackbarMessage = "กรุณากรอกชื่อนักเรียน") }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isSearchingPortfolio = true, portfolioError = null) }
      try {
        val data = api.getStudentPortfolio(state.apiUrl, q)
        if (data == null) {
          _uiState.update {
            it.copy(
              isSearchingPortfolio = false,
              portfolioData = null,
              portfolioError = "ไม่พบข้อมูลนักเรียนคนนี้",
            )
          }
        } else {
          _uiState.update {
            it.copy(
              isSearchingPortfolio = false,
              portfolioData = data,
              portfolioView = PortfolioView.ALL,
            )
          }
        }
      } catch (e: Exception) {
        _uiState.update { it.copy(isSearchingPortfolio = false, portfolioError = e.message) }
      }
    }
  }

  // ===== Sheet URL Launchers =====
  fun openCurrentSheet() {
    val state = _uiState.value
    val room = state.selectedRoom
    val (action, params) =
      when {
        room.isBlank() -> "getSpreadsheetUrl" to JSONArray()
        state.recordMode == RecordMode.GOAL && !state.isPremiumRoom && !state.isJointRoom ->
          "getGoalSheetUrl" to JSONArray().put(room).put(state.recordDate)
        else -> "getSheetUrl" to JSONArray().put(room).put(state.recordDate)
      }
    fetchSheetUrl(action, params)
  }

  fun openOverallSheet() {
    val kind = if (_uiState.value.overviewKind == OverviewKind.GOAL) "goal" else "dev"
    fetchSheetUrl("getOverallSheetUrl", JSONArray().put(kind))
  }

  private fun fetchSheetUrl(action: String, params: JSONArray) {
    val url = _uiState.value.apiUrl
    if (url.isBlank()) return
    viewModelScope.launch {
      try {
        val target = api.getSheetUrl(url, action, params)
        if (target != null) {
          _uiState.update { it.copy(externalUrlToOpen = target) }
        } else {
          _uiState.update { it.copy(snackbarMessage = "ไม่สามารถดึง URL ของ Google Sheet ได้") }
        }
      } catch (e: Exception) {
        _uiState.update { it.copy(snackbarMessage = "เปิด Sheet ไม่สำเร็จ: ${e.message}") }
      }
    }
  }

  // ===== Thai Reading Module (Direct Firebase Firestore) =====
  fun setAppModule(module: AppModule) {
    _uiState.update { it.copy(activeModule = module) }
    val state = _uiState.value
    if (module == AppModule.THAI && state.thaiSelectedRoom.isBlank() && state.roomOrder.isNotEmpty()) {
      selectThaiRoom(state.roomOrder.first())
    }
  }

  fun setThaiSubTab(tab: ThaiReadingSubTab) {
    _uiState.update { it.copy(thaiSubTab = tab) }
  }

  fun setThaiSummaryRoom(room: String) {
    _uiState.update { it.copy(thaiSummaryRoom = room) }
  }

  fun setThaiDate(isoDate: String) {
    val today = ThaiDateUtils.todayIso()
    val safeDate = if (isoDate > today) today else isoDate
    _uiState.update { it.copy(thaiDate = safeDate) }
  }

  fun resetThaiDate() {
    setThaiDate(ThaiDateUtils.todayIso())
  }

  fun selectThaiRoom(room: String) {
    val students = getStudentsFromCache(room).orEmpty()
    val existing = _uiState.value.thaiRecords
    val drafts =
      students.map { name ->
        val latest = existing.firstOrNull { it.room == room && it.studentName == name }
        ThaiStudentDraft(
          name = name,
          room = room,
          bookType = latest?.bookType?.takeIf { it in ThaiReadingConstants.BOOK_LABELS } ?: "เล่ม 1",
          pageText = "",
          passed = false,
          latest = latest,
        )
      }
    _uiState.update {
      it.copy(
        thaiSelectedRoom = room,
        thaiDrafts = drafts,
      )
    }
  }

  fun updateThaiBookType(index: Int, newBookType: String) {
    _uiState.update { state ->
      state.copy(
        thaiDrafts =
          state.thaiDrafts.mapIndexed { idx, draft ->
            if (idx == index) draft.copy(bookType = newBookType) else draft
          }
      )
    }
  }

  fun updateThaiPage(index: Int, pageText: String) {
    val digitsOnly = pageText.filter { it.isDigit() }
    _uiState.update { state ->
      state.copy(
        thaiDrafts =
          state.thaiDrafts.mapIndexed { idx, draft ->
            if (idx == index) draft.copy(pageText = digitsOnly) else draft
          }
      )
    }
  }

  fun incrementThaiPage(index: Int) {
    _uiState.update { state ->
      state.copy(
        thaiDrafts =
          state.thaiDrafts.mapIndexed { idx, draft ->
            if (idx != index) return@mapIndexed draft
            val maxPage = ThaiReadingConstants.maxPagesFor(draft.bookType)
            val base =
              draft.pageText.toIntOrNull()
                ?: draft.latest?.takeIf { it.bookType == draft.bookType }?.page?.toInt()
                ?: 0
            val next = (base + 1).coerceIn(1, maxPage)
            draft.copy(pageText = next.toString())
          }
      )
    }
  }

  fun updateThaiPassed(index: Int, passed: Boolean) {
    _uiState.update { state ->
      state.copy(
        thaiDrafts =
          state.thaiDrafts.mapIndexed { idx, draft ->
            if (idx == index) draft.copy(passed = passed) else draft
          }
      )
    }
  }

  fun submitThaiReadingResults() {
    val state = _uiState.value
    val room = state.thaiSelectedRoom
    if (room.isBlank()) {
      _uiState.update { it.copy(snackbarMessage = "กรุณาเลือกห้องเรียนก่อน") }
      return
    }
    val filled = state.thaiDrafts.filter { it.pageText.isNotBlank() }
    if (filled.isEmpty()) {
      _uiState.update { it.copy(snackbarMessage = "กรุณาระบุหน้าที่อ่านอย่างน้อย 1 คน") }
      return
    }
    val items = mutableListOf<Triple<String, String, Pair<Long, Boolean>>>()
    for (draft in filled) {
      val pageNum = draft.pageText.toLongOrNull() ?: 0L
      val maxPage = ThaiReadingConstants.maxPagesFor(draft.bookType).toLong()
      if (pageNum !in 1L..maxPage) {
        _uiState.update {
          it.copy(snackbarMessage = "${draft.name}: ${draft.bookType} ต้องกรอกหน้า 1–$maxPage เท่านั้น")
        }
        return
      }
      items.add(Triple(draft.name, draft.bookType, pageNum to draft.passed))
    }

    val dateIso = state.thaiDate
    viewModelScope.launch {
      _uiState.update { it.copy(isSavingThai = true) }
      val result = firestoreRepo.saveThaiReadingBatch(room, dateIso, items)
      if (result.isSuccess) {
        _uiState.update { s ->
          s.copy(
            isSavingThai = false,
            snackbarMessage = "บันทึกการอ่านภาษาไทยสำเร็จ ${items.size} รายการ",
            thaiDrafts = s.thaiDrafts.map { it.copy(pageText = "", passed = false) },
          )
        }
      } else {
        val err = result.exceptionOrNull()?.message ?: "เกิดข้อผิดพลาด"
        _uiState.update {
          it.copy(
            isSavingThai = false,
            snackbarMessage = "บันทึกไม่สำเร็จ: $err",
          )
        }
      }
    }
  }

  fun deleteThaiReadingRecord(recordId: String) {
    if (recordId.isBlank()) return
    viewModelScope.launch {
      val result = firestoreRepo.deleteThaiReadingRecord(recordId)
      _uiState.update {
        it.copy(
          snackbarMessage =
            if (result.isSuccess) "ลบรายการบันทึกแล้ว"
            else "ลบไม่สำเร็จ: ${result.exceptionOrNull()?.message ?: "เกิดข้อผิดพลาด"}"
        )
      }
    }
  }

  class Factory(
    private val prefs: LocalPreferences,
    private val firestoreRepo: FirestoreReadingRepository,
    private val currentUserId: String,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return MainViewModel(
        prefs = prefs,
        firestoreRepo = firestoreRepo,
        currentUserId = currentUserId,
      ) as T
    }
  }
}
