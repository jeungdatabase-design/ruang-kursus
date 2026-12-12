package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CourseState
import com.example.data.model.Jadwal
import com.example.data.model.Kelas
import com.example.data.model.Konfirmasi
import com.example.data.model.Modul
import com.example.data.model.Pembayaran
import com.example.data.model.Semester
import com.example.data.model.Siswa
import com.example.data.model.ThemeMode
import com.example.data.repository.SyncStatus
import com.example.ui.components.HeaderNotificationButton
import com.example.ui.screens.AdminAbsensiScreen
import com.example.ui.screens.AdminSiswaScreen
import com.example.ui.sheets.ChangeStudentPinSheet
import com.example.ui.sheets.EditModulSheet
import com.example.ui.sheets.NotificationCenterSheet
import com.example.ui.sheets.buildAppNotifications
import com.example.ui.theme.RuangKursusTheme
import com.example.util.CourseHelpers
import com.example.util.PdfReceiptGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun readAppNameFromContext_matchesRuangKursus() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Ruang Kursus", appName)
  }

  @Test
  fun pdfReceiptGenerator_createsValidPdfFile() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val student = Siswa(id = "s1", nama = "Dina Kusuma", hp = "08123456789", kelas = "k1", diskon = 100_000L)
    val state =
      CourseState(
        sem = listOf(Semester(id = "sem1", nama = "Genap 2026", mulai = "2026-01-01", selesai = "2026-06-30")),
        cur = "sem1",
        k = listOf(Kelas(id = "k1", nama = "Pemrograman Android", biaya = 1_200_000L)),
        s = listOf(student),
        p =
          listOf(
            Pembayaran(id = "p1", siswa = "s1", sem = "sem1", jumlah = 600_000L, tgl = "2026-05-01", ket = "Cicilan 1"),
            Pembayaran(id = "p2", siswa = "s1", sem = "sem1", jumlah = 500_000L, tgl = "2026-05-15", ket = "Pelunasan"),
          ),
      )

    val pdfFile = PdfReceiptGenerator.generatePaymentReceipt(context, state, student)
    assertTrue(pdfFile.exists())
    assertTrue(pdfFile.length() > 300L)
    val content = pdfFile.readText(Charsets.US_ASCII)
    assertTrue(content.startsWith("%PDF-"))
    assertTrue(content.contains("Dina Kusuma"))
    assertTrue(content.contains("LUNAS"))
  }

  @Test
  fun attendanceScreen_allowsInstructorOverrideWithConfirmationDialog() {
    var toggledArgs: Triple<String, Boolean, Boolean>? = null
    val state =
      CourseState(
        sem = listOf(Semester(id = "sem1", nama = "Genap 2026")),
        cur = "sem1",
        k = listOf(Kelas(id = "k1", nama = "Office")),
        s = listOf(Siswa(id = "s1", nama = "Budi Santoso", hp = "08123456789", kelas = "k1")),
        m = listOf(Modul(id = "m1", k = "k1", judul = "Pengenalan Excel")),
        j = listOf(Jadwal(id = "j1", k = "k1", sem = "sem1", tgl = "2026-05-10", jam = "09:00", mod = "m1", st = "jadwal")),
        done = emptyMap(),
      )

    composeRule.setContent {
      RuangKursusTheme(themeMode = ThemeMode.LIGHT) {
        AdminAbsensiScreen(
          state = state,
          selectedClassId = "k1",
          selectedDate = "2026-05-10",
          onSelectClass = {},
          onSelectDate = {},
          onToggleAttendance = { sid, checked, override -> toggledArgs = Triple(sid, checked, override) },
          onExportCsv = {},
          onBack = {},
        )
      }
    }

    composeRule.onNodeWithTag("absen_row_s1").performClick()
    composeRule.onNodeWithText("Override Kehadiran").assertIsDisplayed()
    composeRule.onNodeWithTag("confirm_override_absen_button").performClick()

    assertEquals(Triple("s1", true, true), toggledArgs)
  }

  @Test
  fun changeStudentPinSheet_validatesAndSubmitsPinChange() {
    var submitted: Triple<String, String, String>? = null

    composeRule.setContent {
      RuangKursusTheme(themeMode = ThemeMode.LIGHT) {
        ChangeStudentPinSheet(
          studentName = "Sinta",
          onDismiss = {},
          onSubmit = { oldPin, newPin, confirmPin, onDone ->
            submitted = Triple(oldPin, newPin, confirmPin)
            onDone(true)
          },
        )
      }
    }

    composeRule.onNodeWithTag("submit_change_pin_button").performClick()
    composeRule.onNodeWithTag("change_pin_error_text").assertIsDisplayed()
    assertEquals(null, submitted)

    composeRule.onNodeWithTag("student_old_pin_input").performTextInput("1234")
    composeRule.onNodeWithTag("student_new_pin_input").performTextInput("5678")
    composeRule.onNodeWithTag("student_confirm_pin_input").performTextInput("5678")
    composeRule.onNodeWithTag("submit_change_pin_button").performClick()

    assertEquals(Triple("1234", "5678", "5678"), submitted)
  }

  @Test
  fun editModulSheet_blocksEmptyTeksModuleAndSavesValidInput() {
    var lastError: String? = null
    var savedTitle: String? = null
    val state = CourseState(k = listOf(Kelas(id = "k1", nama = "Dasar Web")))

    composeRule.setContent {
      RuangKursusTheme(themeMode = ThemeMode.LIGHT) {
        EditModulSheet(
          state = state,
          editing = null,
          defaultClassId = "k1",
          onDismiss = {},
          onSave = { _, _, _, judul, _, _, _, _ -> savedTitle = judul },
          onDelete = {},
          onError = { msg -> lastError = msg },
        )
      }
    }

    composeRule.onNodeWithTag("modul_judul_input").performScrollTo().performTextInput("HTML Dasar")
    composeRule.onNodeWithTag("save_modul_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("Isi materi teks atau tautan pendukung wajib diisi", lastError)
    assertEquals(null, savedTitle)

    composeRule.onNodeWithTag("modul_isi_input").performScrollTo().performTextInput("Struktur dasar tag HTML5.")
    composeRule.onNodeWithTag("save_modul_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("HTML Dasar", savedTitle)
  }

  @Test
  fun adminSiswaScreen_searchAndFilterAreCompactSymmetricalAndFilterStudents() {
    var query by mutableStateOf("")
    var classFilter by mutableStateOf("")
    val state =
      CourseState(
        sem = listOf(Semester(id = "sem1", nama = "Genap 2026")),
        cur = "sem1",
        k = listOf(Kelas(id = "k1", nama = "Android"), Kelas(id = "k2", nama = "Web")),
        s =
          listOf(
            Siswa(id = "s1", nama = "Aulia Putri", hp = "081111111", kelas = "k1"),
            Siswa(id = "s2", nama = "Bagas Pratama", hp = "082222222", kelas = "k2"),
          ),
      )

    composeRule.setContent {
      RuangKursusTheme(themeMode = ThemeMode.LIGHT) {
        AdminSiswaScreen(
          state = state,
          query = query,
          classFilter = classFilter,
          onQueryChange = { query = it },
          onClassFilterChange = { classFilter = it },
          onAddStudent = {},
          onEditStudent = {},
        )
      }
    }

    composeRule.onNodeWithTag("student_class_filter").assertHeightIsEqualTo(48.dp)
    composeRule.onNodeWithTag("student_card_s1").assertIsDisplayed()
    composeRule.onNodeWithTag("student_card_s2").assertIsDisplayed()

    composeRule.onNodeWithTag("student_search_input").performTextInput("Aulia")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("student_card_s1").assertIsDisplayed()
    composeRule.onNodeWithTag("student_card_s2").assertDoesNotExist()
  }

  @Test
  fun notificationCenter_buildsAdminAlertsAndMarksRead() {
    val state =
      CourseState(
        role = "admin",
        sem = listOf(Semester(id = "sem1", nama = "Genap 2026")),
        cur = "sem1",
        k = listOf(Kelas(id = "k1", nama = "Desain Grafis", biaya = 750_000L)),
        s = listOf(Siswa(id = "s1", nama = "Rani Wijaya", hp = "08123", kelas = "k1")),
        kf =
          listOf(
            Konfirmasi(
              id = "kf1",
              siswa = "s1",
              sem = "sem1",
              jumlah = 500_000L,
              tgl = CourseHelpers.todayIso(),
              st = "menunggu",
            )
          ),
      )

    val items = buildAppNotifications(state)
    assertTrue(items.any { it.id == "adm_kf_kf1" })

    var markedAll = false
    composeRule.setContent {
      RuangKursusTheme(themeMode = ThemeMode.LIGHT) {
        HeaderNotificationButton(unreadCount = items.size, onClick = {})
        NotificationCenterSheet(
          notifications = items,
          seenIds = emptySet(),
          syncStatus = SyncStatus(isOnline = true, isSyncing = false, pendingCount = 0),
          hasNotificationPermission = true,
          onSyncNow = {},
          onRequestNotifPermission = {},
          onMarkAllRead = { markedAll = true },
          onClickNotification = {},
          onDismiss = {},
        )
      }
    }

    composeRule.onNodeWithTag("topbar_notification_button").assertIsDisplayed()
    composeRule.onNodeWithTag("notif_item_adm_kf_kf1").assertIsDisplayed()
    composeRule.onNodeWithTag("mark_all_notifications_read").performClick()
    assertTrue(markedAll)
  }
}
