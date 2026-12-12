package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.data.local.AppDatabase
import com.example.data.local.CachedRowEntity
import com.example.data.local.PendingStudentActionEntity
import com.example.data.local.SessionMetadata
import com.example.data.local.SessionStore
import com.example.data.local.SyncedSnapshotEntity
import com.example.data.local.WaCacheEntity
import com.example.data.model.Absensi
import com.example.data.model.CourseState
import com.example.data.model.Jadwal
import com.example.data.model.Kelas
import com.example.data.model.Konfirmasi
import com.example.data.model.Modul
import com.example.data.model.Pembayaran
import com.example.data.model.Rekening
import com.example.data.model.RowPayload
import com.example.data.model.Semester
import com.example.data.model.Siswa
import com.example.data.model.ThemeMode
import com.example.data.model.WaConfig
import com.example.data.model.WaUiState
import com.example.data.model.WelcomeWaSettings
import com.example.data.remote.SessionExpiredException
import com.example.data.remote.SupabaseClient
import com.example.sync.BackgroundSyncScheduler
import com.example.util.CourseHelpers
import com.example.util.CourseNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Calendar
import java.util.concurrent.atomic.AtomicLong

data class SyncStatus(
  val isOnline: Boolean = true,
  val isSyncing: Boolean = false,
  val pendingCount: Int = 0,
  val lastSyncMs: Long = 0L,
  val syncError: String? = null,
)

class CourseRepository private constructor(context: Context) {
  companion object {
    private const val FOREGROUND_POLL_INTERVAL_MS = 25_000L
    private const val INIT_SEED_MARKER = "_init_"

    @Volatile private var INSTANCE: CourseRepository? = null

    fun getInstance(context: Context): CourseRepository =
      INSTANCE
        ?: synchronized(this) {
          INSTANCE ?: CourseRepository(context.applicationContext).also { INSTANCE = it }
        }
  }

  private val appContext = context.applicationContext
  private val db = AppDatabase.getInstance(appContext)
  private val dao = db.cacheDao()
  private val sessionStore = SessionStore(appContext)
  private val api = SupabaseClient()
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val syncMutex = Mutex()
  private val cacheWriteMutex = Mutex()
  private val adminStateRevision = AtomicLong(0L)
  @Volatile private var latestPersistedRevision: Long = 0L
  @Volatile private var pendingPersistJob: Job? = null
  private var debouncedSyncJob: Job? = null
  private var foregroundPollingJob: Job? = null
  @Volatile private var isForegroundActive: Boolean = false

  private val _state = MutableStateFlow(CourseState())
  val state: StateFlow<CourseState> = _state.asStateFlow()

  private val _syncStatus = MutableStateFlow(SyncStatus())
  val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

  private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
  val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

  private val _sessionExpiredMessage = MutableSharedFlow<String>(extraBufferCapacity = 1)
  val sessionExpiredMessage: SharedFlow<String> = _sessionExpiredMessage.asSharedFlow()

  private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

  private val _isBootstrapping = MutableStateFlow(true)
  val isBootstrapping: StateFlow<Boolean> = _isBootstrapping.asStateFlow()

  private val _waState = MutableStateFlow(WaUiState())
  val waState: StateFlow<WaUiState> = _waState.asStateFlow()

  private val _openWhatsAppFlow = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val openWhatsAppFlow: SharedFlow<String> = _openWhatsAppFlow.asSharedFlow()

  private val _activeInstructor = MutableStateFlow("")
  val activeInstructor: StateFlow<String> = _activeInstructor.asStateFlow()

  private var currentToken: String = ""
  @Volatile private var localFonnteToken: String = ""
  @Volatile private var lastCachedRowsMap: Map<String, RowPayload> = emptyMap()
  @Volatile private var lastSyncedSnapMap: Map<String, RowPayload> = emptyMap()
  @Volatile private var lastSerializedState: CourseState? = null

  init {
    observeConnectivity()
    scope.launch {
      val meta = sessionStore.sessionFlow.first()
      _themeMode.value = meta.themeMode
      _activeInstructor.value = meta.activeInstructor
      localFonnteToken = meta.fonnteLocalToken
      _syncStatus.value = _syncStatus.value.copy(lastSyncMs = meta.lastSyncMs)
      currentToken = meta.token
      _waState.value =
        _waState.value.copy(
          welcomeSettings = meta.welcomeSettings,
          hasLocalFonnteToken = meta.fonnteLocalToken.isNotBlank(),
        )

      if (meta.token.isNotBlank()) {
        val cached = dao.getAllCachedRows()
        if (cached.isNotEmpty()) {
          val map = LinkedHashMap<String, RowPayload>(cached.size)
          val payloads =
            cached.map {
              val payload = RowPayload(it.kind, it.rowId, it.pos, it.dataJson)
              map[it.rowKey] = payload
              payload
            }
          val snapRows = dao.getSyncedSnapshot()
          val snapMap = LinkedHashMap<String, RowPayload>(snapRows.size)
          for (s in snapRows) {
            snapMap[s.rowKey] = RowPayload(s.kind, s.rowId, s.pos, s.dataJson)
          }
          val parsed = withContext(Dispatchers.Default) { api.parseStateFromRows(payloads, meta.role, meta.uid) }
          val ensured = ensureDefaultSemesterIfAdmin(parsed)
          cacheWriteMutex.withLock {
            lastCachedRowsMap = map
            lastSyncedSnapMap = snapMap
            lastSerializedState = ensured
          }
          _state.value = ensured
          refreshPendingCount()
        }
        val pendingWaAction = dao.getPendingStudentActions().lastOrNull { it.actionType == "wa_save" }
        val waCache = dao.getWaCache()
        val queuedCfg = pendingWaAction?.let { api.waConfigFromJson(it.payloadJson) }
        val cachedCfg = waCache?.let { api.waConfigFromJson(it.cfgJson) }
        val cfg = queuedCfg ?: cachedCfg
        val log = waCache?.let { api.waLogFromJson(it.logJson) }.orEmpty()
        if (cfg != null) {
          _waState.value =
            _waState.value.copy(
              config = cfg,
              log = log,
              isPendingSync = pendingWaAction != null,
            )
        }
        BackgroundSyncScheduler.ensureScheduled(appContext)
        _isBootstrapping.value = false
        // Background sync with server
        syncNow(silent = true)
      } else {
        _isBootstrapping.value = false
      }
    }
  }

  suspend fun awaitBootstrap() {
    _isBootstrapping.first { !it }
  }

  fun hasActiveSession(): Boolean = currentToken.isNotBlank() && _state.value.auth

  fun setForegroundActive(active: Boolean) {
    isForegroundActive = active
    if (active) {
      if (currentToken.isNotBlank()) {
        BackgroundSyncScheduler.ensureScheduled(appContext)
        scope.launch {
          awaitBootstrap()
          if (isForegroundActive && currentToken.isNotBlank()) {
            syncNow(silent = true)
          }
        }
      }
      startForegroundPolling()
    } else {
      foregroundPollingJob?.cancel()
      foregroundPollingJob = null
    }
  }

  private fun startForegroundPolling() {
    if (foregroundPollingJob?.isActive == true) return
    foregroundPollingJob =
      scope.launch {
        while (isForegroundActive) {
          delay(FOREGROUND_POLL_INTERVAL_MS)
          if (!isForegroundActive) break
          if (
            currentToken.isNotBlank() &&
              _syncStatus.value.isOnline &&
              !_syncStatus.value.isSyncing &&
              computePendingAdminDiffCount() == 0 &&
              dao.getPendingStudentActions().isEmpty()
          ) {
            syncNow(silent = true)
          }
        }
      }
  }

  private fun observeConnectivity() {
    val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
    val active = cm.activeNetwork
    val caps = active?.let { cm.getNetworkCapabilities(it) }
    val onlineNow = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    _syncStatus.value = _syncStatus.value.copy(isOnline = onlineNow)

    val request =
      NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build()
    runCatching {
      cm.registerNetworkCallback(
        request,
        object : ConnectivityManager.NetworkCallback() {
          override fun onAvailable(network: Network) {
            _syncStatus.value = _syncStatus.value.copy(isOnline = true, syncError = null)
            if (currentToken.isNotBlank()) {
              scope.launch { syncNow(silent = true) }
            }
          }

          override fun onLost(network: Network) {
            val stillOnline =
              cm.activeNetwork?.let {
                cm.getNetworkCapabilities(it)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
              } ?: false
            _syncStatus.value = _syncStatus.value.copy(isOnline = stillOnline)
          }
        },
      )
    }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    _themeMode.value = mode
    sessionStore.setThemeMode(mode)
  }

  suspend fun setActiveInstructor(name: String) {
    _activeInstructor.value = name
    sessionStore.setActiveInstructor(name)
  }

  suspend fun login(role: String, username: String, password: String): Result<Unit> {
    return try {
      val res = api.login(role, username, password)
      if (!res.error.isNullOrBlank()) {
        return Result.failure(IllegalArgumentException(res.error))
      }
      if (res.token.isBlank()) {
        return Result.failure(IllegalStateException("Token tidak diterima dari server"))
      }
      currentToken = res.token
      val loaded = api.load(res.token)
      sessionStore.saveAuth(res.token, loaded.role, loaded.uid)
      val parsed =
        withContext(Dispatchers.Default) {
          ensureDefaultSemesterIfAdmin(api.parseStateFromRows(loaded.rows, loaded.role, loaded.uid))
        }
      _state.value = parsed
      _syncStatus.value =
        _syncStatus.value.copy(
          pendingCount = 0,
          lastSyncMs = System.currentTimeMillis(),
          syncError = null,
        )
      BackgroundSyncScheduler.ensureScheduled(appContext)
      val needsDefaultSemSync = parsed.role == "admin" && loaded.rows.none { it.kind == "sem" }
      scope.launch {
        persistFullCacheAndSnapshot(parsed)
        if (needsDefaultSemSync) {
          scheduleAdminSync()
        }
        if (parsed.role == "admin") {
          loadWa(silent = true)
          seedAdminConfirmationsOnLogin(parsed)
          checkAndNotifyAdminUpdates(CourseState(), parsed)
        } else if (parsed.role == "siswa") {
          seedStudentModulesOnLogin(parsed)
          checkAndNotifyStudentUpdates(CourseState(), parsed)
        }
      }
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun logout(): Boolean {
    if (currentToken.isBlank()) {
      clearSession()
      return true
    }
    // Try flushing pending changes first if online
    if (_syncStatus.value.isOnline) {
      syncNow(silent = true)
    }
    val pending = computePendingAdminDiffCount() + dao.getPendingStudentActions().size
    if (pending > 0) {
      _toastMessage.tryEmit("Ada perubahan belum tersimpan. Tunggu koneksi kembali")
      return false
    }
    val tokenToRevoke = currentToken
    clearSession()
    scope.launch { runCatching { api.logout(tokenToRevoke) } }
    return true
  }

  private suspend fun clearSession() {
    debouncedSyncJob?.cancel()
    pendingPersistJob?.cancel()
    foregroundPollingJob?.cancel()
    foregroundPollingJob = null
    BackgroundSyncScheduler.cancel(appContext)
    adminStateRevision.incrementAndGet()
    latestPersistedRevision = 0L
    currentToken = ""
    localFonnteToken = ""
    cacheWriteMutex.withLock {
      lastCachedRowsMap = emptyMap()
      lastSyncedSnapMap = emptyMap()
      lastSerializedState = null
    }
    sessionStore.clearAuth()
    dao.clearAll()
    CourseNotifier.clearTempCaches(appContext)
    _state.value = CourseState()
    _waState.value = WaUiState(welcomeSettings = _waState.value.welcomeSettings)
    _activeInstructor.value = ""
    _syncStatus.value = _syncStatus.value.copy(pendingCount = 0, isSyncing = false, syncError = null)
  }

  private suspend fun handleSessionExpired() {
    clearSession()
    _sessionExpiredMessage.tryEmit("Sesi berakhir, silakan masuk lagi")
  }

  private fun ensureDefaultSemesterIfAdmin(state: CourseState): CourseState {
    if (state.role != "admin" || state.sem.isNotEmpty()) return state
    val cal = Calendar.getInstance()
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH)
    val startCal =
      Calendar.getInstance().apply {
        set(y, m, 1, 12, 0, 0)
      }
    val endCal =
      Calendar.getInstance().apply {
        set(y, m + 6, 0, 12, 0, 0)
      }
    val id = CourseHelpers.uid()
    val sem =
      Semester(
        id = id,
        nama = "Semester ${if (m < 6) "Genap" else "Ganjil"} $y",
        mulai = CourseHelpers.formatIsoDate(startCal.time),
        selesai = CourseHelpers.formatIsoDate(endCal.time),
      )
    return state.copy(sem = listOf(sem), cur = id)
  }

  private suspend fun persistFullCacheAndSnapshot(state: CourseState) {
    cacheWriteMutex.withLock {
      val serialized =
        withContext(Dispatchers.Default) {
          api.serializeStateToRows(state, lastSerializedState, lastCachedRowsMap)
        }
      val prevCached = lastCachedRowsMap
      if (prevCached.isEmpty()) {
        val cachedEntities =
          serialized.map { (key, payload) ->
            CachedRowEntity(
              rowKey = key,
              kind = payload.kind,
              rowId = payload.id,
              pos = payload.pos,
              dataJson = payload.dataJson,
            )
          }
        dao.replaceCachedRows(cachedEntities)
      } else {
        val upserts = mutableListOf<CachedRowEntity>()
        for ((key, nowPayload) in serialized) {
          val old = prevCached[key]
          if (old == null || old.dataJson != nowPayload.dataJson || old.pos != nowPayload.pos) {
            upserts.add(
              CachedRowEntity(
                rowKey = key,
                kind = nowPayload.kind,
                rowId = nowPayload.id,
                pos = nowPayload.pos,
                dataJson = nowPayload.dataJson,
              )
            )
          }
        }
        val deletes = prevCached.keys.filter { !serialized.containsKey(it) }
        if (upserts.isNotEmpty() || deletes.isNotEmpty()) {
          dao.syncCachedRowsIncremental(upserts, deletes)
        }
      }

      val prevSnap = lastSyncedSnapMap
      if (prevSnap.isEmpty()) {
        val snapEntities =
          serialized.map { (key, payload) ->
            SyncedSnapshotEntity(
              rowKey = key,
              kind = payload.kind,
              rowId = payload.id,
              pos = payload.pos,
              dataJson = payload.dataJson,
            )
          }
        dao.replaceSyncedSnapshot(snapEntities)
      } else {
        val snapUpserts = mutableListOf<SyncedSnapshotEntity>()
        for ((key, nowPayload) in serialized) {
          val old = prevSnap[key]
          if (old == null || old.dataJson != nowPayload.dataJson || old.pos != nowPayload.pos) {
            snapUpserts.add(
              SyncedSnapshotEntity(
                rowKey = key,
                kind = nowPayload.kind,
                rowId = nowPayload.id,
                pos = nowPayload.pos,
                dataJson = nowPayload.dataJson,
              )
            )
          }
        }
        val snapDeletes = prevSnap.keys.filter { !serialized.containsKey(it) }
        if (snapUpserts.isNotEmpty() || snapDeletes.isNotEmpty()) {
          dao.syncSyncedSnapshotIncremental(snapUpserts, snapDeletes)
        }
      }

      lastCachedRowsMap = serialized
      lastSyncedSnapMap = serialized
      lastSerializedState = state
    }
  }

  private suspend fun persistCachedRowsOnly(state: CourseState, revision: Long? = null) {
    cacheWriteMutex.withLock {
      if (revision != null && revision < latestPersistedRevision) return@withLock
      val serialized =
        withContext(Dispatchers.Default) {
          api.serializeStateToRows(state, lastSerializedState, lastCachedRowsMap)
        }
      val prev = lastCachedRowsMap
      if (prev.isEmpty()) {
        val cachedEntities =
          serialized.map { (key, payload) ->
            CachedRowEntity(
              rowKey = key,
              kind = payload.kind,
              rowId = payload.id,
              pos = payload.pos,
              dataJson = payload.dataJson,
            )
          }
        lastCachedRowsMap = serialized
        lastSerializedState = state
        if (revision != null) latestPersistedRevision = revision
        dao.replaceCachedRows(cachedEntities)
        return@withLock
      }
      val upserts = mutableListOf<CachedRowEntity>()
      for ((key, nowPayload) in serialized) {
        val old = prev[key]
        if (old == null || old.dataJson != nowPayload.dataJson || old.pos != nowPayload.pos) {
          upserts.add(
            CachedRowEntity(
              rowKey = key,
              kind = nowPayload.kind,
              rowId = nowPayload.id,
              pos = nowPayload.pos,
              dataJson = nowPayload.dataJson,
            )
          )
        }
      }
      val deletes = prev.keys.filter { !serialized.containsKey(it) }
      lastCachedRowsMap = serialized
      lastSerializedState = state
      if (revision != null) latestPersistedRevision = revision
      if (upserts.isNotEmpty() || deletes.isNotEmpty()) {
        dao.syncCachedRowsIncremental(upserts, deletes)
      }
    }
  }

  fun mutateAdminState(transform: (CourseState) -> CourseState) {
    val current = _state.value
    if (!current.auth || current.role != "admin") return
    val updated = transform(current)
    val rev = adminStateRevision.incrementAndGet()
    _state.value = updated
    pendingPersistJob =
      scope.launch {
        persistCachedRowsOnly(updated, rev)
        refreshPendingCount()
        scheduleAdminSync()
      }
  }

  private fun scheduleAdminSync() {
    debouncedSyncJob?.cancel()
    debouncedSyncJob =
      scope.launch {
        delay(280L)
        syncNow(silent = false)
      }
  }

  suspend fun syncNow(silent: Boolean = false) {
    if (currentToken.isBlank()) return
    syncMutex.withLock {
      if (currentToken.isBlank()) return
      pendingPersistJob?.join()
      _syncStatus.value = _syncStatus.value.copy(isSyncing = true, syncError = null)
      try {
        val revBeforeFlush = adminStateRevision.get()
        val currentState = _state.value
        var adminHandledPull = false
        if (currentState.auth && currentState.role == "admin") {
          adminHandledPull = flushAdminChangesLocked(currentState, revBeforeFlush)
          flushPendingWaSaveLocked()
        } else if (currentState.auth && currentState.role == "siswa") {
          flushStudentActionsLocked()
        }

        if (adminHandledPull) {
          refreshPendingCount()
          return
        }

        // Now check if there are still pending items; if none, pull fresh server state!
        val remainingPending = computePendingAdminDiffCount() + dao.getPendingStudentActions().size
        if (remainingPending == 0 && adminStateRevision.get() == revBeforeFlush) {
          val loaded = api.load(currentToken)
          sessionStore.saveAuth(currentToken, loaded.role, loaded.uid)
          val fresh =
            withContext(Dispatchers.Default) {
              ensureDefaultSemesterIfAdmin(
                api.parseStateFromRows(loaded.rows, loaded.role, loaded.uid)
              )
            }
          if (adminStateRevision.get() != revBeforeFlush) {
            // Admin edited local state while network load was in flight; preserve local edit and reschedule sync
            refreshPendingCount()
            _syncStatus.value = _syncStatus.value.copy(isSyncing = false)
            scheduleAdminSync()
            return
          }
          persistFullCacheAndSnapshot(fresh)
          _state.value = fresh
          _syncStatus.value =
            _syncStatus.value.copy(
              isSyncing = false,
              pendingCount = 0,
              lastSyncMs = System.currentTimeMillis(),
              syncError = null,
            )
          if (fresh.role == "admin") {
            checkAndNotifyAdminUpdates(currentState, fresh)
          } else if (fresh.role == "siswa") {
            checkAndNotifyStudentUpdates(currentState, fresh)
          }
        } else {
          refreshPendingCount()
          _syncStatus.value = _syncStatus.value.copy(isSyncing = false)
        }
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
      } catch (e: Exception) {
        refreshPendingCount()
        _syncStatus.value =
          _syncStatus.value.copy(
            isSyncing = false,
            syncError = e.message ?: "Gagal sinkronisasi",
          )
        if (!silent) {
          _toastMessage.tryEmit("Mode offline: perubahan disimpan lokal dan akan disinkronkan otomatis")
        }
      }
    }
  }

  private suspend fun persistSyncedSnapshotOnly(rowsMap: Map<String, RowPayload>) {
    cacheWriteMutex.withLock {
      val entities =
        rowsMap.map { (key, payload) ->
          SyncedSnapshotEntity(
            rowKey = key,
            kind = payload.kind,
            rowId = payload.id,
            pos = payload.pos,
            dataJson = payload.dataJson,
          )
        }
      dao.replaceSyncedSnapshot(entities)
      lastSyncedSnapMap = rowsMap
    }
  }

  private suspend fun flushAdminChangesLocked(
    prevState: CourseState,
    revBeforeFlush: Long,
  ): Boolean {
    val cachedEntities = dao.getAllCachedRows()
    val snapEntities = dao.getSyncedSnapshot()
    val cachedRowsMap =
      cachedEntities.associate {
        it.rowKey to RowPayload(it.kind, it.rowId, it.pos, it.dataJson)
      }
    val snapRowsMap =
      snapEntities.associate {
        it.rowKey to RowPayload(it.kind, it.rowId, it.pos, it.dataJson)
      }

    val hasLocalDiff =
      cachedRowsMap.size != snapRowsMap.size ||
        cachedRowsMap.any { (k, v) -> snapRowsMap[k] != v }
    if (!hasLocalDiff) return false

    val serverLoaded = api.load(currentToken)
    val serverMap = serverLoaded.rows.associateBy { "${it.kind}|${it.id}" }
    val mergeResult = ThreeWaySyncMerger.merge(snapRowsMap, cachedRowsMap, serverMap)

    if (mergeResult.changesToPush.isNotEmpty() || mergeResult.deletesToPush.isNotEmpty()) {
      api.saveDiff(currentToken, mergeResult.changesToPush, mergeResult.deletesToPush)
    }

    if (adminStateRevision.get() != revBeforeFlush) {
      persistSyncedSnapshotOnly(mergeResult.mergedRows)
      refreshPendingCount()
      _syncStatus.value = _syncStatus.value.copy(isSyncing = false)
      scheduleAdminSync()
      return true
    }

    sessionStore.saveAuth(currentToken, serverLoaded.role, serverLoaded.uid)
    val mergedState =
      withContext(Dispatchers.Default) {
        ensureDefaultSemesterIfAdmin(
          api.parseStateFromRows(
            mergeResult.mergedRows.values.toList(),
            serverLoaded.role,
            serverLoaded.uid,
          )
        )
      }
    persistFullCacheAndSnapshot(mergedState)
    _state.value = mergedState
    _syncStatus.value =
      _syncStatus.value.copy(
        isSyncing = false,
        pendingCount = 0,
        lastSyncMs = System.currentTimeMillis(),
        syncError = null,
      )
    if (mergeResult.conflictCount > 0) {
      _toastMessage.tryEmit(
        "Sinkronisasi: ${mergeResult.conflictCount} bentrok data digabung otomatis"
      )
    } else if (mergeResult.remoteMergedCount > 0) {
      _toastMessage.tryEmit(
        "Sinkronisasi: ${mergeResult.remoteMergedCount} pembaruan perangkat lain digabung"
      )
    }
    if (mergedState.role == "admin") {
      checkAndNotifyAdminUpdates(prevState, mergedState)
    } else if (mergedState.role == "siswa") {
      checkAndNotifyStudentUpdates(prevState, mergedState)
    }
    return true
  }

  private suspend fun flushStudentActionsLocked() {
    val queue = dao.getPendingStudentActions()
    for (action in queue) {
      when (action.actionType) {
        "selesai" -> {
          val obj = JSONObject(action.payloadJson)
          val moduleId = obj.getString("p_modul")
          api.markModuleDone(currentToken, moduleId)
          dao.deleteStudentAction(action.id)
        }
        "konfirmasi" -> {
          val obj = JSONObject(action.payloadJson)
          api.submitConfirmation(
            token = currentToken,
            jumlah = obj.getLong("jumlah"),
            tgl = obj.getString("tgl"),
            rek = obj.getString("rek"),
            pengirim = obj.getString("pengirim"),
            ket = obj.getString("ket"),
            bukti = obj.getString("bukti"),
          )
          dao.deleteStudentAction(action.id)
        }
        "wa_save" -> { /* handled on admin sync */ }
        else -> dao.deleteStudentAction(action.id)
      }
    }
  }

  private suspend fun flushPendingWaSaveLocked() {
    val waActions = dao.getPendingStudentActions().filter { it.actionType == "wa_save" }
    if (waActions.isEmpty()) return
    val latest = waActions.last()
    val cfg = api.waConfigFromJson(latest.payloadJson)
    if (cfg != null) {
      api.saveWa(currentToken, cfg)
      val savedCfg =
        cfg.copy(
          adaToken = cfg.adaToken || cfg.token.trim().isNotEmpty(),
          token = "",
        )
      _waState.value = _waState.value.copy(config = savedCfg, isPendingSync = false)
      dao.saveWaCache(
        WaCacheEntity(
          cfgJson = api.waConfigToJson(savedCfg),
          logJson = api.waLogToJson(_waState.value.log),
        )
      )
    }
    waActions.forEach { dao.deleteStudentAction(it.id) }
  }

  private fun decodeSeededIds(encoded: String): Pair<Boolean, MutableSet<String>> {
    if (encoded.isBlank()) return false to mutableSetOf()
    val tokens = encoded.split('|').filter { it.isNotBlank() }
    val initialized = tokens.any { it == INIT_SEED_MARKER }
    val ids = tokens.filterNot { it == INIT_SEED_MARKER }.toMutableSet()
    return (initialized || ids.isNotEmpty()) to ids
  }

  private fun encodeSeededIds(ids: Set<String>): String =
    if (ids.isEmpty()) "$INIT_SEED_MARKER|"
    else "$INIT_SEED_MARKER|" + ids.joinToString("|")

  private suspend fun seedAdminConfirmationsOnLogin(state: CourseState) {
    val waitingIds = state.kf.filter { it.st == "menunggu" }.map { it.id }.toSet()
    sessionStore.setNotifiedAdminKfIds(encodeSeededIds(waitingIds))
  }

  private suspend fun seedStudentModulesOnLogin(state: CourseState) {
    val student = CourseHelpers.findSiswa(state, state.me)
    val activeClass =
      student?.let { CourseHelpers.findKelas(state, it.kelas) }?.takeIf { it.aktif != false }
    val modIds =
      if (activeClass != null) CourseHelpers.modulesOf(state, activeClass.id).map { it.id }.toSet()
      else emptySet()
    sessionStore.setNotifiedModuleIds(encodeSeededIds(modIds))
  }

  private suspend fun checkAndNotifyAdminUpdates(prevState: CourseState, freshState: CourseState) {
    if (!freshState.auth || freshState.role != "admin") return
    CourseNotifier.ensureChannel(appContext)
    val meta = sessionStore.getSession()

    val (kfInit, knownWaitingIds) = decodeSeededIds(meta.notifiedAdminKfIds)
    if (!kfInit && prevState.auth) {
      knownWaitingIds.addAll(prevState.kf.filter { it.st == "menunggu" }.map { it.id })
    }
    var kfChanged = !kfInit
    val waitingNow = freshState.kf.filter { it.st == "menunggu" && it.sem == freshState.cur }
    for (kf in waitingNow) {
      if (kf.id !in knownWaitingIds) {
        if (kfInit || prevState.auth) {
          val studentName =
            CourseHelpers.findSiswa(freshState, kf.siswa)?.nama
              ?: kf.pengirim.ifBlank { "Siswa" }
          CourseNotifier.notifyAdmin(
            appContext,
            3000 + (kf.id.hashCode() and 0x0FFF),
            "Konfirmasi Transfer Baru",
            "$studentName mengirim bukti transfer ${CourseHelpers.rp(kf.jumlah)}. Ketuk untuk verifikasi.",
          )
        }
        knownWaitingIds.add(kf.id)
        kfChanged = true
      }
    }
    if (kfChanged) {
      sessionStore.setNotifiedAdminKfIds(encodeSeededIds(knownWaitingIds))
    }

    val today = CourseHelpers.todayIso()
    if (meta.lastNotifiedDate != today) {
      val instructorFilter = _activeInstructor.value.trim()
      val todayDay = CourseHelpers.todayDayName()
      val scheduledToday =
        freshState.j.filter { j ->
          j.tgl == today &&
            j.st != "batal" &&
            CourseHelpers.findKelas(freshState, j.k)?.let { k ->
              k.aktif != false && CourseHelpers.classHasInstructor(k, instructorFilter)
            } == true
        }
      val classLabels =
        if (scheduledToday.isNotEmpty()) {
          scheduledToday
            .mapNotNull { j -> CourseHelpers.findKelas(freshState, j.k)?.let { "${it.nama} (${j.jam})" } }
            .distinct()
        } else {
          freshState.k
            .filter { k ->
              k.aktif != false &&
                k.hari.equals(todayDay, ignoreCase = true) &&
                CourseHelpers.classHasInstructor(k, instructorFilter)
            }
            .map { "${it.nama} (${it.jam})" }
        }
      if (classLabels.isNotEmpty()) {
        val summary =
          if (classLabels.size <= 2) classLabels.joinToString(" • ")
          else "${classLabels.take(2).joinToString(" • ")} (+${classLabels.size - 2} lainnya)"
        CourseNotifier.notifyAdmin(appContext, 1002, "Jadwal Mengajar Hari Ini", summary)
        sessionStore.setLastNotifiedDate(today)
      }
    }
  }

  private suspend fun checkAndNotifyStudentUpdates(prevState: CourseState, freshState: CourseState) {
    if (!freshState.auth || freshState.role != "siswa" || freshState.me.isBlank()) return
    CourseNotifier.ensureChannel(appContext)
    val meta = sessionStore.getSession()
    val recorded =
      meta.notifiedKfStates
        .split('|')
        .mapNotNull { entry ->
          val idx = entry.indexOf(':')
          if (idx > 0) entry.substring(0, idx) to entry.substring(idx + 1) else null
        }
        .toMap()
        .toMutableMap()

    val studentKfs = freshState.kf.filter { it.siswa == freshState.me }
    var changedNotified = false
    for (kf in studentKfs) {
      if (kf.st == "diterima" || kf.st == "ditolak") {
        val oldRecorded = recorded[kf.id]
        val oldInState = prevState.kf.firstOrNull { it.id == kf.id }?.st
        if (oldRecorded != kf.st && (oldInState == null || oldInState != kf.st || oldRecorded == null)) {
          val title =
            if (kf.st == "diterima") "Konfirmasi Transfer Diterima" else "Konfirmasi Transfer Ditolak"
          val msg =
            if (kf.st == "diterima") {
              "Pembayaran sebesar ${CourseHelpers.rp(kf.jumlah)} (${CourseHelpers.tglID(kf.tgl)}) telah diverifikasi admin."
            } else {
              val reason = kf.alasan.ifBlank { "Periksa kembali bukti dan rincian transfer." }
              "Transfer ${CourseHelpers.rp(kf.jumlah)} ditolak: $reason"
            }
          CourseNotifier.notifyStudent(appContext, 2000 + (kf.id.hashCode() and 0x0FFF), title, msg)
          recorded[kf.id] = kf.st
          changedNotified = true
        }
      }
    }
    if (changedNotified) {
      val encoded = recorded.entries.joinToString("|") { "${it.key}:${it.value}" }
      sessionStore.setNotifiedKfStates(encoded)
    }

    val student = CourseHelpers.findSiswa(freshState, freshState.me)
    val activeClass =
      student?.let { CourseHelpers.findKelas(freshState, it.kelas) }?.takeIf { it.aktif != false }
    if (activeClass != null) {
      val (modInit, knownModIds) = decodeSeededIds(meta.notifiedModuleIds)
      if (!modInit && prevState.auth) {
        knownModIds.addAll(CourseHelpers.modulesOf(prevState, activeClass.id).map { it.id })
      }
      var modChanged = !modInit
      for (mod in CourseHelpers.modulesOf(freshState, activeClass.id)) {
        if (mod.id !in knownModIds) {
          if (modInit || prevState.auth) {
            val tipeLabel =
              when (mod.tipe) {
                "video" -> "Video"
                "pdf" -> "PDF"
                "link" -> "Tautan"
                else -> "Materi"
              }
            CourseNotifier.notifyStudent(
              appContext,
              4000 + (mod.id.hashCode() and 0x0FFF),
              "Materi Baru: ${activeClass.nama}",
              "$tipeLabel baru tersedia: ${mod.judul}",
            )
          }
          knownModIds.add(mod.id)
          modChanged = true
        }
      }
      if (modChanged) {
        sessionStore.setNotifiedModuleIds(encodeSeededIds(knownModIds))
      }
    }

    val today = CourseHelpers.todayIso()
    if (student != null && student.kelas.isNotBlank() && meta.lastNotifiedDate != today) {
      val todayMeeting =
        CourseHelpers.scheduleOf(freshState, student.kelas).firstOrNull {
          it.tgl == today && it.st != "batal"
        }
      if (todayMeeting != null) {
        val kName = CourseHelpers.findKelas(freshState, student.kelas)?.nama ?: "Kelas Kursus"
        val room = if (todayMeeting.ruang.isNotBlank()) " · ${todayMeeting.ruang}" else ""
        CourseNotifier.notifyStudent(
          appContext,
          1001,
          "Jadwal Kursus Hari Ini",
          "$kName dimulai pukul ${todayMeeting.jam}$room",
        )
        sessionStore.setLastNotifiedDate(today)
      }
    }
  }

  private suspend fun computePendingAdminDiffCount(): Int {
    if (_state.value.role != "admin") return 0
    val cachedMap = dao.getAllCachedRows().associateBy { it.rowKey }
    val snapMap = dao.getSyncedSnapshot().associateBy { it.rowKey }
    var count = 0
    for ((key, nowRow) in cachedMap) {
      val oldRow = snapMap[key]
      if (oldRow == null || oldRow.dataJson != nowRow.dataJson || oldRow.pos != nowRow.pos) count++
    }
    for (key in snapMap.keys) {
      if (!cachedMap.containsKey(key)) count++
    }
    return count
  }

  private suspend fun refreshPendingCount() {
    val count = computePendingAdminDiffCount() + dao.getPendingStudentActions().size
    _syncStatus.value = _syncStatus.value.copy(pendingCount = count)
  }

  suspend fun markModuleDone(moduleId: String): Result<Unit> {
    val current = _state.value
    val me = current.me
    if (me.isBlank()) return Result.failure(IllegalStateException("Siswa tidak ditemukan"))

    // Optimistic local update for zero-latency module unlock!
    val existing = current.done[me].orEmpty()
    val updatedDone = (existing + moduleId).distinct()
    val updatedState = current.copy(done = current.done + (me to updatedDone))
    _state.value = updatedState
    persistCachedRowsOnly(updatedState)

    return try {
      api.markModuleDone(currentToken, moduleId)
      persistFullCacheAndSnapshot(updatedState)
      Result.success(Unit)
    } catch (_: SessionExpiredException) {
      handleSessionExpired()
      Result.failure(SessionExpiredException())
    } catch (e: Exception) {
      // Queue for offline sync without duplicating the same module ID!
      val alreadyQueued =
        dao.getPendingStudentActions().any { action ->
          action.actionType == "selesai" &&
            runCatching { JSONObject(action.payloadJson).optString("p_modul") == moduleId }.getOrDefault(false)
        }
      if (!alreadyQueued) {
        val payload = JSONObject().apply { put("p_modul", moduleId) }.toString()
        dao.enqueueStudentAction(PendingStudentActionEntity(actionType = "selesai", payloadJson = payload))
      }
      refreshPendingCount()
      Result.success(Unit)
    }
  }

  suspend fun submitPaymentConfirmation(
    jumlah: Long,
    tgl: String,
    rek: String,
    pengirim: String,
    ket: String,
    bukti: String,
  ): Result<Boolean> {
    val current = _state.value
    return try {
      val created = api.submitConfirmation(currentToken, jumlah, tgl, rek, pengirim, ket, bukti)
      val updated = current.copy(kf = current.kf + created)
      _state.value = updated
      persistFullCacheAndSnapshot(updated)
      Result.success(true) // synced online
    } catch (_: SessionExpiredException) {
      handleSessionExpired()
      Result.failure(SessionExpiredException())
    } catch (e: Exception) {
      // Save optimistically & queue offline
      val localKf =
        Konfirmasi(
          id = "local_${CourseHelpers.uid()}",
          siswa = current.me,
          sem = current.cur,
          jumlah = jumlah,
          tgl = tgl,
          rek = rek,
          pengirim = pengirim,
          ket = ket,
          bukti = bukti,
          st = "menunggu",
        )
      val updated = current.copy(kf = current.kf + localKf)
      _state.value = updated
      persistCachedRowsOnly(updated)
      val payload =
        JSONObject()
          .apply {
            put("jumlah", jumlah)
            put("tgl", tgl)
            put("rek", rek)
            put("pengirim", pengirim)
            put("ket", ket)
            put("bukti", bukti)
          }
          .toString()
      dao.enqueueStudentAction(PendingStudentActionEntity(actionType = "konfirmasi", payloadJson = payload))
      refreshPendingCount()
      Result.success(false) // queued offline
    }
  }

  suspend fun changePassword(newPassword: String): Result<Unit> {
    return try {
      api.changePassword(currentToken, newPassword)
      Result.success(Unit)
    } catch (_: SessionExpiredException) {
      handleSessionExpired()
      Result.failure(SessionExpiredException())
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun changeStudentPin(oldPin: String, newPin: String): Result<Unit> {
    val current = _state.value
    if (!current.auth || current.role != "siswa" || current.me.isBlank()) {
      return Result.failure(IllegalStateException("Hanya siswa yang dapat mengganti PIN"))
    }
    return try {
      val cleanNew = newPin.trim()
      api.changeStudentPin(currentToken, oldPin.trim(), cleanNew)
      val updated =
        _state.value.let { st ->
          st.copy(
            s = st.s.map { if (it.id == st.me) it.copy(pin = cleanNew) else it }
          )
        }
      _state.value = updated
      persistFullCacheAndSnapshot(updated)
      Result.success(Unit)
    } catch (_: SessionExpiredException) {
      handleSessionExpired()
      Result.failure(SessionExpiredException())
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  // WhatsApp Notification (Fonnte) Operations
  fun updateWaConfigDraft(transform: (WaConfig) -> WaConfig) {
    val curCfg = _waState.value.config ?: return
    _waState.value = _waState.value.copy(config = transform(curCfg))
  }

  fun updateWelcomeSettingsDraft(transform: (WelcomeWaSettings) -> WelcomeWaSettings) {
    val updated = transform(_waState.value.welcomeSettings)
    _waState.value = _waState.value.copy(welcomeSettings = updated)
    scope.launch { sessionStore.setWelcomeWaSettings(updated) }
  }

  suspend fun sendWelcomeWaForStudent(
    nama: String,
    hp: String,
    pin: String,
    className: String,
  ) {
    if (!CourseHelpers.isValidPhoneDigits(hp)) {
      _toastMessage.tryEmit("Nomor WhatsApp siswa belum valid (min. 8 digit)")
      return
    }
    val settings = _waState.value.welcomeSettings
    val message =
      CourseHelpers.formatWelcomeWaMessage(
        template = settings.messageTemplate,
        studentName = nama,
        usernamePhone = hp,
        pin = pin,
        className = className,
        downloadLink = settings.appDownloadLink,
      )
    val activeFonnteToken =
      _waState.value.config?.token?.trim().orEmpty().ifBlank { localFonnteToken }
    val waCfg = _waState.value.config
    val serverMayHaveToken = waCfg == null || waCfg.adaToken

    if (_syncStatus.value.isOnline && currentToken.isNotBlank() && (serverMayHaveToken || activeFonnteToken.isNotBlank())) {
      _waState.value = _waState.value.copy(isSendingWelcome = true)
      try {
        try {
          api.sendWelcomeWa(currentToken, nama, hp, message)
          _toastMessage.tryEmit("Info akun & link aplikasi dikirim via WA ke $nama")
          scope.launch {
            delay(6000L)
            loadWa(silent = true)
          }
          return
        } catch (e: com.example.data.remote.ApiException) {
          if (e.code == 404 && activeFonnteToken.isNotBlank()) {
            api.sendFonnteDirect(activeFonnteToken, hp, message)
            _toastMessage.tryEmit("Info akun & link aplikasi dikirim via WA ke $nama")
            return
          }
          throw e
        }
      } catch (_: SessionExpiredException) {
        handleSessionExpired()
        return
      } catch (e: Exception) {
        _toastMessage.tryEmit("Gagal kirim otomatis (${e.message ?: "error"}), membuka WhatsApp…")
      } finally {
        _waState.value = _waState.value.copy(isSendingWelcome = false)
      }
    } else if (!serverMayHaveToken && activeFonnteToken.isBlank()) {
      _toastMessage.tryEmit("Membuka WhatsApp (isi Token Fonnte sekali di menu WA untuk kirim otomatis)")
    } else {
      _toastMessage.tryEmit("Sedang offline, membuka WhatsApp dengan pesan siap kirim")
    }
    _openWhatsAppFlow.tryEmit(CourseHelpers.buildWhatsAppUrl(hp, message))
  }

  fun cleanWaForDeletedClass(classId: String) {
    scope.launch {
      if (_waState.value.config == null && currentToken.isNotBlank()) {
        loadWa(silent = true)
      }
      val curCfg = _waState.value.config ?: return@launch
      if (!curCfg.ins.containsKey(classId)) return@launch
      val updatedCfg = curCfg.copy(ins = curCfg.ins - classId)
      _waState.value = _waState.value.copy(config = updatedCfg)
      saveWa(silent = true)
    }
  }

  suspend fun loadWa(silent: Boolean = false) {
    if (currentToken.isBlank()) return
    if (!silent) {
      _waState.value = _waState.value.copy(isLoading = true, error = null)
    }
    val hasPendingWa = dao.getPendingStudentActions().any { it.actionType == "wa_save" }
    try {
      val data = api.loadWa(currentToken)
      if (hasPendingWa && _waState.value.config != null) {
        _waState.value =
          _waState.value.copy(
            log = data.log,
            isLoading = false,
            isPendingSync = true,
            error = null,
          )
      } else {
        val existingDraftToken = _waState.value.config?.token.orEmpty()
        val mergedCfg = data.cfg.copy(token = existingDraftToken)
        val curWelcome = _waState.value.welcomeSettings
        val syncedWelcome =
          if (data.cfg.pDaftar != null) {
            WelcomeWaSettings(
              autoSendOnRegister = data.cfg.welcomeAuto ?: curWelcome.autoSendOnRegister,
              appDownloadLink = data.cfg.appLink ?: curWelcome.appDownloadLink,
              messageTemplate =
                data.cfg.pDaftar.takeIf { it.isNotBlank() } ?: WelcomeWaSettings.DEFAULT_WELCOME_TEMPLATE,
            )
          } else {
            curWelcome
          }
        if (data.cfg.pDaftar != null) {
          sessionStore.setWelcomeWaSettings(syncedWelcome)
        }
        _waState.value =
          _waState.value.copy(
            config = mergedCfg,
            log = data.log,
            welcomeSettings = syncedWelcome,
            isLoading = false,
            isPendingSync = false,
            error = null,
          )
        dao.saveWaCache(
          WaCacheEntity(
            cfgJson = api.waConfigToJson(data.cfg),
            logJson = api.waLogToJson(data.log),
          )
        )
      }
    } catch (_: SessionExpiredException) {
      handleSessionExpired()
    } catch (e: Exception) {
      val hasCachedConfig = _waState.value.config != null
      val msg = e.message ?: "Gagal memuat pengaturan WhatsApp"
      _waState.value =
        _waState.value.copy(
          isLoading = false,
          isPendingSync = hasPendingWa,
          error = if (hasCachedConfig) null else msg,
        )
      if (!silent && hasCachedConfig) {
        _toastMessage.tryEmit("Mode offline: menampilkan pengaturan WhatsApp tersimpan")
      }
    }
  }

  suspend fun saveWa(silent: Boolean = false): Boolean {
    val rawCfg = _waState.value.config ?: return false
    if (currentToken.isBlank()) return false
    val welcome = _waState.value.welcomeSettings
    sessionStore.setWelcomeWaSettings(welcome)
    val typedToken = rawCfg.token.trim()
    if (typedToken.isNotEmpty()) {
      localFonnteToken = typedToken
      sessionStore.setFonnteLocalToken(typedToken)
    }
    val cfg =
      rawCfg.copy(
        ins = rawCfg.ins.mapValues { (_, v) -> CourseHelpers.cleanWaPhoneCsv(v) },
        welcomeAuto = welcome.autoSendOnRegister,
        appLink = welcome.appDownloadLink.trim(),
        pDaftar = welcome.messageTemplate.ifBlank { WelcomeWaSettings.DEFAULT_WELCOME_TEMPLATE },
      )
    _waState.value =
      _waState.value.copy(
        isSaving = true,
        hasLocalFonnteToken = localFonnteToken.isNotBlank(),
      )
    return try {
      api.saveWa(currentToken, cfg)
      val savedCfg =
        cfg.copy(
          adaToken = cfg.adaToken || typedToken.isNotEmpty(),
          token = "",
        )
      dao.getPendingStudentActions().filter { it.actionType == "wa_save" }.forEach {
        dao.deleteStudentAction(it.id)
      }
      _waState.value =
        _waState.value.copy(
          config = savedCfg,
          isSaving = false,
          isPendingSync = false,
          hasLocalFonnteToken = localFonnteToken.isNotBlank(),
        )
      dao.saveWaCache(
        WaCacheEntity(
          cfgJson = api.waConfigToJson(savedCfg),
          logJson = api.waLogToJson(_waState.value.log),
        )
      )
      refreshPendingCount()
      if (!silent) {
        _toastMessage.tryEmit("Pengaturan WhatsApp disimpan")
      }
      true
    } catch (_: SessionExpiredException) {
      _waState.value = _waState.value.copy(isSaving = false)
      handleSessionExpired()
      false
    } catch (_: Exception) {
      dao.getPendingStudentActions().filter { it.actionType == "wa_save" }.forEach {
        dao.deleteStudentAction(it.id)
      }
      dao.enqueueStudentAction(
        PendingStudentActionEntity(
          actionType = "wa_save",
          payloadJson = api.waConfigToJsonForQueue(cfg),
        )
      )
      val displayCfg = cfg.copy(adaToken = cfg.adaToken || typedToken.isNotEmpty())
      dao.saveWaCache(
        WaCacheEntity(
          cfgJson = api.waConfigToJson(displayCfg),
          logJson = api.waLogToJson(_waState.value.log),
        )
      )
      _waState.value =
        _waState.value.copy(
          config = displayCfg,
          isSaving = false,
          isPendingSync = true,
          hasLocalFonnteToken = localFonnteToken.isNotBlank(),
        )
      refreshPendingCount()
      if (!silent) {
        _toastMessage.tryEmit("Mode offline: pengaturan WhatsApp disimpan lokal dan akan disinkronkan otomatis")
      }
      true
    }
  }

  suspend fun toggleWaActive(on: Boolean) {
    val curCfg = _waState.value.config ?: return
    _waState.value = _waState.value.copy(config = curCfg.copy(aktif = on))
    val ok = saveWa(silent = true)
    if (ok) {
      _toastMessage.tryEmit(if (on) "Pengingat otomatis aktif" else "Pengingat otomatis dimatikan")
    } else {
      val latest = _waState.value.config ?: return
      _waState.value = _waState.value.copy(config = latest.copy(aktif = !on))
    }
  }

  suspend fun sendWaTest(phone: String) {
    val phones = CourseHelpers.parseTestPhones(phone).filter { CourseHelpers.isValidPhoneDigits(it) }
    if (phones.isEmpty()) {
      _toastMessage.tryEmit("Isi minimal 1 nomor WhatsApp yang valid (min. 8 digit)")
      return
    }
    _waState.value = _waState.value.copy(isSendingTest = true)
    if (!saveWa(silent = true)) {
      _waState.value = _waState.value.copy(isSendingTest = false)
      return
    }
    try {
      for (p in phones) {
        api.testWa(currentToken, p)
      }
      _toastMessage.tryEmit(
        if (phones.size == 1) "Pesan tes dikirim, memeriksa hasil…"
        else "Pesan tes dikirim ke ${phones.size} nomor, memeriksa hasil…"
      )
      scope.launch {
        delay(6000L)
        loadWa(silent = true)
      }
    } catch (_: SessionExpiredException) {
      handleSessionExpired()
    } catch (e: Exception) {
      _toastMessage.tryEmit(e.message ?: "Gagal mengirim pesan tes")
    } finally {
      _waState.value = _waState.value.copy(isSendingTest = false)
    }
  }

  suspend fun sendWaScheduleNow() {
    _waState.value = _waState.value.copy(isSendingNow = true)
    try {
      syncMutex.withLock {
        if (currentToken.isNotBlank() && _state.value.auth && _state.value.role == "admin") {
          runCatching { flushAdminChangesLocked(_state.value, adminStateRevision.get()) }
        }
      }
      if (!saveWa(silent = true)) return
      val count = api.sendWaScheduleNow(currentToken)
      _toastMessage.tryEmit(if (count > 0) "$count pesan dikirim" else "Tidak ada pesan baru untuk hari ini")
      scope.launch {
        delay(6000L)
        loadWa(silent = true)
      }
    } catch (_: SessionExpiredException) {
      handleSessionExpired()
    } catch (e: Exception) {
      _toastMessage.tryEmit(e.message ?: "Gagal mengirim jadwal hari ini")
    } finally {
      _waState.value = _waState.value.copy(isSendingNow = false)
    }
  }

  suspend fun sendWaBillingNow() {
    val cfg = _waState.value.config ?: return
    if (cfg.tagAktif != true && cfg.lunasAktif != true) {
      _toastMessage.tryEmit("Nyalakan dulu pengingat tagihan atau ucapan lunas")
      return
    }
    _waState.value = _waState.value.copy(isSendingBilling = true)
    try {
      syncMutex.withLock {
        if (currentToken.isNotBlank() && _state.value.auth && _state.value.role == "admin") {
          runCatching { flushAdminChangesLocked(_state.value, adminStateRevision.get()) }
        }
      }
      if (!saveWa(silent = true)) return
      val count = api.sendWaBillingNow(currentToken)
      _toastMessage.tryEmit(if (count > 0) "$count pesan dikirim" else "Tidak ada pesan baru")
      scope.launch {
        delay(6000L)
        loadWa(silent = true)
      }
    } catch (_: SessionExpiredException) {
      handleSessionExpired()
    } catch (e: Exception) {
      _toastMessage.tryEmit(e.message ?: "Gagal mengirim pengingat tagihan")
    } finally {
      _waState.value = _waState.value.copy(isSendingBilling = false)
    }
  }
}
