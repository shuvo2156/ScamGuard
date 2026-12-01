package com.bridgeguard.app.ui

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bridgeguard.app.backup.GoogleCloudBackupManager
import com.bridgeguard.app.domain.model.InterceptedAlert
import com.bridgeguard.app.domain.model.MessageClassification
import com.bridgeguard.app.domain.model.StudentVisaCategory
import com.bridgeguard.app.domain.repository.AlertRepository
import com.bridgeguard.app.domain.training.LessonProgressManager
import com.bridgeguard.app.domain.training.TrainingRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    isKorean: Boolean,
    isShieldActive: Boolean,
    hasPostNotificationPermission: Boolean,
    activeVisa: StudentVisaCategory,
    onOpenVisaSelector: () -> Unit,
    onNavigateToProtect: () -> Unit,
    onNavigateToScan: (Int) -> Unit,
    onNavigateToLessons: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onOpenAiScan: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onSelectAlert: (InterceptedAlert) -> Unit
) {
    val context = LocalContext.current
    val cloudState = GoogleCloudBackupManager.uiState
    val totalScans = AlertRepository.totalScannedCount
    val threatsCount = AlertRepository.alerts.size
    val safePct = if (totalScans > 0) (((totalScans - threatsCount).coerceAtLeast(0)) * 100) / totalScans else 100
    val completedLessons = LessonProgressManager.getCompletedLessonIds(context).size
    val totalLessons = TrainingRepository.lessons.size

    // Security score (0-100): reflects active shield, notification permission & visa context setup
    val securityScore = buildScore(isShieldActive, hasPostNotificationPermission, activeVisa)
    val greeting = timeGreeting(isKorean)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgColors.DeepBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = greeting,
                        fontSize = 13.sp,
                        color = BgColors.TextSecondary
                    )
                    Text(
                        text = if (isKorean) "안전하게 보호 중" else "Stay safe",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = BgColors.TextPrimary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (cloudState.isSignedIn) Color(0xFF14243D) else BgColors.CardBgAlt)
                            .border(
                                1.dp,
                                if (cloudState.isSignedIn) Color(0xFF60A5FA).copy(alpha = 0.6f) else BgColors.CardBorder,
                                RoundedCornerShape(20.dp)
                            )
                            .clickable { onOpenSettings() }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (cloudState.isSignedIn) {
                                if (isKorean) "G 백업됨" else "G Synced"
                            } else {
                                if (isKorean) "G 로그인" else "G Sign in"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (cloudState.isSignedIn) Color(0xFF93C5FD) else BgColors.TextSecondary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(BgColors.CardBgAlt)
                            .border(1.dp, BgColors.Purple.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                            .clickable { onOpenVisaSelector() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "🎓 ${activeVisa.code}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD8B4FE)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(BgColors.PurpleGradient)
                            .clickable { onNavigateToProtect() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = BgIcons.ShieldCheck,
                            contentDescription = "Protection",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Security Score Hero Card
        item {
            val scoreColor = if (isShieldActive) BgColors.Green else BgColors.Orange
            val cardBg = if (isShieldActive) BgColors.GreenDark else Color(0xFF231B12)
            val cardBorder = if (isShieldActive) BgColors.GreenBorder else BgColors.Orange.copy(alpha = 0.45f)

            DarkCard(
                containerColor = cardBg,
                borderColor = cardBorder,
                onClick = onNavigateToProtect
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconBadge(
                            icon = BgIcons.ShieldCheck,
                            bgColor = scoreColor.copy(alpha = 0.18f),
                            tint = scoreColor,
                            sizeDp = 44
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isShieldActive) {
                                    if (isKorean) "보호됨" else "Protected"
                                } else {
                                    if (isKorean) "권한 필요" else "Shield Inactive"
                                },
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = scoreColor
                            )
                            Text(
                                text = if (isShieldActive) {
                                    if (isKorean) "비자 문맥 방패가 작동 중입니다." else "Excellent! Visa-context shield active."
                                } else {
                                    if (isKorean) "탭하여 알림 접근 권한을 켜세요." else "Tap to enable Notification Access."
                                },
                                fontSize = 12.sp,
                                color = BgColors.TextSecondary
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .background(scoreColor.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "$securityScore",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = scoreColor
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = ">", fontSize = 15.sp, color = BgColors.TextMuted)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = if (isKorean) "보안 점수" else "Security Score",
                    fontSize = 11.sp,
                    color = BgColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = securityScore / 100f,
                    color = scoreColor,
                    trackColor = BgColors.CardBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )

                Spacer(modifier = Modifier.height(14.dp))
                Divider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToHistory() },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$totalScans",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.TextPrimary
                        )
                        Text(
                            text = if (isKorean) "전체 검사" else "Total Scans",
                            fontSize = 11.sp,
                            color = BgColors.TextSecondary
                        )
                    }
                    Box(modifier = Modifier.width(1.dp).height(28.dp).background(Color.White.copy(alpha = 0.08f)))
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$threatsCount",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (threatsCount > 0) BgColors.Red else BgColors.TextPrimary
                        )
                        Text(
                            text = if (isKorean) "위협 탐지" else "Threats Found",
                            fontSize = 11.sp,
                            color = BgColors.TextSecondary
                        )
                    }
                    Box(modifier = Modifier.width(1.dp).height(28.dp).background(Color.White.copy(alpha = 0.08f)))
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$safePct%",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.Green
                        )
                        Text(
                            text = if (isKorean) "안전율" else "Safe",
                            fontSize = 11.sp,
                            color = BgColors.TextSecondary
                        )
                    }
                    Text(text = ">", fontSize = 14.sp, color = BgColors.TextMuted)
                }
            }
        }

        // Student Visa Context Guard Card
        item {
            DarkCard(onClick = onOpenVisaSelector) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    IconBadge(
                        icon = BgIcons.VisaId,
                        bgColor = BgColors.Purple.copy(alpha = 0.18f),
                        tint = Color(0xFFC4B5FD),
                        sizeDp = 42
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isKorean)
                                "학생 비자 맞춤 탐지 (${activeVisa.code})"
                            else
                                "Visa-Context Scam Guard (${activeVisa.code})",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isKorean) activeVisa.workRuleSummaryKo else activeVisa.workRuleSummaryEn,
                            fontSize = 12.sp,
                            color = BgColors.TextSecondary,
                            lineHeight = 17.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isKorean) "> 학생 비자 유형 변경하기 (${activeVisa.titleKo})" else "> Change visa category (${activeVisa.titleEn})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BgColors.Green
                        )
                    }
                }
            }
        }

        // Scam Detection Lessons Promo Card
        item {
            DarkCard(
                containerColor = Color(0xFF10221C),
                borderColor = BgColors.GreenBorder,
                onClick = onNavigateToLessons
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconBadge(
                            icon = BgIcons.Graduation,
                            bgColor = BgColors.Green.copy(alpha = 0.18f),
                            tint = BgColors.Green,
                            sizeDp = 40
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isKorean) "사기 탐지 레슨 시작하기" else "Scam Detection Lessons",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = BgColors.TextPrimary
                            )
                            Text(
                                text = if (isKorean)
                                    "$completedLessons / $totalLessons 레슨 완료 • ${activeVisa.code} 맞춤 학습"
                                else
                                    "$completedLessons / $totalLessons completed • Tailored to ${activeVisa.code}",
                                fontSize = 11.sp,
                                color = BgColors.TextSecondary
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .background(BgColors.Green, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (isKorean) "학습" else "LEARN",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF052E16)
                        )
                    }
                }
            }
        }

        // Threats Detected Banner (if any)
        if (threatsCount > 0) {
            item {
                DarkCard(
                    containerColor = BgColors.RedDark,
                    borderColor = BgColors.RedBorder,
                    onClick = onNavigateToHistory
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconBadge(
                                icon = BgIcons.AlertTriangle,
                                bgColor = BgColors.Red.copy(alpha = 0.22f),
                                tint = BgColors.Red,
                                sizeDp = 38
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (isKorean) "최근 ${threatsCount}건의 위협 감지됨" else "$threatsCount threats detected recently",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFCA5A5)
                                )
                                Text(
                                    text = if (isKorean) "탭하여 검사 기록 확인" else "Tap to review scan history",
                                    fontSize = 11.sp,
                                    color = BgColors.TextSecondary
                                )
                            }
                        }
                        Text(text = "→", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BgColors.Red)
                    }
                }
            }
        }

        // 2-Column Hero Action Cards: Live Protection & Visa/File Scan
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Protection Green Card
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(145.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(BgColors.GreenGradient)
                        .clickable { onNavigateToProtect() }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(Color.White.copy(alpha = 0.22f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = BgIcons.ShieldPulse,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (isShieldActive) "ACTIVE" else "OFF",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Column {
                        Text(
                            text = if (isKorean) "실시간\n보호 방패" else "Live\nProtection",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            lineHeight = 20.sp
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (isShieldActive) {
                                if (isKorean) "모든 방패 활성화됨" else "All shields active"
                            } else {
                                if (isKorean) "권한 설정 필요" else "Enable access"
                            },
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                // File / Visa Scan Red Card
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(145.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(BgColors.RedGradient)
                        .clickable { onNavigateToScan(1) }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(Color.White.copy(alpha = 0.22f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = BgIcons.HexScan,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = if (isKorean) "파일·APK\n위협 스캔" else "APK & File\nScan",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            lineHeight = 20.sp
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (isKorean) "APK·SHA-256 검사" else "Local APK & hash check",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Quick Scan Purple Gradient Banner
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(BgColors.PurpleGradient)
                    .clickable { onNavigateToScan(0) }
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isKorean) "빠른 스캔 (Quick Scan)" else "Quick Scan",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (isKorean) "메시지, 링크 또는 비자 문맥 즉시 검사" else "Paste a message, link or visa offer",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = BgIcons.QuickScanBox,
                        contentDescription = "Quick Scan",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // Scan via Share Card
        item {
            DarkCard(onClick = { onNavigateToScan(0) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconBadge(
                        icon = BgIcons.Share,
                        bgColor = BgColors.Purple.copy(alpha = 0.2f),
                        tint = Color(0xFFA78BFA),
                        sizeDp = 42
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isKorean) "공유로 스캔 (Scan via Share)" else "Scan via Share",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isKorean)
                                "카카오톡·WhatsApp·문자에서 의심 메시지를 선택해 BridgeGuard로 공유하면 ${activeVisa.code} 비자 문맥으로 즉시 검사합니다."
                            else
                                "Spotted a suspicious message or link in another app? Share it to BridgeGuard to analyze instantly with your ${activeVisa.code} visa context.",
                            fontSize = 12.sp,
                            color = BgColors.TextSecondary,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        }

        // More Tools 2x2 Grid
        item {
            Text(
                text = if (isKorean) "주요 도구" else "More Tools",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = BgColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DarkCard(modifier = Modifier.weight(1f), onClick = { onNavigateToScan(0) }) {
                    IconBadge(icon = BgIcons.Link, bgColor = BgColors.Purple.copy(alpha = 0.2f), tint = Color(0xFFA78BFA))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isKorean) "메시지·링크" else "Quick Scan",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = BgColors.TextPrimary
                    )
                    Text(
                        text = if (isKorean) "메시지 및 URL 검사" else "Messages and links",
                        fontSize = 11.sp,
                        color = BgColors.TextSecondary
                    )
                }
                DarkCard(modifier = Modifier.weight(1f), onClick = onOpenAiScan) {
                    IconBadge(icon = BgIcons.Sparkle, bgColor = Color(0xFF7C3AED).copy(alpha = 0.25f), tint = Color(0xFFC4B5FD))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isKorean) "AI 어시스턴트" else "AI Assistant",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = BgColors.TextPrimary
                    )
                    Text(
                        text = if (isKorean) "API 없는 심층 분석" else "Built-in AI deep check",
                        fontSize = 11.sp,
                        color = BgColors.TextSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DarkCard(modifier = Modifier.weight(1f), onClick = onNavigateToLessons) {
                    IconBadge(icon = BgIcons.Graduation, bgColor = BgColors.Green.copy(alpha = 0.2f), tint = BgColors.Green)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isKorean) "사기 탐지 레슨" else "Scam Lessons",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = BgColors.TextPrimary
                    )
                    Text(
                        text = if (isKorean) "$completedLessons/$totalLessons 레슨 완료" else "$completedLessons/$totalLessons lessons",
                        fontSize = 11.sp,
                        color = BgColors.TextSecondary
                    )
                }
                DarkCard(modifier = Modifier.weight(1f), onClick = { onNavigateToScan(2) }) {
                    IconBadge(icon = BgIcons.VisaId, bgColor = BgColors.Blue.copy(alpha = 0.2f), tint = BgColors.Blue)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isKorean) "비자 문맥 검사" else "Visa Context",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = BgColors.TextPrimary
                    )
                    Text(
                        text = if (isKorean) "${activeVisa.code} 맞춤 규칙" else "${activeVisa.code} rules & test",
                        fontSize = 11.sp,
                        color = BgColors.TextSecondary
                    )
                }
            }
        }

        // Recent Activity
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isKorean) "최근 활동" else "Recent Activity",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.TextPrimary
                )
                Text(
                    text = if (isKorean) "전체 보기" else "See All",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BgColors.Purple,
                    modifier = Modifier.clickable { onNavigateToHistory() }
                )
            }
        }

        if (AlertRepository.allScans.isEmpty()) {
            item {
                DarkCard {
                    Text(
                        text = if (isKorean)
                            "아직 검사된 알림이 없습니다. 실시간 보호를 켜거나 Quick Scan으로 의심 문자를 테스트해보세요."
                        else
                            "No intercepted scans yet. Enable Live Protection or run a Quick Scan to test any suspicious message.",
                        fontSize = 12.sp,
                        color = BgColors.TextSecondary
                    )
                }
            }
        } else {
            items(AlertRepository.allScans.take(3), key = { it.id }) { alert ->
                RecentActivityRow(
                    alert = alert,
                    isKorean = isKorean,
                    onClick = { onSelectAlert(alert) },
                    onDelete = { AlertRepository.deleteScan(alert.id) }
                )
            }
        }

        // Tip of the Day
        item {
            DarkCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(
                        icon = BgIcons.Bulb,
                        bgColor = BgColors.Purple.copy(alpha = 0.2f),
                        tint = Color(0xFFA78BFA),
                        sizeDp = 38
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isKorean) "오늘의 보안 팁 (${activeVisa.code})" else "Tip of the Day (${activeVisa.code})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.Purple
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isKorean) activeVisa.dailyTipKo else activeVisa.dailyTipEn,
                            fontSize = 12.sp,
                            color = BgColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RecentActivityRow(
    alert: InterceptedAlert,
    isKorean: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val result = alert.analysisResult
    val isThreat = result.classification == MessageClassification.SCAM ||
        result.classification == MessageClassification.SUSPICIOUS
    val accent = darkRiskColor(result.riskLevel)
    val timeText = SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(alert.timestamp))

    DarkCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(
                icon = if (isThreat) BgIcons.AlertTriangle else BgIcons.ShieldCheck,
                bgColor = accent.copy(alpha = 0.16f),
                tint = accent,
                sizeDp = 38
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isKorean) result.primaryCategory.displayNameKo else result.primaryCategory.displayNameEn,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "🔔 ${alert.appName}: ${alert.sender}",
                    fontSize = 11.sp,
                    color = BgColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .background(accent.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (isKorean) result.riskLevel.titleKo else "${result.riskLevel.titleEn} Risk",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(text = timeText, fontSize = 10.sp, color = BgColors.TextMuted)
            }
            if (onDelete != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(BgColors.RedDark)
                        .border(1.dp, BgColors.RedBorder, RoundedCornerShape(8.dp))
                        .clickable { onDelete() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = BgIcons.Trash,
                        contentDescription = if (isKorean) "알림 삭제" else "Delete notification",
                        tint = BgColors.Red,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = ">", fontSize = 13.sp, color = BgColors.TextMuted)
            }
        }
    }
}

private fun buildScore(
    isShieldActive: Boolean,
    hasPostNotif: Boolean,
    activeVisa: StudentVisaCategory
): Int {
    var score = 45
    if (isShieldActive) score += 35
    if (hasPostNotif) score += 10
    if (activeVisa != StudentVisaCategory.GENERAL_RESIDENT) score += 10
    return score.coerceIn(0, 100)
}

private fun timeGreeting(isKorean: Boolean): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return if (isKorean) {
        when {
            hour < 12 -> "좋은 아침입니다"
            hour < 18 -> "좋은 오후입니다"
            else -> "평안한 저녁입니다"
        }
    } else {
        when {
            hour < 12 -> "Good Morning"
            hour < 18 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }
}
