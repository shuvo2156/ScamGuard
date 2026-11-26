package com.bridgeguard.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bridgeguard.app.domain.engine.AiScamAnalysisService
import com.bridgeguard.app.domain.engine.ScamDetectionEngine
import com.bridgeguard.app.domain.engine.ScamEngineVerifier
import com.bridgeguard.app.domain.engine.TestCase
import com.bridgeguard.app.domain.engine.VerificationSummary
import com.bridgeguard.app.domain.model.AnalysisResult
import com.bridgeguard.app.domain.model.EngineSource
import com.bridgeguard.app.domain.model.InterceptedAlert
import com.bridgeguard.app.domain.model.MessageClassification
import com.bridgeguard.app.domain.model.ScamRiskLevel
import com.bridgeguard.app.domain.model.VerificationStatus
import com.bridgeguard.app.domain.repository.AlertRepository
import com.bridgeguard.app.service.BridgeGuardNotificationListenerService
import com.bridgeguard.app.ui.TrainingAndQuizScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

// ---- Shared colour helpers for the new LOW / MEDIUM / HIGH / CRITICAL model ----

private fun riskContainerColor(level: ScamRiskLevel): Color = when (level) {
    ScamRiskLevel.LOW -> Color(0xFFD1FAE5)
    ScamRiskLevel.MEDIUM -> Color(0xFFFEF3C7)
    ScamRiskLevel.HIGH -> Color(0xFFFFE4E6)
    ScamRiskLevel.CRITICAL -> Color(0xFFFEE2E2)
}

private fun riskTextColor(level: ScamRiskLevel): Color = when (level) {
    ScamRiskLevel.LOW -> Color(0xFF059669)
    ScamRiskLevel.MEDIUM -> Color(0xFFD97706)
    ScamRiskLevel.HIGH -> Color(0xFFE11D48)
    ScamRiskLevel.CRITICAL -> Color(0xFFB91C1C)
}

private fun classificationColor(c: MessageClassification): Color = when (c) {
    MessageClassification.SCAM -> Color(0xFFDC2626)
    MessageClassification.SUSPICIOUS -> Color(0xFFD97706)
    MessageClassification.LEGITIMATE -> Color(0xFF059669)
    MessageClassification.UNCERTAIN -> Color(0xFF6B7280)
}

private fun chipLabelFor(id: String, isKorean: Boolean): String = when (id) {
    "TC_IMM_01" -> if (isKorean) "🛂 출입국 협박" else "🛂 Immigration Threat"
    "TC_GOV_01" -> if (isKorean) "⚖️ 검찰 안전계좌" else "⚖️ Prosecutor"
    "TC_JOB_01" -> if (isKorean) "💼 통장 대여" else "💼 Card Rental"
    "TC_DEL_01" -> if (isKorean) "📦 택배 APK" else "📦 Parcel APK"
    "TC_MSG_01" -> if (isKorean) "💬 상품권 피싱" else "💬 Gift Card"
    "TC_IMM_ARC_PHISH" -> if (isKorean) "🛂 ARC 피싱 링크" else "🛂 ARC Phish Link"
    "TC_PHISH_01" -> if (isKorean) "🔑 인증번호 탈취" else "🔑 Code Theft"
    "TC_SAFE_01" -> if (isKorean) "✅ 정상 모임" else "✅ Safe Campus"
    "TC_SAFE_02" -> if (isKorean) "✅ 은행 출금" else "✅ Bank SMS"
    "TC_SAFE_03" -> if (isKorean) "✅ 비자 만료(EN)" else "✅ Visa Expiry (EN)"
    "TC_SAFE_04" -> if (isKorean) "✅ 비자 만료(KR)" else "✅ Visa Expiry (KR)"
    "TC_SAFE_05" -> if (isKorean) "✅ 등록금 수납" else "✅ Tuition Paid"
    "TC_SAFE_06" -> if (isKorean) "✅ ARC 수령" else "✅ ARC Pickup"
    "TC_SUSP_01" -> if (isKorean) "⚠️ 재배송 수수료" else "⚠️ Redelivery Fee"
    "TC_UNCERT_01" -> if (isKorean) "❓ 단축 링크" else "❓ Short Link"
    else -> id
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
    var hasPostNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val postNotificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasPostNotificationPermission = isGranted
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

    val coroutineScope = rememberCoroutineScope()
    var geminiApiKey by remember { mutableStateOf(AiScamAnalysisService.getApiKey(context)) }
    var showAiSettingsDialog by remember { mutableStateOf(false) }
    var isAiAnalyzing by remember { mutableStateOf(false) }
    var aiApiKeyInput by remember { mutableStateOf(geminiApiKey) }

    // Refresh permission status on resume
    LaunchedEffect(Unit) {
        isShieldActive = BridgeGuardNotificationListenerService.isPermissionGranted(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            hasPostNotificationPermission = granted
            if (!granted) {
                postNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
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
                            BridgeGuardNotificationListenerService.rebindService(context)
                            isShieldActive = BridgeGuardNotificationListenerService.isPermissionGranted(context)
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(text = if (isKorean) "재연결 / 상태확인" else "Reconnect", fontSize = 11.sp)
                    }
                }
            }
        }

        // Heads-up Alert Popup Permission Banner for Android 13+
        if (!hasPostNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7))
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
                            text = if (isKorean) "🔔 경고 알림 팝업 권한 필요" else "🔔 Warning Popup Permission Needed",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFF92400E)
                        )
                        Text(
                            text = if (isKorean)
                                "피싱 감지 시 화면 상단에 경고 팝업을 띄우려면 권한이 필요합니다."
                            else
                                "Required on Android 13+ to display instant heads-up scam warnings.",
                            fontSize = 10.sp,
                            color = Color(0xFFB45309)
                        )
                    }
                    Button(
                        onClick = { postNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706))
                    ) {
                        Text(text = if (isKorean) "허용하기" else "Grant", fontSize = 11.sp)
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
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFFE5E7EB), RoundedCornerShape(16.dp))
                                        .clickable {
                                            inputText = testCase.sampleMessage
                                            analysisResult = engine.analyze(testCase.sampleMessage)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = chipLabelFor(testCase.id, isKorean),
                                        fontSize = 12.sp,
                                        color = Color(0xFF1F2937)
                                    )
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

                    // Action Buttons (Local Engine + Gemini AI API)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = { analysisResult = engine.analyze(inputText) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                            ) {
                                Text(text = if (isKorean) "엔진 분석" else "Analyze", fontSize = 12.sp)
                            }

                            Button(
                                onClick = {
                                    if (geminiApiKey.isNotBlank()) {
                                        isAiAnalyzing = true
                                        coroutineScope.launch {
                                            val aiRes = withContext(Dispatchers.IO) {
                                                AiScamAnalysisService.analyzeWithGemini(geminiApiKey, inputText)
                                            }
                                            isAiAnalyzing = false
                                            if (aiRes != null) {
                                                analysisResult = aiRes
                                            } else {
                                                analysisResult = engine.analyze(inputText)
                                            }
                                        }
                                    } else {
                                        showAiSettingsDialog = true
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED))
                            ) {
                                Text(
                                    text = if (isAiAnalyzing) "Analyzing..." else (if (isKorean) "🤖 AI 심층" else "🤖 Gemini AI"),
                                    fontSize = 11.sp,
                                    color = Color.White
                                )
                            }

                            OutlinedButton(
                                onClick = { showAiSettingsDialog = !showAiSettingsDialog },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(text = "⚙️ Key", fontSize = 11.sp)
                            }

                            OutlinedButton(
                                onClick = {
                                    inputText = ""
                                    analysisResult = null
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(text = if (isKorean) "지우기" else "Clear", fontSize = 11.sp)
                            }
                        }
                    }

                    // Optional AI API Setup Card
                    if (showAiSettingsDialog) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F3FF))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isKorean) "🤖 Google Gemini AI 설정" else "🤖 Google Gemini AI API Setup",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = Color(0xFF5B21B6)
                                        )
                                        Text(
                                            text = if (geminiApiKey.isNotBlank()) "✅ Connected" else "⚪ No Key",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (geminiApiKey.isNotBlank()) Color(0xFF059669) else Color(0xFF6B7280)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (isKorean)
                                            "BridgeGuard는 자체 초고속 오프라인 탐지 엔진을 내장하고 있습니다. Google AI Studio (aistudio.google.com)에서 무료 Gemini API Key를 발급받아 등록하면 심층 LLM 분석도 가능합니다. 메시지는 사용자가 버튼을 누를 때만 전송됩니다."
                                        else
                                            "BridgeGuard includes built-in offline threat detection. You can also paste a free Gemini API key from Google AI Studio (aistudio.google.com) for deep LLM analysis. Messages are only sent when you tap the button.",
                                        fontSize = 11.sp,
                                        color = Color(0xFF4B5563)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = aiApiKeyInput,
                                        onValueChange = { aiApiKeyInput = it },
                                        label = { Text("Gemini API Key (AIzaSy...)") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                AiScamAnalysisService.setApiKey(context, aiApiKeyInput)
                                                geminiApiKey = aiApiKeyInput.trim()
                                                showAiSettingsDialog = false
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED))
                                        ) {
                                            Text(text = if (isKorean) "키 저장" else "Save Key", fontSize = 11.sp)
                                        }

                                        if (geminiApiKey.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = {
                                                    aiApiKeyInput = ""
                                                    geminiApiKey = ""
                                                    AiScamAnalysisService.setApiKey(context, "")
                                                },
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(text = if (isKorean) "삭제" else "Remove", fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Analysis Result Card
                    item {
                        analysisResult?.let { result ->
                            AnalysisResultCard(
                                result = result,
                                isKorean = isKorean,
                                onDialNumber = { phone ->
                                    val intent = Intent(Intent.ACTION_DIAL).apply {
                                        data = Uri.parse("tel:$phone")
                                    }
                                    context.startActivity(intent)
                                },
                                onOpenUrl = { url ->
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                }
                            )
                        }
                    }
                }
            }

            1 -> {
                // Tab 1: Shield Alerts (real intercepted notification analysis results only)
                var showAllScans by remember { mutableStateOf(false) }
                val currentDisplayList = if (showAllScans) AlertRepository.allScans else AlertRepository.alerts

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Real-Time Interception Stats Banner
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = if (isKorean) "📡 실시간 인터셉트 상태" else "📡 Real-time Interception Feed",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color(0xFF1F2937)
                                    )
                                    Text(
                                        text = if (isKorean)
                                            "총 검사: ${AlertRepository.totalScannedCount}건 | 차단된 위협: ${AlertRepository.alerts.size}건"
                                        else
                                            "Total Scanned: ${AlertRepository.totalScannedCount} | Threats: ${AlertRepository.alerts.size}",
                                        fontSize = 11.sp,
                                        color = Color(0xFF4B5563)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (isShieldActive) Color(0xFFD1FAE5) else Color(0xFFFEE2E2),
                                            RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (isShieldActive) "ACTIVE" else "OFFLINE",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isShieldActive) Color(0xFF065F46) else Color(0xFFDC2626)
                                    )
                                }
                            }
                        }
                    }

                    // Filter Row: Threats vs All Scans
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (!showAllScans) Color(0xFFDC2626) else Color(0xFFE5E7EB),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { showAllScans = false }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (isKorean)
                                            "🚨 위험 알림 (${AlertRepository.alerts.size})"
                                        else
                                            "🚨 Threats (${AlertRepository.alerts.size})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (!showAllScans) Color.White else Color(0xFF374151)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (showAllScans) Color(0xFF2563EB) else Color(0xFFE5E7EB),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { showAllScans = true }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (isKorean)
                                            "📋 전체 검사 (${AlertRepository.allScans.size})"
                                        else
                                            "📋 All Scanned (${AlertRepository.allScans.size})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (showAllScans) Color.White else Color(0xFF374151)
                                    )
                                }
                            }

                            if (AlertRepository.allScans.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { AlertRepository.clearAlerts() },
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(text = if (isKorean) "기록 지우기" else "Clear", fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    if (currentDisplayList.isEmpty()) {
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
                                        text = if (!showAllScans) {
                                            if (isKorean) "감지된 피싱 알림이 없습니다" else "No threats detected yet"
                                        } else {
                                            if (isKorean) "아직 수신된 알림이 없습니다" else "No notifications intercepted yet"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color(0xFF374151)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (isKorean)
                                            "WhatsApp, 카카오톡, SMS로 메시지가 도착하면 BridgeGuard가 실시간으로 맥락을 분석해 결과를 여기에 표시합니다. 상단의 알림 접근 권한을 켜고 다른 기기에서 메시지를 보내 테스트해 보세요."
                                        else
                                            "BridgeGuard analyzes incoming notifications from WhatsApp, KakaoTalk & SMS in real-time and shows the result here. Enable notification access above, then send a message from another device to test.",
                                        fontSize = 12.sp,
                                        color = Color(0xFF6B7280),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(currentDisplayList) { alert: InterceptedAlert ->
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
                                        "정상(legitimate), 의심(suspicious), 사기(scam), 판단보류(uncertain) 및 오탐(false positive) 시나리오를 자동 검증합니다."
                                    else
                                        "Automatically verifies legitimate, suspicious, scam, uncertain, and false-positive scenarios.",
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
                                        text = "Classification: ${testResult.actualResult.classification.titleEn} | " +
                                            "Risk: ${testResult.actualResult.riskLevel.titleEn} (${testResult.actualResult.riskScore}/100) | " +
                                            "Category: ${testResult.actualResult.primaryCategory.displayNameEn}",
                                        fontSize = 11.sp,
                                        color = Color(0xFF6B7280)
                                    )
                                    testResult.failureReason?.let { reason ->
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "⚠ $reason",
                                            fontSize = 11.sp,
                                            color = Color(0xFFB91C1C)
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
}

@Composable
fun InterceptedAlertItem(
    alert: InterceptedAlert,
    isKorean: Boolean,
    onDialNumber: (String) -> Unit
) {
    val result = alert.analysisResult
    val isThreat = result.classification == MessageClassification.SCAM ||
        result.classification == MessageClassification.SUSPICIOUS

    val (appBadgeBg, appBadgeText) = when {
        alert.packageName.startsWith("com.whatsapp") -> Color(0xFFD1FAE5) to Color(0xFF065F46)
        alert.packageName == "com.kakao.talk" -> Color(0xFFFEF3C7) to Color(0xFF92400E)
        else -> Color(0xFFDBEAFE) to Color(0xFF1E40AF)
    }

    val riskFg = riskTextColor(result.riskLevel)
    val riskBg = riskContainerColor(result.riskLevel)
    val classFg = classificationColor(result.classification)

    val timeFormatted = remember(alert.timestamp) {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(alert.timestamp))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, riskFg.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header with App Badge, Sender and classification badge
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

                    Text(
                        text = timeFormatted,
                        fontSize = 10.sp,
                        color = Color(0xFF9CA3AF)
                    )
                }

                Box(
                    modifier = Modifier
                        .background(riskBg, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = (if (isKorean) result.riskLevel.titleKo else result.riskLevel.titleEn) +
                            " · ${result.riskScore}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = riskFg
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Message text preview
            Text(
                text = alert.originalMessage,
                fontSize = 12.sp,
                color = Color(0xFF374151),
                maxLines = 4
            )

            Spacer(modifier = Modifier.height(6.dp))

            if (isThreat) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .background(classFg, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isKorean) result.classification.titleKo else result.classification.titleEn,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = Color.White
                        )
                    }
                    Text(
                        text = if (isKorean) result.primaryCategory.displayNameKo else result.primaryCategory.displayNameEn,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFFDC2626)
                    )
                }

                // First reason
                result.reasonsEn.firstOrNull()?.let { reason ->
                    Text(
                        text = "• " + (if (isKorean) (result.reasonsKo.firstOrNull() ?: reason) else reason),
                        fontSize = 11.sp,
                        color = Color(0xFFB91C1C)
                    )
                }

                // Emergency Contacts
                if (result.emergencyContacts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (contact in result.emergencyContacts.take(2)) {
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
            } else {
                val safeText = when (result.classification) {
                    MessageClassification.LEGITIMATE ->
                        if (isKorean) "✅ 정상 메시지 - 위험 신호 없음" else "✅ Legitimate - No risk signals detected"
                    MessageClassification.UNCERTAIN ->
                        if (isKorean) "❓ 판단 보류 - 문맥/증거 부족" else "❓ Uncertain - Not enough context to decide"
                    else -> ""
                }
                Text(
                    text = safeText,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = if (result.classification == MessageClassification.UNCERTAIN) Color(0xFF6B7280) else Color(0xFF059669)
                )
            }
        }
    }
}

@Composable
private fun ResultSectionTitle(text: String) {
    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = text,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        color = Color(0xFF374151)
    )
    Spacer(modifier = Modifier.height(3.dp))
}

@Composable
fun AnalysisResultCard(
    result: AnalysisResult,
    isKorean: Boolean,
    onDialNumber: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val riskFg = riskTextColor(result.riskLevel)
    val riskBg = riskContainerColor(result.riskLevel)
    val classFg = classificationColor(result.classification)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, riskFg.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // A. Classification + C. Risk level + D. Confidence
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(classFg, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isKorean) result.classification.titleKo else result.classification.titleEn,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Box(
                        modifier = Modifier
                            .background(riskBg, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = (if (isKorean) "위험도: " else "Risk: ") +
                                (if (isKorean) result.riskLevel.titleKo else result.riskLevel.titleEn),
                            color = riskFg,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    result.confidence?.let { conf ->
                        Text(
                            text = if (isKorean) "신뢰도: $conf%" else "Confidence: $conf%",
                            fontSize = 11.sp,
                            color = Color(0xFF6B7280)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isKorean) result.classification.descriptionKo else result.classification.descriptionEn,
                fontSize = 12.sp,
                color = Color(0xFF4B5563)
            )

            // B. Scam Category
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = (if (isKorean) "유형: " else "Category: ") +
                    (if (isKorean) result.primaryCategory.displayNameKo else result.primaryCategory.displayNameEn),
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = Color(0xFF111827)
            )
            if (result.secondaryCategories.isNotEmpty()) {
                Text(
                    text = (if (isKorean) "＋ " else "+ ") +
                        result.secondaryCategories.joinToString(", ") {
                            if (isKorean) it.displayNameKo else it.displayNameEn
                        },
                    fontSize = 11.sp,
                    color = Color(0xFF6B7280)
                )
            }

            // Engine provenance (honesty about how the verdict was produced)
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = if (result.engineSource == EngineSource.GEMINI_AI) {
                    if (isKorean) "🤖 Gemini AI 분석 결과" else "🤖 Analyzed by Gemini AI"
                } else {
                    if (isKorean) "⚡ 온디바이스 오프라인 엔진 분석" else "⚡ Analyzed by the on-device offline engine"
                },
                fontSize = 10.sp,
                color = Color(0xFF9CA3AF)
            )

            // Intent & requested action (context, not keyword matching)
            ResultSectionTitle(if (isKorean) "메시지 의도" else "Message Intent")
            Text(
                text = if (isKorean) result.intentKo else result.intentEn,
                fontSize = 12.sp,
                color = Color(0xFF1F2937)
            )
            ResultSectionTitle(if (isKorean) "발신자가 요구하는 행동" else "Requested Action")
            Text(
                text = if (isKorean) result.requestedActionKo else result.requestedActionEn,
                fontSize = 12.sp,
                color = Color(0xFF1F2937)
            )

            // E. Why This Message Was Flagged
            if (result.reasonsEn.isNotEmpty()) {
                ResultSectionTitle(if (isKorean) "🚩 이 메시지가 flagged 된 이유" else "🚩 Why This Message Was Flagged")
                val reasons = if (isKorean) result.reasonsKo else result.reasonsEn
                for (reason in reasons) {
                    Text(
                        text = "• $reason",
                        fontSize = 12.sp,
                        color = Color(0xFF1F2937),
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }

            // F. Recommended Action
            if (result.adviceEn.isNotEmpty()) {
                ResultSectionTitle(if (isKorean) "✅ 권장 조치" else "✅ Recommended Action")
                val adviceList = if (isKorean) result.adviceKo else result.adviceEn
                for (advice in adviceList) {
                    Text(
                        text = "✓ $advice",
                        fontSize = 12.sp,
                        color = Color(0xFF1F2937),
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }

            // G. Official Verification
            result.officialVerification?.let { v ->
                if (v.status != VerificationStatus.NOT_APPLICABLE) {
                    ResultSectionTitle(if (isKorean) "🔎 공식 출처 확인" else "🔎 Official Verification")
                    Text(
                        text = if (isKorean) v.sourceNameKo else v.sourceNameEn,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = Color(0xFF1E40AF)
                    )
                    v.sourceUrl?.let { url ->
                        Text(
                            text = url,
                            fontSize = 11.sp,
                            color = Color(0xFF2563EB),
                            modifier = Modifier
                                .padding(vertical = 2.dp)
                                .clickable { onOpenUrl(url) }
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isKorean) v.summaryKo else v.summaryEn,
                        fontSize = 11.sp,
                        color = Color(0xFF6B7280)
                    )
                }
            }

            // Emergency Contacts
            if (result.emergencyContacts.isNotEmpty()) {
                ResultSectionTitle(if (isKorean) "📞 공식 신고 및 확인 기관 (탭하여 통화)" else "📞 Official Helplines (Tap to call)")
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