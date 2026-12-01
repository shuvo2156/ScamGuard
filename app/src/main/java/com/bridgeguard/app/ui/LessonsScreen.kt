package com.bridgeguard.app.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bridgeguard.app.domain.model.StudentVisaCategory
import com.bridgeguard.app.domain.training.LessonProgressManager
import com.bridgeguard.app.domain.training.ScamLesson
import com.bridgeguard.app.domain.training.TrainingRepository

@Composable
fun ScamDetectionLessonsScreen(
    isKorean: Boolean,
    activeVisa: StudentVisaCategory,
    onNavigateToScanner: (String) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val allLessons = TrainingRepository.lessons
    var completedIds by remember { mutableStateOf(LessonProgressManager.getCompletedLessonIds(context)) }
    var visaFilter by remember { mutableStateOf<StudentVisaCategory?>(null) }
    var activeLesson by remember { mutableStateOf<ScamLesson?>(null) }

    val visibleLessons = remember(visaFilter) {
        if (visaFilter == null) allLessons
        else allLessons.filter { visaFilter in it.targetVisas }
    }

    if (activeLesson != null) {
        BackHandler(enabled = true) {
            activeLesson = null
        }
        LessonDetailView(
            lesson = activeLesson!!,
            isKorean = isKorean,
            isCompleted = activeLesson!!.id in completedIds,
            onMarkCompleted = { lessonId ->
                completedIds = LessonProgressManager.markCompleted(context, lessonId)
            },
            onTestInScanner = { sample ->
                onNavigateToScanner(sample)
            },
            onBack = { activeLesson = null }
        )
        return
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (onBack != null) {
                        Text(
                            text = if (isKorean) "← 도구로 돌아가기" else "← Back to Tools",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BgColors.Purple,
                            modifier = Modifier
                                .clickable { onBack() }
                                .padding(bottom = 4.dp)
                        )
                    }
                    Text(
                        text = if (isKorean) "🎓 사기 탐지 레슨" else "🎓 Scam Detection Lessons",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = BgColors.TextPrimary
                    )
                    Text(
                        text = if (isKorean)
                            "유학생 비자 유형별 실제 사기 수법과 단서 식별 훈련"
                        else
                            "Step-by-step lessons tailored to Korean student visa contexts",
                        fontSize = 12.sp,
                        color = BgColors.TextSecondary
                    )
                }
            }
        }

        // Progress Overview Card
        item {
            val doneCount = completedIds.size
            val totalCount = allLessons.size
            val progress = if (totalCount > 0) doneCount.toFloat() / totalCount.toFloat() else 0f

            DarkCard(
                containerColor = BgColors.GreenDark,
                borderColor = BgColors.GreenBorder
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = BgIcons.Graduation, bgColor = BgColors.Green.copy(alpha = 0.2f), tint = BgColors.Green)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isKorean) "학습 진행률" else "Your Academy Progress",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = BgColors.TextPrimary
                            )
                            Text(
                                text = if (isKorean)
                                    "$doneCount / $totalCount 레슨 완료 • 내 비자: ${activeVisa.code}"
                                else
                                    "$doneCount / $totalCount lessons completed • Active Visa: ${activeVisa.code}",
                                fontSize = 12.sp,
                                color = BgColors.TextSecondary
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .background(BgColors.Green.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = BgColors.Green
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = progress,
                    color = BgColors.Green,
                    trackColor = BgColors.CardBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }

        // Filter by Student Visa
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    val sel = visaFilter == null
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (sel) BgColors.Purple else BgColors.CardBg)
                            .border(1.dp, if (sel) BgColors.Purple else BgColors.CardBorder, RoundedCornerShape(20.dp))
                            .clickable { visaFilter = null }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isKorean) "전체 (${allLessons.size})" else "All (${allLessons.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
                val filterable = listOf(
                    StudentVisaCategory.D2_UNIVERSITY,
                    StudentVisaCategory.D4_LANGUAGE,
                    StudentVisaCategory.D10_JOB_SEEKER,
                    StudentVisaCategory.E7_GRADUATE_WORKER
                )
                items(filterable) { visa ->
                    val sel = visaFilter == visa
                    val isMine = visa == activeVisa
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (sel) BgColors.Purple else BgColors.CardBg)
                            .border(
                                1.dp,
                                if (sel) BgColors.Purple else if (isMine) BgColors.Green else BgColors.CardBorder,
                                RoundedCornerShape(20.dp)
                            )
                            .clickable { visaFilter = visa }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isMine) "${visa.code} ★" else visa.code,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (sel) Color.White else if (isMine) BgColors.Green else BgColors.TextSecondary
                        )
                    }
                }
            }
        }

        // Lesson Cards
        items(visibleLessons) { lesson ->
            val isDone = lesson.id in completedIds
            val matchesMyVisa = activeVisa in lesson.targetVisas

            DarkCard(
                borderColor = if (isDone) BgColors.GreenBorder else if (matchesMyVisa) BgColors.Purple.copy(alpha = 0.5f) else BgColors.CardBorder,
                onClick = { activeLesson = lesson }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .background(BgColors.Purple.copy(alpha = 0.22f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (isKorean) "레슨 ${lesson.lessonNumber} • ${lesson.durationMinutes}분" else "Lesson ${lesson.lessonNumber} • ${lesson.durationMinutes} min",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFC4B5FD)
                            )
                        }
                        if (matchesMyVisa) {
                            Box(
                                modifier = Modifier
                                    .background(BgColors.Blue.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (isKorean) "${activeVisa.code} 추천" else "For ${activeVisa.code}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BgColors.Blue
                                )
                            }
                        }
                    }

                    Text(
                        text = if (isDone) (if (isKorean) "완료 ✓" else "Completed ✓") else (if (isKorean) "학습하기 →" else "Start →"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDone) BgColors.Green else BgColors.Purple
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isKorean) lesson.titleKo else lesson.titleEn,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (isKorean) lesson.subtitleKo else lesson.subtitleEn,
                    fontSize = 12.sp,
                    color = BgColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    lesson.targetVisas.forEach { v ->
                        Box(
                            modifier = Modifier
                                .background(BgColors.CardBgAlt, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(text = v.code, fontSize = 10.sp, color = BgColors.TextSecondary)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .background(BgColors.CardBgAlt, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isKorean) "${lesson.clues.size}개 위험 단서" else "${lesson.clues.size} red-flag clues",
                            fontSize = 10.sp,
                            color = BgColors.Orange
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonDetailView(
    lesson: ScamLesson,
    isKorean: Boolean,
    isCompleted: Boolean,
    onMarkCompleted: (String) -> Unit,
    onTestInScanner: (String) -> Unit,
    onBack: () -> Unit
) {
    var selectedClueIndex by remember { mutableStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var isCheckSubmitted by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgColors.DeepBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isKorean) "← 레슨 목록" else "← All Lessons",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.Purple,
                    modifier = Modifier.clickable { onBack() }
                )
                if (isCompleted) {
                    Box(
                        modifier = Modifier
                            .background(BgColors.Green.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (isKorean) "수료 완료 ✓" else "Completed ✓",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.Green
                        )
                    }
                }
            }
        }

        // Lesson Hero Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BgColors.PurpleGradient, RoundedCornerShape(18.dp))
                    .padding(18.dp)
            ) {
                Text(
                    text = if (isKorean) "레슨 ${lesson.lessonNumber} • ${lesson.durationMinutes}분 코스" else "LESSON ${lesson.lessonNumber} • ${lesson.durationMinutes} MIN",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isKorean) lesson.titleKo else lesson.titleEn,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isKorean) lesson.overviewKo else lesson.overviewEn,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.92f),
                    lineHeight = 18.sp
                )
            }
        }

        // Step 1: Message Anatomy & Interactive Red Flags
        item {
            DarkCard {
                Text(
                    text = if (isKorean) "1. 사기 메시지 해부 (단서를 탭해보세요)" else "1. Message Anatomy (Tap Clues Below)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = BgColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BgColors.CardBgAlt, RoundedCornerShape(10.dp))
                        .border(1.dp, BgColors.CardBorder, RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = lesson.sampleScamMessage,
                        fontSize = 13.sp,
                        color = BgColors.TextPrimary,
                        lineHeight = 19.sp
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                lesson.clues.forEachIndexed { idx, clue ->
                    val isSelected = selectedClueIndex == idx
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) BgColors.RedDark else BgColors.CardBgAlt)
                            .border(
                                1.dp,
                                if (isSelected) BgColors.Red else BgColors.CardBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { selectedClueIndex = idx }
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "🚩 \"${clue.triggerText}\"",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.Red
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isKorean) clue.clueTitleKo else clue.clueTitleEn,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.TextPrimary
                        )
                        if (isSelected) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isKorean) clue.explanationKo else clue.explanationEn,
                                fontSize = 12.sp,
                                color = BgColors.TextSecondary,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onTestInScanner(lesson.sampleScamMessage) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isKorean) "🔬 내 비자 문맥으로 실시간 스캔하기" else "🔬 Test This Message in Live Scanner",
                        fontSize = 12.sp,
                        color = BgColors.Purple,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Step 2: Student Visa & Korean Law Impact
        item {
            DarkCard(
                containerColor = Color(0xFF151E33),
                borderColor = BgColors.Purple.copy(alpha = 0.45f)
            ) {
                Text(
                    text = if (isKorean) "2. 유학생 비자 및 한국 법령 영향" else "2. Student Visa & Korean Law Impact",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color(0xFFC4B5FD)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isKorean) lesson.visaLawImpactKo else lesson.visaLawImpactEn,
                    fontSize = 12.sp,
                    color = BgColors.TextPrimary,
                    lineHeight = 18.sp
                )
            }
        }

        // Step 3: Mini Comprehension Check
        item {
            DarkCard {
                Text(
                    text = if (isKorean) "3. 레슨 확인 퀴즈 (정답 시 수료 처리)" else "3. Quick Lesson Check (Complete Lesson)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = BgColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isKorean) lesson.checkQuestionKo else lesson.checkQuestionEn,
                    fontSize = 13.sp,
                    color = BgColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                val opts = if (isKorean) lesson.checkOptionsKo else lesson.checkOptionsEn
                opts.forEachIndexed { idx, optText ->
                    val isSel = selectedOption == idx
                    val isCorrect = idx == lesson.checkCorrectIndex
                    val borderCol = when {
                        !isCheckSubmitted && isSel -> BgColors.Purple
                        isCheckSubmitted && isCorrect -> BgColors.Green
                        isCheckSubmitted && isSel && !isCorrect -> BgColors.Red
                        else -> BgColors.CardBorder
                    }
                    val bgCol = when {
                        !isCheckSubmitted && isSel -> BgColors.Purple.copy(alpha = 0.16f)
                        isCheckSubmitted && isCorrect -> BgColors.GreenDark
                        isCheckSubmitted && isSel && !isCorrect -> BgColors.RedDark
                        else -> BgColors.CardBgAlt
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bgCol)
                            .border(1.dp, borderCol, RoundedCornerShape(10.dp))
                            .clickable(enabled = !isCheckSubmitted) { selectedOption = idx }
                            .padding(12.dp)
                    ) {
                        Text(
                            text = optText,
                            fontSize = 12.sp,
                            color = BgColors.TextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                if (!isCheckSubmitted) {
                    Button(
                        onClick = {
                            if (selectedOption != null) {
                                isCheckSubmitted = true
                                if (selectedOption == lesson.checkCorrectIndex) {
                                    onMarkCompleted(lesson.id)
                                }
                            }
                        },
                        enabled = selectedOption != null,
                        colors = ButtonDefaults.buttonColors(containerColor = BgColors.Purple),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = if (isKorean) "정답 확인 및 레슨 완료" else "Check & Complete Lesson", color = Color.White)
                    }
                } else {
                    val passed = selectedOption == lesson.checkCorrectIndex
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (passed) BgColors.GreenDark else BgColors.RedDark, RoundedCornerShape(10.dp))
                            .border(1.dp, if (passed) BgColors.GreenBorder else BgColors.RedBorder, RoundedCornerShape(10.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = if (passed) {
                                if (isKorean) "🎉 레슨 수료 완료!" else "🎉 Lesson Completed!"
                            } else {
                                if (isKorean) "❌ 다시 시도해보세요" else "❌ Try Again"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (passed) BgColors.Green else BgColors.Red
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isKorean) lesson.checkExplanationKo else lesson.checkExplanationEn,
                            fontSize = 12.sp,
                            color = BgColors.TextPrimary
                        )
                        if (!passed) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    isCheckSubmitted = false
                                    selectedOption = null
                                }
                            ) {
                                Text(text = if (isKorean) "다시 풀기" else "Retry", color = BgColors.TextPrimary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
