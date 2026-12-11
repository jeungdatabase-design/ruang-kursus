package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.data.model.Konfirmasi
import com.example.data.model.PaymentFilter
import com.example.data.model.Pembayaran
import com.example.data.model.Rekening
import com.example.data.model.Siswa
import com.example.ui.components.AnimatedBar
import com.example.ui.components.GhostButton
import com.example.ui.components.HeroCard
import com.example.ui.components.InitialAvatar
import com.example.ui.components.PremiumCard
import com.example.ui.components.PremiumFieldShape
import com.example.ui.components.PrimaryButton
import com.example.ui.components.StatusTag
import com.example.ui.components.TagTone
import com.example.ui.components.premiumFieldColors
import com.example.ui.theme.LocalExtendedColors
import com.example.util.CourseHelpers
import kotlin.math.min

@Composable
fun AdminBayarScreen(
  state: CourseState,
  filter: PaymentFilter,
  searchQuery: String,
  onFilterChange: (PaymentFilter) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onExportCsv: () -> Unit,
  onAddPayment: () -> Unit,
  onEditPayment: (Pembayaran) -> Unit,
  onOpenStudentHistory: (Siswa) -> Unit,
  onReviewConfirmation: (Konfirmasi) -> Unit,
  onAddRekening: () -> Unit,
  onEditRekening: (Rekening) -> Unit,
) {
  val ext = LocalExtendedColors.current
  val sem = remember(state.sem, state.cur) { CourseHelpers.activeSemester(state) }
  val trimmedQuery = remember(searchQuery) { searchQuery.trim().lowercase() }
  val paymentsInSem =
    remember(state.p, state.cur, trimmedQuery, state.s, state.k) {
      state.p
        .filter { it.sem == state.cur }
        .filter { p ->
          if (trimmedQuery.isEmpty()) true
          else {
            val student = CourseHelpers.findSiswa(state, p.siswa)
            val className = student?.let { CourseHelpers.findKelas(state, it.kelas)?.nama }.orEmpty()
            (student?.nama.orEmpty().lowercase().contains(trimmedQuery)) ||
              className.lowercase().contains(trimmedQuery) ||
              p.ket.lowercase().contains(trimmedQuery)
          }
        }
        .sortedByDescending { it.tgl }
    }
  val enrolledStudents = remember(state.s) { state.s.filter { it.kelas.isNotBlank() } }
  val targetTotal =
    remember(enrolledStudents, state.k) {
      enrolledStudents.sumOf { CourseHelpers.studentBill(state, it) }
    }
  val collectedTotal =
    remember(enrolledStudents, state.p, state.k, state.cur) {
      enrolledStudents.sumOf {
        min(CourseHelpers.studentPaid(state, it), CourseHelpers.studentBill(state, it))
      }
    }
  val collectedPc = if (targetTotal > 0L) Math.round(collectedTotal.toFloat() / targetTotal * 100f) else 0

  val statusOf: (Siswa) -> PaymentFilter = { s ->
    when {
      CourseHelpers.studentRemaining(state, s) == 0L -> PaymentFilter.LUNAS
      CourseHelpers.studentPaid(state, s) > 0L -> PaymentFilter.CICIL
      else -> PaymentFilter.BELUM
    }
  }

  val counts =
    remember(enrolledStudents, state.p, state.k, state.cur) {
      var lunas = 0
      var cicil = 0
      var belum = 0
      enrolledStudents.forEach {
        when (statusOf(it)) {
          PaymentFilter.LUNAS -> lunas++
          PaymentFilter.CICIL -> cicil++
          PaymentFilter.BELUM -> belum++
          PaymentFilter.ALL -> Unit
        }
      }
      Triple(lunas, cicil, belum)
    }

  val filteredStudents =
    remember(enrolledStudents, filter, trimmedQuery, state.p, state.k, state.cur) {
      enrolledStudents
        .filter { filter == PaymentFilter.ALL || statusOf(it) == filter }
        .filter { s ->
          if (trimmedQuery.isEmpty()) true
          else {
            val className = CourseHelpers.findKelas(state, s.kelas)?.nama.orEmpty()
            s.nama.lowercase().contains(trimmedQuery) ||
              className.lowercase().contains(trimmedQuery) ||
              s.hp.lowercase().contains(trimmedQuery)
          }
        }
        .sortedByDescending { CourseHelpers.studentRemaining(state, it) }
    }

  val waitingConfirmations =
    remember(state.kf, state.cur) {
      state.kf.filter { it.st == "menunggu" && it.sem == state.cur }
    }

  val groupedPayments =
    remember(paymentsInSem) { paymentsInSem.groupBy { it.tgl.take(7) } }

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
          Text("Pembayaran", style = MaterialTheme.typography.headlineLarge)
          Text(
            sem?.nama.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        PrimaryButton(
          text = "Catat pembayaran",
          onClick = onAddPayment,
          testTag = "add_payment_button",
        )
      }
    }

    item {
      HeroCard {
        Text("Terkumpul semester ini", style = MaterialTheme.typography.bodySmall, color = ext.heroMuted)
        Text(
          CourseHelpers.rp(collectedTotal),
          style = MaterialTheme.typography.displaySmall,
          color = ext.heroAccent,
        )
        Text(
          "dari target ${CourseHelpers.rp(targetTotal)} · kurang ${CourseHelpers.rp((targetTotal - collectedTotal).coerceAtLeast(0L))}",
          style = MaterialTheme.typography.bodySmall,
          color = ext.heroMuted,
        )
        Spacer(Modifier.height(8.dp))
        AnimatedBar(
          progress = collectedPc / 100f,
          trackColor = Color.White.copy(alpha = 0.14f),
          fillColor = ext.heroAccent,
        )
        Text("$collectedPc% tertagih", style = MaterialTheme.typography.bodySmall, color = ext.heroMuted)
        Spacer(Modifier.height(14.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(
            counts.first to "Lunas",
            counts.second to "Mencicil",
            counts.third to "Belum bayar",
          ).forEach { (num, lbl) ->
            Surface(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(14.dp),
              color = Color.White.copy(alpha = 0.08f),
              border = androidx.compose.foundation.BorderStroke(1.dp, ext.heroAccent.copy(alpha = 0.25f)),
            ) {
              Column(
                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(num.toString(), style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(lbl, style = MaterialTheme.typography.labelSmall, color = ext.heroMuted)
              }
            }
          }
        }
      }
    }

    if (waitingConfirmations.isNotEmpty()) {
      item {
        PremiumCard(
          modifier = Modifier.fillMaxWidth(),
          borderColor = ext.goldAccent,
        ) {
          Text(
            "Konfirmasi menunggu diperiksa (${waitingConfirmations.size})",
            style = MaterialTheme.typography.titleMedium,
          )
          Spacer(Modifier.height(8.dp))
          waitingConfirmations.forEachIndexed { idx, kf ->
            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            val studentName = CourseHelpers.findSiswa(state, kf.siswa)?.nama ?: "–"
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { onReviewConfirmation(kf) }
                  .padding(vertical = 10.dp)
                  .testTag("pending_kf_${kf.id}"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              InitialAvatar(studentName)
              Column(modifier = Modifier.weight(1f)) {
                Text(studentName, style = MaterialTheme.typography.titleSmall)
                Text(
                  "${CourseHelpers.tglID(kf.tgl)} · ke ${CourseHelpers.rekeningLabel(state, kf.rek)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  CourseHelpers.rp(kf.jumlah),
                  style = MaterialTheme.typography.titleSmall,
                  color = ext.warnFg,
                )
                Text(
                  "Periksa ›",
                  style = MaterialTheme.typography.labelSmall,
                  color = ext.goldText,
                )
              }
            }
          }
        }
      }
    }

    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text("Cari nama siswa, kelas, atau catatan…") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(Icons.Filled.Close, contentDescription = "Bersihkan pencarian")
            }
          }
        },
        singleLine = true,
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("bayar_search_input"),
      )
    }

    item {
      val chipItems =
        listOf(
          PaymentFilter.ALL to enrolledStudents.size,
          PaymentFilter.BELUM to counts.third,
          PaymentFilter.CICIL to counts.second,
          PaymentFilter.LUNAS to counts.first,
        )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        chipItems.forEach { (pf, cnt) ->
          val selected = filter == pf
          FilterChip(
            selected = selected,
            onClick = { onFilterChange(pf) },
            shape = RoundedCornerShape(99.dp),
            border =
              BorderStroke(
                1.dp,
                if (selected) ext.goldAccent.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline,
              ),
            label = { Text("${pf.label} ($cnt)") },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
              ),
          )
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
          Text("Tagihan siswa", style = MaterialTheme.typography.titleMedium)
          GhostButton(
            text = "Ekspor CSV",
            onClick = onExportCsv,
            leadingIcon = Icons.Filled.Download,
            testTag = "bayar_export_csv_button",
          )
        }
        Spacer(Modifier.height(8.dp))
        if (filteredStudents.isEmpty()) {
          Text(
            "Tidak ada siswa di kategori ini.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 12.dp),
          )
        } else {
          filteredStudents.forEachIndexed { idx, s ->
            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            val totalBill = CourseHelpers.studentBill(state, s)
            val paidAmt = CourseHelpers.studentPaid(state, s)
            val rem = CourseHelpers.studentRemaining(state, s)
            val st = statusOf(s)
            val pct = if (totalBill > 0L) (paidAmt.toFloat() / totalBill.toFloat()).coerceIn(0f, 1f) else 1f
            val barColor =
              when (st) {
                PaymentFilter.LUNAS -> ext.okFg
                PaymentFilter.BELUM -> ext.badFg
                else -> ext.warnFg
              }

            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { onOpenStudentHistory(s) }
                  .padding(vertical = 10.dp)
                  .testTag("bill_student_${s.id}"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              InitialAvatar(s.nama)
              Column(modifier = Modifier.weight(1f)) {
                Text(s.nama, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                  CourseHelpers.findKelas(state, s.kelas)?.nama.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(5.dp))
                AnimatedBar(progress = pct, fillColor = barColor, height = 5.dp)
                Spacer(Modifier.height(3.dp))
                Text(
                  "${CourseHelpers.rp(paidAmt)} dari ${CourseHelpers.rp(totalBill)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (st == PaymentFilter.LUNAS) {
                StatusTag("Lunas", TagTone.OK)
              } else {
                Column(horizontalAlignment = Alignment.End) {
                  Text(CourseHelpers.rp(rem), style = MaterialTheme.typography.titleSmall, color = ext.warnFg)
                  Text("sisa", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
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

    item {
      PremiumCard(modifier = Modifier.fillMaxWidth()) {
        Text("Riwayat pembayaran", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        if (groupedPayments.isEmpty()) {
          Text(
            "Belum ada pembayaran di semester ini. Ketuk “Catat pembayaran” untuk mulai.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 12.dp),
          )
        } else {
          groupedPayments.entries.forEachIndexed { gIdx, (ym, list) ->
            if (gIdx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(
              modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                CourseHelpers.monthYearLabel(ym),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                CourseHelpers.rp(list.sumOf { it.jumlah }),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            list.forEach { p ->
              val studentName = CourseHelpers.findSiswa(state, p.siswa)?.nama ?: "–"
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onEditPayment(p) }
                    .padding(vertical = 10.dp)
                    .testTag("payment_row_${p.id}"),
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
                  Text(studentName, style = MaterialTheme.typography.titleSmall)
                  Text(
                    "${p.ket.ifBlank { "Pembayaran" }} · ${CourseHelpers.tglID(p.tgl)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  "+${CourseHelpers.rp(p.jumlah)}",
                  style = MaterialTheme.typography.titleSmall,
                  color = ext.okFg,
                  fontWeight = FontWeight.Bold,
                )
              }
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
          Text("Rekening pembayaran", style = MaterialTheme.typography.titleMedium)
          GhostButton(text = "Tambah", onClick = onAddRekening, testTag = "add_rekening_button")
        }
        Spacer(Modifier.height(8.dp))
        if (state.rek.isEmpty()) {
          Text(
            "Belum ada rekening. Tambahkan agar siswa bisa transfer.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 12.dp),
          )
        } else {
          state.rek.forEachIndexed { idx, r ->
            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { onEditRekening(r) }
                  .padding(vertical = 10.dp)
                  .testTag("rekening_row_${r.id}"),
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
                Text("${r.bank} ${r.no}", style = MaterialTheme.typography.titleSmall)
                Text("a.n. ${r.nama}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              StatusTag("Ubah", TagTone.MUTED)
            }
          }
        }
      }
    }
  }
}
