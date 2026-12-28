package com.example.ui

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.PortfolioData
import com.example.data.ThaiDateUtils

object PortfolioPrinter {

  fun printPortfolio(context: Context, data: PortfolioData, view: PortfolioView) {
    val webView = WebView(context)
    webView.settings.javaScriptEnabled = false
    webView.settings.allowFileAccess = false

    val html = buildPortfolioHtml(data, view)
    webView.webViewClient =
      object : WebViewClient() {
        override fun onPageFinished(view: WebView?, url: String?) {
          val printManager = context.getSystemService(PrintManager::class.java) ?: return
          val jobName = "Portfolio_${data.studentName}"
          val adapter = webView.createPrintDocumentAdapter(jobName)
          printManager.print(jobName, adapter, PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
        }
      }
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
  }

  private fun esc(text: String): String =
    text
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")

  private fun buildPortfolioHtml(data: PortfolioData, view: PortfolioView): String {
    val tableRows =
      when (view) {
        PortfolioView.ALL ->
          data.history.joinToString("") { h ->
            val bg = if (h.passed) "#ecfdf5" else "#ffffff"
            val mark = if (h.passed) "✓" else "—"
            "<tr style='background:$bg'><td>${esc(h.date)}</td><td>${esc(h.room)}</td><td>${esc(h.type)}</td><td style='text-align:center'>${esc(h.pageStr)}</td><td style='text-align:center;font-weight:bold;color:#065f46'>${esc(h.pct)}%</td><td style='text-align:center;font-weight:bold;color:#065f46'>$mark</td></tr>"
          }
        PortfolioView.YEAR, PortfolioView.MONTH -> {
          val list = if (view == PortfolioView.YEAR) data.byAcademicYear else data.byMonth
          list.joinToString("") { h ->
            val bg = if (h.passed) "#ecfdf5" else "#ffffff"
            val mark = if (h.passed) "✓" else "—"
            "<tr style='background:$bg'><td>${esc(h.label)}</td><td>${esc(h.type)}</td><td style='text-align:center'>${esc(h.pageStr)}</td><td style='text-align:center;font-weight:bold;color:#065f46'>${esc(h.pct)}%</td><td style='text-align:center;font-weight:bold;color:#065f46'>$mark</td></tr>"
          }
        }
      }

    val headers =
      if (view == PortfolioView.ALL) {
        "<tr><th>วันที่</th><th>ห้อง</th><th>ประเภท</th><th>หน้า</th><th>%</th><th>ผ่าน</th></tr>"
      } else {
        val label = if (view == PortfolioView.YEAR) "ปีการศึกษา" else "เดือน"
        "<tr><th>$label</th><th>ระดับสูงสุด</th><th>หน้า</th><th>%</th><th>ผ่าน</th></tr>"
      }

    val goalsSection =
      data.goals?.let { g ->
        val rows =
          g.groups.joinToString("") { grp ->
            val bg = if (grp.total > 0 && grp.passed >= grp.total) "#ecfdf5" else "#ffffff"
            "<tr style='background:$bg'><td>${esc(grp.title)}</td><td style='text-align:center;font-weight:bold;color:#065f46'>${grp.passed}</td><td style='text-align:center'>${grp.total}</td></tr>"
          }
        "<h3>เป้าหมายอิสลามศึกษา (ห้อง ${esc(g.room)} ปี ${esc(g.acYear)})</h3><table><thead><tr><th>หมวด</th><th>ผ่านแล้ว</th><th>ทั้งหมด</th></tr></thead><tbody>$rows</tbody></table>"
      }.orEmpty()

    val latestLevel =
      if (data.latestType == "-") "-" else "${esc(data.latestType)} หน้า ${esc(data.latestPageStr)}${if (data.latestPassed) " ✓" else ""}"

    return """
      <!DOCTYPE html>
      <html lang="th">
      <head>
        <meta charset="UTF-8">
        <style>
          body { font-family: sans-serif; color: #1e293b; padding: 16px; }
          .head { text-align: center; border-bottom: 2px solid #065f46; padding-bottom: 10px; margin-bottom: 16px; }
          h1 { margin: 0; font-size: 18px; color: #065f46; }
          h2 { margin: 4px 0 0; font-size: 15px; }
          h3 { margin: 18px 0 6px; font-size: 13px; color: #065f46; }
          .meta { font-size: 11px; color: #64748b; }
          .kpis { display: flex; gap: 8px; margin: 12px 0; }
          .kpi { flex: 1; background: #f1f5f9; padding: 8px; border-radius: 6px; text-align: center; }
          .kpi .lbl { font-size: 10px; color: #475569; }
          .kpi .val { font-size: 13px; font-weight: bold; margin-top: 2px; color: #065f46; }
          table { width: 100%; border-collapse: collapse; font-size: 11px; margin-top: 6px; }
          th, td { border: 1px solid #cbd5e1; padding: 6px; text-align: left; }
          th { background: #e2e8f0; }
        </style>
      </head>
      <body>
        <div class="head">
          <h1>โรงเรียนบ้านจะแนะ</h1>
          <h2>รายงานพัฒนาการการอ่าน (Portfolio รายบุคคล)</h2>
          <div class="meta">${esc(ThaiDateUtils.formatPrintTimestamp())}</div>
        </div>
        <div><strong>${esc(data.studentName)}</strong> &nbsp;|&nbsp; ห้อง: ${esc(data.latestRoom)}</div>
        <div class="kpis">
          <div class="kpi"><div class="lbl">ระดับล่าสุด</div><div class="val">$latestLevel</div></div>
          <div class="kpi"><div class="lbl">จำนวนครั้ง</div><div class="val">${data.totalSessions} ครั้ง</div></div>
          <div class="kpi"><div class="lbl">% ก้าวหน้า</div><div class="val">${esc(data.overallProgress)}%</div></div>
          <div class="kpi"><div class="lbl">เป้าหมาย</div><div class="val">${data.goals?.let { esc(it.pct) + "%" } ?: "-"}</div></div>
        </div>
        <table><thead>$headers</thead><tbody>$tableRows</tbody></table>
        $goalsSection
      </body>
      </html>
    """.trimIndent()
  }
}
