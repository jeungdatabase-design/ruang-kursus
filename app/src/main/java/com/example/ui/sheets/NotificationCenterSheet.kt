package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CourseState
import com.example.data.model.Konfirmasi
import com.example.data.model.Modul
import com.example.data.model.ModuleType
import com.example.data.repository.SyncStatus
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.SheetHeader
import com.example.ui.components.StatusTag
import com.example.ui.components.TagTone
import com.example.ui.theme.LocalExtendedColors
import com.example.util.CourseHelpers
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface NotificationAction {
  data class ReviewConfirmation(val kf: Konfirmasi) : NotificationAction
  data class OpenAttendance(val classId: String) : NotificationAction
  data object OpenAdminBayar : NotificationAction
  data object OpenStudentJadwal : NotificationAction
  data class OpenStudentModule(val modul: Modul) : NotificationAction
  data object OpenStudentTagihan : NotificationAction
}

data class AppNotificationItem(
  val id: String,
  val title: String,
  val body: String,
  val meta: String,
  val badgeLabel: String,
  val tone: TagTone,
  val icon: ImageVector,
  val action: NotificationAction,
)

fun buildAppNotifications(
  state: CourseState,
  activeInstructor: String = "",
): List<AppNotificationItem> {
  val list = mutableListOf<AppNotificationItem>()
  val today = CourseHelpers.todayIso()
  val todayDay = CourseHelpers.todayDayName()
  val sem = CourseHelpers.activeSemester(state)

  if (state.role == "admin") {
    val waiting = state.kf.filter { it.st == "menunggu" && it.sem == state.cur }.sortedByDescending { it.tgl }
    waiting.forEach { kf ->
      val studentName = CourseHelpers.findSiswa(state, kf.siswa)?.nama ?: "Siswa"
      val rekLabel = CourseHelpers.rekeningLabel(state, kf.rek)
      list.add(
        AppNotificationItem(
          id = "adm_kf_${kf.id}",
          title = "Konfirmasi transfer · $studentName",
          body = "${CourseHelpers.rp(kf.jumlah)} ke $rekLabel",
          meta = "${CourseHelpers.tglID(kf.tgl)} · Perlu verifikasi",
          badgeLabel = "Periksa",
          tone = TagTone.GOLD,
          icon = Icons.Filled.AccountBalanceWallet,
          action = NotificationAction.ReviewConfirmation(kf),
        )
      )
    }

    val visibleClasses = state.k.filter { CourseHelpers.classHasInstructor(it, activeInstructor) }
    val todayClasses =
      visibleClasses.filter { it.isAktif && it.hari == todayDay }.sortedBy { it.jam }
    todayClasses.forEach { kelas ->
      val studentCount = state.s.count { it.kelas == kelas.id }
      list.add(
        AppNotificationItem(
          id = "adm_today_${kelas.id}_$today",
          title = "Jadwal hari ini · ${kelas.nama}",
          body = "Pukul ${kelas.jam} · ${kelas.ins} · $studentCount siswa",
          meta = CourseHelpers.fullTodayID(),
          badgeLabel = "Absen",
          tone = TagTone.OK,
          icon = Icons.Filled.EventAvailable,
          action = NotificationAction.OpenAttendance(kelas.id),
        )
      )
    }

    val visibleClassIds = visibleClasses.map { it.id }.toSet()
    val unpaid =
      state.s.filter { s ->
        s.kelas.isNotBlank() &&
          s.kelas in visibleClassIds &&
          CourseHelpers.studentRemaining(state, s) > 0L
      }
    if (unpaid.isNotEmpty()) {
      val totalRem = unpaid.sumOf { CourseHelpers.studentRemaining(state, it) }
      list.add(
        AppNotificationItem(
          id = "adm_unpaid_${state.cur}_${unpaid.size}_$totalRem",
          title = "${unpaid.size} siswa belum lunas",
          body = "Total sisa tagihan ${CourseHelpers.rp(totalRem)}",
          meta = sem?.nama ?: "Semester aktif",
          badgeLabel = "Tagihan",
          tone = TagTone.WARN,
          icon = Icons.Filled.ReceiptLong,
          action = NotificationAction.OpenAdminBayar,
        )
      )
    }
  } else {
    val student = CourseHelpers.findSiswa(state, state.me)
    if (student != null) {
      val kelas = CourseHelpers.findKelas(state, student.kelas)
      val activeMeetings =
        CourseHelpers.scheduleOf(state, student.kelas).filter { it.st != "batal" }
      val nextIdx = activeMeetings.indexOfFirst { it.tgl >= today }
      if (nextIdx >= 0) {
        val nextMeeting = activeMeetings[nextIdx]
        val topic = CourseHelpers.meetingTopic(state, nextMeeting, nextIdx)
        list.add(
          AppNotificationItem(
            id = "stu_meet_${nextMeeting.id}_${nextMeeting.tgl}",
            title = "Pertemuan ${CourseHelpers.kapan(nextMeeting.tgl, today)}",
            body = "${CourseHelpers.hariTgl(nextMeeting.tgl)}, ${nextMeeting.jam} · $topic",
            meta = kelas?.nama.orEmpty(),
            badgeLabel = if (nextMeeting.tgl == today) "Hari ini" else "Jadwal",
            tone = if (nextMeeting.tgl == today) TagTone.GOLD else TagTone.OK,
            icon = Icons.Filled.CalendarToday,
            action = NotificationAction.OpenStudentJadwal,
          )
        )
      }

      if (kelas?.isAktif == true) {
        val mods = CourseHelpers.modulesOf(state, student.kelas)
        val nextModIdx =
          mods.indexOfFirst {
            !CourseHelpers.isModuleDone(state, student.id, it.id) &&
              CourseHelpers.isModuleUnlocked(state, student.id, it)
          }
        if (nextModIdx >= 0) {
          val nextMod = mods[nextModIdx]
          list.add(
            AppNotificationItem(
              id = "stu_mod_${nextMod.id}",
              title = "Materi siap dipelajari",
              body = nextMod.judul,
              meta = "Modul ${nextModIdx + 1} · ${ModuleType.fromKey(nextMod.tipe).label}",
              badgeLabel = "Belajar",
              tone = TagTone.GOLD,
              icon = Icons.Filled.Book,
              action = NotificationAction.OpenStudentModule(nextMod),
            )
          )
        }
      }

      val latestKf =
        state.kf
          .filter { it.siswa == student.id && it.sem == state.cur }
          .sortedByDescending { it.tgl }
          .firstOrNull()
      if (latestKf != null) {
        val (statusText, tone) =
          when (latestKf.st) {
            "diterima" -> "diterima" to TagTone.OK
            "ditolak" -> "ditolak" to TagTone.BAD
            else -> "menunggu verifikasi" to TagTone.WARN
          }
        val reason =
          if (latestKf.st == "ditolak" && latestKf.alasan.isNotBlank()) " · ${latestKf.alasan}"
          else ""
        list.add(
          AppNotificationItem(
            id = "stu_kf_${latestKf.id}_${latestKf.st}",
            title = "Konfirmasi transfer $statusText",
            body = "${CourseHelpers.rp(latestKf.jumlah)} ke ${CourseHelpers.rekeningLabel(state, latestKf.rek)}$reason",
            meta = CourseHelpers.tglID(latestKf.tgl),
            badgeLabel = "Transfer",
            tone = tone,
            icon = Icons.Filled.ReceiptLong,
            action = NotificationAction.OpenStudentTagihan,
          )
        )
      }

      val rem = CourseHelpers.studentRemaining(state, student)
      if (rem > 0L) {
        list.add(
          AppNotificationItem(
            id = "stu_rem_${state.cur}_$rem",
            title = "Sisa tagihan ${CourseHelpers.rp(rem)}",
            body = "Ketuk untuk melihat rincian biaya & rekening transfer",
            meta = sem?.nama ?: "Semester aktif",
            badgeLabel = "Tagihan",
            tone = TagTone.WARN,
            icon = Icons.Filled.AccountBalanceWallet,
            action = NotificationAction.OpenStudentTagihan,
          )
        )
      }
    }
  }
  return list
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationCenterSheet(
  notifications: List<AppNotificationItem>,
  seenIds: Set<String>,
  syncStatus: SyncStatus,
  hasNotificationPermission: Boolean,
  onSyncNow: () -> Unit,
  onRequestNotifPermission: () -> Unit,
  onMarkAllRead: () -> Unit,
  onClickNotification: (AppNotificationItem) -> Unit,
  onDismiss: () -> Unit,
) {
  val ext = LocalExtendedColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val unreadCount = remember(notifications, seenIds) { notifications.count { it.id !in seenIds } }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Box(modifier = Modifier.weight(1f)) {
          SheetHeader(
            title = "Pusat Notifikasi",
            subtitle =
              if (unreadCount > 0) "$unreadCount pembaruan perlu perhatian Anda"
              else "Semua pemberitahuan terkini dalam satu tempat",
          )
        }
        if (unreadCount > 0) {
          TextButton(
            onClick = onMarkAllRead,
            modifier = Modifier.testTag("mark_all_notifications_read"),
          ) {
            Icon(
              Icons.Filled.DoneAll,
              contentDescription = null,
              tint = ext.goldText,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              "Tandai dibaca",
              style = MaterialTheme.typography.labelMedium,
              color = ext.goldText,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      // Quiet Connection & Sync Strip
      val (syncIcon, syncText, syncTint) =
        when {
          syncStatus.isSyncing -> Triple(Icons.Filled.CloudSync, "Menyinkronkan data…", ext.goldText)
          !syncStatus.isOnline ->
            Triple(
              Icons.Filled.CloudOff,
              if (syncStatus.pendingCount > 0) "Offline · ${syncStatus.pendingCount} antrean lokal"
              else "Mode offline · data lokal aktif",
              ext.badFg,
            )
          syncStatus.pendingCount > 0 ->
            Triple(Icons.Filled.CloudSync, "${syncStatus.pendingCount} perubahan siap dikirim", ext.warnFg)
          syncStatus.lastSyncMs > 0L -> {
            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(syncStatus.lastSyncMs))
            Triple(Icons.Filled.CloudDone, "Data tersinkron pukul $timeStr", ext.okFg)
          }
          else -> Triple(Icons.Filled.CloudDone, "Terhubung ke server", ext.okFg)
        }

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(syncIcon, contentDescription = null, tint = syncTint, modifier = Modifier.size(18.dp))
          Text(
            text = syncText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          TextButton(
            onClick = onSyncNow,
            enabled = !syncStatus.isSyncing,
            modifier = Modifier.defaultMinSize(minHeight = 36.dp).testTag("notif_sync_button"),
          ) {
            Text(
              text = if (syncStatus.isSyncing) "Proses…" else "Perbarui",
              style = MaterialTheme.typography.labelMedium,
              color = ext.goldText,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      if (!hasNotificationPermission) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = ext.warnBg.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, ext.warnFg.copy(alpha = 0.28f)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              Icons.Filled.NotificationsOff,
              contentDescription = null,
              tint = ext.warnFg,
              modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                "Notifikasi perangkat nonaktif",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                "Aktifkan agar pengingat jadwal & transfer muncul di layar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            TextButton(onClick = onRequestNotifPermission) {
              Text("Izinkan", fontWeight = FontWeight.Bold, color = ext.warnFg)
            }
          }
        }
      }

      if (notifications.isEmpty()) {
        EmptyStateBox(
          icon = Icons.Filled.NotificationsNone,
          title = "Semua tenang & terkendali",
          subtitle = "Belum ada pengingat jadwal, materi baru, atau konfirmasi yang menunggu saat ini.",
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          notifications.forEach { item ->
            val isUnread = item.id !in seenIds
            val cardColor =
              if (isUnread) ext.goldSoft.copy(alpha = if (ext.isDark) 0.18f else 0.34f)
              else MaterialTheme.colorScheme.surface
            val borderColor =
              if (isUnread) ext.goldAccent.copy(alpha = 0.50f)
              else MaterialTheme.colorScheme.outline

            Surface(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .clickable { onClickNotification(item) }
                  .testTag("notif_item_${item.id}"),
              shape = RoundedCornerShape(16.dp),
              color = cardColor,
              border = BorderStroke(1.dp, borderColor),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                val (iconBg, iconFg) =
                  when (item.tone) {
                    TagTone.OK -> ext.okBg to ext.okFg
                    TagTone.WARN -> ext.warnBg to ext.warnFg
                    TagTone.BAD -> ext.badBg to ext.badFg
                    TagTone.GOLD -> ext.goldSoft to ext.goldText
                    TagTone.MUTED -> MaterialTheme.colorScheme.background to MaterialTheme.colorScheme.onSurfaceVariant
                  }
                Box(
                  modifier =
                    Modifier.size(42.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .background(iconBg)
                      .border(1.dp, iconFg.copy(alpha = 0.22f), RoundedCornerShape(12.dp)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(item.icon, contentDescription = null, tint = iconFg, modifier = Modifier.size(20.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    if (isUnread) {
                      Box(
                        modifier =
                          Modifier.size(7.dp)
                            .clip(CircleShape)
                            .background(ext.goldAccent)
                      )
                    }
                    Text(
                      text = item.title,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = if (isUnread) FontWeight.ExtraBold else FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f, fill = false),
                    )
                  }
                  Spacer(Modifier.height(2.dp))
                  Text(
                    text = item.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (item.meta.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      StatusTag(item.badgeLabel, item.tone)
                      Text(
                        text = item.meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }

                if (!isUnread) {
                  Icon(
                    Icons.Filled.Check,
                    contentDescription = "Sudah dibaca",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(16.dp),
                  )
                } else {
                  Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = ext.goldText,
                    modifier = Modifier.size(20.dp),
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
