package com.bridgeguard.app.domain.model

enum class ScamCategory(
    val displayNameEn: String,
    val displayNameKo: String,
    val descriptionEn: String,
    val descriptionKo: String
) {
    IMMIGRATION_VISA(
        displayNameEn = "Immigration & Visa Fraud",
        displayNameKo = "출입국 및 비자 사기",
        descriptionEn = "Impersonation of immigration authorities, fake ARC invalidation, or deportation threats.",
        descriptionKo = "출입국관리사무소 사칭, 외국인등록증 정지 또는 강제출국 협박 사기입니다."
    ),
    GOVERNMENT_IMPERSONATION(
        displayNameEn = "Law Enforcement & Voice Phishing",
        displayNameKo = "수사기관 사칭 및 보이스피싱",
        descriptionEn = "Impersonation of prosecutors, police, or financial authorities threatening legal action.",
        descriptionKo = "검찰, 경찰, 금융감독원을 사칭하여 범죄 연루나 계좌 동결을 협박하는 사기입니다."
    ),
    ILLEGAL_PART_TIME_JOB(
        displayNameEn = "Illegal Job & Account Rental",
        displayNameKo = "불법 알바 및 통장 대여 사기",
        descriptionEn = "Recruiting cash couriers, bank card rental, or illicit parcel forwarding.",
        descriptionKo = "고액 알바를 빙자한 현금 수거책, 체크카드·통장 대여 요구 등 범죄 연루 사기입니다."
    ),
    DELIVERY_CUSTOMS_SMISHING(
        displayNameEn = "Parcel & Customs Smishing",
        displayNameKo = "택배 및 통관 스미싱",
        descriptionEn = "Fake delivery failures or customs clearance fees containing malicious links or APKs.",
        descriptionKo = "택배 주소지 오류나 통관 보류를 사칭하여 악성 링크(APK) 클릭을 유도하는 스미싱입니다."
    ),
    MESSENGER_PHISHING(
        displayNameEn = "Messenger & Family Impersonation",
        displayNameKo = "메신저 피싱 및 지인 사칭",
        descriptionEn = "Pretending to be a family member or acquaintance asking for gift cards or money transfers.",
        descriptionKo = "가족이나 지인을 사칭하며 액정 파손 등을 핑계로 상품권 구매나 송금을 유도하는 피싱입니다."
    ),
    FINANCIAL_LOAN(
        displayNameEn = "Predatory Loan & Fee Fraud",
        displayNameKo = "대출 사기 및 선입금 요구",
        descriptionEn = "Unrealistic low-interest loans or subsidies demanding upfront processing deposits.",
        descriptionKo = "정부 지원 저금리 대출을 빙자하여 보증료나 선입금을 요구하는 금융 사기입니다."
    ),
    GENERAL_SUSPICIOUS(
        displayNameEn = "General Suspicious Pattern",
        displayNameKo = "일반 의심 패턴",
        descriptionEn = "General urgent demands, suspicious URLs, or unverified requests.",
        descriptionKo = "출처가 불분명한 긴급 요구, 의심스러운 URL 또는 불명확한 요청입니다."
    ),
    NONE(
        displayNameEn = "None",
        displayNameKo = "해당 없음",
        descriptionEn = "Normal message with no significant risk detected.",
        descriptionKo = "감지된 위험이 없는 일반 메시지입니다."
    )
}
