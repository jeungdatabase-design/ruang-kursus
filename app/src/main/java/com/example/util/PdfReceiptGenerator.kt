package com.example.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.model.CourseState
import com.example.data.model.Siswa
import java.io.File
import java.io.FileOutputStream

object PdfReceiptGenerator {
  private const val PAGE_WIDTH = 595
  private const val PAGE_HEIGHT = 842
  private const val MARGIN = 40f

  fun generatePaymentReceipt(
    context: Context,
    state: CourseState,
    student: Siswa,
  ): File {
    val kelas = CourseHelpers.findKelas(state, student.kelas)
    val sem = CourseHelpers.activeSemester(state)
    val classFee = kelas?.biaya ?: 0L
    val totalBill = CourseHelpers.studentBill(state, student)
    val paid = CourseHelpers.studentPaid(state, student)
    val remaining = CourseHelpers.studentRemaining(state, student)
    val isPaidOff = remaining == 0L
    val payments =
      state.p
        .filter { it.siswa == student.id && it.sem == state.cur }
        .sortedByDescending { it.tgl }

    val safeName = student.nama.replace(Regex("[^a-zA-Z0-9_-]+"), "_").ifBlank { "siswa" }
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val cutoffMs = System.currentTimeMillis() - 60 * 60 * 1000L
    val fileName = "kwitansi_${safeName}_${CourseHelpers.todayIso()}.pdf"
    exportDir.listFiles()?.forEach { existing ->
      if (existing.isFile && (existing.name == fileName || existing.lastModified() < cutoffMs)) {
        existing.delete()
      }
    }
    val outFile = File(exportDir, fileName)

    val pdf = PdfDocument()
    try {
      var pageNum = 1
      var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
      var canvas = page.canvas

      val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#11223E") }
      val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D4A843") }
      val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F6F7FA") }
      val borderPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#D8DEE9")
          style = Paint.Style.STROKE
          strokeWidth = 1f
        }
      val statusBgPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor(if (isPaidOff) "#E6F6EC" else "#FFF4E5")
        }
      val statusTextPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor(if (isPaidOff) "#137333" else "#B06000")
          textSize = 11f
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          textAlign = Paint.Align.CENTER
        }
      val headerTitlePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE
          textSize = 20f
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
      val headerSubPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#CBD5E1")
          textSize = 11f
        }
      val titlePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#11223E")
          textSize = 13f
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
      val labelPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#526075")
          textSize = 10.5f
        }
      val valuePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#141B29")
          textSize = 11f
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
      val valueRightPaint =
        Paint(valuePaint).apply {
          textAlign = Paint.Align.RIGHT
        }
      val okRightPaint =
        Paint(valueRightPaint).apply {
          color = Color.parseColor("#137333")
        }
      val mutedPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#64748B")
          textSize = 9.5f
        }

      // Header Banner
      canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, navyPaint)
      canvas.drawRect(0f, 96f, PAGE_WIDTH.toFloat(), 100f, goldPaint)
      canvas.drawText("RUANG KURSUS", MARGIN, 44f, headerTitlePaint)
      canvas.drawText("KWITANSI PEMBAYARAN KURSUS", MARGIN, 66f, headerSubPaint)

      val receiptNo = "No. RK-${sem?.id?.take(4)?.uppercase().orEmpty()}-${student.id.take(4).uppercase()}"
      val receiptNoPaint = Paint(headerSubPaint).apply { textAlign = Paint.Align.RIGHT }
      canvas.drawText(receiptNo, PAGE_WIDTH - MARGIN, 44f, receiptNoPaint)
      canvas.drawText("Dicetak: ${CourseHelpers.tglID(CourseHelpers.todayIso())}", PAGE_WIDTH - MARGIN, 66f, receiptNoPaint)

      // Status Pill
      val badgeRect = RectF(PAGE_WIDTH - MARGIN - 110f, 120f, PAGE_WIDTH - MARGIN, 146f)
      canvas.drawRoundRect(badgeRect, 12f, 12f, statusBgPaint)
      canvas.drawText(if (isPaidOff) "LUNAS" else "BELUM LUNAS", badgeRect.centerX(), badgeRect.centerY() + 4f, statusTextPaint)

      // Student Info Card
      var y = 122f
      canvas.drawText("Data Siswa", MARGIN, y + 12f, titlePaint)
      y += 28f
      val infoRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 88f)
      canvas.drawRoundRect(infoRect, 10f, 10f, cardBgPaint)
      canvas.drawRoundRect(infoRect, 10f, 10f, borderPaint)

      val col2X = PAGE_WIDTH / 2f + 16f
      canvas.drawText("Nama Siswa", MARGIN + 14f, y + 22f, labelPaint)
      canvas.drawText(student.nama.take(32), MARGIN + 14f, y + 38f, valuePaint)
      canvas.drawText("Nomor HP", MARGIN + 14f, y + 58f, labelPaint)
      canvas.drawText(student.hp.ifBlank { "-" }, MARGIN + 14f, y + 74f, valuePaint)

      canvas.drawText("Kelas", col2X, y + 22f, labelPaint)
      canvas.drawText((kelas?.nama ?: "Tanpa kelas").take(28), col2X, y + 38f, valuePaint)
      canvas.drawText("Semester", col2X, y + 58f, labelPaint)
      canvas.drawText((sem?.nama ?: "-").take(28), col2X, y + 74f, valuePaint)

      // Summary Box
      y += 110f
      canvas.drawText("Ringkasan Tagihan", MARGIN, y, titlePaint)
      y += 12f
      val summaryRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 126f)
      canvas.drawRoundRect(summaryRect, 10f, 10f, cardBgPaint)
      canvas.drawRoundRect(summaryRect, 10f, 10f, borderPaint)

      val rowsSummary =
        listOf(
          Triple("Biaya Kelas per Semester", CourseHelpers.rp(classFee), valueRightPaint),
          Triple("Potongan / Diskon", if (student.diskon > 0L) "- ${CourseHelpers.rp(student.diskon)}" else "-", valueRightPaint),
          Triple("Total Tagihan", CourseHelpers.rp(totalBill), valueRightPaint),
          Triple("Total Dibayar", CourseHelpers.rp(paid), okRightPaint),
          Triple("Sisa Tagihan", if (isPaidOff) "LUNAS (Rp0)" else CourseHelpers.rp(remaining), valueRightPaint),
        )
      var sy = y + 24f
      rowsSummary.forEachIndexed { idx, (lbl, valStr, vPaint) ->
        if (idx > 0) {
          canvas.drawLine(MARGIN + 14f, sy - 14f, PAGE_WIDTH - MARGIN - 14f, sy - 14f, borderPaint)
        }
        canvas.drawText(lbl, MARGIN + 14f, sy, if (idx == 4) valuePaint else labelPaint)
        canvas.drawText(valStr, PAGE_WIDTH - MARGIN - 14f, sy, vPaint)
        sy += 24f
      }

      // Transaction Table
      y += 150f
      canvas.drawText("Riwayat Pembayaran Semester Ini", MARGIN, y, titlePaint)
      y += 14f

      fun drawTableHeader(topY: Float): Float {
        val hdrRect = RectF(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + 26f)
        canvas.drawRect(hdrRect, navyPaint)
        val thPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          }
        val thRight = Paint(thPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Tanggal", MARGIN + 10f, topY + 17f, thPaint)
        canvas.drawText("Keterangan", MARGIN + 115f, topY + 17f, thPaint)
        canvas.drawText("Nominal", PAGE_WIDTH - MARGIN - 10f, topY + 17f, thRight)
        return topY + 26f
      }

      y = drawTableHeader(y)
      if (payments.isEmpty()) {
        val emptyRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 32f)
        canvas.drawRect(emptyRect, borderPaint)
        canvas.drawText("Belum ada transaksi pembayaran tercatat.", MARGIN + 10f, y + 20f, labelPaint)
        y += 40f
      } else {
        for ((idx, p) in payments.withIndex()) {
          if (y + 30f > PAGE_HEIGHT - 80f) {
            canvas.drawText("Halaman $pageNum", PAGE_WIDTH - MARGIN - 55f, PAGE_HEIGHT - 24f, mutedPaint)
            pdf.finishPage(page)
            pageNum++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            canvas = page.canvas
            y = drawTableHeader(MARGIN)
          }
          val rowRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 26f)
          if (idx % 2 == 1) canvas.drawRect(rowRect, cardBgPaint)
          canvas.drawRect(rowRect, borderPaint)
          canvas.drawText(CourseHelpers.tglID(p.tgl), MARGIN + 10f, y + 17f, labelPaint)
          canvas.drawText(p.ket.ifBlank { "Pembayaran kursus" }.take(38), MARGIN + 115f, y + 17f, valuePaint)
          canvas.drawText(CourseHelpers.rp(p.jumlah), PAGE_WIDTH - MARGIN - 10f, y + 17f, okRightPaint)
          y += 26f
        }
      }

      // Footer note
      val footerY = maxOf(y + 28f, PAGE_HEIGHT - 64f).coerceAtMost(PAGE_HEIGHT - 36f)
      canvas.drawLine(MARGIN, footerY - 14f, PAGE_WIDTH - MARGIN, footerY - 14f, borderPaint)
      canvas.drawText(
        "Dokumen ini diterbitkan secara sah oleh aplikasi Ruang Kursus.",
        MARGIN,
        footerY + 2f,
        mutedPaint,
      )
      canvas.drawText("Halaman $pageNum", PAGE_WIDTH - MARGIN - 55f, footerY + 2f, mutedPaint)

      pdf.finishPage(page)
      FileOutputStream(outFile).use { fos ->
        pdf.writeTo(fos)
      }
      return outFile
    } catch (_: Throwable) {
      writePlainPdfFallback(
        outFile = outFile,
        receiptNo = "RK-${sem?.id?.take(4)?.uppercase().orEmpty()}-${student.id.take(4).uppercase()}",
        studentName = student.nama,
        phone = student.hp.ifBlank { "-" },
        className = kelas?.nama ?: "Tanpa kelas",
        semName = sem?.nama ?: "-",
        classFee = CourseHelpers.rp(classFee),
        discount = if (student.diskon > 0L) "- ${CourseHelpers.rp(student.diskon)}" else "-",
        totalBill = CourseHelpers.rp(totalBill),
        paid = CourseHelpers.rp(paid),
        remaining = if (isPaidOff) "LUNAS (Rp0)" else CourseHelpers.rp(remaining),
        status = if (isPaidOff) "LUNAS" else "BELUM LUNAS",
        payments = payments.map { Triple(CourseHelpers.tglID(it.tgl), it.ket.ifBlank { "Pembayaran kursus" }, CourseHelpers.rp(it.jumlah)) },
      )
      return outFile
    } finally {
      runCatching { pdf.close() }
    }
  }

  private fun pdfEscapeText(input: String): String =
    input
      .map { ch -> if (ch.code in 32..126) ch else ' ' }
      .joinToString("")
      .replace("\\", "\\\\")
      .replace("(", "\\(")
      .replace(")", "\\)")

  private fun writePlainPdfFallback(
    outFile: File,
    receiptNo: String,
    studentName: String,
    phone: String,
    className: String,
    semName: String,
    classFee: String,
    discount: String,
    totalBill: String,
    paid: String,
    remaining: String,
    status: String,
    payments: List<Triple<String, String, String>>,
  ) {
    val lines = mutableListOf(
      "RUANG KURSUS - KWITANSI PEMBAYARAN",
      "No: $receiptNo  |  Dicetak: ${CourseHelpers.tglID(CourseHelpers.todayIso())}  |  Status: $status",
      "------------------------------------------------------------------------",
      "Nama Siswa : $studentName ($phone)",
      "Kelas      : $className | Semester: $semName",
      "------------------------------------------------------------------------",
      "Biaya Kelas   : $classFee",
      "Potongan      : $discount",
      "Total Tagihan : $totalBill",
      "Total Dibayar : $paid",
      "Sisa Tagihan  : $remaining",
      "------------------------------------------------------------------------",
      "Riwayat Pembayaran:",
    )
    if (payments.isEmpty()) {
      lines += "  Belum ada transaksi pembayaran tercatat."
    } else {
      payments.take(25).forEach { (tgl, ket, amt) ->
        lines += "  - $tgl | $ket | $amt"
      }
    }
    lines += "------------------------------------------------------------------------"
    lines += "Dokumen diterbitkan secara sah oleh aplikasi Ruang Kursus."

    val streamBody = buildString {
      append("BT\n/F1 11 Tf\n")
      var y = 790
      for (line in lines) {
        append("1 0 0 1 40 $y Tm (${pdfEscapeText(line)}) Tj\n")
        y -= 16
        if (y < 40) break
      }
      append("ET\n")
    }
    val streamBytes = streamBody.toByteArray(Charsets.US_ASCII)

    val objects =
      listOf(
        "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
        "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
        "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PAGE_WIDTH $PAGE_HEIGHT] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>\nendobj\n",
        "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n",
        "5 0 obj\n<< /Length ${streamBytes.size} >>\nstream\n$streamBody\nendstream\nendobj\n",
      )

    val pdfBuilder = StringBuilder("%PDF-1.4\n")
    val offsets = mutableListOf(0)
    for (obj in objects) {
      offsets += pdfBuilder.length
      pdfBuilder.append(obj)
    }
    val xrefStart = pdfBuilder.length
    pdfBuilder.append("xref\n0 ${objects.size + 1}\n")
    pdfBuilder.append("0000000000 65535 f \n")
    for (i in 1..objects.size) {
      pdfBuilder.append(String.format("%010d 00000 n \n", offsets[i]))
    }
    pdfBuilder.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefStart\n%%EOF\n")
    outFile.writeBytes(pdfBuilder.toString().toByteArray(Charsets.US_ASCII))
  }
}
