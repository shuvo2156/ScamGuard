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
    JOB_EMPLOYMENT(
        displayNameEn = "Job & Employment Scam",
        displayNameKo = "구인·취업 사기",
        descriptionEn = "Fake job offers, upfront fees, or work that makes you an accomplice.",
        descriptionKo = "거짓 채용 제안, 선입금 요구, 또는 범죄 공범이 되는 일자리 사기입니다."
    ),
    BANKING_FINANCIAL(
        displayNameEn = "Banking & Financial Scam",
        displayNameKo = "금융·은행 사기",
        descriptionEn = "Fake bank alerts, account verification, or unauthorized financial requests.",
        descriptionKo = "가짜 은행 알림, 계좌 인증 요구, 무단 금융 요청 등 금융 사기입니다."
    ),
    DELIVERY_PARCEL(
        displayNameEn = "Delivery & Parcel Scam",
        displayNameKo = "택배·배송 사기",
        descriptionEn = "Fake delivery failures or redelivery/customs fees with suspicious links.",
        descriptionKo = "배송 실패나 재배송·통관 수수료를 사칭하여 의심스러운 링크를 보내는 사기입니다."
    ),
    UNIVERSITY_TUITION(
        displayNameEn = "University & Tuition Scam",
        displayNameKo = "대학·등록금 사기",
        descriptionEn = "Fake tuition, scholarship, or enrollment payment requests.",
        descriptionKo = "등록금, 장학금, 등록 절차를 사칭한 결제 요구 사기입니다."
    ),
    HOUSING_RENTAL(
        displayNameEn = "Housing & Rental Scam",
        displayNameKo = "주거·임대 사기",
        descriptionEn = "Fake listings, deposit demands, or identity/document requests for housing.",
        descriptionKo = "가짜 매물, 보증금 요구, 주거 관련 신분·서류 요구 사기입니다."
    ),
    PHISHING_CREDENTIAL(
        displayNameEn = "Phishing & Credential Theft",
        displayNameKo = "피싱·인증정보 탈취",
        descriptionEn = "Requests for OTPs, passwords, verification codes, or ID document photos.",
        descriptionKo = "OTP, 비밀번호, 인증번호, 신분증 사진 등을 요구하는 피싱 사기입니다."
    ),
    INVESTMENT_CRYPTO(
        displayNameEn = "Investment & Cryptocurrency Scam",
        displayNameKo = "투자·암호화폐 사기",
        descriptionEn = "Guaranteed returns, fake trading platforms, or crypto deposit schemes.",
        descriptionKo = "확정 수익, 가짜 거래소, 암호화폐 예치 유도 등 투자 사기입니다."
    ),
    ROMANCE_SOCIAL_ENGINEERING(
        displayNameEn = "Romance & Social Engineering",
        displayNameKo = "로맨스·사회공학 사기",
        descriptionEn = "Building a fake relationship or trust to extract money or information.",
        descriptionKo = "가짜 관계나 신뢰를 쌓아 돈이나 정보를 뜯어내는 사기입니다."
    ),
    OTHER_SUSPICIOUS(
        displayNameEn = "Other Suspicious Activity",
        displayNameKo = "기타 의심 활동",
        descriptionEn = "Suspicious activity that does not fit a more specific category.",
        descriptionKo = "더 구체적인 범주에 맞지 않는 기타 의심스러운 활동입니다."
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
