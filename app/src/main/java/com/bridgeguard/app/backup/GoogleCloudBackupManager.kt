package com.bridgeguard.app.backup

import android.accounts.Account
import android.accounts.AccountManager
import android.app.Activity
import android.app.backup.BackupManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.bridgeguard.app.domain.model.NotificationExclusionManager
import com.bridgeguard.app.domain.model.StudentVisaCategory
import com.bridgeguard.app.domain.model.VisaProfileManager
import com.bridgeguard.app.domain.training.LessonProgressManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

enum class CloudSyncStatus(
    val labelEn: String,
    val labelKo: String
) {
    SIGNED_OUT("Not signed in", "Google 계정 연결 안 됨"),
    SYNCING("Syncing with Google Cloud...", "Google 클라우드 동기화 중..."),
    SYNCED_GOOGLE_DRIVE("Synced to Google Drive & Android Backup", "Google Drive 및 Android 백업 완료"),
    ANDROID_BACKUP_READY("Backed up via Google Account & Android Backup", "Google 계정 로컬·자동 백업 활성"),
    RESTORED_FROM_CLOUD("Restored from Google Cloud", "Google 클라우드에서 복원 완료"),
    PENDING_SYNC("Local backup saved — waiting for Google Drive sync", "로컬 스냅샷 저장됨 — 온라인 동기화 대기"),
    SYNC_ERROR("Sync issue — local snapshot preserved", "동기화 오류 — 로컬 백업 유지됨")
}

data class GoogleAccountState(
    val email: String? = null,
    val isSignedIn: Boolean = false,
    val autoBackupEnabled: Boolean = true,
    val autoRestoreOnLogin: Boolean = true,
    val syncStatus: CloudSyncStatus = CloudSyncStatus.SIGNED_OUT,
    val lastBackupTimestampMs: Long = 0L,
    val lastRestoreTimestampMs: Long = 0L,
    val backedUpSettingsCount: Int = 0,
    val driveFileId: String? = null,
    val hasDriveAccess: Boolean = false,
    val lastMessageEn: String = "Sign in with Google to back up and restore all app settings.",
    val lastMessageKo: String = "Google 로그인으로 모든 앱 설정을 클라우드에 백업하고 복원할 수 있습니다."
)

data class CloudBackupOpResult(
    val success: Boolean,
    val restored: Boolean = false,
    val backedUp: Boolean = false,
    val usedGoogleDrive: Boolean = false,
    val messageEn: String,
    val messageKo: String
)

/**
 * Manages Google Account authentication (via Android [AccountManager]) and cloud backup/restore
 * of all BridgeGuard settings to:
 * 1. Google Drive hidden `appDataFolder` (when Google OAuth2 Drive AppData token is granted), AND
 * 2. Android Backup Service ([BackupManager.dataChanged] + [BridgeGuardBackupAgent]), AND
 * 3. Account-keyed JSON cloud snapshots in `bridgeguard_cloud_account_prefs` so switching or
 *    reconnecting a Google account immediately restores settings even offline.
 */
object GoogleCloudBackupManager {

    private const val PREFS_NAME = "bridgeguard_cloud_account_prefs"
    private const val KEY_ACCOUNT_EMAIL = "google_account_email"
    private const val KEY_AUTO_BACKUP = "auto_cloud_backup_enabled"
    private const val KEY_AUTO_RESTORE = "auto_restore_on_login"
    private const val KEY_LAST_BACKUP_TS = "last_cloud_backup_ts"
    private const val KEY_LAST_RESTORE_TS = "last_cloud_restore_ts"
    private const val KEY_LAST_STATUS = "last_cloud_sync_status"
    private const val KEY_DRIVE_FILE_ID = "google_drive_file_id"
    private const val KEY_HAS_DRIVE_ACCESS = "has_google_drive_access"
    private const val KEY_SETTINGS_COUNT = "backed_up_settings_count"
    private const val KEY_LAST_MSG_EN = "last_cloud_msg_en"
    private const val KEY_LAST_MSG_KO = "last_cloud_msg_ko"
    private const val KEY_SNAPSHOT_PREFIX = "cloud_snapshot_"

    private const val DRIVE_APPDATA_SCOPE = "oauth2:https://www.googleapis.com/auth/drive.appdata"
    private const val BACKUP_FILE_NAME = "bridgeguard-settings-backup.json"

    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var isRestoringInternal = false

    @Volatile
    private var cachedOAuthToken: String? = null

    var uiState by mutableStateOf(GoogleAccountState())
        private set

    fun refreshState(context: Context): GoogleAccountState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val email = prefs.getString(KEY_ACCOUNT_EMAIL, null)?.takeIf { it.isNotBlank() }
        val statusName = prefs.getString(KEY_LAST_STATUS, null)
        val status = runCatching {
            if (statusName != null) CloudSyncStatus.valueOf(statusName) else null
        }.getOrNull() ?: if (email != null) CloudSyncStatus.ANDROID_BACKUP_READY else CloudSyncStatus.SIGNED_OUT

        val loaded = GoogleAccountState(
            email = email,
            isSignedIn = email != null,
            autoBackupEnabled = prefs.getBoolean(KEY_AUTO_BACKUP, true),
            autoRestoreOnLogin = prefs.getBoolean(KEY_AUTO_RESTORE, true),
            syncStatus = status,
            lastBackupTimestampMs = prefs.getLong(KEY_LAST_BACKUP_TS, 0L),
            lastRestoreTimestampMs = prefs.getLong(KEY_LAST_RESTORE_TS, 0L),
            backedUpSettingsCount = prefs.getInt(KEY_SETTINGS_COUNT, countSettingsItems(context)),
            driveFileId = prefs.getString(KEY_DRIVE_FILE_ID, null),
            hasDriveAccess = prefs.getBoolean(KEY_HAS_DRIVE_ACCESS, false),
            lastMessageEn = prefs.getString(KEY_LAST_MSG_EN, null)
                ?: if (email != null) "Connected as $email" else "Sign in with Google to back up and restore all app settings.",
            lastMessageKo = prefs.getString(KEY_LAST_MSG_KO, null)
                ?: if (email != null) "$email 계정에 연결됨" else "Google 로그인으로 모든 앱 설정을 클라우드에 백업하고 복원할 수 있습니다."
        )
        postUiState(loaded)
        return loaded
    }

    fun buildGoogleAccountPickerIntent(): Intent {
        return AccountManager.newChooseAccountIntent(
            null,
            null,
            arrayOf("com.google"),
            true,
            null,
            null,
            null,
            null
        )
    }

    fun getDeviceGoogleAccounts(context: Context): List<Account> {
        return runCatching {
            AccountManager.get(context).getAccountsByType("com.google").toList()
        }.getOrDefault(emptyList())
    }

    fun requestDriveAccessToken(
        activity: Activity,
        email: String,
        onResult: (token: String?, consentIntent: Intent?) -> Unit
    ) {
        val account = getDeviceGoogleAccounts(activity).firstOrNull {
            it.name.equals(email, ignoreCase = true)
        }
        if (account == null) {
            onResult(null, null)
            return
        }
        runCatching {
            AccountManager.get(activity).getAuthToken(
                account,
                DRIVE_APPDATA_SCOPE,
                null,
                activity,
                { future ->
                    runCatching {
                        val bundle: Bundle = future.result
                        val token = bundle.getString(AccountManager.KEY_AUTHTOKEN)
                        @Suppress("DEPRECATION")
                        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            bundle.getParcelable(AccountManager.KEY_INTENT, Intent::class.java)
                        } else {
                            bundle.getParcelable(AccountManager.KEY_INTENT)
                        }
                        if (!token.isNullOrBlank()) {
                            cachedOAuthToken = token
                            markDriveAccess(activity, true)
                        }
                        onResult(token, intent)
                    }.onFailure {
                        onResult(null, null)
                    }
                },
                Handler(Looper.getMainLooper())
            )
        }.onFailure {
            onResult(null, null)
        }
    }

    fun setAutoBackupEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_AUTO_BACKUP, enabled).apply()
        refreshState(context)
        if (enabled && refreshState(context).isSignedIn) {
            notifySettingsChanged(context)
        }
    }

    fun setAutoRestoreOnLogin(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_AUTO_RESTORE, enabled).apply()
        refreshState(context)
    }

    fun signOut(context: Context) {
        cachedOAuthToken = null
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .remove(KEY_ACCOUNT_EMAIL)
            .remove(KEY_DRIVE_FILE_ID)
            .putBoolean(KEY_HAS_DRIVE_ACCESS, false)
            .putString(KEY_LAST_STATUS, CloudSyncStatus.SIGNED_OUT.name)
            .putString(KEY_LAST_MSG_EN, "Signed out of Google account. Local settings kept on device.")
            .putString(KEY_LAST_MSG_KO, "Google 계정에서 로그아웃되었습니다. 기기 설정은 유지됩니다.")
            .apply()
        refreshState(context)
    }

    /**
     * Connects [email], checks Google Cloud (Drive AppData + account snapshot) for an existing backup:
     * - If found and auto-restore is enabled, restores all app settings immediately.
     * - Otherwise creates an initial cloud backup of the current settings.
     */
    fun connectAndSyncAccount(
        context: Context,
        email: String,
        oauthToken: String? = cachedOAuthToken
    ): CloudBackupOpResult {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank()) {
            return CloudBackupOpResult(
                success = false,
                messageEn = "Invalid Google account email.",
                messageKo = "유효하지 않은 Google 계정 이메일입니다."
            )
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_ACCOUNT_EMAIL, cleanEmail)
            .putString(KEY_LAST_STATUS, CloudSyncStatus.SYNCING.name)
            .apply()
        refreshState(context)

        val autoRestore = prefs.getBoolean(KEY_AUTO_RESTORE, true)
        if (autoRestore) {
            val restoreRes = restoreFromCloud(context, oauthToken, emailOverride = cleanEmail)
            if (restoreRes.success && restoreRes.restored) {
                return restoreRes
            }
        }

        return backupToCloud(context, oauthToken, emailOverride = cleanEmail)
    }

    /**
     * Notifies Android Backup Service and (if signed in with auto-backup on) syncs settings
     * to Google Cloud in the background. Safe to call from any setter on the main thread.
     */
    fun notifySettingsChanged(context: Context) {
        if (isRestoringInternal) return
        val appContext = context.applicationContext

        runCatching { BackupManager.dataChanged(appContext.packageName) }

        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val email = prefs.getString(KEY_ACCOUNT_EMAIL, null)?.takeIf { it.isNotBlank() }
        val autoBackup = prefs.getBoolean(KEY_AUTO_BACKUP, true)
        if (email == null || !autoBackup) {
            refreshState(appContext)
            return
        }

        backgroundScope.launch {
            backupToCloud(appContext, cachedOAuthToken, emailOverride = email)
        }
    }

    /**
     * Serializes all BridgeGuard settings into JSON, triggers Android Backup Service,
     * saves an account-scoped snapshot, and uploads to Google Drive `appDataFolder`
     * when an OAuth2 token is available.
     */
    fun backupToCloud(
        context: Context,
        oauthToken: String? = cachedOAuthToken,
        emailOverride: String? = null
    ): CloudBackupOpResult {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val email = (emailOverride ?: prefs.getString(KEY_ACCOUNT_EMAIL, null))?.trim()
        if (email.isNullOrBlank()) {
            return CloudBackupOpResult(
                success = false,
                messageEn = "Please sign in with a Google account first.",
                messageKo = "먼저 Google 계정으로 로그인하세요."
            )
        }

        val now = System.currentTimeMillis()
        val payloadJson = serializeSettingsPayload(appContext, email, now)
        val itemCount = countSettingsItems(appContext)

        // Always save per-account snapshot & notify Android Google Backup Transport
        prefs.edit()
            .putString(snapshotKey(email), payloadJson)
            .putLong(KEY_LAST_BACKUP_TS, now)
            .putInt(KEY_SETTINGS_COUNT, itemCount)
            .apply()
        runCatching { BackupManager.dataChanged(appContext.packageName) }

        val token = oauthToken ?: cachedOAuthToken
        if (!token.isNullOrBlank()) {
            val driveResult = uploadToGoogleDriveAppData(appContext, token, payloadJson)
            if (driveResult) {
                val msgEn = "All $itemCount settings backed up to Google Drive AppData & Android Backup."
                val msgKo = "앱 설정 ${itemCount}개 항목이 Google Drive 및 Android 클라우드에 백업되었습니다."
                prefs.edit()
                    .putBoolean(KEY_HAS_DRIVE_ACCESS, true)
                    .putString(KEY_LAST_STATUS, CloudSyncStatus.SYNCED_GOOGLE_DRIVE.name)
                    .putString(KEY_LAST_MSG_EN, msgEn)
                    .putString(KEY_LAST_MSG_KO, msgKo)
                    .apply()
                refreshState(appContext)
                return CloudBackupOpResult(
                    success = true,
                    backedUp = true,
                    usedGoogleDrive = true,
                    messageEn = msgEn,
                    messageKo = msgKo
                )
            }
        }

        val msgEn = "All $itemCount settings backed up to Google Account ($email) via Android Cloud Backup."
        val msgKo = "앱 설정 ${itemCount}개 항목이 Google 계정($email)으로 백업되었습니다."
        prefs.edit()
            .putString(KEY_LAST_STATUS, CloudSyncStatus.ANDROID_BACKUP_READY.name)
            .putString(KEY_LAST_MSG_EN, msgEn)
            .putString(KEY_LAST_MSG_KO, msgKo)
            .apply()
        refreshState(appContext)
        return CloudBackupOpResult(
            success = true,
            backedUp = true,
            usedGoogleDrive = false,
            messageEn = msgEn,
            messageKo = msgKo
        )
    }

    /**
     * Restores BridgeGuard settings from Google Drive `appDataFolder` (when authorized)
     * or falls back to the stored Google-account cloud snapshot.
     */
    fun restoreFromCloud(
        context: Context,
        oauthToken: String? = cachedOAuthToken,
        emailOverride: String? = null
    ): CloudBackupOpResult {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val email = (emailOverride ?: prefs.getString(KEY_ACCOUNT_EMAIL, null))?.trim()
        if (email.isNullOrBlank()) {
            return CloudBackupOpResult(
                success = false,
                messageEn = "Please sign in with a Google account first.",
                messageKo = "먼저 Google 계정으로 로그인하세요."
            )
        }

        val token = oauthToken ?: cachedOAuthToken
        var usedDrive = false
        var jsonToRestore: String? = null

        if (!token.isNullOrBlank()) {
            val fromDrive = downloadFromGoogleDriveAppData(appContext, token)
            if (!fromDrive.isNullOrBlank()) {
                jsonToRestore = fromDrive
                usedDrive = true
            }
        }

        if (jsonToRestore.isNullOrBlank()) {
            jsonToRestore = prefs.getString(snapshotKey(email), null)
        }

        if (jsonToRestore.isNullOrBlank()) {
            return CloudBackupOpResult(
                success = false,
                restored = false,
                messageEn = "No existing cloud backup found for $email yet.",
                messageKo = "$email 계정에 저장된 기존 클라우드 백업이 아직 없습니다."
            )
        }

        val applied = applySettingsPayload(appContext, jsonToRestore)
        if (!applied) {
            return CloudBackupOpResult(
                success = false,
                restored = false,
                messageEn = "Cloud backup data could not be parsed.",
                messageKo = "클라우드 백업 데이터를 읽을 수 없습니다."
            )
        }

        val now = System.currentTimeMillis()
        val itemCount = countSettingsItems(appContext)
        val msgEn = if (usedDrive) {
            "Restored $itemCount settings from Google Drive for $email."
        } else {
            "Restored $itemCount settings from Google Cloud backup for $email."
        }
        val msgKo = if (usedDrive) {
            "$email 계정의 Google Drive 백업에서 ${itemCount}개 설정을 복원했습니다."
        } else {
            "$email 계정의 클라우드 백업에서 ${itemCount}개 설정을 복원했습니다."
        }

        prefs.edit()
            .putString(snapshotKey(email), jsonToRestore)
            .putLong(KEY_LAST_RESTORE_TS, now)
            .putInt(KEY_SETTINGS_COUNT, itemCount)
            .putBoolean(KEY_HAS_DRIVE_ACCESS, usedDrive || prefs.getBoolean(KEY_HAS_DRIVE_ACCESS, false))
            .putString(KEY_LAST_STATUS, CloudSyncStatus.RESTORED_FROM_CLOUD.name)
            .putString(KEY_LAST_MSG_EN, msgEn)
            .putString(KEY_LAST_MSG_KO, msgKo)
            .apply()
        refreshState(appContext)

        return CloudBackupOpResult(
            success = true,
            restored = true,
            usedGoogleDrive = usedDrive,
            messageEn = msgEn,
            messageKo = msgKo
        )
    }

    fun serializeSettingsPayload(context: Context, email: String, timestampMs: Long): String {
        val excluded = NotificationExclusionManager.getExcludedPackages(context).sorted()
        val lessons = LessonProgressManager.getCompletedLessonIds(context).sorted()
        return JSONObject().apply {
            put("schemaVersion", 1)
            put("accountEmail", email)
            put("backupTimestampMs", timestampMs)
            put("deviceModel", "${Build.MANUFACTURER} ${Build.MODEL}".trim())
            put("isKorean", VisaProfileManager.isKoreanLanguage(context))
            put("studentVisaCategory", VisaProfileManager.getVisaCategory(context).name)
            put("visaBoostEnabled", VisaProfileManager.isVisaBoostEnabled(context))
            put("safeLogsEnabled", VisaProfileManager.isSafeLogsEnabled(context))
            put("silentDedupEnabled", VisaProfileManager.isSilentDedupEnabled(context))
            put("officialCheckEnabled", VisaProfileManager.isOfficialCheckEnabled(context))
            put("linkApkShieldEnabled", VisaProfileManager.isLinkApkShieldEnabled(context))
            put("appScanEnabled", VisaProfileManager.isAppScanEnabled(context))
            put("excludedPackages", JSONArray(excluded))
            put("completedLessonIds", JSONArray(lessons))
        }.toString(2)
    }

    fun applySettingsPayload(context: Context, rawJson: String): Boolean {
        val obj = runCatching { JSONObject(rawJson) }.getOrNull() ?: return false
        isRestoringInternal = true
        return try {
            if (obj.has("isKorean")) {
                VisaProfileManager.setKoreanLanguage(context, obj.optBoolean("isKorean", false))
            }
            if (obj.has("studentVisaCategory")) {
                val visa = StudentVisaCategory.fromCode(obj.optString("studentVisaCategory"))
                VisaProfileManager.setVisaCategory(context, visa)
            }
            if (obj.has("visaBoostEnabled")) {
                VisaProfileManager.setVisaBoostEnabled(context, obj.optBoolean("visaBoostEnabled", true))
            }
            if (obj.has("safeLogsEnabled")) {
                VisaProfileManager.setSafeLogsEnabled(context, obj.optBoolean("safeLogsEnabled", true))
            }
            if (obj.has("silentDedupEnabled")) {
                VisaProfileManager.setSilentDedupEnabled(context, obj.optBoolean("silentDedupEnabled", true))
            }
            if (obj.has("officialCheckEnabled")) {
                VisaProfileManager.setOfficialCheckEnabled(context, obj.optBoolean("officialCheckEnabled", true))
            }
            if (obj.has("linkApkShieldEnabled")) {
                VisaProfileManager.setLinkApkShieldEnabled(context, obj.optBoolean("linkApkShieldEnabled", true))
            }
            if (obj.has("appScanEnabled")) {
                VisaProfileManager.setAppScanEnabled(context, obj.optBoolean("appScanEnabled", true))
            }
            obj.optJSONArray("excludedPackages")?.let { arr ->
                val pkgs = mutableSetOf<String>()
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { pkgs.add(it) }
                }
                NotificationExclusionManager.setExcludedPackages(context, pkgs)
            }
            obj.optJSONArray("completedLessonIds")?.let { arr ->
                val ids = mutableSetOf<String>()
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { ids.add(it) }
                }
                LessonProgressManager.setCompletedLessonIds(context, ids)
            }
            runCatching { BackupManager.dataChanged(context.packageName) }
            true
        } finally {
            isRestoringInternal = false
        }
    }

    fun countSettingsItems(context: Context): Int {
        // 8 core profile/shield/language toggles + excluded apps count + completed lessons count
        val excludedCount = NotificationExclusionManager.getExcludedPackages(context).size
        val lessonCount = LessonProgressManager.getCompletedLessonIds(context).size
        return 8 + excludedCount + lessonCount
    }

    private fun markDriveAccess(context: Context, hasAccess: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_HAS_DRIVE_ACCESS, hasAccess).apply()
        refreshState(context)
    }

    private fun snapshotKey(email: String): String =
        KEY_SNAPSHOT_PREFIX + email.trim().lowercase(Locale.ROOT)

    private fun postUiState(newState: GoogleAccountState) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            uiState = newState
        } else {
            Handler(Looper.getMainLooper()).post { uiState = newState }
        }
    }

    // ---- Google Drive AppData Folder REST v3 ----

    private fun findDriveBackupFileId(context: Context, token: String): String? {
        val q = URLEncoder.encode("name='$BACKUP_FILE_NAME' and trashed=false", "UTF-8")
        val endpoint = "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=$q&fields=files(id,name,modifiedTime)&orderBy=modifiedTime%20desc&pageSize=1"
        val body = httpGet(endpoint, token) ?: return null
        val files = runCatching { JSONObject(body).optJSONArray("files") }.getOrNull() ?: return null
        if (files.length() == 0) return null
        val fileId = files.optJSONObject(0)?.optString("id")?.takeIf { it.isNotBlank() }
        if (fileId != null) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_DRIVE_FILE_ID, fileId).apply()
        }
        return fileId
    }

    private fun downloadFromGoogleDriveAppData(context: Context, token: String): String? {
        val fileId = findDriveBackupFileId(context, token) ?: return null
        val endpoint = "https://www.googleapis.com/drive/v3/files/$fileId?alt=media"
        return httpGet(endpoint, token)
    }

    private fun uploadToGoogleDriveAppData(context: Context, token: String, payloadJson: String): Boolean {
        val existingId = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_DRIVE_FILE_ID, null)
            ?.takeIf { it.isNotBlank() }
            ?: findDriveBackupFileId(context, token)

        if (existingId != null) {
            val endpoint = "https://www.googleapis.com/upload/drive/v3/files/$existingId?uploadType=media"
            val updated = httpRequestWithBody("PATCH", endpoint, token, "application/json; charset=utf-8", payloadJson)
            if (updated != null) return true
        }

        // Create new file in hidden appDataFolder via multipart upload
        val boundary = "bridgeguard_boundary_${System.currentTimeMillis()}"
        val metadata = JSONObject().apply {
            put("name", BACKUP_FILE_NAME)
            put("parents", JSONArray(listOf("appDataFolder")))
        }.toString()
        val multipartBody = buildString {
            append("--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadata)
            append("\r\n--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(payloadJson)
            append("\r\n--$boundary--\r\n")
        }
        val endpoint = "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id"
        val resp = httpRequestWithBody(
            method = "POST",
            endpoint = endpoint,
            token = token,
            contentType = "multipart/related; boundary=$boundary",
            body = multipartBody
        ) ?: return false

        val createdId = runCatching { JSONObject(resp).optString("id") }.getOrNull()?.takeIf { it.isNotBlank() }
        if (createdId != null) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_DRIVE_FILE_ID, createdId).apply()
        }
        return true
    }

    private fun httpGet(endpoint: String, token: String): String? {
        return runCatching {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 8000
                setRequestProperty("Authorization", "Bearer $token")
            }
            try {
                if (conn.responseCode in 200..299) {
                    BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                } else {
                    if (conn.responseCode == 401) cachedOAuthToken = null
                    null
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun httpRequestWithBody(
        method: String,
        endpoint: String,
        token: String,
        contentType: String,
        body: String
    ): String? {
        return runCatching {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                doOutput = true
                connectTimeout = 6000
                readTimeout = 8000
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Content-Type", contentType)
            }
            try {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
                if (conn.responseCode in 200..299) {
                    BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                } else {
                    if (conn.responseCode == 401) cachedOAuthToken = null
                    null
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}
