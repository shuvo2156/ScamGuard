package com.bridgeguard.app.domain.model

/**
 * Calibrated risk band. Ordered from least to most severe.
 */
enum class ScamRiskLevel(
    val titleEn: String,
    val titleKo: String,
    val descriptionEn: String,
    val descriptionKo: String
) {
    LOW(
        titleEn = "Low",
        titleKo = "낮음",
        descriptionEn = "Little to no risk detected.",
        descriptionKo = "위험이 거의 감지되지 않았습니다."
    ),
    MEDIUM(
        titleEn = "Medium",
        titleKo = "중간",
        descriptionEn = "Some suspicious signals. Verify before acting.",
        descriptionKo = "일부 의심스러운 신호가 있습니다. 행동 전에 확인하세요."
    ),
    HIGH(
        titleEn = "High",
        titleKo = "높음",
        descriptionEn = "Strong scam indicators. Do not click links or send money.",
        descriptionKo = "강력한 사기 징후입니다. 링크 클릭이나 송금을 하지 마세요."
    ),
    CRITICAL(
        titleEn = "Critical",
        titleKo = "치명적",
        descriptionEn = "Overwhelming scam evidence. Do not interact; report it.",
        descriptionKo = "압도적인 사기 증거입니다. 반응하지 말고 신고하세요."
    )
}