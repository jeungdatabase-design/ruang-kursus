package com.example

import com.example.data.model.Absensi
import com.example.data.model.CourseState
import com.example.data.model.Jadwal
import com.example.data.model.Kelas
import com.example.data.model.Modul
import com.example.data.model.Pembayaran
import com.example.data.model.RowPayload
import com.example.data.model.Semester
import com.example.data.model.Siswa
import com.example.data.repository.ThreeWaySyncMerger
import com.example.util.CourseHelpers
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun multiInstructorParsingAndFormatting_worksCorrectly() {
    assertEquals(listOf("Budi", "Sari", "Andi"), CourseHelpers.parseInstructors("Budi, Sari; Andi"))
    assertEquals("Budi, Sari", CourseHelpers.formatInstructors(listOf(" Budi ", "", "Sari ")))
    assertEquals("Instruktur", CourseHelpers.formatInstructors(listOf("", "   ")))
  }

  @Test
  fun multiWaPhoneSlotsAndCleanup_worksCorrectly() {
    assertEquals(emptyList<String>(), CourseHelpers.parseWaPhoneSlots(""))
    assertEquals(listOf("08111", "", "08222"), CourseHelpers.parseWaPhoneSlots("08111,, 08222"))
    assertEquals("08111,08222", CourseHelpers.cleanWaPhoneCsv("08111, , 08222; "))
  }

  @Test
  fun phoneValidationAndTestParsing_worksCorrectly() {
    assertEquals(listOf("0812345678", "62899999999"), CourseHelpers.parseTestPhones("0812345678, 62899999999;"))
    assertTrue(CourseHelpers.isValidPhoneDigits("0812-3456-78"))
    assertFalse(CourseHelpers.isValidPhoneDigits("08123"))
  }

  @Test
  fun allInstructorsAndFilter_worksCorrectly() {
    val state =
      CourseState(
        k =
          listOf(
            Kelas(id = "k1", nama = "Office", ins = "Budi, Sari"),
            Kelas(id = "k2", nama = "Desain", ins = "Sari, Andi"),
          )
      )
    assertEquals(listOf("Andi", "Budi", "Sari"), CourseHelpers.allInstructors(state))
    assertTrue(CourseHelpers.classHasInstructor(state.k[0], "sari"))
    assertFalse(CourseHelpers.classHasInstructor(state.k[0], "Andi"))
    assertTrue(CourseHelpers.classHasInstructor(state.k[0], ""))
  }

  @Test
  fun deleteClassCleanup_removesOrphanRecordsAndPreservesOthers() {
    val state =
      CourseState(
        k = listOf(Kelas(id = "k1", nama = "A"), Kelas(id = "k2", nama = "B")),
        m = listOf(Modul(id = "m1", k = "k1"), Modul(id = "m2", k = "k2")),
        j = listOf(Jadwal(id = "j1", k = "k1"), Jadwal(id = "j2", k = "k2")),
        a = listOf(Absensi(d = "2026-05-01", k = "k1", p = listOf("s1")), Absensi(d = "2026-05-01", k = "k2", p = listOf("s2"))),
        s = listOf(Siswa(id = "s1", nama = "Ani", kelas = "k1"), Siswa(id = "s2", nama = "Beni", kelas = "k2")),
        done = mapOf("s1" to listOf("m1", "m2"), "s2" to listOf("m2")),
      )
    val cleaned = CourseHelpers.deleteClassCleanup(state, "k1")
    assertEquals(listOf("k2"), cleaned.k.map { it.id })
    assertEquals(listOf("m2"), cleaned.m.map { it.id })
    assertEquals(listOf("j2"), cleaned.j.map { it.id })
    assertEquals(listOf("k2"), cleaned.a.map { it.k })
    assertEquals("", cleaned.s.first { it.id == "s1" }.kelas)
    assertEquals("k2", cleaned.s.first { it.id == "s2" }.kelas)
    assertEquals(listOf("m2"), cleaned.done["s1"])
    assertEquals(listOf("m2"), cleaned.done["s2"])
  }

  @Test
  fun billingCalculationsAndSequentialModules_workCorrectly() {
    val state =
      CourseState(
        sem = listOf(Semester(id = "sem1", nama = "Genap 2026")),
        cur = "sem1",
        k = listOf(Kelas(id = "k1", nama = "Web", biaya = 1_500_000L)),
        s = listOf(Siswa(id = "s1", nama = "Dina", kelas = "k1", diskon = 250_000L)),
        p = listOf(Pembayaran(id = "p1", siswa = "s1", sem = "sem1", jumlah = 500_000L, tgl = "2026-05-02")),
        m = listOf(Modul(id = "m1", k = "k1"), Modul(id = "m2", k = "k1"), Modul(id = "m3", k = "k1")),
        done = mapOf("s1" to listOf("m1")),
      )
    val student = state.s.first()
    assertEquals(1_250_000L, CourseHelpers.studentBill(state, student))
    assertEquals(500_000L, CourseHelpers.studentPaid(state, student))
    assertEquals(750_000L, CourseHelpers.studentRemaining(state, student))

    assertTrue(CourseHelpers.isModuleUnlocked(state, "s1", state.m[0]))
    assertTrue(CourseHelpers.isModuleUnlocked(state, "s1", state.m[1]))
    assertFalse(CourseHelpers.isModuleUnlocked(state, "s1", state.m[2]))
  }

  @Test
  fun csvEscapingAndGeneration_worksCorrectly() {
    assertEquals("\"Halo, \"\"Dunia\"\"\"", CourseHelpers.csvEscape("Halo, \"Dunia\""))
    val state =
      CourseState(
        sem = listOf(Semester(id = "sem1", nama = "Genap 2026")),
        cur = "sem1",
        k = listOf(Kelas(id = "k1", nama = "Web, Dasar", biaya = 1_000_000L)),
        s = listOf(Siswa(id = "s1", nama = "Dina", kelas = "k1")),
        p = listOf(Pembayaran(id = "p1", siswa = "s1", sem = "sem1", jumlah = 1_000_000L, tgl = "2026-05-02", ket = "Lunas")),
        a = listOf(Absensi(d = "2026-05-02", k = "k1", p = listOf("s1")), Absensi(d = "2026-05-09", k = "k1", p = emptyList())),
      )
    val payCsv = CourseHelpers.buildPaymentsCsv(state)
    assertTrue(payCsv.contains("Dina,\"Web, Dasar\",1000000,1000000,0,Lunas"))
    assertTrue(payCsv.contains("2026-05-02,Dina,\"Web, Dasar\",1000000,Lunas"))

    val attCsv = CourseHelpers.buildAttendanceCsv(state, "k1")
    assertTrue(attCsv.contains("Dina,1,2,50%,Hadir,-"))
  }

  @Test
  fun welcomeWaHelpers_formatPinMessageAndUrlCorrectly() {
    assertEquals("7890", CourseHelpers.effectiveStudentPin("081234567890", ""))
    assertEquals("5544", CourseHelpers.effectiveStudentPin("081234567890", "5544"))

    val msg =
      CourseHelpers.formatWelcomeWaMessage(
        template = "Halo {nama} ({kelas}) user {username} pin {pin} app {link}",
        studentName = "Sinta",
        usernamePhone = "081234567890",
        pin = "",
        className = "Desain Grafis",
        downloadLink = "https://contoh.id/app.apk",
      )
    assertEquals(
      "Halo Sinta (Desain Grafis) user 081234567890 pin 7890 app https://contoh.id/app.apk",
      msg,
    )

    val url = CourseHelpers.buildWhatsAppUrl("0812-3456-7890", "Halo Sinta!")
    assertTrue(url.startsWith("https://wa.me/6281234567890?text="))
    assertTrue(url.contains("Halo%20Sinta%21"))
  }

  @Test
  fun semesterScopedAttendance_filtersLegacyAndExplicitSemestersCorrectly() {
    val state =
      CourseState(
        sem =
          listOf(
            Semester(id = "sem1", nama = "Smt 1", mulai = "2026-01-01", selesai = "2026-06-30"),
            Semester(id = "sem2", nama = "Smt 2", mulai = "2026-07-01", selesai = "2026-12-31"),
          ),
        cur = "sem2",
        k = listOf(Kelas(id = "k1", nama = "Office")),
        s = listOf(Siswa(id = "s1", nama = "Budi", kelas = "k1")),
        a =
          listOf(
            Absensi(d = "2026-02-10", k = "k1", sem = "sem1", p = listOf("s1")),
            Absensi(d = "2026-03-10", k = "k1", sem = "", p = listOf("s1")), // legacy in sem1 date range
            Absensi(d = "2026-07-15", k = "k1", sem = "sem2", p = listOf("s1")),
          ),
      )

    val sem2Att = CourseHelpers.attendanceOf(state, "k1")
    assertEquals(listOf("2026-07-15"), sem2Att.map { it.d })

    val sem1Att = CourseHelpers.attendanceOf(state.copy(cur = "sem1"), "k1")
    assertEquals(listOf("2026-02-10", "2026-03-10"), sem1Att.map { it.d })

    val csv = CourseHelpers.buildAttendanceCsv(state, "k1")
    assertTrue(csv.contains("2026-07-15"))
    assertFalse(csv.contains("2026-02-10"))
    assertFalse(csv.contains("2026-03-10"))
  }

  @Test
  fun deleteStudentCleanup_andPhoneAndQuotaValidation_workCorrectly() {
    val state =
      CourseState(
        k = listOf(Kelas(id = "k1", nama = "Web", kuota = 2)),
        s =
          listOf(
            Siswa(id = "s1", nama = "Ani", hp = "08123456789", kelas = "k1"),
            Siswa(id = "s2", nama = "Budi", hp = "08987654321", kelas = "k1"),
          ),
        p = listOf(Pembayaran(id = "p1", siswa = "s1", sem = "sem1", jumlah = 500_000L)),
        kf = listOf(com.example.data.model.Konfirmasi(id = "kf1", siswa = "s1", sem = "sem1", jumlah = 500_000L)),
        a = listOf(Absensi(d = "2026-07-15", k = "k1", sem = "sem1", p = listOf("s1", "s2"))),
        done = mapOf("s1" to listOf("m1"), "s2" to listOf("m1")),
      )

    assertTrue(CourseHelpers.isDuplicateStudentPhone(state, "628123456789"))
    assertFalse(CourseHelpers.isDuplicateStudentPhone(state, "628123456789", excludeStudentId = "s1"))
    assertEquals(2, CourseHelpers.usedClassSeats(state, "k1"))
    assertEquals(1, CourseHelpers.usedClassSeats(state, "k1", excludeStudentId = "s1"))

    val cleaned = CourseHelpers.deleteStudentCleanup(state, "s1")
    assertEquals(listOf("s2"), cleaned.s.map { it.id })
    assertTrue(cleaned.p.isEmpty())
    assertTrue(cleaned.kf.isEmpty())
    assertEquals(listOf("s2"), cleaned.a.first().p)
    assertFalse(cleaned.done.containsKey("s1"))
  }

  @Test
  fun sanitizeModuleHtml_removesDangerousTagsAndAttributesPreservingSafeContent() {
    val raw =
      """
      <h2>Judul Materi</h2>
      <p>Belajar onClick = 1 dan action = 2 dengan aman.</p>
      <script>alert('xss')</script>
      <iframe src="https://evil.example"></iframe>
      <object data="x"></object>
      <embed src="y">
      <meta http-equiv="refresh" content="0;url=https://evil.example">
      <a href="javascript:alert(1)" onclick="hack()">Klik</a>
      <img src="data:image/png;base64,iVBORw0KGgo=" onerror="alert(2)">
      """.trimIndent()
    val sanitized = CourseHelpers.sanitizeModuleHtml(raw)
    assertTrue(sanitized.contains("<h2>Judul Materi</h2>"))
    assertTrue(sanitized.contains("Belajar onClick = 1 dan action = 2 dengan aman."))
    assertTrue(sanitized.contains("data:image/png;base64,iVBORw0KGgo="))
    assertFalse(sanitized.contains("<script", ignoreCase = true))
    assertFalse(sanitized.contains("<iframe", ignoreCase = true))
    assertFalse(sanitized.contains("<object", ignoreCase = true))
    assertFalse(sanitized.contains("<embed", ignoreCase = true))
    assertFalse(sanitized.contains("http-equiv", ignoreCase = true))
    assertFalse(sanitized.contains("onclick=", ignoreCase = true))
    assertFalse(sanitized.contains("onerror=", ignoreCase = true))
    assertFalse(sanitized.contains("javascript:", ignoreCase = true))
    assertTrue(sanitized.contains("href=\"#\""))
  }

  @Test
  fun incrementalSerializeStateToRows_matchesFullSerializationAndReusesUnchangedRows() {
    val api = com.example.data.remote.SupabaseClient()
    val mod1 = Modul(id = "m1", k = "k1", tipe = "pdf", judul = "Bab 1", file = "data:application/pdf;base64,AAA")
    val mod2 = Modul(id = "m2", k = "k1", tipe = "teks", judul = "Bab 2", isi = "Materi")
    val state1 =
      CourseState(
        sem = listOf(Semester(id = "sem1", nama = "Smt 1")),
        cur = "sem1",
        k = listOf(Kelas(id = "k1", nama = "Office")),
        s = listOf(Siswa(id = "s1", nama = "Ani", kelas = "k1")),
        m = listOf(mod1, mod2),
        done = mapOf("s1" to listOf("m1")),
      )
    val rows1 = api.serializeStateToRows(state1)

    val state2 =
      state1.copy(
        m = listOf(mod2, mod1), // swapped positions, unchanged object refs
        s = listOf(state1.s[0].copy(nama = "Ani Baru")), // edited 1 student
      )
    val incremental = api.serializeStateToRows(state2, prevState = state1, prevRows = rows1)
    val full = api.serializeStateToRows(state2)

    assertEquals(full, incremental)
    assertTrue(incremental["k|k1"] === rows1["k|k1"])
    assertTrue(incremental["done|s1"] === rows1["done|s1"])
    assertEquals(rows1["m|m1"]!!.dataJson, incremental["m|m1"]!!.dataJson)
    assertEquals(1, incremental["m|m1"]!!.pos)
    assertEquals(0, incremental["m|m2"]!!.pos)
    assertTrue(incremental["s|s1"]!!.dataJson.contains("Ani Baru"))
  }

  @Test
  fun resolveVideoEmbed_detectsYouTubeDriveVimeoDirectAndRejectsUnsafeSchemes() {
    val yt = CourseHelpers.resolveVideoEmbed("https://youtu.be/dQw4w9WgXcQ")
    assertTrue(yt is CourseHelpers.VideoEmbedTarget.Iframe)
    assertEquals(
      "https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ?rel=0&playsinline=1&modestbranding=1",
      (yt as CourseHelpers.VideoEmbedTarget.Iframe).embedUrl,
    )

    val ytShorts = CourseHelpers.resolveVideoEmbed("youtube.com/shorts/abcDEF12345")
    assertTrue(ytShorts is CourseHelpers.VideoEmbedTarget.Iframe)
    assertTrue((ytShorts as CourseHelpers.VideoEmbedTarget.Iframe).embedUrl.contains("/embed/abcDEF12345"))

    val drive = CourseHelpers.resolveVideoEmbed("https://drive.google.com/file/d/1aBcDeFgHiJkLm/view?usp=sharing")
    assertTrue(drive is CourseHelpers.VideoEmbedTarget.Iframe)
    assertEquals("https://drive.google.com/file/d/1aBcDeFgHiJkLm/preview", (drive as CourseHelpers.VideoEmbedTarget.Iframe).embedUrl)

    val vimeo = CourseHelpers.resolveVideoEmbed("https://vimeo.com/123456789")
    assertTrue(vimeo is CourseHelpers.VideoEmbedTarget.Iframe)
    assertEquals("https://player.vimeo.com/video/123456789", (vimeo as CourseHelpers.VideoEmbedTarget.Iframe).embedUrl)

    val mp4 = CourseHelpers.resolveVideoEmbed("https://cdn.example.com/kelas/materi.mp4?token=1")
    assertTrue(mp4 is CourseHelpers.VideoEmbedTarget.DirectVideo)

    assertEquals(null, CourseHelpers.resolveVideoEmbed("javascript:alert(1)"))
    assertEquals(null, CourseHelpers.resolveVideoEmbed("https://example.com/halaman-artikel"))
    assertEquals("&lt;a&amp;&quot;&gt;", CourseHelpers.htmlEscapeAttr("<a&\">"))
  }

  @Test
  fun isSafeExternalUrlInput_acceptsHttpHttpsDomainsAndRejectsUnsafeSchemes() {
    assertTrue(CourseHelpers.isSafeExternalUrlInput("https://youtu.be/dQw4w9WgXcQ"))
    assertTrue(CourseHelpers.isSafeExternalUrlInput("http://contoh.id/materi.pdf"))
    assertTrue(CourseHelpers.isSafeExternalUrlInput("drive.google.com/file/d/abc/view"))
    assertFalse(CourseHelpers.isSafeExternalUrlInput(""))
    assertFalse(CourseHelpers.isSafeExternalUrlInput("   "))
    assertFalse(CourseHelpers.isSafeExternalUrlInput("javascript:alert(1)"))
    assertFalse(CourseHelpers.isSafeExternalUrlInput("vbscript:msgbox(1)"))
    assertFalse(CourseHelpers.isSafeExternalUrlInput("data:text/html,<script>alert(1)</script>"))
    assertFalse(CourseHelpers.isSafeExternalUrlInput("file:///etc/passwd"))
    assertFalse(CourseHelpers.isSafeExternalUrlInput("https://contoh.id/materi dengan spasi"))
  }

  @Test
  fun threeWaySyncMerger_preservesConcurrentEditsAcrossDifferentRowsAndMergesAttendanceAndDoneSets() {
    val baseAtt = RowPayload("a", "2026-05-01|k1", 0, """{"sem":"sem1","p":["s1","s2"]}""")
    val baseDone = RowPayload("done", "s1", 0, """["m1"]""")
    val baseStudent = RowPayload("s", "s1", 0, """{"nama":"Ani","hp":"081"}""")
    val baseOtherStudent = RowPayload("s", "s2", 1, """{"nama":"Budi","hp":"082"}""")
    val base =
      mapOf(
        "a|2026-05-01|k1" to baseAtt,
        "done|s1" to baseDone,
        "s|s1" to baseStudent,
        "s|s2" to baseOtherStudent,
      )

    // Device A (local): removed s2, added s3 in attendance; completed m2; edited s1; added new payment p1
    val local =
      mapOf(
        "a|2026-05-01|k1" to RowPayload("a", "2026-05-01|k1", 0, """{"sem":"sem1","p":["s1","s3"]}"""),
        "done|s1" to RowPayload("done", "s1", 0, """["m1","m2"]"""),
        "s|s1" to RowPayload("s", "s1", 0, """{"nama":"Ani Update","hp":"081"}"""),
        "s|s2" to baseOtherStudent,
        "p|p1" to RowPayload("p", "p1", 0, """{"siswa":"s1","jumlah":500000}"""),
      )

    // Device B (server): added s4 in attendance; completed m3; edited s2; added confirmation kf1
    val server =
      mapOf(
        "a|2026-05-01|k1" to RowPayload("a", "2026-05-01|k1", 0, """{"sem":"sem1","p":["s1","s2","s4"]}"""),
        "done|s1" to RowPayload("done", "s1", 0, """["m1","m3"]"""),
        "s|s1" to baseStudent,
        "s|s2" to RowPayload("s", "s2", 1, """{"nama":"Budi Santoso","hp":"082"}"""),
        "kf|kf1" to RowPayload("kf", "kf1", 0, """{"siswa":"s2","st":"menunggu"}"""),
      )

    val result = ThreeWaySyncMerger.merge(baseRows = base, localRows = local, serverRows = server)

    // Disjoint edits preserved on both sides
    assertEquals("""{"nama":"Ani Update","hp":"081"}""", result.mergedRows["s|s1"]?.dataJson)
    assertEquals("""{"nama":"Budi Santoso","hp":"082"}""", result.mergedRows["s|s2"]?.dataJson)
    assertTrue(result.mergedRows.containsKey("p|p1"))
    assertTrue(result.mergedRows.containsKey("kf|kf1"))

    // 3-way set merge for attendance: s2 removed locally stays removed; s3 (local add) and s4 (remote add) both present
    val moshi = Moshi.Builder().build()
    val mapAdapter =
      moshi.adapter<Map<String, Any?>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
      )
    val listAdapter =
      moshi.adapter<List<String>>(
        Types.newParameterizedType(List::class.java, String::class.java)
      )
    val mergedAttMap = mapAdapter.fromJson(result.mergedRows["a|2026-05-01|k1"]!!.dataJson)!!
    assertEquals(listOf("s1", "s4", "s3"), mergedAttMap["p"])

    // 3-way set merge for done: both m2 (local) and m3 (remote) preserved
    val mergedDoneList = listAdapter.fromJson(result.mergedRows["done|s1"]!!.dataJson)!!
    assertEquals(listOf("m1", "m3", "m2"), mergedDoneList)

    // Changes to push contain only local/merged writes, NOT untouched server rows like s|s2 or kf|kf1
    val pushKeys = result.changesToPush.map { "${it.kind}|${it.id}" }.toSet()
    assertEquals(setOf("a|2026-05-01|k1", "done|s1", "s|s1", "p|p1"), pushKeys)
    assertEquals(2, result.remoteMergedCount) // s|s2 and kf|kf1
    assertEquals(2, result.conflictCount) // a|2026-05-01|k1 and done|s1
  }

  @Test
  fun isModuleUnlocked_preservesCompletedAndNextAfterReorderAndMidInsert() {
    val m1 = Modul(id = "m1", k = "k1", judul = "Dasar")
    val m2 = Modul(id = "m2", k = "k1", judul = "Menengah")
    val m3 = Modul(id = "m3", k = "k1", judul = "Lanjut")
    val inserted = Modul(id = "m_new", k = "k1", judul = "Pengantar Tambahan")

    // Case 1: Admin inserts m_new at position 0 after student finished m1
    val afterInsertBeforeDone =
      CourseState(
        m = listOf(inserted, m1, m2, m3),
        done = mapOf("s1" to listOf("m1")),
      )
    assertTrue(CourseHelpers.isModuleUnlocked(afterInsertBeforeDone, "s1", inserted))
    assertTrue(CourseHelpers.isModuleUnlocked(afterInsertBeforeDone, "s1", m1)) // already done stays unlocked
    assertTrue(CourseHelpers.isModuleUnlocked(afterInsertBeforeDone, "s1", m2)) // predecessor m1 is done -> unlocked
    assertFalse(CourseHelpers.isModuleUnlocked(afterInsertBeforeDone, "s1", m3)) // predecessor m2 not done yet

    // Case 2: Admin moves finished module m1 behind undone module m2
    val afterSwap =
      CourseState(
        m = listOf(m2, m1, m3),
        done = mapOf("s1" to listOf("m1")),
      )
    assertTrue(CourseHelpers.isModuleUnlocked(afterSwap, "s1", m2)) // index 0 always unlocked
    assertTrue(CourseHelpers.isModuleUnlocked(afterSwap, "s1", m1)) // finished module stays unlocked
    assertTrue(CourseHelpers.isModuleUnlocked(afterSwap, "s1", m3)) // predecessor m1 is done -> unlocked
  }

  @Test
  fun validateModuleInput_andStudentPinChange_enforceRulesCorrectly() {
    assertEquals(
      CourseHelpers.ModuleFieldError.ISI,
      CourseHelpers.validateModuleInput("k1", "teks", "Bab 1", "", "", "")?.field,
    )
    assertEquals(
      CourseHelpers.ModuleFieldError.ISI,
      CourseHelpers.validateModuleInput("k1", "html", "Bab 1", "   ", "", "")?.field,
    )
    assertEquals(
      CourseHelpers.ModuleFieldError.LINK,
      CourseHelpers.validateModuleInput("k1", "video", "Video 1", "Catatan", "", "")?.field,
    )
    assertEquals(
      CourseHelpers.ModuleFieldError.LINK,
      CourseHelpers.validateModuleInput("k1", "video", "Video 1", "", "javascript:alert(1)", "")?.field,
    )
    assertEquals(
      CourseHelpers.ModuleFieldError.PDF_FILE,
      CourseHelpers.validateModuleInput("k1", "pdf", "PDF 1", "Ringkasan", "", "")?.field,
    )
    assertEquals(null, CourseHelpers.validateModuleInput("k1", "teks", "Bab 1", "Materi ringkas", "", ""))
    assertEquals(null, CourseHelpers.validateModuleInput("k1", "teks", "Bab 1", "", "https://contoh.id/catatan", ""))
    assertEquals(null, CourseHelpers.validateModuleInput("k1", "video", "Video 1", "", "https://youtu.be/dQw4w9WgXcQ", ""))
    assertEquals(null, CourseHelpers.validateModuleInput("k1", "pdf", "PDF 1", "", "", "data:application/pdf;base64,JVBERi0="))

    assertTrue(CourseHelpers.validateStudentPinChange("", "1234", "1234") != null)
    assertTrue(CourseHelpers.validateStudentPinChange("1234", "12", "12") != null)
    assertTrue(CourseHelpers.validateStudentPinChange("1234", "1234", "1234") != null)
    assertTrue(CourseHelpers.validateStudentPinChange("1234", "5678", "5679") != null)
    assertEquals(null, CourseHelpers.validateStudentPinChange("1234", "567890", "567890"))
  }
}
