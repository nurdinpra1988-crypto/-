// ===== ไฟล์ใหม่: Api.gs (วางเพิ่มในโปรเจกต์ Google Apps Script เดิม) =====
// ใช้เชื่อมต่อกับแอปมือถือ / Windows (PWA) ที่โฮสต์บน GitHub Pages / Netlify / Vercel
// หลังวางไฟล์นี้แล้ว ให้แก้ไขฟังก์ชัน doGet(e) ใน Layout.gs เพิ่ม 1 บรรทัดบนสุดว่า:
//   if (e && e.parameter && e.parameter.api) return doGetApi(e);
// จากนั้นกด Deploy -> Manage deployments -> Edit -> New version -> Deploy

function _jsonRes(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

function doGetApi(e) {
  var action = (e && e.parameter && e.parameter.action) || 'init';
  if (action === 'init') {
    var ss = SpreadsheetApp.getActiveSpreadsheet();
    return _jsonRes({
      success: true,
      rooms: ROOMS,
      roomOrder: ROOM_ORDER,
      jointOrder: _jointOrder(),
      customJoint: _customJointNames(ss),
      surahs: (typeof SURAHS !== 'undefined' ? SURAHS : [])
    });
  }
  return _jsonRes({ success: false, error: 'Unknown action: ' + action });
}

function doPost(e) {
  try {
    var body = JSON.parse((e && e.postData && e.postData.contents) || '{}');
    var action = body.action;
    var p = body.params || [];

    var map = {
      init: function() {
        var ss = SpreadsheetApp.getActiveSpreadsheet();
        return {
          rooms: ROOMS,
          roomOrder: ROOM_ORDER,
          jointOrder: _jointOrder(),
          customJoint: _customJointNames(ss),
          surahs: (typeof SURAHS !== 'undefined' ? SURAHS : [])
        };
      },
      getStudentsByRoom: getStudentsByRoom,
      getLatestByRoom: getLatestByRoom,
      submitResults: submitResults,
      getGoalData: getGoalData,
      saveGoals: saveGoals,
      getJointData: getJointData,
      addJointStudent: addJointStudent,
      addJointRoomAll: addJointRoomAll,
      removeJointStudent: removeJointStudent,
      createJointRoom: createJointRoom,
      renameJointRoom: renameJointRoom,
      deleteJointRoom: deleteJointRoom,
      getPremiumRoster: getPremiumRoster,
      getPremiumLatest: getPremiumLatest,
      addPremiumStudent: addPremiumStudent,
      removePremiumStudent: removePremiumStudent,
      submitPremium: submitPremium,
      getTopReadersData: getTopReadersData,
      getSchoolStats: getSchoolStats,
      getStudentPortfolioData: getStudentPortfolioData,
      getSpreadsheetUrl: getSpreadsheetUrl,
      getSheetUrl: getSheetUrl,
      getGoalSheetUrl: getGoalSheetUrl,
      getOverallSheetUrl: getOverallSheetUrl,
      buildMonthlyReportUrl: buildMonthlyReportUrl
    };

    if (!map[action]) {
      return _jsonRes({ success: false, error: 'ไม่พบคำสั่ง: ' + action });
    }
    return _jsonRes({ success: true, data: map[action].apply(null, p) });
  } catch (err) {
    return _jsonRes({ success: false, error: String(err && err.message ? err.message : err) });
  }
}
