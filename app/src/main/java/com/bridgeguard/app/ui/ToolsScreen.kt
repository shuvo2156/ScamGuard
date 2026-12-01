package com.bridgeguard.app.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bridgeguard.app.domain.engine.VerificationSummary
import com.bridgeguard.app.domain.model.InterceptedAlert
import com.bridgeguard.app.domain.model.MessageClassification
import com.bridgeguard.app.domain.model.StudentVisaCategory
import com.bridgeguard.app.domain.repository.AlertRepository

enum class ToolSubView {
    GRID,
    LESSONS,
    ACADEMY_QUIZ,
    SOS_GUIDE,
    STATISTICS,
    SCAN_HISTORY,
    DIAGNOSTICS
}

@Composable
fun ToolsScreen(
    isKorean: Boolean,
    activeVisa: StudentVisaCategory,
    currentSubView: ToolSubView,
    onSubViewChange: (ToolSubView) -> Unit,
    verificationSummary: VerificationSummary?,
    onRerunVerification: () -> Unit,
    onNavigateToScan: (Int, String?) -> Unit,
    onOpenAiScan: () -> Unit,
    onOpenVisaSelector: () -> Unit,
    onSelectAlert: (InterceptedAlert) -> Unit,
    onDialNumber: (String) -> Unit
) {
    when (currentSubView) {
        ToolSubView.LESSONS -> ScamDetectionLessonsScreen(
            isKorean = isKorean,
            activeVisa = activeVisa,
            onNavigateToScanner = { sample -> onNavigateToScan(0, sample) },
            onBack = { onSubViewChange(ToolSubView.GRID) }
        )

        ToolSubView.ACADEMY_QUIZ -> ScamAcademyHubScreen(
            isKorean = isKorean,
            activeVisa = activeVisa,
            initialSubTab = 1,
            onNavigateToAnalyzer = { sample -> onNavigateToScan(0, sample) },
            onDialNumber = onDialNumber,
            onBack = { onSubViewChange(ToolSubView.GRID) }
        )

        ToolSubView.SOS_GUIDE -> ScamAcademyHubScreen(
            isKorean = isKorean,
            activeVisa = activeVisa,
            initialSubTab = 3,
            onNavigateToAnalyzer = { sample -> onNavigateToScan(0, sample) },
            onDialNumber = onDialNumber,
            onBack = { onSubViewChange(ToolSubView.GRID) }
        )

        ToolSubView.DIAGNOSTICS -> EngineDiagnosticsView(
            isKorean = isKorean,
            verificationSummary = verificationSummary,
            onRerunVerification = onRerunVerification,
            onBack = { onSubViewChange(ToolSubView.GRID) }
        )

        ToolSubView.STATISTICS -> StatisticsSubView(
            isKorean = isKorean,
            activeVisa = activeVisa,
            onBack = { onSubViewChange(ToolSubView.GRID) }
        )

        ToolSubView.SCAN_HISTORY -> ScanHistorySubView(
            isKorean = isKorean,
            onSelectAlert = onSelectAlert,
            onBack = { onSubViewChange(ToolSubView.GRID) }
        )

        ToolSubView.GRID -> ToolsGridContent(
            isKorean = isKorean,
            activeVisa = activeVisa,
            onQuickScan = { onNavigateToScan(0, null) },
            onAiAssistant = onOpenAiScan,
            onVisaContext = onOpenVisaSelector,
            onStatistics = { onSubViewChange(ToolSubView.STATISTICS) },
            onLessons = { onSubViewChange(ToolSubView.LESSONS) },
            onQuiz = { onSubViewChange(ToolSubView.ACADEMY_QUIZ) },
            onSos = { onSubViewChange(ToolSubView.SOS_GUIDE) },
            onHistory = { onSubViewChange(ToolSubView.SCAN_HISTORY) },
            onDiagnostics = { onSubViewChange(ToolSubView.DIAGNOSTICS) }
        )
    }
}

@Composable
private fun ToolsGridContent(
    isKorean: Boolean,
    activeVisa: StudentVisaCategory,
    onQuickScan: () -> Unit,
    onAiAssistant: () -> Unit,
    onVisaContext: () -> Unit,
    onStatistics: () -> Unit,
    onLessons: () -> Unit,
    onQuiz: () -> Unit,
    onSos: () -> Unit,
    onHistory: () -> Unit,
    onDiagnostics: () -> Unit
) {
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
                text = if (isKorean) "보안 도구" else "Security Tools",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = BgColors.TextPrimary
            )
            Text(
                text = if (isKorean)
                    "모든 사기 탐지 및 유학생 학습 도구를 한 곳에서"
                else
                    "All your security & learning tools in one place",
                fontSize = 13.sp,
                color = BgColors.TextSecondary
            )
        }

        // Row 1: Quick Scan + AI Assistant
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ToolGradientTile(
                    modifier = Modifier.weight(1f),
                    gradient = Brush.linearGradient(listOf(Color(0xFF5352ED), Color(0xFF3B4CCA))),
                    icon = BgIcons.QuickScanBox,
                    title = if (isKorean) "빠른 스캔" else "Quick\nScan",
                    subtitle = if (isKorean) "메시지·링크·비자 검사" else "Text, link, APK or offer",
                    onClick = onQuickScan
                )
                ToolGradientTile(
                    modifier = Modifier.weight(1f),
                    gradient = Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF6D28D9))),
                    icon = BgIcons.Sparkle,
                    title = if (isKorean) "AI\n어시스턴트" else "AI\nAssistant",
                    subtitle = if (isKorean) "API 없는 AI 심층 분석" else "API-free deep AI check",
                    onClick = onAiAssistant
                )
            }
        }

        // Row 2: Visa Context + Statistics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ToolGradientTile(
                    modifier = Modifier.weight(1f),
                    gradient = BgColors.OrangeGradient,
                    icon = BgIcons.VisaId,
                    title = if (isKorean) "학생 비자\n문맥 설정" else "Student\nVisa Mode",
                    subtitle = if (isKorean) "${activeVisa.code} 맞춤 규칙" else "${activeVisa.code} context active",
                    onClick = onVisaContext
                )
                ToolGradientTile(
                    modifier = Modifier.weight(1f),
                    gradient = BgColors.BlueGradient,
                    icon = BgIcons.ShieldPulse,
                    title = if (isKorean) "보안 통계" else "Statistics",
                    subtitle = if (isKorean) "탐지 현황 리포트" else "Security report",
                    onClick = onStatistics
                )
            }
        }

        // Row 3: Scam Lessons (Scam Academy) + Scammed? SOS
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ToolGradientTile(
                    modifier = Modifier.weight(1f),
                    gradient = BgColors.TealGradient,
                    icon = BgIcons.Graduation,
                    title = if (isKorean) "사기 탐지\n레슨 아카데미" else "Scam\nLessons",
                    subtitle = if (isKorean) "6개 실전 레슨 · 단서 훈련" else "6 lessons, visa red flags",
                    onClick = onLessons
                )
                ToolGradientTile(
                    modifier = Modifier.weight(1f),
                    gradient = BgColors.RedGradient,
                    icon = BgIcons.AlertTriangle,
                    title = if (isKorean) "피해 신고\nSOS 대응" else "Scammed?",
                    subtitle = if (isKorean) "10분 골든타임 단계별 안내" else "What to do now, step by step",
                    onClick = onSos
                )
            }
        }

        // Row 4: Scan History + Quiz & Diagnostics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ToolGradientTile(
                    modifier = Modifier.weight(1f),
                    gradient = BgColors.SlateGradient,
                    icon = BgIcons.Folder,
                    title = if (isKorean) "검사 기록" else "Scan\nHistory",
                    subtitle = if (isKorean) "모든 알림·스캔 결과" else "All your results",
                    onClick = onHistory
                )
                ToolGradientTile(
                    modifier = Modifier.weight(1f),
                    gradient = Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF312E81))),
                    icon = BgIcons.ShieldCheck,
                    title = if (isKorean) "실전 퀴즈 &\n사례집" else "Scam Quiz\n& Cases",
                    subtitle = if (isKorean) "자가진단 및 한국 법령" else "Self-test & Korean law",
                    onClick = onQuiz
                )
            }
        }

        // Diagnostics Card Footer
        item {
            DarkCard(onClick = onDiagnostics) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isKorean) "🛠️ 엔진 규칙 및 비자 문맥 진단" else "🛠️ Engine & Visa-Context Diagnostics",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.TextPrimary
                        )
                        Text(
                            text = if (isKorean) "자동 테스트 및 중복 방지 검증 실행" else "Inspect rule suite & deduplication checks",
                            fontSize = 11.sp,
                            color = BgColors.TextSecondary
                        )
                    }
                    Text(text = ">", fontSize = 15.sp, color = BgColors.TextMuted)
                }
            }
        }
    }
}

@Composable
private fun ToolGradientTile(
    modifier: Modifier = Modifier,
    gradient: Brush,
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .height(170.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(gradient)
            .clickable { onClick() }
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Column {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.86f),
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun StatisticsSubView(
    isKorean: Boolean,
    activeVisa: StudentVisaCategory,
    onBack: () -> Unit
) {
    val total = AlertRepository.totalScannedCount
    val threats = AlertRepository.alerts.size
    val scams = AlertRepository.alerts.count { it.analysisResult.classification == MessageClassification.SCAM }
    val suspicious = AlertRepository.alerts.count { it.analysisResult.classification == MessageClassification.SUSPICIOUS }
    val safe = (total - threats).coerceAtLeast(0)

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
                text = if (isKorean) "← 도구로 돌아가기" else "← Back to Tools",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = BgColors.Purple,
                modifier = Modifier.clickable { onBack() }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isKorean) "보안 리포트 및 통계" else "Security Statistics",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = BgColors.TextPrimary
            )
        }
        item {
            DarkCard {
                Text(
                    text = if (isKorean) "활성 비자 프로파일: ${activeVisa.titleKo}" else "Active Visa Profile: ${activeVisa.titleEn}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.Purple
                )
                Spacer(modifier = Modifier.height(10.dp))
                StatLine(if (isKorean) "총 검사 메시지" else "Total Messages Scanned", "$total", BgColors.TextPrimary)
                StatLine(if (isKorean) "확정 사기 차단 (SCAM)" else "Scams Blocked", "$scams", BgColors.Red)
                StatLine(if (isKorean) "의심 경고 (SUSPICIOUS)" else "Suspicious Flagged", "$suspicious", BgColors.Orange)
                StatLine(if (isKorean) "정상 메시지 (SAFE)" else "Safe Messages", "$safe", BgColors.Green)
            }
        }
        item {
            val visaElevatedCount = AlertRepository.alerts.count { it.analysisResult.visaContext?.visaRiskElevated == true }
            DarkCard {
                Text(
                    text = if (isKorean) "비자 문맥 상승 탐지 건수" else "Visa-Context Elevated Detections",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isKorean)
                        "학생 비자(${activeVisa.code}) 규정 위반 또는 표적 사기로 가중 탐지된 건수: ${visaElevatedCount}건"
                    else
                        "$visaElevatedCount threat(s) specifically flagged for targeting ${activeVisa.code} student visa vulnerabilities.",
                    fontSize = 12.sp,
                    color = BgColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 13.sp, color = BgColors.TextSecondary)
        Text(text = value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
private fun ScanHistorySubView(
    isKorean: Boolean,
    onSelectAlert: (InterceptedAlert) -> Unit,
    onBack: () -> Unit
) {
    val scans = AlertRepository.allScans
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgColors.DeepBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isKorean) "← 도구로 돌아가기" else "← Back to Tools",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.Purple,
                    modifier = Modifier.clickable { onBack() }
                )
                if (scans.isNotEmpty()) {
                    Text(
                        text = if (isKorean) "개별 항목 삭제 가능" else "Delete items individually",
                        fontSize = 11.sp,
                        color = BgColors.TextMuted
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isKorean) "전체 검사 기록 (${scans.size})" else "Scan History (${scans.size})",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = BgColors.TextPrimary
            )
        }

        if (scans.isEmpty()) {
            item {
                DarkCard {
                    Text(
                        text = if (isKorean)
                            "기록된 알림이나 수동 스캔 내역이 없습니다."
                        else
                            "No scan history recorded yet.",
                        fontSize = 13.sp,
                        color = BgColors.TextSecondary
                    )
                }
            }
        } else {
            items(scans, key = { it.id }) { alert ->
                RecentActivityRow(
                    alert = alert,
                    isKorean = isKorean,
                    onClick = { onSelectAlert(alert) },
                    onDelete = { AlertRepository.deleteScan(alert.id) }
                )
            }
        }
    }
}
