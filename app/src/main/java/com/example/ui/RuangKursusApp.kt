package com.example.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.CourseState
import com.example.data.model.Jadwal
import com.example.data.model.Kelas
import com.example.data.model.Konfirmasi
import com.example.data.model.Modul
import com.example.data.model.Pembayaran
import com.example.data.model.Rekening
import com.example.data.model.Siswa
import com.example.data.model.ThemeMode
import com.example.data.repository.SyncStatus
import com.example.ui.components.HeaderNotificationButton
import com.example.ui.components.ThemeTogglePill
import com.example.ui.screens.AdminAbsensiScreen
import com.example.ui.screens.AdminBayarScreen
import com.example.ui.screens.AdminDashScreen
import com.example.ui.screens.AdminJadwalScreen
import com.example.ui.screens.AdminKelasScreen
import com.example.ui.screens.AdminModulScreen
import com.example.ui.screens.AdminMoreHubScreen
import com.example.ui.screens.AdminSiswaScreen
import com.example.ui.screens.AdminWaScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.SettingsMenuSheet
import com.example.ui.screens.StudentBelajarScreen
import com.example.ui.screens.StudentJadwalScreen
import com.example.ui.screens.StudentTagihanScreen
import com.example.ui.sheets.AutoScheduleSheet
import com.example.ui.sheets.ChangeStudentPinSheet
import com.example.ui.sheets.EditJadwalSheet
import com.example.ui.sheets.EditKelasSheet
import com.example.ui.sheets.EditModulSheet
import com.example.ui.sheets.EditPembayaranSheet
import com.example.ui.sheets.EditRekeningSheet
import com.example.ui.sheets.EditSiswaSheet
import com.example.ui.sheets.LaptopSettingsSheet
import com.example.ui.sheets.ManageClassSheet
import com.example.ui.sheets.ModuleViewerDialog
import com.example.ui.sheets.NotificationAction
import com.example.ui.sheets.NotificationCenterSheet
import com.example.ui.sheets.ReviewConfirmationSheet
import com.example.ui.sheets.SemesterSettingsSheet
import com.example.ui.sheets.StudentConfirmTransferSheet
import com.example.ui.sheets.StudentHistorySheet
import com.example.ui.sheets.buildAppNotifications
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.RuangKursusTheme
import com.example.util.CourseHelpers
import com.example.util.CourseNotifier
import com.example.util.PdfReceiptGenerator

private sealed interface ActiveModal {
  data class EditSiswa(val siswa: Siswa?) : ActiveModal
  data class EditKelas(val kelas: Kelas?) : ActiveModal
  data class LaptopSettings(val kelas: Kelas) : ActiveModal
  data class ManageClass(val kelas: Kelas) : ActiveModal
  data class EditModul(val modul: Modul?) : ActiveModal
  data class ViewModul(val modul: Modul) : ActiveModal
  data class EditJadwal(val jadwal: Jadwal?) : ActiveModal
  data object AutoJadwal : ActiveModal
  data class EditPembayaran(val pembayaran: Pembayaran?, val preselectedStudentId: String?) : ActiveModal
  data class StudentHistory(val student: Siswa) : ActiveModal
  data class EditRekening(val rekening: Rekening?) : ActiveModal
  data class ReviewConfirmation(val kf: Konfirmasi) : ActiveModal
  data object StudentConfirmTransfer : ActiveModal
  data object ChangeStudentPin : ActiveModal
  data object SemesterSettings : ActiveModal
  data object SettingsMenu : ActiveModal
  data object NotificationCenter : ActiveModal
}

@Composable
fun RuangKursusApp(viewModel: RuangKursusViewModel = viewModel()) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val courseState by viewModel.courseState.collectAsStateWithLifecycle()
  val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
  val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
  val isBootstrapping by viewModel.isBootstrapping.collectAsStateWithLifecycle()
  val loginUiState by viewModel.loginUiState.collectAsStateWithLifecycle()

  DisposableEffect(lifecycleOwner, viewModel) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_START -> viewModel.setForegroundActive(true)
        Lifecycle.Event.ON_STOP -> viewModel.setForegroundActive(false)
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
      viewModel.setForegroundActive(true)
    }
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      viewModel.setForegroundActive(false)
    }
  }

  val systemDark = isSystemInDarkTheme()
  val isDark =
    when (themeMode) {
      ThemeMode.DARK -> true
      ThemeMode.LIGHT -> false
      ThemeMode.SYSTEM -> systemDark
    }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(Unit) {
    viewModel.toastFlow.collect { message ->
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(message)
    }
  }

  RuangKursusTheme(themeMode = themeMode) {
    when {
      isBootstrapping -> {
        BootstrapSplashScreen()
      }

      !courseState.auth -> {
        Box(modifier = Modifier.fillMaxSize()) {
          LoginScreen(
            state = loginUiState,
            isDark = isDark,
            onRoleChange = viewModel::setLoginRole,
            onUsernameChange = viewModel::setLoginUsername,
            onPasswordChange = viewModel::setLoginPassword,
            onSubmit = viewModel::submitLogin,
            onToggleTheme = { viewModel.toggleTheme(isDark) },
          )
          SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(12.dp),
          )
        }
      }

      else -> {
        AuthenticatedShell(
          viewModel = viewModel,
          courseState = courseState,
          syncStatus = syncStatus,
          isDark = isDark,
          snackbarHostState = snackbarHostState,
          onCopyText = { value, label ->
            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cb.setPrimaryClip(ClipData.newPlainText(label, value))
            viewModel.showToast("$label disalin")
          },
        )
      }
    }
  }
}

@Composable
private fun BootstrapSplashScreen() {
  val ext = LocalExtendedColors.current
  val infinite = rememberInfiniteTransition(label = "splash_halo")
  val rotation by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
    label = "halo_rot",
  )
  val pulse by infinite.animateFloat(
    initialValue = 0.55f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
    label = "halo_pulse",
  )

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Brush.verticalGradient(listOf(ext.heroEnd, ext.heroStart))),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(modifier = Modifier.size(124.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          drawCircle(
            color = ext.heroAccent.copy(alpha = 0.14f * pulse),
            radius = size.minDimension * 0.46f,
          )
          rotate(rotation) {
            drawArc(
              brush = Brush.sweepGradient(
                listOf(Color.Transparent, ext.heroAccent.copy(alpha = 0.25f), ext.heroAccent, Color.Transparent)
              ),
              startAngle = 0f,
              sweepAngle = 250f,
              useCenter = false,
              style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )
          }
        }
        Image(
          painter = painterResource(R.drawable.logo_ruang_kursus),
          contentDescription = "Ruang Kursus",
          modifier = Modifier.size(84.dp),
          contentScale = ContentScale.Fit,
        )
      }
      Text("Ruang Kursus", style = MaterialTheme.typography.headlineLarge, color = Color.White)
      Text(
        "Menyiapkan ruang belajar Anda…",
        style = MaterialTheme.typography.bodyMedium,
        color = ext.heroMuted,
      )
      Spacer(Modifier.height(4.dp))
      LinearProgressIndicator(
        modifier = Modifier.width(160.dp).height(4.dp).clip(RoundedCornerShape(99.dp)),
        color = ext.heroAccent,
        trackColor = Color.White.copy(alpha = 0.14f),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedShell(
  viewModel: RuangKursusViewModel,
  courseState: CourseState,
  syncStatus: SyncStatus,
  isDark: Boolean,
  snackbarHostState: SnackbarHostState,
  onCopyText: (String, String) -> Unit,
) {
  val context = LocalContext.current
  val adminDest by viewModel.adminDestination.collectAsStateWithLifecycle()
  val studentTab by viewModel.studentTab.collectAsStateWithLifecycle()
  val studentQuery by viewModel.studentQuery.collectAsStateWithLifecycle()
  val studentClassFilter by viewModel.studentClassFilter.collectAsStateWithLifecycle()
  val absenClassId by viewModel.absenClassId.collectAsStateWithLifecycle()
  val absenDate by viewModel.absenDate.collectAsStateWithLifecycle()
  val modulClassId by viewModel.modulClassId.collectAsStateWithLifecycle()
  val jadwalClassId by viewModel.jadwalClassId.collectAsStateWithLifecycle()
  val paymentFilter by viewModel.paymentFilter.collectAsStateWithLifecycle()
  val paymentSearchQuery by viewModel.paymentSearchQuery.collectAsStateWithLifecycle()
  val activeInstructor by viewModel.activeInstructor.collectAsStateWithLifecycle()
  val waState by viewModel.waState.collectAsStateWithLifecycle()
  val waTestPhone by viewModel.waTestPhone.collectAsStateWithLifecycle()
  val seenNotificationIds by viewModel.seenNotificationIds.collectAsStateWithLifecycle()

  var activeModal by remember { mutableStateOf<ActiveModal?>(null) }

  LaunchedEffect(Unit) {
    viewModel.openWhatsAppFlow.collect { url ->
      runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
      }.onFailure {
        viewModel.showToast("Tidak ada aplikasi WhatsApp atau browser untuk membuka tautan")
      }
    }
  }

  val isAdmin = courseState.role == "admin"
  val notificationPermLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
  var requestedNotificationPerm by remember(courseState.role, courseState.me) { mutableStateOf(false) }
  LaunchedEffect(courseState.auth, courseState.role, courseState.me) {
    if (
      courseState.auth &&
        !requestedNotificationPerm &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        !CourseNotifier.hasNotificationPermission(context)
    ) {
      requestedNotificationPerm = true
      notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  val pendingConfirmCount =
    remember(courseState.kf, courseState.cur) {
      courseState.kf.count { it.st == "menunggu" && it.sem == courseState.cur }
    }
  val appNotifications =
    remember(courseState, activeInstructor) {
      buildAppNotifications(courseState, activeInstructor)
    }
  val unreadNotifCount =
    remember(appNotifications, seenNotificationIds) {
      appNotifications.count { it.id !in seenNotificationIds }
    }

  val openModuleSafely: (Modul) -> Unit = { modul ->
    if (!isAdmin && !CourseHelpers.isModuleUnlocked(courseState, courseState.me, modul)) {
      val list = CourseHelpers.modulesOf(courseState, modul.k)
      val idx = list.indexOfFirst { it.id == modul.id }
      val prevTitle = list.getOrNull(idx - 1)?.judul
      viewModel.showToast(
        if (!prevTitle.isNullOrBlank()) "Selesaikan modul $idx ($prevTitle) terlebih dahulu"
        else "Selesaikan modul $idx terlebih dahulu"
      )
    } else {
      activeModal = ActiveModal.ViewModul(modul)
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp
    val isWide = maxWidth >= 840.dp

    Scaffold(
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      containerColor = MaterialTheme.colorScheme.background,
      topBar = {
        RuangKursusTopBar(
          isAdmin = isAdmin,
          isDark = isDark,
          useWideActions = useRail,
          unreadNotifCount = unreadNotifCount,
          onOpenNotifications = { activeModal = ActiveModal.NotificationCenter },
          onToggleTheme = { viewModel.toggleTheme(isDark) },
          onOpenSettings = { activeModal = ActiveModal.SettingsMenu },
          onOpenChangePin = { activeModal = ActiveModal.ChangeStudentPin },
          onLogout = viewModel::logout,
        )
      },
      bottomBar = {
        if (!useRail) {
          if (isAdmin) {
            AdminBottomBar(
              currentDest = adminDest,
              pendingConfirmCount = pendingConfirmCount,
              onSelectTab = viewModel::navigateAdminTab,
            )
          } else {
            StudentBottomBar(
              currentTab = studentTab,
              onSelectTab = viewModel::selectStudentTab,
            )
          }
        }
      },
      snackbarHost = {
        SnackbarHost(
          hostState = snackbarHostState,
          modifier = Modifier.padding(12.dp),
        )
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      ) {
        if (useRail) {
          if (isAdmin) {
            AdminRail(
              currentDest = adminDest,
              pendingConfirmCount = pendingConfirmCount,
              onSelectTab = viewModel::navigateAdminTab,
            )
          } else {
            StudentRail(
              currentTab = studentTab,
              onSelectTab = viewModel::selectStudentTab,
            )
          }
        }

        PullToRefreshBox(
          isRefreshing = syncStatus.isSyncing,
          onRefresh = viewModel::syncNow,
          modifier = Modifier.weight(1f).fillMaxHeight(),
        ) {
          Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
          ) {
            Box(modifier = Modifier.widthIn(max = 980.dp).fillMaxSize()) {
              if (isAdmin) {
                AnimatedContent(
                  targetState = adminDest,
                  transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
                  label = "admin_content",
                ) { dest ->
                  when (dest) {
                    is AdminDestination.Kelas ->
                      AdminKelasScreen(
                        state = courseState,
                        onAddClass = { activeModal = ActiveModal.EditKelas(null) },
                        onEditClass = { k -> activeModal = ActiveModal.EditKelas(k) },
                        onOpenModules = viewModel::openModulesForClass,
                        onOpenAttendance = { cid -> viewModel.openAttendance(cid) },
                        onOpenSchedule = viewModel::openScheduleForClass,
                        onBack = viewModel::navigateBackFromSecondary,
                      )

                    is AdminDestination.Modul ->
                      AdminModulScreen(
                        state = courseState,
                        selectedClassId = modulClassId,
                        onSelectClass = viewModel::setModulClassId,
                        onManageClass = { cid ->
                          CourseHelpers.findKelas(courseState, cid)?.let {
                            activeModal = ActiveModal.ManageClass(it)
                          }
                        },
                        onAddModule = { activeModal = ActiveModal.EditModul(null) },
                        onOpenModule = openModuleSafely,
                        onEditModule = { m -> activeModal = ActiveModal.EditModul(m) },
                        onMoveModule = viewModel::moveModul,
                        onBack = viewModel::navigateBackFromSecondary,
                      )

                    is AdminDestination.Absensi ->
                      AdminAbsensiScreen(
                        state = courseState,
                        selectedClassId = absenClassId,
                        selectedDate = absenDate,
                        onSelectClass = viewModel::setAbsenClassId,
                        onSelectDate = viewModel::setAbsenDate,
                        onToggleAttendance = viewModel::toggleAttendance,
                        onExportCsv = { cid ->
                          val kName = CourseHelpers.findKelas(courseState, cid)?.nama?.replace(Regex("[^a-zA-Z0-9_-]+"), "_").orEmpty()
                          val csv = CourseHelpers.buildAttendanceCsv(courseState, cid)
                          val ok =
                            CourseNotifier.shareCsv(
                              context = context,
                              fileName = "absensi_${kName.ifBlank { "kelas" }}_${CourseHelpers.todayIso()}.csv",
                              csvContent = csv,
                              chooserTitle = "Ekspor Rekap Absensi CSV",
                            )
                          if (!ok) viewModel.showToast("Gagal mengekspor CSV absensi")
                        },
                        onBack = viewModel::navigateBackFromAttendance,
                      )

                    is AdminDestination.WaNotif ->
                      AdminWaScreen(
                        courseState = courseState,
                        waState = waState,
                        testPhone = waTestPhone,
                        onTestPhoneChange = viewModel::setWaTestPhone,
                        onRetryLoad = { viewModel.loadWa(silent = false) },
                        onReloadLog = { viewModel.loadWa(silent = false) },
                        onToggleActive = viewModel::toggleWaActive,
                        onUpdateConfig = viewModel::updateWaDraft,
                        onUpdateWelcomeSettings = viewModel::updateWelcomeSettings,
                        onSendTest = viewModel::sendWaTest,
                        onSave = viewModel::saveWa,
                        onSendScheduleNow = viewModel::sendWaScheduleNow,
                        onSendBillingNow = viewModel::sendWaBillingNow,
                        onBillingWarnMissingToggle = {
                          viewModel.showToast("Nyalakan dulu pengingat tagihan atau ucapan lunas")
                        },
                        onBack = viewModel::navigateBackFromSecondary,
                      )

                    is AdminDestination.Tab ->
                      when (dest.tab) {
                        AdminTab.DASH ->
                          AdminDashScreen(
                            state = courseState,
                            activeInstructor = activeInstructor,
                            isWide = isWide,
                            onOpenSemesterSettings = { activeModal = ActiveModal.SemesterSettings },
                            onOpenAttendance = { classId -> viewModel.openAttendance(classId) },
                            onQuickPay = { student ->
                              activeModal = ActiveModal.EditPembayaran(null, student.id)
                            },
                          )

                        AdminTab.SISWA ->
                          AdminSiswaScreen(
                            state = courseState,
                            query = studentQuery,
                            classFilter = studentClassFilter,
                            onQueryChange = viewModel::setStudentQuery,
                            onClassFilterChange = viewModel::setStudentClassFilter,
                            onAddStudent = { activeModal = ActiveModal.EditSiswa(null) },
                            onEditStudent = { s -> activeModal = ActiveModal.EditSiswa(s) },
                          )

                        AdminTab.JADWAL ->
                          AdminJadwalScreen(
                            state = courseState,
                            selectedClassId = jadwalClassId,
                            onSelectClass = viewModel::setJadwalClassId,
                            onAutoGenerate = { activeModal = ActiveModal.AutoJadwal },
                            onAddMeeting = { activeModal = ActiveModal.EditJadwal(null) },
                            onEditMeeting = { j -> activeModal = ActiveModal.EditJadwal(j) },
                            onOpenLaptopSettings = { cid ->
                              CourseHelpers.findKelas(courseState, cid)?.let {
                                activeModal = ActiveModal.LaptopSettings(it)
                              }
                            },
                          )

                        AdminTab.BAYAR ->
                          AdminBayarScreen(
                            state = courseState,
                            filter = paymentFilter,
                            searchQuery = paymentSearchQuery,
                            onFilterChange = viewModel::setPaymentFilter,
                            onSearchQueryChange = viewModel::setPaymentSearchQuery,
                            onExportCsv = {
                              val csv = CourseHelpers.buildPaymentsCsv(courseState)
                              val ok =
                                CourseNotifier.shareCsv(
                                  context = context,
                                  fileName = "pembayaran_${CourseHelpers.todayIso()}.csv",
                                  csvContent = csv,
                                  chooserTitle = "Ekspor Laporan Pembayaran CSV",
                                )
                              if (!ok) viewModel.showToast("Gagal mengekspor CSV pembayaran")
                            },
                            onAddPayment = {
                              activeModal = ActiveModal.EditPembayaran(null, null)
                            },
                            onEditPayment = { p ->
                              activeModal = ActiveModal.EditPembayaran(p, null)
                            },
                            onOpenStudentHistory = { s ->
                              activeModal = ActiveModal.StudentHistory(s)
                            },
                            onReviewConfirmation = { kf ->
                              activeModal = ActiveModal.ReviewConfirmation(kf)
                            },
                            onAddRekening = { activeModal = ActiveModal.EditRekening(null) },
                            onEditRekening = { r -> activeModal = ActiveModal.EditRekening(r) },
                          )

                        AdminTab.LAINNYA ->
                          AdminMoreHubScreen(
                            state = courseState,
                            waState = waState,
                            syncStatus = syncStatus,
                            activeInstructor = activeInstructor,
                            isDark = isDark,
                            onSelectActiveInstructor = viewModel::setActiveInstructor,
                            onOpenKelas = viewModel::openKelas,
                            onOpenModul = { viewModel.openModulesForClass() },
                            onOpenAbsensi = { viewModel.openAttendance() },
                            onOpenWaNotif = viewModel::openWaNotif,
                            onOpenSemesterSettings = { activeModal = ActiveModal.SemesterSettings },
                            onSyncNow = viewModel::syncNow,
                            onToggleTheme = { viewModel.toggleTheme(isDark) },
                            onLogout = viewModel::logout,
                          )
                      }
                  }
                }
              } else {
                AnimatedContent(
                  targetState = studentTab,
                  transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
                  label = "student_content",
                ) { tab ->
                  when (tab) {
                    StudentTab.BELAJAR ->
                      StudentBelajarScreen(
                        state = courseState,
                        onOpenModule = openModuleSafely,
                      )

                    StudentTab.JADWAL ->
                      StudentJadwalScreen(
                        state = courseState,
                        onOpenModule = openModuleSafely,
                      )

                    StudentTab.TAGIHAN ->
                      StudentTagihanScreen(
                        state = courseState,
                        onCopyText = onCopyText,
                        onOpenConfirmTransfer = {
                          activeModal = ActiveModal.StudentConfirmTransfer
                        },
                        onExportPdf = {
                          val student = CourseHelpers.findSiswa(courseState, courseState.me)
                          if (student != null) {
                            runCatching {
                              val file = PdfReceiptGenerator.generatePaymentReceipt(context, courseState, student)
                              val shared = CourseNotifier.sharePdf(context, file, "Kwitansi Pembayaran - ${student.nama}")
                              if (!shared) viewModel.showToast("Tidak ada aplikasi untuk membagikan/membuka PDF")
                            }.onFailure {
                              viewModel.showToast("Gagal membuat kwitansi PDF")
                            }
                          }
                        },
                        onOpenChangePin = {
                          activeModal = ActiveModal.ChangeStudentPin
                        },
                      )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  // Modal Sheets & Dialogs
  when (val modal = activeModal) {
    is ActiveModal.EditSiswa ->
      EditSiswaSheet(
        state = courseState,
        editing = modal.siswa,
        defaultSendWelcomeWa = waState.welcomeSettings.autoSendOnRegister,
        appDownloadLink = waState.welcomeSettings.appDownloadLink,
        isSendingWelcome = waState.isSendingWelcome,
        onDismiss = { activeModal = null },
        onSave = { id, nama, hp, kelas, diskon, pin, sendWelcomeWa ->
          viewModel.saveStudent(id, nama, hp, kelas, diskon, pin, sendWelcomeWa)
          activeModal = null
        },
        onSendWelcomeWa = viewModel::sendStudentWelcomeWa,
        onDelete = { id ->
          viewModel.deleteStudent(id)
          activeModal = null
        },
        onError = viewModel::showToast,
      )

    is ActiveModal.EditKelas ->
      EditKelasSheet(
        editing = modal.kelas,
        onDismiss = { activeModal = null },
        onSave = { id, nama, ins, hari, jam, biaya, kuota, laptop, mode, durasi ->
          viewModel.saveKelas(id, nama, ins, hari, jam, biaya, kuota, laptop, mode, durasi)
          activeModal = null
        },
        onDelete = { id ->
          viewModel.deleteKelas(id)
          activeModal = null
        },
        onError = viewModel::showToast,
      )

    is ActiveModal.LaptopSettings ->
      LaptopSettingsSheet(
        kelas = modal.kelas,
        studentCount = courseState.s.count { it.kelas == modal.kelas.id },
        onDismiss = { activeModal = null },
        onSave = { cid, lap, mode, dur ->
          viewModel.updateLaptopSettings(cid, lap, mode, dur)
          activeModal = null
        },
      )

    is ActiveModal.ManageClass ->
      ManageClassSheet(
        kelas = modal.kelas,
        onDismiss = { activeModal = null },
        onEditClass = { k -> activeModal = ActiveModal.EditKelas(k) },
        onToggleActive = viewModel::toggleKelasActive,
        onDeleteClass = viewModel::deleteKelas,
        onCreateNewClass = { activeModal = ActiveModal.EditKelas(null) },
      )

    is ActiveModal.EditModul ->
      EditModulSheet(
        state = courseState,
        editing = modal.modul,
        defaultClassId = modulClassId,
        onDismiss = { activeModal = null },
        onSave = { id, cid, tipe, judul, isi, link, file, fname ->
          viewModel.saveModul(id, cid, tipe, judul, isi, link, file, fname)
          activeModal = null
        },
        onDelete = { id ->
          viewModel.deleteModul(id)
          activeModal = null
        },
        onError = viewModel::showToast,
      )

    is ActiveModal.ViewModul ->
      ModuleViewerDialog(
        state = courseState,
        modul = modal.modul,
        onDismiss = { activeModal = null },
        onMarkDone = { modId, hasNext ->
          viewModel.markModuleDone(modId, hasNext) {
            if (hasNext) {
              val mods = CourseHelpers.modulesOf(courseState, modal.modul.k)
              val idx = mods.indexOfFirst { it.id == modId }
              val next = if (idx >= 0) mods.getOrNull(idx + 1) else null
              activeModal = if (next != null) ActiveModal.ViewModul(next) else null
            } else {
              activeModal = null
            }
          }
        },
        onOpenNext = { next -> activeModal = ActiveModal.ViewModul(next) },
        onShowToast = viewModel::showToast,
        onCopyText = onCopyText,
      )

    is ActiveModal.EditJadwal ->
      EditJadwalSheet(
        state = courseState,
        editing = modal.jadwal,
        defaultClassId = jadwalClassId,
        onDismiss = { activeModal = null },
        onSave = { id, cid, tgl, jam, topik, ruang, modId, stStatus ->
          viewModel.saveMeeting(id, cid, tgl, jam, topik, ruang, modId, stStatus)
          activeModal = null
        },
        onDelete = { id ->
          viewModel.deleteMeeting(id)
          activeModal = null
        },
        onError = viewModel::showToast,
      )

    is ActiveModal.AutoJadwal ->
      AutoScheduleSheet(
        state = courseState,
        defaultClassId = jadwalClassId,
        onDismiss = { activeModal = null },
        onGenerate = { cid, count, ruang ->
          if (viewModel.autoGenerateMeetings(cid, count, ruang)) {
            activeModal = null
          }
        },
      )

    is ActiveModal.EditPembayaran ->
      EditPembayaranSheet(
        state = courseState,
        editing = modal.pembayaran,
        preselectedStudentId = modal.preselectedStudentId,
        onDismiss = { activeModal = null },
        onSave = { id, siswaId, jumlah, tgl, ket ->
          viewModel.savePembayaran(id, siswaId, jumlah, tgl, ket)
          activeModal = null
        },
        onDelete = { id ->
          viewModel.deletePembayaran(id)
          activeModal = null
        },
        onError = viewModel::showToast,
      )

    is ActiveModal.StudentHistory ->
      StudentHistorySheet(
        state = courseState,
        student = modal.student,
        onDismiss = { activeModal = null },
        onAddPaymentForStudent = { s ->
          activeModal = ActiveModal.EditPembayaran(null, s.id)
        },
        onEditPayment = { p ->
          activeModal = ActiveModal.EditPembayaran(p, null)
        },
        onError = viewModel::showToast,
      )

    is ActiveModal.EditRekening ->
      EditRekeningSheet(
        editing = modal.rekening,
        onDismiss = { activeModal = null },
        onSave = { id, bank, no, nama ->
          viewModel.saveRekening(id, bank, no, nama)
          activeModal = null
        },
        onDelete = { id ->
          viewModel.deleteRekening(id)
          activeModal = null
        },
        onError = viewModel::showToast,
      )

    is ActiveModal.ReviewConfirmation ->
      ReviewConfirmationSheet(
        state = courseState,
        kf = modal.kf,
        onDismiss = { activeModal = null },
        onAccept = { id ->
          viewModel.acceptConfirmation(id)
          activeModal = null
        },
        onReject = { id, reason ->
          viewModel.rejectConfirmation(id, reason)
          activeModal = null
        },
      )

    is ActiveModal.StudentConfirmTransfer ->
      StudentConfirmTransferSheet(
        state = courseState,
        onDismiss = { activeModal = null },
        onSubmit = viewModel::submitPaymentConfirmation,
        onError = viewModel::showToast,
      )

    is ActiveModal.ChangeStudentPin ->
      ChangeStudentPinSheet(
        studentName = CourseHelpers.findSiswa(courseState, courseState.me)?.nama.orEmpty(),
        onDismiss = { activeModal = null },
        onSubmit = viewModel::changeStudentPin,
      )

    is ActiveModal.SemesterSettings ->
      SemesterSettingsSheet(
        state = courseState,
        onDismiss = { activeModal = null },
        onSwitchSemester = viewModel::switchActiveSemester,
        onCreateSemester = viewModel::createNewSemester,
        onSaveSettings = viewModel::saveSemesterSettings,
      )

    is ActiveModal.SettingsMenu ->
      SettingsMenuSheet(
        onDismiss = { activeModal = null },
        onOpenSemesterSettings = { activeModal = ActiveModal.SemesterSettings },
        onOpenWaNotif = { viewModel.openWaNotif() },
      )

    is ActiveModal.NotificationCenter ->
      NotificationCenterSheet(
        notifications = appNotifications,
        seenIds = seenNotificationIds,
        syncStatus = syncStatus,
        hasNotificationPermission = CourseNotifier.hasNotificationPermission(context),
        onSyncNow = viewModel::syncNow,
        onRequestNotifPermission = {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
          }
        },
        onMarkAllRead = {
          viewModel.markAllNotificationsRead(appNotifications.map { it.id })
        },
        onClickNotification = { item ->
          viewModel.markNotificationRead(item.id)
          when (val act = item.action) {
            is NotificationAction.ReviewConfirmation -> {
              activeModal = ActiveModal.ReviewConfirmation(act.kf)
            }
            is NotificationAction.OpenAttendance -> {
              activeModal = null
              viewModel.openAttendance(act.classId)
            }
            is NotificationAction.OpenAdminBayar -> {
              activeModal = null
              viewModel.navigateAdminTab(AdminTab.BAYAR)
            }
            is NotificationAction.OpenStudentJadwal -> {
              activeModal = null
              viewModel.selectStudentTab(StudentTab.JADWAL)
            }
            is NotificationAction.OpenStudentModule -> {
              openModuleSafely(act.modul)
            }
            is NotificationAction.OpenStudentTagihan -> {
              activeModal = null
              viewModel.selectStudentTab(StudentTab.TAGIHAN)
            }
          }
        },
        onDismiss = { activeModal = null },
      )

    null -> Unit
  }
}

@Composable
private fun RuangKursusTopBar(
  isAdmin: Boolean,
  isDark: Boolean,
  useWideActions: Boolean,
  unreadNotifCount: Int,
  onOpenNotifications: () -> Unit,
  onToggleTheme: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenChangePin: () -> Unit,
  onLogout: () -> Unit,
) {
  val ext = LocalExtendedColors.current
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .background(Brush.horizontalGradient(listOf(ext.heroStart, ext.heroEnd)))
          .statusBarsPadding()
          .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Image(
        painter = painterResource(R.drawable.logo_ruang_kursus),
        contentDescription = "Logo Ruang Kursus",
        modifier = Modifier.size(30.dp),
        contentScale = ContentScale.Fit,
      )
      Text(
        text = "Ruang Kursus",
        style = MaterialTheme.typography.titleLarge,
        color = Color.White,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )

      HeaderNotificationButton(
        unreadCount = unreadNotifCount,
        onClick = onOpenNotifications,
      )
      if (isAdmin) {
        IconButton(
          onClick = onOpenSettings,
          modifier = Modifier.size(48.dp).testTag("topbar_settings_button"),
        ) {
          Icon(
            Icons.Filled.Settings,
            contentDescription = "Pengaturan",
            tint = ext.heroAccent,
          )
        }
      } else {
        if (useWideActions) {
          ThemeTogglePill(isDark = isDark, onToggle = onToggleTheme)
        } else {
          IconButton(
            onClick = onToggleTheme,
            modifier = Modifier.size(48.dp).testTag("theme_toggle_icon_button"),
          ) {
            Icon(
              imageVector = if (isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
              contentDescription = if (isDark) "Tema terang" else "Tema gelap",
              tint = ext.heroAccent,
            )
          }
        }
        IconButton(
          onClick = onOpenChangePin,
          modifier = Modifier.size(48.dp).testTag("topbar_change_pin_button"),
        ) {
          Icon(
            Icons.Filled.Key,
            contentDescription = "Ganti PIN",
            tint = ext.heroAccent,
          )
        }
        IconButton(
          onClick = onLogout,
          modifier = Modifier.size(48.dp).testTag("topbar_logout_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Filled.Logout,
            contentDescription = "Keluar",
            tint = Color.White,
          )
        }
      }
    }
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(1.dp)
          .background(
            Brush.horizontalGradient(
              listOf(
                Color.Transparent,
                ext.heroAccent.copy(alpha = 0.40f),
                Color.Transparent,
              )
            )
          )
    )
  }
}

private fun adminTabIcon(tab: AdminTab, selected: Boolean): ImageVector =
  when (tab) {
    AdminTab.DASH -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    AdminTab.SISWA -> if (selected) Icons.Filled.People else Icons.Outlined.People
    AdminTab.JADWAL -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
    AdminTab.BAYAR -> if (selected) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
    AdminTab.LAINNYA -> if (selected) Icons.Filled.Apps else Icons.Outlined.Apps
  }

private fun studentTabIcon(tab: StudentTab, selected: Boolean): ImageVector =
  when (tab) {
    StudentTab.BELAJAR -> if (selected) Icons.Filled.Book else Icons.Outlined.Book
    StudentTab.JADWAL -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
    StudentTab.TAGIHAN -> if (selected) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong
  }

@Composable
private fun AdminBottomBar(
  currentDest: AdminDestination,
  pendingConfirmCount: Int,
  onSelectTab: (AdminTab) -> Unit,
) {
  val ext = LocalExtendedColors.current
  val selectedTab =
    when (currentDest) {
      is AdminDestination.Tab -> currentDest.tab
      is AdminDestination.Kelas,
      is AdminDestination.Modul,
      is AdminDestination.Absensi,
      is AdminDestination.WaNotif -> AdminTab.LAINNYA
    }
  Column(modifier = Modifier.fillMaxWidth()) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(1.dp)
          .background(ext.goldAccent.copy(alpha = 0.24f))
    )
    NavigationBar(
      containerColor = MaterialTheme.colorScheme.surface,
      tonalElevation = 0.dp,
    ) {
      AdminTab.entries.forEach { tab ->
        val isSelected = selectedTab == tab
        NavigationBarItem(
          selected = isSelected,
          onClick = { onSelectTab(tab) },
          modifier = Modifier.testTag("nav_admin_${tab.key}"),
          icon = {
            if (tab == AdminTab.BAYAR && pendingConfirmCount > 0) {
              BadgedBox(
                badge = {
                  Badge(
                    containerColor = ext.goldAccent,
                    contentColor = Color(0xFF1B1407),
                  ) {
                    Text(pendingConfirmCount.toString(), fontWeight = FontWeight.Bold)
                  }
                }
              ) {
                Icon(adminTabIcon(tab, isSelected), contentDescription = tab.label)
              }
            } else {
              Icon(adminTabIcon(tab, isSelected), contentDescription = tab.label)
            }
          },
          label = {
            Text(
              text = tab.label,
              fontSize = 11.sp,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          },
          colors =
            NavigationBarItemDefaults.colors(
              selectedIconColor = MaterialTheme.colorScheme.primary,
              selectedTextColor = MaterialTheme.colorScheme.primary,
              unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
              unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
              indicatorColor = ext.goldSoft,
            ),
        )
      }
    }
  }
}

@Composable
private fun StudentBottomBar(
  currentTab: StudentTab,
  onSelectTab: (StudentTab) -> Unit,
) {
  val ext = LocalExtendedColors.current
  Column(modifier = Modifier.fillMaxWidth()) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(1.dp)
          .background(ext.goldAccent.copy(alpha = 0.24f))
    )
    NavigationBar(
      containerColor = MaterialTheme.colorScheme.surface,
      tonalElevation = 0.dp,
    ) {
      StudentTab.entries.forEach { tab ->
        val isSelected = currentTab == tab
        NavigationBarItem(
          selected = isSelected,
          onClick = { onSelectTab(tab) },
          modifier = Modifier.testTag("nav_student_${tab.key}"),
          icon = { Icon(studentTabIcon(tab, isSelected), contentDescription = tab.label) },
          label = {
            Text(
              tab.label,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
              maxLines = 1,
              softWrap = false,
            )
          },
          colors =
            NavigationBarItemDefaults.colors(
              selectedIconColor = MaterialTheme.colorScheme.primary,
              selectedTextColor = MaterialTheme.colorScheme.primary,
              unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
              unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
              indicatorColor = ext.goldSoft,
            ),
        )
      }
    }
  }
}

@Composable
private fun AdminRail(
  currentDest: AdminDestination,
  pendingConfirmCount: Int,
  onSelectTab: (AdminTab) -> Unit,
) {
  val ext = LocalExtendedColors.current
  val selectedTab =
    when (currentDest) {
      is AdminDestination.Tab -> currentDest.tab
      is AdminDestination.Kelas,
      is AdminDestination.Modul,
      is AdminDestination.Absensi,
      is AdminDestination.WaNotif -> AdminTab.LAINNYA
    }
  Row(modifier = Modifier.fillMaxHeight()) {
    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
      Spacer(Modifier.height(8.dp))
      AdminTab.entries.forEach { tab ->
        val isSelected = selectedTab == tab
        NavigationRailItem(
          selected = isSelected,
          onClick = { onSelectTab(tab) },
          modifier = Modifier.testTag("rail_admin_${tab.key}"),
          icon = {
            if (tab == AdminTab.BAYAR && pendingConfirmCount > 0) {
              BadgedBox(
                badge = {
                  Badge(
                    containerColor = ext.goldAccent,
                    contentColor = Color(0xFF1B1407),
                  ) {
                    Text(pendingConfirmCount.toString(), fontWeight = FontWeight.Bold)
                  }
                }
              ) {
                Icon(adminTabIcon(tab, isSelected), contentDescription = tab.label)
              }
            } else {
              Icon(adminTabIcon(tab, isSelected), contentDescription = tab.label)
            }
          },
          label = { Text(tab.label) },
          colors =
            NavigationRailItemDefaults.colors(
              selectedIconColor = MaterialTheme.colorScheme.primary,
              selectedTextColor = MaterialTheme.colorScheme.primary,
              unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
              unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
              indicatorColor = ext.goldSoft,
            ),
        )
      }
    }
    Box(
      modifier = Modifier.width(1.dp).fillMaxHeight().background(ext.goldAccent.copy(alpha = 0.2f))
    )
  }
}

@Composable
private fun StudentRail(
  currentTab: StudentTab,
  onSelectTab: (StudentTab) -> Unit,
) {
  val ext = LocalExtendedColors.current
  Row(modifier = Modifier.fillMaxHeight()) {
    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
      Spacer(Modifier.height(8.dp))
      StudentTab.entries.forEach { tab ->
        val isSelected = currentTab == tab
        NavigationRailItem(
          selected = isSelected,
          onClick = { onSelectTab(tab) },
          modifier = Modifier.testTag("rail_student_${tab.key}"),
          icon = { Icon(studentTabIcon(tab, isSelected), contentDescription = tab.label) },
          label = { Text(tab.label) },
          colors =
            NavigationRailItemDefaults.colors(
              selectedIconColor = MaterialTheme.colorScheme.primary,
              selectedTextColor = MaterialTheme.colorScheme.primary,
              unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
              unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
              indicatorColor = ext.goldSoft,
            ),
        )
      }
    }
    Box(
      modifier = Modifier.width(1.dp).fillMaxHeight().background(ext.goldAccent.copy(alpha = 0.2f))
    )
  }
}
