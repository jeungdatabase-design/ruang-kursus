package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemeMode
import com.example.data.model.WelcomeWaSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "ruang_kursus_prefs")

data class SessionMetadata(
  val token: String = "",
  val role: String = "admin",
  val uid: String = "",
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val lastSyncMs: Long = 0L,
  val activeInstructor: String = "",
  val lastNotifiedDate: String = "",
  val notifiedKfStates: String = "",
  val notifiedAdminKfIds: String = "",
  val notifiedModuleIds: String = "",
  val fonnteLocalToken: String = "",
  val welcomeSettings: WelcomeWaSettings = WelcomeWaSettings(),
)

class SessionStore(private val context: Context) {
  private object Keys {
    val TOKEN = stringPreferencesKey("rk_token")
    val ROLE = stringPreferencesKey("rk_role")
    val UID = stringPreferencesKey("rk_uid")
    val THEME = stringPreferencesKey("rk_tema")
    val LAST_SYNC = longPreferencesKey("rk_last_sync")
    val ACTIVE_INSTRUCTOR = stringPreferencesKey("rk_active_instructor")
    val LAST_NOTIFIED_DATE = stringPreferencesKey("rk_last_notified_date")
    val NOTIFIED_KF_STATES = stringPreferencesKey("rk_notified_kf_states")
    val NOTIFIED_ADMIN_KF_IDS = stringPreferencesKey("rk_notified_admin_kf_ids")
    val NOTIFIED_MODULE_IDS = stringPreferencesKey("rk_notified_module_ids")
    val FONNTE_LOCAL_TOKEN = stringPreferencesKey("rk_fonnte_local_token")
    val WA_AUTO_WELCOME = booleanPreferencesKey("rk_wa_auto_welcome")
    val APP_DOWNLOAD_LINK = stringPreferencesKey("rk_app_download_link")
    val WA_WELCOME_TEMPLATE = stringPreferencesKey("rk_wa_welcome_template")
  }

  val sessionFlow: Flow<SessionMetadata> =
    context.dataStore.data.map { prefs ->
      SessionMetadata(
        token = prefs[Keys.TOKEN] ?: "",
        role = prefs[Keys.ROLE] ?: "admin",
        uid = prefs[Keys.UID] ?: "",
        themeMode = ThemeMode.fromKey(prefs[Keys.THEME]),
        lastSyncMs = prefs[Keys.LAST_SYNC] ?: 0L,
        activeInstructor = prefs[Keys.ACTIVE_INSTRUCTOR] ?: "",
        lastNotifiedDate = prefs[Keys.LAST_NOTIFIED_DATE] ?: "",
        notifiedKfStates = prefs[Keys.NOTIFIED_KF_STATES] ?: "",
        notifiedAdminKfIds = prefs[Keys.NOTIFIED_ADMIN_KF_IDS] ?: "",
        notifiedModuleIds = prefs[Keys.NOTIFIED_MODULE_IDS] ?: "",
        fonnteLocalToken = prefs[Keys.FONNTE_LOCAL_TOKEN] ?: "",
        welcomeSettings =
          WelcomeWaSettings(
            autoSendOnRegister = prefs[Keys.WA_AUTO_WELCOME] ?: true,
            appDownloadLink = prefs[Keys.APP_DOWNLOAD_LINK] ?: "",
            messageTemplate =
              prefs[Keys.WA_WELCOME_TEMPLATE]?.takeIf { it.isNotBlank() }
                ?: WelcomeWaSettings.DEFAULT_WELCOME_TEMPLATE,
          ),
      )
    }

  suspend fun getSession(): SessionMetadata = sessionFlow.first()

  suspend fun saveAuth(token: String, role: String, uid: String) {
    context.dataStore.edit { prefs ->
      prefs[Keys.TOKEN] = token
      prefs[Keys.ROLE] = role
      prefs[Keys.UID] = uid
      prefs[Keys.LAST_SYNC] = System.currentTimeMillis()
    }
  }

  suspend fun updateLastSync(timestamp: Long = System.currentTimeMillis()) {
    context.dataStore.edit { prefs -> prefs[Keys.LAST_SYNC] = timestamp }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { prefs -> prefs[Keys.THEME] = mode.key }
  }

  suspend fun setActiveInstructor(name: String) {
    context.dataStore.edit { prefs -> prefs[Keys.ACTIVE_INSTRUCTOR] = name }
  }

  suspend fun setLastNotifiedDate(dateIso: String) {
    context.dataStore.edit { prefs -> prefs[Keys.LAST_NOTIFIED_DATE] = dateIso }
  }

  suspend fun setNotifiedKfStates(encoded: String) {
    context.dataStore.edit { prefs -> prefs[Keys.NOTIFIED_KF_STATES] = encoded }
  }

  suspend fun setNotifiedAdminKfIds(encoded: String) {
    context.dataStore.edit { prefs -> prefs[Keys.NOTIFIED_ADMIN_KF_IDS] = encoded }
  }

  suspend fun setNotifiedModuleIds(encoded: String) {
    context.dataStore.edit { prefs -> prefs[Keys.NOTIFIED_MODULE_IDS] = encoded }
  }

  suspend fun setFonnteLocalToken(token: String) {
    context.dataStore.edit { prefs -> prefs[Keys.FONNTE_LOCAL_TOKEN] = token }
  }

  suspend fun setWelcomeWaSettings(settings: WelcomeWaSettings) {
    context.dataStore.edit { prefs ->
      prefs[Keys.WA_AUTO_WELCOME] = settings.autoSendOnRegister
      prefs[Keys.APP_DOWNLOAD_LINK] = settings.appDownloadLink
      prefs[Keys.WA_WELCOME_TEMPLATE] = settings.messageTemplate
    }
  }

  suspend fun clearAuth() {
    context.dataStore.edit { prefs ->
      prefs.remove(Keys.TOKEN)
      prefs.remove(Keys.ROLE)
      prefs.remove(Keys.UID)
      prefs.remove(Keys.LAST_SYNC)
      prefs.remove(Keys.ACTIVE_INSTRUCTOR)
      prefs.remove(Keys.LAST_NOTIFIED_DATE)
      prefs.remove(Keys.NOTIFIED_KF_STATES)
      prefs.remove(Keys.NOTIFIED_ADMIN_KF_IDS)
      prefs.remove(Keys.NOTIFIED_MODULE_IDS)
      prefs.remove(Keys.FONNTE_LOCAL_TOKEN)
    }
  }
}
