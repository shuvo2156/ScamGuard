package com.bridgeguard.app.ui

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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bridgeguard.app.domain.dedup.DedupeSelfTest
import com.bridgeguard.app.domain.engine.ScamDetectionEngine
import com.bridgeguard.app.domain.engine.VerificationSummary
import com.bridgeguard.app.domain.model.ScamCategory
import com.bridgeguard.app.domain.training.GoldenTimeStep
import com.bridgeguard.app.domain.training.KnowledgeArticle
import com.bridgeguard.app.domain.training.QuizQuestion
import com.bridgeguard.app.domain.training.ScamScenarioFlashcard
import com.bridgeguard.app.domain.training.TrainingRepository

@Composable
fun ScamCasebookAndLawScreen(
    isKorean: Boolean,
    onNavigateToAnalyzer: (String) -> Unit,
    onDialNumber: (String) -> Unit,
    onNavigateToQuiz: () -> Unit
) {
    var subTabIndex by remember { mutableStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onNavigateToQuiz() },
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF))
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
                        text = if (isKorean) "🎯 사기 판별 실력 자가진단 퀴즈" else "🎯 Test Your Knowledge with the Self-Test Quiz",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFF1D4ED8)
                    )
                    Text(
                        text = if (isKorean) "실제 수신 메시지 판별 문제 풀고 점수 확인하기 (${TrainingRepository.quizQuestions.size}문항)" else "Take the ${TrainingRepository.quizQuestions.size}-question quiz to evaluate your scam awareness",
                        fontSize = 11.sp,
                        color = Color(0xFF3B82F6)
                    )
                }
                Button(
                    onClick = onNavigateToQuiz,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(text = if (isKorean) "퀴즈 시작" else "Start Quiz", fontSize = 11.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Sub-navigation bar
        TabRow(
            selectedTabIndex = subTabIndex,
            containerColor = Color.Transparent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Tab(
                selected = subTabIndex == 0,
                onClick = { subTabIndex = 0 },
                text = {
                    Text(
                        text = if (isKorean) "📖 사례집 (${TrainingRepository.scenarios.size})" else "📖 Casebook (${TrainingRepository.scenarios.size})",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            )
            Tab(
                selected = subTabIndex == 1,
                onClick = { subTabIndex = 1 },
                text = {
                    Text(
                        text = if (isKorean) "⚖️ 법령 & 긴급대응" else "⚖️ Law & Golden Hour",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (subTabIndex) {
            0 -> ScamCasebookView(
                isKorean = isKorean,
                onNavigateToAnalyzer = onNavigateToAnalyzer,
                onDialNumber = onDialNumber
            )
            1 -> KoreanLawAndGoldenHourView(
                isKorean = isKorean,
                onDialNumber = onDialNumber
            )
        }
    }
}

@Composable
fun ScamSelfTestScreen(
    isKorean: Boolean,
    engine: ScamDetectionEngine,
    verificationSummary: VerificationSummary?,
    onRerunVerification: () -> Unit,
    onNavigateToAnalyzer: (String) -> Unit,
    onSwitchToCasebook: () -> Unit
) {
    var subTabIndex by remember { mutableStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = subTabIndex,
            containerColor = Color.Transparent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Tab(
                selected = subTabIndex == 0,
                onClick = { subTabIndex = 0 },
                text = {
                    Text(
                        text = if (isKorean) "🎓 실전 자가진단 퀴즈 (${TrainingRepository.quizQuestions.size}문항)" else "🎓 Knowledge Quiz (${TrainingRepository.quizQuestions.size} Qs)",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            )
            Tab(
                selected = subTabIndex == 1,
                onClick = { subTabIndex = 1 },
                text = {
                    Text(
                        text = if (isKorean) "🛠️ 엔진 규칙 검증" else "🛠️ Engine Diagnostics",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (subTabIndex) {
            0 -> InteractiveQuizView(
                isKorean = isKorean,
                onNavigateToAnalyzer = onNavigateToAnalyzer,
                onSwitchToCasebook = onSwitchToCasebook
            )
            1 -> EngineDiagnosticsView(
                isKorean = isKorean,
                engine = engine,
                verificationSummary = verificationSummary,
                onRerunVerification = onRerunVerification
            )
        }
    }
}

@Composable
fun EngineDiagnosticsView(
    isKorean: Boolean,
    engine: ScamDetectionEngine,
    verificationSummary: VerificationSummary?,
    onRerunVerification: () -> Unit
) {
    val dedupeResults = remember { DedupeSelfTest.run() }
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
                        text = if (isKorean) "엔진 규칙 테스트 리포트 (개발자 진단)" else "Engine Rule Verification Suite",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF111827)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isKorean)
                            "출입국, 보이스피싱, 불법알바, 택배, 계좌 정지, 쿠폰 스미싱 및 정상 시나리오를 자동 검증합니다."
                        else
                            "Automatically verifies legitimate, suspicious, scam, banking, coupon smishing, and false-positive scenarios.",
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
                                onClick = onRerunVerification,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(text = if (isKorean) "테스트 재실행" else "Re-run Suite")
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isKorean) "중복 알림 방지 검증" else "Duplicate Notification Guard",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF111827)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isKorean)
                            "같은 알림이 여러 번 게시되어도 한 번만 감지·알림됩니다."
                        else
                            "A notification re-posted many times is detected and alerted only once.",
                        fontSize = 12.sp,
                        color = Color(0xFF6B7280)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    dedupeResults.forEach { check ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (check.passed) "✅" else "❌",
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isKorean) check.nameKo else check.nameEn,
                                fontSize = 12.sp,
                                color = Color(0xFF1F2937),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (check.passed) "PASS" else "FAIL",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (check.passed) Color(0xFF059669) else Color(0xFFDC2626)
                            )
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

@Composable
fun TrainingAndQuizScreen(
    isKorean: Boolean,
    onNavigateToAnalyzer: (String) -> Unit,
    onDialNumber: (String) -> Unit
) {
    var subTabIndex by remember { mutableStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sub-navigation bar
        TabRow(
            selectedTabIndex = subTabIndex,
            containerColor = Color.Transparent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Tab(
                selected = subTabIndex == 0,
                onClick = { subTabIndex = 0 },
                text = {
                    Text(
                        text = if (isKorean) "🎓 실전 퀴즈" else "🎓 Scam Quiz",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            )
            Tab(
                selected = subTabIndex == 1,
                onClick = { subTabIndex = 1 },
                text = {
                    Text(
                        text = if (isKorean) "📖 사례집 (${TrainingRepository.scenarios.size})" else "📖 Casebook (${TrainingRepository.scenarios.size})",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            )
            Tab(
                selected = subTabIndex == 2,
                onClick = { subTabIndex = 2 },
                text = {
                    Text(
                        text = if (isKorean) "⚖️ 법령 & 긴급대응" else "⚖️ Law & Golden Hour",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (subTabIndex) {
            0 -> InteractiveQuizView(
                isKorean = isKorean,
                onNavigateToAnalyzer = onNavigateToAnalyzer,
                onSwitchToCasebook = { subTabIndex = 1 }
            )
            1 -> ScamCasebookView(
                isKorean = isKorean,
                onNavigateToAnalyzer = onNavigateToAnalyzer,
                onDialNumber = onDialNumber
            )
            2 -> KoreanLawAndGoldenHourView(
                isKorean = isKorean,
                onDialNumber = onDialNumber
            )
        }
    }
}

// -------------------------------------------------------------
// Sub-view 1: Interactive Quiz
// -------------------------------------------------------------
@Composable
fun InteractiveQuizView(
    isKorean: Boolean,
    onNavigateToAnalyzer: (String) -> Unit,
    onSwitchToCasebook: () -> Unit
) {
    val questions = TrainingRepository.quizQuestions
    var currentIndex by remember { mutableStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var isSubmitted by remember { mutableStateOf(false) }
    var userAnswers by remember { mutableStateOf(mutableMapOf<Int, Int>()) }
    var isQuizCompleted by remember { mutableStateOf(false) }

    if (isQuizCompleted) {
        val correctCount = userAnswers.count { (qIdx, opt) ->
            opt == questions[qIdx].correctIndex
        }
        val summary = TrainingRepository.calculateScore(correctCount, questions.size)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = summary.rankTitleEn,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E3A8A)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isKorean) "퀴즈 완료 리포트" else "Scam Awareness Evaluation Report",
                            fontSize = 14.sp,
                            color = Color(0xFF6B7280)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Box(
                            modifier = Modifier
                                .background(Color(0xFFEFF6FF), RoundedCornerShape(12.dp))
                                .padding(horizontal = 24.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "${summary.correctCount} / ${summary.totalQuestions} (${summary.percentage}%)",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF2563EB)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = if (isKorean) summary.adviceKo else summary.adviceEn,
                            fontSize = 13.sp,
                            color = Color(0xFF374151),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    currentIndex = 0
                                    selectedOption = null
                                    isSubmitted = false
                                    userAnswers = mutableMapOf()
                                    isQuizCompleted = false
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                            ) {
                                Text(text = if (isKorean) "🔄 다시 풀기" else "🔄 Retake Quiz")
                            }

                            OutlinedButton(
                                onClick = onSwitchToCasebook,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(text = if (isKorean) "📖 사례집 복습" else "📖 Review Cases")
                            }
                        }
                    }
                }
            }
        }
    } else {
        val currentQ = questions[currentIndex]

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Question Progress Header
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFFEDE9FE), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (isKorean) currentQ.category.displayNameKo else currentQ.category.displayNameEn,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF6D28D9)
                                )
                            }

                            Text(
                                text = "Question ${currentIndex + 1} of ${questions.size}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF6B7280)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = if (isKorean) currentQ.questionKo else currentQ.questionEn,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF111827)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Simulated message snippet in simulated chat bubble
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF3F4F6), RoundedCornerShape(10.dp))
                                .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "💬 " + currentQ.sourceChannel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF4B5563)
                                    )
                                    Text(
                                        text = if (isKorean) "수신 메시지" else "Simulated Message",
                                        fontSize = 10.sp,
                                        color = Color(0xFF9CA3AF)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = currentQ.messageSnippet,
                                    fontSize = 12.sp,
                                    color = Color(0xFF1F2937),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Options list
            val options = if (isKorean) currentQ.optionsKo else currentQ.optionsEn
            items(options.indices.toList()) { index ->
                val optionText = options[index]
                val isSelected = selectedOption == index
                val isCorrect = index == currentQ.correctIndex

                val (bgColor, borderColor, textColor) = when {
                    !isSubmitted && isSelected -> Triple(Color(0xFFEFF6FF), Color(0xFF3B82F6), Color(0xFF1E40AF))
                    !isSubmitted -> Triple(Color.White, Color(0xFFE5E7EB), Color(0xFF374151))
                    isSubmitted && isCorrect -> Triple(Color(0xFFECFDF5), Color(0xFF10B981), Color(0xFF065F46))
                    isSubmitted && isSelected && !isCorrect -> Triple(Color(0xFFFEF2F2), Color(0xFFEF4444), Color(0xFF991B1B))
                    else -> Triple(Color.White, Color(0xFFE5E7EB), Color(0xFF9CA3AF))
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isSubmitted) {
                            selectedOption = index
                        }
                        .border(1.dp, borderColor, RoundedCornerShape(10.dp)),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = bgColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = optionText,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected || (isSubmitted && isCorrect)) FontWeight.Bold else FontWeight.Normal,
                            color = textColor,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSubmitted) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isCorrect) "✓" else if (isSelected) "✗" else "",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = if (isCorrect) Color(0xFF059669) else Color(0xFFDC2626)
                            )
                        }
                    }
                }
            }

            // Action / Submit Button or Explanation
            item {
                if (!isSubmitted) {
                    Button(
                        onClick = {
                            if (selectedOption != null) {
                                isSubmitted = true
                                val newMap = userAnswers.toMutableMap()
                                newMap[currentIndex] = selectedOption!!
                                userAnswers = newMap
                            }
                        },
                        enabled = selectedOption != null,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        Text(text = if (isKorean) "답안 제출" else "Submit Answer")
                    }
                } else {
                    // Feedback & Explanation Card
                    val isCorrect = selectedOption == currentQ.correctIndex
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (isCorrect) Color(0xFFA7F3D0) else Color(0xFFFECACA), RoundedCornerShape(12.dp)),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isCorrect) Color(0xFFF0FDF4) else Color(0xFFFFF1F2)
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (isCorrect) {
                                    if (isKorean) "🎉 정답입니다!" else "🎉 Correct Answer!"
                                } else {
                                    if (isKorean) "❌ 오답입니다 (주의 필요)" else "❌ Incorrect — High Risk Trap!"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (isCorrect) Color(0xFF065F46) else Color(0xFF991B1B)
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = if (isKorean) currentQ.explanationKo else currentQ.explanationEn,
                                fontSize = 12.sp,
                                color = Color(0xFF1F2937)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "⚖️ " + (if (isKorean) currentQ.legalRiskNoteKo else currentQ.legalRiskNoteEn),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF374151)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onNavigateToAnalyzer(currentQ.messageSnippet)
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (isKorean) "🔬 분석기 검사" else "🔬 Test in Engine",
                                        fontSize = 11.sp
                                    )
                                }

                                Button(
                                    onClick = {
                                        if (currentIndex < questions.size - 1) {
                                            currentIndex++
                                            selectedOption = null
                                            isSubmitted = false
                                        } else {
                                            isQuizCompleted = true
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                                ) {
                                    Text(
                                        text = if (currentIndex < questions.size - 1) {
                                            if (isKorean) "다음 문제 ➡️" else "Next ➡️"
                                        } else {
                                            if (isKorean) "결과 리포트 📊" else "See Results 📊"
                                        },
                                        fontSize = 11.sp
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

// -------------------------------------------------------------
// Sub-view 2: Scam Casebook (Flashcards)
// -------------------------------------------------------------
@Composable
fun ScamCasebookView(
    isKorean: Boolean,
    onNavigateToAnalyzer: (String) -> Unit,
    onDialNumber: (String) -> Unit
) {
    var selectedCategoryFilter by remember { mutableStateOf<ScamCategory?>(null) }

    val filteredScenarios = remember(selectedCategoryFilter) {
        if (selectedCategoryFilter == null) {
            TrainingRepository.scenarios
        } else {
            TrainingRepository.scenarios.filter { it.category == selectedCategoryFilter }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Category Filter Chips
        item {
            Text(
                text = if (isKorean) "사기 유형 필터:" else "Filter by Scam Category:",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF374151)
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    val isSelected = selectedCategoryFilter == null
                    Box(
                        modifier = Modifier
                            .background(
                                if (isSelected) Color(0xFF2563EB) else Color(0xFFE5E7EB),
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { selectedCategoryFilter = null }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isKorean) "전체 (${TrainingRepository.scenarios.size})" else "All (${TrainingRepository.scenarios.size})",
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) Color.White else Color(0xFF1F2937)
                        )
                    }
                }

                items(listOf(
                    ScamCategory.ILLEGAL_PART_TIME_JOB,
                    ScamCategory.IMMIGRATION_VISA,
                    ScamCategory.GOVERNMENT_IMPERSONATION,
                    ScamCategory.DELIVERY_CUSTOMS_SMISHING,
                    ScamCategory.MESSENGER_PHISHING
                )) { cat ->
                    val isSelected = selectedCategoryFilter == cat
                    val label = when (cat) {
                        ScamCategory.ILLEGAL_PART_TIME_JOB -> if (isKorean) "💼 알바/통장" else "💼 Part-time"
                        ScamCategory.IMMIGRATION_VISA -> if (isKorean) "🛂 출입국/비자" else "🛂 Visa"
                        ScamCategory.GOVERNMENT_IMPERSONATION -> if (isKorean) "⚖️ 검찰/경찰" else "⚖️ Prosecution"
                        ScamCategory.DELIVERY_CUSTOMS_SMISHING -> if (isKorean) "📦 택배/APK" else "📦 Delivery"
                        ScamCategory.MESSENGER_PHISHING -> if (isKorean) "💬 메신저/기프트" else "💬 Messenger"
                        else -> cat.name
                    }

                    Box(
                        modifier = Modifier
                            .background(
                                if (isSelected) Color(0xFF2563EB) else Color(0xFFE5E7EB),
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { selectedCategoryFilter = cat }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) Color.White else Color(0xFF1F2937)
                        )
                    }
                }
            }
        }

        // Scenario Flashcards
        items(filteredScenarios) { scenario: ScamScenarioFlashcard ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Header Tag & Channel
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFFEF3C7), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (isKorean) scenario.category.displayNameKo else scenario.category.displayNameEn,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF92400E)
                            )
                        }

                        Text(
                            text = "Channel: " + scenario.sourceChannel,
                            fontSize = 11.sp,
                            color = Color(0xFF6B7280)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (isKorean) scenario.titleKo else scenario.titleEn,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF111827)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = (if (isKorean) "🎯 타겟 대상: " else "🎯 Target: ") +
                            (if (isKorean) scenario.targetVictimKo else scenario.targetVictimEn),
                        fontSize = 11.sp,
                        color = Color(0xFF4B5563)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Simulated Phishing Message Bubble
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF9FAFB), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Column {
                            Text(
                                text = if (isKorean) "실제 피싱 수신 예시:" else "Simulated Phishing Message:",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF9CA3AF)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = scenario.simulatedMessage,
                                fontSize = 12.sp,
                                color = Color(0xFF1F2937),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Mechanism
                    Text(
                        text = if (isKorean) "사기 수법 (How it Works):" else "Scam Mechanism:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF374151)
                    )
                    Text(
                        text = if (isKorean) scenario.scamMechanismKo else scenario.scamMechanismEn,
                        fontSize = 12.sp,
                        color = Color(0xFF4B5563)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Red Flags
                    Text(
                        text = if (isKorean) "🚨 식별 가능한 징후 (Red Flags):" else "🚨 Key Red Flags:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFDC2626)
                    )
                    val redFlags = if (isKorean) scenario.redFlagsKo else scenario.redFlagsEn
                    for (flag in redFlags) {
                        Text(
                            text = "• $flag",
                            fontSize = 11.sp,
                            color = Color(0xFF1F2937),
                            modifier = Modifier.padding(vertical = 1.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Legal Consequences Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFFEF2F2), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFFFECACA), RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Column {
                            Text(
                                text = if (isKorean) "⚖️ 한국 법령 및 법적 처벌 위험:" else "⚖️ Korean Legal & Visa Ramifications:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF991B1B)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (isKorean) scenario.koreanLegalRisksKo else scenario.koreanLegalRisksEn,
                                fontSize = 11.sp,
                                color = Color(0xFF7F1D1D)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Actions: Test in Analyzer & Dial helpline
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onNavigateToAnalyzer(scenario.simulatedMessage) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(text = if (isKorean) "🔬 분석기에서 검사" else "🔬 Test in Engine", fontSize = 11.sp)
                        }

                        Button(
                            onClick = { onDialNumber(scenario.helpline.phoneNumber) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857))
                        ) {
                            Text(text = "📞 ${scenario.helpline.phoneNumber}", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Sub-view 3: Korean Law & 10-Minute Golden Hour Guide
// -------------------------------------------------------------
@Composable
fun KoreanLawAndGoldenHourView(
    isKorean: Boolean,
    onDialNumber: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Golden Hour Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isKorean) "🚨 10분 골든타임 긴급 행동 요령" else "🚨 10-Minute Golden Time Protocol",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF991B1B)
                        )
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFDC2626), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "EMERGENCY",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = if (isKorean)
                            "이미 돈을 보냈거나 악성 앱을 설치했다면 지체 없이 아래 단계대로 즉시 조치하십시오. 10분 이내 신고 시 계좌를 동결하여 피해금을 지킬 수 있습니다."
                        else
                            "If you already transferred money or installed an APK, execute these steps immediately. Freezing the account within 10 minutes is critical to saving your funds.",
                        fontSize = 12.sp,
                        color = Color(0xFF7F1D1D)
                    )
                }
            }
        }

        // Golden Hour Steps
        items(TrainingRepository.goldenTimeSteps) { step: GoldenTimeStep ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Step ${step.stepNumber}: " + (if (isKorean) step.titleKo else step.titleEn),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF111827),
                            modifier = Modifier.weight(1f)
                        )

                        Box(
                            modifier = Modifier
                                .background(Color(0xFFFEE2E2), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = step.urgencyLevel,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFDC2626)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = if (isKorean) step.actionKo else step.actionEn,
                        fontSize = 12.sp,
                        color = Color(0xFF374151)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = { onDialNumber(step.contactNumber) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                    ) {
                        Text(
                            text = "📞 " + (if (isKorean) step.agencyNameKo else step.agencyNameEn) + " (${step.contactNumber})",
                            fontSize = 11.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Legal Knowledge Articles Header
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isKorean) "📚 유학생 필수 한국 법령 지식" else "📚 Essential Korean Statutes & Legal Facts",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1F2937)
            )
            Text(
                text = if (isKorean)
                    "한국 사법체계는 유학생의 부지(모름)를 감경 사유로 인정하지 않습니다. 법적 위험을 미리 숙지하세요."
                else
                    "Korean courts do not accept ignorance of the law as an excuse. Understand your legal responsibilities.",
                fontSize = 12.sp,
                color = Color(0xFF6B7280)
            )
        }

        // Articles List
        items(TrainingRepository.articles) { article: KnowledgeArticle ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (isKorean) article.titleKo else article.titleEn,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E3A8A)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "📜 " + (if (isKorean) article.lawNameKo else article.lawNameEn),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2563EB)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Penalty box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFFEF2F2), RoundedCornerShape(6.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "⚠️ " + (if (isKorean) article.penaltyKo else article.penaltyEn),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF991B1B)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (isKorean) "핵심 원칙: " + article.corePrincipleKo else "Core Principle: " + article.corePrincipleEn,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF1F2937)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    val points = if (isKorean) article.keyPointsKo else article.keyPointsEn
                    for (point in points) {
                        Text(
                            text = "• $point",
                            fontSize = 11.sp,
                            color = Color(0xFF4B5563),
                            modifier = Modifier.padding(vertical = 1.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = { onDialNumber(article.helpline.phoneNumber) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "📞 " + (if (isKorean) article.helpline.nameKo else article.helpline.nameEn) + " (${article.helpline.phoneNumber})",
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}
