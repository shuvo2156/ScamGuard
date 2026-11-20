package com.bridgeguard.app.domain.model

data class EmergencyContact(
    val nameEn: String,
    val nameKo: String,
    val phoneNumber: String,
    val descriptionEn: String,
    val descriptionKo: String
) {
    companion object {
        val IMMIGRATION = EmergencyContact(
            nameEn = "Korea Immigration Service Contact Center",
            nameKo = "외국인종합안내센터 (법무부 출입국)",
            phoneNumber = "1345",
            descriptionEn = "Official hotline for visa, stay extension, and foreign resident inquiries (bilingual support in 20 languages).",
            descriptionKo = "체류, 비자, 외국인등록 관련 공식 상담 (20개 국어 지원)."
        )

        val POLICE = EmergencyContact(
            nameEn = "National Police Emergency",
            nameKo = "경찰청 112 범죄신고",
            phoneNumber = "112",
            descriptionEn = "Emergency police assistance for immediate crime, threat, or voice phishing reporting.",
            descriptionKo = "보이스피싱 피해 즉시 신고 및 경찰 출동 요청."
        )

        val FINANCIAL_SUPERVISORY_SERVICE = EmergencyContact(
            nameEn = "Financial Supervisory Service (FSS)",
            nameKo = "금융감독원 보이스피싱 지킴이",
            phoneNumber = "1332",
            descriptionEn = "Hotline for account freeze requests and financial fraud prevention.",
            descriptionKo = "피해 계좌 지급정지 및 금융 사기 상담."
        )

        val KISA_CYBER = EmergencyContact(
            nameEn = "KISA Internet & Smishing Center",
            nameKo = "한국인터넷진흥원 불법스팸대응센터",
            phoneNumber = "118",
            descriptionEn = "Reporting smishing SMS, malicious links, and spyware installation.",
            descriptionKo = "스미싱 문자, 악성 APK 신고 및 스마트폰 점검 상담."
        )

        val PROSECUTION = EmergencyContact(
            nameEn = "Supreme Prosecutors' Office",
            nameKo = "검찰청 콜센터",
            phoneNumber = "1301",
            descriptionEn = "Verify whether an official prosecution document or investigation notice is authentic.",
            descriptionKo = "검찰 공문 및 수사관 사칭 여부 진위 확인."
        )
    }
}
