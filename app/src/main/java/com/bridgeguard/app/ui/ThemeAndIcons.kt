package com.bridgeguard.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bridgeguard.app.domain.model.AnalysisResult
import com.bridgeguard.app.domain.model.EngineSource
import com.bridgeguard.app.domain.model.MessageClassification
import com.bridgeguard.app.domain.model.ScamRiskLevel
import com.bridgeguard.app.domain.model.StudentVisaCategory
import com.bridgeguard.app.domain.model.VerificationStatus

object BgColors {
    val DeepBg = Color(0xFF0B0E17)
    val NavBg = Color(0xFF0E1320)
    val CardBg = Color(0xFF141A29)
    val CardBgAlt = Color(0xFF192135)
    val CardBorder = Color(0xFF232C42)

    val Purple = Color(0xFF7B61FF)
    val PurpleDeep = Color(0xFF5B3DF5)
    val PurpleGradient = Brush.linearGradient(listOf(Color(0xFF6B63FF), Color(0xFF8A4FFF)))

    val Green = Color(0xFF22C55E)
    val GreenDark = Color(0xFF0F2B21)
    val GreenBorder = Color(0xFF1E563B)
    val GreenGradient = Brush.linearGradient(listOf(Color(0xFF22C55E), Color(0xFF15803D)))

    val Red = Color(0xFFEF4444)
    val RedDark = Color(0xFF2B141A)
    val RedBorder = Color(0xFF5E232B)
    val RedGradient = Brush.linearGradient(listOf(Color(0xFFEA4C37), Color(0xFFC9302C)))

    val Orange = Color(0xFFD97706)
    val OrangeGradient = Brush.linearGradient(listOf(Color(0xFFE07A12), Color(0xFFC55D09)))

    val Blue = Color(0xFF0EA5E9)
    val BlueGradient = Brush.linearGradient(listOf(Color(0xFF18A0FB), Color(0xFF0284C7)))

    val TealGradient = Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF047857)))
    val SlateGradient = Brush.linearGradient(listOf(Color(0xFF475569), Color(0xFF334155)))

    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
}

object BgIcons {
    private fun strokeIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    val Home: ImageVector by lazy {
        strokeIcon("NavHome") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 3f); horizontalLineTo(10f); verticalLineTo(10f); horizontalLineTo(3f); close()
                moveTo(14f, 3f); horizontalLineTo(21f); verticalLineTo(10f); horizontalLineTo(14f); close()
                moveTo(3f, 14f); horizontalLineTo(10f); verticalLineTo(21f); horizontalLineTo(3f); close()
                moveTo(14f, 14f); horizontalLineTo(21f); verticalLineTo(21f); horizontalLineTo(14f); close()
            }
        }
    }

    val ShieldPulse: ImageVector by lazy {
        strokeIcon("ShieldPulse") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 2f); lineTo(4f, 5.5f); verticalLineTo(11f)
                curveTo(4f, 16.5f, 7.4f, 20.8f, 12f, 22f)
                curveTo(16.6f, 20.8f, 20f, 16.5f, 20f, 11f)
                verticalLineTo(5.5f); close()
            }
            path(stroke = s, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7.5f, 12f); lineTo(9.8f, 12f); lineTo(11.1f, 9.2f); lineTo(12.9f, 14.8f); lineTo(14.3f, 12f); lineTo(16.5f, 12f)
            }
        }
    }

    val ShieldCheck: ImageVector by lazy {
        strokeIcon("ShieldCheck") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 2f); lineTo(4f, 5.5f); verticalLineTo(11f)
                curveTo(4f, 16.5f, 7.4f, 20.8f, 12f, 22f)
                curveTo(16.6f, 20.8f, 20f, 16.5f, 20f, 11f)
                verticalLineTo(5.5f); close()
            }
            path(stroke = s, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 12f); lineTo(11f, 14f); lineTo(15.5f, 9.5f)
            }
        }
    }

    val HexScan: ImageVector by lazy {
        strokeIcon("HexScan") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 2.5f); lineTo(20f, 7f); verticalLineTo(17f); lineTo(12f, 21.5f); lineTo(4f, 17f); verticalLineTo(7f); close()
            }
            path(stroke = s, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 8f); lineTo(15.5f, 10f); verticalLineTo(14f); lineTo(12f, 16f); lineTo(8.5f, 14f); verticalLineTo(10f); close()
            }
        }
    }

    val Tools: ImageVector by lazy {
        strokeIcon("NavTools") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 4f); horizontalLineTo(10f); verticalLineTo(10f); horizontalLineTo(4f); close()
                moveTo(14f, 4f); horizontalLineTo(20f); verticalLineTo(10f); horizontalLineTo(14f); close()
                moveTo(4f, 14f); horizontalLineTo(10f); verticalLineTo(20f); horizontalLineTo(4f); close()
                moveTo(17f, 13.5f); lineTo(20.5f, 17f); lineTo(17f, 20.5f); lineTo(13.5f, 17f); close()
            }
        }
    }

    val Settings: ImageVector by lazy {
        strokeIcon("NavSettings") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 15f); arcTo(3f, 3f, 0f, true, true, 12f, 9f); arcTo(3f, 3f, 0f, true, true, 12f, 15f)
            }
            path(stroke = s, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19.4f, 15f); lineTo(21f, 13.8f); verticalLineTo(10.2f); lineTo(19.4f, 9f)
                lineTo(18.5f, 6.9f); lineTo(19.3f, 5f); lineTo(16.7f, 2.4f); lineTo(14.8f, 3.2f)
                lineTo(12.7f, 2.3f); lineTo(11.5f, 2.3f); lineTo(9.2f, 3.2f); lineTo(7.3f, 2.4f)
                lineTo(4.7f, 5f); lineTo(5.5f, 6.9f); lineTo(4.6f, 9f); lineTo(3f, 10.2f)
                verticalLineTo(13.8f); lineTo(4.6f, 15f); lineTo(5.5f, 17.1f); lineTo(4.7f, 19f)
                lineTo(7.3f, 21.6f); lineTo(9.2f, 20.8f); lineTo(11.3f, 21.7f); lineTo(12.7f, 21.7f)
                lineTo(14.8f, 20.8f); lineTo(16.7f, 21.6f); lineTo(19.3f, 19f); lineTo(18.5f, 17.1f); close()
            }
        }
    }

    val QuickScanBox: ImageVector by lazy {
        strokeIcon("QuickScanBox") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 8f); verticalLineTo(5f); curveTo(4f, 4.4f, 4.4f, 4f, 5f, 4f); horizontalLineTo(8f)
                moveTo(16f, 4f); horizontalLineTo(19f); curveTo(19.6f, 4f, 20f, 4.4f, 20f, 5f); verticalLineTo(8f)
                moveTo(20f, 16f); verticalLineTo(19f); curveTo(20f, 19.6f, 19.6f, 20f, 19f, 20f); horizontalLineTo(16f)
                moveTo(8f, 20f); horizontalLineTo(5f); curveTo(4.4f, 20f, 4f, 19.6f, 4f, 19f); verticalLineTo(16f)
                moveTo(12f, 12f); arcTo(3f, 3f, 0f, true, true, 12f, 12.01f)
                moveTo(9f, 12f); arcTo(3f, 3f, 0f, true, true, 15f, 12f); arcTo(3f, 3f, 0f, true, true, 9f, 12f)
            }
        }
    }

    val Share: ImageVector by lazy {
        strokeIcon("ShareIcon") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(18f, 8f); arcTo(2.5f, 2.5f, 0f, true, true, 18f, 3f); arcTo(2.5f, 2.5f, 0f, true, true, 18f, 8f)
                moveTo(6f, 14.5f); arcTo(2.5f, 2.5f, 0f, true, true, 6f, 9.5f); arcTo(2.5f, 2.5f, 0f, true, true, 6f, 14.5f)
                moveTo(18f, 21f); arcTo(2.5f, 2.5f, 0f, true, true, 18f, 16f); arcTo(2.5f, 2.5f, 0f, true, true, 18f, 21f)
                moveTo(8.3f, 13.2f); lineTo(15.7f, 17.3f)
                moveTo(15.7f, 6.7f); lineTo(8.3f, 10.8f)
            }
        }
    }

    val Link: ImageVector by lazy {
        strokeIcon("LinkIcon") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(10f, 13f); curveTo(11f, 14f, 13f, 14f, 14f, 13f); lineTo(18f, 9f)
                curveTo(19.5f, 7.5f, 19.5f, 5f, 18f, 3.5f); curveTo(16.5f, 2f, 14f, 2f, 12.5f, 3.5f); lineTo(11f, 5f)
                moveTo(14f, 11f); curveTo(13f, 10f, 11f, 10f, 10f, 11f); lineTo(6f, 15f)
                curveTo(4.5f, 16.5f, 4.5f, 19f, 6f, 20.5f); curveTo(7.5f, 22f, 10f, 22f, 11.5f, 20.5f); lineTo(13f, 19f)
            }
        }
    }

    val Sparkle: ImageVector by lazy {
        strokeIcon("SparkleIcon") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f); lineTo(13.8f, 8.2f); lineTo(19f, 10f); lineTo(13.8f, 11.8f)
                lineTo(12f, 17f); lineTo(10.2f, 11.8f); lineTo(5f, 10f); lineTo(10.2f, 8.2f); close()
                moveTo(18.5f, 15f); lineTo(19.2f, 17f); lineTo(21f, 17.7f); lineTo(19.2f, 18.4f); lineTo(18.5f, 20.3f)
                lineTo(17.8f, 18.4f); lineTo(16f, 17.7f); lineTo(17.8f, 17f); close()
            }
        }
    }

    val AlertTriangle: ImageVector by lazy {
        strokeIcon("AlertTriangle") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.5f); lineTo(21f, 19.5f); horizontalLineTo(3f); close()
                moveTo(12f, 9.5f); verticalLineTo(13.5f)
                moveTo(12f, 16.8f); verticalLineTo(17f)
            }
        }
    }

    val Bulb: ImageVector by lazy {
        strokeIcon("BulbIcon") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 18f); horizontalLineTo(15f)
                moveTo(10f, 21f); horizontalLineTo(14f)
                moveTo(12f, 3f); curveTo(8.5f, 3f, 6f, 5.6f, 6f, 9f)
                curveTo(6f, 11.3f, 7.2f, 13.1f, 8.7f, 14.3f)
                lineTo(9.2f, 15.5f); horizontalLineTo(14.8f); lineTo(15.3f, 14.3f)
                curveTo(16.8f, 13.1f, 18f, 11.3f, 18f, 9f)
                curveTo(18f, 5.6f, 15.5f, 3f, 12f, 3f); close()
            }
        }
    }

    val Graduation: ImageVector by lazy {
        strokeIcon("GraduationIcon") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(2f, 9f); lineTo(12f, 4f); lineTo(22f, 9f); lineTo(12f, 14f); close()
                moveTo(6f, 11.5f); verticalLineTo(16.5f)
                curveTo(6f, 18.2f, 8.7f, 19.5f, 12f, 19.5f)
                curveTo(15.3f, 19.5f, 18f, 18.2f, 18f, 16.5f); verticalLineTo(11.5f)
                moveTo(22f, 9f); verticalLineTo(15f)
            }
        }
    }

    val VisaId: ImageVector by lazy {
        strokeIcon("VisaIdIcon") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 5f); horizontalLineTo(21f); verticalLineTo(19f); horizontalLineTo(3f); close()
                moveTo(7f, 11f); arcTo(1.8f, 1.8f, 0f, true, true, 7f, 7.4f); arcTo(1.8f, 1.8f, 0f, true, true, 7f, 11f)
                moveTo(5.5f, 15.5f); curveTo(5.8f, 13.8f, 7f, 13f, 8.5f, 13f); curveTo(10f, 13f, 11.2f, 13.8f, 11.5f, 15.5f)
                moveTo(14f, 10f); horizontalLineTo(18.5f)
                moveTo(14f, 14f); horizontalLineTo(18.5f)
            }
        }
    }

    val Folder: ImageVector by lazy {
        strokeIcon("FolderIcon") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 6f); curveTo(3f, 5f, 3.8f, 4f, 5f, 4f); horizontalLineTo(9.5f)
                lineTo(11.5f, 6.5f); horizontalLineTo(19f); curveTo(20.2f, 6.5f, 21f, 7.3f, 21f, 8.5f)
                verticalLineTo(18f); curveTo(21f, 19.1f, 20.1f, 20f, 19f, 20f); horizontalLineTo(5f)
                curveTo(3.9f, 20f, 3f, 19.1f, 3f, 18f); close()
            }
        }
    }

    val Lock: ImageVector by lazy {
        strokeIcon("LockIcon") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 11f); horizontalLineTo(19f); verticalLineTo(20f); horizontalLineTo(5f); close()
                moveTo(8f, 11f); verticalLineTo(7.5f); curveTo(8f, 5.2f, 9.8f, 3.5f, 12f, 3.5f)
                curveTo(14.2f, 3.5f, 16f, 5.2f, 16f, 7.5f); verticalLineTo(11f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        strokeIcon("BellIcon") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(18f, 16f); verticalLineTo(11f); curveTo(18f, 7.5f, 15.5f, 5f, 12f, 5f)
                curveTo(8.5f, 5f, 6f, 7.5f, 6f, 11f); verticalLineTo(16f); lineTo(4f, 18f); horizontalLineTo(20f); close()
                moveTo(10f, 19.5f); curveTo(10.5f, 20.6f, 11.2f, 21f, 12f, 21f); curveTo(12.8f, 21f, 13.5f, 20.6f, 14f, 19.5f)
            }
        }
    }

    val Message: ImageVector by lazy {
        strokeIcon("MessageIcon") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 5f); horizontalLineTo(20f); verticalLineTo(16f); horizontalLineTo(9f); lineTo(4f, 20f); close()
                moveTo(8f, 9.5f); horizontalLineTo(16f)
                moveTo(8f, 12.5f); horizontalLineTo(13f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        strokeIcon("TrashIcon") {
            val s = SolidColor(Color.White)
            path(stroke = s, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f); horizontalLineTo(20f)
                moveTo(9f, 7f); verticalLineTo(4.5f); horizontalLineTo(15f); verticalLineTo(7f)
                moveTo(6f, 7f); verticalLineTo(19f); curveTo(6f, 19.8f, 6.7f, 20.5f, 7.5f, 20.5f)
                horizontalLineTo(16.5f); curveTo(17.3f, 20.5f, 18f, 19.8f, 18f, 19f); verticalLineTo(7f)
                moveTo(10f, 11f); verticalLineTo(16.5f)
                moveTo(14f, 11f); verticalLineTo(16.5f)
            }
        }
    }
}

@Composable
fun DarkCard(
    modifier: Modifier = Modifier,
    containerColor: Color = BgColors.CardBg,
    borderColor: Color = BgColors.CardBorder,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor, shape)
            .border(1.dp, borderColor, shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(16.dp),
        content = content
    )
}

@Composable
fun IconBadge(
    icon: ImageVector,
    bgColor: Color,
    tint: Color = Color.White,
    sizeDp: Int = 40
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .background(bgColor, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((sizeDp * 0.52f).dp)
        )
    }
}

fun darkRiskColor(level: ScamRiskLevel): Color = when (level) {
    ScamRiskLevel.LOW -> BgColors.Green
    ScamRiskLevel.MEDIUM -> BgColors.Orange
    ScamRiskLevel.HIGH -> Color(0xFFF43F5E)
    ScamRiskLevel.CRITICAL -> BgColors.Red
}

fun darkClassColor(c: MessageClassification): Color = when (c) {
    MessageClassification.SCAM -> BgColors.Red
    MessageClassification.SUSPICIOUS -> BgColors.Orange
    MessageClassification.LEGITIMATE -> BgColors.Green
    MessageClassification.UNCERTAIN -> BgColors.TextMuted
}

@Composable
fun AnalysisResultCardDark(
    result: AnalysisResult,
    isKorean: Boolean,
    onDialNumber: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val riskColor = darkRiskColor(result.riskLevel)
    val classColor = darkClassColor(result.classification)

    DarkCard(
        borderColor = riskColor.copy(alpha = 0.45f)
    ) {
        // Header Badges
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .background(classColor, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (isKorean) result.classification.titleKo else result.classification.titleEn,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .background(riskColor.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                        .border(1.dp, riskColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = (if (isKorean) "위험도: " else "Risk: ") +
                            (if (isKorean) result.riskLevel.titleKo else result.riskLevel.titleEn) +
                            " (${result.riskScore}/100)",
                        color = riskColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
                result.confidence?.let { conf ->
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isKorean) "AI 신뢰도: $conf%" else "AI Confidence: $conf%",
                        fontSize = 11.sp,
                        color = BgColors.TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (isKorean) result.classification.descriptionKo else result.classification.descriptionEn,
            fontSize = 12.sp,
            color = BgColors.TextSecondary
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = (if (isKorean) "유형: " else "Category: ") +
                (if (isKorean) result.primaryCategory.displayNameKo else result.primaryCategory.displayNameEn),
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = BgColors.TextPrimary
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = when (result.engineSource) {
                EngineSource.ON_DEVICE_AI -> if (isKorean) {
                    "🤖 BridgeGuard AI 심층 분석 (API 키 불필요)"
                } else {
                    "🤖 BridgeGuard AI Deep Analysis (No API Key Needed)"
                }
                EngineSource.GEMINI_AI -> if (isKorean) {
                    "🤖 BridgeGuard 클라우드 AI 심층 분석 (Gemini)"
                } else {
                    "🤖 BridgeGuard Cloud AI Analysis (Gemini)"
                }
                EngineSource.OPENAI_AI -> if (isKorean) {
                    "🤖 BridgeGuard 클라우드 AI 심층 분석 (OpenAI)"
                } else {
                    "🤖 BridgeGuard Cloud AI Analysis (OpenAI)"
                }
                EngineSource.OFFLINE_RULES -> if (isKorean) {
                    "⚡ 온디바이스 비자-문맥 오프라인 엔진"
                } else {
                    "⚡ On-device Visa-Context Offline Engine"
                }
            },
            fontSize = 11.sp,
            color = BgColors.Purple
        )

        // Student Visa Context Assessment Card
        result.visaContext?.let { vc ->
            Spacer(modifier = Modifier.height(10.dp))
            val vcBg = if (vc.visaRiskElevated) BgColors.RedDark else Color(0xFF161E34)
            val vcBorder = if (vc.visaRiskElevated) BgColors.RedBorder else BgColors.Purple.copy(alpha = 0.45f)
            val vcTitleColor = if (vc.visaRiskElevated) Color(0xFFFCA5A5) else Color(0xFFC4B5FD)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(vcBg, RoundedCornerShape(12.dp))
                    .border(1.dp, vcBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isKorean) vc.alertTitleKo else vc.alertTitleEn,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = vcTitleColor,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .background(BgColors.Purple.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = vc.visaCategory.code,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD8B4FE)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isKorean) vc.impactKo else vc.impactEn,
                    fontSize = 11.sp,
                    color = BgColors.TextPrimary.copy(alpha = 0.9f),
                    lineHeight = 16.sp
                )
            }
        }

        // Intent & Requested Action
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = if (isKorean) "메시지 의도" else "Message Intent",
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = BgColors.TextSecondary
        )
        Text(
            text = if (isKorean) result.intentKo else result.intentEn,
            fontSize = 12.sp,
            color = BgColors.TextPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (isKorean) "발신자가 요구하는 행동" else "Requested Action",
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = BgColors.TextSecondary
        )
        Text(
            text = if (isKorean) result.requestedActionKo else result.requestedActionEn,
            fontSize = 12.sp,
            color = BgColors.TextPrimary
        )

        // Reasons
        if (result.reasonsEn.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (isKorean) "🚩 탐지 근거" else "🚩 Why This Was Flagged",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = BgColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(3.dp))
            val reasons = if (isKorean) result.reasonsKo else result.reasonsEn
            reasons.forEach { r ->
                Text(
                    text = "• $r",
                    fontSize = 12.sp,
                    color = BgColors.TextPrimary,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }

        // Advice
        if (result.adviceEn.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (isKorean) "✅ 권장 조치" else "✅ Recommended Action",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = BgColors.Green
            )
            Spacer(modifier = Modifier.height(3.dp))
            val adviceList = if (isKorean) result.adviceKo else result.adviceEn
            adviceList.forEach { a ->
                Text(
                    text = "✓ $a",
                    fontSize = 12.sp,
                    color = BgColors.TextPrimary,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }

        // Official Source Verification & Reference
        result.officialVerification?.let { v ->
            if (v.status != VerificationStatus.NOT_APPLICABLE) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (isKorean) "🔎 공식 출처 대조 및 기관 레퍼런스" else "🔎 Official Registry & Reference",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = BgColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))

                val badgeCol = when (v.status) {
                    VerificationStatus.NON_OFFICIAL_DOMAIN -> BgColors.Red
                    VerificationStatus.OFFICIAL_DOMAIN_MATCH -> BgColors.Green
                    VerificationStatus.UNVERIFIED_DOMAIN -> BgColors.Orange
                    else -> BgColors.Blue
                }
                Box(
                    modifier = Modifier
                        .background(badgeCol.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                        .border(1.dp, badgeCol.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isKorean) v.sourceNameKo else v.sourceNameEn,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeCol
                    )
                }

                if (v.status != VerificationStatus.OFFICIAL_DOMAIN_MATCH && v.sourceUrl != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BgColors.RedDark, RoundedCornerShape(10.dp))
                            .border(1.dp, BgColors.RedBorder, RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = if (isKorean) "⚠️ 메시지 내 의심 웹 링크" else "⚠️ Suspected Link in Message",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = Color(0xFFFCA5A5)
                        )
                        Text(
                            text = v.sourceUrl,
                            fontSize = 11.sp,
                            color = BgColors.Red
                        )
                    }
                }

                if (v.officialPortalUrl.isNotBlank() || v.authorityNameEn.isNotBlank() || v.officialLinks.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF13223D), RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFF27457A), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isKorean) "🏛️ 공식 기관 검증 및 라이브 링크" else "🏛️ Official Verification & Live Links",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFF93C5FD),
                                modifier = Modifier.weight(1f)
                            )
                            if (v.officialHelpline.isNotBlank()) {
                                Text(
                                    text = "📞 ${v.officialHelpline}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = Color(0xFF60A5FA),
                                    modifier = Modifier.clickable {
                                        onDialNumber(v.officialHelpline.split("/").first().trim())
                                    }
                                )
                            }
                        }
                        if (v.authorityNameEn.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isKorean) v.authorityNameKo else v.authorityNameEn,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BgColors.TextPrimary
                            )
                        }
                        if (v.officialReferenceNoticeEn.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isKorean) v.officialReferenceNoticeKo else v.officialReferenceNoticeEn,
                                fontSize = 11.sp,
                                color = BgColors.TextSecondary,
                                lineHeight = 16.sp
                            )
                        }
                        val checklist = if (isKorean) v.verificationChecklistKo else v.verificationChecklistEn
                        if (checklist.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isKorean) "📋 진위 확인 체크리스트" else "📋 How to Verify This Message",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFBAE6FD)
                            )
                            checklist.forEach { step ->
                                Text(
                                    text = "• $step",
                                    fontSize = 11.sp,
                                    color = BgColors.TextPrimary.copy(alpha = 0.9f),
                                    lineHeight = 15.sp,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                        if (v.officialLinks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isKorean) "🌐 관련 공식 웹사이트 (탭하여 이동)" else "🌐 Official Verification Websites (Tap to Open)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF93C5FD)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            v.officialLinks.forEach { link ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF1D355E))
                                        .border(1.dp, Color(0xFF3B82F6).copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                        .clickable { onOpenUrl(link.url) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isKorean) link.labelKo else link.labelEn,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "↗",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF93C5FD)
                                        )
                                    }
                                    val desc = if (isKorean) link.descriptionKo else link.descriptionEn
                                    if (desc.isNotBlank()) {
                                        Text(
                                            text = desc,
                                            fontSize = 10.sp,
                                            color = BgColors.TextSecondary,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = link.url,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF60A5FA),
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        } else if (v.officialPortalUrl.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { onOpenUrl(v.officialPortalUrl) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Text(
                                    text = if (isKorean)
                                        "🌐 공식 포털 직접 확인 (${v.officialPortalUrl.removePrefix("https://")})"
                                    else
                                        "🌐 Verify Official Portal (${v.officialPortalUrl.removePrefix("https://")})",
                                    fontSize = 11.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // Helplines
        if (result.emergencyContacts.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (isKorean) "📞 공식 신고 기관 (탭하여 통화)" else "📞 Official Helplines (Tap to Call)",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = BgColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            result.emergencyContacts.forEach { contact ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .background(BgColors.CardBgAlt, RoundedCornerShape(10.dp))
                        .border(1.dp, BgColors.CardBorder, RoundedCornerShape(10.dp))
                        .clickable { onDialNumber(contact.phoneNumber) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isKorean) contact.nameKo else contact.nameEn,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BgColors.TextPrimary
                        )
                        Text(
                            text = if (isKorean) contact.descriptionKo else contact.descriptionEn,
                            fontSize = 11.sp,
                            color = BgColors.TextSecondary
                        )
                    }
                    Text(
                        text = "📞 ${contact.phoneNumber}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = BgColors.Blue
                    )
                }
            }
        }
    }
}

@Composable
fun VisaSelectorDialog(
    isKorean: Boolean,
    selectedVisa: StudentVisaCategory,
    onSelect: (StudentVisaCategory) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgColors.CardBg,
        titleContentColor = BgColors.TextPrimary,
        textContentColor = BgColors.TextSecondary,
        title = {
            Text(
                text = if (isKorean) "🎓 학생 비자 유형 선택" else "🎓 Select Student Visa Category",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = BgColors.TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isKorean)
                        "선택한 비자 유형(D-2, D-4, D-10, E-7)에 맞춰 불법 알바·스폰서 사기·체류 위험을 정밀 탐지합니다."
                    else
                        "BridgeGuard adapts contextual scam detection to your Korean visa rules, part-time limits, and targeted fraud patterns.",
                    fontSize = 12.sp,
                    color = BgColors.TextSecondary
                )
                StudentVisaCategory.values().forEach { visa ->
                    val isSel = visa == selectedVisa
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) BgColors.Purple.copy(alpha = 0.18f) else BgColors.CardBgAlt)
                            .border(
                                width = if (isSel) 1.5.dp else 1.dp,
                                color = if (isSel) BgColors.Purple else BgColors.CardBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelect(visa) }
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isKorean) visa.titleKo else visa.titleEn,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = BgColors.TextPrimary
                            )
                            if (isSel) {
                                Text(
                                    text = if (isKorean) "선택됨 ✓" else "Active ✓",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BgColors.Green
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (isKorean) visa.subtitleKo else visa.subtitleEn,
                            fontSize = 11.sp,
                            color = BgColors.TextSecondary
                        )
                    }
                }
            }
        },
        confirmButton = {
                TextButton(onClick = onDismiss) {
                Text(
                    text = if (isKorean) "닫기" else "Close",
                    color = BgColors.Purple
                )
            }
        }
    )
}
