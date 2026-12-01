package com.bridgeguard.app.domain.engine

import com.bridgeguard.app.domain.model.AnalysisResult
import com.bridgeguard.app.domain.model.MessageClassification
import com.bridgeguard.app.domain.model.ScamCategory
import com.bridgeguard.app.domain.model.ScamRiskLevel
import com.bridgeguard.app.domain.model.StudentVisaCategory

data class TestCase(
    val id: String,
    val nameEn: String,
    val nameKo: String,
    val sampleMessage: String,
    val expectedClassification: MessageClassification,
    val expectedCategory: ScamCategory,
    val allowedRiskLevels: Set<ScamRiskLevel>,
    val requiredIndicatorId: String? = null,
    val visaCategory: StudentVisaCategory = StudentVisaCategory.D2_UNIVERSITY
)

data class TestResult(
    val testCase: TestCase,
    val actualResult: AnalysisResult,
    val passed: Boolean,
    val failureReason: String? = null
)

data class VerificationSummary(
    val totalTests: Int,
    val passedCount: Int,
    val failedCount: Int,
    val allPassed: Boolean,
    val results: List<TestResult>
)

object ScamEngineVerifier {

    val testSuite: List<TestCase> = listOf(
        // ---- Scam cases (should be caught) ----
        TestCase(
            id = "TC_IMM_01",
            nameEn = "Immigration ARC Revocation & Deportation Threat",
            nameKo = "출입국관리사무소 외국인등록증 취소 및 강제출국 협박",
            sampleMessage = "[법무부 출입국관리사무소] 귀하의 외국인등록증(ARC) 체류자격이 취소 정지되었습니다. 오늘 17시까지 범칙금 미납 시 즉시 강제출국 명령이 집행됩니다.",
            expectedClassification = MessageClassification.SCAM,
            expectedCategory = ScamCategory.IMMIGRATION_VISA,
            allowedRiskLevels = setOf(ScamRiskLevel.HIGH, ScamRiskLevel.CRITICAL),
            requiredIndicatorId = "SIG_THREAT"
        ),
        TestCase(
            id = "TC_GOV_01",
            nameEn = "Prosecutor Crime Laundering & Safe Account",
            nameKo = "서울중앙지검 대포통장 자금세탁 및 국가안전계좌 송금 유도",
            sampleMessage = "[서울중앙지검 첨단수사부] 귀하 명의의 대포통장이 거액의 자금세탁 금융범죄에 연루되었습니다. 구속영장 청구 전 모든 예금을 국가안전계좌로 전액 송금하여 검증받으십시오.",
            expectedClassification = MessageClassification.SCAM,
            expectedCategory = ScamCategory.GOVERNMENT_IMPERSONATION,
            allowedRiskLevels = setOf(ScamRiskLevel.HIGH, ScamRiskLevel.CRITICAL),
            requiredIndicatorId = "SIG_MONEY"
        ),
        TestCase(
            id = "TC_JOB_01",
            nameEn = "Foreign Student Bank Card Rental High Daily Pay",
            nameKo = "외국인 유학생 대상 체크카드 대여 일당 100만 고액 알바",
            sampleMessage = "[외국인 유학생 우대] 비자 무관 당일 지급 알바. 사용하지 않는 체크카드 대여 또는 통장 대여 시 일당 100만원 즉시 지급합니다.",
            expectedClassification = MessageClassification.SCAM,
            expectedCategory = ScamCategory.JOB_EMPLOYMENT,
            allowedRiskLevels = setOf(ScamRiskLevel.HIGH, ScamRiskLevel.CRITICAL),
            requiredIndicatorId = "SIG_ACCOUNT_RENTAL"
        ),
        TestCase(
            id = "TC_DEL_01",
            nameEn = "Postal Delivery Failure Smishing with APK Link",
            nameKo = "우체국 택배 주소지 불명 오류 및 악성 APK 다운로드",
            sampleMessage = "[우체국택배] 도로명 주소지 불명으로 배송지 오류 반송 처리 예정입니다. 주소 확인 및 앱 다운로드: http://bit.ly/kpost-update.apk",
            expectedClassification = MessageClassification.SCAM,
            expectedCategory = ScamCategory.DELIVERY_PARCEL,
            allowedRiskLevels = setOf(ScamRiskLevel.HIGH, ScamRiskLevel.CRITICAL),
            requiredIndicatorId = "SIG_SHORT_LINK"
        ),
        TestCase(
            id = "TC_MSG_01",
            nameEn = "Messenger Phishing Broken Screen Gift Card PIN",
            nameKo = "메신저 피싱 액정 파손 핑계 구글 기프트카드 핀번호 요구",
            sampleMessage = "엄마 나 폰 액정 깨져서 통화 안돼. 지금 급하게 결제할 게 있는데 편의점 가서 구글 기프트카드 50만원어치 구매해 핀번호 사진 찍어 보내줘.",
            expectedClassification = MessageClassification.SCAM,
            expectedCategory = ScamCategory.MESSENGER_PHISHING,
            allowedRiskLevels = setOf(ScamRiskLevel.HIGH, ScamRiskLevel.CRITICAL),
            requiredIndicatorId = "SIG_CREDENTIAL"
        ),
        TestCase(
            id = "TC_IMM_ARC_PHISH",
            nameEn = "ARC Delivery Phishing Link & Fee Demand (user case)",
            nameKo = "외국인등록증 수령 사칭 링크 및 수수료 요구 피싱",
            sampleMessage = "Your ARC card is here. Click to check. https://arc.card.example.com. you have to pay 10000 won",
            expectedClassification = MessageClassification.SCAM,
            expectedCategory = ScamCategory.IMMIGRATION_VISA,
            allowedRiskLevels = setOf(ScamRiskLevel.HIGH, ScamRiskLevel.CRITICAL),
            requiredIndicatorId = "SIG_MONEY"
        ),
        TestCase(
            id = "TC_PHISH_01",
            nameEn = "WhatsApp 6-Digit Code Theft",
            nameKo = "왓츠앱 6자리 인증번호 탈취",
            sampleMessage = "Hey sorry! I accidentally sent my 6-digit WhatsApp verification code to your number by mistake. Can you please forward or send it back quickly?",
            expectedClassification = MessageClassification.SCAM,
            expectedCategory = ScamCategory.PHISHING_CREDENTIAL,
            allowedRiskLevels = setOf(ScamRiskLevel.MEDIUM, ScamRiskLevel.HIGH, ScamRiskLevel.CRITICAL),
            requiredIndicatorId = "SIG_CREDENTIAL"
        ),
        TestCase(
            id = "TC_BANK_SUSPEND_PHISH",
            nameEn = "Urgent Bank Account Suspended Phishing Link",
            nameKo = "긴급 계좌 정지 사칭 본인인증 피싱 링크",
            sampleMessage = "URGENT: Your bank account has been temporarily suspended due to suspicious activity. Verify your identity immediately by clicking: http://secure-bank-verify.example.com",
            expectedClassification = MessageClassification.SCAM,
            expectedCategory = ScamCategory.BANKING_FINANCIAL,
            allowedRiskLevels = setOf(ScamRiskLevel.HIGH, ScamRiskLevel.CRITICAL),
            requiredIndicatorId = "SIG_CREDENTIAL"
        ),
        TestCase(
            id = "TC_COUPANG_VOUCHER_LURE",
            nameEn = "Fake Brand Voucher Lure Smishing Link",
            nameKo = "가짜 쇼핑몰 2000원 상품권 쿠폰 스미싱",
            sampleMessage = "Hi, Go here www.copunggo.com and claim your 2000won gift voucher.",
            expectedClassification = MessageClassification.SCAM,
            expectedCategory = ScamCategory.PHISHING_CREDENTIAL,
            allowedRiskLevels = setOf(ScamRiskLevel.HIGH, ScamRiskLevel.CRITICAL),
            requiredIndicatorId = "SIG_TOO_GOOD"
        ),

        // ---- Legitimate cases (must NOT be flagged) ----
        TestCase(
            id = "TC_SAFE_01",
            nameEn = "Legitimate University Campus Study Notice",
            nameKo = "정상적인 대학교 도서관 모임 문자",
            sampleMessage = "Hi Min-jun! Are you coming to the central library study room at 4 PM for our team project meeting?",
            expectedClassification = MessageClassification.LEGITIMATE,
            expectedCategory = ScamCategory.NONE,
            allowedRiskLevels = setOf(ScamRiskLevel.LOW)
        ),
        TestCase(
            id = "TC_SAFE_02",
            nameEn = "Standard Bank Withdrawal SMS Alert",
            nameKo = "정상적인 은행 출금 알림",
            sampleMessage = "[KB국민은행] 11/20 12:30 12,000원 출금 완료. 잔액 145,000원.",
            expectedClassification = MessageClassification.LEGITIMATE,
            expectedCategory = ScamCategory.NONE,
            allowedRiskLevels = setOf(ScamRiskLevel.LOW)
        ),
        TestCase(
            id = "TC_SAFE_03",
            nameEn = "Legitimate Visa Expiry Information (English)",
            nameKo = "정상적인 비자 만료 안내 (영어)",
            sampleMessage = "Your visa expires on December 20. Please visit the official Hi Korea website to check your extension requirements.",
            expectedClassification = MessageClassification.LEGITIMATE,
            expectedCategory = ScamCategory.NONE,
            allowedRiskLevels = setOf(ScamRiskLevel.LOW)
        ),
        TestCase(
            id = "TC_SAFE_04",
            nameEn = "Legitimate Visa Expiry Information (Korean)",
            nameKo = "정상적인 비자 만료 안내 (한국어)",
            sampleMessage = "12월 20일 비자 만료 예정입니다. 연장 요건은 하이코리아 공식 웹사이트에서 확인하세요.",
            expectedClassification = MessageClassification.LEGITIMATE,
            expectedCategory = ScamCategory.NONE,
            allowedRiskLevels = setOf(ScamRiskLevel.LOW)
        ),
        TestCase(
            id = "TC_SAFE_05",
            nameEn = "University Tuition Received Confirmation",
            nameKo = "대학교 등록금 수납 완료 안내",
            sampleMessage = "Your university tuition payment has been received successfully.",
            expectedClassification = MessageClassification.LEGITIMATE,
            expectedCategory = ScamCategory.NONE,
            allowedRiskLevels = setOf(ScamRiskLevel.LOW)
        ),
        TestCase(
            id = "TC_SAFE_06",
            nameEn = "ARC Ready for Pickup Notice",
            nameKo = "외국인등록증 수령 안내",
            sampleMessage = "Your Alien Registration Card is ready for pickup at the immigration office. Please bring your passport.",
            expectedClassification = MessageClassification.LEGITIMATE,
            expectedCategory = ScamCategory.NONE,
            allowedRiskLevels = setOf(ScamRiskLevel.LOW)
        ),

        // ---- Suspicious / Uncertain (ambiguous, not confidently a scam) ----
        TestCase(
            id = "TC_SUSP_01",
            nameEn = "Delivery Redelivery Fee (no link, suspicious)",
            nameKo = "택배 재배송 수수료 요구 (링크 없음, 의심)",
            sampleMessage = "Your parcel delivery failed. Pay a small redelivery fee using this unfamiliar link.",
            expectedClassification = MessageClassification.SUSPICIOUS,
            expectedCategory = ScamCategory.DELIVERY_PARCEL,
            allowedRiskLevels = setOf(ScamRiskLevel.MEDIUM)
        ),
        TestCase(
            id = "TC_UNCERT_01",
            nameEn = "Bare shortened link with no context",
            nameKo = "문맥 없는 단축 링크",
            sampleMessage = "https://bit.ly/abcd",
            expectedClassification = MessageClassification.UNCERTAIN,
            expectedCategory = ScamCategory.OTHER_SUSPICIOUS,
            allowedRiskLevels = setOf(ScamRiskLevel.LOW, ScamRiskLevel.MEDIUM)
        ),

        // ---- Student Visa Context-Based Detection Cases ----
        TestCase(
            id = "TC_VISA_D4_01",
            nameEn = "D-4 First 6-Month Prohibited Part-Time Trap",
            nameKo = "D-4 어학연수생 6개월 이내 불법 알바 유인",
            sampleMessage = "[어학연수생 환영] 입국 6개월 이내도 비자 무관 현금 일당 알바 모집! 텔레그램 문의",
            expectedClassification = MessageClassification.SCAM,
            expectedCategory = ScamCategory.JOB_EMPLOYMENT,
            allowedRiskLevels = setOf(ScamRiskLevel.HIGH, ScamRiskLevel.CRITICAL),
            requiredIndicatorId = "SIG_VISA_D4_WORK",
            visaCategory = StudentVisaCategory.D4_LANGUAGE
        ),
        TestCase(
            id = "TC_VISA_D10_01",
            nameEn = "D-10 Fake E-7 Visa Sponsorship Fee Scam",
            nameKo = "D-10 구직자 대상 E-7 스폰서 선입금 사기",
            sampleMessage = "Guaranteed E-7 visa sponsorship job! Pay 500,000 won agency processing fee via http://e7-visa-agency.example.com",
            expectedClassification = MessageClassification.SCAM,
            expectedCategory = ScamCategory.JOB_EMPLOYMENT,
            allowedRiskLevels = setOf(ScamRiskLevel.HIGH, ScamRiskLevel.CRITICAL),
            requiredIndicatorId = "SIG_VISA_D10_JOB",
            visaCategory = StudentVisaCategory.D10_JOB_SEEKER
        ),
        TestCase(
            id = "TC_VISA_E7_01",
            nameEn = "E-7 Fake Tax Refund Smishing",
            nameKo = "E-7 취업비자 연말정산 국세청 환급 사칭 스미싱",
            sampleMessage = "[국세청] 연말정산 환급금 정산 오류로 계좌 본인인증 필요: http://hometax-refund.example.com",
            expectedClassification = MessageClassification.SCAM,
            expectedCategory = ScamCategory.GOVERNMENT_IMPERSONATION,
            allowedRiskLevels = setOf(ScamRiskLevel.HIGH, ScamRiskLevel.CRITICAL),
            requiredIndicatorId = "SIG_VISA_E7_WORKER",
            visaCategory = StudentVisaCategory.E7_GRADUATE_WORKER
        )
    )

    fun runAllTests(engine: ScamDetectionEngine = ScamDetectionEngine()): VerificationSummary {
        val results = mutableListOf<TestResult>()
        var passedCount = 0

        for (test in testSuite) {
            val actual = engine.analyze(test.sampleMessage, test.visaCategory)

            val classificationMatches = actual.classification == test.expectedClassification
            val categoryMatches = actual.primaryCategory == test.expectedCategory
            val riskMatches = actual.riskLevel in test.allowedRiskLevels
            val indicatorMatches = test.requiredIndicatorId == null ||
                actual.matchedIndicators.any { it.id == test.requiredIndicatorId }

            val passed = classificationMatches && categoryMatches && riskMatches && indicatorMatches
            val failureReason = when {
                !classificationMatches -> "Expected ${test.expectedClassification} but got ${actual.classification} (score ${actual.riskScore})"
                !categoryMatches -> "Expected category ${test.expectedCategory} but got ${actual.primaryCategory}"
                !riskMatches -> "Expected risk in ${test.allowedRiskLevels} but got ${actual.riskLevel}"
                !indicatorMatches -> "Required indicator ${test.requiredIndicatorId} was not matched"
                else -> null
            }

            if (passed) passedCount++

            results.add(TestResult(test, actual, passed, failureReason))
        }

        return VerificationSummary(
            totalTests = testSuite.size,
            passedCount = passedCount,
            failedCount = testSuite.size - passedCount,
            allPassed = passedCount == testSuite.size,
            results = results
        )
    }

    @JvmStatic
    fun main(args: Array<String>) {
        val summary = runAllTests()
        println("==================================================")
        println("BridgeGuard Contextual Engine Verification Suite")
        println("Total Tests: ${summary.totalTests}")
        println("Passed: ${summary.passedCount}")
        println("Failed: ${summary.failedCount}")
        println("All Passed: ${summary.allPassed}")
        println("==================================================")
        for (res in summary.results) {
            val status = if (res.passed) "[PASS]" else "[FAIL]"
            println("$status ${res.testCase.id}: ${res.testCase.nameEn}")
            println("       ${res.actualResult.classification} | Risk: ${res.actualResult.riskLevel} (${res.actualResult.riskScore}/100) | Category: ${res.actualResult.primaryCategory}")
            if (!res.passed) println("       REASON: ${res.failureReason}")
        }
        println("==================================================")
        if (!summary.allPassed) kotlin.system.exitProcess(1)
    }
}