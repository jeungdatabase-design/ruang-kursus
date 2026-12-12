package com.example.data.remote

import com.example.BuildConfig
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
import com.example.data.model.WaConfig
import com.example.data.model.WaLogEntry
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class SessionExpiredException : IOException("Sesi berakhir, silakan masuk lagi")

class ApiException(override val message: String, val code: Int = 0) : IOException(message)

data class LoginResult(val token: String, val error: String?)

data class LoadResult(val role: String, val uid: String, val rows: List<RowPayload>)

data class PendingChange(
  val kind: String,
  val id: String,
  val pos: Int,
  val dataJson: String? = null,
)

data class PendingDelete(val kind: String, val id: String)

data class WaData(val cfg: WaConfig, val log: List<WaLogEntry>)

class SupabaseClient {
  companion object {
    private val BASE_URL = BuildConfig.SUPABASE_RPC_URL
    private val API_KEY = BuildConfig.SUPABASE_API_KEY
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
  }

  private val client: OkHttpClient =
    OkHttpClient.Builder()
      .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(25, TimeUnit.SECONDS)
      .writeTimeout(25, TimeUnit.SECONDS)
      .retryOnConnectionFailure(true)
      .build()

  val moshi: Moshi = Moshi.Builder().build()

  private val semAdapter: JsonAdapter<Semester> = moshi.adapter(Semester::class.java)
  private val kelasAdapter: JsonAdapter<Kelas> = moshi.adapter(Kelas::class.java)
  private val siswaAdapter: JsonAdapter<Siswa> = moshi.adapter(Siswa::class.java)
  private val bayarAdapter: JsonAdapter<Pembayaran> = moshi.adapter(Pembayaran::class.java)
  private val absenAdapter: JsonAdapter<Absensi> = moshi.adapter(Absensi::class.java)
  private val modulAdapter: JsonAdapter<Modul> = moshi.adapter(Modul::class.java)
  private val jadwalAdapter: JsonAdapter<Jadwal> = moshi.adapter(Jadwal::class.java)
  private val rekAdapter: JsonAdapter<Rekening> = moshi.adapter(Rekening::class.java)
  private val kfAdapter: JsonAdapter<Konfirmasi> = moshi.adapter(Konfirmasi::class.java)
  private val strAdapter: JsonAdapter<String> = moshi.adapter(String::class.java)
  private val strListAdapter: JsonAdapter<List<String>> =
    moshi.adapter(Types.newParameterizedType(List::class.java, String::class.java))
  private val waConfigAdapter: JsonAdapter<WaConfig> = moshi.adapter(WaConfig::class.java)
  private val waLogListAdapter: JsonAdapter<List<WaLogEntry>> =
    moshi.adapter(Types.newParameterizedType(List::class.java, WaLogEntry::class.java))

  private suspend fun rpcRaw(fn: String, body: JSONObject): String =
    withContext(Dispatchers.IO) {
      val req =
        Request.Builder()
          .url(BASE_URL + fn)
          .addHeader("apikey", API_KEY)
          .addHeader("Content-Type", "application/json")
          .post(body.toString().toRequestBody(JSON_MEDIA))
          .build()

      client.newCall(req).execute().use { resp ->
        val raw = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          val msg =
            runCatching { JSONObject(raw).optString("message") }.getOrNull()?.takeIf { it.isNotBlank() }
              ?: "Server error ${resp.code}"
          if (msg == "SESI_HABIS") throw SessionExpiredException()
          throw ApiException(msg, resp.code)
        }
        raw
      }
    }

  suspend fun login(role: String, username: String, password: String): LoginResult {
    val body =
      JSONObject().apply {
        put("p_role", role)
        put("p_u", username)
        put("p_p", password)
      }
    val raw = rpcRaw("rk_masuk", body)
    val obj = JSONObject(raw)
    val err = obj.optString("error").takeIf { it.isNotBlank() && it != "null" }
    val token = obj.optString("token").takeIf { it != "null" }.orEmpty()
    return LoginResult(token = token, error = err)
  }

  suspend fun load(token: String): LoadResult {
    val body = JSONObject().apply { put("p_token", token) }
    val raw = rpcRaw("rk_muat", body)
    val obj = JSONObject(raw)
    val role = obj.optString("role", "admin")
    val uid = obj.optString("uid").takeIf { it != "null" }.orEmpty()
    val arr = obj.optJSONArray("rows") ?: JSONArray()
    val list = ArrayList<RowPayload>(arr.length())
    for (i in 0 until arr.length()) {
      val item = arr.getJSONObject(i)
      val kind = item.getString("kind")
      val id = item.getString("id")
      val pos = item.optInt("pos", 0)
      val dataAny = item.opt("data")
      val dataJson =
        when (dataAny) {
          is JSONObject -> dataAny.toString()
          is JSONArray -> dataAny.toString()
          is String -> JSONObject.quote(dataAny)
          JSONObject.NULL, null -> "null"
          else -> dataAny.toString()
        }
      list.add(RowPayload(kind = kind, id = id, pos = pos, dataJson = dataJson))
    }
    return LoadResult(role = role, uid = uid, rows = list)
  }

  suspend fun saveDiff(token: String, changes: List<PendingChange>, deletes: List<PendingDelete>) {
    if (changes.isEmpty() && deletes.isEmpty()) return
    val ubahArr = JSONArray()
    for (c in changes) {
      val obj =
        JSONObject().apply {
          put("kind", c.kind)
          put("id", c.id)
          put("pos", c.pos)
          if (c.dataJson != null) {
            put("data", parseJsonValue(c.dataJson))
          }
        }
      ubahArr.put(obj)
    }
    val hapusArr = JSONArray()
    for (d in deletes) {
      hapusArr.put(
        JSONObject().apply {
          put("kind", d.kind)
          put("id", d.id)
        }
      )
    }
    val body =
      JSONObject().apply {
        put("p_token", token)
        put("p_ubah", ubahArr)
        put("p_hapus", hapusArr)
      }
    rpcRaw("rk_simpan", body)
  }

  suspend fun markModuleDone(token: String, moduleId: String) {
    val body =
      JSONObject().apply {
        put("p_token", token)
        put("p_modul", moduleId)
      }
    rpcRaw("rk_selesai", body)
  }

  suspend fun submitConfirmation(
    token: String,
    jumlah: Long,
    tgl: String,
    rek: String,
    pengirim: String,
    ket: String,
    bukti: String,
  ): Konfirmasi {
    val pObj =
      JSONObject().apply {
        put("jumlah", jumlah)
        put("tgl", tgl)
        put("rek", rek)
        put("pengirim", pengirim)
        put("ket", ket)
        put("bukti", bukti)
      }
    val body =
      JSONObject().apply {
        put("p_token", token)
        put("p", pObj)
      }
    val raw = rpcRaw("rk_konfirmasi", body)
    return kfAdapter.fromJson(raw) ?: throw ApiException("Respon konfirmasi tidak valid")
  }

  suspend fun changePassword(token: String, newPassword: String) {
    val body =
      JSONObject().apply {
        put("p_token", token)
        put("p_baru", newPassword)
      }
    rpcRaw("rk_ganti_sandi", body)
  }

  suspend fun changeStudentPin(token: String, oldPin: String, newPin: String) {
    val body =
      JSONObject().apply {
        put("p_token", token)
        put("p_lama", oldPin)
        put("p_baru", newPin)
      }
    try {
      rpcRaw("rk_ganti_pin", body)
    } catch (e: ApiException) {
      if (e.code == 404) {
        throw ApiException("Jalankan dulu file supabase-pin.sql di Supabase > SQL Editor.", 404)
      }
      throw e
    }
  }

  suspend fun logout(token: String) {
    val body = JSONObject().apply { put("p_token", token) }
    rpcRaw("rk_keluar", body)
  }

  suspend fun loadWa(token: String): WaData {
    val body = JSONObject().apply { put("p_token", token) }
    val raw =
      try {
        rpcRaw("rk_wa_muat", body)
      } catch (e: ApiException) {
        if (e.code == 404) {
          throw ApiException("Jalankan dulu file supabase-wa.sql di Supabase > SQL Editor.", 404)
        }
        throw e
      }
    val obj = JSONObject(raw)
    val cfgObj = obj.optJSONObject("cfg") ?: JSONObject()
    val insMap = linkedMapOf<String, String>()
    val insObj = cfgObj.optJSONObject("ins")
    if (insObj != null) {
      val keys = insObj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        val v = insObj.optString(k, "").takeIf { it != "null" }.orEmpty()
        insMap[k] = v
      }
    }
    val hasTagih = cfgObj.has("pTagih") && !cfgObj.isNull("pTagih")
    val hasDaftar = cfgObj.has("pDaftar") && !cfgObj.isNull("pDaftar")
    val cfg =
      WaConfig(
        aktif = cfgObj.optBoolean("aktif", false),
        token = "",
        jam = cfgObj.optString("jam", "07:00").takeIf { it.isNotBlank() && it != "null" } ?: "07:00",
        zona = cfgObj.optString("zona", "Asia/Jakarta").takeIf { it.isNotBlank() && it != "null" } ?: "Asia/Jakarta",
        keSiswa = cfgObj.optBoolean("keSiswa", true),
        keIns = cfgObj.optBoolean("keIns", true),
        ins = insMap,
        pSiswa = cfgObj.optString("pSiswa", "").takeIf { it != "null" }.orEmpty(),
        pIns = cfgObj.optString("pIns", "").takeIf { it != "null" }.orEmpty(),
        tagAktif = if (hasTagih) cfgObj.optBoolean("tagAktif", false) else null,
        lunasAktif = if (hasTagih) cfgObj.optBoolean("lunasAktif", false) else null,
        tagHari = if (hasTagih) cfgObj.optInt("tagHari", 7) else null,
        pTagih = if (hasTagih) cfgObj.optString("pTagih", "") else null,
        pLunas =
          if (hasTagih && !cfgObj.isNull("pLunas")) cfgObj.optString("pLunas", "")
          else if (hasTagih) ""
          else null,
        welcomeAuto =
          if (cfgObj.has("welcomeAuto") && !cfgObj.isNull("welcomeAuto")) cfgObj.optBoolean("welcomeAuto", true)
          else null,
        appLink =
          if (cfgObj.has("appLink") && !cfgObj.isNull("appLink")) cfgObj.optString("appLink", "")
          else null,
        pDaftar = if (hasDaftar) cfgObj.optString("pDaftar", "") else null,
        adaToken = cfgObj.optBoolean("adaToken", false),
      )

    val logArr = obj.optJSONArray("log") ?: JSONArray()
    val logs = ArrayList<WaLogEntry>(logArr.length())
    for (i in 0 until logArr.length()) {
      val item = logArr.optJSONObject(i) ?: continue
      val okVal: Boolean? = if (item.isNull("ok")) null else item.optBoolean("ok")
      val ketVal: String? = if (item.isNull("ket")) null else item.optString("ket", "").takeIf { it.isNotBlank() }
      logs.add(
        WaLogEntry(
          nama = item.optString("nama", ""),
          peran = item.optString("peran", ""),
          waktu = item.optString("waktu", ""),
          ok = okVal,
          ket = ketVal,
        )
      )
    }
    return WaData(cfg = cfg, log = logs)
  }

  suspend fun saveWa(token: String, cfg: WaConfig) {
    val insObj = JSONObject()
    cfg.ins.forEach { (k, v) -> insObj.put(k, v) }
    val pObj =
      JSONObject().apply {
        put("aktif", cfg.aktif)
        put("token", cfg.token)
        put("jam", cfg.jam)
        put("zona", cfg.zona)
        put("keSiswa", cfg.keSiswa)
        put("keIns", cfg.keIns)
        put("ins", insObj)
        put("pSiswa", cfg.pSiswa)
        put("pIns", cfg.pIns)
        if (cfg.pTagih != null) {
          put("tagAktif", cfg.tagAktif == true)
          put("lunasAktif", cfg.lunasAktif == true)
          put("tagHari", cfg.tagHari ?: 7)
          put("pTagih", cfg.pTagih)
          put("pLunas", cfg.pLunas.orEmpty())
        }
        if (cfg.welcomeAuto != null) put("welcomeAuto", cfg.welcomeAuto)
        if (cfg.appLink != null) put("appLink", cfg.appLink)
        if (cfg.pDaftar != null) put("pDaftar", cfg.pDaftar)
      }
    val body =
      JSONObject().apply {
        put("p_token", token)
        put("p", pObj)
      }
    rpcRaw("rk_wa_simpan", body)
  }

  suspend fun testWa(token: String, phone: String) {
    val body =
      JSONObject().apply {
        put("p_token", token)
        put("p_nomor", phone)
      }
    rpcRaw("rk_wa_tes", body)
  }

  suspend fun sendWaScheduleNow(token: String): Int {
    val body = JSONObject().apply { put("p_token", token) }
    val raw = rpcRaw("rk_wa_sekarang", body).trim()
    return raw.toIntOrNull() ?: 0
  }

  suspend fun sendWaBillingNow(token: String): Int {
    val body = JSONObject().apply { put("p_token", token) }
    val raw = rpcRaw("rk_wa_tagih_sekarang", body).trim()
    return raw.toIntOrNull() ?: 0
  }

  suspend fun sendWelcomeWa(token: String, nama: String, phone: String, message: String) {
    val body =
      JSONObject().apply {
        put("p_token", token)
        put("p_nama", nama)
        put("p_nomor", phone)
        put("p_pesan", message)
      }
    rpcRaw("rk_wa_daftar", body)
  }

  suspend fun sendFonnteDirect(fonnteToken: String, targetPhone: String, message: String) =
    withContext(Dispatchers.IO) {
      val cleanTarget = com.example.util.CourseHelpers.normalizeWhatsAppPhone(targetPhone)
      val payload =
        JSONObject().apply {
          put("target", cleanTarget)
          put("message", message)
          put("countryCode", "62")
        }
      val req =
        Request.Builder()
          .url("https://api.fonnte.com/send")
          .addHeader("Authorization", fonnteToken.trim())
          .addHeader("Content-Type", "application/json")
          .post(payload.toString().toRequestBody(JSON_MEDIA))
          .build()

      client.newCall(req).execute().use { resp ->
        val raw = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          throw ApiException("Fonnte error ${resp.code}", resp.code)
        }
        val obj = runCatching { JSONObject(raw) }.getOrNull()
        if (obj != null && obj.has("status") && !obj.optBoolean("status", true)) {
          val reason = obj.optString("reason").takeIf { it.isNotBlank() } ?: "Gagal mengirim pesan WA"
          throw ApiException(reason)
        }
      }
    }

  fun waConfigToJson(cfg: WaConfig): String = waConfigAdapter.toJson(cfg.copy(token = ""))

  fun waConfigToJsonForQueue(cfg: WaConfig): String = waConfigAdapter.toJson(cfg)

  fun waConfigFromJson(json: String): WaConfig? = runCatching { waConfigAdapter.fromJson(json) }.getOrNull()

  fun waLogToJson(log: List<WaLogEntry>): String = waLogListAdapter.toJson(log)

  fun waLogFromJson(json: String): List<WaLogEntry> =
    runCatching { waLogListAdapter.fromJson(json) }.getOrNull().orEmpty()

  fun parseStateFromRows(rows: List<RowPayload>, role: String, uid: String): CourseState {
    val sem = mutableListOf<Semester>()
    val k = mutableListOf<Kelas>()
    val s = mutableListOf<Siswa>()
    val p = mutableListOf<Pembayaran>()
    val a = mutableListOf<Absensi>()
    val m = mutableListOf<Modul>()
    val j = mutableListOf<Jadwal>()
    val rek = mutableListOf<Rekening>()
    val kf = mutableListOf<Konfirmasi>()
    val done = linkedMapOf<String, List<String>>()
    var cur = ""

    for (row in rows) {
      runCatching {
        when (row.kind) {
          "meta" -> cur = strAdapter.fromJson(row.dataJson) ?: row.dataJson.trim('"')
          "done" -> done[row.id] = strListAdapter.fromJson(row.dataJson) ?: emptyList()
          "sem" -> semAdapter.fromJson(row.dataJson)?.let(sem::add)
          "k" -> kelasAdapter.fromJson(row.dataJson)?.let(k::add)
          "s" -> siswaAdapter.fromJson(row.dataJson)?.let(s::add)
          "p" -> bayarAdapter.fromJson(row.dataJson)?.let(p::add)
          "a" -> absenAdapter.fromJson(row.dataJson)?.let(a::add)
          "m" ->
            modulAdapter.fromJson(row.dataJson)?.let {
              m.add(if (it.tipe.isBlank()) it.copy(tipe = "teks") else it)
            }
          "j" -> jadwalAdapter.fromJson(row.dataJson)?.let(j::add)
          "rek" -> rekAdapter.fromJson(row.dataJson)?.let(rek::add)
          "kf" -> kfAdapter.fromJson(row.dataJson)?.let(kf::add)
        }
      }
    }

    return CourseState(
      sem = sem,
      cur = cur,
      k = k,
      s = s,
      p = p,
      a = a,
      m = m,
      j = j,
      rek = rek,
      kf = kf,
      done = done,
      role = role,
      me = if (role == "siswa") uid else "",
      auth = true,
    )
  }

  fun serializeStateToRows(
    state: CourseState,
    prevState: CourseState? = null,
    prevRows: Map<String, RowPayload> = emptyMap(),
  ): Map<String, RowPayload> {
    val map = LinkedHashMap<String, RowPayload>()
    val canReuse = prevState != null && prevRows.isNotEmpty()

    fun put(kind: String, id: String, pos: Int, json: String) {
      map["$kind|$id"] = RowPayload(kind = kind, id = id, pos = pos, dataJson = json)
    }

    fun <T> serializeList(
      kind: String,
      items: List<T>,
      prevItems: List<T>?,
      idOf: (T) -> String,
      toJson: (T) -> String,
    ) {
      val reusePrevById =
        if (canReuse && prevItems != null && items !== prevItems) {
          val byId = HashMap<String, T>(prevItems.size * 2)
          for (p in prevItems) byId[idOf(p)] = p
          byId
        } else {
          null
        }
      items.forEachIndexed { idx, item ->
        val id = idOf(item)
        val key = "$kind|$id"
        val prevRow = if (canReuse) prevRows[key] else null
        val isIdenticalRef =
          when {
            !canReuse || prevRow == null -> false
            items === prevItems -> true
            else -> reusePrevById?.get(id) === item
          }
        if (isIdenticalRef && prevRow != null) {
          map[key] = if (prevRow.pos == idx) prevRow else prevRow.copy(pos = idx)
        } else {
          put(kind, id, idx, toJson(item))
        }
      }
    }

    serializeList("sem", state.sem, prevState?.sem, { it.id }, { semAdapter.toJson(it) })
    serializeList("k", state.k, prevState?.k, { it.id }, { kelasAdapter.toJson(it) })
    serializeList("s", state.s, prevState?.s, { it.id }, { siswaAdapter.toJson(it) })
    serializeList("p", state.p, prevState?.p, { it.id }, { bayarAdapter.toJson(it) })
    serializeList(
      "a",
      state.a,
      prevState?.a,
      { item -> if (item.sem.isNotBlank()) "${item.sem}_${item.d}_${item.k}" else "${item.d}_${item.k}" },
      { absenAdapter.toJson(it) },
    )
    serializeList("m", state.m, prevState?.m, { it.id }, { modulAdapter.toJson(it) })
    serializeList("j", state.j, prevState?.j, { it.id }, { jadwalAdapter.toJson(it) })
    serializeList("rek", state.rek, prevState?.rek, { it.id }, { rekAdapter.toJson(it) })
    serializeList("kf", state.kf, prevState?.kf, { it.id }, { kfAdapter.toJson(it) })

    val prevDone = if (canReuse) prevState?.done else null
    state.done.forEach { (sid, list) ->
      val key = "done|$sid"
      val prevRow = if (canReuse) prevRows[key] else null
      if (canReuse && prevRow != null && prevDone?.get(sid) === list) {
        map[key] = if (prevRow.pos == 0) prevRow else prevRow.copy(pos = 0)
      } else {
        put("done", sid, 0, strListAdapter.toJson(list))
      }
    }

    if (state.cur.isNotEmpty()) {
      val prevMeta = if (canReuse) prevRows["meta|cur"] else null
      if (canReuse && prevMeta != null && prevState?.cur == state.cur) {
        map["meta|cur"] = prevMeta
      } else {
        put("meta", "cur", 0, strAdapter.toJson(state.cur))
      }
    }
    return map
  }

  private fun parseJsonValue(json: String): Any {
    val trimmed = json.trim()
    return when {
      trimmed.startsWith("{") -> JSONObject(trimmed)
      trimmed.startsWith("[") -> JSONArray(trimmed)
      trimmed.startsWith("\"") -> JSONArray("[$trimmed]").getString(0)
      trimmed == "true" -> true
      trimmed == "false" -> false
      trimmed == "null" -> JSONObject.NULL
      else -> trimmed.toLongOrNull() ?: trimmed.toDoubleOrNull() ?: trimmed
    }
  }
}
