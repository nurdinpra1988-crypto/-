// ===== ไฟล์เสริมสำหรับเชื่อม Google Sheet แยกเฉพาะ "บันทึกการอ่านภาษาไทย" (โรงเรียนบ้านจะแนะ) =====
// วิธีใช้:
// 1. สร้าง Google Sheet ใหม่สำหรับวิชาภาษาไทย
// 2. กด Extensions -> Apps Script -> วางโค้ดนี้แทนที่โค้ดเดิม
// 3. กด Deploy -> New deployment -> Web app -> Execute as: Me -> Who has access: Everyone
// 4. นำ URL ที่ได้ไปวางในปุ่ม "เชื่อมชีตภาษาไทย" ภายในแอป

var THAI_LEVEL_MAX = {
  'เล่ม 1': 45,
  'เล่ม 2': 45,
  'เล่ม 3': 45,
  'เล่ม 4': 45,
  'หนังสือ': 200
};

var THAI_LEVEL_OFFSET = {
  'เล่ม 1': 0,
  'เล่ม 2': 45,
  'เล่ม 3': 90,
  'เล่ม 4': 135,
  'หนังสือ': 180
};

var THAI_TOTAL_PAGES = 380;

function _json(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

function _getOrCreateSheet(ss, room) {
  var name = String(room || 'รวม').replace('/', '-');
  var sh = ss.getSheetByName(name);
  if (!sh) {
    sh = ss.insertSheet(name);
    sh.appendRow(['วันที่', 'ห้อง', 'ชื่อ-นามสกุล', 'ระดับ', 'หน้า', 'หน้าเต็ม', '% ระดับ', '% รวม (380)', 'ผ่าน', 'บันทึกเมื่อ']);
  }
  return sh;
}

function doPost(e) {
  try {
    var body = JSON.parse((e && e.postData && e.postData.contents) || '{}');
    var action = body.action;
    var p = body.params || [];

    if (action === 'submitResults') {
      var req = p[0] || {};
      var room = req.room || '';
      var date = req.date || Utilities.formatDate(new Date(), 'Asia/Bangkok', 'yyyy-MM-dd');
      var records = req.records || [];
      var ss = SpreadsheetApp.getActiveSpreadsheet();
      var sh = _getOrCreateSheet(ss, room);
      var allSh = _getOrCreateSheet(ss, 'บันทึกทั้งหมด');
      var now = new Date();
      var count = 0;

      records.forEach(function(r) {
        var lvl = r.type || 'เล่ม 1';
        var maxP = THAI_LEVEL_MAX[lvl] || 45;
        var page = Math.max(1, Math.min(maxP, Number(r.page) || 1));
        var lvlPct = Math.round((page / maxP) * 100);
        var totalPct = Math.round((((THAI_LEVEL_OFFSET[lvl] || 0) + page) / THAI_TOTAL_PAGES) * 100);
        var row = [date, room, r.name || '', lvl, page, maxP, lvlPct, totalPct, r.passed ? 'ผ่าน' : '-', now];
        sh.appendRow(row);
        allSh.appendRow(row);
        count++;
      });

      return _json({ success: true, data: { success: true, count: count } });
    }

    return _json({ success: false, error: 'ไม่พบคำสั่ง: ' + action });
  } catch (err) {
    return _json({ success: false, error: String(err && err.message ? err.message : err) });
  }
}
