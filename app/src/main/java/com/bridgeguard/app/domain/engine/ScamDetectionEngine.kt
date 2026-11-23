package com.bridgeguard.app.domain.engine

import com.bridgeguard.app.domain.model.AnalysisResult
import com.bridgeguard.app.domain.model.EmergencyContact
import com.bridgeguard.app.domain.model.ScamCategory
import com.bridgeguard.app.domain.model.ScamIndicator
import com.bridgeguard.app.domain.model.ScamRiskLevel
import java.util.Locale

class ScamDetectionEngine(
    private val rules: List<ScamRule> = defaultRules
) {

    fun analyze(message: String): AnalysisResult {
        val trimmed = message.trim()
        if (trimmed.isBlank()) {
            return AnalysisResult(
                rawMessage = message,
                riskLevel = ScamRiskLevel.SAFE,
                riskScore = 0,
                primaryCategory = ScamCategory.NONE,
                matchedIndicators = emptyList(),
                reasonsEn = listOf("Empty or whitespace-only message."),
                reasonsKo = listOf("내용이 비어 있는 메시지입니다."),
                adviceEn = listOf("No action needed."),
                adviceKo = listOf("특별한 조치가 필요하지 않습니다."),
                emergencyContacts = listOf(EmergencyContact.IMMIGRATION, EmergencyContact.POLICE)
            )
        }

        val normalized = trimmed.lowercase(Locale.ROOT)
            .replace("\\s+".toRegex(), " ")

        val matchedIndicators = mutableListOf<ScamIndicator>()
        var totalScore = 0
        val categoryScores = mutableMapOf<ScamCategory, Int>()

        for (rule in rules) {
            if (rule.matcher(normalized, trimmed)) {
                val indicator = rule.toIndicator()
                matchedIndicators.add(indicator)
                totalScore += rule.weight
                val currentCategoryScore = categoryScores.getOrDefault(rule.category, 0)
                categoryScores[rule.category] = currentCategoryScore + rule.weight
            }
        }

        // Cap score at 100
        val finalScore = totalScore.coerceIn(0, 100)

        val riskLevel = when {
            finalScore >= 60 -> ScamRiskLevel.DANGEROUS
            finalScore >= 25 -> ScamRiskLevel.SUSPICIOUS
            else -> ScamRiskLevel.SAFE
        }

        val primaryCategory = if (matchedIndicators.isEmpty()) {
            ScamCategory.NONE
        } else {
            categoryScores.maxByOrNull { it.value }?.key ?: ScamCategory.GENERAL_SUSPICIOUS
        }

        val reasonsEn = mutableListOf<String>()
        val reasonsKo = mutableListOf<String>()

        if (matchedIndicators.isEmpty()) {
            reasonsEn.add("No known scam keywords, suspicious links, or coercion patterns were detected.")
            reasonsKo.add("알려진 사기 키워드, 의심스러운 링크 또는 강압적 표현이 감지되지 않았습니다.")
        } else {
            for (indicator in matchedIndicators) {
                reasonsEn.add("${indicator.titleEn}: ${indicator.explanationEn}")
                reasonsKo.add("${indicator.titleKo}: ${indicator.explanationKo}")
            }
        }

        val adviceEn = generateAdviceEn(primaryCategory, riskLevel)
        val adviceKo = generateAdviceKo(primaryCategory, riskLevel)
        val contacts = determineEmergencyContacts(primaryCategory)

        return AnalysisResult(
            rawMessage = message,
            riskLevel = riskLevel,
            riskScore = finalScore,
            primaryCategory = primaryCategory,
            matchedIndicators = matchedIndicators,
            reasonsEn = reasonsEn,
            reasonsKo = reasonsKo,
            adviceEn = adviceEn,
            adviceKo = adviceKo,
            emergencyContacts = contacts
        )
    }

    private fun generateAdviceEn(category: ScamCategory, level: ScamRiskLevel): List<String> {
        if (level == ScamRiskLevel.SAFE) {
            return listOf(
                "This message appears normal.",
                "Always remain vigilant and never share your banking passwords or OTP codes."
            )
        }

        val advice = mutableListOf<String>()
        when (category) {
            ScamCategory.IMMIGRATION_VISA -> {
                advice.add("CRITICAL: Korean Immigration Service NEVER asks for money transfer, fines, or gift cards over SMS or messenger.")
                advice.add("Deportation orders are never issued via instant messaging. Do NOT panic.")
                advice.add("Call the official Immigration Contact Center directly at 1345 to check your actual visa and ARC status.")
            }
            ScamCategory.GOVERNMENT_IMPERSONATION -> {
                advice.add("CRITICAL: Prosecutors, Police, and FSS NEVER request transfers to a 'safe asset account' (안전계좌).")
                advice.add("Korean authorities NEVER threaten immediate arrest if you hang up the phone.")
                advice.add("Immediately hang up and call 112 (Police) or 1301 (Prosecution) to verify the authenticity.")
            }
            ScamCategory.ILLEGAL_PART_TIME_JOB -> {
                advice.add("DANGER: Handing over or renting your bank account/card is a major crime under the Electronic Financial Transactions Act (up to 5 years prison).")
                advice.add("Cash collection (수거책) jobs make you an active accomplice in voice phishing rings, resulting in arrest and immediate deportation.")
                advice.add("Reject all job offers that involve transferring money, withdrawing cash, or forwarding packages.")
            }
            ScamCategory.DELIVERY_CUSTOMS_SMISHING -> {
                advice.add("DO NOT CLICK ANY LINKS: Legitimate couriers (CJ, Korea Post) never require downloading APK files.")
                advice.add("If you clicked a link or downloaded an app, immediately turn on Airplane Mode and contact 118.")
                advice.add("Check your parcel tracking number directly on the official courier website or app, not via text links.")
            }
            ScamCategory.MESSENGER_PHISHING -> {
                advice.add("DO NOT BUY GIFT CARDS: Impersonators commonly claim broken phones to avoid phone calls.")
                advice.add("Call your family member or friend directly on their existing known phone number or make a video call.")
                advice.add("Never send photos of your ID card, ARC, credit cards, or authentication codes.")
            }
            ScamCategory.FINANCIAL_LOAN -> {
                advice.add("WARNING: Legitimate financial institutions never demand upfront fees or insurance deposits before loan disbursement.")
                advice.add("Do not transfer processing fees or deposit money into personal accounts.")
            }
            ScamCategory.GENERAL_SUSPICIOUS, ScamCategory.NONE -> {
                advice.add("Do not click unverified links or install unknown applications.")
                advice.add("If unsure, verify with your university international office or call 112.")
            }
        }
        return advice
    }

    private fun generateAdviceKo(category: ScamCategory, level: ScamRiskLevel): List<String> {
        if (level == ScamRiskLevel.SAFE) {
            return listOf(
                "정상적인 일반 메시지로 분석되었습니다.",
                "평소에도 금융 정보나 일회용 인증번호(OTP)를 타인과 공유하지 마세요."
            )
        }

        val advice = mutableListOf<String>()
        when (category) {
            ScamCategory.IMMIGRATION_VISA -> {
                advice.add("주의: 법무부 출입국은 어떠한 경우에도 문자나 메신저로 범칙금 송금이나 상품권을 요구하지 않습니다.")
                advice.add("문자 메시지로 즉시 강제출국 조치를 집행하지 않으므로 당황하지 마세요.")
                advice.add("의심스러울 경우 외국인종합안내센터(1345)로 직접 전화하여 본인의 체류 및 비자 상태를 확인하세요.")
            }
            ScamCategory.GOVERNMENT_IMPERSONATION -> {
                advice.add("핵심: 검찰, 경찰, 금융감독원은 절대 '국가안전계좌'로 송금을 요구하거나 금융 정보를 묻지 않습니다.")
                advice.add("수사기관은 전화를 끊으면 구속영장을 집행하겠다고 협박하지 않습니다.")
                advice.add("전화를 즉시 끊고 경찰청(112) 또는 검찰청(1301)으로 전화하여 진위 여부를 확인하세요.")
            }
            ScamCategory.ILLEGAL_PART_TIME_JOB -> {
                advice.add("경고: 통장이나 체크카드 대여·양도는 전자금융거래법 위반으로 최대 5년 이하 징역에 처해지는 중범죄입니다.")
                advice.add("현금 수거 및 단순 전달 아르바이트는 보이스피싱 공범으로 형사 처벌 및 강제 출국 대상이 됩니다.")
                advice.add("계좌 이체, 현금 인출 대행, 단순 배송 대행 등의 고수익 유혹에 절대 응하지 마세요.")
            }
            ScamCategory.DELIVERY_CUSTOMS_SMISHING -> {
                advice.add("링크 클릭 금지: 택배사(우체국, CJ 등)는 앱 파일(APK) 설치나 개인정보 입력을 요구하지 않습니다.")
                advice.add("링크를 클릭하여 악성 앱을 설치한 경우 즉시 비행기 탑승 모드로 전환 후 118로 상담하세요.")
                advice.add("운송장 번호 조회는 문자의 링크 대신 공식 택배사 웹사이트나 앱에서 직접 조회하세요.")
            }
            ScamCategory.MESSENGER_PHISHING -> {
                advice.add("상품권 구매 금지: 핸드폰 액정이 깨졌다는 핑계는 전형적인 메신저 피싱 수법입니다.")
                advice.add("기존에 알고 있던 상대방의 원래 번호로 직접 통화하거나 영상통화로 본인임을 확인하세요.")
                advice.add("신분증 사진(외국인등록증), 신용카드 사진, 인증번호를 절대 전송하지 마세요.")
            }
            ScamCategory.FINANCIAL_LOAN -> {
                advice.add("경고: 금융기관은 대출 실행 전에 보증료, 예치금, 신용등급 상향비 등 선입금을 요구하지 않습니다.")
                advice.add("어떠한 명목으로도 개인 명의 계좌로 수수료를 선입금하지 마세요.")
            }
            ScamCategory.GENERAL_SUSPICIOUS, ScamCategory.NONE -> {
                advice.add("출처가 불분명한 링크를 클릭하거나 신원 미상의 앱을 설치하지 마세요.")
                advice.add("의심스러운 상황에서는 학교 국제교류처나 112로 도움을 요청하세요.")
            }
        }
        return advice
    }

    private fun determineEmergencyContacts(category: ScamCategory): List<EmergencyContact> {
        return when (category) {
            ScamCategory.IMMIGRATION_VISA -> listOf(
                EmergencyContact.IMMIGRATION,
                EmergencyContact.POLICE
            )
            ScamCategory.GOVERNMENT_IMPERSONATION -> listOf(
                EmergencyContact.POLICE,
                EmergencyContact.PROSECUTION,
                EmergencyContact.FINANCIAL_SUPERVISORY_SERVICE
            )
            ScamCategory.ILLEGAL_PART_TIME_JOB -> listOf(
                EmergencyContact.POLICE,
                EmergencyContact.FINANCIAL_SUPERVISORY_SERVICE
            )
            ScamCategory.DELIVERY_CUSTOMS_SMISHING -> listOf(
                EmergencyContact.KISA_CYBER,
                EmergencyContact.POLICE
            )
            ScamCategory.MESSENGER_PHISHING -> listOf(
                EmergencyContact.POLICE,
                EmergencyContact.FINANCIAL_SUPERVISORY_SERVICE
            )
            ScamCategory.FINANCIAL_LOAN -> listOf(
                EmergencyContact.FINANCIAL_SUPERVISORY_SERVICE,
                EmergencyContact.POLICE
            )
            ScamCategory.GENERAL_SUSPICIOUS, ScamCategory.NONE -> listOf(
                EmergencyContact.POLICE,
                EmergencyContact.IMMIGRATION
            )
        }
    }

    companion object {
        val defaultRules: List<ScamRule> = listOf(
            // --- IMMIGRATION & VISA SCAMS ---
            ScamRule(
                id = "IMM_ARC_INVALIDATION",
                category = ScamCategory.IMMIGRATION_VISA,
                weight = 40,
                titleEn = "Alien Registration / Visa Suspension Threat",
                titleKo = "외국인등록증 / 비자 정지·취소 협박",
                explanationEn = "Mentions invalidation, revocation, or suspension of Alien Registration Card (ARC) or visa.",
                explanationKo = "외국인등록증 또는 체류자격(비자) 정지, 말소, 취소 등을 언급하여 공포심을 유발합니다."
            ) { norm, _ ->
                val mentionsVisaOrArc = norm.contains("외국인등록증") || norm.contains("arc") ||
                    norm.contains("alien registration") || norm.contains("체류자격") ||
                    norm.contains("체류기간") || norm.contains("비자 만료") ||
                    norm.contains("비자 취소") || norm.contains("visa cancel")
                val mentionsInvalidation = norm.contains("정지") || norm.contains("말소") ||
                    norm.contains("무효") || norm.contains("취소") ||
                    norm.contains("suspended") || norm.contains("revoked") ||
                    norm.contains("invalid")
                mentionsVisaOrArc && mentionsInvalidation
            },

            ScamRule(
                id = "IMM_DEPORTATION_THREAT",
                category = ScamCategory.IMMIGRATION_VISA,
                weight = 45,
                titleEn = "Imminent Deportation Threat",
                titleKo = "강제출국 및 출국명령 협박",
                explanationEn = "Coercive threats of immediate forced deportation or expulsion from South Korea.",
                explanationKo = "한국에서의 즉시 강제출국, 출국명령 등 극단적 조치를 거론하며 협박합니다."
            ) { norm, _ ->
                norm.contains("강제출국") || norm.contains("출국명령") ||
                    norm.contains("강제퇴거") || norm.contains("deportation") ||
                    norm.contains("deported") || norm.contains("expulsion") ||
                    norm.contains("출국 조치")
            },

            ScamRule(
                id = "IMM_AUTHORITY_IMPERSONATION",
                category = ScamCategory.IMMIGRATION_VISA,
                weight = 25,
                titleEn = "Immigration Office Impersonation",
                titleKo = "출입국관리사무소 기관 사칭",
                explanationEn = "Claims to represent the Korea Immigration Service or Ministry of Justice.",
                explanationKo = "출입국관리사무소, 법무부 출입국·외국인청 등 공식 행정기관을 사칭합니다."
            ) { norm, _ ->
                norm.contains("출입국관리사무소") || norm.contains("출입국·외국인청") ||
                    norm.contains("출입국 외국인청") || norm.contains("법무부 출입국") ||
                    norm.contains("immigration office") || norm.contains("korea immigration")
            },

            ScamRule(
                id = "IMM_FINE_PAYMENT_DEMAND",
                category = ScamCategory.IMMIGRATION_VISA,
                weight = 40,
                titleEn = "Immigration Fine / Security Deposit Demand",
                titleKo = "비자 범칙금 / 보증금 송금 요구",
                explanationEn = "Demands urgent payment of fines or security deposits to avoid visa cancellation.",
                explanationKo = "비자 취소를 막기 위해 범칙금, 과태료, 보증금 입금을 요구합니다."
            ) { norm, _ ->
                val mentionsMoney = norm.contains("범칙금") || norm.contains("벌금") ||
                    norm.contains("과태료") || norm.contains("보증금") ||
                    norm.contains("입금") || norm.contains("송금") ||
                    norm.contains("fine") || norm.contains("transfer fee")
                val mentionsVisaContext = norm.contains("비자") || norm.contains("visa") ||
                    norm.contains("체류") || norm.contains("출입국") ||
                    norm.contains("등록증")
                mentionsMoney && mentionsVisaContext
            },

            ScamRule(
                id = "IMM_ARC_PHISHING_LINK",
                category = ScamCategory.IMMIGRATION_VISA,
                weight = 45,
                titleEn = "ARC Card / Visa Delivery Phishing Link",
                titleKo = "외국인등록증 / 비자 수령 사칭 피싱 링크",
                explanationEn = "Claims your ARC card or visa is ready/issued and provides an external link. Official ARC cards are issued in person or via registered post, never through web links.",
                explanationKo = "외국인등록증(ARC)이나 비자가 발급되었다며 외부 링크 접속을 유도합니다. 출입국은 웹 링크로 카드를 배송하거나 확인시키지 않습니다."
            ) { norm, orig ->
                val mentionsVisaOrArc = norm.contains("arc") || norm.contains("외국인등록증") ||
                    norm.contains("alien registration") || norm.contains("체류자격") ||
                    norm.contains("비자") || norm.contains("visa") || norm.contains("immigration") ||
                    norm.contains("hikorea") || norm.contains("하이코리아")
                val hasLinkOrClick = hasUrl(orig) || norm.contains("click to check") ||
                    norm.contains("click here") || norm.contains("check here") ||
                    norm.contains("클릭") || norm.contains("확인 링크")
                mentionsVisaOrArc && hasLinkOrClick
            },

            ScamRule(
                id = "IMM_ARC_FEE_PAYMENT_DEMAND",
                category = ScamCategory.IMMIGRATION_VISA,
                weight = 45,
                titleEn = "ARC / Immigration Fee Demand in Message",
                titleKo = "외국인등록증 / 비자 수수료 송금·결제 요구",
                explanationEn = "Demands paying money or fees (in won/krw/cash) for ARC card delivery or visa issuance via text. Official fees are never collected via unverified text links.",
                explanationKo = "외국인등록증 발급이나 비자 처리를 핑계로 문자메시지를 통해 원화(won) 입금이나 결제를 요구합니다."
            ) { norm, _ ->
                val mentionsVisaOrArc = norm.contains("arc") || norm.contains("외국인등록증") ||
                    norm.contains("alien registration") || norm.contains("비자") ||
                    norm.contains("visa") || norm.contains("immigration") ||
                    norm.contains("체류")
                val mentionsPayment = norm.contains("pay") || norm.contains("won") ||
                    norm.contains("krw") || norm.contains("fee") ||
                    norm.contains("cost") || norm.contains("deposit") ||
                    norm.contains("결제") || norm.contains("납부") ||
                    norm.contains("송금") || norm.contains("입금") ||
                    norm.contains("원")
                mentionsVisaOrArc && mentionsPayment
            },

            ScamRule(
                id = "GOV_NON_OFFICIAL_DOMAIN_SMISHING",
                category = ScamCategory.IMMIGRATION_VISA,
                weight = 50,
                titleEn = "Fake Government / ARC Unofficial Domain Smishing",
                titleKo = "공공기관 / 외국인등록증 사칭 비공식 도메인 스미싱",
                explanationEn = "Mentions ARC, immigration, police, or government services with an unofficial domain. South Korean government websites strictly use '.go.kr'.",
                explanationKo = "외국인등록증, 출입국, 공공기관을 사칭하면서 공식 정부 도메인(.go.kr)이 아닌 일반 사설 도메인(.com, .net, .xyz 등) 링크를 제공합니다."
            ) { norm, orig ->
                val mentionsGovOrArc = norm.contains("arc") || norm.contains("외국인등록증") ||
                    norm.contains("alien registration") || norm.contains("immigration") ||
                    norm.contains("출입국") || norm.contains("비자") || norm.contains("visa") ||
                    norm.contains("police") || norm.contains("경찰") || norm.contains("검찰") ||
                    norm.contains("prosecutor") || norm.contains("court") || norm.contains("법원")
                val hasLink = hasUrl(orig)
                val isOfficialGoKr = orig.contains(".go.kr", ignoreCase = true) || orig.contains(".kr/go/", ignoreCase = true)
                mentionsGovOrArc && hasLink && !isOfficialGoKr
            },

            // --- LAW ENFORCEMENT & VOICE PHISHING ---
            ScamRule(
                id = "GOV_PROSECUTOR_POLICE_IMPERSONATION",
                category = ScamCategory.GOVERNMENT_IMPERSONATION,
                weight = 35,
                titleEn = "Prosecution / Police Agency Impersonation",
                titleKo = "검찰 / 경찰 수사기관 사칭",
                explanationEn = "Claims to be a prosecutor, criminal investigator, or police officer.",
                explanationKo = "서울중앙지검 검사, 형사, 수사관 등을 사칭하여 권위를 내세웁니다."
            ) { norm, _ ->
                norm.contains("서울중앙지검") || norm.contains("대검찰청") ||
                    norm.contains("중앙지검") || norm.contains("검찰청") ||
                    norm.contains("수사관") || norm.contains("경찰청") ||
                    norm.contains("금융감독원") || norm.contains("금감원") ||
                    norm.contains("prosecutor") || norm.contains("prosecution office")
            },

            ScamRule(
                id = "GOV_CRIME_LAUNDERING_ACCUSATION",
                category = ScamCategory.GOVERNMENT_IMPERSONATION,
                weight = 45,
                titleEn = "Crime / Money Laundering Allegation",
                titleKo = "대포통장 / 자금세탁 범죄 연루 협박",
                explanationEn = "Falsely accuses your identity or bank account of being used in financial crimes.",
                explanationKo = "귀하의 명의나 계좌가 대포통장, 자금세탁 등 대형 금융 범죄에 연루되었다고 주장합니다."
            ) { norm, _ ->
                norm.contains("대포통장") || norm.contains("자금세탁") ||
                    norm.contains("금융범죄") || norm.contains("사기사건 연루") ||
                    norm.contains("범죄 연루") || norm.contains("계좌 동결") ||
                    norm.contains("명의도용") || norm.contains("money laundering") ||
                    norm.contains("criminal investigation")
            },

            ScamRule(
                id = "GOV_SAFE_ACCOUNT_DEMAND",
                category = ScamCategory.GOVERNMENT_IMPERSONATION,
                weight = 50,
                titleEn = "Safe Custody Account Transfer Demand",
                titleKo = "국가안전계좌 송금 유도 (보이스피싱 전형)",
                explanationEn = "Demands transferring money to a 'government safe account' for verification or protection.",
                explanationKo = "자산 보호나 검증을 핑계로 국가안전계좌, 임시 예치 계좌로 자금 송금을 요구합니다."
            ) { norm, _ ->
                norm.contains("국가안전계좌") || norm.contains("안전계좌") ||
                    norm.contains("안전 계좌") || norm.contains("예치금") ||
                    norm.contains("safe asset account") || norm.contains("safe account") ||
                    (norm.contains("계좌") && norm.contains("전액 송금"))
            },

            ScamRule(
                id = "GOV_ARREST_SECRECY_COERCION",
                category = ScamCategory.GOVERNMENT_IMPERSONATION,
                weight = 40,
                titleEn = "Arrest Warrant & Secrecy Coercion",
                titleKo = "구속영장 발부 및 비밀 유지 강요",
                explanationEn = "Threatens immediate arrest warrant and forbids hanging up or telling third parties.",
                explanationKo = "구속영장 발부를 협박하거나 통화 종료 금지, 제3자 발설 금지를 강요합니다."
            ) { norm, _ ->
                norm.contains("구속영장") || norm.contains("체포영장") ||
                    norm.contains("비밀 엄수") || norm.contains("전화 끊지 마") ||
                    norm.contains("주변에 알리면") || norm.contains("도청") ||
                    norm.contains("arrest warrant") || norm.contains("do not hang up")
            },

            // --- ILLEGAL PART-TIME JOBS & ACCOUNT RENTAL ---
            ScamRule(
                id = "JOB_BANK_ACCOUNT_RENTAL",
                category = ScamCategory.ILLEGAL_PART_TIME_JOB,
                weight = 50,
                titleEn = "Bank Account / Debit Card Rental Solicitation",
                titleKo = "통장 / 체크카드 대여·양도 요구 (전자금융거래법 위반)",
                explanationEn = "Offering large cash payments to rent or borrow your bank account, passbook, or debit card.",
                explanationKo = "일당 50~100만원 등 고수익을 미끼로 통장, 체크카드 대여 및 양도를 유혹합니다."
            ) { norm, _ ->
                val mentionsAccount = norm.contains("통장 대여") || norm.contains("통장 임대") ||
                    norm.contains("체크카드 대여") || norm.contains("카드 전달") ||
                    norm.contains("계좌 대여") || norm.contains("계좌 양도") ||
                    norm.contains("명의 대여") || norm.contains("rent account") ||
                    norm.contains("rent bank card")
                val mentionsPay = norm.contains("일당") || norm.contains("수수료") ||
                    norm.contains("고수익") || norm.contains("고액") ||
                    norm.contains("100만") || norm.contains("50만") ||
                    norm.contains("daily pay")
                mentionsAccount || (norm.contains("체크카드") && mentionsPay)
            },

            ScamRule(
                id = "JOB_CASH_COURIER_MULE",
                category = ScamCategory.ILLEGAL_PART_TIME_JOB,
                weight = 50,
                titleEn = "Cash Courier / Money Mule Recruitment",
                titleKo = "현금 수거책 / 전달책 모집 (보이스피싱 공범)",
                explanationEn = "Recruiting individuals to withdraw cash, collect funds from strangers, or transfer envelopes.",
                explanationKo = "단순 심부름 명목으로 낯선 사람에게 현금을 받아 전달하거나 인출하는 일을 시킵니다."
            ) { norm, _ ->
                norm.contains("현금 수거") || norm.contains("현금 전달") ||
                    norm.contains("수거책") || norm.contains("전달책") ||
                    norm.contains("현금 인출 알바") || norm.contains("외화 송금 대행") ||
                    norm.contains("cash courier") || norm.contains("cash collection job")
            },

            ScamRule(
                id = "JOB_FOREIGN_STUDENT_BAIT",
                category = ScamCategory.ILLEGAL_PART_TIME_JOB,
                weight = 25,
                titleEn = "Unrealistic High-Pay Student Job Bait",
                titleKo = "외국인 유학생 대상 고수익 미끼 알바",
                explanationEn = "Offers easy high daily pay claiming no visa verification or experience required.",
                explanationKo = "비자 확인 없음, 단순 업무, 당일 지급 고수익을 내세워 유학생을 유인합니다."
            ) { norm, _ ->
                val foreignStudent = norm.contains("외국인") || norm.contains("유학생") ||
                    norm.contains("비자 무관") || norm.contains("foreign student") ||
                    norm.contains("no visa check")
                val highPay = norm.contains("고수익") || norm.contains("고액 알바") ||
                    norm.contains("당일 지급") || norm.contains("daily cash") ||
                    norm.contains("easy money")
                foreignStudent && highPay
            },

            // --- DELIVERY & CUSTOMS SMISHING ---
            ScamRule(
                id = "DEL_ADDRESS_ISSUE_MALICIOUS_LINK",
                category = ScamCategory.DELIVERY_CUSTOMS_SMISHING,
                weight = 45,
                titleEn = "Delivery Address Failure with Link",
                titleKo = "택배 배송지 오류 사칭 스미싱 링크",
                explanationEn = "Claims package delivery failed due to address error and provides an external link.",
                explanationKo = "주소지 불명, 도로명 오류 등으로 배송이 불가하다며 외부 링크 접속을 유도합니다."
            ) { norm, orig ->
                val mentionsDelivery = norm.contains("택배") || norm.contains("우체국") ||
                    norm.contains("cj대한통운") || norm.contains("배송지") ||
                    norm.contains("주소지") || norm.contains("미수령") ||
                    norm.contains("delivery") || norm.contains("parcel")
                val mentionsAddressError = norm.contains("오류") || norm.contains("불명") ||
                    norm.contains("불일치") || norm.contains("반송") ||
                    norm.contains("failed") || norm.contains("address error")
                val containsLink = hasUrl(orig)
                mentionsDelivery && (mentionsAddressError || containsLink) && containsLink
            },

            ScamRule(
                id = "DEL_CUSTOMS_TAX_HELD",
                category = ScamCategory.DELIVERY_CUSTOMS_SMISHING,
                weight = 35,
                titleEn = "Customs Clearance Fee Smishing",
                titleKo = "통관 보류 / 관세 미납 사칭 스미싱",
                explanationEn = "Claims an overseas package is held at customs for tax payment or clearance code verification.",
                explanationKo = "해외 특송 통관 보류, 관세 미납 등을 이유로 링크 클릭이나 과금을 유도합니다."
            ) { norm, orig ->
                val mentionsCustoms = norm.contains("통관") || norm.contains("관세") ||
                    norm.contains("개인통관고유부호") || norm.contains("세관") ||
                    norm.contains("customs") || norm.contains("clearance")
                mentionsCustoms && (hasUrl(orig) || norm.contains("미납") || norm.contains("보류"))
            },

            ScamRule(
                id = "DEL_MALICIOUS_APK_LINK",
                category = ScamCategory.DELIVERY_CUSTOMS_SMISHING,
                weight = 50,
                titleEn = "Malicious APK / App Download Link",
                titleKo = "악성 앱 (.apk) 다운로드 링크 감지",
                explanationEn = "Contains a link to download an Android APK application file directly.",
                explanationKo = "문자 메시지에 안드로이드 앱 설치 파일(.apk) 다운로드 링크가 포함되어 있습니다."
            ) { norm, orig ->
                norm.contains(".apk") || orig.contains(".apk", ignoreCase = true)
            },

            // --- MESSENGER PHISHING / FAMILY IMPERSONATION ---
            ScamRule(
                id = "MSG_BROKEN_PHONE_SCREEN",
                category = ScamCategory.MESSENGER_PHISHING,
                weight = 40,
                titleEn = "Broken Phone Screen Excuse",
                titleKo = "핸드폰 액정 파손 핑계 (메신저 피싱)",
                explanationEn = "Claims phone screen is broken or microphone is broken so they cannot speak on phone.",
                explanationKo = "액정이 깨져서 전화 통화가 안 된다는 핑계로 오직 메신저로만 대화를 유도합니다."
            ) { norm, _ ->
                norm.contains("액정 깨져") || norm.contains("액정 파손") ||
                    norm.contains("폰 고장") || norm.contains("통화가 안 돼") ||
                    norm.contains("통화 안돼") || norm.contains("전화 안돼") ||
                    norm.contains("phone broken") || norm.contains("screen broken") ||
                    norm.contains("can't call right now")
            },

            ScamRule(
                id = "MSG_GIFT_CARD_PIN_REQUEST",
                category = ScamCategory.MESSENGER_PHISHING,
                weight = 50,
                titleEn = "Urgent Gift Card / Voucher Purchase Demand",
                titleKo = "구글 기프트카드 / 상품권 핀번호 요구",
                explanationEn = "Urges purchasing Google Play gift cards or cultural vouchers and sending the PIN codes.",
                explanationKo = "급한 인증이나 결제를 핑계로 구글 기프트카드, 문화상품권 구매 후 핀번호 전송을 요구합니다."
            ) { norm, _ ->
                val mentionsGiftCard = norm.contains("기프트카드") || norm.contains("구글플레이") ||
                    norm.contains("문화상품권") || norm.contains("해피머니") ||
                    norm.contains("gift card") || norm.contains("google play")
                val mentionsPinOrBuy = norm.contains("핀번호") || norm.contains("바코드") ||
                    norm.contains("구매해") || norm.contains("사다줘") ||
                    norm.contains("pin number") || norm.contains("buy")
                mentionsGiftCard && mentionsPinOrBuy
            },

            ScamRule(
                id = "MSG_ID_CREDIT_CARD_PHOTO",
                category = ScamCategory.MESSENGER_PHISHING,
                weight = 45,
                titleEn = "ID / Credit Card Photo Request",
                titleKo = "외국인등록증 / 신분증·신용카드 사진 전송 요구",
                explanationEn = "Asking to take a picture of your ID card, ARC, or credit card and send it via chat.",
                explanationKo = "급한 본인 확인을 빙자하여 외국인등록증 앞뒤 사진, 신용카드 사진 촬영 전송을 요구합니다."
            ) { norm, _ ->
                val mentionsPhoto = norm.contains("사진 찍어") || norm.contains("사진 보내") ||
                    norm.contains("찍어서 보내") || norm.contains("send photo") ||
                    norm.contains("picture of")
                val mentionsCardOrId = norm.contains("신분증") || norm.contains("외국인등록증") ||
                    norm.contains("신용카드") || norm.contains("보안카드") ||
                    norm.contains("id card") || norm.contains("arc card")
                mentionsPhoto && mentionsCardOrId
            },

            // --- FINANCIAL LOAN & ADVANCE FEE SCAMS ---
            ScamRule(
                id = "LOAN_ADVANCE_FEE_DEMAND",
                category = ScamCategory.FINANCIAL_LOAN,
                weight = 45,
                titleEn = "Upfront Loan Fee / Deposit Demand",
                titleKo = "대출 보증료 / 신용 상향비 선입금 요구",
                explanationEn = "Demanding upfront insurance deposits or processing fees before approving a loan.",
                explanationKo = "정부 지원 저금리 대출을 미끼로 보증보험료, 전산 작업비 등 선입금을 요구합니다."
            ) { norm, _ ->
                val mentionsLoan = norm.contains("대출") || norm.contains("정부지원") ||
                    norm.contains("햇살론") || norm.contains("loan") ||
                    norm.contains("subsidy")
                val mentionsAdvanceFee = norm.contains("보증료") || norm.contains("선입금") ||
                    norm.contains("신용평점") || norm.contains("공증료") ||
                    norm.contains("수수료 선납") || norm.contains("processing fee") ||
                    norm.contains("upfront deposit")
                mentionsLoan && mentionsAdvanceFee
            },

            // --- GENERAL COERCION & SUSPICIOUS SHORT LINKS ---
            ScamRule(
                id = "GEN_SUSPICIOUS_SHORT_URL",
                category = ScamCategory.GENERAL_SUSPICIOUS,
                weight = 25,
                titleEn = "Suspicious Shortened / IP Link",
                titleKo = "의심스러운 단축 URL 또는 외부 링크",
                explanationEn = "Contains an obfuscated URL shortener or unfamiliar domain commonly used in phishing.",
                explanationKo = "피싱에 자주 악용되는 단축 URL(bit.ly, me2.do 등)이나 낯선 웹사이트 주소가 포함되어 있습니다."
            ) { _, orig ->
                hasSuspiciousShortUrl(orig)
            },

            ScamRule(
                id = "GEN_URGENT_TIMELIMIT_PRESSURE",
                category = ScamCategory.GENERAL_SUSPICIOUS,
                weight = 15,
                titleEn = "Artificial Urgent Time Pressure",
                titleKo = "인위적 긴급 시한 압박",
                explanationEn = "Uses artificial countdowns like 'within 2 hours' or 'today by 5 PM' to induce panic.",
                explanationKo = "'2시간 이내', '오늘 17시까지' 등 촉박한 기한을 제시하여 이성적 판단을 방해합니다."
            ) { norm, _ ->
                norm.contains("시간 이내") || norm.contains("당일 즉시") ||
                    norm.contains("즉시 처리") || norm.contains("17시까지") ||
                    norm.contains("within 2 hours") || norm.contains("today by") ||
                    norm.contains("urgent deadline")
            },

            // --- WHATSAPP & MESSENGER ACCOUNT TAKEOVER / TASK SCAMS ---
            ScamRule(
                id = "MSG_WHATSAPP_CODE_TAKEOVER",
                category = ScamCategory.MESSENGER_PHISHING,
                weight = 50,
                titleEn = "WhatsApp / Messenger 6-Digit Code Theft",
                titleKo = "카카오톡·왓츠앱 6자리 인증번호 탈취 시도",
                explanationEn = "Falsely claiming a 6-digit WhatsApp code or OTP was sent by mistake and asking you to forward it.",
                explanationKo = "인증번호나 6자리 왓츠앱 코드를 잘못 보냈다며 다시 알려달라고 요구하는 계정 탈취 수법입니다."
            ) { norm, _ ->
                val mentionsCode = norm.contains("whatsapp code") || norm.contains("whatsapp verification") ||
                    norm.contains("6-digit code") || norm.contains("6 digit code") ||
                    norm.contains("verification code") || norm.contains("인증번호") ||
                    norm.contains("인증 번호") || norm.contains("otp")
                val mentionsMistakeOrSend = norm.contains("send it back") || norm.contains("send me") ||
                    norm.contains("wrong number") || norm.contains("accidentally sent") ||
                    norm.contains("forward") || norm.contains("잘못 보냈") ||
                    norm.contains("알려줘") || norm.contains("보내줘") ||
                    norm.contains("다시 보내")
                mentionsCode && mentionsMistakeOrSend
            },

            ScamRule(
                id = "JOB_ONLINE_TASK_PART_TIME",
                category = ScamCategory.ILLEGAL_PART_TIME_JOB,
                weight = 45,
                titleEn = "WhatsApp / Telegram Online Task Scam",
                titleKo = "왓츠앱 / 텔레그램 온라인 리뷰·좋아요 미끼 알바",
                explanationEn = "Unsolicited messenger offer promising high daily salary for liking videos or rating products.",
                explanationKo = "유튜브 좋아요, 쇼핑몰 리뷰 작성 등 단순 업무로 일당 수십만원을 벌 수 있다며 유인하는 신종 사기입니다."
            ) { norm, _ ->
                val mentionsJobOffer = norm.contains("part time") || norm.contains("part-time") ||
                    norm.contains("online job") || norm.contains("task job") ||
                    norm.contains("review job") || norm.contains("like video") ||
                    norm.contains("youtube like") || norm.contains("flexible job") ||
                    norm.contains("daily income") || norm.contains("daily salary") ||
                    norm.contains("간단한 알바") || norm.contains("온라인 부업")
                val mentionsRewardsOrApp = norm.contains("whatsapp") || norm.contains("telegram") ||
                    norm.contains("earn") || norm.contains("daily") ||
                    norm.contains("usd") || norm.contains("krw") ||
                    norm.contains("수익") || norm.contains("원")
                mentionsJobOffer && mentionsRewardsOrApp
            },

            ScamRule(
                id = "MSG_URGENT_MONEY_TRANSFER",
                category = ScamCategory.MESSENGER_PHISHING,
                weight = 40,
                titleEn = "Urgent Messenger Money Demand",
                titleKo = "메신저 긴급 금전 이체 요구",
                explanationEn = "Urgent request to transfer money claiming an emergency while avoiding phone calls.",
                explanationKo = "통화가 어렵다는 핑계를 대며 메신저로 급하게 돈을 송금해 달라고 요청합니다."
            ) { norm, _ ->
                val mentionsMoney = norm.contains("send money") || norm.contains("urgent transfer") ||
                    norm.contains("need money") || norm.contains("wire transfer") ||
                    norm.contains("돈 보내") || norm.contains("송금해") ||
                    norm.contains("입금해")
                val mentionsEmergency = norm.contains("emergency") || norm.contains("urgent") ||
                    norm.contains("cant call") || norm.contains("cannot call") ||
                    norm.contains("급해서") || norm.contains("통화 안돼") ||
                    norm.contains("급한 일")
                mentionsMoney && mentionsEmergency
            },

            ScamRule(
                id = "GEN_PAYMENT_LINK_SMISHING",
                category = ScamCategory.GENERAL_SUSPICIOUS,
                weight = 40,
                titleEn = "Unsolicited Payment Demand with External Link",
                titleKo = "외부 링크 접속 및 송금·결제 요구",
                explanationEn = "Direct demand to pay money or fees accompanied by an external web link.",
                explanationKo = "문자메시지로 외부 웹 링크와 함께 특정 금액의 송금 또는 결제를 요구합니다."
            ) { norm, orig ->
                val mentionsPayment = norm.contains("pay") || norm.contains("have to pay") ||
                    norm.contains("must pay") || norm.contains("결제") ||
                    norm.contains("송금") || norm.contains("입금") ||
                    norm.contains("납부")
                val mentionsCurrency = norm.contains("won") || norm.contains("krw") ||
                    norm.contains("원") || norm.contains("$") || norm.contains("usd")
                val hasLink = hasUrl(orig)
                mentionsPayment && mentionsCurrency && hasLink
            },

            ScamRule(
                id = "GEN_CLICK_TO_VERIFY_CALL_TO_ACTION",
                category = ScamCategory.GENERAL_SUSPICIOUS,
                weight = 25,
                titleEn = "Phishing Call-To-Action Link Hook",
                titleKo = "클릭 유도형 피싱 링크 문구",
                explanationEn = "Uses manipulative call-to-action phrases such as 'click to check' or 'tap to verify' with an external link.",
                explanationKo = "'click to check', '클릭하여 확인' 등 링크 접속을 유도하는 전형적인 피싱 낚시 문구입니다."
            ) { norm, orig ->
                val clickHook = norm.contains("click to") || norm.contains("click here") ||
                    norm.contains("check here") || norm.contains("tap link") ||
                    norm.contains("클릭") || norm.contains("눌러 확인") ||
                    norm.contains("접속하여 확인")
                val hasLink = hasUrl(orig)
                clickHook && hasLink
            }
        )

        private fun hasUrl(text: String): Boolean {
            val urlPattern = "(?i)\\b(https?://|www\\.)\\S+|\\b[a-zA-Z0-9.-]+\\.(com|net|org|kr|do|top|xyz|cc|app|me|info|site|online|club|vip|live)\\b".toRegex()
            return urlPattern.containsMatchIn(text)
        }

        private fun hasSuspiciousShortUrl(text: String): Boolean {
            val shortenerPattern = "(?i)(bit\\.ly|me2\\.do|tinyurl\\.com|is\\.gd|t\\.co|cutt\\.ly|rb\\.gy|vo\\.la|kko\\.to|\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3})".toRegex()
            return shortenerPattern.containsMatchIn(text)
        }
    }
}
