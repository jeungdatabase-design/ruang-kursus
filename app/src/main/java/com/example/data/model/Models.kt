package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Semester(
  val id: String = "",
  val nama: String = "",
  val mulai: String = "",
  val selesai: String = "",
)

@JsonClass(generateAdapter = true)
data class Kelas(
  val id: String = "",
  val nama: String = "",
  val ins: String = "",
  val hari: String = "Senin",
  val jam: String = "09:00",
  val biaya: Long = 1_500_000L,
  val kuota: Int = 10,
  val aktif: Boolean? = null,
  val laptop: Int = 0,
  val mode: String = "sesi",
  val durasi: Int = 90,
) {
  val isAktif: Boolean get() = aktif != false
}

@JsonClass(generateAdapter = true)
data class Siswa(
  val id: String = "",
  val nama: String = "",
  val hp: String = "",
  val kelas: String = "",
  val diskon: Long = 0L,
  val pin: String = "",
  val tgl: String = "",
)

@JsonClass(generateAdapter = true)
data class Pembayaran(
  val id: String = "",
  val siswa: String = "",
  val sem: String = "",
  val jumlah: Long = 0L,
  val tgl: String = "",
  val ket: String = "",
)

@JsonClass(generateAdapter = true)
data class Absensi(
  val d: String = "",
  val k: String = "",
  val sem: String = "",
  val p: List<String> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class Modul(
  val id: String = "",
  val k: String = "",
  val tipe: String = "teks",
  val judul: String = "",
  val isi: String = "",
  val link: String = "",
  val file: String = "",
  val fname: String = "",
  val tgl: String = "",
)

@JsonClass(generateAdapter = true)
data class Jadwal(
  val id: String = "",
  val k: String = "",
  val sem: String = "",
  val tgl: String = "",
  val jam: String = "09:00",
  val topik: String = "",
  val ruang: String = "",
  val mod: String = "",
  val st: String = "jadwal",
)

@JsonClass(generateAdapter = true)
data class Rekening(
  val id: String = "",
  val bank: String = "",
  val no: String = "",
  val nama: String = "",
)

@JsonClass(generateAdapter = true)
data class Konfirmasi(
  val id: String = "",
  val siswa: String = "",
  val sem: String = "",
  val jumlah: Long = 0L,
  val tgl: String = "",
  val rek: String = "",
  val pengirim: String = "",
  val ket: String = "",
  val bukti: String = "",
  val st: String = "menunggu",
  val alasan: String = "",
)

data class CourseState(
  val sem: List<Semester> = emptyList(),
  val cur: String = "",
  val k: List<Kelas> = emptyList(),
  val s: List<Siswa> = emptyList(),
  val p: List<Pembayaran> = emptyList(),
  val a: List<Absensi> = emptyList(),
  val m: List<Modul> = emptyList(),
  val j: List<Jadwal> = emptyList(),
  val rek: List<Rekening> = emptyList(),
  val kf: List<Konfirmasi> = emptyList(),
  val done: Map<String, List<String>> = emptyMap(),
  val role: String = "admin",
  val me: String = "",
  val auth: Boolean = false,
)

enum class ThemeMode(val key: String) {
  SYSTEM("system"),
  LIGHT("light"),
  DARK("dark");

  companion object {
    fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
  }
}

enum class PaymentFilter(val key: String, val label: String) {
  ALL("all", "Semua"),
  BELUM("belum", "Belum bayar"),
  CICIL("cicil", "Mencicil"),
  LUNAS("lunas", "Lunas"),
}

enum class ModuleType(val key: String, val label: String) {
  TEKS("teks", "Teks"),
  HTML("html", "HTML"),
  PDF("pdf", "PDF"),
  VIDEO("video", "Video");

  companion object {
    fun fromKey(key: String?): ModuleType = entries.firstOrNull { it.key == key } ?: TEKS
  }
}

enum class LaptopMode(val key: String, val label: String, val description: String) {
  SESI("sesi", "Sesi bergantian di hari yang sama", "Sesi bergantian di hari yang sama"),
  GILIR("gilir", "Kelompok bergantian hadir tiap pertemuan", "Kelompok bergantian hadir tiap pertemuan"),
  BAGI("bagi", "Satu laptop dipakai bersama", "Satu laptop dipakai bersama");

  companion object {
    fun fromKey(key: String?): LaptopMode = entries.firstOrNull { it.key == key } ?: SESI
  }
}

data class LaptopPlan(
  val kelas: Kelas,
  val students: List<Siswa>,
  val laptopCount: Int,
  val studentCount: Int,
  val mode: String,
  val durationMinutes: Int,
  val groupCount: Int,
) {
  fun groupOf(index: Int): Int = if (laptopCount <= 0) 0 else index / laptopCount
}

data class RowPayload(
  val kind: String,
  val id: String,
  val pos: Int,
  val dataJson: String,
)

@JsonClass(generateAdapter = true)
data class WaConfig(
  val aktif: Boolean = false,
  val token: String = "",
  val jam: String = "07:00",
  val zona: String = "Asia/Jakarta",
  val keSiswa: Boolean = true,
  val keIns: Boolean = true,
  val ins: Map<String, String> = emptyMap(),
  val pSiswa: String = "",
  val pIns: String = "",
  val tagAktif: Boolean? = null,
  val lunasAktif: Boolean? = null,
  val tagHari: Int? = null,
  val pTagih: String? = null,
  val pLunas: String? = null,
  val welcomeAuto: Boolean? = null,
  val appLink: String? = null,
  val pDaftar: String? = null,
  val adaToken: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class WaLogEntry(
  val nama: String = "",
  val peran: String = "",
  val waktu: String = "",
  val ok: Boolean? = null,
  val ket: String? = null,
)

data class WelcomeWaSettings(
  val autoSendOnRegister: Boolean = true,
  val appDownloadLink: String = "",
  val messageTemplate: String = DEFAULT_WELCOME_TEMPLATE,
) {
  companion object {
    const val DEFAULT_WELCOME_TEMPLATE =
      "Halo {nama}, Anda telah terdaftar di Ruang Kursus ({kelas}).\n\n" +
        "Silakan unduh aplikasi di:\n{link}\n\n" +
        "Informasi Login Siswa:\n• Username: {username}\n• PIN: {pin}"
  }
}

data class WaUiState(
  val config: WaConfig? = null,
  val log: List<WaLogEntry> = emptyList(),
  val welcomeSettings: WelcomeWaSettings = WelcomeWaSettings(),
  val hasLocalFonnteToken: Boolean = false,
  val isLoading: Boolean = false,
  val isSaving: Boolean = false,
  val isPendingSync: Boolean = false,
  val isSendingTest: Boolean = false,
  val isSendingNow: Boolean = false,
  val isSendingBilling: Boolean = false,
  val isSendingWelcome: Boolean = false,
  val error: String? = null,
)

