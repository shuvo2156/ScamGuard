package com.bridgeguard.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bridgeguard.app.domain.model.NotificationExclusionManager
import com.bridgeguard.app.domain.model.StudentVisaCategory
import com.bridgeguard.app.domain.model.VisaProfileManager
import com.bridgeguard.app.service.BridgeGuardNotificationListenerService

@Composable
fun ProtectScreen(
    isKorean: Boolean,
    isShieldActive: Boolean,
    hasPostNotificationPermission: Boolean,
    activeVisa: StudentVisaCategory,
    onRequestPostNotification: () -> Unit,
    onOpenVisaSelector: () -> Unit,
    onOpenSosGuide: () -> Unit,
    onRefreshShieldStatus: () -> Unit
) {
    val context = LocalContext.current
    var appScanEnabled by remember { mutableStateOf(VisaProfileManager.isAppScanEnabled(context)) }
    var visaBoostEnabled by remember { mutableStateOf(VisaProfileManager.isVisaBoostEnabled(context)) }
    var officialCheckEnabled by remember { mutableStateOf(VisaProfileManager.isOfficialCheckEnabled(context)) }
    var linkApkShield by remember { mutableStateOf(VisaProfileManager.isLinkApkShieldEnabled(context)) }
    var silentDedup by remember { mutableStateOf(VisaProfileManager.isSilentDedupEnabled(context)) }
    var safeLogsEnabled by remember { mutableStateOf(VisaProfileManager.isSafeLogsEnabled(context)) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showExcludedAppsDialog by remember { mutableStateOf(false) }
    var excludedAppsCount by remember {
        mutableStateOf(NotificationExclusionManager.getExcludedPackages(context).size)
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

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = BgColors.CardBg,
            title = {
                Text(
                    text = if (isKorean) "실시간 보호 작동 원리" else "How Real-Time Shield Works",
                    fontWeight = FontWeight.Bold,
                    color = BgColors.TextPrimary
                )
            },
            text = {
                Text(
                    text = if (isKorean)
                        "BridgeGuard는 알림 수신 즉시 기기 내부에서 학생 비자 문맥(${activeVisa.code})과 공식 기관 도메인(.go.kr)을 대조합니다. 어떠한 메시지도 외부 서버로 자동 전송되지 않습니다."
                    else
                        "BridgeGuard inspects incoming notifications directly on your device using your active student visa profile (${activeVisa.code}) and Korea's official .go.kr registry. No message ever leaves your phone automatically.",
                    fontSize = 12.sp,
                    color = BgColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text(text = if (isKorean) "확인" else "Got it", color = BgColors.Purple)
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
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isKorean) "실시간 보호" else "Live Protection",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.TextPrimary
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .border(1.5.dp, BgColors.TextSecondary, RoundedCornerShape(15.dp))
                        .clickable { showInfoDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "i", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BgColors.TextSecondary)
                }
            }
        }

        // Purple-Blue Gradient Hero Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(BgColors.PurpleGradient)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = BgIcons.ShieldPulse,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (isKorean) "실시간 사기 방패" else "Real-Time Scam Shield",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isKorean)
                        "SMS, 카카오톡, WhatsApp 알림 및 비자 사칭 위협을 수신 즉시 검사합니다"
                    else
                        "SMS, KakaoTalk, WhatsApp & visa-targeted threats are checked the moment they appear",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.25f))
                        .clickable {
                            if (!isShieldActive) BridgeGuardNotificationListenerService.openPermissionSettings(context)
                            else {
                                BridgeGuardNotificationListenerService.rebindService(context)
                                onRefreshShieldStatus()
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isShieldActive) {
                            if (isKorean) "전체 실시간 보호 활성화됨" else "Full protection active"
                        } else {
                            if (isKorean) "알림 접근 권한 켜기" else "Enable Notification Access"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isShieldActive) Color(0xFF86EFAC) else Color(0xFFFCA5A5)
                    )
                }
            }
        }

        // Active Student Visa Context Card
        item {
            DarkCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(
                        icon = BgIcons.VisaId,
                        bgColor = BgColors.Purple.copy(alpha = 0.2f),
                        tint = Color(0xFFC4B5FD),
                        sizeDp = 36
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isKorean)
                            "활성 비자: ${activeVisa.titleKo}"
                        else
                            "Active Context: ${activeVisa.titleEn}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = BgColors.TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isKorean) activeVisa.workRuleSummaryKo else activeVisa.workRuleSummaryEn,
                    fontSize = 12.sp,
                    color = BgColors.TextSecondary,
                    lineHeight = 17.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onOpenVisaSelector,
                    colors = ButtonDefaults.buttonColors(containerColor = BgColors.Purple),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isKorean) "학생 비자 유형 변경하기" else "Switch Visa Category",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // Toggle Cards
        item {
            ProtectionToggleCard(
                icon = BgIcons.Message,
                iconBg = Color(0xFF1E2945),
                iconTint = Color(0xFF818CF8),
                title = if (isKorean) "알림 접근 권한 (SMS · 메신저)" else "SMS & Notification Access",
                description = if (isKorean)
                    "SMS, 카카오톡, WhatsApp 알림을 실시간 분석합니다. 안드로이드 알림 접근 권한이 필요합니다."
                else
                    "Scans SMS and messenger notifications instantly for scam patterns. Needs Notification Access.",
                checked = isShieldActive,
                onCheckedChange = {
                    BridgeGuardNotificationListenerService.openPermissionSettings(context)
                }
            )
        }

        if (!hasPostNotificationPermission) {
            item {
                ProtectionToggleCard(
                    icon = BgIcons.Bell,
                    iconBg = Color(0xFF312412),
                    iconTint = BgColors.Orange,
                    title = if (isKorean) "헤드업 경고 팝업 허용" else "Heads-up Warning Popup",
                    description = if (isKorean)
                        "위험 메시지 감지 시 즉시 화면 상단에 경고 알림을 띄우려면 권한을 허용하세요."
                    else
                        "Allow notification popups so BridgeGuard can alert you the instant a scam arrives.",
                    checked = false,
                    onCheckedChange = { onRequestPostNotification() }
                )
            }
        }

        item {
            ProtectionToggleCard(
                icon = BgIcons.VisaId,
                iconBg = Color(0xFF231D42),
                iconTint = Color(0xFFC4B5FD),
                title = if (isKorean) "비자 문맥 맞춤 위험 탐지" else "Visa-Context Risk Boost",
                description = if (isKorean)
                    "${activeVisa.code} 학생 비자 규정(불법 알바, 입국 6개월 제한, 스폰서 사기)을 반영해 위험도를 정밀 판별합니다."
                else
                    "Elevates risk when a message violates ${activeVisa.code} rules (unauthorized work, fake sponsorship, ARC threats).",
                checked = visaBoostEnabled,
                onCheckedChange = {
                    visaBoostEnabled = it
                    VisaProfileManager.setVisaBoostEnabled(context, it)
                }
            )
        }

        item {
            ProtectionToggleCard(
                icon = BgIcons.Bell,
                iconBg = Color(0xFF2C2214),
                iconTint = Color(0xFFFBBF24),
                title = if (isKorean) "앱 알림 실시간 스캔" else "App Notification Scan",
                description = if (isKorean)
                    "Gmail, WhatsApp, 카카오톡, Telegram 등 메신저 알림을 실시간 검사합니다."
                else
                    "Scans Gmail, WhatsApp, KakaoTalk, Telegram & other messaging notifications.",
                checked = appScanEnabled,
                onCheckedChange = {
                    appScanEnabled = it
                    VisaProfileManager.setAppScanEnabled(context, it)
                }
            )
        }

        item {
            DarkCard(onClick = { showExcludedAppsDialog = true }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconBadge(
                        icon = BgIcons.Settings,
                        bgColor = Color(0xFF1F2740),
                        tint = Color(0xFFA5B4FC),
                        sizeDp = 40
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isKorean) "스캔 제외 앱 (허용 목록)" else "Excluded Apps (Allowlist)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isKorean)
                                "카메라·CCTV·모니터링 등 사기 탐지에서 제외할 앱 선택 (${excludedAppsCount}개 제외됨)"
                            else
                                "Choose apps like camera or monitoring apps to ignore ($excludedAppsCount excluded)",
                            fontSize = 11.sp,
                            color = BgColors.TextSecondary,
                            lineHeight = 15.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isKorean) "관리 ›" else "Manage ›",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BgColors.Purple
                    )
                }
            }
        }

        item {
            DarkCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconBadge(
                        icon = BgIcons.Link,
                        bgColor = Color(0xFF1A2A3E),
                        tint = BgColors.Blue,
                        sizeDp = 40
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isKorean) "실시간 URL 링크 가로채기" else "Real-Time Link Interceptor",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isKorean)
                                "외부 링크가 브라우저에서 열리기 전에 가로채 공식 보안 레지스트리로 먼저 검증합니다."
                            else
                                "Intercepts incoming http/https links and validates them against the secure registry before opening.",
                            fontSize = 11.sp,
                            color = BgColors.TextSecondary,
                            lineHeight = 15.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                        } else {
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                        }
                        runCatching { context.startActivity(intent) }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isKorean) "기본 링크 검사 앱 설정 열기 ↗" else "Configure Default Link Handler ↗",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF93C5FD)
                    )
                }
            }
        }

        item {
            ProtectionToggleCard(
                icon = BgIcons.ShieldCheck,
                iconBg = Color(0xFF102A22),
                iconTint = BgColors.Green,
                title = if (isKorean) "공식 기관 도메인 레지스트리 대조" else "Official Registry Verification",
                description = if (isKorean)
                    ".go.kr, .ac.kr, 공인 은행 및 택배사 도메인 여부를 자동 대조하고 공식 포털 링크를 제공합니다."
                else
                    "Cross-checks links against Korea's .go.kr, .ac.kr, bank & courier allowlists.",
                checked = officialCheckEnabled,
                onCheckedChange = {
                    officialCheckEnabled = it
                    VisaProfileManager.setOfficialCheckEnabled(context, it)
                }
            )
        }

        item {
            ProtectionToggleCard(
                icon = BgIcons.Link,
                iconBg = Color(0xFF2D161C),
                iconTint = BgColors.Red,
                title = if (isKorean) "가짜 링크 · APK 방패" else "Fake Link & APK Shield",
                description = if (isKorean)
                    "단축 URL, 유사 브랜드 사칭(copunggo 등), 악성 .apk 설치 유도 링크를 차단 경고합니다."
                else
                    "Detects shortened URLs, typo-squatted brand domains, and malicious .apk downloads.",
                checked = linkApkShield,
                onCheckedChange = {
                    linkApkShield = it
                    VisaProfileManager.setLinkApkShieldEnabled(context, it)
                }
            )
        }

        item {
            ProtectionToggleCard(
                icon = BgIcons.AlertTriangle,
                iconBg = Color(0xFF281720),
                iconTint = Color(0xFFF87171),
                title = if (isKorean) "중복 알림 자동 억제" else "Silent Duplicate Quarantine",
                description = if (isKorean)
                    "메신저 앱이 같은 알림을 여러 번 재게시할 때 중복 경고를 자동으로 억제합니다."
                else
                    "Collapses re-posted chat notifications so one scam message triggers only one alert.",
                checked = silentDedup,
                onCheckedChange = {
                    silentDedup = it
                    VisaProfileManager.setSilentDedupEnabled(context, it)
                }
            )
        }

        item {
            ProtectionToggleCard(
                icon = BgIcons.ShieldPulse,
                iconBg = Color(0xFF1C2333),
                iconTint = BgColors.TextSecondary,
                title = if (isKorean) "안전 메시지도 기록에 저장" else "Log Safe Messages Too",
                description = if (isKorean)
                    "정상(Safe) 메시지도 검사 기록 피드에 남겨 실시간 스캔 여부를 투명하게 확인합니다."
                else
                    "Record safe messages in your scan history so you can verify live scanning is working.",
                checked = safeLogsEnabled,
                onCheckedChange = {
                    safeLogsEnabled = it
                    VisaProfileManager.setSafeLogsEnabled(context, it)
                }
            )
        }

        // Bottom Green Emergency Support Card
        item {
            DarkCard(
                containerColor = BgColors.GreenDark,
                borderColor = BgColors.GreenBorder,
                onClick = onOpenSosGuide
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(
                        icon = BgIcons.ShieldCheck,
                        bgColor = BgColors.Green.copy(alpha = 0.2f),
                        tint = BgColors.Green,
                        sizeDp = 42
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isKorean) "긴급 신고 및 유학생 지원" else "Korean Emergency & Student Support",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isKorean)
                                "112 경찰 · 1332 금감원 · 1345 출입국 · 118 KISA"
                            else
                                "112 Police · 1332 FSS · 1345 Immigration · 118 KISA",
                            fontSize = 12.sp,
                            color = BgColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isKorean) "10분 골든타임 대응 보기 →" else "See 10-minute SOS protocol →",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.Green
                        )
                    }
                }
            }
        }

        // Privacy Footer
        item {
            DarkCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = BgIcons.Lock,
                        contentDescription = null,
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isKorean)
                            "모든 분석은 오프라인 비자-문맥 엔진으로 기기 내에서만 실행되며 메시지 내용은 외부로 유출되지 않습니다."
                        else
                            "All analysis runs on-device with the offline visa-context engine — message contents never leave your phone unless you tap Gemini AI.",
                        fontSize = 11.sp,
                        color = BgColors.TextSecondary,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ProtectionToggleCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    DarkCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(icon = icon, bgColor = iconBg, tint = iconTint, sizeDp = 40)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    fontSize = 11.sp,
                    color = BgColors.TextSecondary,
                    lineHeight = 15.sp
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = BgColors.Purple,
                    uncheckedThumbColor = BgColors.TextSecondary,
                    uncheckedTrackColor = BgColors.CardBgAlt,
                    uncheckedBorderColor = BgColors.CardBorder
                )
            )
        }
    }
}
