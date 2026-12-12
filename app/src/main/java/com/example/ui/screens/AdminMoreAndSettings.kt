package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CourseState
import com.example.data.model.WaUiState
import com.example.data.repository.SyncStatus
import com.example.ui.components.HeroCard
import com.example.ui.components.PremiumCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SelectDropdown
import com.example.ui.components.SheetHeader
import com.example.ui.components.StatusTag
import com.example.ui.components.TagTone
import com.example.ui.theme.LocalExtendedColors
import com.example.util.CourseHelpers
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminMoreHubScreen(
  state: CourseState,
  waState: WaUiState,
  syncStatus: SyncStatus,
  activeInstructor: String,
  isDark: Boolean,
  onSelectActiveInstructor: (String) -> Unit,
  onOpenKelas: () -> Unit,
  onOpenModul: () -> Unit,
  onOpenAbsensi: () -> Unit,
  onOpenWaNotif: () -> Unit,
  onOpenSemesterSettings: () -> Unit,
  onSyncNow: () -> Unit,
  onToggleTheme: () -> Unit,
  onLogout: () -> Unit,
) {
  val ext = LocalExtendedColors.current
  val activeSem = CourseHelpers.activeSemester(state)
  val waActive = waState.config?.aktif == true
  val allInstructors = androidx.compose.runtime.remember(state.k) { CourseHelpers.allInstructors(state) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      ScreenHeader(
        eyebrow = "Pusat Kendali",
        title = "Lainnya",
        subtitle = "Akademik, otomasi, sinkronisasi, dan preferensi akun",
      )
    }

    // 1. Calm Executive Header & Summary Card
    item {
      HeroCard(contentPadding = 16.dp) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            modifier =
              Modifier.size(46.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color(0xFFF4DC93), ext.goldAccent)))
                .border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              if (activeInstructor.isNotBlank()) CourseHelpers.initials(activeInstructor) else "RK",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = Color(0xFF1B1407),
            )
          }

          Column(modifier = Modifier.weight(1f)) {
            Text(
              activeInstructor.ifBlank { "Instruktur & Admin" },
              style = MaterialTheme.typography.titleLarge,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
              activeSem?.nama?.ifBlank { "Lembaga Kursus Komputer" } ?: "Lembaga Kursus Komputer",
              style = MaterialTheme.typography.bodySmall,
              color = ext.heroMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Surface(
            shape = RoundedCornerShape(99.dp),
            color = Color.White.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, ext.heroAccent.copy(alpha = 0.42f)),
          ) {
            Text(
              text = if (waActive) "WA Aktif" else "${state.k.size} Kelas",
              style = MaterialTheme.typography.labelMedium,
              color = ext.heroAccent,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
        }
      }
    }

    if (allInstructors.isNotEmpty()) {
      item {
        PremiumCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
          val options =
            listOf("" to "Semua Instruktur") + allInstructors.map { it to it }
          SelectDropdown(
            label = "Profil Instruktur Aktif",
            selectedKey = if (activeInstructor in allInstructors) activeInstructor else "",
            options = options,
            onSelect = onSelectActiveInstructor,
            modifier = Modifier.fillMaxWidth(),
            testTag = "more_active_instructor_picker",
          )
        }
      }
    }

    // 2. Section: Akademik & Kelas
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HubSectionLabel("AKADEMIK & KELAS")
        PremiumCard(
          modifier = Modifier.fillMaxWidth(),
          contentPadding = 0.dp,
        ) {
          HubMenuRow(
            icon = Icons.Filled.Computer,
            title = "Kelola Kelas",
            subtitle = "Atur jadwal hari, jam, kuota, dan tarif kelas",
            badgeText = "${state.k.size} kelas",
            badgeTone = TagTone.OK,
            onClick = onOpenKelas,
            testTag = "more_tile_kelas",
          )
          HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outline,
          )
          HubMenuRow(
            icon = Icons.Filled.Book,
            title = "Materi & Modul",
            subtitle = "Susun materi belajar bertahap untuk siswa",
            badgeText = "${state.m.size} modul",
            badgeTone = TagTone.MUTED,
            onClick = onOpenModul,
            testTag = "more_tile_modul",
          )
          HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outline,
          )
          HubMenuRow(
            icon = Icons.Filled.CheckCircle,
            title = "Absensi Pertemuan",
            subtitle = "Catat kehadiran siswa setiap tanggal pertemuan",
            onClick = onOpenAbsensi,
            testTag = "more_tile_absensi",
          )
        }
      }
    }

    // 3. Section: Otomasi & Pengaturan
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HubSectionLabel("OTOMASI & PENGATURAN")
        PremiumCard(
          modifier = Modifier.fillMaxWidth(),
          borderColor = ext.goldAccent.copy(alpha = 0.35f),
          contentPadding = 0.dp,
        ) {
          HubMenuRow(
            icon = Icons.Filled.Chat,
            title = "Notifikasi WhatsApp",
            subtitle = "Pengingat jadwal otomatis, tagihan, dan ucapan lunas",
            badgeText = if (waActive) "Aktif" else "Atur",
            badgeTone = if (waActive) TagTone.GOLD else TagTone.MUTED,
            accentGold = true,
            onClick = onOpenWaNotif,
            testTag = "more_tile_wa",
          )
          HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outline,
          )
          HubMenuRow(
            icon = Icons.Filled.Settings,
            title = "Semester & Biaya",
            subtitle = "Periode aktif, biaya per kelas, dan kata sandi admin",
            accentGold = true,
            onClick = onOpenSemesterSettings,
            testTag = "more_tile_semester",
          )
          HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outline,
          )
          val (syncIcon, syncBadge, syncTone) =
            when {
              syncStatus.isSyncing -> Triple(Icons.Filled.CloudSync, "Sinkron…", TagTone.GOLD)
              !syncStatus.isOnline ->
                Triple(
                  Icons.Filled.CloudOff,
                  if (syncStatus.pendingCount > 0) "Offline (${syncStatus.pendingCount})" else "Offline",
                  TagTone.BAD,
                )
              syncStatus.pendingCount > 0 ->
                Triple(Icons.Filled.CloudSync, "Antre (${syncStatus.pendingCount})", TagTone.WARN)
              else -> Triple(Icons.Filled.CloudDone, "Tersinkron", TagTone.OK)
            }
          val syncSub =
            when {
              syncStatus.isSyncing -> "Sedang menyinkronkan data dengan server…"
              !syncStatus.isOnline -> "Koneksi terputus · ketuk untuk coba sinkron"
              syncStatus.pendingCount > 0 -> "${syncStatus.pendingCount} perubahan menunggu sinkron · ketuk untuk kirim"
              syncStatus.lastSyncMs > 0L -> {
                val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(syncStatus.lastSyncMs))
                "Terakhir tersinkron pukul $timeStr · ketuk untuk perbarui"
              }
              else -> "Ketuk untuk menyinkronkan data terbaru"
            }
          HubMenuRow(
            icon = syncIcon,
            title = "Sinkronisasi Data",
            subtitle = syncSub,
            badgeText = syncBadge,
            badgeTone = syncTone,
            onClick = onSyncNow,
            testTag = "more_tile_sync",
          )
          HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outline,
          )
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .clickable(onClick = onToggleTheme)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("more_theme_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Box(
              modifier =
                Modifier.size(42.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(ext.goldSoft)
                  .border(1.dp, ext.goldAccent.copy(alpha = 0.32f), RoundedCornerShape(12.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = if (isDark) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                contentDescription = null,
                tint = ext.goldText,
                modifier = Modifier.size(20.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text("Tema Tampilan", style = MaterialTheme.typography.titleMedium)
              Text(
                if (isDark) "Mode gelap sedang aktif" else "Mode terang sedang aktif",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = isDark,
              onCheckedChange = { onToggleTheme() },
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = ext.goldAccent,
                ),
            )
          }
        }
      }
    }

    // 4. Section: Akun
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HubSectionLabel("AKUN")
        OutlinedButton(
          onClick = onLogout,
          modifier =
            Modifier.fillMaxWidth()
              .defaultMinSize(minHeight = 50.dp)
              .testTag("more_logout_button"),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, ext.badFg.copy(alpha = 0.38f)),
          colors =
            ButtonDefaults.outlinedButtonColors(
              containerColor = ext.badBg.copy(alpha = 0.35f),
              contentColor = ext.badFg,
            ),
        ) {
          Icon(
            Icons.AutoMirrored.Filled.Logout,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            "Keluar dari akun",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
private fun HubSectionLabel(text: String) {
  val ext = LocalExtendedColors.current
  Text(
    text = text,
    style = MaterialTheme.typography.labelMedium,
    letterSpacing = 1.1.sp,
    fontWeight = FontWeight.Bold,
    color = ext.goldText,
    modifier = Modifier.padding(horizontal = 4.dp),
  )
}

@Composable
private fun HubMenuRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  badgeText: String? = null,
  badgeTone: TagTone = TagTone.MUTED,
  accentGold: Boolean = false,
  onClick: () -> Unit,
  testTag: String,
) {
  val ext = LocalExtendedColors.current
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .defaultMinSize(minHeight = 72.dp)
        .clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 14.dp)
        .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Box(
      modifier =
        Modifier.size(42.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(if (accentGold) ext.goldSoft else MaterialTheme.colorScheme.primaryContainer)
          .border(
            1.dp,
            if (accentGold) ext.goldAccent.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline,
            RoundedCornerShape(12.dp),
          ),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        icon,
        contentDescription = null,
        tint = if (accentGold) ext.goldText else MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(20.dp),
      )
    }

    Column(modifier = Modifier.weight(1f)) {
      Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }

    if (!badgeText.isNullOrBlank()) {
      StatusTag(text = badgeText, tone = badgeTone)
    }

    Icon(
      Icons.AutoMirrored.Filled.KeyboardArrowRight,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
      modifier = Modifier.size(20.dp),
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsMenuSheet(
  onDismiss: () -> Unit,
  onOpenSemesterSettings: () -> Unit,
  onOpenWaNotif: () -> Unit,
) {
  val ext = LocalExtendedColors.current
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 26.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      SheetHeader(
        title = "Pengaturan",
        subtitle = "Pilih menu pengaturan yang ingin dikelola",
      )

      Spacer(Modifier.height(2.dp))

      SettingsOptionRow(
        icon = Icons.Filled.Settings,
        title = "Semester & biaya",
        subtitle = "Periode, biaya kelas, kata sandi",
        onClick = {
          onDismiss()
          onOpenSemesterSettings()
        },
        testTag = "settings_choice_semester",
      )

      SettingsOptionRow(
        icon = Icons.Filled.Chat,
        title = "Notifikasi WhatsApp",
        subtitle = "Token Fonnte, jam kirim, isi pesan",
        accentGold = true,
        onClick = {
          onDismiss()
          onOpenWaNotif()
        },
        testTag = "settings_choice_wa",
      )
    }
  }
}

@Composable
private fun SettingsOptionRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  accentGold: Boolean = false,
  onClick: () -> Unit,
  testTag: String,
) {
  val ext = LocalExtendedColors.current
  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.background,
    border =
      BorderStroke(
        1.dp,
        if (accentGold) ext.goldAccent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline,
      ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (accentGold) ext.goldSoft else MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          icon,
          contentDescription = null,
          tint = if (accentGold) ext.goldText else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
          subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Icon(
        Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
