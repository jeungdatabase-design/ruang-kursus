package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CourseState
import com.example.data.model.Modul
import com.example.data.model.ModuleType
import com.example.ui.components.AnimatedBar
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.GhostButton
import com.example.ui.components.GoldButton
import com.example.ui.components.HeroCard
import com.example.ui.components.PremiumCard
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusTag
import com.example.ui.components.TagTone
import com.example.ui.theme.LocalExtendedColors
import com.example.util.CourseHelpers

@Composable
fun StudentBelajarScreen(
  state: CourseState,
  onOpenModule: (Modul) -> Unit,
) {
  val ext = LocalExtendedColors.current
  val student = remember(state.s, state.me) { CourseHelpers.findSiswa(state, state.me) }
  val kelas = remember(state.k, student) { student?.let { CourseHelpers.findKelas(state, it.kelas) } }
  val isClassActive = kelas?.isAktif ?: false
  val mods =
    remember(state.m, student, isClassActive) {
      if (student != null && isClassActive) CourseHelpers.modulesOf(state, student.kelas)
      else emptyList()
    }
  val doneCount =
    remember(mods, state.done, student) {
      if (student == null) 0 else mods.count { CourseHelpers.isModuleDone(state, student.id, it.id) }
    }
  val pct = if (mods.isNotEmpty()) Math.round(doneCount.toFloat() / mods.size * 100f) else 0
  val nextModule =
    remember(mods, state.done, student) {
      if (student == null) null else mods.firstOrNull { !CourseHelpers.isModuleDone(state, student.id, it.id) }
    }
  val firstName = student?.nama?.split(" ")?.firstOrNull().orEmpty()

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      ScreenHeader(
        eyebrow = "Portal Belajar",
        title = "Halo, $firstName",
        subtitle = kelas?.nama ?: "Belum terdaftar di kelas",
      )
    }

    item {
      HeroCard(contentPadding = 16.dp) {
        Text("Progres belajar", style = MaterialTheme.typography.bodySmall, color = ext.heroMuted)
        Text(
          "$doneCount dari ${mods.size} modul selesai",
          style = MaterialTheme.typography.headlineSmall,
          color = Color.White,
        )
        Spacer(Modifier.height(6.dp))
        AnimatedBar(
          progress = pct / 100f,
          trackColor = Color.White.copy(alpha = 0.14f),
          fillColor = ext.heroAccent,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          "$pct% tuntas · modul dibuka berurutan",
          style = MaterialTheme.typography.bodySmall,
          color = ext.heroMuted,
        )
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
        Spacer(Modifier.height(10.dp))
        if (nextModule != null) {
          val nextIdx = mods.indexOfFirst { it.id == nextModule.id } + 1
          Text("Lanjutkan belajar", style = MaterialTheme.typography.bodySmall, color = ext.heroMuted)
          Text(nextModule.judul, style = MaterialTheme.typography.titleMedium, color = Color.White)
          Spacer(Modifier.height(8.dp))
          GoldButton(
            text = "Buka modul $nextIdx",
            onClick = { onOpenModule(nextModule) },
            testTag = "continue_learning_button",
          )
        } else {
          Text("Status", style = MaterialTheme.typography.bodySmall, color = ext.heroMuted)
          Text(
            if (mods.isNotEmpty()) "Semua modul tuntas" else "Belum ada modul",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
          )
        }
      }
    }

    item {
      Text("Daftar modul", style = MaterialTheme.typography.titleLarge)
    }

    if (mods.isEmpty()) {
      item {
        EmptyStateBox(
          icon = Icons.Filled.Book,
          title = "Belum ada modul",
          subtitle = if (isClassActive) "Instruktur belum memberikan modul." else "Kelas ini sedang nonaktif.",
        )
      }
    } else {
      items(mods.indices.toList(), key = { mods[it].id }) { index ->
        val modul = mods[index]
        val isDone = student != null && CourseHelpers.isModuleDone(state, student.id, modul.id)
        val isUnlocked = student != null && CourseHelpers.isModuleUnlocked(state, student.id, modul)
        val practice = CourseHelpers.modulePracticeLabel(state, modul)

        val isNextActive = isUnlocked && !isDone && nextModule?.id == modul.id
        PremiumCard(
          modifier =
            Modifier.fillMaxWidth()
              .alpha(if (isUnlocked) 1f else 0.72f)
              .testTag("student_module_card_${modul.id}"),
          borderColor =
            if (isNextActive) ext.goldAccent.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outline,
          contentPadding = 12.dp,
          onClick = { onOpenModule(modul) },
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            when {
              isDone ->
                Box(
                  modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(ext.okBg),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Filled.Check, contentDescription = "Selesai", tint = ext.okFg, modifier = Modifier.size(20.dp))
                }
              !isUnlocked ->
                Box(
                  modifier =
                    Modifier.size(40.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .background(MaterialTheme.colorScheme.background),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    Icons.Filled.Lock,
                    contentDescription = "Terkunci",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                  )
                }
              else ->
                Box(
                  modifier =
                    Modifier.size(40.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .background(Brush.linearGradient(listOf(ext.heroStart, ext.heroEnd))),
                  contentAlignment = Alignment.Center,
                ) {
                  Text("${index + 1}", style = MaterialTheme.typography.titleMedium, color = ext.heroAccent)
                }
            }

            Column(modifier = Modifier.weight(1f)) {
              Text(
                modul.judul,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(Modifier.height(4.dp))
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                StatusTag(ModuleType.fromKey(modul.tipe).label, TagTone.GOLD)
                Text(
                  when {
                    !isUnlocked -> "Selesaikan modul $index dulu"
                    isDone -> "Selesai"
                    else -> "Siap dipelajari"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (practice.isNotBlank()) {
                Text(
                  practice,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            StatusTag(
              text = when {
                isDone -> "Selesai"
                !isUnlocked -> "Terkunci"
                else -> "Mulai"
              },
              tone = when {
                isDone -> TagTone.OK
                !isUnlocked -> TagTone.MUTED
                else -> TagTone.WARN
              },
            )
            if (isUnlocked) {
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
}

@Composable
fun StudentJadwalScreen(
  state: CourseState,
  onOpenModule: (Modul) -> Unit,
) {
  val ext = LocalExtendedColors.current
  val student = remember(state.s, state.me) { CourseHelpers.findSiswa(state, state.me) }
  val kelas = remember(state.k, student) { student?.let { CourseHelpers.findKelas(state, it.kelas) } }
  val sem = remember(state.sem, state.cur) { CourseHelpers.activeSemester(state) }
  val today = remember { CourseHelpers.todayIso() }
  val schedule =
    remember(state.j, state.cur, student) {
      if (student == null) emptyList() else CourseHelpers.scheduleOf(state, student.kelas)
    }
  val activeMeetings = remember(schedule) { schedule.filter { it.st != "batal" } }
  val pastCount = remember(activeMeetings, today) { activeMeetings.count { it.tgl < today } }
  val laptopPlan =
    remember(state.k, state.s, student) {
      if (student == null) null else CourseHelpers.laptopPlan(state, student.kelas)
    }
  val myGroupIdx =
    remember(laptopPlan, student) {
      if (laptopPlan == null || student == null) -1
      else {
        val idx = laptopPlan.students.indexOfFirst { it.id == student.id }
        if (idx >= 0) laptopPlan.groupOf(idx) else 0
      }
    }
  val nextIdx =
    remember(activeMeetings, today, laptopPlan, myGroupIdx) {
      activeMeetings.indexOfFirst { m ->
        val j = activeMeetings.indexOf(m)
        m.tgl >= today && (laptopPlan == null || laptopPlan.mode != "gilir" || j % laptopPlan.groupCount == myGroupIdx)
      }
    }
  val nextMeeting = if (nextIdx >= 0) activeMeetings[nextIdx] else null
  val nextTime =
    if (nextMeeting != null && laptopPlan != null && laptopPlan.mode == "sesi") {
      CourseHelpers.addMinutes(nextMeeting.jam, myGroupIdx * laptopPlan.durationMinutes)
    } else nextMeeting?.jam
  val nextMod = nextMeeting?.let { CourseHelpers.moduleForMeeting(state, it, nextIdx) }

  val grouped =
    remember(schedule, state.m, state.s, state.done, laptopPlan) {
      var activeCounter = 0
      val indexed =
        schedule.map { item ->
          val activeIdx = if (item.st == "batal") -1 else activeCounter++
          item to activeIdx
        }
      indexed.groupBy { it.first.tgl.take(7) }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      ScreenHeader(
        eyebrow = "Agenda Saya",
        title = "Jadwal pertemuan",
        subtitle = "${kelas?.nama.orEmpty()} · ${sem?.nama.orEmpty()}",
      )
    }

    item {
      HeroCard(contentPadding = 16.dp) {
        if (nextMeeting != null) {
          Text(
            (if (laptopPlan?.mode == "gilir") "Giliran hadirmu berikutnya" else "Pertemuan berikutnya") +
              " · ${CourseHelpers.kapan(nextMeeting.tgl, today)}",
            style = MaterialTheme.typography.bodySmall,
            color = ext.heroMuted,
          )
          Text(CourseHelpers.hariTgl(nextMeeting.tgl), style = MaterialTheme.typography.titleLarge, color = Color.White)
          Text(
            "Pukul ${nextTime.orEmpty()} · ${CourseHelpers.meetingTopic(state, nextMeeting, nextIdx)}" +
              if (nextMeeting.ruang.isNotBlank()) " · ${nextMeeting.ruang}" else "",
            style = MaterialTheme.typography.bodySmall,
            color = ext.heroMuted,
          )
          if (nextMod != null && student != null) {
            Spacer(Modifier.height(6.dp))
            if (CourseHelpers.isModuleDone(state, student.id, nextMod.id)) {
              Text(
                "Modul praktik: ${nextMod.judul} · sudah dipelajari",
                style = MaterialTheme.typography.bodySmall,
                color = ext.heroAccent,
              )
            } else {
              val targetUnlocked = CourseHelpers.isModuleUnlocked(state, student.id, nextMod)
              val allClassMods = CourseHelpers.modulesOf(state, nextMeeting.k)
              val targetIdx = allClassMods.indexOfFirst { it.id == nextMod.id }
              val pendingUpToTarget =
                if (targetIdx >= 0) {
                  allClassMods.take(targetIdx + 1).filter { !CourseHelpers.isModuleDone(state, student.id, it.id) }
                } else emptyList()
              val firstPending =
                if (targetUnlocked) nextMod
                else {
                  pendingUpToTarget.firstOrNull { CourseHelpers.isModuleUnlocked(state, student.id, it) }
                    ?: pendingUpToTarget.firstOrNull()
                    ?: nextMod
                }
              Text(
                "Wajib dipelajari sebelum praktik: ${nextMod.judul}",
                style = MaterialTheme.typography.bodySmall,
                color = ext.heroAccent,
                fontWeight = FontWeight.Bold,
              )
              Spacer(Modifier.height(8.dp))
              GoldButton(
                text =
                  if (firstPending.id == nextMod.id) "Pelajari modul sekarang"
                  else "Mulai: ${firstPending.judul}",
                onClick = { onOpenModule(firstPending) },
                testTag = "schedule_open_module_button",
              )
              if (firstPending.id != nextMod.id) {
                Spacer(Modifier.height(4.dp))
                Text(
                  "${pendingUpToTarget.size} modul perlu diselesaikan berurutan sebelum modul praktik.",
                  style = MaterialTheme.typography.bodySmall,
                  color = ext.heroMuted,
                )
              }
            }
          }
        } else {
          Text("Pertemuan berikutnya", style = MaterialTheme.typography.bodySmall, color = ext.heroMuted)
          Text("Belum dijadwalkan", style = MaterialTheme.typography.titleLarge, color = Color.White)
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Perjalanan semester", style = MaterialTheme.typography.bodySmall, color = ext.heroMuted)
          Text(
            "$pastCount/${activeMeetings.size} pertemuan",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold,
          )
        }
        Spacer(Modifier.height(6.dp))
        AnimatedBar(
          progress = if (activeMeetings.isNotEmpty()) pastCount.toFloat() / activeMeetings.size else 0f,
          trackColor = Color.White.copy(alpha = 0.14f),
          fillColor = ext.heroAccent,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          "Instruktur: ${kelas?.ins ?: "–"}",
          style = MaterialTheme.typography.bodySmall,
          color = ext.heroMuted,
        )
      }
    }

    if (laptopPlan != null && student != null) {
      item {
        val studentIdx = laptopPlan.students.indexOfFirst { it.id == student.id }
        val (title, desc, mates) =
          when (laptopPlan.mode) {
            "bagi" -> {
              val j = studentIdx % laptopPlan.laptopCount
              val tList = laptopPlan.students.filterIndexed { idx, s -> idx % laptopPlan.laptopCount == j && s.id != student.id }
              Triple(
                "Laptop ${j + 1}",
                if (tList.isNotEmpty()) "Laptop ini dipakai bersama." else "Laptop ini hanya untukmu.",
                tList,
              )
            }
            "sesi" -> {
              val g = laptopPlan.groupOf(studentIdx)
              val slice =
                laptopPlan.students.subList(
                  g * laptopPlan.laptopCount,
                  minOf((g + 1) * laptopPlan.laptopCount, laptopPlan.students.size),
                ).filter { it.id != student.id }
              val kJam = laptopPlan.kelas.jam
              Triple(
                "Kelompok ${g + 1} · sesi ${CourseHelpers.addMinutes(kJam, g * laptopPlan.durationMinutes)}–${CourseHelpers.addMinutes(kJam, (g + 1) * laptopPlan.durationMinutes)}",
                "Datang sesuai jam sesi kelompokmu di setiap pertemuan.",
                slice,
              )
            }
            else -> {
              val g = laptopPlan.groupOf(studentIdx)
              val slice =
                laptopPlan.students.subList(
                  g * laptopPlan.laptopCount,
                  minOf((g + 1) * laptopPlan.laptopCount, laptopPlan.students.size),
                ).filter { it.id != student.id }
              Triple(
                "Kelompok ${g + 1} dari ${laptopPlan.groupCount}",
                "Kelompokmu hadir sekali tiap ${laptopPlan.groupCount} pertemuan, bergantian dengan kelompok lain.",
                slice,
              )
            }
          }
        PremiumCard(
          modifier = Modifier.fillMaxWidth(),
          borderColor = ext.goldAccent.copy(alpha = 0.4f),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(ext.goldSoft),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.Computer, contentDescription = null, tint = ext.goldText, modifier = Modifier.size(18.dp))
            }
            Text("Giliran laptop kamu", style = MaterialTheme.typography.titleMedium)
          }
          Spacer(Modifier.height(8.dp))
          Text(title, style = MaterialTheme.typography.titleLarge)
          Spacer(Modifier.height(4.dp))
          Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          if (mates.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
              "Teman: ${mates.joinToString(", ") { it.nama }}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    item {
      Text("Semua pertemuan", style = MaterialTheme.typography.titleLarge)
    }

    if (schedule.isEmpty()) {
      item {
        EmptyStateBox(
          icon = Icons.Filled.CalendarToday,
          title = "Belum ada jadwal",
          subtitle = "Instruktur belum menyusun jadwal pertemuan.",
        )
      }
    } else {
      grouped.forEach { (ym, rows) ->
        item(key = "shdr_$ym") {
          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              CourseHelpers.monthYearLabel(ym).uppercase(),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline)
            Text(
              "${rows.size} pertemuan",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        items(rows, key = { it.first.id }) { (meeting, activeIdx) ->
          MeetingCardRow(
            state = state,
            meeting = meeting,
            activeIndex = activeIdx,
            isAdmin = false,
            studentId = state.me,
            today = today,
            onClick = null,
          )
        }
      }
    }
  }
}

@Composable
fun StudentTagihanScreen(
  state: CourseState,
  onCopyText: (String, String) -> Unit,
  onOpenConfirmTransfer: () -> Unit,
  onExportPdf: () -> Unit,
  onOpenChangePin: () -> Unit,
) {
  val ext = LocalExtendedColors.current
  val student = remember(state.s, state.me) { CourseHelpers.findSiswa(state, state.me) }
  if (student == null) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        ScreenHeader(
          eyebrow = "Administrasi",
          title = "Tagihan",
        )
      }
      item {
        EmptyStateBox(
          icon = Icons.Filled.PriorityHigh,
          title = "Data siswa tidak ditemukan",
          subtitle = "Data akun Anda belum tersedia atau sudah berubah. Tarik layar untuk sinkronisasi atau hubungi instruktur.",
        )
      }
    }
    return
  }
  val kelas = CourseHelpers.findKelas(state, student.kelas)
  val sem = CourseHelpers.activeSemester(state)
  val payments =
    remember(state.p, student.id, state.cur) {
      state.p.filter { it.siswa == student.id && it.sem == state.cur }.sortedByDescending { it.tgl }
    }
  val confirmations =
    remember(state.kf, student.id, state.cur) {
      state.kf.filter { it.siswa == student.id && it.sem == state.cur }.sortedByDescending { it.tgl }
    }
  val totalBill = CourseHelpers.studentBill(state, student)
  val paidAmt = CourseHelpers.studentPaid(state, student)
  val rem = CourseHelpers.studentRemaining(state, student)
  val pct = if (totalBill > 0L) Math.round(paidAmt.toFloat() / totalBill * 100f).coerceIn(0, 100) else 100

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      ScreenHeader(
        eyebrow = "Administrasi",
        title = "Tagihan",
        subtitle = sem?.nama.orEmpty(),
      )
    }

    item {
      HeroCard {
        Text(
          if (rem > 0L) "Sisa yang perlu dibayar" else "Status pembayaran",
          style = MaterialTheme.typography.bodySmall,
          color = ext.heroMuted,
        )
        Text(
          if (rem > 0L) CourseHelpers.rp(rem) else "Lunas",
          style = MaterialTheme.typography.displaySmall,
          color = ext.heroAccent,
        )
        Text(
          "${CourseHelpers.rp(paidAmt)} dari ${CourseHelpers.rp(totalBill)} sudah dibayar",
          style = MaterialTheme.typography.bodySmall,
          color = ext.heroMuted,
        )
        Spacer(Modifier.height(8.dp))
        AnimatedBar(
          progress = pct / 100f,
          trackColor = Color.White.copy(alpha = 0.14f),
          fillColor = ext.heroAccent,
        )
        Text("$pct% terbayar", style = MaterialTheme.typography.bodySmall, color = ext.heroMuted)
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
        Spacer(Modifier.height(10.dp))
        Text("Periode semester", style = MaterialTheme.typography.bodySmall, color = ext.heroMuted)
        Text(
          "${CourseHelpers.tglID(sem?.mulai.orEmpty())} – ${CourseHelpers.tglID(sem?.selesai.orEmpty())}",
          style = MaterialTheme.typography.titleMedium,
          color = Color.White,
        )
        Text(kelas?.nama.orEmpty(), style = MaterialTheme.typography.bodySmall, color = ext.heroMuted)
      }
    }

    item {
      PremiumCard(modifier = Modifier.fillMaxWidth()) {
        Text("Rincian biaya", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        KeyValueRow("Biaya kelas per semester", CourseHelpers.rp(kelas?.biaya ?: 0L))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        KeyValueRow(
          "Potongan",
          if (student.diskon > 0L) "− ${CourseHelpers.rp(student.diskon)}" else "–",
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        KeyValueRow("Total tagihan", CourseHelpers.rp(totalBill))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        KeyValueRow("Sudah dibayar", CourseHelpers.rp(paidAmt), valueColor = ext.okFg)
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        KeyValueRow(
          "Sisa",
          if (rem > 0L) CourseHelpers.rp(rem) else "Lunas",
          valueColor = if (rem > 0L) ext.warnFg else ext.okFg,
          bold = true,
        )
      }
    }

    item {
      PremiumCard(modifier = Modifier.fillMaxWidth()) {
        Text("Riwayat pembayaran", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        if (payments.isEmpty()) {
          Text(
            "Belum ada pembayaran semester ini.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp),
          )
        } else {
          payments.forEachIndexed { idx, p ->
            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(ext.okBg),
                contentAlignment = Alignment.Center,
              ) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = ext.okFg, modifier = Modifier.size(18.dp))
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(p.ket.ifBlank { "Pembayaran" }, style = MaterialTheme.typography.titleSmall)
                Text(
                  CourseHelpers.tglID(p.tgl),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text("+${CourseHelpers.rp(p.jumlah)}", style = MaterialTheme.typography.titleSmall, color = ext.okFg)
            }
          }
        }
        if (payments.isNotEmpty() || paidAmt > 0L) {
          Spacer(Modifier.height(10.dp))
          GhostButton(
            text = "Cetak / Unduh Kwitansi PDF",
            onClick = onExportPdf,
            modifier = Modifier.fillMaxWidth(),
            testTag = "student_export_pdf_button",
          )
        }
      }
    }

    item {
      PremiumCard(modifier = Modifier.fillMaxWidth()) {
        Text("Bayar lewat transfer", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        if (rem > 0L) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(ext.heroEnd, ext.heroStart)))
                .padding(14.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text("Nominal sisa tagihan", style = MaterialTheme.typography.bodySmall, color = ext.heroMuted)
                Text(CourseHelpers.rp(rem), style = MaterialTheme.typography.headlineSmall, color = ext.heroAccent)
              }
              OutlinedButton(
                onClick = { onCopyText(rem.toString(), "Nominal") },
                border = BorderStroke(1.dp, ext.heroAccent.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(11.dp),
                modifier = Modifier.defaultMinSize(minHeight = 44.dp).testTag("copy_nominal_button"),
              ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = ext.heroAccent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("Salin", color = ext.heroAccent)
              }
            }
          }
        } else {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = ext.goldSoft,
            border = BorderStroke(1.dp, ext.goldAccent.copy(alpha = 0.35f)),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Filled.Check, contentDescription = null, tint = ext.okFg, modifier = Modifier.size(18.dp))
              Text(
                "Tagihan semester ini sudah lunas.",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        Spacer(Modifier.height(10.dp))
        if (state.rek.isEmpty()) {
          Text(
            "Admin belum menambahkan rekening.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.rek.forEach { r ->
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                color = MaterialTheme.colorScheme.surface,
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(ext.goldSoft),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      CourseHelpers.bankIconText(r.bank).ifBlank { "BK" },
                      style = MaterialTheme.typography.labelMedium,
                      color = ext.goldText,
                    )
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(r.bank, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                      r.no,
                      style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.8.sp,
                      ),
                    )
                    Text("a.n. ${r.nama}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  PrimaryButton(
                    text = "Salin",
                    onClick = { onCopyText(r.no.replace(Regex("\\s"), ""), "Nomor rekening") },
                    testTag = "copy_rek_${r.id}",
                  )
                }
              }
            }
          }
        }

        if (rem > 0L && state.rek.isNotEmpty()) {
          Spacer(Modifier.height(12.dp))
          PrimaryButton(
            text = "Saya sudah transfer",
            onClick = onOpenConfirmTransfer,
            modifier = Modifier.fillMaxWidth(),
            testTag = "confirm_transfer_button",
          )
        }
      }
    }

    item {
      PremiumCard(modifier = Modifier.fillMaxWidth()) {
        Text("Status konfirmasi", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        if (confirmations.isEmpty()) {
          Text(
            "Belum ada konfirmasi. Setelah transfer, ketuk “Saya sudah transfer”.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          confirmations.forEachIndexed { idx, kf ->
            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            val (lbl, tone, icon) =
              when (kf.st) {
                "diterima" -> Triple("Diterima", TagTone.OK, Icons.Filled.Check)
                "ditolak" -> Triple("Ditolak", TagTone.BAD, Icons.Filled.PriorityHigh)
                else -> Triple("Menunggu", TagTone.WARN, Icons.Filled.Schedule)
              }
            val (iconBg, iconFg) =
              when (kf.st) {
                "diterima" -> ext.okBg to ext.okFg
                "ditolak" -> ext.badBg to ext.badFg
                else -> ext.warnBg to ext.warnFg
              }
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(iconBg),
                contentAlignment = Alignment.Center,
              ) {
                Icon(icon, contentDescription = null, tint = iconFg, modifier = Modifier.size(18.dp))
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(CourseHelpers.rp(kf.jumlah), style = MaterialTheme.typography.titleSmall)
                val reason = if (kf.st == "ditolak" && kf.alasan.isNotBlank()) " · ${kf.alasan}" else ""
                Text(
                  "${CourseHelpers.tglID(kf.tgl)} · ${CourseHelpers.rekeningLabel(state, kf.rek)}$reason",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              StatusTag(lbl, tone)
            }
          }
        }
      }
    }

    item {
      PremiumCard(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text("Keamanan Akun", style = MaterialTheme.typography.titleMedium)
            Text(
              "Ubah PIN 4–6 digit untuk masuk ke aplikasi",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          GhostButton(
            text = "Ganti PIN",
            onClick = onOpenChangePin,
            testTag = "student_change_pin_button",
          )
        }
      }
    }
  }
}

@Composable
private fun KeyValueRow(
  label: String,
  value: String,
  valueColor: Color = MaterialTheme.colorScheme.onSurface,
  bold: Boolean = false,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      label,
      style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      value,
      style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
      color = valueColor,
      fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Bold,
    )
  }
}
