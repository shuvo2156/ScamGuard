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
import com.bridgeguard.app.domain.model.ScamRiskLevel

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
    var inputText by remember {
        mutableStateOf(ScamEngineVerifier.testSuite.first().sampleMessage)
    }
    var analysisResult by remember {
        mutableStateOf<AnalysisResult?>(engine.analyze(inputText))
    }
    var verificationSummary by remember {
        mutableStateOf<VerificationSummary?>(ScamEngineVerifier.runAllTests(engine))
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

        Spacer(modifier = Modifier.height(12.dp))

        // Tabs: Live Analyzer vs Self-Test Verifier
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
                        text = if (isKorean) "메시지 분석기" else "Live Analyzer",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            )
            Tab(
                selected = selectedTabIndex == 1,
                onClick = { selectedTabIndex = 1 },
                text = {
                    Text(
                        text = if (isKorean) "엔진 자가 검증" else "Engine Self-Test",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedTabIndex == 0) {
            // Live Analyzer View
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
        } else {
            // Engine Self-Test Verification View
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
