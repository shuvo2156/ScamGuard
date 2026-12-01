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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bridgeguard.app.domain.dedup.DedupeSelfTest
import com.bridgeguard.app.domain.engine.VerificationSummary
import com.bridgeguard.app.domain.model.ScamCategory
import com.bridgeguard.app.domain.model.StudentVisaCategory
import com.bridgeguard.app.domain.training.GoldenTimeStep
import com.bridgeguard.app.domain.training.KnowledgeArticle
import com.bridgeguard.app.domain.training.ScamScenarioFlashcard
import com.bridgeguard.app.domain.training.TrainingRepository

@Composable
fun ScamAcademyHubScreen(
    isKorean: Boolean,
    activeVisa: StudentVisaCategory,
    initialSubTab: Int = 0,
    onNavigateToAnalyzer: (String) -> Unit,
    onDialNumber: (String) -> Unit,
    onBack: () -> Unit
) {
    var subTab by remember { mutableStateOf(initialSubTab) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgColors.DeepBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isKorean) "← 도구로 돌아가기" else "← Back to Tools",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = BgColors.Purple,
                modifier = Modifier.clickable { onBack() }
            )
            Text(
                text = if (isKorean) "Scam Academy • ${activeVisa.code}" else "Scam Academy • ${activeVisa.code}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = BgColors.TextSecondary
            )
        }

        TabRow(
            selectedTabIndex = subTab,
            containerColor = BgColors.DeepBg,
            contentColor = BgColors.Purple,
            indicator = { tabPositions ->
                TabRowDefaults.Indicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[subTab]),
                    color = BgColors.Purple,
                    height = 2.5.dp
                )
            }
        ) {
            Tab(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                text = {
                    Text(
                        text = if (isKorean) "레슨" else "Lessons",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (subTab == 0) BgColors.Purple else BgColors.TextSecondary
                    )
                }
            )
            Tab(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                text = {
                    Text(
                        text = if (isKorean) "실전 퀴즈" else "Quiz",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (subTab == 1) BgColors.Purple else BgColors.TextSecondary
                    )
                }
            )
            Tab(
                selected = subTab == 2,
                onClick = { subTab = 2 },
                text = {
                    Text(
                        text = if (isKorean) "사례집" else "Cases",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (subTab == 2) BgColors.Purple else BgColors.TextSecondary
                    )
                }
            )
            Tab(
                selected = subTab == 3,
                onClick = { subTab = 3 },
                text = {
                    Text(
                        text = if (isKorean) "긴급/법령" else "SOS/Law",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (subTab == 3) BgColors.Purple else BgColors.TextSecondary
                    )
                }
            )
        }

        when (subTab) {
            0 -> ScamDetectionLessonsScreen(
                isKorean = isKorean,
                activeVisa = activeVisa,
                onNavigateToScanner = onNavigateToAnalyzer,
                onBack = null
            )
            1 -> InteractiveQuizView(
                isKorean = isKorean,
                onNavigateToAnalyzer = onNavigateToAnalyzer,
                onSwitchToCasebook = { subTab = 2 }
            )
            2 -> ScamCasebookView(
                isKorean = isKorean,
                onNavigateToAnalyzer = onNavigateToAnalyzer,
                onDialNumber = onDialNumber
            )
            3 -> KoreanLawAndGoldenHourView(
                isKorean = isKorean,
                onDialNumber = onDialNumber
            )
        }
    }
}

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
        val correctCount = userAnswers.count { (qIdx, opt) -> opt == questions[qIdx].correctIndex }
        val summary = TrainingRepository.calculateScore(correctCount, questions.size)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(BgColors.DeepBg)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = 24.dp)
        ) {
            item {
                DarkCard(borderColor = BgColors.Purple.copy(alpha = 0.5f)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isKorean) summary.rankTitleKo else summary.rankTitleEn,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isKorean) "사기 판별 자가진단 결과" else "Scam Awareness Evaluation Report",
                            fontSize = 13.sp,
                            color = BgColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .background(BgColors.Purple.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                                .border(1.dp, BgColors.Purple, RoundedCornerShape(14.dp))
                                .padding(horizontal = 24.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "${summary.correctCount} / ${summary.totalQuestions} (${summary.percentage}%)",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (isKorean) summary.adviceKo else summary.adviceEn,
                            fontSize = 13.sp,
                            color = BgColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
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
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BgColors.Purple)
                            ) {
                                Text(text = if (isKorean) "🔄 다시 풀기" else "🔄 Retake", color = Color.White)
                            }
                            OutlinedButton(
                                onClick = onSwitchToCasebook,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(text = if (isKorean) "📖 사례 복습" else "📖 Review", color = BgColors.TextPrimary)
                            }
                        }
                    }
                }
            }
        }
    } else {
        val currentQ = questions[currentIndex]

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(BgColors.DeepBg)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = 24.dp)
        ) {
            item {
                DarkCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .background(BgColors.Purple.copy(alpha = 0.22f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isKorean) currentQ.category.displayNameKo else currentQ.category.displayNameEn,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFC4B5FD)
                            )
                        }
                        Text(
                            text = "${currentIndex + 1} / ${questions.size}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isKorean) currentQ.questionKo else currentQ.questionEn,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = BgColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BgColors.CardBgAlt, RoundedCornerShape(10.dp))
                            .border(1.dp, BgColors.CardBorder, RoundedCornerShape(10.dp))
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "💬 ${currentQ.sourceChannel}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BgColors.TextSecondary
                            )
                            Text(
                                text = if (isKorean) "수신 예시" else "Sample",
                                fontSize = 10.sp,
                                color = BgColors.TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currentQ.messageSnippet,
                            fontSize = 12.sp,
                            color = BgColors.TextPrimary
                        )
                    }
                }
            }

            val options = if (isKorean) currentQ.optionsKo else currentQ.optionsEn
            items(options.indices.toList()) { index ->
                val optionText = options[index]
                val isSelected = selectedOption == index
                val isCorrect = index == currentQ.correctIndex

                val (bgCol, borderCol, textCol) = when {
                    !isSubmitted && isSelected -> Triple(BgColors.Purple.copy(alpha = 0.2f), BgColors.Purple, Color.White)
                    !isSubmitted -> Triple(BgColors.CardBg, BgColors.CardBorder, BgColors.TextPrimary)
                    isSubmitted && isCorrect -> Triple(BgColors.GreenDark, BgColors.Green, BgColors.Green)
                    isSubmitted && isSelected && !isCorrect -> Triple(BgColors.RedDark, BgColors.Red, BgColors.Red)
                    else -> Triple(BgColors.CardBg, BgColors.CardBorder, BgColors.TextMuted)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(bgCol)
                        .border(1.dp, borderCol, RoundedCornerShape(12.dp))
                        .clickable(enabled = !isSubmitted) { selectedOption = index }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = optionText,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected || (isSubmitted && isCorrect)) FontWeight.Bold else FontWeight.Normal,
                        color = textCol,
                        modifier = Modifier.weight(1f)
                    )
                    if (isSubmitted) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isCorrect) "✓" else if (isSelected) "✗" else "",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = if (isCorrect) BgColors.Green else BgColors.Red
                        )
                    }
                }
            }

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
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BgColors.Purple)
                    ) {
                        Text(text = if (isKorean) "답안 제출" else "Submit Answer", color = Color.White)
                    }
                } else {
                    val isCorrect = selectedOption == currentQ.correctIndex
                    DarkCard(
                        containerColor = if (isCorrect) BgColors.GreenDark else BgColors.RedDark,
                        borderColor = if (isCorrect) BgColors.GreenBorder else BgColors.RedBorder
                    ) {
                        Text(
                            text = if (isCorrect) {
                                if (isKorean) "🎉 정답입니다!" else "🎉 Correct Answer!"
                            } else {
                                if (isKorean) "❌ 오답입니다 (주의 필요)" else "❌ Incorrect — High Risk Trap!"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (isCorrect) BgColors.Green else BgColors.Red
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isKorean) currentQ.explanationKo else currentQ.explanationEn,
                            fontSize = 12.sp,
                            color = BgColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(BgColors.CardBg.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "⚖️ " + (if (isKorean) currentQ.legalRiskNoteKo else currentQ.legalRiskNoteEn),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BgColors.TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onNavigateToAnalyzer(currentQ.messageSnippet) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = if (isKorean) "🔬 스캐너 테스트" else "🔬 Test in Scan",
                                    fontSize = 11.sp,
                                    color = BgColors.TextPrimary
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
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BgColors.Purple)
                            ) {
                                Text(
                                    text = if (currentIndex < questions.size - 1) {
                                        if (isKorean) "다음 ➡️" else "Next ➡️"
                                    } else {
                                        if (isKorean) "결과 보기 📊" else "Results 📊"
                                    },
                                    fontSize = 11.sp,
                                    color = Color.White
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
fun ScamCasebookView(
    isKorean: Boolean,
    onNavigateToAnalyzer: (String) -> Unit,
    onDialNumber: (String) -> Unit
) {
    var selectedCategoryFilter by remember { mutableStateOf<ScamCategory?>(null) }

    val filteredScenarios = remember(selectedCategoryFilter) {
        if (selectedCategoryFilter == null) TrainingRepository.scenarios
        else TrainingRepository.scenarios.filter { it.category == selectedCategoryFilter }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgColors.DeepBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 24.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    val isSelected = selectedCategoryFilter == null
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (isSelected) BgColors.Purple else BgColors.CardBg)
                            .border(1.dp, if (isSelected) BgColors.Purple else BgColors.CardBorder, RoundedCornerShape(18.dp))
                            .clickable { selectedCategoryFilter = null }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isKorean) "전체 (${TrainingRepository.scenarios.size})" else "All (${TrainingRepository.scenarios.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
                items(
                    listOf(
                        ScamCategory.ILLEGAL_PART_TIME_JOB,
                        ScamCategory.IMMIGRATION_VISA,
                        ScamCategory.GOVERNMENT_IMPERSONATION,
                        ScamCategory.DELIVERY_CUSTOMS_SMISHING,
                        ScamCategory.MESSENGER_PHISHING
                    )
                ) { cat ->
                    val isSelected = selectedCategoryFilter == cat
                    val label = when (cat) {
                        ScamCategory.ILLEGAL_PART_TIME_JOB -> if (isKorean) "💼 알바/통장" else "💼 Part-time"
                        ScamCategory.IMMIGRATION_VISA -> if (isKorean) "🛂 출입국" else "🛂 Visa"
                        ScamCategory.GOVERNMENT_IMPERSONATION -> if (isKorean) "⚖️ 검찰/경찰" else "⚖️ Police"
                        ScamCategory.DELIVERY_CUSTOMS_SMISHING -> if (isKorean) "📦 택배" else "📦 Parcel"
                        ScamCategory.MESSENGER_PHISHING -> if (isKorean) "💬 메신저" else "💬 Chat"
                        else -> cat.name
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (isSelected) BgColors.Purple else BgColors.CardBg)
                            .border(1.dp, if (isSelected) BgColors.Purple else BgColors.CardBorder, RoundedCornerShape(18.dp))
                            .clickable { selectedCategoryFilter = cat }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) Color.White else BgColors.TextSecondary
                        )
                    }
                }
            }
        }

        items(filteredScenarios) { scenario: ScamScenarioFlashcard ->
            DarkCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .background(BgColors.Orange.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (isKorean) scenario.category.displayNameKo else scenario.category.displayNameEn,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFBBF24)
                        )
                    }
                    Text(
                        text = scenario.sourceChannel,
                        fontSize = 10.sp,
                        color = BgColors.TextMuted
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isKorean) scenario.titleKo else scenario.titleEn,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = (if (isKorean) "🎯 대상: " else "🎯 Target: ") +
                        (if (isKorean) scenario.targetVictimKo else scenario.targetVictimEn),
                    fontSize = 11.sp,
                    color = BgColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BgColors.CardBgAlt, RoundedCornerShape(10.dp))
                        .border(1.dp, BgColors.CardBorder, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = scenario.simulatedMessage,
                        fontSize = 12.sp,
                        color = BgColors.TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isKorean) scenario.scamMechanismKo else scenario.scamMechanismEn,
                    fontSize = 12.sp,
                    color = BgColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                val flags = if (isKorean) scenario.redFlagsKo else scenario.redFlagsEn
                flags.forEach { flag ->
                    Text(
                        text = "🚩 $flag",
                        fontSize = 11.sp,
                        color = Color(0xFFFCA5A5),
                        modifier = Modifier.padding(vertical = 1.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BgColors.RedDark, RoundedCornerShape(8.dp))
                        .border(1.dp, BgColors.RedBorder, RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "⚖️ " + (if (isKorean) scenario.koreanLegalRisksKo else scenario.koreanLegalRisksEn),
                        fontSize = 11.sp,
                        color = Color(0xFFFCA5A5)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onNavigateToAnalyzer(scenario.simulatedMessage) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (isKorean) "🔬 스캔 테스트" else "🔬 Test in Scan",
                            fontSize = 11.sp,
                            color = BgColors.TextPrimary
                        )
                    }
                    Button(
                        onClick = { onDialNumber(scenario.helpline.phoneNumber) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BgColors.Green)
                    ) {
                        Text(text = "📞 ${scenario.helpline.phoneNumber}", fontSize = 11.sp, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun KoreanLawAndGoldenHourView(
    isKorean: Boolean,
    onDialNumber: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgColors.DeepBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 24.dp)
    ) {
        item {
            DarkCard(
                containerColor = BgColors.RedDark,
                borderColor = BgColors.RedBorder
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isKorean) "🚨 10분 골든타임 대응 프로토콜" else "🚨 10-Minute Golden Hour Protocol",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFCA5A5)
                    )
                    Box(
                        modifier = Modifier
                            .background(BgColors.Red, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(text = "SOS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isKorean)
                        "이미 송금했거나 악성 APK를 설치했다면 10분 이내에 아래 순서대로 즉시 신고·차단하세요."
                    else
                        "If you already wired funds or installed an APK, follow these steps within 10 minutes to freeze accounts and protect your visa.",
                    fontSize = 12.sp,
                    color = BgColors.TextPrimary
                )
            }
        }

        items(TrainingRepository.goldenTimeSteps) { step: GoldenTimeStep ->
            DarkCard(borderColor = BgColors.RedBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Step ${step.stepNumber}: " + (if (isKorean) step.titleKo else step.titleEn),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = BgColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .background(BgColors.Red.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(text = step.urgencyLevel, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = BgColors.Red)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isKorean) step.actionKo else step.actionEn,
                    fontSize = 12.sp,
                    color = BgColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onDialNumber(step.contactNumber) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BgColors.Red)
                ) {
                    Text(
                        text = "📞 " + (if (isKorean) step.agencyNameKo else step.agencyNameEn) + " (${step.contactNumber})",
                        fontSize = 11.sp,
                        color = Color.White
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isKorean) "📚 유학생 필수 한국 법령 지식" else "📚 Essential Korean Statutes & Visa Law",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = BgColors.TextPrimary
            )
        }

        items(TrainingRepository.articles) { article: KnowledgeArticle ->
            DarkCard {
                Text(
                    text = if (isKorean) article.titleKo else article.titleEn,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF93C5FD)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "📜 " + (if (isKorean) article.lawNameKo else article.lawNameEn),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BgColors.Blue
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BgColors.RedDark, RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Text(
                        text = "⚠️ " + (if (isKorean) article.penaltyKo else article.penaltyEn),
                        fontSize = 11.sp,
                        color = Color(0xFFFCA5A5)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isKorean) article.corePrincipleKo else article.corePrincipleEn,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = BgColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                val points = if (isKorean) article.keyPointsKo else article.keyPointsEn
                points.forEach { pt ->
                    Text(
                        text = "• $pt",
                        fontSize = 11.sp,
                        color = BgColors.TextSecondary,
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
                        fontSize = 11.sp,
                        color = BgColors.TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun EngineDiagnosticsView(
    isKorean: Boolean,
    verificationSummary: VerificationSummary?,
    onRerunVerification: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val dedupeResults = remember { DedupeSelfTest.run() }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgColors.DeepBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        item {
            if (onBack != null) {
                Text(
                    text = if (isKorean) "← 도구로 돌아가기" else "← Back to Tools",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.Purple,
                    modifier = Modifier
                        .clickable { onBack() }
                        .padding(bottom = 6.dp)
                )
            }
            DarkCard {
                Text(
                    text = if (isKorean) "엔진 및 비자 문맥 자가진단" else "Engine & Visa-Context Diagnostics",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isKorean)
                        "비자 유형별 탐지 규칙(D-2, D-4, D-10, E-7), 스미싱, 정상 메시지 오탐 방지 검증"
                    else
                        "Verifies student visa context rules (D-2, D-4, D-10, E-7), smishing & false-positive prevention",
                    fontSize = 12.sp,
                    color = BgColors.TextSecondary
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
                            fontSize = 15.sp,
                            color = if (summary.allPassed) BgColors.Green else BgColors.Red
                        )
                        Button(
                            onClick = onRerunVerification,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BgColors.Purple)
                        ) {
                            Text(text = if (isKorean) "재실행" else "Re-run", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            DarkCard {
                Text(
                    text = if (isKorean) "중복 알림 방지 검증" else "Duplicate Notification Guard",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                dedupeResults.forEach { check ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = if (check.passed) "✅" else "❌", fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isKorean) check.nameKo else check.nameEn,
                            fontSize = 12.sp,
                            color = BgColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (check.passed) "PASS" else "FAIL",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (check.passed) BgColors.Green else BgColors.Red
                        )
                    }
                }
            }
        }

        verificationSummary?.let { summary ->
            items(summary.results) { testResult ->
                DarkCard(
                    borderColor = if (testResult.passed) BgColors.GreenBorder else BgColors.RedBorder
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isKorean) testResult.testCase.nameKo else testResult.testCase.nameEn,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = BgColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${testResult.testCase.visaCategory.code} • " + if (testResult.passed) "PASS" else "FAIL",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (testResult.passed) BgColors.Green else BgColors.Red
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = testResult.testCase.sampleMessage,
                        fontSize = 12.sp,
                        color = BgColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${testResult.actualResult.classification.titleEn} | Risk: ${testResult.actualResult.riskLevel.titleEn} (${testResult.actualResult.riskScore}/100)",
                        fontSize = 11.sp,
                        color = BgColors.TextMuted
                    )
                    testResult.failureReason?.let { reason ->
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = "⚠ $reason", fontSize = 11.sp, color = BgColors.Red)
                    }
                }
            }
        }
    }
}
