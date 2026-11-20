package com.bridgeguard.app.domain.model

enum class ScamRiskLevel(
    val titleEn: String,
    val titleKo: String,
    val descriptionEn: String,
    val descriptionKo: String
) {
    SAFE(
        titleEn = "Safe / Low Risk",
        titleKo = "안전 / 낮은 위험",
        descriptionEn = "No clear scam indicators were found in this message.",
        descriptionKo = "이 메시지에서 사기 의심 패턴이 발견되지 않았습니다."
    ),
    SUSPICIOUS(
        titleEn = "Suspicious / Medium Risk",
        titleKo = "주의 / 중간 위험",
        descriptionEn = "Some suspicious patterns were detected. Exercise high caution.",
        descriptionKo = "의심스러운 패턴이 감지되었습니다. 각별한 주의가 필요합니다."
    ),
    DANGEROUS(
        titleEn = "Dangerous / High Risk",
        titleKo = "위험 / 고위험 사기 의심",
        descriptionEn = "Strong indicators of a scam or financial fraud detected. Do not click links or send money!",
        descriptionKo = "금융 사기 또는 보이스피싱의 강력한 징후가 발견되었습니다. 링크 클릭이나 송금을 절대 하지 마세요!"
    )
}
