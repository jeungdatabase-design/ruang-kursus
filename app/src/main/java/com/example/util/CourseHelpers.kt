package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.data.model.CourseState
import com.example.data.model.Jadwal
import com.example.data.model.Kelas
import com.example.data.model.LaptopPlan
import com.example.data.model.Modul
import com.example.data.model.Rekening
import com.example.data.model.Semester
import com.example.data.model.Siswa
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object CourseHelpers {
  private val idLocale = Locale.forLanguageTag("id-ID")
  private val rupiahFormat: NumberFormat by lazy {
    NumberFormat.getCurrencyInstance(idLocale).apply { maximumFractionDigits = 0 }
  }
  val HARI_LIST = listOf("Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
  val HARI_ORDER = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

  fun rp(amount: Long): String = rupiahFormat.format(amount)

  fun uid(): String = UUID.randomUUID().toString().replace("-", "").take(7)

  fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  fun parseIsoDate(iso: String): Date? =
    if (iso.isBlank()) null
    else runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso) }.getOrNull()

  fun formatIsoDate(date: Date): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

  fun tglID(iso: String): String {
    val d = parseIsoDate(iso) ?: return "–"
    return SimpleDateFormat("d MMM yyyy", idLocale).format(d)
  }

  fun hariTgl(iso: String): String {
    val d = parseIsoDate(iso) ?: return "–"
    return SimpleDateFormat("EEEE, d MMMM", idLocale).format(d)
  }

  fun fullTodayID(): String = SimpleDateFormat("EEEE, d MMMM yyyy", idLocale).format(Date())

  fun monthYearLabel(ym: String): String {
    val d = parseIsoDate("$ym-15") ?: return ym
    return SimpleDateFormat("MMMM yyyy", idLocale).format(d)
  }

  fun monthShort(iso: String): String {
    val d = parseIsoDate(iso) ?: return ""
    return SimpleDateFormat("MMM", idLocale).format(d)
  }

  fun dayOfMonth(iso: String): String {
    val d = parseIsoDate(iso) ?: return ""
    return SimpleDateFormat("d", idLocale).format(d)
  }

  fun weekdayShort(iso: String): String {
    val d = parseIsoDate(iso) ?: return ""
    return SimpleDateFormat("EEE", idLocale).format(d)
  }

  fun todayDayName(): String {
    val cal = Calendar.getInstance()
    val idx = cal.get(Calendar.DAY_OF_WEEK) - 1 // Sunday=0
    return HARI_LIST.getOrElse(idx) { "Senin" }
  }

  fun kapan(tglIso: String, today: String = todayIso()): String {
    val d1 = parseIsoDate(tglIso) ?: return ""
    val d0 = parseIsoDate(today) ?: return ""
    val diffDays = ((d1.time - d0.time) / 86_400_000.0).roundToInt()
    return when {
      diffDays <= 0 -> "hari ini"
      diffDays == 1 -> "besok"
      else -> "$diffDays hari lagi"
    }
  }

  fun initials(name: String): String =
    name
      .trim()
      .split(Regex("\\s+"))
      .filter { it.isNotEmpty() }
      .take(2)
      .joinToString("") { it.first().uppercaseChar().toString() }
      .ifEmpty { "?" }

  fun bankIconText(bank: String): String =
    bank.trim().replace(Regex("^bank\\s+", RegexOption.IGNORE_CASE), "").take(3).uppercase()

  fun addMinutes(jam: String, minutes: Int): String {
    val parts = jam.ifBlank { "09:00" }.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: 9
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val total = h * 60 + m + minutes
    val nh = (total / 60) % 24
    val nm = total % 60
    return "%02d:%02d".format(Locale.US, nh, nm)
  }

  fun youtubeId(url: String?): String? {
    if (url.isNullOrBlank()) return null
    val match = Regex("(?:youtu\\.be/|v=|embed/|shorts/)([\\w-]{11})").find(url)
    return match?.groupValues?.getOrNull(1)
  }

  fun normalizeWhatsAppPhone(hp: String): String {
    val digits = hp.filter { it.isDigit() }
    if (digits.isEmpty()) return ""
    return if (digits.startsWith("0")) "62" + digits.drop(1) else digits
  }

  fun parseInstructors(raw: String): List<String> =
    raw.split(',', ';', '\n').map { it.trim() }.filter { it.isNotEmpty() }

  fun formatInstructors(list: List<String>): String =
    list.map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ").ifBlank { "Instruktur" }

  fun parseWaPhoneSlots(raw: String): List<String> =
    if (raw.isEmpty()) emptyList() else raw.split(',').map { it.trim() }

  fun cleanWaPhoneCsv(raw: String): String =
    raw.split(',', ';', '\n').map { it.trim() }.filter { it.isNotEmpty() }.joinToString(",")

  fun parseTestPhones(raw: String): List<String> =
    raw.split(',', ';', '\n').map { it.trim() }.filter { it.isNotEmpty() }

  fun isValidPhoneDigits(phone: String): Boolean = phone.filter(Char::isDigit).length >= 8

  fun effectiveStudentPin(hp: String, pin: String): String {
    val cleanPin = pin.trim()
    if (cleanPin.isNotEmpty()) return cleanPin
    val digits = hp.filter(Char::isDigit)
    return if (digits.length >= 4) digits.takeLast(4) else "1234"
  }

  fun formatWelcomeWaMessage(
    template: String,
    studentName: String,
    usernamePhone: String,
    pin: String,
    className: String,
    downloadLink: String,
  ): String {
    val safeTemplate =
      template.ifBlank { com.example.data.model.WelcomeWaSettings.DEFAULT_WELCOME_TEMPLATE }
    val linkText = downloadLink.trim().ifBlank { "(Hubungi admin untuk tautan unduhan aplikasi)" }
    val effectivePin = effectiveStudentPin(usernamePhone, pin)
    return safeTemplate
      .replace("{nama}", studentName.trim())
      .replace("{username}", usernamePhone.trim())
      .replace("{pin}", effectivePin)
      .replace("{kelas}", className.trim().ifBlank { "Kursus" })
      .replace("{link}", linkText)
  }

  fun buildWhatsAppUrl(phone: String, message: String): String {
    val normalized = normalizeWhatsAppPhone(phone)
    val encoded = URLEncoder.encode(message, "UTF-8").replace("+", "%20")
    return "https://wa.me/$normalized?text=$encoded"
  }

  fun allInstructors(state: CourseState): List<String> =
    state.k.flatMap { parseInstructors(it.ins) }.distinct().sortedBy { it.lowercase(idLocale) }

  fun classHasInstructor(kelas: Kelas, instructorName: String): Boolean {
    if (instructorName.isBlank()) return true
    return parseInstructors(kelas.ins).any { it.equals(instructorName, ignoreCase = true) }
  }

  fun deleteClassCleanup(state: CourseState, classId: String): CourseState {
    val removedModuleIds = state.m.filter { it.k == classId }.map { it.id }.toSet()
    val cleanedDone =
      if (removedModuleIds.isEmpty()) state.done
      else state.done.mapValues { (_, list) -> list.filterNot { it in removedModuleIds } }
    return state.copy(
      k = state.k.filterNot { it.id == classId },
      m = state.m.filterNot { it.k == classId },
      j = state.j.filterNot { it.k == classId },
      a = state.a.filterNot { it.k == classId },
      s = state.s.map { if (it.kelas == classId) it.copy(kelas = "") else it },
      done = cleanedDone,
    )
  }

  fun csvEscape(value: String): String {
    val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
    val escaped = value.replace("\"", "\"\"")
    return if (needsQuotes) "\"$escaped\"" else escaped
  }

  fun buildPaymentsCsv(state: CourseState): String {
    val sem = activeSemester(state)
    val sb = StringBuilder()
    sb.appendLine("LAPORAN PEMBAYARAN - ${csvEscape(sem?.nama.orEmpty())}")
    sb.appendLine("Nama Siswa,Kelas,Tagihan Semester,Total Dibayar,Sisa Tagihan,Status")
    val enrolled = state.s.filter { it.kelas.isNotBlank() }
    enrolled.forEach { s ->
      val kName = findKelas(state, s.kelas)?.nama.orEmpty()
      val bill = studentBill(state, s)
      val paid = studentPaid(state, s)
      val rem = studentRemaining(state, s)
      val status = when {
        rem == 0L -> "Lunas"
        paid > 0L -> "Mencicil"
        else -> "Belum bayar"
      }
      sb.appendLine(
        listOf(s.nama, kName, bill.toString(), paid.toString(), rem.toString(), status)
          .joinToString(",") { csvEscape(it) }
      )
    }
    sb.appendLine()
    sb.appendLine("RIWAYAT TRANSAKSI")
    sb.appendLine("Tanggal,Nama Siswa,Kelas,Jumlah,Keterangan")
    state.p.filter { it.sem == state.cur }.sortedByDescending { it.tgl }.forEach { p ->
      val student = findSiswa(state, p.siswa)
      val kName = student?.let { findKelas(state, it.kelas)?.nama }.orEmpty()
      sb.appendLine(
        listOf(p.tgl, student?.nama ?: "-", kName, p.jumlah.toString(), p.ket.ifBlank { "Pembayaran" })
          .joinToString(",") { csvEscape(it) }
      )
    }
    return sb.toString()
  }

  fun buildAttendanceCsv(state: CourseState, classId: String): String {
    val kelas = findKelas(state, classId)
    val sem = activeSemester(state)
    val students = state.s.filter { it.kelas == classId }
    val attendanceDates = state.a.filter { it.k == classId }.map { it.d }.distinct().sorted()
    val sb = StringBuilder()
    sb.appendLine("REKAP ABSENSI - ${csvEscape(kelas?.nama ?: "-")} (${csvEscape(sem?.nama.orEmpty())})")
    val header = listOf("Nama Siswa", "Total Hadir", "Total Pertemuan Tercatat", "Persentase") + attendanceDates
    sb.appendLine(header.joinToString(",") { csvEscape(it) })
    val recordsByDate = state.a.filter { it.k == classId }.associateBy { it.d }
    students.forEach { s ->
      var hadirCount = 0
      val marks =
        attendanceDates.map { d ->
          val present = recordsByDate[d]?.p?.contains(s.id) == true
          if (present) hadirCount++
          if (present) "Hadir" else "-"
        }
      val pct = if (attendanceDates.isNotEmpty()) "${(hadirCount * 100.0 / attendanceDates.size).roundToInt()}%" else "0%"
      val row = listOf(s.nama, hadirCount.toString(), attendanceDates.size.toString(), pct) + marks
      sb.appendLine(row.joinToString(",") { csvEscape(it) })
    }
    return sb.toString()
  }

  // Domain computations matching HTML logic 1-to-1
  fun activeSemester(state: CourseState): Semester? =
    state.sem.firstOrNull { it.id == state.cur } ?: state.sem.firstOrNull()

  fun findKelas(state: CourseState, id: String): Kelas? = state.k.firstOrNull { it.id == id }

  fun findSiswa(state: CourseState, id: String): Siswa? = state.s.firstOrNull { it.id == id }

  fun semesterPercent(sem: Semester?): Int {
    if (sem == null) return 0
    val a = parseIsoDate(sem.mulai)?.time ?: return 0
    val b = parseIsoDate(sem.selesai)?.time ?: return 0
    if (b <= a) return 0
    val n = System.currentTimeMillis()
    return (((n - a).toDouble() / (b - a).toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
  }

  fun studentBill(state: CourseState, s: Siswa): Long {
    val classFee = findKelas(state, s.kelas)?.biaya ?: 0L
    return max(0L, classFee - s.diskon)
  }

  fun studentPaid(state: CourseState, s: Siswa): Long =
    state.p.filter { it.siswa == s.id && it.sem == state.cur }.sumOf { it.jumlah }

  fun studentRemaining(state: CourseState, s: Siswa): Long =
    max(0L, studentBill(state, s) - studentPaid(state, s))

  fun modulesOf(state: CourseState, classId: String): List<Modul> =
    state.m.filter { it.k == classId }

  fun isModuleDone(state: CourseState, studentId: String, moduleId: String): Boolean =
    state.done[studentId]?.contains(moduleId) == true

  fun isModuleUnlocked(state: CourseState, studentId: String, modul: Modul): Boolean {
    val list = modulesOf(state, modul.k)
    val idx = list.indexOfFirst { it.id == modul.id }
    if (idx <= 0) return true
    return list.take(idx).all { isModuleDone(state, studentId, it.id) }
  }

  fun scheduleOf(state: CourseState, classId: String): List<Jadwal> =
    state.j
      .filter { it.k == classId && it.sem == state.cur }
      .sortedBy { "${it.tgl}${it.jam}" }

  fun moduleForMeeting(state: CourseState, meeting: Jadwal, activeIndex: Int): Modul? {
    val mods = modulesOf(state, meeting.k)
    return mods.firstOrNull { it.id == meeting.mod } ?: mods.getOrNull(activeIndex)
  }

  fun meetingTopic(state: CourseState, meeting: Jadwal, activeIndex: Int): String {
    if (meeting.topik.isNotBlank()) return meeting.topik
    val mod = moduleForMeeting(state, meeting, activeIndex)
    return mod?.judul?.takeIf { it.isNotBlank() } ?: "Pertemuan ${activeIndex + 1}"
  }

  fun moduleOnDate(state: CourseState, classId: String, dateIso: String): Modul? {
    val active = scheduleOf(state, classId).filter { it.st != "batal" }
    val idx = active.indexOfFirst { it.tgl == dateIso }
    if (idx < 0) return null
    return moduleForMeeting(state, active[idx], idx)
  }

  fun modulePracticeLabel(state: CourseState, modul: Modul, today: String = todayIso()): String {
    val active = scheduleOf(state, modul.k).filter { it.st != "batal" }
    val idx =
      active.indexOfFirst {
        val m = moduleForMeeting(state, it, active.indexOf(it))
        it.tgl >= today && m?.id == modul.id
      }
    if (idx < 0) return ""
    return "praktik ${tglID(active[idx].tgl)}"
  }

  fun laptopPlan(state: CourseState, classId: String): LaptopPlan? {
    val k = findKelas(state, classId) ?: return null
    val laptops = k.laptop
    val students = state.s.filter { it.kelas == classId }
    val count = students.size
    if (laptops < 1 || count <= laptops) return null
    return LaptopPlan(
      kelas = k,
      students = students,
      laptopCount = laptops,
      studentCount = count,
      mode = k.mode.ifBlank { "sesi" },
      durationMinutes = max(15, if (k.durasi > 0) k.durasi else 90),
      groupCount = ceil(count.toDouble() / laptops.toDouble()).toInt(),
    )
  }

  fun laptopSummary(state: CourseState, classId: String): String {
    val k = findKelas(state, classId) ?: return ""
    if (k.laptop <= 0) return ""
    val plan = laptopPlan(state, classId)
    val count = state.s.count { it.kelas == classId }
    if (plan == null) return "${k.laptop} laptop, cukup untuk $count siswa"
    val modeDesc =
      when (plan.mode) {
        "sesi" -> "${plan.groupCount} sesi per hari"
        "gilir" -> "${plan.groupCount} kelompok bergantian"
        else -> "dipakai bersama"
      }
    return "${plan.laptopCount} laptop untuk ${plan.studentCount} siswa · $modeDesc"
  }

  fun laptopMeetingText(
    state: CourseState,
    meeting: Jadwal,
    activeIndex: Int,
    studentId: String? = null,
  ): String {
    if (activeIndex < 0) return ""
    val plan = laptopPlan(state, meeting.k) ?: return ""
    val group =
      if (!studentId.isNullOrBlank()) {
        val sIdx = plan.students.indexOfFirst { it.id == studentId }
        if (sIdx >= 0) plan.groupOf(sIdx) else 0
      } else 0
    return when (plan.mode) {
      "sesi" ->
        if (!studentId.isNullOrBlank()) {
          "sesi ${addMinutes(meeting.jam, group * plan.durationMinutes)}–${addMinutes(meeting.jam, (group + 1) * plan.durationMinutes)}"
        } else {
          "${plan.groupCount} sesi sampai ${addMinutes(meeting.jam, plan.groupCount * plan.durationMinutes)}"
        }
      "gilir" -> {
        val turn = activeIndex % plan.groupCount
        if (!studentId.isNullOrBlank()) {
          if (turn == group) "giliranmu" else "giliran kelompok ${turn + 1}"
        } else {
          "Kelompok ${turn + 1}"
        }
      }
      else -> "${ceil(plan.studentCount.toDouble() / plan.laptopCount.toDouble()).toInt()} siswa per laptop"
    }
  }

  fun generateMeetings(kelas: Kelas, sem: Semester, count: Int): List<Jadwal> {
    val start = parseIsoDate(sem.mulai) ?: return emptyList()
    val end = parseIsoDate(sem.selesai) ?: return emptyList()
    val targetDayIdx = HARI_LIST.indexOf(kelas.hari)
    if (targetDayIdx < 0) return emptyList()

    val cal = Calendar.getInstance().apply { time = start }
    while (cal.get(Calendar.DAY_OF_WEEK) - 1 != targetDayIdx) {
      cal.add(Calendar.DAY_OF_MONTH, 1)
    }

    val result = mutableListOf<Jadwal>()
    var i = 0
    while (i < count && !cal.time.after(end)) {
      result.add(
        Jadwal(
          id = uid(),
          k = kelas.id,
          sem = sem.id,
          tgl = formatIsoDate(cal.time),
          jam = kelas.jam.ifBlank { "09:00" },
          topik = "",
          ruang = "",
          mod = "",
          st = "jadwal",
        )
      )
      cal.add(Calendar.DAY_OF_MONTH, 7)
      i++
    }
    return result
  }

  fun rekeningLabel(state: CourseState, rekId: String): String {
    val r = state.rek.firstOrNull { it.id == rekId } ?: return "–"
    return "${r.bank} ${r.no}"
  }

  fun rekeningLabel(rekList: List<Rekening>, rekId: String): String {
    val r = rekList.firstOrNull { it.id == rekId } ?: return "–"
    return "${r.bank} ${r.no}"
  }

  fun compressImageUriToDataUri(context: Context, uri: Uri, maxDim: Int = 900): String? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
          val original = BitmapFactory.decodeStream(stream) ?: return@runCatching null
          val scale = min(1f, maxDim.toFloat() / max(original.width, original.height).toFloat())
          val w = (original.width * scale).roundToInt().coerceAtLeast(1)
          val h = (original.height * scale).roundToInt().coerceAtLeast(1)
          val scaled =
            if (scale < 1f) Bitmap.createScaledBitmap(original, w, h, true) else original
          val out = ByteArrayOutputStream()
          scaled.compress(Bitmap.CompressFormat.JPEG, 65, out)
          if (scaled !== original) scaled.recycle()
          original.recycle()
          val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
          "data:image/jpeg;base64,$b64"
        }
      }
      .getOrNull()
  }

  fun decodeDataUriBitmap(dataUri: String): Bitmap? {
    if (dataUri.isBlank()) return null
    return runCatching {
        val base64 = dataUri.substringAfter("base64,", "")
        if (base64.isEmpty()) return null
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
      }
      .getOrNull()
  }
}
