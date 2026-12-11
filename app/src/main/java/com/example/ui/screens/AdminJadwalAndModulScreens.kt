package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CourseState
import com.example.data.model.Jadwal
import com.example.data.model.Modul
import com.example.data.model.ModuleType
import com.example.ui.components.AnimatedBar
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.GhostButton
import com.example.ui.components.HeroCard
import com.example.ui.components.PremiumCard
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SelectDropdown
import com.example.ui.components.StatTile
import com.example.ui.components.StatusTag
import com.example.ui.components.TagTone
import com.example.ui.theme.LocalExtendedColors
import com.example.util.CourseHelpers

@Composable
fun AdminJadwalScreen(
  state: CourseState,
  selectedClassId: String,
  onSelectClass: (String) -> Unit,
  onAutoGenerate: () -> Unit,
  onAddMeeting: () -> Unit,
  onEditMeeting: (Jadwal) -> Unit,
  onOpenLaptopSettings: (String) -> Unit,
) {
  val ext = LocalExtendedColors.current
  val effectiveClassId =
    selectedClassId.takeIf { id -> state.k.any { it.id == id } } ?: state.k.firstOrNull()?.id.orEmpty()
  val kelas = CourseHelpers.findKelas(state, effectiveClassId)
  val sem = CourseHelpers.activeSemester(state)
  val today = remember { CourseHelpers.todayIso() }
  val schedule = remember(state.j, state.cur, effectiveClassId) { CourseHelpers.scheduleOf(state, effectiveClassId) }
  val activeMeetings = remember(schedule) { schedule.filter { it.st != "batal" } }
  val pastCount = remember(activeMeetings, today) { activeMeetings.count { it.tgl < today } }
  val nextIdx = remember(activeMeetings, today) { activeMeetings.indexOfFirst { it.tgl >= today } }
  val nextMeeting = if (nextIdx >= 0) activeMeetings[nextIdx] else null
  val nextMod = nextMeeting?.let { CourseHelpers.moduleForMeeting(state, it, nextIdx) }
  val laptopPlan = remember(state.k, state.s, effectiveClassId) { CourseHelpers.laptopPlan(state, effectiveClassId) }

  var showLaptopGroups by remember(effectiveClassId) { mutableStateOf(false) }

  // Group schedule by yyyy-MM while tracking active meeting index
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
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Jadwal pertemuan", style = MaterialTheme.typography.headlineLarge)
            if (!sem?.nama.isNullOrBlank()) {
              Text(
                sem?.nama.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          GhostButton(
            text = "Buat otomatis",
            onClick = onAutoGenerate,
            modifier = Modifier.weight(1f),
            leadingIcon = Icons.Filled.AutoAwesome,
            testTag = "auto_schedule_button",
          )
          PrimaryButton(
            text = "Tambah pertemuan",
            onClick = onAddMeeting,
            modifier = Modifier.weight(1f),
            leadingIcon = Icons.Filled.Add,
            testTag = "add_meeting_button",
          )
        }
      }
    }

    if (state.k.size > 1) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          state.k.forEach { c ->
            val selected = c.id == effectiveClassId
            val count = CourseHelpers.scheduleOf(state, c.id).size
            val bgColor by animateColorAsState(
              targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
              label = "jadwal_class_pill_bg",
            )
            val borderColor by animateColorAsState(
              targetValue = if (selected) ext.goldAccent else MaterialTheme.colorScheme.outline,
              label = "jadwal_class_pill_border",
            )
            Surface(
              onClick = { onSelectClass(c.id) },
              shape = RoundedCornerShape(99.dp),
              color = bgColor,
              border = BorderStroke(1.dp, borderColor),
              modifier = Modifier.defaultMinSize(minHeight = 36.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = c.nama,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Box(
                  modifier =
                    Modifier.clip(RoundedCornerShape(99.dp))
                      .background(
                        if (selected) ext.goldAccent.copy(alpha = 0.24f)
                        else MaterialTheme.colorScheme.background
                      )
                      .padding(horizontal = 6.dp, vertical = 1.dp),
                ) {
                  Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) ext.heroAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }

    item {
      HeroCard(contentPadding = 16.dp) {
        if (kelas == null) {
          Text("Belum ada kelas", style = MaterialTheme.typography.titleLarge, color = Color.White)
          Spacer(Modifier.height(2.dp))
          Text(
            "Buat kelas terlebih dahulu di menu Kelola Kelas.",
            style = MaterialTheme.typography.bodySmall,
            color = ext.heroMuted,
          )
        } else {
          val totalStudents = state.s.count { it.kelas == effectiveClassId }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                kelas.nama,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(Modifier.height(2.dp))
              Text(
                "${kelas.ins} · ${kelas.hari}, ${kelas.jam} · $totalStudents siswa",
                style = MaterialTheme.typography.bodySmall,
                color = ext.heroMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Spacer(Modifier.width(10.dp))
            Surface(
              shape = RoundedCornerShape(99.dp),
              color = Color.White.copy(alpha = 0.10f),
              border = BorderStroke(1.dp, ext.heroAccent.copy(alpha = 0.48f)),
            ) {
              Text(
                text = "$pastCount/${activeMeetings.size} sesi",
                style = MaterialTheme.typography.labelMedium,
                color = ext.heroAccent,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }

          Spacer(Modifier.height(10.dp))
          AnimatedBar(
            progress = if (activeMeetings.isNotEmpty()) pastCount.toFloat() / activeMeetings.size else 0f,
            trackColor = Color.White.copy(alpha = 0.14f),
            fillColor = ext.heroAccent,
            height = 5.dp,
          )

          Spacer(Modifier.height(10.dp))
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Color.White.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  if (nextMeeting != null) {
                    Text(
                      "Berikutnya · ${CourseHelpers.kapan(nextMeeting.tgl, today)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = ext.heroAccent,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      "${CourseHelpers.hariTgl(nextMeeting.tgl)}, ${nextMeeting.jam} · ${CourseHelpers.meetingTopic(state, nextMeeting, nextIdx)}",
                      style = MaterialTheme.typography.bodySmall,
                      color = Color.White,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (nextMod != null) {
                      Text(
                        "Modul: ${nextMod.judul}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.heroMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  } else {
                    Text(
                      "Pertemuan berikutnya",
                      style = MaterialTheme.typography.labelSmall,
                      color = ext.heroMuted,
                    )
                    Text(
                      "Belum dijadwalkan",
                      style = MaterialTheme.typography.bodySmall,
                      color = Color.White,
                    )
                  }
                }

                Surface(
                  onClick = { onOpenLaptopSettings(effectiveClassId) },
                  shape = RoundedCornerShape(10.dp),
                  color = Color.White.copy(alpha = 0.12f),
                  border = BorderStroke(1.dp, ext.heroAccent.copy(alpha = 0.35f)),
                  modifier = Modifier.defaultMinSize(minHeight = 36.dp).testTag("laptop_settings_button"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Icon(
                      Icons.Filled.Computer,
                      contentDescription = "Atur laptop",
                      tint = ext.heroAccent,
                      modifier = Modifier.size(15.dp),
                    )
                    Text(
                      text = if (kelas.laptop > 0) "${kelas.laptop} laptop" else "Atur laptop",
                      style = MaterialTheme.typography.labelMedium,
                      color = Color.White,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                }
              }

              if (laptopPlan != null) {
                Spacer(Modifier.height(6.dp))
                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(8.dp))
                      .clickable { showLaptopGroups = !showLaptopGroups }
                      .padding(vertical = 3.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  val modeSummary =
                    when (laptopPlan.mode) {
                      "sesi" -> "${laptopPlan.groupCount} sesi (${laptopPlan.durationMinutes} mnt)"
                      "gilir" -> "${laptopPlan.groupCount} kelompok bergilir"
                      else -> "Dipakai bersama"
                    }
                  Text(
                    "Pembagian laptop · $modeSummary",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.heroMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  Icon(
                    imageVector =
                      if (showLaptopGroups) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (showLaptopGroups) "Tutup daftar kelompok" else "Lihat daftar kelompok",
                    tint = ext.heroAccent,
                    modifier = Modifier.size(18.dp),
                  )
                }

                AnimatedVisibility(visible = showLaptopGroups) {
                  val groups =
                    if (laptopPlan.mode == "bagi") {
                      (0 until laptopPlan.laptopCount).map { j ->
                        Triple(
                          j + 1,
                          "Laptop ${j + 1}",
                          laptopPlan.students.filterIndexed { idx, _ -> idx % laptopPlan.laptopCount == j },
                        )
                      }
                    } else {
                      (0 until laptopPlan.groupCount).map { g ->
                        val timeSuffix =
                          if (laptopPlan.mode == "sesi") {
                            " · ${CourseHelpers.addMinutes(kelas.jam, g * laptopPlan.durationMinutes)}–${CourseHelpers.addMinutes(kelas.jam, (g + 1) * laptopPlan.durationMinutes)}"
                          } else ""
                        val slice =
                          laptopPlan.students.subList(
                            g * laptopPlan.laptopCount,
                            minOf((g + 1) * laptopPlan.laptopCount, laptopPlan.students.size),
                          )
                        Triple(g + 1, "Kelompok ${g + 1}$timeSuffix", slice)
                      }
                    }
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    groups.forEach { (num, title, list) ->
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        Box(
                          modifier =
                            Modifier.size(24.dp)
                              .clip(RoundedCornerShape(7.dp))
                              .background(ext.heroAccent.copy(alpha = 0.18f)),
                          contentAlignment = Alignment.Center,
                        ) {
                          Text(
                            num.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.heroAccent,
                            fontWeight = FontWeight.Bold,
                          )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            title,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                          )
                          Text(
                            list.joinToString(", ") { it.nama },
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.heroMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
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
      }
    }

    if (schedule.isEmpty()) {
      item {
        EmptyStateBox(
          icon = Icons.Filled.CalendarToday,
          title = "Belum ada jadwal",
          subtitle = "Ketuk “Buat otomatis” untuk menyusun pertemuan mingguan sepanjang semester.",
        )
      }
    } else {
      grouped.forEach { (ym, rows) ->
        item(key = "hdr_$ym") {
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
            isAdmin = true,
            studentId = null,
            today = today,
            onClick = { onEditMeeting(meeting) },
          )
        }
      }
    }
  }
}

@Composable
fun MeetingCardRow(
  state: CourseState,
  meeting: Jadwal,
  activeIndex: Int,
  isAdmin: Boolean,
  studentId: String?,
  today: String,
  onClick: (() -> Unit)?,
) {
  val ext = LocalExtendedColors.current
  val isCancelled = meeting.st == "batal"
  val isPast = meeting.tgl < today
  val isToday = meeting.tgl == today && !isCancelled

  val upMod =
    if (activeIndex >= 0 && meeting.tgl >= today) CourseHelpers.moduleForMeeting(state, meeting, activeIndex)
    else null

  val studentsInClass = state.s.filter { it.kelas == meeting.k }
  val readyCount =
    if (upMod != null && isAdmin) studentsInClass.count { CourseHelpers.isModuleDone(state, it.id, upMod.id) }
    else 0

  val (statusLabel, statusTone) =
    when {
      isCancelled -> "Dibatalkan" to TagTone.BAD
      !isAdmin && upMod != null && !studentId.isNullOrBlank() && !CourseHelpers.isModuleDone(state, studentId, upMod.id) ->
        "Pelajari dulu" to TagTone.WARN
      isPast -> "Selesai" to TagTone.OK
      isToday -> "Hari ini" to TagTone.WARN
      else -> "Terjadwal" to TagTone.MUTED
    }

  val extraParts = mutableListOf<String>()
  val lapTxt = CourseHelpers.laptopMeetingText(state, meeting, activeIndex, studentId).removePrefix(" · ")
  if (lapTxt.isNotBlank()) extraParts.add(lapTxt)
  if (upMod != null) {
    if (isAdmin) {
      extraParts.add("$readyCount/${studentsInClass.size} siswa sudah belajar")
    } else if (!studentId.isNullOrBlank()) {
      extraParts.add(
        if (CourseHelpers.isModuleDone(state, studentId, upMod.id)) "modul sudah dipelajari"
        else "pelajari modul dulu"
      )
    }
  }

  val boxBg =
    when {
      isToday -> ext.warnBg
      isPast && !isCancelled -> ext.okBg
      else -> MaterialTheme.colorScheme.background
    }
  val boxFg =
    when {
      isToday -> ext.warnFg
      isPast && !isCancelled -> ext.okFg
      else -> MaterialTheme.colorScheme.onSurface
    }

  PremiumCard(
    modifier =
      Modifier.fillMaxWidth()
        .alpha(if (isCancelled) 0.65f else 1f)
        .testTag("meeting_card_${meeting.id}"),
    borderColor = if (isToday) ext.goldAccent else MaterialTheme.colorScheme.outline,
    contentPadding = 12.dp,
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(
        modifier =
          Modifier.size(width = 50.dp, height = 58.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(boxBg)
            .border(1.dp, boxFg.copy(alpha = 0.18f), RoundedCornerShape(13.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Text(
          CourseHelpers.monthShort(meeting.tgl).uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = boxFg,
        )
        Text(
          CourseHelpers.dayOfMonth(meeting.tgl),
          style = MaterialTheme.typography.titleLarge,
          color = boxFg,
        )
        Text(
          CourseHelpers.weekdayShort(meeting.tgl),
          style = MaterialTheme.typography.labelSmall,
          color = boxFg.copy(alpha = 0.85f),
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          if (activeIndex < 0) meeting.topik.ifBlank { "Pertemuan dibatalkan" }
          else CourseHelpers.meetingTopic(state, meeting, activeIndex),
          style = MaterialTheme.typography.titleSmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        val metaLine =
          buildList {
            if (activeIndex < 0) add("Tidak ada pertemuan") else add("Pertemuan ${activeIndex + 1}")
            add(meeting.jam)
            if (meeting.ruang.isNotBlank()) add(meeting.ruang)
          }.joinToString(" · ")
        Text(
          metaLine,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (extraParts.isNotEmpty()) {
          Text(
            extraParts.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      StatusTag(text = statusLabel, tone = statusTone)
    }
  }
}

@Composable
fun AdminModulScreen(
  state: CourseState,
  selectedClassId: String,
  onSelectClass: (String) -> Unit,
  onManageClass: (String) -> Unit,
  onAddModule: () -> Unit,
  onOpenModule: (Modul) -> Unit,
  onEditModule: (Modul) -> Unit,
  onMoveModule: (String, Int) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val ext = LocalExtendedColors.current
  val effectiveClassId =
    selectedClassId.takeIf { id -> state.k.any { it.id == id } } ?: state.k.firstOrNull()?.id.orEmpty()
  val mods = remember(state.m, effectiveClassId) { CourseHelpers.modulesOf(state, effectiveClassId) }
  val students = remember(state.s, effectiveClassId) { state.s.filter { it.kelas == effectiveClassId } }
  val completedPairs =
    remember(mods, students, state.done) {
      mods.sumOf { m -> students.count { s -> CourseHelpers.isModuleDone(state, s.id, m.id) } }
    }
  val avgPercent =
    if (mods.isNotEmpty() && students.isNotEmpty()) {
      Math.round(completedPairs.toFloat() / (mods.size * students.size).toFloat() * 100f)
    } else 0
  val classOptions =
    remember(state.k) {
      state.k.map { k -> k.id to (k.nama + if (!k.isAktif) " (nonaktif)" else "") }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Modul", style = MaterialTheme.typography.headlineLarge)
            Text(
              "Siswa belajar berurutan: modul berikutnya terbuka setelah yang sebelumnya selesai",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(Modifier.width(10.dp))
          GhostButton(
            text = "Kembali",
            onClick = onBack,
            leadingIcon = Icons.AutoMirrored.Filled.ArrowBack,
            testTag = "modul_back_button",
          )
        }
        PrimaryButton(
          text = "Beri modul baru",
          onClick = onAddModule,
          modifier = Modifier.fillMaxWidth(),
          testTag = "add_module_button",
        )
      }
    }

    if (classOptions.isNotEmpty()) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          SelectDropdown(
            label = "",
            selectedKey = effectiveClassId,
            options = classOptions,
            onSelect = onSelectClass,
            modifier = Modifier.weight(1f),
            testTag = "module_class_picker",
          )
          GhostButton(
            text = "Kelola",
            onClick = { onManageClass(effectiveClassId) },
            testTag = "manage_class_button",
          )
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StatTile("Total modul", mods.size.toString(), Modifier.weight(1f))
        StatTile("Siswa di kelas", students.size.toString(), Modifier.weight(1f))
        StatTile("Tuntas", "$avgPercent%", Modifier.weight(1f))
      }
    }

    if (mods.isEmpty()) {
      item {
        EmptyStateBox(
          icon = Icons.Filled.Book,
          title = "Belum ada modul",
          subtitle = "Ketuk “Beri modul baru” untuk membagikan materi teks, HTML, PDF, atau video.",
        )
      }
    } else {
      items(mods.indices.toList(), key = { mods[it].id }) { index ->
        val modul = mods[index]
        val doneCount = students.count { CourseHelpers.isModuleDone(state, it.id, modul.id) }
        val pct = if (students.isNotEmpty()) Math.round(doneCount.toFloat() / students.size * 100f) else 0
        val practice = CourseHelpers.modulePracticeLabel(state, modul)

        PremiumCard(
          modifier = Modifier.fillMaxWidth().testTag("admin_module_card_${modul.id}"),
          contentPadding = 12.dp,
        ) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onOpenModule(modul) }
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    Brush.linearGradient(listOf(ext.heroStart, ext.heroEnd))
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                "${index + 1}",
                style = MaterialTheme.typography.titleMedium,
                color = ext.heroAccent,
                fontWeight = FontWeight.Bold,
              )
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
                if (practice.isNotBlank()) {
                  Text(
                    practice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }

          Spacer(Modifier.height(8.dp))
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
          Spacer(Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("$pct%", style = MaterialTheme.typography.labelMedium)
                Text(
                  "$doneCount/${students.size} siswa",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(Modifier.height(4.dp))
              AnimatedBar(
                progress = pct / 100f,
                fillColor = if (pct == 100 && students.isNotEmpty()) ext.okFg else ext.goldAccent,
                height = 5.dp,
              )
            }

            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.background,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Row {
                IconButton(
                  onClick = { onMoveModule(modul.id, -1) },
                  enabled = index > 0,
                  modifier = Modifier.size(44.dp).testTag("move_up_${modul.id}"),
                ) {
                  Icon(Icons.Filled.ArrowUpward, contentDescription = "Naikkan urutan", modifier = Modifier.size(18.dp))
                }
                IconButton(
                  onClick = { onMoveModule(modul.id, 1) },
                  enabled = index < mods.lastIndex,
                  modifier = Modifier.size(44.dp).testTag("move_down_${modul.id}"),
                ) {
                  Icon(Icons.Filled.ArrowDownward, contentDescription = "Turunkan urutan", modifier = Modifier.size(18.dp))
                }
              }
            }

            GhostButton(
              text = "Ubah",
              onClick = { onEditModule(modul) },
              testTag = "edit_module_${modul.id}",
            )
          }
        }
      }
    }
  }
}
