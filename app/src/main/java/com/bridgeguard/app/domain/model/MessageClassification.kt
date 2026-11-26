package com.bridgeguard.app.domain.model

/**
 * Top-level verdict for a message.
 *
 * This is intentionally separate from [ScamRiskLevel] and [ScamCategory]:
 *  - SCAM        -> strong, converging evidence of a scam.
 *  - SUSPICIOUS  -> some risk signals, but not enough for a confident scam verdict.
 *  - LEGITIMATE  -> no risk-bearing signals; message looks like a normal notification.
 *  - UNCERTAIN   -> not enough context/evidence to decide either way.
 */
enum class MessageClassification(
    val titleEn: String,
    val titleKo: String,
    val descriptionEn: String,
    val descriptionKo: String
) {
    SCAM(
        titleEn = "Scam",
        titleKo = "사기",
        descriptionEn = "Strong, converging evidence that this message is a scam.",
        descriptionKo = "이 메시지가 사기라는 강력하고 일관된 증거가 있습니다."
    ),
    SUSPICIOUS(
        titleEn = "Suspicious",
        titleKo = "의심스러움",
        descriptionEn = "Some risk signals were found, but evidence is not conclusive.",
        descriptionKo = "일부 위험 신호가 발견되었으나 결정적 증거는 부족합니다."
    ),
    LEGITIMATE(
        titleEn = "Legitimate",
        titleKo = "정상",
        descriptionEn = "No risk-bearing signals were found; this looks like a normal message.",
        descriptionKo = "위험 신호가 발견되지 않았으며 정상적인 메시지로 보입니다."
    ),
    UNCERTAIN(
        titleEn = "Uncertain",
        titleKo = "판단 보류",
        descriptionEn = "There is not enough context or evidence to decide.",
        descriptionKo = "판단하기에 문맥이나 증거가 충분하지 않습니다."
    )
}