package com.bridgeguard.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.bridgeguard.app.domain.engine.UrlInspectionResult
import com.bridgeguard.app.domain.engine.UrlSecurityRegistry
import com.bridgeguard.app.domain.engine.UrlSecurityVerdict
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Real-time link security gate displayed whenever an incoming external link (`ACTION_VIEW`)
 * or an in-app URL is tapped. Validates the destination against [UrlSecurityRegistry]
 * before allowing it to open in an external browser.
 */
@Composable
fun UrlGuardDialog(
    url: String,
    isKorean: Boolean,
    sourceLabel: String = "Link Guard",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var inspection by remember(url) { mutableStateOf(UrlSecurityRegistry.inspectOnDevice(url)) }
    var isLiveChecking by remember(url) { mutableStateOf(true) }
    var browserError by remember(url) { mutableStateOf<String?>(null) }

    LaunchedEffect(url) {
        isLiveChecking = true
        val live = withContext(Dispatchers.IO) {
            UrlSecurityRegistry.inspectRealTime(url)
        }
        inspection = live
        isLiveChecking = false
        UrlSecurityRegistry.recordLinkCheck(live, sourceLabel = sourceLabel)
    }

    val result = inspection
    val verdictColor = when (result.verdict) {
        UrlSecurityVerdict.VERIFIED_SAFE -> BgColors.Green
        UrlSecurityVerdict.UNVERIFIED_CAUTION -> BgColors.Orange
        UrlSecurityVerdict.BLOCKED_DANGEROUS -> BgColors.Red
    }
    val verdictBg = when (result.verdict) {
        UrlSecurityVerdict.VERIFIED_SAFE -> BgColors.GreenDark
        UrlSecurityVerdict.UNVERIFIED_CAUTION -> Color(0xFF2B2010)
        UrlSecurityVerdict.BLOCKED_DANGEROUS -> BgColors.RedDark
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgColors.DeepBg,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(
                    icon = when (result.verdict) {
                        UrlSecurityVerdict.VERIFIED_SAFE -> BgIcons.ShieldCheck
                        UrlSecurityVerdict.UNVERIFIED_CAUTION -> BgIcons.Link
                        UrlSecurityVerdict.BLOCKED_DANGEROUS -> BgIcons.AlertTriangle
                    },
                    bgColor = verdictColor.copy(alpha = 0.2f),
                    tint = verdictColor,
                    sizeDp = 36
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isKorean) "실시간 URL 보안 검증" else "Real-Time Link Guard",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = BgColors.TextPrimary
                    )
                    Text(
                        text = if (isKorean) result.verdict.titleKo else result.verdict.titleEn,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = verdictColor
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isLiveChecking) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BgColors.CardBg, RoundedCornerShape(10.dp))
                            .border(1.dp, BgColors.CardBorder, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = BgColors.Purple,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isKorean)
                                "공식 보안 레지스트리 및 리디렉션 추적 중..."
                            else
                                "Validating domain & tracing redirects against secure registry...",
                            fontSize = 11.sp,
                            color = BgColors.TextSecondary
                        )
                    }
                }

                // Target URL Box
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(verdictBg, RoundedCornerShape(12.dp))
                        .border(1.dp, verdictColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (isKorean) "차단 검사된 도메인" else "Inspected Domain",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BgColors.TextSecondary
                    )
                    Text(
                        text = result.resolvedHost.ifBlank { result.host.ifBlank { "(unknown)" } },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = BgColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = result.originalUrl,
                        fontSize = 11.sp,
                        color = BgColors.TextSecondary
                    )
                    if (result.isRedirected && result.resolvedUrl != result.normalizedUrl) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = (if (isKorean) "최종 연결 주소: " else "Redirects to: ") + result.resolvedUrl,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = verdictColor
                        )
                    }
                    result.registryCategory?.let { cat ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .background(BgColors.Green.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "✓ $cat",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = BgColors.Green
                            )
                        }
                    }
                }

                // Security Findings
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BgColors.CardBg, RoundedCornerShape(12.dp))
                        .border(1.dp, BgColors.CardBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isKorean) "검증 상세 결과" else "Registry & Threat Findings",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BgColors.TextPrimary
                    )
                    val reasons = if (isKorean) result.reasonsKo else result.reasonsEn
                    reasons.forEach { r ->
                        Text(
                            text = "• $r",
                            fontSize = 11.sp,
                            color = BgColors.TextSecondary,
                            lineHeight = 16.sp
                        )
                    }
                }

                if (result.verdict != UrlSecurityVerdict.VERIFIED_SAFE) {
                    val auth = result.authorityReference
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF152038), RoundedCornerShape(12.dp))
                            .border(1.dp, BgColors.Blue.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = if (isKorean)
                                "공식 안전 포털: ${auth.nameKo}"
                            else
                                "Safe Official Portal: ${auth.nameEn}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF93C5FD)
                        )
                        Text(
                            text = "${auth.portalUrl}  •  ☎ ${auth.helpline}",
                            fontSize = 10.sp,
                            color = BgColors.TextSecondary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }

                if (!browserError.isNullOrBlank()) {
                    Text(
                        text = browserError!!,
                        fontSize = 11.sp,
                        color = BgColors.Red
                    )
                }
            }
        },
        confirmButton = {
            when (result.verdict) {
                UrlSecurityVerdict.VERIFIED_SAFE -> {
                    Button(
                        onClick = {
                            val opened = UrlSecurityRegistry.openInExternalBrowser(context, result.resolvedUrl)
                            if (opened) onDismiss()
                            else browserError = if (isKorean) "외부 브라우저 앱을 찾을 수 없습니다." else "No external browser app found."
                        },
                        enabled = !isLiveChecking,
                        colors = ButtonDefaults.buttonColors(containerColor = BgColors.Green)
                    ) {
                        Text(
                            text = if (isKorean) "안전하게 열기" else "Open Safely",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                UrlSecurityVerdict.UNVERIFIED_CAUTION -> {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = BgColors.Purple)
                    ) {
                        Text(
                            text = if (isKorean) "안전하게 닫기" else "Stay Safe",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                UrlSecurityVerdict.BLOCKED_DANGEROUS -> {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = BgColors.Red)
                    ) {
                        Text(
                            text = if (isKorean) "차단 및 닫기" else "Block & Close",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        dismissButton = {
            when (result.verdict) {
                UrlSecurityVerdict.VERIFIED_SAFE -> {
                    TextButton(onClick = onDismiss) {
                        Text(text = if (isKorean) "취소" else "Cancel", color = BgColors.TextSecondary)
                    }
                }

                UrlSecurityVerdict.UNVERIFIED_CAUTION -> {
                    OutlinedButton(
                        onClick = {
                            val opened = UrlSecurityRegistry.openInExternalBrowser(context, result.resolvedUrl)
                            if (opened) onDismiss()
                            else browserError = if (isKorean) "외부 브라우저 앱을 찾을 수 없습니다." else "No external browser app found."
                        },
                        enabled = !isLiveChecking
                    ) {
                        Text(
                            text = if (isKorean) "위험 감수하고 열기" else "Open Anyway",
                            fontSize = 11.sp,
                            color = BgColors.Orange
                        )
                    }
                }

                UrlSecurityVerdict.BLOCKED_DANGEROUS -> {
                    val safePortal = result.authorityReference.portalUrl
                    if (safePortal.isNotBlank() && !safePortal.equals(result.resolvedUrl, ignoreCase = true)) {
                        TextButton(
                            onClick = {
                                val opened = UrlSecurityRegistry.openInExternalBrowser(context, safePortal)
                                if (opened) onDismiss()
                                else browserError = if (isKorean) "외부 브라우저 앱을 찾을 수 없습니다." else "No external browser app found."
                            }
                        ) {
                            Text(
                                text = if (isKorean) "공식 사이트 열기" else "Open Official Portal",
                                fontSize = 11.sp,
                                color = Color(0xFF93C5FD)
                            )
                        }
                    }
                }
            }
        }
    )
}
