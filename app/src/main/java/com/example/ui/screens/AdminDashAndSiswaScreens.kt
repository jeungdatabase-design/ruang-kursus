package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CourseState
import com.example.data.model.Siswa
import com.example.ui.components.AnimatedBar
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.GhostButton
import com.example.ui.components.HeroCard
import com.example.ui.components.InitialAvatar
import com.example.ui.components.PremiumCard
import com.example.ui.components.PremiumFieldShape
import com.example.ui.components.PrimaryButton
import com.example.ui.components.RevenueBarChart
import com.example.ui.components.SelectDropdown
import com.example.ui.components.StatTile
import com.example.ui.components.StatusTag
import com.example.ui.components.TagTone
import com.example.ui.components.premiumFieldColors
import com.example.ui.theme.LocalExtendedColors
import com.example.util.CourseHelpers
import kotlin.math.min

@Composable
fun AdminDashScreen(
  state: CourseState,
  activeInstructor: String,
  isWide: Boolean,
  onOpenSemesterSettings: () -> Unit,
  onOpenAttendance: (String) -> Unit,
  onQuickPay: (Siswa) -> Unit,
) {
  val ext = LocalExtendedColors.current
  val sem = remember(state.sem, state.cur) { CourseHelpers.activeSemester(state) }
  val semPc = remember(sem) { CourseHelpers.semesterPercent(sem) }
  val targetTotal = remember(state.s, state.k) { state.s.sumOf { CourseHelpers.studentBill(state, it) } }
  val collectedTotal =
    remember(state.s, state.p, state.k, state.cur) {
      state.s.sumOf { min(CourseHelpers.studentPaid(state, it), CourseHelpers.studentBill(state, it)) }
    }
  val unpaidStudents =
    remember(state.s, state.p, state.k, state.cur) {
      state.s.filter { CourseHelpers.studentRemaining(state, it) > 0L && it.kelas.isNotBlank() }
    }
  val todayDay = remember { CourseHelpers.todayDayName() }
  val todayClasses =
    remember(state.k, todayDay, activeInstructor) {
      state.k
        .filter { it.isAktif && it.hari == todayDay && CourseHelpers.classHasInstructor(it, activeInstructor) }
        .sortedBy { it.jam }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Selamat datang kembali", style = MaterialTheme.typography.headlineLarge)
          Spacer(Modifier.height(2.dp))
          Text(
            CourseHelpers.fullTodayID(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(Modifier.width(10.dp))
        GhostButton(
          text = "Atur semester",
          onClick = onOpenSemesterSettings,
          testTag = "dash_semester_button",
        )
      }
    }

    item {
      HeroCard {
        if (isWide) {
          Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(modifier = Modifier.weight(1.2f)) {
              Text("Semester aktif", style = MaterialTheme.typography.bodySmall, color = ext.heroMuted)
              Text(sem?.nama ?: "–", style = MaterialTheme.typography.headlineMedium, color = Color.White)
              Text(
                "${CourseHelpers.tglID(sem?.mulai.orEmpty())} – ${CourseHelpers.tglID(sem?.selesai.orEmpty())}",
                style = MaterialTheme.typography.bodySmall,
                color = ext.heroMuted,
              )
              Spacer(Modifier.height(10.dp))
              AnimatedBar(
                progress = semPc / 100f,
                trackColor = Color.White.copy(alpha = 0.14f),
                fillColor = ext.heroAccent,
              )
              Spacer(Modifier.height(4.dp))
              Text("$semPc% semester berjalan", style = MaterialTheme.typography.bodySmall, color = ext.heroMuted)
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                "Biaya terkumpul semester ini",
                style = MaterialTheme.typography.bodySmall,
                color = ext.heroMuted,
              )
              Text(
                CourseHelpers.rp(collectedTotal),
                style = MaterialTheme.typography.displaySmall,
                color = ext.heroAccent,
              )
              Text(
                "dari target ${CourseHelpers.rp(targetTotal)}",
                style = MaterialTheme.typography.bodySmall,
                color = ext.heroMuted,
              )
              Spacer(Modifier.height(10.dp))
              AnimatedBar(
                progress = if (targetTotal > 0L) collectedTotal.toFloat() / targetTotal.toFloat() else 0f,
                trackColor = Color.White.copy(alpha = 0.14f),
                fillColor = ext.heroAccent,
              )
            }
          }
        } else {
          Text("Semester aktif", style = MaterialTheme.typography.bodySmall, color = ext.heroMuted)
          Text(sem?.nama ?: "–", style = MaterialTheme.typography.headlineMedium, color = Color.White)
          Text(
            "${CourseHelpers.tglID(sem?.mulai.orEmpty())} – ${CourseHelpers.tglID(sem?.selesai.orEmpty())}",
            style = MaterialTheme.typography.bodySmall,
            color = ext.heroMuted,
          )
          Spacer(Modifier.height(10.dp))
          AnimatedBar(
            progress = semPc / 100f,
            trackColor = Color.White.copy(alpha = 0.14f),
            fillColor = ext.heroAccent,
          )
          Spacer(Modifier.height(4.dp))
          Text("$semPc% semester berjalan", style = MaterialTheme.typography.bodySmall, color = ext.heroMuted)
          Spacer(Modifier.height(14.dp))
          HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
          Spacer(Modifier.height(12.dp))
          Text(
            "Biaya terkumpul semester ini",
            style = MaterialTheme.typography.bodySmall,
            color = ext.heroMuted,
          )
          Text(
            CourseHelpers.rp(collectedTotal),
            style = MaterialTheme.typography.headlineLarge,
            color = ext.heroAccent,
          )
          Text(
            "dari target ${CourseHelpers.rp(targetTotal)}",
            style = MaterialTheme.typography.bodySmall,
            color = ext.heroMuted,
          )
          Spacer(Modifier.height(8.dp))
          AnimatedBar(
            progress = if (targetTotal > 0L) collectedTotal.toFloat() / targetTotal.toFloat() else 0f,
            trackColor = Color.White.copy(alpha = 0.14f),
            fillColor = ext.heroAccent,
          )
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StatTile("Siswa aktif", state.s.size.toString(), Modifier.weight(1f))
        StatTile("Kelas", state.k.size.toString(), Modifier.weight(1f))
        StatTile("Modul", state.m.size.toString(), Modifier.weight(1f))
      }
    }

    item {
      if (isWide) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          PremiumCard(modifier = Modifier.weight(1.3f)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Pemasukan 6 bulan", style = MaterialTheme.typography.titleMedium)
              StatusTag("Total ${CourseHelpers.rp(state.p.sumOf { it.jumlah })}", TagTone.GOLD)
            }
            Spacer(Modifier.height(10.dp))
            RevenueBarChart(payments = state.p)
          }
          PremiumCard(modifier = Modifier.weight(1f)) {
            TodayClassesSection(state, todayClasses, activeInstructor, onOpenAttendance)
          }
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          PremiumCard(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Pemasukan 6 bulan", style = MaterialTheme.typography.titleMedium)
              StatusTag("Total ${CourseHelpers.rp(state.p.sumOf { it.jumlah })}", TagTone.GOLD)
            }
            Spacer(Modifier.height(10.dp))
            RevenueBarChart(payments = state.p)
          }
          PremiumCard(modifier = Modifier.fillMaxWidth()) {
            TodayClassesSection(state, todayClasses, activeInstructor, onOpenAttendance)
          }
        }
      }
    }

    item {
      PremiumCard(modifier = Modifier.fillMaxWidth()) {
        Text(
          "Belum lunas semester ini (${unpaidStudents.size})",
          style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(8.dp))
        if (unpaidStudents.isEmpty()) {
          Text(
            "Semua siswa sudah lunas semester ini.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 12.dp),
          )
        } else {
          unpaidStudents.forEachIndexed { index, student ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            val kelasName = CourseHelpers.findKelas(state, student.kelas)?.nama ?: "Tanpa kelas"
            val rem = CourseHelpers.studentRemaining(state, student)
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              InitialAvatar(student.nama, size = 44.dp)
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  student.nama,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.ExtraBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  kelasName,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(5.dp))
                StatusTag(text = "Sisa ${CourseHelpers.rp(rem)}", tone = TagTone.WARN)
              }
              PrimaryButton(
                text = "Bayar",
                onClick = { onQuickPay(student) },
                modifier = Modifier.defaultMinSize(minWidth = 84.dp),
                testTag = "dash_pay_${student.id}",
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TodayClassesSection(
  state: CourseState,
  todayClasses: List<com.example.data.model.Kelas>,
  activeInstructor: String,
  onOpenAttendance: (String) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text("Kelas hari ini", style = MaterialTheme.typography.titleMedium)
    if (activeInstructor.isNotBlank()) {
      StatusTag(activeInstructor, TagTone.GOLD)
    }
  }
  Spacer(Modifier.height(8.dp))
  if (todayClasses.isEmpty()) {
    Text(
      if (activeInstructor.isNotBlank()) "Tidak ada kelas untuk $activeInstructor hari ini."
      else "Tidak ada kelas hari ini.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(vertical = 12.dp),
    )
  } else {
    todayClasses.forEachIndexed { index, kelas ->
      if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
      val count = state.s.count { it.kelas == kelas.id }
      Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StatusTag(text = kelas.jam, tone = TagTone.MUTED)
        Column(modifier = Modifier.weight(1f)) {
          Text(
            kelas.nama,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            "${kelas.ins} · $count siswa",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        GhostButton(
          text = "Absen",
          onClick = { onOpenAttendance(kelas.id) },
          testTag = "dash_absen_${kelas.id}",
        )
      }
    }
  }
}

@Composable
fun AdminSiswaScreen(
  state: CourseState,
  query: String,
  classFilter: String,
  onQueryChange: (String) -> Unit,
  onClassFilterChange: (String) -> Unit,
  onAddStudent: () -> Unit,
  onEditStudent: (Siswa) -> Unit,
) {
  val sem = remember(state.sem, state.cur) { CourseHelpers.activeSemester(state) }
  val filtered =
    remember(state.s, query, classFilter) {
      state.s.filter { s ->
        s.nama.contains(query, ignoreCase = true) && (classFilter.isBlank() || s.kelas == classFilter)
      }
    }
  val filterOptions =
    remember(state.k) {
      listOf("" to "Semua kelas") + state.k.map { it.id to it.nama }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Siswa", style = MaterialTheme.typography.headlineLarge)
          Text(
            "${state.s.size} siswa · ${sem?.nama ?: ""}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        PrimaryButton(
          text = "Tambah siswa",
          onClick = onAddStudent,
          testTag = "add_student_button",
        )
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = query,
          onValueChange = onQueryChange,
          placeholder = { Text("Cari nama siswa") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          singleLine = true,
          shape = PremiumFieldShape,
          colors = premiumFieldColors(),
          modifier = Modifier.weight(1.2f).testTag("student_search_input"),
        )
        SelectDropdown(
          label = "",
          selectedKey = classFilter,
          options = filterOptions,
          onSelect = onClassFilterChange,
          modifier = Modifier.weight(1f),
          testTag = "student_class_filter",
        )
      }
    }

    if (filtered.isEmpty()) {
      item {
        EmptyStateBox(
          icon = Icons.Filled.People,
          title = "Tidak ada siswa yang cocok",
          subtitle = "Ubah kata kunci pencarian atau tambahkan siswa baru.",
        )
      }
    } else {
      items(filtered, key = { it.id }) { student ->
        val kelasName = CourseHelpers.findKelas(state, student.kelas)?.nama ?: "Tanpa kelas"
        val rem = CourseHelpers.studentRemaining(state, student)
        PremiumCard(
          modifier = Modifier.fillMaxWidth().testTag("student_card_${student.id}"),
          contentPadding = 14.dp,
          onClick = { onEditStudent(student) },
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            InitialAvatar(student.nama)
            Column(modifier = Modifier.weight(1f)) {
              Text(
                student.nama,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                "$kelasName · ${student.hp}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (rem > 0L) {
              StatusTag("Sisa ${CourseHelpers.rp(rem)}", TagTone.WARN)
            } else {
              StatusTag("Lunas", TagTone.OK)
            }
            Icon(
              Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            )
          }
        }
      }
    }
  }
}
