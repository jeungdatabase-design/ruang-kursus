package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Absensi
import com.example.data.model.CourseState
import com.example.data.model.Jadwal
import com.example.data.model.Kelas
import com.example.data.model.Konfirmasi
import com.example.data.model.Modul
import com.example.data.model.PaymentFilter
import com.example.data.model.Pembayaran
import com.example.data.model.Rekening
import com.example.data.model.Semester
import com.example.data.model.Siswa
import com.example.data.model.ThemeMode
import com.example.data.model.WaConfig
import com.example.data.model.WaUiState
import com.example.data.model.WelcomeWaSettings
import com.example.data.repository.CourseRepository
import com.example.data.repository.SyncStatus
import com.example.util.CourseHelpers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

enum class AdminTab(val key: String, val label: String) {
  DASH("dash", "Beranda"),
  SISWA("siswa", "Siswa"),
  JADWAL("jadwal", "Jadwal"),
  BAYAR("bayar", "Bayar"),
  LAINNYA("lainnya", "Lainnya"),
}

enum class StudentTab(val key: String, val label: String) {
  BELAJAR("belajar", "Belajar"),
  JADWAL("sjadwal", "Jadwal"),
  TAGIHAN("tagihan", "Tagihan"),
}

sealed class AdminDestination {
  data class Tab(val tab: AdminTab) : AdminDestination()
  data object Kelas : AdminDestination()
  data object Modul : AdminDestination()
  data object Absensi : AdminDestination()
  data object WaNotif : AdminDestination()
}

data class LoginUiState(
  val role: String = "admin",
  val username: String = "",
  val password: String = "",
  val isLoading: Boolean = false,
  val error: String? = null,
)

class RuangKursusViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = CourseRepository.getInstance(application)

  val courseState: StateFlow<CourseState> = repository.state
  val syncStatus: StateFlow<SyncStatus> = repository.syncStatus
  val themeMode: StateFlow<ThemeMode> = repository.themeMode
  val isBootstrapping: StateFlow<Boolean> = repository.isBootstrapping
  val waState: StateFlow<WaUiState> = repository.waState
  val openWhatsAppFlow: SharedFlow<String> = repository.openWhatsAppFlow
  val activeInstructor: StateFlow<String> = repository.activeInstructor

  private val _loginUiState = MutableStateFlow(LoginUiState())
  val loginUiState: StateFlow<LoginUiState> = _loginUiState.asStateFlow()

  private val _adminDestination = MutableStateFlow<AdminDestination>(AdminDestination.Tab(AdminTab.DASH))
  val adminDestination: StateFlow<AdminDestination> = _adminDestination.asStateFlow()

  private var previousAdminDest: AdminDestination = AdminDestination.Tab(AdminTab.LAINNYA)

  private val _waTestPhone = MutableStateFlow("")
  val waTestPhone: StateFlow<String> = _waTestPhone.asStateFlow()

  private val _studentTab = MutableStateFlow(StudentTab.BELAJAR)
  val studentTab: StateFlow<StudentTab> = _studentTab.asStateFlow()

  // Filter / view selections
  private val _studentQuery = MutableStateFlow("")
  val studentQuery: StateFlow<String> = _studentQuery.asStateFlow()

  private val _studentClassFilter = MutableStateFlow("")
  val studentClassFilter: StateFlow<String> = _studentClassFilter.asStateFlow()

  private val _absenClassId = MutableStateFlow("")
  val absenClassId: StateFlow<String> = _absenClassId.asStateFlow()

  private val _absenDate = MutableStateFlow(CourseHelpers.todayIso())
  val absenDate: StateFlow<String> = _absenDate.asStateFlow()

  private val _modulClassId = MutableStateFlow("")
  val modulClassId: StateFlow<String> = _modulClassId.asStateFlow()

  private val _jadwalClassId = MutableStateFlow("")
  val jadwalClassId: StateFlow<String> = _jadwalClassId.asStateFlow()

  private val _paymentFilter = MutableStateFlow(PaymentFilter.ALL)
  val paymentFilter: StateFlow<PaymentFilter> = _paymentFilter.asStateFlow()

  private val _paymentSearchQuery = MutableStateFlow("")
  val paymentSearchQuery: StateFlow<String> = _paymentSearchQuery.asStateFlow()

  private val _seenNotificationIds = MutableStateFlow<Set<String>>(emptySet())
  val seenNotificationIds: StateFlow<Set<String>> = _seenNotificationIds.asStateFlow()

  private val _toastFlow = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val toastFlow: SharedFlow<String> = _toastFlow.asSharedFlow()

  init {
    viewModelScope.launch {
      repository.sessionExpiredMessage.collect { msg ->
        _loginUiState.value = _loginUiState.value.copy(error = msg, isLoading = false)
      }
    }
    viewModelScope.launch {
      repository.toastMessage.collect { msg -> _toastFlow.tryEmit(msg) }
    }
  }

  fun showToast(message: String) {
    _toastFlow.tryEmit(message)
  }

  fun toggleTheme(currentlyDark: Boolean) {
    viewModelScope.launch {
      repository.setThemeMode(if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK)
    }
  }

  fun setActiveInstructor(name: String) {
    viewModelScope.launch {
      repository.setActiveInstructor(name)
      _toastFlow.tryEmit(
        if (name.isBlank()) "Menampilkan semua instruktur"
        else "Mode tampilan: $name"
      )
    }
  }

  // Login actions
  fun setLoginRole(role: String) {
    _loginUiState.value = _loginUiState.value.copy(role = role, error = null)
  }

  fun setLoginUsername(value: String) {
    _loginUiState.value = _loginUiState.value.copy(username = value, error = null)
  }

  fun setLoginPassword(value: String) {
    _loginUiState.value = _loginUiState.value.copy(password = value, error = null)
  }

  fun submitLogin() {
    val cur = _loginUiState.value
    if (cur.isLoading) return
    val u = cur.username.trim()
    val p = cur.password
    if (u.isEmpty() || p.isEmpty()) {
      _loginUiState.value = cur.copy(error = "Lengkapi data masuk")
      return
    }
    _loginUiState.value = cur.copy(isLoading = true, error = null)
    viewModelScope.launch {
      val result = repository.login(cur.role, u, p)
      result.fold(
        onSuccess = {
          _loginUiState.value = LoginUiState(role = cur.role)
          _adminDestination.value = AdminDestination.Tab(AdminTab.DASH)
          _studentTab.value = StudentTab.BELAJAR
          _toastFlow.tryEmit("Selamat datang")
        },
        onFailure = { err ->
          val msg =
            if (err is IllegalArgumentException) err.message ?: "Data masuk salah"
            else "Tidak bisa terhubung ke server: ${err.message ?: "Error"}"
          _loginUiState.value = _loginUiState.value.copy(isLoading = false, error = msg)
        },
      )
    }
  }

  fun markNotificationRead(id: String) {
    _seenNotificationIds.value = _seenNotificationIds.value + id
  }

  fun markAllNotificationsRead(ids: Collection<String>) {
    _seenNotificationIds.value = _seenNotificationIds.value + ids
  }

  fun logout() {
    _seenNotificationIds.value = emptySet()
    viewModelScope.launch {
      repository.logout()
    }
  }

  fun syncNow() {
    viewModelScope.launch {
      repository.syncNow(silent = false)
    }
  }

  fun setForegroundActive(active: Boolean) {
    repository.setForegroundActive(active)
  }

  // Navigation
  fun navigateAdminTab(tab: AdminTab) {
    previousAdminDest = _adminDestination.value
    _adminDestination.value = AdminDestination.Tab(tab)
  }

  fun openKelas() {
    previousAdminDest = _adminDestination.value
    _adminDestination.value = AdminDestination.Kelas
  }

  fun openAttendance(classId: String? = null) {
    val targetClass =
      classId?.takeIf { it.isNotBlank() }
        ?: _absenClassId.value.takeIf { id -> courseState.value.k.any { it.id == id } }
        ?: courseState.value.k.firstOrNull()?.id.orEmpty()
    _absenClassId.value = targetClass
    previousAdminDest = _adminDestination.value
    _adminDestination.value = AdminDestination.Absensi
  }

  fun openModulesForClass(classId: String? = null) {
    if (!classId.isNullOrBlank()) {
      _modulClassId.value = classId
    }
    previousAdminDest = _adminDestination.value
    _adminDestination.value = AdminDestination.Modul
  }

  fun openScheduleForClass(classId: String) {
    _jadwalClassId.value = classId
    previousAdminDest = _adminDestination.value
    _adminDestination.value = AdminDestination.Tab(AdminTab.JADWAL)
  }

  fun openWaNotif() {
    previousAdminDest = _adminDestination.value
    _adminDestination.value = AdminDestination.WaNotif
    loadWa(silent = _waStateHasCachedConfig())
  }

  private fun _waStateHasCachedConfig(): Boolean = waState.value.config != null

  fun navigateBackFromAttendance() {
    val back =
      when (previousAdminDest) {
        is AdminDestination.Kelas -> AdminDestination.Kelas
        is AdminDestination.Tab -> previousAdminDest
        else -> AdminDestination.Tab(AdminTab.LAINNYA)
      }
    _adminDestination.value = back
  }

  fun navigateBackFromSecondary() {
    val cur = _adminDestination.value
    val back =
      if (previousAdminDest != cur && previousAdminDest !is AdminDestination.Absensi && previousAdminDest !is AdminDestination.WaNotif) {
        previousAdminDest
      } else {
        AdminDestination.Tab(AdminTab.LAINNYA)
      }
    _adminDestination.value = back
  }

  fun selectStudentTab(tab: StudentTab) {
    _studentTab.value = tab
  }

  // Filter setters
  fun setStudentQuery(query: String) {
    _studentQuery.value = query
  }

  fun setStudentClassFilter(classId: String) {
    _studentClassFilter.value = classId
  }

  fun setAbsenClassId(classId: String) {
    _absenClassId.value = classId
  }

  fun setAbsenDate(dateIso: String) {
    _absenDate.value = dateIso
  }

  fun setModulClassId(classId: String) {
    _modulClassId.value = classId
  }

  fun setJadwalClassId(classId: String) {
    _jadwalClassId.value = classId
  }

  fun setPaymentFilter(filter: PaymentFilter) {
    _paymentFilter.value = filter
  }

  fun setPaymentSearchQuery(query: String) {
    _paymentSearchQuery.value = query
  }

  // Admin CRUD Operations
  fun saveStudent(
    existingId: String?,
    nama: String,
    hp: String,
    kelas: String,
    diskon: Long,
    pin: String,
    sendWelcomeWa: Boolean = false,
  ) {
    repository.mutateAdminState { st ->
      val updatedList =
        if (existingId != null) {
          st.s.map {
            if (it.id == existingId) it.copy(nama = nama, hp = hp, kelas = kelas, diskon = diskon, pin = pin)
            else it
          }
        } else {
          st.s +
            Siswa(
              id = CourseHelpers.uid(),
              nama = nama,
              hp = hp,
              kelas = kelas,
              diskon = diskon,
              pin = pin,
              tgl = CourseHelpers.todayIso(),
            )
        }
      st.copy(s = updatedList)
    }
    if (sendWelcomeWa) {
      val className = CourseHelpers.findKelas(courseState.value, kelas)?.nama.orEmpty()
      _toastFlow.tryEmit("Siswa disimpan, menyiapkan pesan WA…")
      viewModelScope.launch {
        repository.sendWelcomeWaForStudent(nama, hp, pin, className)
      }
    } else {
      _toastFlow.tryEmit("Siswa disimpan")
    }
  }

  fun sendStudentWelcomeWa(nama: String, hp: String, pin: String, classId: String) {
    val className = CourseHelpers.findKelas(courseState.value, classId)?.nama.orEmpty()
    viewModelScope.launch {
      repository.sendWelcomeWaForStudent(nama, hp, pin, className)
    }
  }

  fun deleteStudent(id: String) {
    repository.mutateAdminState { st -> CourseHelpers.deleteStudentCleanup(st, id) }
    _toastFlow.tryEmit("Siswa dihapus")
  }

  fun saveKelas(
    existingId: String?,
    nama: String,
    ins: String,
    hari: String,
    jam: String,
    biaya: Long,
    kuota: Int,
    laptop: Int,
    mode: String,
    durasi: Int,
  ) {
    repository.mutateAdminState { st ->
      val updatedList =
        if (existingId != null) {
          st.k.map {
            if (it.id == existingId) {
              it.copy(
                nama = nama,
                ins = ins,
                hari = hari,
                jam = jam,
                biaya = biaya,
                kuota = kuota,
                laptop = laptop,
                mode = mode,
                durasi = durasi,
              )
            } else it
          }
        } else {
          st.k +
            Kelas(
              id = CourseHelpers.uid(),
              nama = nama,
              ins = ins,
              hari = hari,
              jam = jam,
              biaya = biaya,
              kuota = kuota,
              laptop = laptop,
              mode = mode,
              durasi = durasi,
            )
        }
      st.copy(k = updatedList)
    }
    _toastFlow.tryEmit("Kelas disimpan")
  }

  fun updateLaptopSettings(classId: String, laptop: Int, mode: String, durasi: Int) {
    repository.mutateAdminState { st ->
      st.copy(
        k =
          st.k.map {
            if (it.id == classId) it.copy(laptop = laptop, mode = mode, durasi = durasi) else it
          }
      )
    }
    _toastFlow.tryEmit(
      if (laptop > 0) "Pembagian giliran diperbarui" else "Pembatasan laptop dimatikan"
    )
  }

  fun toggleKelasActive(classId: String) {
    var nowActive = true
    repository.mutateAdminState { st ->
      st.copy(
        k =
          st.k.map {
            if (it.id == classId) {
              nowActive = it.aktif == false
              it.copy(aktif = nowActive)
            } else it
          }
      )
    }
    _toastFlow.tryEmit(
      if (nowActive) "Kelas diaktifkan" else "Kelas dinonaktifkan, siswa tidak melihat modulnya"
    )
  }

  fun deleteKelas(classId: String) {
    repository.mutateAdminState { st -> CourseHelpers.deleteClassCleanup(st, classId) }
    repository.cleanWaForDeletedClass(classId)
    _toastFlow.tryEmit("Kelas dan data terkait dihapus")
  }

  fun savePembayaran(existingId: String?, siswaId: String, jumlah: Long, tgl: String, ket: String) {
    repository.mutateAdminState { st ->
      val updatedList =
        if (existingId != null) {
          st.p.map {
            if (it.id == existingId) it.copy(siswa = siswaId, jumlah = jumlah, tgl = tgl, ket = ket)
            else it
          }
        } else {
          st.p +
            Pembayaran(
              id = CourseHelpers.uid(),
              siswa = siswaId,
              sem = st.cur,
              jumlah = jumlah,
              tgl = tgl,
              ket = ket,
            )
        }
      st.copy(p = updatedList)
    }
    _toastFlow.tryEmit("Pembayaran dicatat")
  }

  fun deletePembayaran(id: String) {
    repository.mutateAdminState { st -> st.copy(p = st.p.filterNot { it.id == id }) }
    _toastFlow.tryEmit("Pembayaran dihapus")
  }

  fun saveModul(
    existingId: String?,
    classId: String,
    tipe: String,
    judul: String,
    isi: String,
    link: String,
    file: String,
    fname: String,
  ) {
    val cleanFile = if (tipe == "pdf") file else ""
    val cleanFname = if (tipe == "pdf") fname else ""
    repository.mutateAdminState { st ->
      val updatedList =
        if (existingId != null) {
          st.m.map {
            if (it.id == existingId) {
              it.copy(
                k = classId,
                tipe = tipe,
                judul = judul,
                isi = isi,
                link = link,
                file = cleanFile,
                fname = cleanFname,
              )
            } else it
          }
        } else {
          st.m +
            Modul(
              id = CourseHelpers.uid(),
              k = classId,
              tipe = tipe,
              judul = judul,
              isi = isi,
              link = link,
              file = cleanFile,
              fname = cleanFname,
              tgl = CourseHelpers.todayIso(),
            )
        }
      st.copy(m = updatedList)
    }
    _modulClassId.value = classId
    _toastFlow.tryEmit(if (existingId != null) "Modul diperbarui" else "Modul diberikan ke kelas")
  }

  fun deleteModul(moduleId: String) {
    repository.mutateAdminState { st -> st.copy(m = st.m.filterNot { it.id == moduleId }) }
    _toastFlow.tryEmit("Modul dihapus")
  }

  fun moveModul(moduleId: String, delta: Int) {
    repository.mutateAdminState { st ->
      val target = st.m.firstOrNull { it.id == moduleId } ?: return@mutateAdminState st
      val classMods = st.m.filter { it.k == target.k }
      val posInClass = classMods.indexOfFirst { it.id == moduleId }
      val swapWith = classMods.getOrNull(posInClass + delta) ?: return@mutateAdminState st
      val idxA = st.m.indexOfFirst { it.id == target.id }
      val idxB = st.m.indexOfFirst { it.id == swapWith.id }
      if (idxA < 0 || idxB < 0) return@mutateAdminState st
      val mutable = st.m.toMutableList()
      val tmp = mutable[idxA]
      mutable[idxA] = mutable[idxB]
      mutable[idxB] = tmp
      st.copy(m = mutable)
    }
  }

  fun toggleAttendance(studentId: String, checked: Boolean, allowOverride: Boolean = false) {
    val st = courseState.value
    val classId = _absenClassId.value.ifBlank { st.k.firstOrNull()?.id.orEmpty() }
    val dateIso = _absenDate.value
    val scheduledMod = CourseHelpers.moduleOnDate(st, classId, dateIso)
    val hasStudied = scheduledMod == null || CourseHelpers.isModuleDone(st, studentId, scheduledMod.id)
    if (checked && !hasStudied && !allowOverride) {
      _toastFlow.tryEmit("Siswa belum menyelesaikan modul praktik. Konfirmasi override untuk menghadirkan.")
      return
    }
    repository.mutateAdminState { state ->
      val existing =
        state.a.firstOrNull {
          it.d == dateIso && it.k == classId && CourseHelpers.belongsToActiveSemester(state, it)
        }
      val updatedList =
        if (existing == null) {
          val p = if (checked) listOf(studentId) else emptyList()
          state.a + Absensi(d = dateIso, k = classId, sem = state.cur, p = p)
        } else {
          state.a.map { a ->
            if (a === existing) {
              val np = if (checked) (a.p + studentId).distinct() else a.p.filterNot { it == studentId }
              a.copy(sem = state.cur, p = np)
            } else a
          }
        }
      state.copy(a = updatedList)
    }
    _toastFlow.tryEmit(
      when {
        !checked -> "Hadir dibatalkan"
        !hasStudied -> "Ditandai hadir (override instruktur)"
        else -> "Ditandai hadir"
      }
    )
  }

  fun saveMeeting(
    existingId: String?,
    classId: String,
    tgl: String,
    jam: String,
    topik: String,
    ruang: String,
    modId: String,
    stStatus: String,
  ) {
    repository.mutateAdminState { st ->
      val validMod = st.m.firstOrNull { it.id == modId && it.k == classId }?.id.orEmpty()
      val updatedList =
        if (existingId != null) {
          st.j.map {
            if (it.id == existingId) {
              it.copy(k = classId, tgl = tgl, jam = jam, topik = topik, ruang = ruang, mod = validMod, st = stStatus)
            } else it
          }
        } else {
          st.j +
            Jadwal(
              id = CourseHelpers.uid(),
              k = classId,
              sem = st.cur,
              tgl = tgl,
              jam = jam,
              topik = topik,
              ruang = ruang,
              mod = validMod,
              st = stStatus,
            )
        }
      st.copy(j = updatedList)
    }
    _jadwalClassId.value = classId
    _toastFlow.tryEmit("Jadwal disimpan")
  }

  fun deleteMeeting(meetingId: String) {
    repository.mutateAdminState { st -> st.copy(j = st.j.filterNot { it.id == meetingId }) }
    _toastFlow.tryEmit("Pertemuan dihapus")
  }

  fun autoGenerateMeetings(classId: String, count: Int, ruang: String): Boolean {
    val st = courseState.value
    val kelas = CourseHelpers.findKelas(st, classId) ?: return false
    val sem = CourseHelpers.activeSemester(st) ?: return false
    if (count !in 1..60) {
      _toastFlow.tryEmit("Jumlah pertemuan antara 1 sampai 60")
      return false
    }
    val generated = CourseHelpers.generateMeetings(kelas, sem, count).map { it.copy(ruang = ruang) }
    if (generated.isEmpty()) {
      _toastFlow.tryEmit("Tidak ada hari ${kelas.hari} di periode semester ini")
      return false
    }
    repository.mutateAdminState { state ->
      val filtered = state.j.filterNot { it.k == kelas.id && it.sem == state.cur }
      state.copy(j = filtered + generated)
    }
    _jadwalClassId.value = kelas.id
    _toastFlow.tryEmit(
      if (generated.size < count) "${generated.size} pertemuan muat sampai akhir semester"
      else "${generated.size} pertemuan dijadwalkan tiap ${kelas.hari}"
    )
    return true
  }

  fun saveRekening(existingId: String?, bank: String, no: String, nama: String) {
    repository.mutateAdminState { st ->
      val updatedList =
        if (existingId != null) {
          st.rek.map { if (it.id == existingId) it.copy(bank = bank, no = no, nama = nama) else it }
        } else {
          st.rek + Rekening(id = CourseHelpers.uid(), bank = bank, no = no, nama = nama)
        }
      st.copy(rek = updatedList)
    }
    _toastFlow.tryEmit("Rekening disimpan")
  }

  fun deleteRekening(id: String) {
    repository.mutateAdminState { st -> st.copy(rek = st.rek.filterNot { it.id == id }) }
    _toastFlow.tryEmit("Rekening dihapus")
  }

  fun acceptConfirmation(kfId: String) {
    var accepted = false
    repository.mutateAdminState { st ->
      val target = st.kf.firstOrNull { it.id == kfId } ?: return@mutateAdminState st
      if (target.st == "diterima") return@mutateAdminState st
      accepted = true
      val updatedKf = st.kf.map { if (it.id == kfId) it.copy(st = "diterima") else it }
      val newPay =
        Pembayaran(
          id = CourseHelpers.uid(),
          siswa = target.siswa,
          sem = target.sem,
          jumlah = target.jumlah,
          tgl = target.tgl,
          ket = "Transfer ${CourseHelpers.rekeningLabel(st, target.rek)}",
        )
      st.copy(kf = updatedKf, p = st.p + newPay)
    }
    if (accepted) {
      _toastFlow.tryEmit("Pembayaran diterima dan dicatat")
    } else {
      _toastFlow.tryEmit("Konfirmasi ini sudah diterima sebelumnya")
    }
  }

  fun rejectConfirmation(kfId: String, reason: String) {
    repository.mutateAdminState { st ->
      st.copy(
        kf = st.kf.map { if (it.id == kfId) it.copy(st = "ditolak", alasan = reason) else it }
      )
    }
    _toastFlow.tryEmit("Konfirmasi ditolak")
  }

  fun switchActiveSemester(semId: String) {
    repository.mutateAdminState { st -> st.copy(cur = semId) }
  }

  fun createNewSemester() {
    val st = courseState.value
    val curSem = CourseHelpers.activeSemester(st) ?: return
    val endDate = CourseHelpers.parseIsoDate(curSem.selesai) ?: return
    val startCal =
      Calendar.getInstance().apply {
        time = endDate
        add(Calendar.DAY_OF_MONTH, 1)
      }
    val endCal =
      Calendar.getInstance().apply {
        set(startCal.get(Calendar.YEAR), startCal.get(Calendar.MONTH) + 6, 0, 12, 0, 0)
      }
    val newId = CourseHelpers.uid()
    val newSem =
      Semester(
        id = newId,
        nama = "Semester baru ${startCal.get(Calendar.YEAR)}",
        mulai = CourseHelpers.formatIsoDate(startCal.time),
        selesai = CourseHelpers.formatIsoDate(endCal.time),
      )
    repository.mutateAdminState { state -> state.copy(sem = state.sem + newSem, cur = newId) }
    _toastFlow.tryEmit("Semester baru dibuat, tagihan dimulai dari nol")
  }

  fun saveSemesterSettings(
    nama: String,
    mulai: String,
    selesai: String,
    classFees: Map<String, Long>,
    newPassword: String,
    onDone: (Boolean) -> Unit,
  ) {
    if (nama.isBlank()) {
      _toastFlow.tryEmit("Nama semester wajib diisi")
      onDone(false)
      return
    }
    if (selesai <= mulai) {
      _toastFlow.tryEmit("Tanggal selesai harus setelah tanggal mulai")
      onDone(false)
      return
    }
    if (newPassword.isNotEmpty() && newPassword.length < 8) {
      _toastFlow.tryEmit("Kata sandi minimal 8 karakter")
      onDone(false)
      return
    }

    viewModelScope.launch {
      if (newPassword.isNotEmpty()) {
        val res = repository.changePassword(newPassword)
        if (res.isFailure) {
          _toastFlow.tryEmit(res.exceptionOrNull()?.message ?: "Gagal mengubah kata sandi")
          onDone(false)
          return@launch
        }
      }
      repository.mutateAdminState { st ->
        val updatedSem =
          st.sem.map {
            if (it.id == st.cur) it.copy(nama = nama, mulai = mulai, selesai = selesai) else it
          }
        val updatedKelas = st.k.map { k -> k.copy(biaya = classFees[k.id] ?: k.biaya) }
        st.copy(sem = updatedSem, k = updatedKelas)
      }
      _toastFlow.tryEmit("Semester disimpan")
      onDone(true)
    }
  }

  // Student actions
  fun markModuleDone(moduleId: String, hasNext: Boolean, onDone: () -> Unit) {
    viewModelScope.launch {
      val res = repository.markModuleDone(moduleId)
      res.onSuccess {
        _toastFlow.tryEmit(
          if (hasNext) "Modul selesai. Modul berikutnya terbuka" else "Selamat, semua modul tuntas"
        )
        onDone()
      }
    }
  }

  fun submitPaymentConfirmation(
    jumlah: Long,
    tgl: String,
    rek: String,
    pengirim: String,
    ket: String,
    bukti: String,
    onDone: (Boolean) -> Unit,
  ) {
    if (jumlah <= 0L) {
      _toastFlow.tryEmit("Isi jumlah transfer")
      onDone(false)
      return
    }
    if (pengirim.isBlank()) {
      _toastFlow.tryEmit("Isi nama pengirim")
      onDone(false)
      return
    }
    viewModelScope.launch {
      val res = repository.submitPaymentConfirmation(jumlah, tgl, rek, pengirim, ket, bukti)
      res.fold(
        onSuccess = { online ->
          _toastFlow.tryEmit(
            if (online) "Konfirmasi terkirim. Admin akan memverifikasi"
            else "Disimpan offline. Konfirmasi akan dikirim otomatis saat online"
          )
          onDone(true)
        },
        onFailure = { err ->
          _toastFlow.tryEmit(err.message ?: "Gagal mengirim konfirmasi")
          onDone(false)
        },
      )
    }
  }

  fun changeStudentPin(
    oldPin: String,
    newPin: String,
    confirmPin: String,
    onDone: (Boolean) -> Unit,
  ) {
    val err = CourseHelpers.validateStudentPinChange(oldPin, newPin, confirmPin)
    if (err != null) {
      _toastFlow.tryEmit(err)
      onDone(false)
      return
    }
    viewModelScope.launch {
      val res = repository.changeStudentPin(oldPin, newPin)
      res.fold(
        onSuccess = {
          _toastFlow.tryEmit("PIN login berhasil diperbarui")
          onDone(true)
        },
        onFailure = { ex ->
          _toastFlow.tryEmit(ex.message ?: "Gagal mengubah PIN")
          onDone(false)
        },
      )
    }
  }

  // WhatsApp Notification Actions
  fun setWaTestPhone(value: String) {
    _waTestPhone.value = value
  }

  fun loadWa(silent: Boolean = false) {
    viewModelScope.launch {
      repository.loadWa(silent = silent)
    }
  }

  fun updateWaDraft(transform: (WaConfig) -> WaConfig) {
    repository.updateWaConfigDraft(transform)
  }

  fun updateWelcomeSettings(transform: (WelcomeWaSettings) -> WelcomeWaSettings) {
    repository.updateWelcomeSettingsDraft(transform)
  }

  fun toggleWaActive(on: Boolean) {
    viewModelScope.launch {
      repository.toggleWaActive(on)
    }
  }

  fun saveWa() {
    viewModelScope.launch {
      repository.saveWa(silent = false)
    }
  }

  fun sendWaTest() {
    viewModelScope.launch {
      repository.sendWaTest(_waTestPhone.value)
    }
  }

  fun sendWaScheduleNow() {
    viewModelScope.launch {
      repository.sendWaScheduleNow()
    }
  }

  fun sendWaBillingNow() {
    viewModelScope.launch {
      repository.sendWaBillingNow()
    }
  }
}
