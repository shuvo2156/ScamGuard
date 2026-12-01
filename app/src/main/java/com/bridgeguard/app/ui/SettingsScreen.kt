package com.bridgeguard.app.ui

import android.accounts.AccountManager
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bridgeguard.app.backup.CloudSyncStatus
import com.bridgeguard.app.backup.GoogleCloudBackupManager
import com.bridgeguard.app.domain.model.NotificationExclusionManager
import com.bridgeguard.app.domain.model.StudentVisaCategory
import com.bridgeguard.app.domain.model.VisaProfileManager
import com.bridgeguard.app.domain.repository.AlertRepository
import com.bridgeguard.app.domain.training.LessonProgressManager
import com.bridgeguard.app.service.BridgeGuardNotificationListenerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    isKorean: Boolean,
    onToggleLanguage: () -> Unit,
    activeVisa: StudentVisaCategory,
    onOpenVisaSelector: () -> Unit,
    isShieldActive: Boolean,
    hasPostNotificationPermission: Boolean,
    onOpenAiScan: () -> Unit,
    onRequestPostNotification: () -> Unit,
    onOpenSosGuide: () -> Unit,
    onOpenScanHistory: () -> Unit,
    settingsVersion: Int = 0,
    onSettingsRestored: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    val cloudState = GoogleCloudBackupManager.uiState
    LaunchedEffect(Unit) {
        GoogleCloudBackupManager.refreshState(context)
    }

    var visaBoost by remember { mutableStateOf(VisaProfileManager.isVisaBoostEnabled(context)) }
    var safeLogs by remember { mutableStateOf(VisaProfileManager.isSafeLogsEnabled(context)) }
    var excludedAppsCount by remember {
        mutableStateOf(NotificationExclusionManager.getExcludedPackages(context).size)
    }

    LaunchedEffect(settingsVersion) {
        visaBoost = VisaProfileManager.isVisaBoostEnabled(context)
        safeLogs = VisaProfileManager.isSafeLogsEnabled(context)
        excludedAppsCount = NotificationExclusionManager.getExcludedPackages(context).size
    }
    var isSyncingCloud by remember { mutableStateOf(false) }
    var pendingConsentEmail by remember { mutableStateOf<String?>(null) }
    var showFallbackAccountDialog by remember { mutableStateOf(false) }
    var fallbackEmailInput by remember { mutableStateOf("") }
    var fallbackEmailError by remember { mutableStateOf<String?>(null) }
    var showExcludedAppsDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showSourcesDialog by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    fun finishConnectAndSync(email: String, token: String?) {
        isSyncingCloud = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                GoogleCloudBackupManager.connectAndSyncAccount(context, email, token)
            }
            isSyncingCloud = false
            statusNotice = if (isKorean) result.messageKo else result.messageEn
            if (result.restored) {
                onSettingsRestored()
            }
        }
    }

    val driveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val email = pendingConsentEmail ?: return@rememberLauncherForActivityResult
        pendingConsentEmail = null
        if (res.resultCode == Activity.RESULT_OK && activity != null) {
            GoogleCloudBackupManager.requestDriveAccessToken(activity, email) { token, _ ->
                finishConnectAndSync(email, token)
            }
        } else {
            finishConnectAndSync(email, null)
        }
    }

    val googleAccountPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val email = res.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)?.trim()
            if (!email.isNullOrBlank()) {
                if (activity != null) {
                    isSyncingCloud = true
                    GoogleCloudBackupManager.requestDriveAccessToken(activity, email) { token, consentIntent ->
                        if (consentIntent != null) {
                            isSyncingCloud = false
                            pendingConsentEmail = email
                            driveConsentLauncher.launch(consentIntent)
                        } else {
                            finishConnectAndSync(email, token)
                        }
                    }
                } else {
                    finishConnectAndSync(email, null)
                }
            }
        }
    }

    fun startGoogleSignIn() {
        val pickerIntent = GoogleCloudBackupManager.buildGoogleAccountPickerIntent()
        val canResolve = pickerIntent.resolveActivity(context.packageManager) != null
        if (canResolve) {
            googleAccountPickerLauncher.launch(pickerIntent)
        } else {
            showFallbackAccountDialog = true
        }
    }

    if (showFallbackAccountDialog) {
        AlertDialog(
            onDismissRequest = {
                showFallbackAccountDialog = false
                fallbackEmailError = null
            },
            containerColor = BgColors.CardBg,
            title = {
                Text(
                    text = if (isKorean) "Google 계정 연결" else "Connect Google Account",
                    fontWeight = FontWeight.Bold,
                    color = BgColors.TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isKorean)
                            "이 기기에서 Google 계정 선택기를 열 수 없습니다. Google 이메일을 입력하여 백업 프로필을 연결하거나, 기기 설정에서 Google 계정을 추가할 수 있습니다."
                        else
                            "Google account picker is unavailable on this device. Enter your Gmail/Google address to connect cloud settings backup & restore, or add an account in Android Settings.",
                        fontSize = 12.sp,
                        color = BgColors.TextSecondary
                    )
                    OutlinedTextField(
                        value = fallbackEmailInput,
                        onValueChange = {
                            fallbackEmailInput = it
                            fallbackEmailError = null
                        },
                        singleLine = true,
                        placeholder = {
                            Text(text = "student@gmail.com", fontSize = 12.sp, color = BgColors.TextMuted)
                        },
                        colors = TextFieldDefaults.outlinedTextFieldColors(
                            textColor = BgColors.TextPrimary,
                            containerColor = BgColors.DeepBg,
                            focusedBorderColor = BgColors.Purple,
                            unfocusedBorderColor = BgColors.CardBorder,
                            cursorColor = BgColors.Purple
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!fallbackEmailError.isNullOrBlank()) {
                        Text(
                            text = fallbackEmailError!!,
                            fontSize = 11.sp,
                            color = BgColors.Red
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val email = fallbackEmailInput.trim()
                        if (email.contains("@") && email.contains(".")) {
                            showFallbackAccountDialog = false
                            fallbackEmailInput = ""
                            fallbackEmailError = null
                            finishConnectAndSync(email, null)
                        } else {
                            fallbackEmailError = if (isKorean) {
                                "유효한 Google 이메일 주소를 입력하세요."
                            } else {
                                "Please enter a valid Google email address."
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BgColors.Purple)
                ) {
                    Text(text = if (isKorean) "연결 및 복원" else "Connect & Sync", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showFallbackAccountDialog = false
                        fallbackEmailError = null
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_ADD_ACCOUNT).apply {
                                    putExtra(Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google"))
                                }
                            )
                        }
                    }
                ) {
                    Text(
                        text = if (isKorean) "기기 계정 추가" else "Add System Account",
                        color = Color(0xFF93C5FD)
                    )
                }
            }
        )
    }

    if (showExcludedAppsDialog) {
        ExcludedAppsDialog(
            isKorean = isKorean,
            onDismiss = {
                excludedAppsCount = NotificationExclusionManager.getExcludedPackages(context).size
                showExcludedAppsDialog = false
            },
            onChanged = {
                excludedAppsCount = NotificationExclusionManager.getExcludedPackages(context).size
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = BgColors.CardBg,
            title = {
                Text(
                    text = if (isKorean) "개인정보 및 온디바이스 보안" else "On-Device Data & Privacy",
                    fontWeight = FontWeight.Bold,
                    color = BgColors.TextPrimary
                )
            },
            text = {
                Text(
                    text = if (isKorean)
                        "BridgeGuard의 학생 비자 문맥 탐지 엔진, API 키 없는 온디바이스 AI 심층 분석, 파일 해시 스캐너, 공식 도메인 대조는 모두 스마트폰 내부에서 안전하게 동작하며 메시지가 외부로 유출되지 않습니다."
                    else
                        "BridgeGuard's student visa context engine, built-in API-free AI analyzer, APK/file inspector, and official domain registry run locally on your phone. Your messages stay private on-device.",
                    fontSize = 12.sp,
                    color = BgColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text(text = if (isKorean) "확인" else "Close", color = BgColors.Purple)
                }
            }
        )
    }

    if (showSourcesDialog) {
        AlertDialog(
            onDismissRequest = { showSourcesDialog = false },
            containerColor = BgColors.CardBg,
            title = {
                Text(
                    text = if (isKorean) "공식 출처 및 기관 데이터베이스" else "Official Data Sources & Registries",
                    fontWeight = FontWeight.Bold,
                    color = BgColors.TextPrimary
                )
            },
            text = {
                Text(
                    text = "• HiKorea / Korea Immigration (hikorea.go.kr, visa.go.kr, 1345)\n" +
                        "• Employment24 / MOEL Jobs (work24.go.kr, moel.go.kr, 1350)\n" +
                        "• Korea Post & Customs (epost.go.kr, unipass.customs.go.kr, 1588-1300)\n" +
                        "• Financial Supervisory Service (phishing.fss.or.kr, fine.fss.or.kr, 1332)\n" +
                        "• National Police Cyber Bureau (ecrm.police.go.kr, 112)\n" +
                        "• KISA Cyber Security Center (boho.or.kr, 118)\n" +
                        "• Korean Statutes: Immigration Control Act & Electronic Financial Transactions Act",
                    fontSize = 12.sp,
                    color = BgColors.TextSecondary,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showSourcesDialog = false }) {
                    Text(text = if (isKorean) "확인" else "Close", color = BgColors.Purple)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgColors.DeepBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        item {
            Text(
                text = if (isKorean) "설정" else "Settings",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = BgColors.TextPrimary
            )
        }

        if (!statusNotice.isNullOrBlank()) {
            item {
                DarkCard(containerColor = BgColors.GreenDark, borderColor = BgColors.GreenBorder) {
                    Text(text = statusNotice!!, fontSize = 12.sp, color = BgColors.Green)
                }
            }
        }

        // Google Account & Cloud Backup
        item {
            SectionHeader(if (isKorean) "Google 로그인 및 클라우드 백업" else "Google Account & Cloud Backup")
            DarkCard(
                borderColor = if (cloudState.isSignedIn) BgColors.Purple.copy(alpha = 0.55f) else BgColors.CardBorder
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (cloudState.isSignedIn) Color(0xFF1A2B4C) else Color(0xFF20283D))
                            .border(
                                1.dp,
                                if (cloudState.isSignedIn) Color(0xFF60A5FA) else BgColors.CardBorder,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "G",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (cloudState.isSignedIn) Color(0xFF93C5FD) else BgColors.TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (cloudState.isSignedIn) {
                                cloudState.email ?: "Google Account"
                            } else {
                                if (isKorean) "Google 계정으로 로그인" else "Sign in with Google"
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.TextPrimary
                        )
                        Text(
                            text = if (cloudState.isSignedIn) {
                                if (isKorean) cloudState.syncStatus.labelKo else cloudState.syncStatus.labelEn
                            } else {
                                if (isKorean)
                                    "모든 앱 설정을 Google 클라우드에 자동 백업 및 복원"
                                else
                                    "Auto-backup & restore all app settings to Google Cloud"
                            },
                            fontSize = 11.sp,
                            color = if (cloudState.isSignedIn) BgColors.Green else BgColors.TextSecondary
                        )
                    }
                    if (isSyncingCloud) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = BgColors.Purple,
                            strokeWidth = 2.dp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                if (!cloudState.isSignedIn) {
                    Button(
                        onClick = { startGoogleSignIn() },
                        enabled = !isSyncingCloud,
                        colors = ButtonDefaults.buttonColors(containerColor = BgColors.Purple),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isKorean) "G  Google로 로그인 및 설정 복원" else "G  Sign in with Google",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { startGoogleSignIn() },
                            enabled = !isSyncingCloud,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (isKorean) "계정 전환" else "Switch Account",
                                fontSize = 11.sp,
                                color = BgColors.TextPrimary
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                GoogleCloudBackupManager.signOut(context)
                                statusNotice = if (isKorean) "Google 계정 로그아웃 완료" else "Signed out of Google account."
                            },
                            enabled = !isSyncingCloud,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (isKorean) "로그아웃" else "Sign Out",
                                fontSize = 11.sp,
                                color = BgColors.Red
                            )
                        }
                    }
                }

                SettingsDivider()

                // Backup Information Summary
                Text(
                    text = if (isKorean) "백업 정보 (Backup Information)" else "Backup Information",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.Purple
                )
                Spacer(modifier = Modifier.height(6.dp))
                BackupInfoRow(
                    label = if (isKorean) "마지막 클라우드 백업" else "Last Cloud Backup",
                    value = formatBackupTimestamp(cloudState.lastBackupTimestampMs, isKorean)
                )
                BackupInfoRow(
                    label = if (isKorean) "마지막 설정 복원" else "Last Restored",
                    value = formatBackupTimestamp(cloudState.lastRestoreTimestampMs, isKorean)
                )
                BackupInfoRow(
                    label = if (isKorean) "백업 포함 항목" else "Backed-Up Settings",
                    value = if (isKorean)
                        "비자(${activeVisa.code}) · 언어 · 방패 설정 · 제외 앱 ${excludedAppsCount}개 · 총 ${cloudState.backedUpSettingsCount}항목"
                    else
                        "Visa (${activeVisa.code}) · Language · Shields · $excludedAppsCount Excluded · ${cloudState.backedUpSettingsCount} items"
                )
                BackupInfoRow(
                    label = if (isKorean) "백업 저장소" else "Cloud Storage",
                    value = if (cloudState.hasDriveAccess)
                        "Google Drive AppData + Android Auto Backup"
                    else
                        "Google Account + Android Auto Backup"
                )

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isKorean) cloudState.lastMessageKo else cloudState.lastMessageEn,
                    fontSize = 11.sp,
                    color = BgColors.TextSecondary,
                    lineHeight = 15.sp
                )

                SettingsDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isKorean) "설정 변경 시 자동 클라우드 백업" else "Auto Cloud Backup",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.TextPrimary
                        )
                        Text(
                            text = if (isKorean)
                                "비자, 언어, 보호 옵션, 제외 앱 변경 시 자동 저장"
                            else
                                "Automatically back up whenever any app setting changes",
                            fontSize = 11.sp,
                            color = BgColors.TextSecondary
                        )
                    }
                    Switch(
                        checked = cloudState.autoBackupEnabled,
                        onCheckedChange = { GoogleCloudBackupManager.setAutoBackupEnabled(context, it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BgColors.Purple)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isKorean) "Google 계정 연결 시 자동 복원" else "Auto-Restore on Account Connect",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.TextPrimary
                        )
                        Text(
                            text = if (isKorean)
                                "새 기기나 재로그인 시 클라우드 설정 즉시 복원"
                            else
                                "Automatically restore settings when Google account connects",
                            fontSize = 11.sp,
                            color = BgColors.TextSecondary
                        )
                    }
                    Switch(
                        checked = cloudState.autoRestoreOnLogin,
                        onCheckedChange = { GoogleCloudBackupManager.setAutoRestoreOnLogin(context, it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BgColors.Purple)
                    )
                }

                if (cloudState.isSignedIn) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                isSyncingCloud = true
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        GoogleCloudBackupManager.backupToCloud(context)
                                    }
                                    isSyncingCloud = false
                                    statusNotice = if (isKorean) res.messageKo else res.messageEn
                                }
                            },
                            enabled = !isSyncingCloud,
                            colors = ButtonDefaults.buttonColors(containerColor = BgColors.Purple),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (isKorean) "지금 백업" else "Back Up Now",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                isSyncingCloud = true
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        GoogleCloudBackupManager.restoreFromCloud(context)
                                    }
                                    isSyncingCloud = false
                                    statusNotice = if (isKorean) res.messageKo else res.messageEn
                                    if (res.restored) {
                                        onSettingsRestored()
                                    }
                                }
                            },
                            enabled = !isSyncingCloud,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (isKorean) "클라우드 복원" else "Restore Backup",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF93C5FD)
                            )
                        }
                    }
                }
            }
        }

        // Language
        item {
            SectionHeader(if (isKorean) "언어" else "Language")
            DarkCard {
                SettingsRow(
                    icon = BgIcons.Sparkle,
                    iconBg = Color(0xFF1F2740),
                    iconTint = Color(0xFFA5B4FC),
                    title = if (isKorean) "앱 언어 (App Language)" else "App Language",
                    subtitle = if (isKorean) "한국어 (탭하여 English로 전환)" else "English (Tap to switch to 한국어)",
                    trailing = "⇄",
                    onClick = onToggleLanguage
                )
            }
        }

        // Student Visa & AI
        item {
            SectionHeader(if (isKorean) "비자 프로파일 및 AI" else "Visa Context & AI")
            DarkCard {
                SettingsRow(
                    icon = BgIcons.VisaId,
                    iconBg = Color(0xFF261E45),
                    iconTint = Color(0xFFC4B5FD),
                    title = if (isKorean) "학생 비자 유형" else "Student Visa Category",
                    subtitle = if (isKorean) activeVisa.titleKo else activeVisa.titleEn,
                    trailing = "↗",
                    onClick = onOpenVisaSelector
                )
                SettingsDivider()
                SettingsRow(
                    icon = BgIcons.Sparkle,
                    iconBg = Color(0xFF2B2040),
                    iconTint = BgColors.Purple,
                    title = if (isKorean) "온디바이스 AI 스캐너" else "On-Device AI Assistant",
                    subtitle = if (isKorean) {
                        "API 키 없이 자동 활성화됨 — 탭하여 AI 스캔 열기"
                    } else {
                        "Active without API key — tap to open AI Scan"
                    },
                    trailing = "↗",
                    onClick = onOpenAiScan
                )
            }
        }

        // Permissions We Use
        item {
            SectionHeader(if (isKorean) "사용 권한" else "Permissions We Use")
            DarkCard {
                SettingsRow(
                    icon = BgIcons.Bell,
                    iconBg = Color(0xFF2A2215),
                    iconTint = Color(0xFFFBBF24),
                    title = if (isKorean) "알림 접근 권한 (Notification Access)" else "Notification Access",
                    subtitle = if (isShieldActive) {
                        if (isKorean) "허용됨 — 실시간 메신저/SMS 스캔 중" else "Granted — scanning SMS & messaging notifications"
                    } else {
                        if (isKorean) "비활성 — 탭하여 안드로이드 설정에서 허용" else "Disabled — tap to enable in Android settings"
                    },
                    trailing = "↗",
                    onClick = { BridgeGuardNotificationListenerService.openPermissionSettings(context) }
                )
                SettingsDivider()
                SettingsRow(
                    icon = BgIcons.Message,
                    iconBg = Color(0xFF1B2B23),
                    iconTint = BgColors.Green,
                    title = if (isKorean) "경고 팝업 알림 권한" else "Warning Popup Notifications",
                    subtitle = if (hasPostNotificationPermission) {
                        if (isKorean) "허용됨 — 위험 탐지 시 즉시 팝업" else "Granted — heads-up scam warnings active"
                    } else {
                        if (isKorean) "미허용 — 탭하여 권한 요청" else "Needed on Android 13+ for heads-up alerts"
                    },
                    trailing = "↗",
                    onClick = onRequestPostNotification
                )
                SettingsDivider()
                SettingsRow(
                    icon = BgIcons.Settings,
                    iconBg = Color(0xFF1F2638),
                    iconTint = BgColors.TextSecondary,
                    title = if (isKorean) "시스템 앱 권한 관리" else "Manage Permissions",
                    subtitle = if (isKorean) "안드로이드 시스템 설정에서 검토" else "Review or revoke in system settings",
                    trailing = "↗",
                    onClick = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    }
                )
            }
        }

        // Protection Behavior
        item {
            SectionHeader(if (isKorean) "문맥 탐지 및 로그" else "Detection & Logging")
            DarkCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconBadge(icon = BgIcons.VisaId, bgColor = Color(0xFF221E3D), tint = Color(0xFFA78BFA), sizeDp = 36)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isKorean) "비자 문맥 위험 가중치" else "Visa-Context Risk Boost",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.TextPrimary
                        )
                        Text(
                            text = if (isKorean) "${activeVisa.code} 규정 기반 탐지 활성화" else "Adapt severity for ${activeVisa.code} visa rules",
                            fontSize = 11.sp,
                            color = BgColors.TextSecondary
                        )
                    }
                    Switch(
                        checked = visaBoost,
                        onCheckedChange = {
                            visaBoost = it
                            VisaProfileManager.setVisaBoostEnabled(context, it)
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BgColors.Purple)
                    )
                }
                SettingsDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconBadge(icon = BgIcons.ShieldPulse, bgColor = Color(0xFF1D273B), tint = BgColors.Blue, sizeDp = 36)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isKorean) "정상 메시지도 기록 저장" else "Record Safe Messages",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.TextPrimary
                        )
                        Text(
                            text = if (isKorean) "실시간 스캔 투명성 유지" else "Keep safe notifications in history feed",
                            fontSize = 11.sp,
                            color = BgColors.TextSecondary
                        )
                    }
                    Switch(
                        checked = safeLogs,
                        onCheckedChange = {
                            safeLogs = it
                            VisaProfileManager.setSafeLogsEnabled(context, it)
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BgColors.Purple)
                    )
                }
                SettingsDivider()
                SettingsRow(
                    icon = BgIcons.Settings,
                    iconBg = Color(0xFF1F2740),
                    iconTint = Color(0xFFA5B4FC),
                    title = if (isKorean) "알림 스캔 제외 앱 (허용 목록)" else "Excluded Apps (Allowlist)",
                    subtitle = if (isKorean)
                        "카메라·모니터링 등 스캔 제외 앱 ${excludedAppsCount}개 선택됨"
                    else
                        "$excludedAppsCount apps (e.g. camera/monitoring) ignored",
                    trailing = "↗",
                    onClick = { showExcludedAppsDialog = true }
                )
            }
        }

        // Data & Privacy
        item {
            SectionHeader(if (isKorean) "데이터 및 개인정보" else "Data & Privacy")
            DarkCard {
                SettingsRow(
                    icon = BgIcons.ShieldCheck,
                    iconBg = Color(0xFF1D2338),
                    iconTint = BgColors.Purple,
                    title = if (isKorean) "개인정보 처리방침" else "Privacy Policy",
                    subtitle = if (isKorean) "기기 내 오프라인 데이터 처리 안내" else "How your data is handled on-device",
                    trailing = "↗",
                    onClick = { showPrivacyDialog = true }
                )
                SettingsDivider()
                SettingsRow(
                    icon = BgIcons.Graduation,
                    iconBg = Color(0xFF152922),
                    iconTint = BgColors.Green,
                    title = if (isKorean) "사기 탐지 레슨 진행 초기화" else "Reset Lesson Progress",
                    subtitle = if (isKorean) "완료한 레슨 기록 초기화" else "Clear completed Scam Academy lessons",
                    trailing = "↺",
                    onClick = {
                        LessonProgressManager.resetProgress(context)
                        statusNotice = if (isKorean) "레슨 학습 기록이 초기화되었습니다." else "Lesson progress has been reset."
                    }
                )
                SettingsDivider()
                SettingsRow(
                    icon = BgIcons.Trash,
                    iconBg = Color(0xFF231D3A),
                    iconTint = BgColors.Purple,
                    title = if (isKorean) "검사 기록 관리 (개별 삭제)" else "Manage Scan History",
                    subtitle = if (isKorean)
                        "${AlertRepository.totalScannedCount}건 기록됨 — 항목별 확인 및 삭제"
                    else
                        "${AlertRepository.totalScannedCount} scans recorded — review or delete individually",
                    trailing = "↗",
                    onClick = onOpenScanHistory
                )
            }
        }

        // Support
        item {
            SectionHeader(if (isKorean) "지원 및 출처" else "Support")
            DarkCard {
                SettingsRow(
                    icon = BgIcons.AlertTriangle,
                    iconBg = Color(0xFF2A1820),
                    iconTint = BgColors.Red,
                    title = if (isKorean) "10분 골든타임 & 신고 전화" else "SOS Protocol & Helplines",
                    subtitle = if (isKorean) "112, 1332, 1345, 118 바로 연결" else "Emergency guide for 112, 1332, 1345, 118",
                    trailing = "↗",
                    onClick = onOpenSosGuide
                )
                SettingsDivider()
                SettingsRow(
                    icon = BgIcons.Bulb,
                    iconBg = Color(0xFF2B2214),
                    iconTint = Color(0xFFFBBF24),
                    title = if (isKorean) "공식 레퍼런스 데이터 출처" else "Data Sources",
                    subtitle = if (isKorean) "탐지 엔진 및 한국 정부 포털 목록" else "Detection engines & Korean official portals",
                    trailing = "↗",
                    onClick = { showSourcesDialog = true }
                )
            }
        }

        // About
        item {
            SectionHeader(if (isKorean) "정보" else "About")
            DarkCard {
                SettingsRow(
                    icon = BgIcons.ShieldCheck,
                    iconBg = Color(0xFF1D243C),
                    iconTint = BgColors.Purple,
                    title = "BridgeGuard",
                    subtitle = if (isKorean)
                        "v2.0 — 유학생 비자 문맥 기반 사기 방어"
                    else
                        "v2.0 — Student Visa Context Scam Protection",
                    trailing = "",
                    onClick = {}
                )
                SettingsDivider()
                SettingsRow(
                    icon = BgIcons.Lock,
                    iconBg = Color(0xFF122921),
                    iconTint = BgColors.Green,
                    title = if (isKorean) "온디바이스 분석" else "On-Device Analysis",
                    subtitle = if (isKorean)
                        "오프라인 탐지 작동 — 메시지가 휴대폰에 안전하게 유지됩니다"
                    else
                        "Scam detection runs offline — your messages stay on your phone",
                    trailing = "",
                    onClick = {}
                )
            }
        }
    }
}

@Composable
private fun BackupInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = BgColors.TextSecondary,
            modifier = Modifier.weight(0.9f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = BgColors.TextPrimary,
            modifier = Modifier.weight(1.2f)
        )
    }
}

private fun formatBackupTimestamp(ts: Long, isKorean: Boolean): String {
    if (ts <= 0L) return if (isKorean) "기록 없음" else "Never"
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    return fmt.format(Date(ts))
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = BgColors.TextSecondary,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsDivider() {
    Divider(
        color = Color.White.copy(alpha = 0.06f),
        modifier = Modifier.padding(vertical = 10.dp)
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    trailing: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon = icon, bgColor = iconBg, tint = iconTint, sizeDp = 36)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = BgColors.TextPrimary
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = BgColors.TextSecondary
            )
        }
        if (trailing.isNotBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailing,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = BgColors.TextMuted
            )
        }
    }
}
