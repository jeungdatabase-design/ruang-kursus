package com.example.ui.sheets

import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CourseState
import com.example.data.model.Jadwal
import com.example.data.model.Kelas
import com.example.data.model.LaptopMode
import com.example.data.model.Modul
import com.example.data.model.ModuleType
import com.example.data.model.Siswa
import com.example.ui.components.DatePickerField
import com.example.ui.components.GhostButton
import com.example.ui.components.PremiumFieldShape
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SelectDropdown
import com.example.ui.components.SheetHeader
import com.example.ui.components.StatusTag
import com.example.ui.components.TagTone
import com.example.ui.components.TimePickerField
import com.example.ui.components.TwoStepDeleteButton
import com.example.ui.components.premiumFieldColors
import com.example.ui.theme.LocalExtendedColors
import com.example.util.CourseHelpers

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSiswaSheet(
  state: CourseState,
  editing: Siswa?,
  defaultSendWelcomeWa: Boolean,
  appDownloadLink: String,
  isSendingWelcome: Boolean,
  onDismiss: () -> Unit,
  onSave: (String?, String, String, String, Long, String, Boolean) -> Unit,
  onSendWelcomeWa: (String, String, String, String) -> Unit,
  onDelete: (String) -> Unit,
  onError: (String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var nama by remember(editing) { mutableStateOf(editing?.nama.orEmpty()) }
  var hp by remember(editing) { mutableStateOf(editing?.hp.orEmpty()) }
  var kelas by remember(editing, state.k) {
    mutableStateOf(editing?.kelas?.takeIf { id -> state.k.any { it.id == id } } ?: state.k.firstOrNull()?.id.orEmpty())
  }
  var diskon by remember(editing) { mutableStateOf(editing?.diskon?.toString() ?: "0") }
  var pin by remember(editing) { mutableStateOf(editing?.pin.orEmpty()) }
  var sendWelcomeWa by remember(editing, defaultSendWelcomeWa) {
    mutableStateOf(editing == null && defaultSendWelcomeWa)
  }
  val classOptions =
    remember(state.k, state.s, editing) {
      state.k.map { k ->
        val used = CourseHelpers.usedClassSeats(state, k.id, editing?.id)
        val suffix = if (k.kuota > 0) " ($used/${k.kuota})" else ""
        k.id to "${k.nama}$suffix"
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
        title = if (editing != null) "Ubah data siswa" else "Tambah siswa",
        subtitle = "Lengkapi identitas, kelas, dan PIN masuk siswa",
      )
      OutlinedTextField(
        value = nama,
        onValueChange = { nama = it },
        label = { Text("Nama lengkap") },
        singleLine = true,
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("siswa_nama_input"),
      )
      OutlinedTextField(
        value = hp,
        onValueChange = { hp = it },
        label = { Text("Nomor WhatsApp") },
        placeholder = { Text("08xxxxxxxxxx") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("siswa_hp_input"),
      )
      if (classOptions.isNotEmpty()) {
        SelectDropdown(
          label = "Kelas",
          selectedKey = kelas,
          options = classOptions,
          onSelect = { kelas = it },
          modifier = Modifier.fillMaxWidth(),
          testTag = "siswa_kelas_picker",
        )
      } else {
        Text(
          "Belum ada kelas. Buat kelas di menu Kelola Kelas agar siswa mendapat jadwal dan tagihan.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = diskon,
          onValueChange = { diskon = it.filter { ch -> ch.isDigit() } },
          label = { Text("Potongan (Rp)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          shape = PremiumFieldShape,
          colors = premiumFieldColors(),
          modifier = Modifier.weight(1f).testTag("siswa_diskon_input"),
        )
        OutlinedTextField(
          value = pin,
          onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(6) },
          label = { Text("PIN masuk") },
          placeholder = { Text("Opsional (4 digit)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          shape = PremiumFieldShape,
          colors = premiumFieldColors(),
          modifier = Modifier.weight(1f).testTag("siswa_pin_input"),
        )
      }
      val ext = LocalExtendedColors.current
      val previewPin = CourseHelpers.effectiveStudentPin(hp, pin)
      if (editing == null) {
        Surface(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable { sendWelcomeWa = !sendWelcomeWa },
          shape = RoundedCornerShape(14.dp),
          color = if (sendWelcomeWa) ext.goldSoft else MaterialTheme.colorScheme.background,
          border =
            BorderStroke(
              1.dp,
              if (sendWelcomeWa) ext.goldAccent.copy(alpha = 0.5f)
              else MaterialTheme.colorScheme.outline,
            ),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Kirim akun & link aplikasi ke WA", style = MaterialTheme.typography.titleSmall)
              val linkStatus = if (appDownloadLink.isNotBlank()) "link siap" else "link belum diatur"
              Text(
                "User: ${hp.trim().ifBlank { "-" }} · PIN: $previewPin · $linkStatus",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = sendWelcomeWa,
              onCheckedChange = { sendWelcomeWa = it },
              modifier = Modifier.testTag("siswa_send_welcome_switch"),
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = ext.goldAccent,
                ),
            )
          }
        }
      } else {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.background,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              "Info Login: ${hp.trim().ifBlank { "-" }} · PIN: $previewPin",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            GhostButton(
              text = if (isSendingWelcome) "Mengirim WA…" else "Kirim Info Login & Link ke WA",
              onClick = {
                if (!CourseHelpers.isValidPhoneDigits(hp)) {
                  onError("Nomor WhatsApp siswa belum valid (min. 8 digit)")
                } else {
                  onSendWelcomeWa(nama.trim().ifBlank { editing.nama }, hp.trim(), pin.trim(), kelas)
                }
              },
              enabled = !isSendingWelcome,
              leadingIcon = Icons.Filled.Chat,
              modifier = Modifier.fillMaxWidth(),
              testTag = "siswa_resend_welcome_button",
            )
          }
        }
      }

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
            if (nama.isBlank()) {
              onError("Nama siswa wajib diisi")
              return@PrimaryButton
            }
            if (hp.isNotBlank() && CourseHelpers.isDuplicateStudentPhone(state, hp, editing?.id)) {
              onError("Nomor WhatsApp sudah terdaftar oleh siswa lain")
              return@PrimaryButton
            }
            if (pin.isNotBlank() && pin.trim().length < 4) {
              onError("PIN minimal 4 digit atau kosongkan untuk 4 digit terakhir HP")
              return@PrimaryButton
            }
            if (editing == null && sendWelcomeWa && !CourseHelpers.isValidPhoneDigits(hp)) {
              onError("Isi nomor WhatsApp siswa yang valid (min. 8 digit) atau matikan kirim WA")
              return@PrimaryButton
            }
            val selectedClass = CourseHelpers.findKelas(state, kelas)
            val isChangingOrAddingClass = editing == null || editing.kelas != kelas
            if (selectedClass != null && selectedClass.kuota > 0 && isChangingOrAddingClass) {
              val used = CourseHelpers.usedClassSeats(state, selectedClass.id, editing?.id)
              if (used >= selectedClass.kuota) {
                onError("Kuota kelas ${selectedClass.nama} sudah penuh ($used/${selectedClass.kuota} kursi)")
                return@PrimaryButton
              }
            }
            onSave(
              editing?.id,
              nama.trim(),
              hp.trim(),
              kelas,
              diskon.toLongOrNull() ?: 0L,
              pin.trim(),
              editing == null && sendWelcomeWa,
            )
          },
          testTag = "save_siswa_button",
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditKelasSheet(
  editing: Kelas?,
  onDismiss: () -> Unit,
  onSave: (String?, String, String, String, String, Long, Int, Int, String, Int) -> Unit,
  onDelete: (String) -> Unit,
  onError: (String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var nama by remember(editing) { mutableStateOf(editing?.nama.orEmpty()) }
  var instructors by remember(editing) {
    val parsed = CourseHelpers.parseInstructors(editing?.ins.orEmpty())
    mutableStateOf(if (parsed.isEmpty()) listOf("") else parsed)
  }
  var hari by remember(editing) { mutableStateOf(editing?.hari?.ifBlank { "Senin" } ?: "Senin") }
  var jam by remember(editing) { mutableStateOf(editing?.jam?.ifBlank { "09:00" } ?: "09:00") }
  var biaya by remember(editing) { mutableStateOf((editing?.biaya ?: 1_500_000L).toString()) }
  var kuota by remember(editing) { mutableStateOf((editing?.kuota ?: 10).toString()) }
  var laptop by remember(editing) { mutableStateOf((editing?.laptop ?: 0).toString()) }
  var mode by remember(editing) { mutableStateOf(editing?.mode?.ifBlank { "sesi" } ?: "sesi") }
  var durasi by remember(editing) { mutableStateOf((editing?.durasi ?: 90).toString()) }

  val hariOptions = remember { CourseHelpers.HARI_ORDER.map { it to it } }
  val modeOptions = remember { LaptopMode.entries.map { it.key to it.label } }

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
        title = if (editing != null) "Ubah kelas" else "Buat kelas baru",
        subtitle = "Atur jadwal rutin, biaya semester, dan giliran laptop",
      )
      OutlinedTextField(
        value = nama,
        onValueChange = { nama = it },
        label = { Text("Nama kelas") },
        singleLine = true,
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("kelas_nama_input"),
      )
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text("Instruktur kelas", style = MaterialTheme.typography.titleSmall)
            if (instructors.size > 1) {
              StatusTag("${instructors.size} orang", TagTone.GOLD)
            }
          }
          GhostButton(
            text = "Tambah",
            onClick = { instructors = instructors + "" },
            leadingIcon = Icons.Filled.Add,
            testTag = "add_kelas_ins_button",
          )
        }
        instructors.forEachIndexed { idx, insName ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = insName,
              onValueChange = { v ->
                instructors = instructors.mapIndexed { i, old -> if (i == idx) v else old }
              },
              label = { Text(if (instructors.size > 1) "Instruktur ${idx + 1}" else "Nama instruktur") },
              placeholder = { Text("Contoh: Budi Santoso") },
              singleLine = true,
              shape = PremiumFieldShape,
              colors = premiumFieldColors(),
              modifier = Modifier.weight(1f).testTag(if (idx == 0) "kelas_ins_input" else "kelas_ins_input_$idx"),
            )
            if (instructors.size > 1) {
              IconButton(
                onClick = { instructors = instructors.filterIndexed { i, _ -> i != idx } },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("remove_kelas_ins_$idx"),
              ) {
                Icon(
                  Icons.Filled.Close,
                  contentDescription = "Hapus instruktur ${idx + 1}",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SelectDropdown(
          label = "Hari",
          selectedKey = hari,
          options = hariOptions,
          onSelect = { hari = it },
          modifier = Modifier.weight(1f),
          testTag = "kelas_hari_picker",
        )
        TimePickerField(
          label = "Jam",
          time24 = jam,
          onTimeChange = { jam = it },
          modifier = Modifier.weight(1f),
          testTag = "kelas_jam_input",
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = biaya,
          onValueChange = { biaya = it.filter { ch -> ch.isDigit() } },
          label = { Text("Biaya semester (Rp)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          shape = PremiumFieldShape,
          colors = premiumFieldColors(),
          modifier = Modifier.weight(1f).testTag("kelas_biaya_input"),
        )
        OutlinedTextField(
          value = kuota,
          onValueChange = { kuota = it.filter { ch -> ch.isDigit() } },
          label = { Text("Kuota kursi") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          shape = PremiumFieldShape,
          colors = premiumFieldColors(),
          modifier = Modifier.weight(1f).testTag("kelas_kuota_input"),
        )
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outline)
      Text("Pengaturan laptop praktik", style = MaterialTheme.typography.titleSmall)
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = laptop,
          onValueChange = { laptop = it.filter { ch -> ch.isDigit() } },
          label = { Text("Jumlah laptop") },
          placeholder = { Text("0 = bebas") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          shape = PremiumFieldShape,
          colors = premiumFieldColors(),
          modifier = Modifier.weight(1f).testTag("kelas_laptop_input"),
        )
        if ((laptop.toIntOrNull() ?: 0) > 0 && mode == "sesi") {
          OutlinedTextField(
            value = durasi,
            onValueChange = { durasi = it.filter { ch -> ch.isDigit() } },
            label = { Text("Durasi sesi (mnt)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = PremiumFieldShape,
            colors = premiumFieldColors(),
            modifier = Modifier.weight(1f).testTag("kelas_durasi_input"),
          )
        }
      }
      if ((laptop.toIntOrNull() ?: 0) > 0) {
        SelectDropdown(
          label = "Cara membagi giliran",
          selectedKey = mode,
          options = modeOptions,
          onSelect = { mode = it },
          modifier = Modifier.fillMaxWidth(),
          testTag = "kelas_mode_picker",
        )
      }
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
            if (nama.isBlank()) {
              onError("Nama kelas wajib diisi")
              return@PrimaryButton
            }
            onSave(
              editing?.id,
              nama.trim(),
              CourseHelpers.formatInstructors(instructors),
              hari,
              jam.trim().ifBlank { "09:00" },
              biaya.toLongOrNull() ?: 0L,
              (kuota.toIntOrNull() ?: 10).coerceAtLeast(1),
              (laptop.toIntOrNull() ?: 0).coerceAtLeast(0),
              mode,
              (durasi.toIntOrNull() ?: 90).coerceIn(15, 300),
            )
          },
          testTag = "save_kelas_button",
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaptopSettingsSheet(
  kelas: Kelas,
  studentCount: Int,
  onDismiss: () -> Unit,
  onSave: (String, Int, String, Int) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var laptop by remember(kelas) { mutableStateOf(kelas.laptop.toString()) }
  var mode by remember(kelas) { mutableStateOf(kelas.mode.ifBlank { "sesi" }) }
  var durasi by remember(kelas) { mutableStateOf((if (kelas.durasi > 0) kelas.durasi else 90).toString()) }
  val modeOptions = remember { LaptopMode.entries.map { it.key to it.label } }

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
        title = "Laptop & giliran · ${kelas.nama}",
        subtitle = "Saat ini ada $studentCount siswa terdaftar. Jika laptop lebih sedikit dari siswa, sistem membagi kelompok otomatis.",
      )
      OutlinedTextField(
        value = laptop,
        onValueChange = { laptop = it.filter { ch -> ch.isDigit() } },
        label = { Text("Jumlah laptop tersedia (0 = tidak dibatasi)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("laptop_count_input"),
      )
      if ((laptop.toIntOrNull() ?: 0) > 0) {
        SelectDropdown(
          label = "Mode pembagian",
          selectedKey = mode,
          options = modeOptions,
          onSelect = { mode = it },
          modifier = Modifier.fillMaxWidth(),
          testTag = "laptop_mode_picker",
        )
        AnimatedVisibility(visible = mode == "sesi") {
          OutlinedTextField(
            value = durasi,
            onValueChange = { durasi = it.filter { ch -> ch.isDigit() } },
            label = { Text("Durasi tiap sesi (menit)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = PremiumFieldShape,
            colors = premiumFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("laptop_durasi_input"),
          )
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.End,
      ) {
        GhostButton(text = "Batal", onClick = onDismiss)
        Spacer(Modifier.width(10.dp))
        PrimaryButton(
          text = "Simpan",
          onClick = {
            onSave(
              kelas.id,
              (laptop.toIntOrNull() ?: 0).coerceAtLeast(0),
              mode,
              (durasi.toIntOrNull() ?: 90).coerceIn(15, 300),
            )
          },
          testTag = "save_laptop_button",
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageClassSheet(
  kelas: Kelas,
  onDismiss: () -> Unit,
  onEditClass: (Kelas) -> Unit,
  onToggleActive: (String) -> Unit,
  onDeleteClass: (String) -> Unit,
  onCreateNewClass: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      SheetHeader(
        title = "Kelola kelas · ${kelas.nama}",
        subtitle =
          if (kelas.isAktif) "Kelas sedang aktif dan modul terlihat oleh siswa."
          else "Kelas sedang nonaktif, siswa tidak melihat modulnya.",
      )
      Spacer(Modifier.height(2.dp))
      PrimaryButton(
        text = "Ubah nama & pengaturan",
        onClick = {
          onDismiss()
          onEditClass(kelas)
        },
        modifier = Modifier.fillMaxWidth(),
        testTag = "manage_edit_class_button",
      )
      GhostButton(
        text = if (kelas.isAktif) "Nonaktifkan kelas" else "Aktifkan kelas",
        onClick = {
          onToggleActive(kelas.id)
          onDismiss()
        },
        modifier = Modifier.fillMaxWidth(),
        testTag = "manage_toggle_class_button",
      )
      GhostButton(
        text = "+ Buat kelas baru",
        onClick = {
          onDismiss()
          onCreateNewClass()
        },
        modifier = Modifier.fillMaxWidth(),
        testTag = "manage_new_class_button",
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TwoStepDeleteButton(
          onDelete = {
            onDeleteClass(kelas.id)
            onDismiss()
          },
          label = "Hapus kelas",
          confirmLabel = "Yakin hapus kelas?",
        )
        GhostButton(text = "Tutup", onClick = onDismiss)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditModulSheet(
  state: CourseState,
  editing: Modul?,
  defaultClassId: String,
  onDismiss: () -> Unit,
  onSave: (String?, String, String, String, String, String, String, String) -> Unit,
  onDelete: (String) -> Unit,
  onError: (String) -> Unit,
) {
  val context = LocalContext.current
  val ext = LocalExtendedColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var classId by remember(editing, defaultClassId) {
    mutableStateOf(
      editing?.k?.takeIf { id -> state.k.any { it.id == id } }
        ?: defaultClassId.takeIf { id -> state.k.any { it.id == id } }
        ?: state.k.firstOrNull()?.id.orEmpty()
    )
  }
  var tipe by remember(editing) { mutableStateOf(editing?.tipe?.ifBlank { "teks" } ?: "teks") }
  var judul by remember(editing) { mutableStateOf(editing?.judul.orEmpty()) }
  var isi by remember(editing) { mutableStateOf(editing?.isi.orEmpty()) }
  var link by remember(editing) { mutableStateOf(editing?.link.orEmpty()) }
  var fileData by remember(editing) { mutableStateOf(editing?.file.orEmpty()) }
  var fname by remember(editing) { mutableStateOf(editing?.fname.orEmpty()) }
  var validationError by remember(editing) { mutableStateOf<CourseHelpers.ModuleValidationResult?>(null) }

  val pdfPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
      if (uri == null) return@rememberLauncherForActivityResult
      runCatching {
          val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: byteArrayOf()
          if (bytes.isEmpty()) {
            onError("File PDF kosong")
            return@rememberLauncherForActivityResult
          }
          if (bytes.size > 2 * 1024 * 1024) {
            onError("Ukuran PDF maksimal 2 MB agar cepat disinkronkan")
            return@rememberLauncherForActivityResult
          }
          var displayName = "materi.pdf"
          context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
              displayName = cursor.getString(idx) ?: "materi.pdf"
            }
          }
          val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
          fileData = "data:application/pdf;base64,$b64"
          fname = displayName
          if (validationError?.field == CourseHelpers.ModuleFieldError.PDF_FILE) {
            validationError = null
          }
        }
        .onFailure { onError("Gagal membaca file PDF") }
    }

  val classOptions = remember(state.k) { state.k.map { it.id to it.nama } }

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
        title = if (editing != null) "Ubah modul" else "Beri modul baru",
        subtitle = "Pilih tipe materi, tautan video, atau lampirkan PDF",
      )
      if (classOptions.isNotEmpty()) {
        SelectDropdown(
          label = "Untuk kelas",
          selectedKey = classId,
          options = classOptions,
          onSelect = { classId = it },
          modifier = Modifier.fillMaxWidth(),
          testTag = "modul_kelas_picker",
        )
      }

      // Segmented type selector
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(PremiumFieldShape)
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, MaterialTheme.colorScheme.outline, PremiumFieldShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        ModuleType.entries.forEach { mt ->
          val selected = tipe == mt.key
          val bg by animateColorAsState(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent, label = "mt_bg")
          val fg by animateColorAsState(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, label = "mt_fg")
          Box(
            modifier =
              Modifier.weight(1f)
                .defaultMinSize(minHeight = 40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(bg)
                .then(
                  if (selected) Modifier.border(1.dp, ext.goldAccent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                  else Modifier
                )
                .clickable {
                  tipe = mt.key
                  validationError = null
                }
                .testTag("modul_type_${mt.key}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(mt.label, style = MaterialTheme.typography.labelMedium, color = fg, fontWeight = FontWeight.Bold)
          }
        }
      }

      OutlinedTextField(
        value = judul,
        onValueChange = {
          judul = it
          if (validationError?.field == CourseHelpers.ModuleFieldError.JUDUL) validationError = null
        },
        label = { Text("Judul modul") },
        isError = validationError?.field == CourseHelpers.ModuleFieldError.JUDUL,
        supportingText =
          if (validationError?.field == CourseHelpers.ModuleFieldError.JUDUL) {
            { Text(validationError!!.message) }
          } else null,
        singleLine = true,
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("modul_judul_input"),
      )

      if (tipe == "pdf") {
        val pdfErr = validationError?.field == CourseHelpers.ModuleFieldError.PDF_FILE
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = PremiumFieldShape,
          color = if (pdfErr) ext.badBg else ext.goldSoft,
          border = BorderStroke(1.dp, if (pdfErr) ext.badFg else ext.goldAccent.copy(alpha = 0.4f)),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              if (fname.isNotBlank()) "Terlampir: $fname" else "Pilih file PDF dari perangkat (maks 2 MB)",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
            )
            if (pdfErr) {
              Text(
                validationError!!.message,
                style = MaterialTheme.typography.bodySmall,
                color = ext.badFg,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              GhostButton(
                text = if (fileData.isNotBlank()) "Ganti PDF" else "Pilih PDF",
                onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                testTag = "pick_pdf_button",
              )
              if (fileData.isNotBlank()) {
                GhostButton(
                  text = "Hapus file",
                  onClick = {
                    fileData = ""
                    fname = ""
                  },
                )
              }
            }
          }
        }
      }

      if (tipe == "pdf" || tipe == "video" || tipe == "teks" || tipe == "html") {
        val linkErr = validationError?.field == CourseHelpers.ModuleFieldError.LINK
        OutlinedTextField(
          value = link,
          onValueChange = {
            link = it
            if (validationError?.field == CourseHelpers.ModuleFieldError.LINK ||
              validationError?.field == CourseHelpers.ModuleFieldError.PDF_FILE ||
              validationError?.field == CourseHelpers.ModuleFieldError.ISI
            ) {
              validationError = null
            }
          },
          label = {
            Text(
              when (tipe) {
                "video" -> "Tautan video (YouTube / Drive / Vimeo / MP4)"
                "pdf" -> "Tautan PDF eksternal (opsional jika unggah file)"
                else -> "Tautan pendukung (opsional jika isi teks diisi)"
              }
            )
          },
          isError = linkErr,
          supportingText = if (linkErr) { { Text(validationError!!.message) } } else null,
          singleLine = true,
          shape = PremiumFieldShape,
          colors = premiumFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("modul_link_input"),
        )
      }

      val isiErr = validationError?.field == CourseHelpers.ModuleFieldError.ISI
      OutlinedTextField(
        value = isi,
        onValueChange = {
          isi = it
          if (validationError?.field == CourseHelpers.ModuleFieldError.ISI) validationError = null
        },
        label = {
          Text(
            when (tipe) {
              "html" -> "Kode HTML materi"
              "pdf" -> "Ringkasan / catatan PDF (opsional)"
              "video" -> "Catatan video (opsional)"
              else -> "Isi materi"
            }
          )
        },
        isError = isiErr,
        supportingText = if (isiErr) { { Text(validationError!!.message) } } else null,
        minLines = 4,
        maxLines = 8,
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("modul_isi_input"),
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
            val cleanLink = link.trim()
            val err = CourseHelpers.validateModuleInput(classId, tipe, judul, isi, cleanLink, fileData)
            if (err != null) {
              validationError = err
              onError(err.message)
              return@PrimaryButton
            }
            onSave(editing?.id, classId, tipe, judul.trim(), isi.trim(), cleanLink, fileData, fname)
          },
          testTag = "save_modul_button",
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditJadwalSheet(
  state: CourseState,
  editing: Jadwal?,
  defaultClassId: String,
  onDismiss: () -> Unit,
  onSave: (String?, String, String, String, String, String, String, String) -> Unit,
  onDelete: (String) -> Unit,
  onError: (String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var classId by remember(editing, defaultClassId) {
    mutableStateOf(
      editing?.k?.takeIf { id -> state.k.any { it.id == id } }
        ?: defaultClassId.takeIf { id -> state.k.any { it.id == id } }
        ?: state.k.firstOrNull()?.id.orEmpty()
    )
  }
  val defaultJam = CourseHelpers.findKelas(state, classId)?.jam?.ifBlank { "09:00" } ?: "09:00"
  var tgl by remember(editing) { mutableStateOf(editing?.tgl?.ifBlank { CourseHelpers.todayIso() } ?: CourseHelpers.todayIso()) }
  var jam by remember(editing, defaultJam) { mutableStateOf(editing?.jam?.ifBlank { defaultJam } ?: defaultJam) }
  var topik by remember(editing) { mutableStateOf(editing?.topik.orEmpty()) }
  var ruang by remember(editing) { mutableStateOf(editing?.ruang.orEmpty()) }
  var modId by remember(editing) { mutableStateOf(editing?.mod.orEmpty()) }
  var stStatus by remember(editing) { mutableStateOf(editing?.st?.ifBlank { "jadwal" } ?: "jadwal") }

  val classOptions = remember(state.k) { state.k.map { it.id to it.nama } }
  val moduleOptions =
    remember(state.m, classId) {
      listOf("" to "Otomatis ikuti urutan modul") + CourseHelpers.modulesOf(state, classId).map { it.id to it.judul }
    }
  val statusOptions = remember { listOf("jadwal" to "Terjadwal", "batal" to "Dibatalkan") }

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
        title = if (editing != null) "Ubah pertemuan" else "Tambah pertemuan",
        subtitle = "Tentukan tanggal, ruang, dan modul yang dibahas",
      )
      if (classOptions.isNotEmpty()) {
        SelectDropdown(
          label = "Kelas",
          selectedKey = classId,
          options = classOptions,
          onSelect = {
            classId = it
            if (!state.m.any { m -> m.id == modId && m.k == it }) modId = ""
          },
          modifier = Modifier.fillMaxWidth(),
          testTag = "jadwal_kelas_picker",
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DatePickerField(
          label = "Tanggal",
          dateIso = tgl,
          onDateChange = { tgl = it },
          modifier = Modifier.weight(1.3f),
          testTag = "jadwal_tgl_picker",
        )
        TimePickerField(
          label = "Jam",
          time24 = jam,
          onTimeChange = { jam = it },
          modifier = Modifier.weight(0.9f),
          testTag = "jadwal_jam_input",
        )
      }
      OutlinedTextField(
        value = topik,
        onValueChange = { topik = it },
        label = { Text("Topik pertemuan (opsional)") },
        singleLine = true,
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("jadwal_topik_input"),
      )
      OutlinedTextField(
        value = ruang,
        onValueChange = { ruang = it },
        label = { Text("Ruang / tautan meeting") },
        singleLine = true,
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("jadwal_ruang_input"),
      )
      SelectDropdown(
        label = "Modul praktik",
        selectedKey = modId,
        options = moduleOptions,
        onSelect = { modId = it },
        modifier = Modifier.fillMaxWidth(),
        testTag = "jadwal_modul_picker",
      )
      SelectDropdown(
        label = "Status",
        selectedKey = stStatus,
        options = statusOptions,
        onSelect = { stStatus = it },
        modifier = Modifier.fillMaxWidth(),
        testTag = "jadwal_status_picker",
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
            if (classId.isBlank()) {
              onError("Buat kelas terlebih dahulu sebelum menambah pertemuan")
              return@PrimaryButton
            }
            if (tgl.isBlank()) {
              onError("Tanggal pertemuan wajib dipilih")
              return@PrimaryButton
            }
            onSave(editing?.id, classId, tgl, jam.trim().ifBlank { "09:00" }, topik.trim(), ruang.trim(), modId, stStatus)
          },
          testTag = "save_jadwal_button",
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoScheduleSheet(
  state: CourseState,
  defaultClassId: String,
  onDismiss: () -> Unit,
  onGenerate: (String, Int, String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var classId by remember(defaultClassId, state.k) {
    mutableStateOf(defaultClassId.takeIf { id -> state.k.any { it.id == id } } ?: state.k.firstOrNull()?.id.orEmpty())
  }
  var count by remember { mutableStateOf("16") }
  var ruang by remember { mutableStateOf("Lab Komputer") }
  val classOptions = remember(state.k) { state.k.map { it.id to "${it.nama} (${it.hari})" } }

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
        title = "Buat jadwal mingguan otomatis",
        subtitle = "Pertemuan dibuat mengikuti hari rutin kelas di semester aktif. Jadwal lama kelas ini pada semester aktif akan diganti.",
      )
      if (classOptions.isNotEmpty()) {
        SelectDropdown(
          label = "Kelas",
          selectedKey = classId,
          options = classOptions,
          onSelect = { classId = it },
          modifier = Modifier.fillMaxWidth(),
          testTag = "auto_jadwal_kelas_picker",
        )
      }
      OutlinedTextField(
        value = count,
        onValueChange = { count = it.filter { ch -> ch.isDigit() } },
        label = { Text("Jumlah pertemuan (1–60)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("auto_jadwal_count_input"),
      )
      OutlinedTextField(
        value = ruang,
        onValueChange = { ruang = it },
        label = { Text("Ruang / tautan default") },
        singleLine = true,
        shape = PremiumFieldShape,
        colors = premiumFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("auto_jadwal_ruang_input"),
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.End,
      ) {
        GhostButton(text = "Batal", onClick = onDismiss)
        Spacer(Modifier.width(10.dp))
        PrimaryButton(
          text = "Buat jadwal",
          enabled = classId.isNotBlank(),
          onClick = { onGenerate(classId, count.toIntOrNull() ?: 0, ruang.trim()) },
          testTag = "submit_auto_jadwal_button",
        )
      }
    }
  }
}
