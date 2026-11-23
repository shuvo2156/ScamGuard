package com.bridgeguard.app.domain.engine

import com.bridgeguard.app.domain.model.AnalysisResult
import com.bridgeguard.app.domain.model.ScamCategory
import com.bridgeguard.app.domain.model.ScamRiskLevel

data class TestCase(
    val id: String,
    val nameEn: String,
    val nameKo: String,
    val sampleMessage: String,
    val expectedRiskLevel: ScamRiskLevel,
    val expectedCategory: ScamCategory,
    val requiredIndicatorId: String? = null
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
        TestCase(
            id = "TC_IMM_01",
            nameEn = "Immigration ARC Revocation & Deportation Threat",
            nameKo = "출입국관리사무소 외국인등록증 취소 및 강제출국 협박",
            sampleMessage = "[법무부 출입국관리사무소] 귀하의 외국인등록증(ARC) 체류자격이 취소 정지되었습니다. 오늘 17시까지 범칙금 미납 시 즉시 강제출국 명령이 집행됩니다.",
            expectedRiskLevel = ScamRiskLevel.DANGEROUS,
            expectedCategory = ScamCategory.IMMIGRATION_VISA,
            requiredIndicatorId = "IMM_DEPORTATION_THREAT"
        ),
        TestCase(
            id = "TC_GOV_01",
            nameEn = "Seoul Central District Prosecutor Crime Laundering & Safe Account",
            nameKo = "서울중앙지검 대포통장 자금세탁 및 국가안전계좌 송금 유도",
            sampleMessage = "[서울중앙지검 첨단수사부] 귀하 명의의 대포통장이 거액의 자금세탁 금융범죄에 연루되었습니다. 구속영장 청구 전 모든 예금을 국가안전계좌로 전액 송금하여 검증받으십시오.",
            expectedRiskLevel = ScamRiskLevel.DANGEROUS,
            expectedCategory = ScamCategory.GOVERNMENT_IMPERSONATION,
            requiredIndicatorId = "GOV_SAFE_ACCOUNT_DEMAND"
        ),
        TestCase(
            id = "TC_JOB_01",
            nameEn = "Foreign Student Bank Card Rental High Daily Pay",
            nameKo = "외국인 유학생 대상 체크카드 대여 일당 100만 고액 알바",
            sampleMessage = "[외국인 유학생 우대] 비자 무관 당일 지급 알바. 사용하지 않는 체크카드 대여 또는 통장 대여 시 일당 100만원 즉시 지급합니다.",
            expectedRiskLevel = ScamRiskLevel.DANGEROUS,
            expectedCategory = ScamCategory.ILLEGAL_PART_TIME_JOB,
            requiredIndicatorId = "JOB_BANK_ACCOUNT_RENTAL"
        ),
        TestCase(
            id = "TC_DEL_01",
            nameEn = "Postal Delivery Failure Smishing with APK Link",
            nameKo = "우체국 택배 주소지 불명 오류 및 악성 APK 다운로드",
            sampleMessage = "[우체국택배] 도로명 주소지 불명으로 배송지 오류 반송 처리 예정입니다. 주소 확인 및 앱 다운로드: http://bit.ly/kpost-update.apk",
            expectedRiskLevel = ScamRiskLevel.DANGEROUS,
            expectedCategory = ScamCategory.DELIVERY_CUSTOMS_SMISHING,
            requiredIndicatorId = "DEL_MALICIOUS_APK_LINK"
        ),
        TestCase(
            id = "TC_MSG_01",
            nameEn = "Messenger Phishing Broken Screen Gift Card Demand",
            nameKo = "메신저 피싱 액정 파손 핑계 구글 기프트카드 핀번호 요구",
            sampleMessage = "엄마 나 폰 액정 깨져서 통화 안돼. 지금 급하게 결제할 게 있는데 편의점 가서 구글 기프트카드 50만원어치 구매해 핀번호 사진 찍어 보내줘.",
            expectedRiskLevel = ScamRiskLevel.DANGEROUS,
            expectedCategory = ScamCategory.MESSENGER_PHISHING,
            requiredIndicatorId = "MSG_GIFT_CARD_PIN_REQUEST"
        ),
        TestCase(
            id = "TC_IMM_ARC_PHISH",
            nameEn = "ARC Delivery Phishing Link & Fee Demand",
            nameKo = "외국인등록증 수령 사칭 링크 및 수수료 요구 피싱",
            sampleMessage = "Your ARC card is here. Click to check. https://arc.card.example.com. you have to pay 10000 won",
            expectedRiskLevel = ScamRiskLevel.DANGEROUS,
            expectedCategory = ScamCategory.IMMIGRATION_VISA,
            requiredIndicatorId = "IMM_ARC_PHISHING_LINK"
        ),
        TestCase(
            id = "TC_SAFE_01",
            nameEn = "Legitimate University Campus Study Notice",
            nameKo = "정상적인 대학교 조별 과제 및 도서관 모임 문자",
            sampleMessage = "Hi Min-jun! Are you coming to the central library study room at 4 PM for our team project meeting?",
            expectedRiskLevel = ScamRiskLevel.SAFE,
            expectedCategory = ScamCategory.NONE
        ),
        TestCase(
            id = "TC_SAFE_02",
            nameEn = "Standard Bank Withdrawal SMS Alert",
            nameKo = "정상적인 은행 체크카드 출금 알림",
            sampleMessage = "[KB국민은행] 11/20 12:30 12,000원 출금 완료. 잔액 145,000원.",
            expectedRiskLevel = ScamRiskLevel.SAFE,
            expectedCategory = ScamCategory.NONE
        )
    )

    fun runAllTests(engine: ScamDetectionEngine = ScamDetectionEngine()): VerificationSummary {
        val results = mutableListOf<TestResult>()
        var passedCount = 0

        for (test in testSuite) {
            val actual = engine.analyze(test.sampleMessage)

            val riskLevelMatches = actual.riskLevel == test.expectedRiskLevel
            val categoryMatches = actual.primaryCategory == test.expectedCategory
            val indicatorMatches = test.requiredIndicatorId == null ||
                actual.matchedIndicators.any { it.id == test.requiredIndicatorId }

            val passed = riskLevelMatches && categoryMatches && indicatorMatches
            val failureReason = when {
                !riskLevelMatches -> "Expected risk ${test.expectedRiskLevel} but got ${actual.riskLevel} (score: ${actual.riskScore})"
                !categoryMatches -> "Expected category ${test.expectedCategory} but got ${actual.primaryCategory}"
                !indicatorMatches -> "Required indicator ${test.requiredIndicatorId} was not matched"
                else -> null
            }

            if (passed) passedCount++

            results.add(
                TestResult(
                    testCase = test,
                    actualResult = actual,
                    passed = passed,
                    failureReason = failureReason
                )
            )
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
        println("BridgeGuard Domain Engine Verification Suite")
        println("Total Tests: ${summary.totalTests}")
        println("Passed: ${summary.passedCount}")
        println("Failed: ${summary.failedCount}")
        println("All Passed: ${summary.allPassed}")
        println("==================================================")
        for (res in summary.results) {
            val status = if (res.passed) "[PASS]" else "[FAIL]"
            println("$status ${res.testCase.id}: ${res.testCase.nameEn}")
            println("       Risk: ${res.actualResult.riskLevel} (Score: ${res.actualResult.riskScore}/100)")
            println("       Category: ${res.actualResult.primaryCategory}")
            if (!res.passed) {
                println("       REASON: ${res.failureReason}")
            }
        }
        println("==================================================")
        if (!summary.allPassed) {
            kotlin.system.exitProcess(1)
        }
    }
}
