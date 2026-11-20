package com.bridgeguard.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bridgeguard.app.domain.engine.ScamDetectionEngine
import com.bridgeguard.app.domain.engine.ScamEngineVerifier
import com.bridgeguard.app.domain.engine.TestCase
import com.bridgeguard.app.domain.engine.VerificationSummary
import com.bridgeguard.app.domain.model.AnalysisResult
import com.bridgeguard.app.domain.model.EmergencyContact
import com.bridgeguard.app.domain.model.InterceptedAlert
import com.bridgeguard.app.domain.model.ScamRiskLevel
import com.bridgeguard.app.domain.repository.AlertRepository
import com.bridgeguard.app.service.BridgeGuardNotificationListenerService
import com.bridgeguard.app.ui.TrainingAndQuizScreen

class MainActivity : ComponentActivity() {

    private val engine = ScamDetectionEngine()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFFF6F8FA)
                ) {
                    BridgeGuardMainScreen(engine = engine)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BridgeGuardMainScreen(engine: ScamDetectionEngine) {
    val context = LocalContext.current
    var isKorean by remember { mutableStateOf(false) }
    var selectedTabIndex by remember { mutableStateOf(0) }
    var isShieldActive by remember {
        mutableStateOf(BridgeGuardNotificationListenerService.isPermissionGranted(context))
    }

    var inputText by remember {
        mutableStateOf(ScamEngineVerifier.testSuite.first().sampleMessage)
    }
    var analysisResult by remember {
        mutableStateOf<AnalysisResult?>(engine.analyze(inputText))
    }
    var verificationSummary by remember {
        mutableStateOf<VerificationSummary?>(ScamEngineVerifier.runAllTests(engine))
    }

    // Refresh permission status on resume
    LaunchedEffect(Unit) {
        isShieldActive = BridgeGuardNotificationListenerService.isPermissionGranted(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // App Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "BridgeGuard",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1F2937)
                )
                Text(
                    text = if (isKorean) "외국인 유학생 대상 피싱·스미싱 보호기" else "Bilingual Scam Awareness & Protection",
                    fontSize = 12.sp,
                    color = Color(0xFF4B5563)
                )
            }

            // Language Toggle Button
            OutlinedButton(
                onClick = { isKorean = !isKorean },
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    text = if (isKorean) "Language: 한국어" else "Language: English",
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Real-time Shield Status Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isShieldActive) Color(0xFFECFDF5) else Color(0xFFFEF2F2)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isShieldActive) {
                            if (isKorean) "🛡️ 실시간 알림 방어 활성화됨" else "🛡️ Real-time Shield Active"
                        } else {
                            if (isKorean) "⚠️ 알림 감지 비활성화됨" else "⚠️ Notification Shield Inactive"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (isShieldActive) Color(0xFF065F46) else Color(0xFF991B1B)
                    )
                    Text(
                        text = if (isShieldActive) {
                            if (isKorean) "카카오톡, WhatsApp, SMS 실시간 검사 중" else "Protecting KakaoTalk, WhatsApp & SMS"
                        } else {
                            if (isKorean) "알림 접근 권한을 켜야 메신저를 보호합니다" else "Enable permission to intercept scam messages"
                        },
                        fontSize = 11.sp,
                        color = if (isShieldActive) Color(0xFF047857) else Color(0xFFB91C1C)
                    )
                }

                if (!isShieldActive) {
                    Button(
                        onClick = {
                            BridgeGuardNotificationListenerService.openPermissionSettings(context)
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                    ) {
                        Text(text = if (isKorean) "권한 켜기" else "Enable", fontSize = 11.sp)
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            isShieldActive = BridgeGuardNotificationListenerService.isPermissionGranted(context)
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(text = if (isKorean) "새로고침" else "Check", fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 4 Tabs: Live Analyzer, Shield Alerts, Scam Training & Quiz, Engine Self-Test
        TabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = Color.Transparent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Tab(
                selected = selectedTabIndex == 0,
                onClick = { selectedTabIndex = 0 },
                text = {
                    Text(
                        text = if (isKorean) "메시지 분석" else "Live Analyzer",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            )
            Tab(
                selected = selectedTabIndex == 1,
                onClick = { selectedTabIndex = 1 },
                text = {
                    val count = AlertRepository.alerts.size
                    Text(
                        text = if (isKorean) "감지 기록 ($count)" else "Shield Alerts ($count)",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            )
            Tab(
                selected = selectedTabIndex == 2,
                onClick = { selectedTabIndex = 2 },
                text = {
                    Text(
                        text = if (isKorean) "사기 예방 학습" else "Training & Quiz",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            )
            Tab(
                selected = selectedTabIndex == 3,
                onClick = { selectedTabIndex = 3 },
                text = {
                    Text(
                        text = if (isKorean) "엔진 검증" else "Self-Test",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (selectedTabIndex) {
            0 -> {
                // Tab 0: Live Analyzer View
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Preset Test Samples
                    item {
                        Text(
                            text = if (isKorean) "테스트 샘플 바로 선택:" else "Quick Test Scenarios:",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF374151)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(ScamEngineVerifier.testSuite) { testCase: TestCase ->
                                val chipLabel = when (testCase.id) {
                                    "TC_IMM_01" -> "🛂 " + (if (isKorean) "출입국/비자" else "Immigration")
                                    "TC_GOV_01" -> "⚖️ " + (if (isKorean) "검찰/안전계좌" else "Prosecutor")
                                    "TC_JOB_01" -> "💼 " + (if (isKorean) "통장/카드대여" else "Card Rental")
                                    "TC_DEL_01" -> "📦 " + (if (isKorean) "우체국 스미싱" else "Parcel APK")
                                    "TC_MSG_01" -> "💬 " + (if (isKorean) "메신저/상품권" else "Gift Card")
                                    "TC_SAFE_01" -> "✅ " + (if (isKorean) "정상 문자" else "Safe Campus")
                                    else -> "📋 " + testCase.id
                                }
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFFE5E7EB), RoundedCornerShape(16.dp))
                                        .clickable {
                                            inputText = testCase.sampleMessage
                                            analysisResult = engine.analyze(testCase.sampleMessage)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(text = chipLabel, fontSize = 12.sp, color = Color(0xFF1F2937))
                                }
                            }
                        }
                    }

                    // Input Box
                    item {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = {
                                inputText = it
                                analysisResult = engine.analyze(it)
                            },
                            label = {
                                Text(
                                    if (isKorean) "의심스러운 문자나 카톡 메시지를 입력하세요"
                                    else "Paste or type suspicious message here"
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 5,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    // Action Buttons
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { analysisResult = engine.analyze(inputText) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                            ) {
                                Text(text = if (isKorean) "분석 실행" else "Analyze Risk")
                            }

                            OutlinedButton(
                                onClick = {
                                    inputText = ""
                                    analysisResult = null
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(text = if (isKorean) "지우기" else "Clear")
                            }
                        }
                    }

                    // Analysis Result Card
                    item {
                        analysisResult?.let { result ->
                            AnalysisResultCard(result = result, isKorean = isKorean, onDialNumber = { phone ->
                                val intent = Intent(Intent.ACTION_DIAL).apply {
                                    data = Uri.parse("tel:$phone")
                                }
                                context.startActivity(intent)
                            })
                        }
                    }
                }
            }

            1 -> {
                // Tab 1: Shield Alerts (Notification Interception History & Simulator)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Simulator Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = if (isKorean) "🔔 실시간 알림 방어 시뮬레이터" else "🔔 Background Alert Simulator",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF111827)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (isKorean)
                                        "카카오톡, WhatsApp, SMS로부터 피싱 알림이 도착했을 때의 실시간 감지 및 경고 알림 동작을 테스트합니다."
                                    else
                                        "Simulate incoming notifications from KakaoTalk, WhatsApp, and SMS to test real-time interception.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF6B7280)
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            BridgeGuardNotificationListenerService.processAndAlert(
                                                context = context,
                                                packageName = "com.kakao.talk",
                                                sender = "출입국관리안내",
                                                message = "[출입국관리사무소] ARC 체류자격 정지 예고. 2시간 이내 범칙금 미납 시 강제출국 조치됩니다.",
                                                engine = engine
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24))
                                    ) {
                                        Text(text = "🟡 KakaoTalk", fontSize = 11.sp, color = Color(0xFF78350F))
                                    }

                                    Button(
                                        onClick = {
                                            BridgeGuardNotificationListenerService.processAndAlert(
                                                context = context,
                                                packageName = "com.whatsapp",
                                                sender = "+82-10-xxxx-xxxx",
                                                message = "High paying daily job for foreign students! Rent your bank account or debit card for 1,000,000 KRW daily.",
                                                engine = engine
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                                    ) {
                                        Text(text = "🟢 WhatsApp", fontSize = 11.sp, color = Color.White)
                                    }

                                    Button(
                                        onClick = {
                                            BridgeGuardNotificationListenerService.processAndAlert(
                                                context = context,
                                                packageName = "com.google.android.apps.messaging",
                                                sender = "우체국택배",
                                                message = "[우체국] 주소지 불명 배송 오류 반송 안내. 주소 확인 및 앱 다운로드: http://bit.ly/kpost.apk",
                                                engine = engine
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6))
                                    ) {
                                        Text(text = "🔵 SMS Smish", fontSize = 11.sp, color = Color.White)
                                    }
                                }
                            }
                        }
                    }

                    // Alerts Header & Clear Button
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isKorean)
                                    "차단 및 감지된 위협 (${AlertRepository.alerts.size}건)"
                                else
                                    "Intercepted Threats (${AlertRepository.alerts.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color(0xFF374151)
                            )

                            if (AlertRepository.alerts.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { AlertRepository.clearAlerts() },
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(text = if (isKorean) "기록 지우기" else "Clear All", fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    if (AlertRepository.alerts.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(text = "🛡️", fontSize = 36.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = if (isKorean) "감지된 피싱 알림이 없습니다" else "No threats detected yet",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color(0xFF374151)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (isKorean)
                                            "메신저로 의심스러운 메시지가 오면 BridgeGuard가 즉시 위험을 경고합니다. 상단의 시뮬레이터 버튼을 눌러 테스트해보세요."
                                        else
                                            "When a suspicious message arrives via WhatsApp or KakaoTalk, BridgeGuard alerts you immediately. Tap a simulator button above to test.",
                                        fontSize = 12.sp,
                                        color = Color(0xFF6B7280),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(AlertRepository.alerts) { alert: InterceptedAlert ->
                            InterceptedAlertItem(
                                alert = alert,
                                isKorean = isKorean,
                                onDialNumber = { phone ->
                                    val intent = Intent(Intent.ACTION_DIAL).apply {
                                        data = Uri.parse("tel:$phone")
                                    }
                                    context.startActivity(intent)
                                }
                            )
                        }
                    }
                }
            }

            2 -> {
                // Tab 2: Adaptive Scam Awareness Training & Quiz View
                TrainingAndQuizScreen(
                    isKorean = isKorean,
                    onNavigateToAnalyzer = { sampleText ->
                        inputText = sampleText
                        analysisResult = engine.analyze(sampleText)
                        selectedTabIndex = 0
                    },
                    onDialNumber = { phone ->
                        val intent = Intent(Intent.ACTION_DIAL).apply {
                            data = Uri.parse("tel:$phone")
                        }
                        context.startActivity(intent)
                    }
                )
            }

            3 -> {
                // Tab 3: Engine Self-Test Verification View
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = if (isKorean) "엔진 규칙 테스트 리포트" else "Engine Rule Verification Suite",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF111827)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (isKorean)
                                        "모든 한국/외국인 타겟 사기 시나리오를 자동으로 검증합니다."
                                    else
                                        "Automated assertion suite against high-risk South Korea scam vectors.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF6B7280)
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                verificationSummary?.let { summary ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isKorean)
                                                "통과: ${summary.passedCount} / ${summary.totalTests}"
                                            else
                                                "Score: ${summary.passedCount} / ${summary.totalTests} Passed",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = if (summary.allPassed) Color(0xFF059669) else Color(0xFFDC2626)
                                        )
                                        Button(
                                            onClick = {
                                                verificationSummary = ScamEngineVerifier.runAllTests(engine)
                                            },
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(text = if (isKorean) "테스트 재실행" else "Re-run Suite")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    verificationSummary?.let { summary ->
                        items(summary.results) { testResult ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isKorean) testResult.testCase.nameKo else testResult.testCase.nameEn,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            color = Color(0xFF1F2937),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (testResult.passed) "PASSED" else "FAILED",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = if (testResult.passed) Color(0xFF059669) else Color(0xFFDC2626)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = testResult.testCase.sampleMessage,
                                        fontSize = 12.sp,
                                        color = Color(0xFF4B5563)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Risk: ${testResult.actualResult.riskLevel} (${testResult.actualResult.riskScore}/100) | Category: ${testResult.actualResult.primaryCategory}",
                                        fontSize = 11.sp,
                                        color = Color(0xFF6B7280)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InterceptedAlertItem(
    alert: InterceptedAlert,
    isKorean: Boolean,
    onDialNumber: (String) -> Unit
) {
    val (appBadgeBg, appBadgeText) = when (alert.packageName) {
        "com.kakao.talk" -> Color(0xFFFEF3C7) to Color(0xFF92400E)
        "com.whatsapp" -> Color(0xFFD1FAE5) to Color(0xFF065F46)
        else -> Color(0xFFDBEAFE) to Color(0xFF1E40AF)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header with App Badge and Risk Score
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .background(appBadgeBg, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = alert.appName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = appBadgeText
                        )
                    }

                    Text(
                        text = alert.sender,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = Color(0xFF1F2937)
                    )
                }

                Box(
                    modifier = Modifier
                        .background(Color(0xFFFEE2E2), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${alert.analysisResult.riskScore}/100 Risk",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = Color(0xFFDC2626)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Message text preview
            Text(
                text = alert.originalMessage,
                fontSize = 12.sp,
                color = Color(0xFF374151),
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Primary Threat
            Text(
                text = "⚠️ " + (if (isKorean) alert.analysisResult.primaryCategory.displayNameKo else alert.analysisResult.primaryCategory.displayNameEn),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = Color(0xFFDC2626)
            )

            // Emergency Contacts
            if (alert.analysisResult.emergencyContacts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (contact in alert.analysisResult.emergencyContacts.take(2)) {
                        Button(
                            onClick = { onDialNumber(contact.phoneNumber) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                        ) {
                            Text(text = "📞 ${contact.nameEn.split(" ").first()} (${contact.phoneNumber})", fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnalysisResultCard(
    result: AnalysisResult,
    isKorean: Boolean,
    onDialNumber: (String) -> Unit
) {
    val (badgeColor, badgeTextColor) = when (result.riskLevel) {
        ScamRiskLevel.DANGEROUS -> Color(0xFFFEE2E2) to Color(0xFFDC2626)
        ScamRiskLevel.SUSPICIOUS -> Color(0xFFFEF3C7) to Color(0xFFD97706)
        ScamRiskLevel.SAFE -> Color(0xFFD1FAE5) to Color(0xFF059669)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, badgeTextColor.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Risk Badge & Score
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(badgeColor, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isKorean) result.riskLevel.titleKo else result.riskLevel.titleEn,
                        color = badgeTextColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Text(
                    text = "Risk Score: ${result.riskScore}/100",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = badgeTextColor
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Primary Category
            Text(
                text = (if (isKorean) "주요 유형: " else "Category: ") +
                    (if (isKorean) result.primaryCategory.displayNameKo else result.primaryCategory.displayNameEn),
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = Color(0xFF111827)
            )

            Text(
                text = if (isKorean) result.primaryCategory.descriptionKo else result.primaryCategory.descriptionEn,
                fontSize = 12.sp,
                color = Color(0xFF6B7280)
            )

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = Color(0xFFE5E7EB))
            Spacer(modifier = Modifier.height(12.dp))

            // Detected Red Flags
            Text(
                text = if (isKorean) "감지된 위험 요소 (Red Flags):" else "Detected Scam Indicators:",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color(0xFF374151)
            )
            Spacer(modifier = Modifier.height(4.dp))
            val reasons = if (isKorean) result.reasonsKo else result.reasonsEn
            for (reason in reasons) {
                Text(
                    text = "• $reason",
                    fontSize = 12.sp,
                    color = Color(0xFF1F2937),
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = Color(0xFFE5E7EB))
            Spacer(modifier = Modifier.height(12.dp))

            // Actionable Safety Advice
            Text(
                text = if (isKorean) "대응 요령 및 주의사항:" else "Recommended Action:",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color(0xFF374151)
            )
            Spacer(modifier = Modifier.height(4.dp))
            val adviceList = if (isKorean) result.adviceKo else result.adviceEn
            for (advice in adviceList) {
                Text(
                    text = "✓ $advice",
                    fontSize = 12.sp,
                    color = Color(0xFF1F2937),
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }

            if (result.emergencyContacts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Divider(color = Color(0xFFE5E7EB))
                Spacer(modifier = Modifier.height(12.dp))

                // Emergency Contacts
                Text(
                    text = if (isKorean) "공식 신고 및 확인 기관 (클릭하여 통화):" else "Official Helplines (Tap to call):",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color(0xFF374151)
                )
                Spacer(modifier = Modifier.height(6.dp))

                for (contact in result.emergencyContacts) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .background(Color(0xFFEFF6FF), RoundedCornerShape(8.dp))
                            .clickable { onDialNumber(contact.phoneNumber) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isKorean) contact.nameKo else contact.nameEn,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF1E40AF)
                                )
                                Text(
                                    text = if (isKorean) contact.descriptionKo else contact.descriptionEn,
                                    fontSize = 11.sp,
                                    color = Color(0xFF3B82F6)
                                )
                            }
                            Text(
                                text = "📞 ${contact.phoneNumber}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1D4ED8)
                            )
                        }
                    }
                }
            }
        }
    }
}
