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
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.ui.components.CompactFilterDropdown
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.GhostButton
import com.example.ui.components.HeroCard
import com.example.ui.components.InitialAvatar
import com.example.ui.components.PremiumCard
import com.example.ui.components.PremiumSearchField
import com.example.ui.components.PrimaryButton
import com.example.ui.components.RevenueBarChart
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatTile
import com.example.ui.components.StatusTag
import com.example.ui.components.TagTone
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
  val visibleClasses =
    remember(state.k, activeInstructor) {
      state.k.filter { CourseHelpers.classHasInstructor(it, activeInstructor) }
    }
  val visibleClassIds = remember(visibleClasses) { visibleClasses.map { it.id }.toSet() }
  val enrolledStudents =
    remember(state.s, visibleClassIds) {
      state.s.filter { it.kelas.isNotBlank() && it.kelas in visibleClassIds }
    }
  val targetTotal =
    remember(enrolledStudents, state.k) {
      enrolledStudents.sumOf { CourseHelpers.studentBill(state, it) }
    }
  val collectedTotal =
    remember(enrolledStudents, state.p, state.k, state.cur) {
      enrolledStudents.sumOf { min(CourseHelpers.studentPaid(state, it), CourseHelpers.studentBill(state, it)) }
    }
  val unpaidStudents =
    remember(enrolledStudents, state.p, state.k, state.cur) {
      enrolledStudents.filter { CourseHelpers.studentRemaining(state, it) > 0L }
    }
  val visibleModuleCount =
    remember(state.m, visibleClassIds, activeInstructor) {
      if (activeInstructor.isBlank()) state.m.size else state.m.count { it.k in visibleClassIds }
    }
  val semesterPayments =
    remember(state.p, state.cur, state.s, visibleClassIds, activeInstructor) {
      state.p.filter { pay ->
        pay.sem == state.cur &&
          (activeInstructor.isBlank() ||
            CourseHelpers.findSiswa(state, pay.siswa)?.kelas in visibleClassIds)
      }
    }
  val todayDay = remember { CourseHelpers.todayDayName() }
  val todayClasses =
    remember(visibleClasses, todayDay) {
      visibleClasses
        .filter { it.isAktif && it.hari == todayDay }
        .sortedBy { it.jam }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      ScreenHeader(
        eyebrow = "Beranda Eksekutif",
        title = "Selamat datang kembali",
        subtitle = CourseHelpers.fullTodayID(),
        trailing = {
          GhostButton(
            text = "Atur semester",
            onClick = onOpenSemesterSettings,
            testTag = "dash_semester_button",
          )
        },
      )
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
        StatTile(
          label = "Siswa aktif",
          value = enrolledStudents.size.toString(),
          modifier = Modifier.weight(1f),
          icon = Icons.Filled.People,
        )
        StatTile(
          label = "Kelas",
          value = visibleClasses.size.toString(),
          modifier = Modifier.weight(1f),
          icon = Icons.Filled.Computer,
        )
        StatTile(
          label = "Modul",
          value = visibleModuleCount.toString(),
          modifier = Modifier.weight(1f),
          icon = Icons.Filled.Book,
        )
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
              StatusTag("Total ${CourseHelpers.rp(semesterPayments.sumOf { it.jumlah })}", TagTone.GOLD)
            }
            Spacer(Modifier.height(10.dp))
            RevenueBarChart(payments = semesterPayments)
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
              StatusTag("Total ${CourseHelpers.rp(semesterPayments.sumOf { it.jumlah })}", TagTone.GOLD)
            }
            Spacer(Modifier.height(10.dp))
            RevenueBarChart(payments = semesterPayments)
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
  val trimmedQuery = remember(query) { query.trim().lowercase() }
  val filtered =
    remember(state.s, state.k, trimmedQuery, classFilter) {
      state.s.filter { s ->
        val matchesClass = classFilter.isBlank() || s.kelas == classFilter
        if (!matchesClass) return@filter false
        if (trimmedQuery.isEmpty()) true
        else {
          val kelasName = CourseHelpers.findKelas(state, s.kelas)?.nama.orEmpty()
          s.nama.lowercase().contains(trimmedQuery) ||
            s.hp.lowercase().contains(trimmedQuery) ||
            kelasName.lowercase().contains(trimmedQuery)
        }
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
      ScreenHeader(
        eyebrow = "Direktori Peserta",
        title = "Siswa",
        subtitle = "${state.s.size} siswa · ${sem?.nama ?: ""}",
        trailing = {
          PrimaryButton(
            text = "Tambah siswa",
            onClick = onAddStudent,
            testTag = "add_student_button",
          )
        },
      )
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          PremiumSearchField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = "Cari nama, HP...",
            modifier = Modifier.weight(1.35f),
            testTag = "student_search_input",
          )
          CompactFilterDropdown(
            selectedKey = classFilter,
            options = filterOptions,
            onSelect = onClassFilterChange,
            modifier = Modifier.weight(1f),
            testTag = "student_class_filter",
          )
        }
        if (trimmedQuery.isNotEmpty() || classFilter.isNotBlank()) {
          Text(
            text = "Menampilkan ${filtered.size} dari ${state.s.size} siswa",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
          )
        }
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
