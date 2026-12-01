package com.bridgeguard.app.ui

import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bridgeguard.app.domain.engine.FileRiskVerdict
import com.bridgeguard.app.domain.engine.FileScanResult
import com.bridgeguard.app.domain.engine.FileSecurityScanner
import com.bridgeguard.app.domain.engine.OfficialSourceVerifier
import com.bridgeguard.app.domain.engine.ScamDetectionEngine
import com.bridgeguard.app.domain.engine.ScamEngineVerifier
import com.bridgeguard.app.domain.model.AnalysisResult
import com.bridgeguard.app.domain.model.StudentVisaCategory
import com.bridgeguard.app.domain.model.VisaProfileManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ScanScreen(
    isKorean: Boolean,
    activeVisa: StudentVisaCategory,
    selectedSubTab: Int,
    onSubTabChange: (Int) -> Unit,
    inputText: String,
    onInputTextChange: (String) -> Unit,
    analysisResult: AnalysisResult?,
    onAnalyzeOffline: () -> Unit,
    onAnalyzeAi: () -> Unit,
    isAiAnalyzing: Boolean,
    onClear: () -> Unit,
    onOpenVisaSelector: () -> Unit,
    onSelectVisa: (StudentVisaCategory) -> Unit,
    onDialNumber: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    engine: ScamDetectionEngine
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgColors.DeepBg)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = if (isKorean) "위협 스캐너" else "Threat Scan",
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = BgColors.TextPrimary
            )
            Text(
                text = if (isKorean)
                    "온디바이스 비자-문맥 탐지 + 파일/APK 검사"
                else
                    "On-device visa-context engine + Official Registry",
                fontSize = 12.sp,
                color = BgColors.TextSecondary
            )
        }

        TabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = BgColors.DeepBg,
            contentColor = BgColors.Purple,
            indicator = { tabPositions ->
                TabRowDefaults.Indicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedSubTab]),
                    color = BgColors.Purple,
                    height = 2.5.dp
                )
            }
        ) {
            Tab(
                selected = selectedSubTab == 0,
                onClick = { onSubTabChange(0) },
                text = {
                    Text(
                        text = if (isKorean) "메시지/링크" else "Message",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selectedSubTab == 0) BgColors.Purple else BgColors.TextSecondary
                    )
                }
            )
            Tab(
                selected = selectedSubTab == 1,
                onClick = { onSubTabChange(1) },
                text = {
                    Text(
                        text = if (isKorean) "파일/APK" else "File / APK",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selectedSubTab == 1) BgColors.Purple else BgColors.TextSecondary
                    )
                }
            )
            Tab(
                selected = selectedSubTab == 2,
                onClick = { onSubTabChange(2) },
                text = {
                    Text(
                        text = if (isKorean) "비자 문맥" else "Visa Context",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selectedSubTab == 2) BgColors.Purple else BgColors.TextSecondary
                    )
                }
            )
        }

        when (selectedSubTab) {
            0 -> MessageScanSubTab(
                isKorean = isKorean,
                activeVisa = activeVisa,
                inputText = inputText,
                onInputTextChange = onInputTextChange,
                analysisResult = analysisResult,
                onAnalyzeOffline = onAnalyzeOffline,
                onAnalyzeAi = onAnalyzeAi,
                isAiAnalyzing = isAiAnalyzing,
                onClear = onClear,
                onOpenVisaSelector = onOpenVisaSelector,
                onDialNumber = onDialNumber,
                onOpenUrl = onOpenUrl
            )
            1 -> FileScanSubTab(isKorean = isKorean)
            2 -> VisaContextSubTab(
                isKorean = isKorean,
                activeVisa = activeVisa,
                inputText = inputText,
                onSelectVisa = onSelectVisa,
                onRunInScanner = { sample ->
                    onInputTextChange(sample)
                    onSubTabChange(0)
                },
                engine = engine
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MessageScanSubTab(
    isKorean: Boolean,
    activeVisa: StudentVisaCategory,
    inputText: String,
    onInputTextChange: (String) -> Unit,
    analysisResult: AnalysisResult?,
    onAnalyzeOffline: () -> Unit,
    onAnalyzeAi: () -> Unit,
    isAiAnalyzing: Boolean,
    onClear: () -> Unit,
    onOpenVisaSelector: () -> Unit,
    onDialNumber: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val detectedUrls = remember(inputText) { OfficialSourceVerifier.extractUrls(inputText) }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 24.dp)
    ) {
        // Active Student Visa Pill Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BgColors.CardBg)
                    .border(1.dp, BgColors.Purple.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .clickable { onOpenVisaSelector() }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = BgIcons.VisaId,
                        contentDescription = null,
                        tint = Color(0xFFC4B5FD),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isKorean)
                            "문맥 기준: ${activeVisa.titleKo}"
                        else
                            "Context Mode: ${activeVisa.titleEn}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BgColors.TextPrimary
                    )
                }
                Text(
                    text = if (isKorean) "변경 ›" else "Change ›",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.Purple
                )
            }
        }

        // Input Box
        item {
            OutlinedTextField(
                value = inputText,
                onValueChange = onInputTextChange,
                label = {
                    Text(
                        text = if (isKorean) "의심 문자·링크·알바 공고 붙여넣기" else "Paste suspicious message, link or job offer",
                        color = BgColors.TextSecondary,
                        fontSize = 12.sp
                    )
                },
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    textColor = BgColors.TextPrimary,
                    containerColor = BgColors.CardBg,
                    focusedBorderColor = BgColors.Purple,
                    unfocusedBorderColor = BgColors.CardBorder,
                    cursorColor = BgColors.Purple
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
                maxLines = 6
            )
        }

        // Sample Quick-Fill Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ScamEngineVerifier.testSuite) { tc ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(BgColors.CardBgAlt)
                            .border(1.dp, BgColors.CardBorder, RoundedCornerShape(18.dp))
                            .clickable {
                                onInputTextChange(tc.sampleMessage)
                                onAnalyzeOffline()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isKorean) tc.nameKo.take(18) else tc.nameEn.take(22),
                            fontSize = 11.sp,
                            color = BgColors.TextSecondary
                        )
                    }
                }
            }
        }

        // Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAnalyzeOffline,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BgColors.Purple),
                    modifier = Modifier.weight(1.25f)
                ) {
                    Text(
                        text = if (isKorean) "문맥 스캔" else "Scan Now",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Button(
                    onClick = onAnalyzeAi,
                    enabled = !isAiAnalyzing,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4C1D95)),
                    modifier = Modifier.weight(1.15f)
                ) {
                    if (isAiAnalyzing) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = if (isKorean) "🤖 AI 분석" else "🤖 AI Analyze",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                OutlinedButton(
                    onClick = onClear,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = if (isKorean) "지우기" else "Clear", fontSize = 12.sp, color = BgColors.TextSecondary)
                }
            }
        }

        if (detectedUrls.isNotEmpty()) {
            item {
                val targetUrl = detectedUrls.first().raw
                OutlinedButton(
                    onClick = { onOpenUrl(targetUrl) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isKorean)
                            "🔗 링크 보안 레지스트리 실시간 검증: ${detectedUrls.first().host}"
                        else
                            "🔗 Validate Link in Real-Time Guard: ${detectedUrls.first().host}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF93C5FD)
                    )
                }
            }
        }

        // Result Card
        analysisResult?.let { result ->
            item {
                AnalysisResultCardDark(
                    result = result,
                    isKorean = isKorean,
                    onDialNumber = onDialNumber,
                    onOpenUrl = onOpenUrl
                )
            }
        }
    }
}

@Composable
private fun FileScanSubTab(isKorean: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isScanning by remember { mutableStateOf(false) }
    var scanResult by remember { mutableStateOf<FileScanResult?>(null) }
    var scanError by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            isScanning = true
            scanError = null
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching { FileSecurityScanner.scanUri(context, uri) }
                }
                isScanning = false
                res.onSuccess { scanResult = it }
                    .onFailure { scanError = it.message ?: "Unable to read selected file" }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 28.dp)
    ) {
        // What gets scanned Card (matches Screenshot 3)
        item {
            DarkCard {
                Row(verticalAlignment = Alignment.Top) {
                    IconBadge(
                        icon = BgIcons.ShieldCheck,
                        bgColor = Color(0xFF1F2A44),
                        tint = Color(0xFF93C5FD),
                        sizeDp = 40
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isKorean) "검사 대상 파일" else "What gets scanned",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.Purple
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isKorean)
                                "APK, ZIP, PDF, DOC, EXE, JAR 등 직접 선택한 위험 파일을 기기 내에서 즉시 검사합니다. 파일은 외부로 업로드되지 않으며 SHA-256 지문·바이너리 헤더·사칭 파일명을 분석합니다."
                            else
                                "APK, ZIP, PDF, DOC, EXE, JAR and other risky file types you pick yourself. No file is uploaded — BridgeGuard inspects its SHA-256 fingerprint, binary header, and scam lure indicators on-device.",
                            fontSize = 13.sp,
                            color = BgColors.TextSecondary,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }

        // Purple Gradient Select Files Button (matches Screenshot 3)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(BgColors.PurpleGradient)
                    .clickable(enabled = !isScanning) {
                        filePicker.launch(arrayOf("*/*"))
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = BgIcons.Folder,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isScanning) {
                            if (isKorean) "파일 검사 중..." else "Scanning File..."
                        } else {
                            if (isKorean) "파일 선택 (Select Files)" else "Select Files"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        item {
            Text(
                text = if (isKorean)
                    "다운로드 폴더나 메신저에서 받은 APK, 문서, 압축 파일을 선택하세요. 선택한 파일만 읽으며 저장소 권한이 필요하지 않습니다."
                else
                    "Pick APKs, documents or archives from your Downloads or any folder. BridgeGuard reads only the files you select — no storage permission is needed.",
                fontSize = 13.sp,
                color = BgColors.TextSecondary,
                lineHeight = 19.sp
            )
        }

        if (!scanError.isNullOrBlank()) {
            item {
                DarkCard(containerColor = BgColors.RedDark, borderColor = BgColors.RedBorder) {
                    Text(text = "⚠️ $scanError", fontSize = 12.sp, color = Color(0xFFFCA5A5))
                }
            }
        }

        scanResult?.let { res ->
            item {
                val verdictColor = when (res.riskVerdict) {
                    FileRiskVerdict.HIGH_RISK -> BgColors.Red
                    FileRiskVerdict.CAUTION -> BgColors.Orange
                    FileRiskVerdict.LOW_RISK -> BgColors.Green
                }
                DarkCard(borderColor = verdictColor.copy(alpha = 0.55f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = res.fileName,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .background(verdictColor.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isKorean) res.riskVerdict.labelKo else res.riskVerdict.labelEn,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = verdictColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Ext: .${res.extension} • Size: ${res.fileSizeBytes} bytes",
                        fontSize = 11.sp,
                        color = BgColors.TextSecondary
                    )
                    Text(
                        text = "SHA-256: ${res.sha256.take(24)}...",
                        fontSize = 11.sp,
                        color = BgColors.TextMuted
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    val reasons = if (isKorean) res.reasonsKo else res.reasonsEn
                    reasons.forEach { reason ->
                        Text(
                            text = "• $reason",
                            fontSize = 12.sp,
                            color = BgColors.TextPrimary,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(verdictColor.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = if (isKorean) res.adviceKo else res.adviceEn,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = verdictColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VisaContextSubTab(
    isKorean: Boolean,
    activeVisa: StudentVisaCategory,
    inputText: String,
    onSelectVisa: (StudentVisaCategory) -> Unit,
    onRunInScanner: (String) -> Unit,
    engine: ScamDetectionEngine
) {
    val context = LocalContext.current
    val visaBoost = VisaProfileManager.isVisaBoostEnabled(context)
    val previewResult = remember(inputText, activeVisa, visaBoost) {
        if (inputText.isNotBlank()) engine.analyze(inputText, activeVisa, visaBoost) else null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp)
    ) {
        item {
            DarkCard(borderColor = BgColors.Purple.copy(alpha = 0.5f)) {
                Text(
                    text = if (isKorean) "🎓 학생 비자 문맥 기반 탐지 시스템" else "🎓 Student Visa Context Detection",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isKorean)
                        "유학생의 비자 유형(D-2, D-4, D-10, E-7)에 따라 법적 취업 제한, 스폰서 사기, 세금·등록금 사칭 위험도를 자동으로 조정합니다."
                    else
                        "Select your Korean visa category below. BridgeGuard adapts risk scoring & legal impact warnings to your exact visa status.",
                    fontSize = 12.sp,
                    color = BgColors.TextSecondary
                )
            }
        }

        // Selectable Visa Cards
        items(StudentVisaCategory.values().toList()) { visa ->
            val isSel = visa == activeVisa
            DarkCard(
                containerColor = if (isSel) Color(0xFF191F38) else BgColors.CardBg,
                borderColor = if (isSel) BgColors.Purple else BgColors.CardBorder,
                onClick = { onSelectVisa(visa) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isKorean) visa.titleKo else visa.titleEn,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = BgColors.TextPrimary
                    )
                    Box(
                        modifier = Modifier
                            .background(
                                if (isSel) BgColors.Purple else BgColors.CardBgAlt,
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isSel) (if (isKorean) "활성 ✓" else "Active ✓") else visa.code,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isKorean) visa.workRuleSummaryKo else visa.workRuleSummaryEn,
                    fontSize = 12.sp,
                    color = BgColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                val vectors = if (isKorean) visa.primaryScamVectorsKo else visa.primaryScamVectorsEn
                vectors.forEach { vec ->
                    Text(
                        text = "• $vec",
                        fontSize = 11.sp,
                        color = Color(0xFFC4B5FD),
                        modifier = Modifier.padding(vertical = 1.dp)
                    )
                }
            }
        }

        // Quick Visa-Specific Test Prompts
        item {
            DarkCard {
                Text(
                    text = if (isKorean) "비자별 사기 메시지 테스트" else "Try Visa-Targeted Scam Samples",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                val samples = listOf(
                    "D-4" to "[어학연수생 환영] 입국 6개월 이내도 비자 무관 현금 일당 알바 모집! 텔레그램 문의",
                    "D-10" to "Guaranteed E-7 visa sponsorship job! Pay 500,000 won agency fee at http://e7-visa-agency.example.com",
                    "E-7" to "[국세청] 연말정산 환급금 계좌 본인인증 필요: http://hometax-refund.example.com"
                )
                samples.forEach { (tag, msg) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BgColors.CardBgAlt)
                            .clickable { onRunInScanner(msg) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .background(BgColors.Purple.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(text = tag, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD8B4FE))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = msg,
                            fontSize = 11.sp,
                            color = BgColors.TextSecondary,
                            modifier = Modifier.weight(1f),
                            maxLines = 2
                        )
                    }
                }
                previewResult?.visaContext?.let { vc ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isKorean)
                            "현재 스캐너 입력 결과 (${activeVisa.code}): ${vc.alertTitleKo} — ${vc.impactKo}"
                        else
                            "Current input under ${activeVisa.code}: ${vc.alertTitleEn} — ${vc.impactEn}",
                        fontSize = 11.sp,
                        color = if (vc.visaRiskElevated) BgColors.Red else BgColors.Green
                    )
                }
            }
        }
    }
}
