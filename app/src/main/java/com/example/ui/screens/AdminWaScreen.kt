package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CourseState
import com.example.data.model.WaConfig
import com.example.data.model.WaUiState
import com.example.data.model.WelcomeWaSettings
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.GhostButton
import com.example.ui.components.GoldButton
import com.example.ui.components.PremiumCard
import com.example.ui.components.PremiumFieldShape
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SelectDropdown
import com.example.ui.components.StatusTag
import com.example.ui.components.TagTone
import com.example.ui.components.TimePickerField
import com.example.ui.components.premiumFieldColors
import com.example.ui.theme.LocalExtendedColors
import com.example.util.CourseHelpers
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

@Composable
fun AdminWaScreen(
  courseState: CourseState,
  waState: WaUiState,
  testPhone: String,
  onTestPhoneChange: (String) -> Unit,
  onRetryLoad: () -> Unit,
  onReloadLog: () -> Unit,
  onToggleActive: (Boolean) -> Unit,
  onUpdateConfig: ((WaConfig) -> WaConfig) -> Unit,
  onUpdateWelcomeSettings: ((WelcomeWaSettings) -> WelcomeWaSettings) -> Unit,
  onSendTest: () -> Unit,
  onSave: () -> Unit,
  onSendScheduleNow: () -> Unit,
  onSendBillingNow: () -> Unit,
  onBillingWarnMissingToggle: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val ext = LocalExtendedColors.current
  val cfg = waState.config
  var extraPhoneSlots by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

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
          Text("Notifikasi WhatsApp", style = MaterialTheme.typography.headlineLarge)
          Text(
            "Jadwal, tagihan, dan ucapan lunas lewat Fonnte",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(Modifier.width(10.dp))
        GhostButton(text = "Kembali", onClick = onBack, testTag = "wa_back_button")
      }
    }

    if (waState.error != null && cfg == null) {
      item {
        PremiumCard(modifier = Modifier.fillMaxWidth()) {
          Text(
            waState.error,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(Modifier.height(12.dp))
          PrimaryButton(
            text = "Coba lagi",
            onClick = onRetryLoad,
            testTag = "wa_retry_button",
          )
        }
      }
      return@LazyColumn
    }

    if (cfg == null) {
      item {
        PremiumCard(modifier = Modifier.fillMaxWidth(), contentPadding = 28.dp) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            CircularProgressIndicator(color = ext.goldAccent, modifier = Modifier.size(30.dp))
            Text(
              "Memuat pengaturan…",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      return@LazyColumn
    }

    // Active Toggle Card
    item {
      PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (cfg.aktif) ext.goldAccent else MaterialTheme.colorScheme.outline,
      ) {
        WaSwitchRow(
          title = "Pengingat jadwal otomatis",
          subtitle = if (cfg.aktif) "Aktif, jadwal dicek tiap 5 menit" else "Belum aktif",
          checked = cfg.aktif,
          onCheckedChange = onToggleActive,
          testTag = "wa_aktif_switch",
        )
      }
    }

    // Step 1: Hubungkan Fonnte
    item {
      PremiumCard(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          StepHeader(step = 1, title = "Hubungkan Fonnte")
          if (waState.isPendingSync) {
            StatusTag("Menunggu sinkron", TagTone.WARN)
          }
        }

        Spacer(Modifier.height(12.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text("Token", style = MaterialTheme.typography.labelLarge)
          if (cfg.adaToken) {
            StatusTag("Tersimpan", TagTone.OK)
          }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
          value = cfg.token,
          onValueChange = { v -> onUpdateConfig { it.copy(token = v) } },
          placeholder = {
            Text(if (cfg.adaToken) "Kosongkan jika tidak diganti" else "Tempel token di sini")
          },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("wa_token_input"),
          shape = PremiumFieldShape,
          colors = premiumFieldColors(),
        )
        if (cfg.adaToken && !waState.hasLocalFonnteToken) {
          Spacer(Modifier.height(6.dp))
          Text(
            "Untuk kirim otomatis info akun siswa baru dari HP ini, tempel token lalu ketuk Simpan sekali.",
            style = MaterialTheme.typography.bodySmall,
            color = ext.goldText,
          )
        }

        Spacer(Modifier.height(12.dp))
        val instructorPhones =
          remember(cfg.ins) {
            cfg.ins.values
              .flatMap { CourseHelpers.parseTestPhones(it) }
              .filter { CourseHelpers.isValidPhoneDigits(it) }
              .distinct()
          }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Nomor untuk tes", style = MaterialTheme.typography.labelLarge)
          if (instructorPhones.isNotEmpty()) {
            Surface(
              shape = RoundedCornerShape(99.dp),
              color = ext.goldSoft,
              border = BorderStroke(1.dp, ext.goldAccent.copy(alpha = 0.5f)),
              modifier =
                Modifier.clip(RoundedCornerShape(99.dp))
                  .clickable { onTestPhoneChange(instructorPhones.joinToString(", ")) }
                  .testTag("wa_fill_ins_test_button"),
            ) {
              Text(
                if (instructorPhones.size > 1) "Isi ${instructorPhones.size} nomor instruktur"
                else "Isi nomor instruktur",
                style = MaterialTheme.typography.labelSmall,
                color = ext.goldText,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }
        Spacer(Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = testPhone,
            onValueChange = onTestPhoneChange,
            placeholder = { Text("08xxx atau pisahkan koma") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("wa_test_phone_input"),
            shape = PremiumFieldShape,
            colors = premiumFieldColors(),
          )
          GhostButton(
            text = if (waState.isSendingTest) "Mengirim…" else "Kirim tes",
            onClick = onSendTest,
            enabled = !waState.isSendingTest,
            testTag = "wa_send_test_button",
          )
        }
      }
    }

    // Step 2: Waktu dan penerima
    item {
      PremiumCard(modifier = Modifier.fillMaxWidth()) {
        StepHeader(step = 2, title = "Waktu dan penerima")
        Spacer(Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          TimePickerField(
            label = "Jam kirim",
            time24 = cfg.jam,
            onTimeChange = { v -> onUpdateConfig { it.copy(jam = v) } },
            modifier = Modifier.weight(1f),
            testTag = "wa_time_picker",
          )
          SelectDropdown(
            label = "Zona waktu",
            selectedKey = cfg.zona,
            options =
              listOf(
                "Asia/Jakarta" to "WIB",
                "Asia/Makassar" to "WITA",
                "Asia/Jayapura" to "WIT",
              ),
            onSelect = { z -> onUpdateConfig { it.copy(zona = z) } },
            modifier = Modifier.weight(1f),
            testTag = "wa_zona_dropdown",
          )
        }

        Spacer(Modifier.height(8.dp))
        Text(
          "Pilih jam sebelum kelas paling pagi dimulai.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.height(6.dp))

        WaSwitchRow(
          title = "Kirim ke siswa",
          subtitle = "Memakai nomor WA di data siswa",
          checked = cfg.keSiswa,
          onCheckedChange = { on -> onUpdateConfig { it.copy(keSiswa = on) } },
          testTag = "wa_kesiswa_switch",
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        WaSwitchRow(
          title = "Kirim ke instruktur",
          subtitle = "Memakai nomor di bawah ini (bisa lebih dari 1 per kelas)",
          checked = cfg.keIns,
          onCheckedChange = { on -> onUpdateConfig { it.copy(keIns = on) } },
          testTag = "wa_keins_switch",
        )

        Spacer(Modifier.height(8.dp))
        if (courseState.k.isEmpty()) {
          Text(
            "Buat kelas dulu untuk mengisi nomor instruktur.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            courseState.k.forEach { kelas ->
              val insNames = CourseHelpers.parseInstructors(kelas.ins)
              val storedSlots = CourseHelpers.parseWaPhoneSlots(cfg.ins[kelas.id].orEmpty())
              val baseRows = maxOf(insNames.size, storedSlots.size, 1)
              val extra = extraPhoneSlots[kelas.id] ?: 0
              val totalRows = baseRows + extra
              val rowValues = List(totalRows) { idx -> storedSlots.getOrElse(idx) { "" } }
              val filledCount = storedSlots.count { it.isNotBlank() }

              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        kelas.nama,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        if (filledCount > 1) "$filledCount nomor penerima"
                        else if (filledCount == 1) "1 nomor penerima"
                        else "Belum ada nomor",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (filledCount > 0) ext.goldText else MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    GhostButton(
                      text = "Tambah",
                      onClick = {
                        extraPhoneSlots = extraPhoneSlots + (kelas.id to (extra + 1))
                      },
                      leadingIcon = Icons.Filled.Add,
                      testTag = "wa_add_ins_phone_${kelas.id}",
                    )
                  }

                  rowValues.forEachIndexed { idx, phoneValue ->
                    val labelName = insNames.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: "Instruktur ${idx + 1}"
                    val invalidPhone = phoneValue.isNotBlank() && !CourseHelpers.isValidPhoneDigits(phoneValue)
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      OutlinedTextField(
                        value = phoneValue,
                        onValueChange = { phone ->
                          val updated = rowValues.toMutableList()
                          updated[idx] = phone.replace(",", "")
                          onUpdateConfig { it.copy(ins = it.ins + (kelas.id to updated.joinToString(","))) }
                        },
                        label = { Text(labelName) },
                        placeholder = { Text("08xxxxxxxxxx") },
                        isError = invalidPhone,
                        supportingText =
                          if (invalidPhone) {
                            { Text("Minimal 8 digit angka") }
                          } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier =
                          Modifier.weight(1f)
                            .testTag(if (idx == 0) "wa_ins_phone_${kelas.id}" else "wa_ins_phone_${kelas.id}_$idx"),
                        shape = PremiumFieldShape,
                        colors = premiumFieldColors(),
                      )
                      if (totalRows > 1) {
                        IconButton(
                          onClick = {
                            val updated = rowValues.filterIndexed { i, _ -> i != idx }
                            onUpdateConfig { it.copy(ins = it.ins + (kelas.id to updated.joinToString(","))) }
                            if (extra > 0) {
                              extraPhoneSlots = extraPhoneSlots + (kelas.id to (extra - 1))
                            }
                          },
                          modifier =
                            Modifier.minimumInteractiveComponentSize()
                              .testTag("wa_remove_ins_phone_${kelas.id}_$idx"),
                        ) {
                          Icon(
                            Icons.Filled.Close,
                            contentDescription = "Hapus nomor $labelName",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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

    // Step 3: Isi pesan
    item {
      PremiumCard(modifier = Modifier.fillMaxWidth()) {
        StepHeader(step = 3, title = "Isi pesan")
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
          value = cfg.pSiswa,
          onValueChange = { v -> onUpdateConfig { it.copy(pSiswa = v) } },
          label = { Text("Pesan untuk siswa") },
          minLines = 3,
          maxLines = 6,
          modifier = Modifier.fillMaxWidth().testTag("wa_msg_siswa"),
          shape = PremiumFieldShape,
          colors = premiumFieldColors(),
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
          value = cfg.pIns,
          onValueChange = { v -> onUpdateConfig { it.copy(pIns = v) } },
          label = { Text("Pesan untuk instruktur") },
          minLines = 3,
          maxLines = 6,
          modifier = Modifier.fillMaxWidth().testTag("wa_msg_ins"),
          shape = PremiumFieldShape,
          colors = premiumFieldColors(),
        )
        Spacer(Modifier.height(8.dp))
        Text(
          "Terisi otomatis: {nama} {kelas} {tanggal} {jam} {topik} {ruang} {instruktur}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Step 4: Tagihan dan lunas
    item {
      PremiumCard(modifier = Modifier.fillMaxWidth()) {
        StepHeader(step = 4, title = "Tagihan dan lunas")
        Spacer(Modifier.height(10.dp))

        if (cfg.pTagih == null) {
          Text(
            "Jalankan ulang file supabase-wa.sql untuk mengaktifkan bagian ini.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          WaSwitchRow(
            title = "Pengingat tagihan",
            subtitle = "Hanya untuk siswa yang belum lunas",
            checked = cfg.tagAktif == true,
            onCheckedChange = { on -> onUpdateConfig { it.copy(tagAktif = on) } },
            testTag = "wa_tag_aktif_switch",
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outline)
          WaSwitchRow(
            title = "Ucapan lunas",
            subtitle = "Dikirim satu kali per semester",
            checked = cfg.lunasAktif == true,
            onCheckedChange = { on -> onUpdateConfig { it.copy(lunasAktif = on) } },
            testTag = "wa_lunas_aktif_switch",
          )

          Spacer(Modifier.height(10.dp))
          SelectDropdown(
            label = "Ulangi pengingat tagihan",
            selectedKey = (cfg.tagHari ?: 7).toString(),
            options =
              listOf(
                "3" to "Tiap 3 hari",
                "7" to "Tiap minggu",
                "14" to "Tiap 2 minggu",
                "30" to "Tiap bulan",
              ),
            onSelect = { days ->
              onUpdateConfig { it.copy(tagHari = days.toIntOrNull() ?: 7) }
            },
            modifier = Modifier.fillMaxWidth(),
            testTag = "wa_tag_hari_dropdown",
          )
          Spacer(Modifier.height(6.dp))
          Text(
            "Dikirim antara jam kirim dan pukul 20.00. Berhenti sendiri setelah lunas.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Spacer(Modifier.height(10.dp))
          OutlinedTextField(
            value = cfg.pTagih,
            onValueChange = { v -> onUpdateConfig { it.copy(pTagih = v) } },
            label = { Text("Pesan pengingat tagihan") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth().testTag("wa_msg_tagih"),
            shape = PremiumFieldShape,
            colors = premiumFieldColors(),
          )
          Spacer(Modifier.height(10.dp))
          OutlinedTextField(
            value = cfg.pLunas.orEmpty(),
            onValueChange = { v -> onUpdateConfig { it.copy(pLunas = v) } },
            label = { Text("Pesan ucapan lunas") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth().testTag("wa_msg_lunas"),
            shape = PremiumFieldShape,
            colors = premiumFieldColors(),
          )
          Spacer(Modifier.height(8.dp))
          Text(
            "Terisi otomatis: {nama} {kelas} {semester} {total} {dibayar} {sisa}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // Step 5: Notifikasi siswa baru
    item {
      PremiumCard(modifier = Modifier.fillMaxWidth()) {
        StepHeader(step = 5, title = "Notifikasi siswa baru")
        Spacer(Modifier.height(10.dp))

        WaSwitchRow(
          title = "Kirim otomatis saat siswa daftar",
          subtitle = "Kirim username (no. WA), PIN, & link aplikasi",
          checked = waState.welcomeSettings.autoSendOnRegister,
          onCheckedChange = { on ->
            onUpdateWelcomeSettings { it.copy(autoSendOnRegister = on) }
          },
          testTag = "wa_welcome_auto_switch",
        )

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
          value = waState.welcomeSettings.appDownloadLink,
          onValueChange = { v ->
            onUpdateWelcomeSettings { it.copy(appDownloadLink = v) }
          },
          label = { Text("Link download aplikasi") },
          placeholder = { Text("https://...") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("wa_app_download_link_input"),
          shape = PremiumFieldShape,
          colors = premiumFieldColors(),
        )

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
          value = waState.welcomeSettings.messageTemplate,
          onValueChange = { v ->
            onUpdateWelcomeSettings { it.copy(messageTemplate = v) }
          },
          label = { Text("Isi pesan pendaftaran") },
          minLines = 4,
          maxLines = 8,
          modifier = Modifier.fillMaxWidth().testTag("wa_welcome_template_input"),
          shape = PremiumFieldShape,
          colors = premiumFieldColors(),
        )
        Spacer(Modifier.height(8.dp))
        Text(
          "Terisi otomatis: {nama} {kelas} {username} {pin} {link}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Action Buttons
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GoldButton(
          text = if (waState.isSaving) "Menyimpan…" else "Simpan pengaturan",
          onClick = onSave,
          enabled = !waState.isSaving,
          modifier = Modifier.fillMaxWidth(),
          testTag = "wa_save_button",
        )
        GhostButton(
          text = if (waState.isSendingNow) "Mengirim…" else "Kirim jadwal hari ini sekarang",
          onClick = onSendScheduleNow,
          enabled = !waState.isSendingNow,
          modifier = Modifier.fillMaxWidth(),
          testTag = "wa_send_now_button",
        )
        TwoStepBillingSendButton(
          enabled = !waState.isSendingBilling,
          isSending = waState.isSendingBilling,
          canSendBilling = cfg.tagAktif == true || cfg.lunasAktif == true,
          onWarnDisabled = onBillingWarnMissingToggle,
          onConfirmSend = onSendBillingNow,
        )
      }
    }

    // Riwayat kirim
    item {
      PremiumCard(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Riwayat kirim", style = MaterialTheme.typography.titleLarge)
          GhostButton(
            text = "Muat ulang",
            onClick = onReloadLog,
            enabled = !waState.isLoading,
            testTag = "wa_reload_log_button",
          )
        }
        Spacer(Modifier.height(10.dp))

        if (waState.log.isEmpty()) {
          EmptyStateBox(
            icon = Icons.Filled.Chat,
            title = "Belum ada pesan terkirim",
            subtitle = "Riwayat pengingat jadwal, tagihan, dan pesan tes akan tampil di sini.",
          )
        } else {
          waState.log.forEachIndexed { idx, entry ->
            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  entry.nama.ifBlank { "–" },
                  style = MaterialTheme.typography.titleSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                val timeFormatted = formatLogTimestamp(entry.waktu)
                val ketPart =
                  if (entry.ok == false && !entry.ket.isNullOrBlank()) " · ${entry.ket}" else ""
                Text(
                  "${entry.peran} · $timeFormatted$ketPart",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              val (label, tone) =
                when (entry.ok) {
                  true -> "Terkirim" to TagTone.OK
                  false -> "Gagal" to TagTone.BAD
                  null -> "Diproses" to TagTone.WARN
                }
              StatusTag(text = label, tone = tone)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StepHeader(step: Int, title: String) {
  val ext = LocalExtendedColors.current
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier =
        Modifier.size(28.dp)
          .clip(CircleShape)
          .background(Brush.linearGradient(listOf(Color(0xFFF2D98C), ext.goldAccent))),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        step.toString(),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.ExtraBold,
        color = Color(0xFF1B1407),
      )
    }
    Text(title, style = MaterialTheme.typography.titleLarge)
  }
}

@Composable
private fun WaSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  val ext = LocalExtendedColors.current
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .defaultMinSize(minHeight = 52.dp)
        .clickable { onCheckedChange(!checked) }
        .padding(vertical = 6.dp)
        .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.titleSmall)
      Text(
        subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = Color.White,
          checkedTrackColor = ext.goldAccent,
        ),
    )
  }
}

@Composable
private fun TwoStepBillingSendButton(
  enabled: Boolean,
  isSending: Boolean,
  canSendBilling: Boolean,
  onWarnDisabled: () -> Unit,
  onConfirmSend: () -> Unit,
) {
  val ext = LocalExtendedColors.current
  var armed by remember { mutableStateOf(false) }
  val borderColor by animateColorAsState(
    targetValue = if (armed) ext.goldAccent else MaterialTheme.colorScheme.outline,
    label = "bill_send_border",
  )
  val bgColor by animateColorAsState(
    targetValue = if (armed) ext.goldSoft else Color.Transparent,
    label = "bill_send_bg",
  )

  Button(
    onClick = {
      if (!canSendBilling) {
        armed = false
        onWarnDisabled()
        return@Button
      }
      if (armed) {
        armed = false
        onConfirmSend()
      } else {
        armed = true
      }
    },
    enabled = enabled,
    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp).testTag("wa_send_billing_button"),
    shape = RoundedCornerShape(14.dp),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = bgColor,
        contentColor = if (armed) ext.goldText else MaterialTheme.colorScheme.onSurface,
      ),
    border = BorderStroke(1.dp, borderColor),
    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
  ) {
    Text(
      text =
        when {
          isSending -> "Mengirim…"
          armed -> "Ketuk lagi untuk mengirim"
          else -> "Kirim tagihan sekarang"
        },
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
    )
  }
}

private fun formatLogTimestamp(iso: String): String {
  if (iso.isBlank()) return "–"
  val patterns = listOf("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", "yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd'T'HH:mm:ss")
  val idLocale = Locale.forLanguageTag("id-ID")
  val outFmt = SimpleDateFormat("d MMM, HH:mm", idLocale)
  for (pattern in patterns) {
    val parsed =
      runCatching {
        SimpleDateFormat(pattern, Locale.US).apply {
          if (!pattern.endsWith("XXX")) timeZone = TimeZone.getTimeZone("UTC")
        }.parse(iso)
      }.getOrNull()
    if (parsed != null) return outFmt.format(parsed)
  }
  return iso.take(16).replace('T', ' ')
}
