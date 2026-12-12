package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CourseState
import com.example.data.model.Kelas
import com.example.data.model.Siswa
import com.example.ui.components.AnimatedBar
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.GhostButton
import com.example.ui.components.InitialAvatar
import com.example.ui.components.PremiumCard
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SelectDropdown
import com.example.ui.components.StatusTag
import com.example.ui.components.TagTone
import com.example.ui.theme.LocalExtendedColors
import com.example.util.CourseHelpers

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminKelasScreen(
  state: CourseState,
  onAddClass: () -> Unit,
  onEditClass: (Kelas) -> Unit,
  onOpenModules: (String) -> Unit,
  onOpenAttendance: (String) -> Unit,
  onOpenSchedule: (String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenHeader(
          eyebrow = "Manajemen Akademik",
          title = "Kelas",
          subtitle = "Jadwal, instruktur, kuota, dan biaya semester",
          trailing = {
            GhostButton(
              text = "Kembali",
              onClick = onBack,
              leadingIcon = Icons.AutoMirrored.Filled.ArrowBack,
              testTag = "kelas_back_button",
            )
          },
        )
        PrimaryButton(
          text = "Buat kelas",
          onClick = onAddClass,
          modifier = Modifier.fillMaxWidth(),
          testTag = "add_class_button",
        )
      }
    }

    if (state.k.isEmpty()) {
      item {
        EmptyStateBox(
          icon = Icons.Filled.Computer,
          title = "Belum ada kelas",
          subtitle = "Buat kelas pertama Anda untuk mulai mengelola siswa dan modul.",
        )
      }
    } else {
      items(state.k, key = { it.id }) { kelas ->
        val studentCount = state.s.count { it.kelas == kelas.id }
        val modCount = CourseHelpers.modulesOf(state, kelas.id).size
        val lapSum = CourseHelpers.laptopSummary(state, kelas.id)
        val quotaRatio =
          if (kelas.kuota > 0) (studentCount.toFloat() / kelas.kuota.toFloat()).coerceIn(0f, 1f) else 0f

        PremiumCard(modifier = Modifier.fillMaxWidth().testTag("class_card_${kelas.id}")) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                kelas.nama,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              if (!kelas.isAktif) {
                StatusTag("Nonaktif", TagTone.MUTED)
              }
            }
            GhostButton(
              text = "Ubah",
              onClick = { onEditClass(kelas) },
              testTag = "edit_class_${kelas.id}",
            )
          }

          Spacer(Modifier.height(4.dp))
          Text(
            "${kelas.ins} · ${kelas.hari}, ${kelas.jam}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (lapSum.isNotBlank()) {
            Text(
              lapSum,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Spacer(Modifier.height(10.dp))
          AnimatedBar(progress = quotaRatio)
          Spacer(Modifier.height(6.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              "$studentCount/${kelas.kuota} kursi · $modCount modul",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              "${CourseHelpers.rp(kelas.biaya)}/smt",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          Spacer(Modifier.height(10.dp))
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
          Spacer(Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            GhostButton(
              text = "Modul",
              onClick = { onOpenModules(kelas.id) },
              modifier = Modifier.weight(1f),
              leadingIcon = Icons.Filled.Book,
              testTag = "class_modul_${kelas.id}",
            )
            GhostButton(
              text = "Absen",
              onClick = { onOpenAttendance(kelas.id) },
              modifier = Modifier.weight(1f),
              leadingIcon = Icons.Filled.EventAvailable,
              testTag = "class_absen_${kelas.id}",
            )
            GhostButton(
              text = "Jadwal",
              onClick = { onOpenSchedule(kelas.id) },
              modifier = Modifier.weight(1f),
              leadingIcon = Icons.Filled.CalendarToday,
              testTag = "class_jadwal_${kelas.id}",
            )
          }
        }
      }
    }
  }
}

@Composable
fun AdminAbsensiScreen(
  state: CourseState,
  selectedClassId: String,
  selectedDate: String,
  onSelectClass: (String) -> Unit,
  onSelectDate: (String) -> Unit,
  onToggleAttendance: (String, Boolean, Boolean) -> Unit,
  onExportCsv: (String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val ext = LocalExtendedColors.current
  val effectiveClassId =
    selectedClassId.takeIf { id -> state.k.any { it.id == id } } ?: state.k.firstOrNull()?.id.orEmpty()
  val students = remember(state.s, effectiveClassId) { state.s.filter { it.kelas == effectiveClassId } }
  val semAttendance =
    remember(state.a, state.sem, state.cur, effectiveClassId) {
      CourseHelpers.attendanceOf(state, effectiveClassId)
    }
  val record =
    remember(semAttendance, selectedDate) {
      semAttendance.firstOrNull { it.d == selectedDate }
    }
  val presentIds = record?.p.orEmpty()
  val presentCount = presentIds.count { id -> students.any { it.id == id } }
  val scheduledModule =
    remember(state.j, state.m, state.cur, effectiveClassId, selectedDate) {
      CourseHelpers.moduleOnDate(state, effectiveClassId, selectedDate)
    }
  val doneCount =
    remember(scheduledModule, students, state.done) {
      if (scheduledModule == null) 0
      else students.count { CourseHelpers.isModuleDone(state, it.id, scheduledModule.id) }
    }
  val classOptions = remember(state.k) { state.k.map { it.id to it.nama } }
  var isRecapMode by rememberSaveable { mutableStateOf(false) }
  var pendingOverrideStudent by remember { mutableStateOf<Siswa?>(null) }

  val recordedDates =
    remember(semAttendance) {
      semAttendance.map { it.d }.distinct().sorted()
    }
  val recordsByDate =
    remember(semAttendance) {
      semAttendance.associateBy { it.d }
    }
  val scheduledCount =
    remember(state.j, state.cur, effectiveClassId) {
      CourseHelpers.scheduleOf(state, effectiveClassId).count { it.st != "batal" }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      ScreenHeader(
        eyebrow = "Kehadiran Siswa",
        title = "Absensi",
        subtitle =
          if (isRecapMode) "Rekap kehadiran semester (${recordedDates.size} pertemuan tercatat)"
          else "$presentCount dari ${students.size} hadir",
        trailing = {
          GhostButton(
            text = "Kembali",
            onClick = onBack,
            leadingIcon = Icons.AutoMirrored.Filled.ArrowBack,
            testTag = "absen_back_button",
          )
        },
      )
    }

    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          listOf(
            false to "Catat Tanggal",
            true to "Rekap Semester",
          ).forEach { (recap, label) ->
            val selected = isRecapMode == recap
            Surface(
              onClick = { isRecapMode = recap },
              modifier =
                Modifier.weight(1f)
                  .testTag(if (recap) "absen_mode_rekap" else "absen_mode_catat"),
              shape = RoundedCornerShape(10.dp),
              color =
                if (selected) MaterialTheme.colorScheme.primary
                else androidx.compose.ui.graphics.Color.Transparent,
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color =
                  if (selected) MaterialTheme.colorScheme.onPrimary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
              )
            }
          }
        }
      }
    }

    if (!isRecapMode) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (classOptions.isNotEmpty()) {
            SelectDropdown(
              label = "Kelas",
              selectedKey = effectiveClassId,
              options = classOptions,
              onSelect = onSelectClass,
              modifier = Modifier.weight(1f),
              testTag = "absen_class_picker",
            )
          }
          DatePickerField(
            label = "Tanggal",
            dateIso = selectedDate,
            onDateChange = onSelectDate,
            modifier = Modifier.weight(1f),
            testTag = "absen_date_picker",
          )
        }
      }

      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = ext.goldSoft,
          border = BorderStroke(1.dp, ext.goldAccent.copy(alpha = 0.35f)),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            if (scheduledModule != null) {
              Text(
                "Praktik hari ini: ${scheduledModule.judul}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                "$doneCount dari ${students.size} siswa sudah mempelajari modul ini. Ketuk siswa yang belum belajar jika ingin melakukan override kehadiran oleh instruktur.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              Text(
                "Tidak ada pertemuan atau modul terjadwal pada tanggal ini.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      if (students.isEmpty()) {
        item {
          EmptyStateBox(
            icon = Icons.Filled.EventAvailable,
            title = "Belum ada siswa di kelas ini",
            subtitle = "Tambahkan siswa ke kelas terlebih dahulu.",
          )
        }
      } else {
        items(students, key = { it.id }) { student ->
          val isPresent = presentIds.contains(student.id)
          val hasStudied =
            scheduledModule == null || CourseHelpers.isModuleDone(state, student.id, scheduledModule.id)
          val needsOverrideConfirm = scheduledModule != null && !hasStudied && !isPresent
          val isOverridePresent = isPresent && scheduledModule != null && !hasStudied

          val handleToggle = { targetChecked: Boolean ->
            if (targetChecked && needsOverrideConfirm) {
              pendingOverrideStudent = student
            } else {
              onToggleAttendance(student.id, targetChecked, false)
            }
          }

          val bg by
            animateColorAsState(
              if (isPresent) ext.okBg else MaterialTheme.colorScheme.surface,
              label = "absen_bg",
            )
          val borderColor by
            animateColorAsState(
              if (isPresent) ext.okFg else MaterialTheme.colorScheme.outline,
              label = "absen_border",
            )

          Surface(
            modifier =
              Modifier.fillMaxWidth()
                .alpha(if (needsOverrideConfirm) 0.86f else 1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable { handleToggle(!isPresent) }
                .testTag("absen_row_${student.id}"),
            shape = RoundedCornerShape(14.dp),
            color = bg,
            border = BorderStroke(1.dp, borderColor),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Checkbox(
                checked = isPresent,
                onCheckedChange = { checked -> handleToggle(checked) },
                colors = CheckboxDefaults.colors(checkedColor = ext.okFg),
                modifier = Modifier.testTag("absen_checkbox_${student.id}"),
              )
              InitialAvatar(student.nama, size = 38.dp)
              Text(
                student.nama,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (scheduledModule != null) {
                StatusTag(
                  text =
                    when {
                      isOverridePresent -> "Override hadir"
                      hasStudied -> "Sudah belajar"
                      else -> "Belum belajar"
                    },
                  tone =
                    when {
                      isOverridePresent -> TagTone.GOLD
                      hasStudied -> TagTone.OK
                      else -> TagTone.WARN
                    },
                )
              }
            }
          }
        }
      }
    } else {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (classOptions.isNotEmpty()) {
            SelectDropdown(
              label = "Kelas",
              selectedKey = effectiveClassId,
              options = classOptions,
              onSelect = onSelectClass,
              modifier = Modifier.weight(1f),
              testTag = "absen_rekap_class_picker",
            )
          }
          GhostButton(
            text = "Ekspor CSV",
            onClick = { if (effectiveClassId.isNotBlank()) onExportCsv(effectiveClassId) },
            enabled = effectiveClassId.isNotBlank(),
            leadingIcon = Icons.Filled.Download,
            testTag = "absen_export_csv_button",
          )
        }
      }

      if (recordedDates.isEmpty() || students.isEmpty()) {
        item {
          EmptyStateBox(
            icon = Icons.Filled.EventAvailable,
            title = if (students.isEmpty()) "Belum ada siswa di kelas ini" else "Belum ada catatan absensi",
            subtitle =
              if (students.isEmpty()) "Tambahkan siswa ke kelas terlebih dahulu."
              else "Catat kehadiran pada tab Catat Tanggal untuk melihat rekap semester.",
          )
        }
      } else {
        val totalSlots = students.size * recordedDates.size
        val totalPresent =
          students.sumOf { s -> recordedDates.count { d -> recordsByDate[d]?.p?.contains(s.id) == true } }
        val avgPct = if (totalSlots > 0) Math.round(totalPresent * 100f / totalSlots) else 0

        item {
          PremiumCard(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Ringkasan Kehadiran", style = MaterialTheme.typography.titleMedium)
                Text(
                  "${recordedDates.size} pertemuan tercatat · $scheduledCount pertemuan terjadwal",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              StatusTag("$avgPct% rata-rata", TagTone.GOLD)
            }
            Spacer(Modifier.height(10.dp))
            AnimatedBar(progress = avgPct / 100f, fillColor = ext.goldAccent)
          }
        }

        items(students, key = { "rekap_${it.id}" }) { student ->
          val presentDays =
            recordedDates.count { d -> recordsByDate[d]?.p?.contains(student.id) == true }
          val pct =
            if (recordedDates.isNotEmpty()) Math.round(presentDays * 100f / recordedDates.size) else 0
          val (tone, barColor) =
            when {
              pct >= 75 -> TagTone.OK to ext.okFg
              pct >= 50 -> TagTone.WARN to ext.warnFg
              else -> TagTone.BAD to ext.badFg
            }

          PremiumCard(
            modifier = Modifier.fillMaxWidth().testTag("absen_rekap_row_${student.id}"),
            contentPadding = 12.dp,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              InitialAvatar(student.nama, size = 38.dp)
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  student.nama,
                  style = MaterialTheme.typography.titleSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                AnimatedBar(progress = pct / 100f, fillColor = barColor, height = 5.dp)
                Spacer(Modifier.height(4.dp))
                Text(
                  "Hadir $presentDays dari ${recordedDates.size} pertemuan",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              StatusTag("$pct%", tone)
            }
          }
        }
      }
    }
  }

  pendingOverrideStudent?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingOverrideStudent = null },
      title = { Text("Override Kehadiran") },
      text = {
        Text(
          "${target.nama} belum menandai modul \"${scheduledModule?.judul.orEmpty()}\" selesai. Tetap tandai hadir secara manual?"
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onToggleAttendance(target.id, true, true)
            pendingOverrideStudent = null
          },
          modifier = Modifier.testTag("confirm_override_absen_button"),
        ) {
          Text("Hadirkan (Override)")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { pendingOverrideStudent = null },
          modifier = Modifier.testTag("cancel_override_absen_button"),
        ) {
          Text("Batal")
        }
      },
    )
  }
}
