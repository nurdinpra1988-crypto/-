package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class AppsScriptApiClient(
  private val httpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(25, TimeUnit.SECONDS)
      .readTimeout(45, TimeUnit.SECONDS)
      .writeTimeout(30, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .build(),
) {
  private val jsonTextMediaType = "text/plain; charset=utf-8".toMediaType()

  suspend fun postRawData(
    apiUrl: String,
    action: String,
    params: JSONArray = JSONArray(),
  ): Any? =
    withContext(Dispatchers.IO) {
      if (apiUrl.isBlank()) throw IllegalStateException("ยังไม่ได้ตั้งค่า URL")
      val payload =
        JSONObject()
          .put("action", action)
          .put("params", params)
          .toString()

      val request =
        Request.Builder()
          .url(apiUrl)
          .post(payload.toRequestBody(jsonTextMediaType))
          .header("Accept", "application/json")
          .build()

      httpClient.newCall(request).execute().use { response ->
        val bodyStr = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
          throw IOException("เชื่อมต่อไม่สำเร็จ (HTTP ${response.code})")
        }
        val trimmed = bodyStr.trim()
        if (!trimmed.startsWith("{")) {
          throw IOException("รูปแบบข้อมูลตอบกลับไม่ถูกต้อง กรุณาตรวจสอบว่า Deploy Api.gs แบบ Everyone")
        }
        val root = JSONObject(trimmed)
        if (!root.optBoolean("success", false)) {
          val msg = root.optString("error", "เกิดข้อผิดพลาดจากเซิร์ฟเวอร์")
          throw IOException(msg)
        }
        if (root.isNull("data")) null else root.opt("data")
      }
    }

  suspend fun initApp(apiUrl: String): Pair<InitPayload, String> {
    val obj = postRawData(apiUrl, "init") as? JSONObject ?: throw IOException("ไม่พบข้อมูลเริ่มต้น")
    return parseInitPayload(obj) to obj.toString()
  }

  fun parseInitPayload(obj: JSONObject): InitPayload {
    val roomsObj = obj.optJSONObject("rooms") ?: JSONObject()
    val roomsMap = linkedMapOf<String, List<String>>()
    roomsObj.keys().forEach { key ->
      val arr = roomsObj.optJSONArray(key) ?: JSONArray()
      roomsMap[key] = arr.toStringList()
    }
    val surahsArr = obj.optJSONArray("surahs") ?: JSONArray()
    val surahs = mutableListOf<SurahInfo>()
    for (i in 0 until surahsArr.length()) {
      val s = surahsArr.optJSONArray(i) ?: continue
      surahs.add(
        SurahInfo(
          number = i + 1,
          name = s.optString(0, ""),
          ayahCount = s.optInt(2, 0),
        )
      )
    }
    return InitPayload(
      rooms = roomsMap,
      roomOrder = obj.optJSONArray("roomOrder")?.toStringList().orEmpty(),
      jointOrder = obj.optJSONArray("jointOrder")?.toStringList().orEmpty(),
      customJoint = obj.optJSONArray("customJoint")?.toStringList().orEmpty(),
      surahs = surahs,
    )
  }

  suspend fun getStudentsByRoom(apiUrl: String, room: String): List<String> {
    val arr = postRawData(apiUrl, "getStudentsByRoom", JSONArray().put(room)) as? JSONArray ?: return emptyList()
    return arr.toStringList()
  }

  suspend fun getLatestByRoom(apiUrl: String, room: String): Map<String, LatestReading> {
    val obj = postRawData(apiUrl, "getLatestByRoom", JSONArray().put(room)) as? JSONObject ?: return emptyMap()
    val map = linkedMapOf<String, LatestReading>()
    obj.keys().forEach { name ->
      val reading = obj.optJSONObject(name)?.optJSONObject("reading") ?: return@forEach
      map[name] =
        LatestReading(
          type = reading.optString("type", ""),
          page = reading.optInt("page", 0),
          ts = reading.optString("ts", ""),
          passed = reading.optBoolean("passed", false),
        )
    }
    return map
  }

  suspend fun submitResults(
    apiUrl: String,
    room: String,
    date: String,
    records: List<ReadingSubmitItem>,
  ): ActionResult {
    val recArr = JSONArray()
    records.forEach { r ->
      recArr.put(
        JSONObject()
          .put("name", r.name)
          .put("type", r.type)
          .put("page", r.page)
          .put("passed", r.passed)
      )
    }
    val payload = JSONObject().put("room", room).put("date", date).put("records", recArr)
    val obj = postRawData(apiUrl, "submitResults", JSONArray().put(payload)) as? JSONObject
      ?: return ActionResult(false, error = "ไม่พบการตอบกลับ")
    return obj.toActionResult()
  }

  suspend fun getGoalData(apiUrl: String, room: String, date: String): GoalDataResponse {
    val obj = postRawData(apiUrl, "getGoalData", JSONArray().put(room).put(date)) as? JSONObject
      ?: throw IOException("ไม่พบข้อมูลเป้าหมาย")
    if (!obj.optBoolean("success", false)) {
      throw IOException(obj.optString("error", "โหลดเป้าหมายไม่สำเร็จ"))
    }
    val menuArr = obj.optJSONArray("menu") ?: JSONArray()
    val menu = mutableListOf<GoalMenuGroup>()
    for (i in 0 until menuArr.length()) {
      val m = menuArr.optJSONObject(i) ?: continue
      val itemsArr = m.optJSONArray("items") ?: JSONArray()
      val items = mutableListOf<GoalItem>()
      for (j in 0 until itemsArr.length()) {
        val it = itemsArr.optJSONObject(j) ?: continue
        items.add(GoalItem(id = it.optString("id"), label = it.optString("label")))
      }
      menu.add(
        GoalMenuGroup(
          title = m.optString("title"),
          note = m.optString("note"),
          auto = m.optBoolean("auto", false),
          items = items,
        )
      )
    }
    val stateObj = obj.optJSONObject("state") ?: JSONObject()
    val state = linkedMapOf<String, Map<String, Boolean>>()
    stateObj.keys().forEach { student ->
      val itemObj = stateObj.optJSONObject(student) ?: return@forEach
      val inner = linkedMapOf<String, Boolean>()
      itemObj.keys().forEach { itemId ->
        inner[itemId] = itemObj.optBoolean(itemId, false)
      }
      state[student] = inner
    }
    return GoalDataResponse(
      grade = obj.optString("grade"),
      acYear = obj.optString("acYear"),
      menu = menu,
      state = state,
    )
  }

  suspend fun saveGoals(
    apiUrl: String,
    room: String,
    date: String,
    changes: List<GoalChangeItem>,
  ): ActionResult {
    val chArr = JSONArray()
    changes.forEach { c ->
      chArr.put(
        JSONObject()
          .put("name", c.name)
          .put("item", c.item)
          .put("passed", c.passed)
      )
    }
    val payload = JSONObject().put("room", room).put("date", date).put("changes", chArr)
    val obj = postRawData(apiUrl, "saveGoals", JSONArray().put(payload)) as? JSONObject
      ?: return ActionResult(false, error = "ไม่พบการตอบกลับ")
    return obj.toActionResult()
  }

  suspend fun getJointData(apiUrl: String, room: String): JointDataResponse {
    val obj = postRawData(apiUrl, "getJointData", JSONArray().put(room)) as? JSONObject
      ?: throw IOException("ไม่พบข้อมูลห้องร่วม")
    if (!obj.optBoolean("success", false)) {
      throw IOException(obj.optString("error", "โหลดห้องร่วมไม่สำเร็จ"))
    }
    val rosterArr = obj.optJSONArray("roster") ?: JSONArray()
    val roster = mutableListOf<JointStudentEntry>()
    for (i in 0 until rosterArr.length()) {
      val r = rosterArr.optJSONObject(i) ?: continue
      roster.add(JointStudentEntry(name = r.optString("name"), room = r.optString("room")))
    }
    val candObj = obj.optJSONObject("candidates") ?: JSONObject()
    val candidates = linkedMapOf<String, List<String>>()
    candObj.keys().forEach { r ->
      candidates[r] = candObj.optJSONArray(r)?.toStringList().orEmpty()
    }
    return JointDataResponse(
      hint = obj.optString("hint"),
      roster = roster,
      candidates = candidates,
    )
  }

  suspend fun addJointStudent(apiUrl: String, jointRoom: String, homeRoom: String, name: String): ActionResult {
    val obj = postRawData(apiUrl, "addJointStudent", JSONArray().put(jointRoom).put(homeRoom).put(name)) as? JSONObject
      ?: return ActionResult(false, error = "เพิ่มไม่สำเร็จ")
    return obj.toActionResult()
  }

  suspend fun addJointRoomAll(apiUrl: String, jointRoom: String, homeRoom: String): ActionResult {
    val obj = postRawData(apiUrl, "addJointRoomAll", JSONArray().put(jointRoom).put(homeRoom)) as? JSONObject
      ?: return ActionResult(false, error = "เพิ่มทั้งห้องไม่สำเร็จ")
    return obj.toActionResult()
  }

  suspend fun removeJointStudent(apiUrl: String, jointRoom: String, name: String): ActionResult {
    val obj = postRawData(apiUrl, "removeJointStudent", JSONArray().put(jointRoom).put(name)) as? JSONObject
      ?: return ActionResult(false, error = "นำออกไม่สำเร็จ")
    return obj.toActionResult()
  }

  suspend fun createJointRoom(apiUrl: String, name: String): ActionResult {
    val obj = postRawData(apiUrl, "createJointRoom", JSONArray().put(name)) as? JSONObject
      ?: return ActionResult(false, error = "สร้างห้องร่วมไม่สำเร็จ")
    return obj.toActionResult()
  }

  suspend fun renameJointRoom(apiUrl: String, oldName: String, newName: String): ActionResult {
    val obj = postRawData(apiUrl, "renameJointRoom", JSONArray().put(oldName).put(newName)) as? JSONObject
      ?: return ActionResult(false, error = "เปลี่ยนชื่อไม่สำเร็จ")
    return obj.toActionResult()
  }

  suspend fun deleteJointRoom(apiUrl: String, name: String): ActionResult {
    val obj = postRawData(apiUrl, "deleteJointRoom", JSONArray().put(name)) as? JSONObject
      ?: return ActionResult(false, error = "ลบห้องร่วมไม่สำเร็จ")
    return obj.toActionResult()
  }

  suspend fun getPremiumRoster(apiUrl: String): List<JointStudentEntry> {
    val arr = postRawData(apiUrl, "getPremiumRoster") as? JSONArray ?: return emptyList()
    val list = mutableListOf<JointStudentEntry>()
    for (i in 0 until arr.length()) {
      val r = arr.optJSONObject(i) ?: continue
      list.add(JointStudentEntry(name = r.optString("name"), room = r.optString("room")))
    }
    return list
  }

  suspend fun getPremiumLatest(apiUrl: String): Map<String, PremiumLatest> {
    val obj = postRawData(apiUrl, "getPremiumLatest") as? JSONObject ?: return emptyMap()
    val map = linkedMapOf<String, PremiumLatest>()
    obj.keys().forEach { name ->
      val lt = obj.optJSONObject(name) ?: return@forEach
      map[name] =
        PremiumLatest(
          surahNo = lt.optInt("no", 1),
          surahName = lt.optString("name", ""),
          ayah = lt.optString("ayah", ""),
          done = lt.optBoolean("done", false),
          got = lt.optInt("got", 0),
        )
    }
    return map
  }

  suspend fun addPremiumStudent(apiUrl: String, room: String, name: String): ActionResult {
    val obj = postRawData(apiUrl, "addPremiumStudent", JSONArray().put(room).put(name)) as? JSONObject
      ?: return ActionResult(false, error = "เพิ่มไม่สำเร็จ")
    return obj.toActionResult()
  }

  suspend fun removePremiumStudent(apiUrl: String, name: String): ActionResult {
    val obj = postRawData(apiUrl, "removePremiumStudent", JSONArray().put(name)) as? JSONObject
      ?: return ActionResult(false, error = "นำออกไม่สำเร็จ")
    return obj.toActionResult()
  }

  suspend fun submitPremium(apiUrl: String, date: String, records: List<PremiumSubmitItem>): ActionResult {
    val recArr = JSONArray()
    records.forEach { r ->
      recArr.put(
        JSONObject()
          .put("name", r.name)
          .put("surah", r.surah)
          .put("ayah", r.ayah)
          .put("done", r.done)
      )
    }
    val payload = JSONObject().put("date", date).put("records", recArr)
    val obj = postRawData(apiUrl, "submitPremium", JSONArray().put(payload)) as? JSONObject
      ?: return ActionResult(false, error = "บันทึกไม่สำเร็จ")
    return obj.toActionResult()
  }

  suspend fun getTopReaders(apiUrl: String): List<TopReaderItem> {
    val arr = postRawData(apiUrl, "getTopReadersData") as? JSONArray ?: return emptyList()
    val list = mutableListOf<TopReaderItem>()
    for (i in 0 until arr.length()) {
      val it = arr.optJSONObject(i) ?: continue
      list.add(
        TopReaderItem(
          name = it.optString("name"),
          room = it.optString("room"),
          latestType = it.optString("latestType"),
          latestPage = it.opt("latestPage")?.toString().orEmpty(),
          progressPct = it.opt("progressPct")?.toString().orEmpty(),
          count = it.optInt("count", 0),
        )
      )
    }
    return list
  }

  suspend fun getSchoolStats(apiUrl: String): SchoolStatsResponse {
    val obj = postRawData(apiUrl, "getSchoolStats") as? JSONObject ?: throw IOException("ไม่พบสถิติโรงเรียน")
    return SchoolStatsResponse(
      acYear = obj.optString("acYear"),
      read = obj.optJSONArray("read").toStatsSections(),
      goal = obj.optJSONArray("goal").toStatsSections(),
    )
  }

  suspend fun getStudentPortfolio(apiUrl: String, name: String): PortfolioData? {
    val obj = postRawData(apiUrl, "getStudentPortfolioData", JSONArray().put(name)) as? JSONObject ?: return null
    val history =
      (obj.optJSONArray("history") ?: JSONArray()).let { arr ->
        (0 until arr.length()).mapNotNull { i ->
          val h = arr.optJSONObject(i) ?: return@mapNotNull null
          PortfolioHistoryRow(
            date = h.optString("date"),
            room = h.optString("room"),
            type = h.optString("type"),
            pageStr = h.optString("pageStr"),
            pct = h.opt("pct")?.toString().orEmpty(),
            passed = h.optBoolean("passed", false),
          )
        }
      }
    val byYear = obj.optJSONArray("byAcademicYear").toSummaryRows()
    val byMonth = obj.optJSONArray("byMonth").toSummaryRows()
    val goalsObj = obj.optJSONObject("goals")
    val goals =
      goalsObj?.let { g ->
        val groupsArr = g.optJSONArray("groups") ?: JSONArray()
        val groups =
          (0 until groupsArr.length()).mapNotNull { i ->
            val gr = groupsArr.optJSONObject(i) ?: return@mapNotNull null
            PortfolioGoalGroup(
              title = gr.optString("title"),
              passed = gr.optInt("passed", 0),
              total = gr.optInt("total", 0),
            )
          }
        PortfolioGoals(
          room = g.optString("room"),
          acYear = g.optString("acYear"),
          pct = g.opt("pct")?.toString().orEmpty(),
          groups = groups,
        )
      }
    return PortfolioData(
      studentName = obj.optString("studentName"),
      latestRoom = obj.optString("latestRoom"),
      latestType = obj.optString("latestType", "-"),
      latestPageStr = obj.optString("latestPageStr", ""),
      latestPassed = obj.optBoolean("latestPassed", false),
      totalSessions = obj.optInt("totalSessions", 0),
      overallProgress = obj.opt("overallProgress")?.toString().orEmpty(),
      history = history,
      byAcademicYear = byYear,
      byMonth = byMonth,
      goals = goals,
    )
  }

  suspend fun getSheetUrl(apiUrl: String, action: String, params: JSONArray = JSONArray()): String? {
    val result = postRawData(apiUrl, action, params)
    return result?.toString()?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
  }

  private fun JSONArray.toStringList(): List<String> =
    (0 until length()).map { optString(it, "") }.filter { it.isNotEmpty() }

  private fun JSONObject.toActionResult(): ActionResult =
    ActionResult(
      success = optBoolean("success", false),
      count = optInt("count", 0),
      name = optString("name", ""),
      error = optString("error", ""),
    )

  private fun JSONArray?.toStatsSections(): List<StatsSection> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { i ->
      val s = optJSONObject(i) ?: return@mapNotNull null
      val headers = s.optJSONArray("headers")?.toStringList().orEmpty()
      val rowsArr = s.optJSONArray("rows") ?: JSONArray()
      val rows =
        (0 until rowsArr.length()).map { rIdx ->
          val rowArr = rowsArr.optJSONArray(rIdx) ?: JSONArray()
          (0 until rowArr.length()).map { cIdx ->
            val v = rowArr.opt(cIdx)
            if (v == null || v == JSONObject.NULL) "" else v.toString()
          }
        }
      StatsSection(title = s.optString("title"), headers = headers, rows = rows)
    }
  }

  private fun JSONArray?.toSummaryRows(): List<PortfolioSummaryRow> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { i ->
      val h = optJSONObject(i) ?: return@mapNotNull null
      PortfolioSummaryRow(
        label = h.optString("label"),
        type = h.optString("type"),
        pageStr = h.optString("pageStr"),
        pct = h.opt("pct")?.toString().orEmpty(),
        passed = h.optBoolean("passed", false),
      )
    }
  }
}
