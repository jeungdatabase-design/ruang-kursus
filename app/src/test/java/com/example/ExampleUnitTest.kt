package com.example

import com.example.data.model.Absensi
import com.example.data.model.CourseState
import com.example.data.model.Jadwal
import com.example.data.model.Kelas
import com.example.data.model.Modul
import com.example.data.model.Pembayaran
import com.example.data.model.Semester
import com.example.data.model.Siswa
import com.example.util.CourseHelpers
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
}
