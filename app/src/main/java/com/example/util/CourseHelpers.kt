package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.data.model.Absensi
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

  sealed interface VideoEmbedTarget {
    data class Iframe(val embedUrl: String, val providerLabel: String) : VideoEmbedTarget
    data class DirectVideo(val mediaUrl: String) : VideoEmbedTarget
  }

  fun youtubeId(url: String?): String? {
    if (url.isNullOrBlank()) return null
    val match = Regex("(?:youtu\\.be/|v=|embed/|shorts/)([\\w-]{11})").find(url)
    return match?.groupValues?.getOrNull(1)
  }

  fun resolveVideoEmbed(rawUrl: String?): VideoEmbedTarget? {
    val trimmed = rawUrl?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    val hasScheme = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:").containsMatchIn(trimmed)
    val normalized =
      when {
        trimmed.startsWith("http://", ignoreCase = true) ||
          trimmed.startsWith("https://", ignoreCase = true) -> trimmed
        hasScheme -> return null
        else -> "https://$trimmed"
      }

    val yt = youtubeId(normalized)
    if (yt != null) {
      return VideoEmbedTarget.Iframe(
        embedUrl = "https://www.youtube-nocookie.com/embed/$yt?rel=0&playsinline=1&modestbranding=1",
        providerLabel = "Video YouTube ($yt)",
      )
    }

    val driveId =
      Regex("drive\\.google\\.com/(?:file/d/|open\\?id=)([a-zA-Z0-9_-]+)", RegexOption.IGNORE_CASE)
        .find(normalized)
        ?.groupValues
        ?.getOrNull(1)
    if (driveId != null) {
      return VideoEmbedTarget.Iframe(
        embedUrl = "https://drive.google.com/file/d/$driveId/preview",
        providerLabel = "Video Google Drive",
      )
    }

    val vimeoId =
      Regex("(?:player\\.)?vimeo\\.com/(?:video/)?(\\d+)", RegexOption.IGNORE_CASE)
        .find(normalized)
        ?.groupValues
        ?.getOrNull(1)
    if (vimeoId != null) {
      return VideoEmbedTarget.Iframe(
        embedUrl = "https://player.vimeo.com/video/$vimeoId",
        providerLabel = "Video Vimeo",
      )
    }

    if (Regex("\\.(mp4|webm|m3u8|mov|ogg)(?:\\?|#|$)", RegexOption.IGNORE_CASE).containsMatchIn(normalized)) {
      return VideoEmbedTarget.DirectVideo(mediaUrl = normalized)
    }

    return null
  }

  fun isSafeExternalUrlInput(raw: String): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return false
    if (trimmed.any { it.isWhitespace() }) return false
    val schemeMatch = Regex("^([a-zA-Z][a-zA-Z0-9+.-]*):").find(trimmed)
    if (schemeMatch != null) {
      val scheme = schemeMatch.groupValues[1].lowercase(Locale.US)
      if (scheme != "http" && scheme != "https") return false
      val afterScheme = trimmed.substring(schemeMatch.value.length)
      if (!afterScheme.startsWith("//")) return false
      val host = afterScheme.drop(2).substringBefore('/').substringBefore('?').substringBefore('#')
      return host.isNotBlank() && !host.startsWith('.')
    }
    return trimmed.contains('.')
  }

  fun htmlEscapeAttr(value: String): String =
    value
      .replace("&", "&amp;")
      .replace("\"", "&quot;")
      .replace("'", "&#39;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")

  private val DANGEROUS_BLOCK_TAG_REGEX =
    Regex("<(script|iframe|frame|frameset|object|embed|applet)\\b[^>]*>[\\s\\S]*?</\\1\\s*>", RegexOption.IGNORE_CASE)
  private val DANGEROUS_SELF_OR_UNCLOSED_TAG_REGEX =
    Regex("<(?:script|iframe|frame|frameset|object|embed|applet|base)\\b[^>]*>", RegexOption.IGNORE_CASE)
  private val META_REFRESH_REGEX =
    Regex("<meta\\b[^>]*http-equiv\\s*=\\s*[\"']?\\s*refresh\\b[^>]*>", RegexOption.IGNORE_CASE)
  private val ANY_HTML_TAG_REGEX = Regex("<([a-zA-Z][a-zA-Z0-9:-]*)([^>]*)>")
  private val INLINE_EVENT_ATTR_REGEX =
    Regex("\\s+on[a-zA-Z]+\\s*=\\s*(?:\"[^\"]*\"|'[^']*'|[^\\s>]+)", RegexOption.IGNORE_CASE)
  private val DANGEROUS_URI_ATTR_REGEX =
    Regex(
      "(href|src|action|formaction|poster)\\s*=\\s*([\"']?)\\s*(?:javascript|vbscript|data\\s*:\\s*text/html)\\s*:[^\"'>\\s]*\\2",
      RegexOption.IGNORE_CASE,
    )

  fun sanitizeModuleHtml(raw: String): String {
    if (raw.isBlank()) return raw
    var cleaned = DANGEROUS_BLOCK_TAG_REGEX.replace(raw, "")
    cleaned = DANGEROUS_SELF_OR_UNCLOSED_TAG_REGEX.replace(cleaned, "")
    cleaned = META_REFRESH_REGEX.replace(cleaned, "")
    return ANY_HTML_TAG_REGEX.replace(cleaned) { match ->
      val tagName = match.groupValues[1]
      var attrs = match.groupValues[2]
      attrs = INLINE_EVENT_ATTR_REGEX.replace(attrs, "")
      attrs = DANGEROUS_URI_ATTR_REGEX.replace(attrs) { attrMatch ->
        val attr = attrMatch.groupValues[1]
        val quote = attrMatch.groupValues[2]
        "$attr=$quote#$quote"
      }
      "<$tagName$attrs>"
    }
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

  fun deleteStudentCleanup(state: CourseState, studentId: String): CourseState {
    return state.copy(
      s = state.s.filterNot { it.id == studentId },
      p = state.p.filterNot { it.siswa == studentId },
      kf = state.kf.filterNot { it.siswa == studentId },
      a = state.a.map { a ->
        if (studentId in a.p) a.copy(p = a.p.filterNot { it == studentId }) else a
      },
      done = state.done - studentId,
    )
  }

  fun isDuplicateStudentPhone(
    state: CourseState,
    phone: String,
    excludeStudentId: String? = null,
  ): Boolean {
    val normalized = normalizeWhatsAppPhone(phone)
    if (normalized.isBlank()) return false
    return state.s.any { it.id != excludeStudentId && normalizeWhatsAppPhone(it.hp) == normalized }
  }

  fun usedClassSeats(
    state: CourseState,
    classId: String,
    excludeStudentId: String? = null,
  ): Int {
    if (classId.isBlank()) return 0
    return state.s.count { it.kelas == classId && it.id != excludeStudentId }
  }

  fun belongsToActiveSemester(state: CourseState, absensi: Absensi): Boolean {
    if (absensi.sem.isNotBlank()) return absensi.sem == state.cur
    if (state.cur.isBlank()) return true
    val active = activeSemester(state) ?: return true
    if (state.sem.size <= 1) return true
    if (active.mulai.isNotBlank() && active.selesai.isNotBlank() && absensi.d.isNotBlank()) {
      return absensi.d >= active.mulai && absensi.d <= active.selesai
    }
    return false
  }

  fun attendanceOf(state: CourseState, classId: String): List<Absensi> =
    state.a.filter { it.k == classId && belongsToActiveSemester(state, it) }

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
    val semAttendance = attendanceOf(state, classId)
    val attendanceDates = semAttendance.map { it.d }.distinct().sorted()
    val sb = StringBuilder()
    sb.appendLine("REKAP ABSENSI - ${csvEscape(kelas?.nama ?: "-")} (${csvEscape(sem?.nama.orEmpty())})")
    val header = listOf("Nama Siswa", "Total Hadir", "Total Pertemuan Tercatat", "Persentase") + attendanceDates
    sb.appendLine(header.joinToString(",") { csvEscape(it) })
    val recordsByDate = semAttendance.associateBy { it.d }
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
    if (isModuleDone(state, studentId, modul.id)) return true
    return isModuleDone(state, studentId, list[idx - 1].id)
  }

  enum class ModuleFieldError { CLASS, JUDUL, LINK, PDF_FILE, ISI }

  data class ModuleValidationResult(val field: ModuleFieldError, val message: String)

  fun validateModuleInput(
    classId: String,
    tipe: String,
    judul: String,
    isi: String,
    link: String,
    fileData: String,
  ): ModuleValidationResult? {
    if (classId.isBlank()) {
      return ModuleValidationResult(ModuleFieldError.CLASS, "Buat kelas terlebih dahulu sebelum menambah modul")
    }
    if (judul.isBlank()) {
      return ModuleValidationResult(ModuleFieldError.JUDUL, "Judul modul wajib diisi")
    }
    val cleanLink = link.trim()
    if (cleanLink.isNotBlank() && !isSafeExternalUrlInput(cleanLink)) {
      return ModuleValidationResult(ModuleFieldError.LINK, "Tautan URL tidak valid (gunakan http:// atau https://)")
    }
    return when (tipe) {
      "video" -> {
        if (cleanLink.isBlank()) {
          ModuleValidationResult(ModuleFieldError.LINK, "Tautan video wajib diisi")
        } else {
          null
        }
      }
      "pdf" -> {
        if (fileData.isBlank() && cleanLink.isBlank()) {
          ModuleValidationResult(ModuleFieldError.PDF_FILE, "Pilih file PDF atau isi tautan PDF eksternal")
        } else {
          null
        }
      }
      "html" -> {
        if (isi.isBlank() && cleanLink.isBlank()) {
          ModuleValidationResult(ModuleFieldError.ISI, "Kode HTML materi atau tautan pendukung wajib diisi")
        } else {
          null
        }
      }
      else -> {
        if (isi.isBlank() && cleanLink.isBlank()) {
          ModuleValidationResult(ModuleFieldError.ISI, "Isi materi teks atau tautan pendukung wajib diisi")
        } else {
          null
        }
      }
    }
  }

  fun validateStudentPinChange(oldPin: String, newPin: String, confirmPin: String): String? {
    val cleanOld = oldPin.trim()
    val cleanNew = newPin.trim()
    val cleanConfirm = confirmPin.trim()
    if (cleanOld.isEmpty()) return "Isi PIN lama Anda"
    if (!Regex("^[0-9]{4,6}$").matches(cleanNew)) return "PIN baru harus 4 sampai 6 digit angka"
    if (cleanNew == cleanOld) return "PIN baru harus berbeda dari PIN lama"
    if (cleanNew != cleanConfirm) return "Konfirmasi PIN baru tidak cocok"
    return null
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

  private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
    if (maxDim <= 0) return 1
    val maxSide = max(width, height)
    if (maxSide <= maxDim) return 1
    var sampleSize = 1
    while ((maxSide / sampleSize) > maxDim * 2) {
      sampleSize *= 2
    }
    if ((maxSide / sampleSize) > maxDim) {
      sampleSize *= 2
    }
    return sampleSize.coerceAtLeast(1)
  }

  fun compressImageUriToDataUri(context: Context, uri: Uri, maxDim: Int = 900): String? {
    return runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val sampleSize =
          if (boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) {
            calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDim)
          } else {
            1
          }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        context.contentResolver.openInputStream(uri)?.use { stream ->
          val original = BitmapFactory.decodeStream(stream, null, decodeOpts) ?: return@runCatching null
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

  fun decodeDataUriBitmap(dataUri: String, maxDim: Int = 1080): Bitmap? {
    if (dataUri.isBlank()) return null
    return runCatching {
        val base64 = dataUri.substringAfter("base64,", "")
        if (base64.isEmpty()) return null
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
        val sampleSize =
          if (boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) {
            calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDim)
          } else {
            1
          }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
      }
      .getOrNull()
  }
}
