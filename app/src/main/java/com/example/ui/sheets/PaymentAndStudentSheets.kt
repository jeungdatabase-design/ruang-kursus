package com.example.ui.sheets

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.CourseState
import com.example.data.model.Konfirmasi
import com.example.data.model.Pembayaran
import com.example.data.model.Rekening
import com.example.data.model.Siswa
import com.example.ui.components.DatePickerField
import com.example.ui.components.GhostButton
import com.example.ui.components.PremiumCard
import com.example.ui.components.PremiumFieldShape
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SelectDropdown
import com.example.ui.components.SheetHeader
import com.example.ui.components.TwoStepDeleteButton
import com.example.ui.components.premiumFieldColors
import com.example.ui.theme.LocalExtendedColors
import com.example.util.CourseHelpers
import com.example.util.CourseNotifier
import com.example.util.PdfReceiptGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPembayaranSheet(
  state: CourseState,
  editing: Pembayaran?,
  preselectedStudentId: String?,
  onDismiss: () -> Unit,
  onSave: (String?, String, Long, String, String) -> Unit,
  onDelete: (String) -> Unit,
  onError: (String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val enrolled = remember(state.s) { state.s.filter { it.kelas.isNotBlank() } }
  val initialStudentId =
    editing?.siswa
      ?: preselectedStudentId?.takeIf { id -> enrolled.any { it.id == id } }
      ?: enrolled.firstOrNull()?.id.orEmpty()
  var siswaId by remember(editing, preselectedStudentId) { mutableStateOf(initialStudentId) }
  val initialRemaining =
    remember(siswaId, editing) {
      val s = CourseHelpers.findSiswa(state, siswaId)
      if (editing != null) editing.jumlah else s?.let { CourseHelpers.studentRemaining(state, it) } ?: 0L
    }
  var jumlah by remember(editing, preselectedStudentId) {
    mutableStateOf(if (initialRemaining > 0L) initialRemaining.toString() else "")
  }
  var tgl by remember(editing) { mutableStateOf(editing?.tgl?.ifBlank { CourseHelpers.todayIso() } ?: CourseHelpers.todayIso()) }
  var ket by remember(editing) { mutableStateOf(editing?.ket.orEmpty()) }

  val studentOptions =
    remember(enrolled, state.p, state.k, state.cur) {
      enrolled.map { s ->
        val rem = CourseHelpers.studentRemaining(state, s)
        s.id to "${s.nama} (${if (rem > 0L) "sisa ${CourseHelpers.rp(rem)}" else "lunas"})"
      }
    }

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      SheetHeader(
        title = if (editing != null) "Ubah pembayaran" else "Catat pembayaran",
        subtitle = "Nominal sisa tagihan terisi otomatis saat siswa dipilih",
      )
      if (studentOptions.isNotEmpty()) {
        SelectDropdown(
          label = "Siswa",
          selectedKey = siswaId,
          options = studentOptions,
          onSelect = { newId ->
            siswaId = newId
            if (editing == null) {
              val s = CourseHelpers.findSiswa(state, newId)
              val rem = s?.let { CourseHelpers.studentRemaining(state, it) } ?: 0L
              jumlah = if (rem > 0L) rem.toString() else ""
            }
          },
          modifier = Modifier.fillMaxWidth(),
          testTag = "bayar_siswa_picker",
        )
      } else {
        Text(
          "Belum ada siswa yang masuk kelas. Tambahkan siswa ke kelas terlebih dahulu.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      OutlinedTextField(
        value = jumlah,
        onValueChange = { jumlah = it.filter { ch -> ch.isDigit() } },
        label = { Text("Nominal (Rp)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("bayar_jumlah_input"),
      )
      DatePickerField(
        label = "Tanggal bayar",
        dateIso = tgl,
        onDateChange = { tgl = it },
        modifier = Modifier.fillMaxWidth(),
        testTag = "bayar_tgl_picker",
      )
      OutlinedTextField(
        value = ket,
        onValueChange = { ket = it },
        label = { Text("Keterangan (opsional)") },
        placeholder = { Text("Tunai, cicilan, transfer, dll.") },
        singleLine = true,
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("bayar_ket_input"),
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (editing != null) {
          TwoStepDeleteButton(onDelete = { onDelete(editing.id) })
        }
        Spacer(Modifier.weight(1f))
        GhostButton(text = "Batal", onClick = onDismiss)
        PrimaryButton(
          text = "Simpan",
          enabled = studentOptions.isNotEmpty(),
          onClick = {
            val amt = jumlah.toLongOrNull() ?: 0L
            if (siswaId.isBlank() || amt <= 0L) {
              onError("Pilih siswa dan isi nominal lebih dari 0")
              return@PrimaryButton
            }
            onSave(editing?.id, siswaId, amt, tgl, ket.trim())
          },
          testTag = "save_bayar_button",
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentHistorySheet(
  state: CourseState,
  student: Siswa,
  onDismiss: () -> Unit,
  onAddPaymentForStudent: (Siswa) -> Unit,
  onEditPayment: (Pembayaran) -> Unit,
  onError: (String) -> Unit,
) {
  val context = LocalContext.current
  val ext = LocalExtendedColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val totalBill = CourseHelpers.studentBill(state, student)
  val paid = CourseHelpers.studentPaid(state, student)
  val rem = CourseHelpers.studentRemaining(state, student)
  val kelas = CourseHelpers.findKelas(state, student.kelas)
  val payments =
    remember(state.p, student.id, state.cur) {
      state.p.filter { it.siswa == student.id && it.sem == state.cur }.sortedByDescending { it.tgl }
    }

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      SheetHeader(
        title = student.nama,
        subtitle = "${kelas?.nama ?: "Tanpa kelas"} · ${student.hp}",
      )

      PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = ext.goldAccent.copy(alpha = 0.45f),
        contentPadding = 14.dp,
      ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Column {
            Text("Tagihan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(CourseHelpers.rp(totalBill), style = MaterialTheme.typography.titleSmall)
          }
          Column {
            Text("Dibayar", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(CourseHelpers.rp(paid), style = MaterialTheme.typography.titleSmall, color = ext.okFg)
          }
          Column(horizontalAlignment = Alignment.End) {
            Text("Sisa", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              if (rem > 0L) CourseHelpers.rp(rem) else "Lunas",
              style = MaterialTheme.typography.titleSmall,
              color = if (rem > 0L) ext.warnFg else ext.okFg,
            )
          }
        }
      }

      Text("Riwayat semester ini", style = MaterialTheme.typography.titleSmall)
      if (payments.isEmpty()) {
        Text(
          "Belum ada pembayaran tercatat.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        payments.forEachIndexed { idx, p ->
          if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                  onDismiss()
                  onEditPayment(p)
                }
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(p.ket.ifBlank { "Pembayaran" }, style = MaterialTheme.typography.titleSmall)
              Text(CourseHelpers.tglID(p.tgl), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("+${CourseHelpers.rp(p.jumlah)}", style = MaterialTheme.typography.titleSmall, color = ext.okFg)
          }
        }
      }

      GhostButton(
        text = "Cetak / Bagikan Kwitansi PDF",
        onClick = {
          runCatching {
            val file = PdfReceiptGenerator.generatePaymentReceipt(context, state, student)
            val shared = CourseNotifier.sharePdf(context, file, "Kwitansi Pembayaran - ${student.nama}")
            if (!shared) onError("Tidak ada aplikasi untuk membagikan/membuka PDF")
          }.onFailure {
            onError("Gagal membuat kwitansi PDF")
          }
        },
        modifier = Modifier.fillMaxWidth(),
        testTag = "history_export_pdf_button",
      )

      val waPhone = CourseHelpers.normalizeWhatsAppPhone(student.hp)
      if (waPhone.isNotBlank()) {
        GhostButton(
          text = if (rem > 0L) "Kirim pengingat via WhatsApp" else "Kirim kwitansi lunas via WhatsApp",
          onClick = {
            val semName = CourseHelpers.activeSemester(state)?.nama.orEmpty()
            val msg =
              if (rem > 0L) {
                "Halo ${student.nama}, info tagihan Ruang Kursus ($semName): total ${CourseHelpers.rp(totalBill)}, sudah dibayar ${CourseHelpers.rp(paid)}, sisa ${CourseHelpers.rp(rem)}."
              } else {
                "Halo ${student.nama}, pembayaran kursus Anda ($semName) sebesar ${CourseHelpers.rp(paid)} telah LUNAS. Terima kasih."
              }
            val url = "https://wa.me/$waPhone?text=${Uri.encode(msg)}"
            runCatching {
              context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
          },
          modifier = Modifier.fillMaxWidth(),
          testTag = "history_whatsapp_button",
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.End,
      ) {
        GhostButton(text = "Tutup", onClick = onDismiss)
        Spacer(Modifier.width(10.dp))
        PrimaryButton(
          text = "Catat bayar",
          onClick = {
            onDismiss()
            onAddPaymentForStudent(student)
          },
          testTag = "history_add_payment_button",
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditRekeningSheet(
  editing: Rekening?,
  onDismiss: () -> Unit,
  onSave: (String?, String, String, String) -> Unit,
  onDelete: (String) -> Unit,
  onError: (String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var bank by remember(editing) { mutableStateOf(editing?.bank.orEmpty()) }
  var no by remember(editing) { mutableStateOf(editing?.no.orEmpty()) }
  var nama by remember(editing) { mutableStateOf(editing?.nama.orEmpty()) }

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      SheetHeader(
        title = if (editing != null) "Ubah rekening" else "Tambah rekening",
        subtitle = "Ditampilkan kepada siswa saat transfer pembayaran",
      )
      OutlinedTextField(
        value = bank,
        onValueChange = { bank = it },
        label = { Text("Nama bank / e-wallet") },
        placeholder = { Text("BRI, BCA, BSI, Dana...") },
        singleLine = true,
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("rek_bank_input"),
      )
      OutlinedTextField(
        value = no,
        onValueChange = { no = it },
        label = { Text("Nomor rekening") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("rek_no_input"),
      )
      OutlinedTextField(
        value = nama,
        onValueChange = { nama = it },
        label = { Text("Atas nama") },
        singleLine = true,
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("rek_nama_input"),
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (editing != null) {
          TwoStepDeleteButton(onDelete = { onDelete(editing.id) })
        }
        Spacer(Modifier.weight(1f))
        GhostButton(text = "Batal", onClick = onDismiss)
        PrimaryButton(
          text = "Simpan",
          onClick = {
            if (bank.isBlank() || no.isBlank() || nama.isBlank()) {
              onError("Lengkapi data rekening")
              return@PrimaryButton
            }
            onSave(editing?.id, bank.trim(), no.trim(), nama.trim())
          },
          testTag = "save_rek_button",
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewConfirmationSheet(
  state: CourseState,
  kf: Konfirmasi,
  onDismiss: () -> Unit,
  onAccept: (String) -> Unit,
  onReject: (String, String) -> Unit,
) {
  val ext = LocalExtendedColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val student = CourseHelpers.findSiswa(state, kf.siswa)
  val rem = student?.let { CourseHelpers.studentRemaining(state, it) } ?: 0L
  val proofBitmap = remember(kf.bukti) { CourseHelpers.decodeDataUriBitmap(kf.bukti) }
  DisposableEffect(proofBitmap) {
    onDispose {
      if (proofBitmap != null && !proofBitmap.isRecycled) {
        proofBitmap.recycle()
      }
    }
  }
  var alasan by remember(kf.id) { mutableStateOf("") }
  var isSubmitting by remember(kf.id) { mutableStateOf(false) }
  val canAct = kf.st == "menunggu" && !isSubmitting

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      SheetHeader(title = "Periksa konfirmasi transfer")
      PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = ext.goldAccent.copy(alpha = 0.45f),
        contentPadding = 14.dp,
      ) {
        Text(student?.nama ?: "Siswa", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(CourseHelpers.rp(kf.jumlah), style = MaterialTheme.typography.headlineMedium, color = ext.warnFg)
        Spacer(Modifier.height(6.dp))
        Text("Tanggal transfer: ${CourseHelpers.tglID(kf.tgl)}", style = MaterialTheme.typography.bodySmall)
        Text("Ke rekening: ${CourseHelpers.rekeningLabel(state, kf.rek)}", style = MaterialTheme.typography.bodySmall)
        Text("Pengirim: ${kf.pengirim}", style = MaterialTheme.typography.bodySmall)
        Text("Sisa tagihan siswa: ${CourseHelpers.rp(rem)}", style = MaterialTheme.typography.bodySmall)
        if (kf.ket.isNotBlank()) {
          Text("Catatan: ${kf.ket}", style = MaterialTheme.typography.bodySmall)
        }
      }

      if (proofBitmap != null && !proofBitmap.isRecycled) {
        Text("Bukti transfer", style = MaterialTheme.typography.titleSmall)
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = PremiumFieldShape,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Image(
            bitmap = proofBitmap.asImageBitmap(),
            contentDescription = "Bukti transfer",
            modifier = Modifier.fillMaxWidth().height(260.dp),
            contentScale = ContentScale.Fit,
          )
        }
      }

      OutlinedTextField(
        value = alasan,
        onValueChange = { alasan = it },
        label = { Text("Alasan jika ditolak (opsional)") },
        singleLine = true,
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("kf_reject_reason_input"),
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = {
            if (canAct) {
              isSubmitting = true
              onReject(kf.id, alasan.trim().ifBlank { "Tidak cocok" })
            }
          },
          enabled = canAct,
          colors = ButtonDefaults.buttonColors(containerColor = ext.badBg, contentColor = ext.badFg),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, ext.badFg.copy(alpha = 0.30f)),
          modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("reject_kf_button"),
        ) {
          Text("Tolak", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.weight(1f))
        GhostButton(text = "Nanti", onClick = onDismiss)
        PrimaryButton(
          text = "Terima",
          enabled = canAct,
          onClick = {
            if (canAct) {
              isSubmitting = true
              onAccept(kf.id)
            }
          },
          testTag = "accept_kf_button",
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentConfirmTransferSheet(
  state: CourseState,
  onDismiss: () -> Unit,
  onSubmit: (Long, String, String, String, String, String, (Boolean) -> Unit) -> Unit,
  onError: (String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val student = CourseHelpers.findSiswa(state, state.me)
  val rem = student?.let { CourseHelpers.studentRemaining(state, it) } ?: 0L

  var jumlah by remember { mutableStateOf(if (rem > 0L) rem.toString() else "") }
  var tgl by remember { mutableStateOf(CourseHelpers.todayIso()) }
  var rekId by remember(state.rek) { mutableStateOf(state.rek.firstOrNull()?.id.orEmpty()) }
  var pengirim by remember(student) { mutableStateOf(student?.nama.orEmpty()) }
  var ket by remember { mutableStateOf("") }
  var buktiDataUri by remember { mutableStateOf("") }
  var isSubmitting by remember { mutableStateOf(false) }

  val proofBitmap = remember(buktiDataUri) { CourseHelpers.decodeDataUriBitmap(buktiDataUri) }
  DisposableEffect(proofBitmap) {
    onDispose {
      if (proofBitmap != null && !proofBitmap.isRecycled) {
        proofBitmap.recycle()
      }
    }
  }
  val rekOptions = remember(state.rek) { state.rek.map { it.id to "${it.bank} ${it.no} (${it.nama})" } }

  val photoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
      if (uri == null) return@rememberLauncherForActivityResult
      scope.launch {
        val compressed = withContext(Dispatchers.IO) { CourseHelpers.compressImageUriToDataUri(context, uri) }
        if (compressed != null) {
          buktiDataUri = compressed
        } else {
          onError("Gagal memproses gambar bukti transfer")
        }
      }
    }

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      SheetHeader(
        title = "Konfirmasi transfer",
        subtitle = "Kirim rincian transfer agar diverifikasi oleh admin",
      )
      OutlinedTextField(
        value = jumlah,
        onValueChange = { jumlah = it.filter { ch -> ch.isDigit() } },
        label = { Text("Jumlah transfer (Rp)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("confirm_jumlah_input"),
      )
      DatePickerField(
        label = "Tanggal transfer",
        dateIso = tgl,
        onDateChange = { tgl = it },
        modifier = Modifier.fillMaxWidth(),
        testTag = "confirm_tgl_picker",
      )
      if (rekOptions.isNotEmpty()) {
        SelectDropdown(
          label = "Rekening tujuan",
          selectedKey = rekId,
          options = rekOptions,
          onSelect = { rekId = it },
          modifier = Modifier.fillMaxWidth(),
          testTag = "confirm_rek_picker",
        )
      }
      OutlinedTextField(
        value = pengirim,
        onValueChange = { pengirim = it },
        label = { Text("Nama pengirim di rekening") },
        singleLine = true,
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("confirm_pengirim_input"),
      )

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GhostButton(
          text = if (buktiDataUri.isBlank()) "Lampirkan bukti transfer (opsional)" else "Ganti foto bukti",
          onClick = {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          modifier = Modifier.fillMaxWidth(),
          testTag = "pick_bukti_button",
        )
        if (proofBitmap != null && !proofBitmap.isRecycled) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = PremiumFieldShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Image(
              bitmap = proofBitmap.asImageBitmap(),
              contentDescription = "Preview bukti transfer",
              modifier = Modifier.fillMaxWidth().height(160.dp),
              contentScale = ContentScale.Fit,
            )
          }
        }
      }

      OutlinedTextField(
        value = ket,
        onValueChange = { ket = it },
        label = { Text("Catatan (opsional)") },
        singleLine = true,
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("confirm_ket_input"),
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.End,
      ) {
        GhostButton(text = "Batal", onClick = onDismiss)
        Spacer(Modifier.width(10.dp))
        PrimaryButton(
          text = if (isSubmitting) "Mengirim..." else "Kirim konfirmasi",
          enabled = !isSubmitting,
          onClick = {
            isSubmitting = true
            onSubmit(jumlah.toLongOrNull() ?: 0L, tgl, rekId, pengirim.trim(), ket.trim(), buktiDataUri) { ok ->
              isSubmitting = false
              if (ok) onDismiss()
            }
          },
          testTag = "submit_confirm_transfer_button",
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SemesterSettingsSheet(
  state: CourseState,
  onDismiss: () -> Unit,
  onSwitchSemester: (String) -> Unit,
  onCreateSemester: () -> Unit,
  onSaveSettings: (String, String, String, Map<String, Long>, String, (Boolean) -> Unit) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val sem = CourseHelpers.activeSemester(state)
  var nama by remember(state.cur, sem) { mutableStateOf(sem?.nama.orEmpty()) }
  var mulai by remember(state.cur, sem) { mutableStateOf(sem?.mulai.orEmpty()) }
  var selesai by remember(state.cur, sem) { mutableStateOf(sem?.selesai.orEmpty()) }
  var newPassword by remember { mutableStateOf("") }
  var isSaving by remember { mutableStateOf(false) }

  val feesMap = remember(state.k, state.cur) {
    mutableStateMapOf<String, String>().apply {
      state.k.forEach { put(it.id, it.biaya.toString()) }
    }
  }
  val semOptions = remember(state.sem) { state.sem.map { it.id to it.nama } }

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      SheetHeader(
        title = "Semester & biaya kursus",
        subtitle = "Kelola periode belajar, biaya per kelas, dan kata sandi instruktur",
      )
      if (semOptions.isNotEmpty()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          SelectDropdown(
            label = "Semester aktif",
            selectedKey = state.cur,
            options = semOptions,
            onSelect = onSwitchSemester,
            modifier = Modifier.weight(1f),
            testTag = "semester_picker",
          )
          GhostButton(
            text = "+ Baru",
            onClick = onCreateSemester,
            testTag = "new_semester_button",
          )
        }
      }
      OutlinedTextField(
        value = nama,
        onValueChange = { nama = it },
        label = { Text("Nama semester") },
        singleLine = true,
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("semester_nama_input"),
      )
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DatePickerField(
          label = "Mulai",
          dateIso = mulai,
          onDateChange = { mulai = it },
          modifier = Modifier.weight(1f),
          testTag = "semester_mulai_picker",
        )
        DatePickerField(
          label = "Selesai",
          dateIso = selesai,
          onDateChange = { selesai = it },
          modifier = Modifier.weight(1f),
          testTag = "semester_selesai_picker",
        )
      }

      if (state.k.isNotEmpty()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Text("Biaya per kelas (semester)", style = MaterialTheme.typography.titleSmall)
        state.k.forEach { k ->
          OutlinedTextField(
            value = feesMap[k.id] ?: k.biaya.toString(),
            onValueChange = { next -> feesMap[k.id] = next.filter { ch -> ch.isDigit() } },
            label = { Text(k.nama) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = PremiumFieldShape,
            colors = premiumFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("fee_input_${k.id}"),
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)
      OutlinedTextField(
        value = newPassword,
        onValueChange = { newPassword = it },
        label = { Text("Ganti kata sandi instruktur (opsional)") },
        placeholder = { Text("Kosongkan jika tidak diganti (min 8 karakter)") },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("semester_new_password_input"),
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.End,
      ) {
        GhostButton(text = "Tutup", onClick = onDismiss)
        Spacer(Modifier.width(10.dp))
        PrimaryButton(
          text = if (isSaving) "Menyimpan..." else "Simpan",
          enabled = !isSaving,
          onClick = {
            isSaving = true
            val parsedFees = feesMap.mapValues { it.value.toLongOrNull() ?: 0L }
            onSaveSettings(nama.trim(), mulai, selesai, parsedFees, newPassword) { ok ->
              isSaving = false
              if (ok) onDismiss()
            }
          },
          testTag = "save_semester_button",
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangeStudentPinSheet(
  studentName: String,
  onDismiss: () -> Unit,
  onSubmit: (String, String, String, (Boolean) -> Unit) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var oldPin by remember { mutableStateOf("") }
  var newPin by remember { mutableStateOf("") }
  var confirmPin by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }
  var isSaving by remember { mutableStateOf(false) }

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      SheetHeader(
        title = "Ganti PIN Login",
        subtitle = "Akun: ${studentName.ifBlank { "Siswa" }} · Gunakan 4–6 digit angka",
      )
      OutlinedTextField(
        value = oldPin,
        onValueChange = {
          oldPin = it.filter(Char::isDigit).take(6)
          errorMsg = null
        },
        label = { Text("PIN lama") },
        placeholder = { Text("4–6 digit angka") },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("student_old_pin_input"),
      )
      OutlinedTextField(
        value = newPin,
        onValueChange = {
          newPin = it.filter(Char::isDigit).take(6)
          errorMsg = null
        },
        label = { Text("PIN baru (4–6 digit)") },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("student_new_pin_input"),
      )
      OutlinedTextField(
        value = confirmPin,
        onValueChange = {
          confirmPin = it.filter(Char::isDigit).take(6)
          errorMsg = null
        },
        label = { Text("Ulangi PIN baru") },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("student_confirm_pin_input"),
      )
      if (!errorMsg.isNullOrBlank()) {
        Text(
          text = errorMsg!!,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
          modifier = Modifier.testTag("change_pin_error_text"),
        )
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.End,
      ) {
        GhostButton(text = "Batal", onClick = onDismiss)
        Spacer(Modifier.width(10.dp))
        PrimaryButton(
          text = if (isSaving) "Menyimpan..." else "Simpan PIN",
          enabled = !isSaving,
          onClick = {
            val localErr = CourseHelpers.validateStudentPinChange(oldPin, newPin, confirmPin)
            if (localErr != null) {
              errorMsg = localErr
              return@PrimaryButton
            }
            isSaving = true
            onSubmit(oldPin, newPin, confirmPin) { ok ->
              isSaving = false
              if (ok) onDismiss()
            }
          },
          testTag = "submit_change_pin_button",
        )
      }
    }
  }
}
