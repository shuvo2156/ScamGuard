package com.bridgeguard.app.domain.engine

import com.bridgeguard.app.domain.model.AnalysisResult
import com.bridgeguard.app.domain.model.EmergencyContact
import com.bridgeguard.app.domain.model.EngineSource
import com.bridgeguard.app.domain.model.MessageClassification
import com.bridgeguard.app.domain.model.OfficialVerification
import com.bridgeguard.app.domain.model.ScamCategory
import com.bridgeguard.app.domain.model.ScamIndicator
import com.bridgeguard.app.domain.model.ScamRiskLevel
import com.bridgeguard.app.domain.model.StudentVisaCategory
import com.bridgeguard.app.domain.model.VisaContextAssessment
import java.util.Locale

/**
 * Contextual, explainable scam analysis.
 *
 * Unlike a keyword counter, this engine first extracts *signals* (what the sender wants, how
 * they pressure the reader, whether a link is trustworthy) and then decides a verdict from the
 * *combination* of signals. Mentioning a topic such as ARC, visa, immigration or a bank is NOT
 * itself a risk signal — only requests, threats, credential asks and deceptive links are.
 *
 * The offline engine deliberately returns `confidence = null`: it has no calibrated probability
 * and must never fabricate one.
 */
class ScamDetectionEngine(
    private val liveCheckAvailable: Boolean = false
) {

    fun analyze(
        message: String,
        visaCategory: StudentVisaCategory = StudentVisaCategory.D2_UNIVERSITY,
        visaContextBoostEnabled: Boolean = true
    ): AnalysisResult {
        val trimmed = message.trim()
        if (trimmed.isBlank()) {
            return baseResult(
                message,
                classification = MessageClassification.UNCERTAIN,
                risk = ScamRiskLevel.LOW,
                score = 0,
                category = ScamCategory.NONE,
                indicators = emptyList(),
                intentEn = "Empty message.",
                intentKo = "빈 메시지입니다.",
                actionEn = "Nothing to act on.",
                actionKo = "조치할 내용이 없습니다.",
                reasonsEn = listOf("The message is empty, so there is not enough evidence to classify it."),
                reasonsKo = listOf("메시지가 비어 있어 분류할 증거가 충분하지 않습니다."),
                adviceEn = listOf("No action needed."),
                adviceKo = listOf("특별한 조치가 필요하지 않습니다."),
                visaContext = VisaContextAssessment(
                    visaCategory = visaCategory,
                    visaRiskElevated = false,
                    scoreBoost = 0,
                    alertTitleEn = "${visaCategory.code} Context Ready",
                    alertTitleKo = "${visaCategory.code} 비자 문맥 대기",
                    impactEn = "No message content to evaluate against ${visaCategory.titleEn} rules.",
                    impactKo = "${visaCategory.titleKo} 기준으로 검사할 메시지 내용이 없습니다."
                )
            )
        }

        val norm = normalize(trimmed)
        val urls = OfficialSourceVerifier.extractUrls(trimmed)
        val hasAnyUrl = urls.isNotEmpty()
        val hasOfficialUrl = urls.any {
            it.isOfficialGoKr || it.isKnownOfficial || it.isKnownBank || it.isKnownUniversity || it.isKnownCourier
        }
        val hasSuspiciousUrl = urls.any { it.isShortener || it.isIpHost || it.isApk }

        // ---- Topic flags (context only, never a verdict on their own) ----
        val topicImmigration = any(norm, "외국인등록증", "alien registration", "arc card", "체류자격", "체류기간",
            "비자", "visa", "immigration", "출입국", "hikorea", "하이코리아")
        val topicGov = any(norm, "검찰", "경찰", "prosecutor", "prosecution", "수사관", "금융감독원", "금감원",
            "fss", "court", "법원", "대검", "중앙지검", "police", "국세청", "nts", "세무서")
        val topicJob = any(norm, "알바", "아르바이트", "job", "employment", "채용", "구인", "part time", "part-time",
            "통장 대여", "체크카드 대여", "계좌 대여", "수거책", "전달책", "cash courier", "고수익", "일당", "rent account")
        val topicDelivery = any(norm, "택배", "배송", "delivery", "parcel", "우체국", "cj대한통운", "cj logistics",
            "customs", "통관", "관세", "세관", "shipping", "tracking", "운송장", "redelivery")
        val topicBanking = any(norm, "은행", "bank", "계좌", "account", "통장", "출금", "잔액", "카드", "card",
            "금융", "대출", "loan", "신용", "credit")
        val topicTuition = any(norm, "등록금", "tuition", "university", "대학", "scholarship", "장학금", "enrollment", "학籍", "campus")
        val topicHousing = any(norm, "임대", "rental", "lease", "housing", "보증금", "월세", "전세", "숙소", "deposit for", "room for rent")
        val topicInvestment = any(norm, "investment", "invest", "crypto", "cryptocurrency", "bitcoin", "비트코인", "코인",
            "투자", "재테크", "trading", "etf", "guaranteed return")
        val topicRomance = any(norm, "romance", "dating", "연애", "데이트", "girlfriend", "boyfriend", "lonely", "stranger")
        val topicMessenger = any(norm, "gift card", "giftcard", "기프트카드", "기프트 카드",
            "broken screen", "screen cracked", "액정", "폰 액정", "핀번호", "핀 번호", "pin number", "엄마 나", "아빠 나", "mom my",
            "dad my", "phone is broken", "i broke my phone")
        val topicVoucher = any(norm, "voucher", "gift voucher", "coupon", "쿠폰", "상품권", "gift card",
            "giftcard", "기프트카드", "기프트 카드", "무료 증정", "이벤트 당첨", "경품", "무료 쿠폰", "claim your",
            "claim voucher", "reward", "당첨", "giveaway", "2000won", "free gift")
        val topicBrand = any(norm, "coupang", "쿠팡", "copung", "copunggo", "naver", "네이버", "kakao",
            "카카오", "baemin", "배민", "gmarket", "11st", "amazon", "apple")

        // ---- Risk-bearing signals ----
        val threat = any(norm, "강제출국", "출국명령", "체포", "구속영장", "체포영장", "정지", "말소", "취소", "무효",
            "동결", "압류", "범죄", "자금세탁", "대포통장", "형사", "deport", "deportation", "deported", "arrest",
            "arrest warrant", "suspended", "temporarily suspended", "account suspended", "revoked", "cancelled", "canceled", "invalid", "laundering", "frozen",
            "seize", "criminal investigation", "prosecut", "suspicious activity", "unusual activity", "unauthorized access",
            "security alert", "locked", "account locked", "blocked", "restricted", "계좌정지", "이용제한", "거래정지", "이상거래", "부정사용", "보안경고")
        val moneyRequest = requestForMoney(norm)
        val credentialRequest = requestForCredentials(norm)
        val accountRental = any(norm, "통장 대여", "통장 임대", "체크카드 대여", "계좌 대여", "계좌 양도", "명의 대여",
            "rent account", "rent bank card", "rent your", "card rental", "현금 수거", "수거책", "전달책", "cash courier")
        val tooGood = any(norm, "고수익", "고액", "당일 지급", "쉬운 돈", "보장", "위험 없음", "high pay", "high paying",
            "easy money", "guaranteed", "no experience", "no visa", "daily pay", "daily income", "risk-free",
            "guaranteed return", "double your", "백만", "100만", "50만", "million won", "gift voucher",
            "free voucher", "claim your", "claim 2000won", "voucher", "coupon", "쿠폰", "상품권", "무료 쿠폰",
            "무료 증정", "이벤트 당첨", "giveaway", "free prize", "free gift")
        val secrecy = any(norm, "비밀", "알리지 마", "발설", "전화 끊지 마", "끊지 마", "아무에게도", "do not tell",
            "don't tell", "keep this secret", "do not hang up", "don't hang up", "confidential", "between us")
        val urgency = any(norm, "즉시", "긴급", "2시간 이내", "당일", "서둘러", "빨리", "마감", "urgent", "immediately",
            "within 2 hours", "asap", "right now", "hurry", "limited time", "today by", "24 hours", "17시까지")
        val clickCta = any(norm, "click to", "click here", "check here", "tap link", "클릭", "눌러", "접속하여",
            "link below", "링크 확인", "by clicking", "clicking:", "click:", "go here", "visit", "here:",
            "tap here", "claim your", "claim at", "check at", "claim here", "바로가기", "접속", "확인하기", "수령하기")
        val impersonation = any(norm, "출입국관리사무소", "출입국", "법무부", "검찰", "검찰청", "지검", "중앙지검",
            "대검찰청", "수사관", "경찰", "금융감독원", "금감원", "정부", "은행",
            "대학교", "세관", "국세청", "우체국", "immigration office", "korea immigration", "prosecutor",
            "prosecution office", "district prosecutor", "police", "government", "ministry of justice",
            "financial supervisory", "customs", "tax office", "national police agency", "bank", "banking", "coupang", "쿠팡", "copung")

        val nonOfficialWithClaim = hasAnyUrl && !hasOfficialUrl &&
            (impersonation || topicImmigration || topicGov || topicDelivery || topicBanking || topicBrand || topicVoucher || tooGood || threat || credentialRequest)

        // ---- Student Visa Context Signals ----
        val jobSolicitationMarker = any(norm, "no visa", "비자 무관", "허가 없이", "without permit", "6개월",
            "현금", "cash", "일당", "시급", "지급", "모집", "구함", "구합니다", "hiring", "recruit",
            "telegram", "텔레그램", "카톡", "whatsapp", "수거책", "대여", "rent")
        val d10SponsorTrap = any(norm, "e-7", "e7", "sponsorship", "sponsor", "스폰서", "취업비자", "비자 대행",
            "settlement", "정산 대행", "payroll", "agency fee", "취업 수수료")
        val e7TaxOrWorkerTrap = any(norm, "국세청", "연말정산", "환급", "tax refund", "hometax", "건강보험",
            "국민연금", "근로자 대출", "worker loan", "nts", "nhis")

        // ---- Classification from signal *combinations* ----
        var classification = classify(
            credentialRequest = credentialRequest,
            accountRental = accountRental,
            moneyRequest = moneyRequest,
            threat = threat,
            tooGood = tooGood,
            secrecy = secrecy,
            deceptionLink = hasSuspiciousUrl || nonOfficialWithClaim,
            impersonation = impersonation,
            urgency = urgency,
            topicSensitive = topicImmigration || topicGov || topicDelivery || topicBanking || topicBrand,
            hasAnyUrl = hasAnyUrl,
            voucherLure = topicVoucher
        )

        val visaEval = evaluateVisaContext(
            visaCategory = visaCategory,
            enabled = visaContextBoostEnabled,
            classification = classification,
            topicImmigration = topicImmigration,
            topicGov = topicGov,
            topicJob = topicJob,
            topicBanking = topicBanking,
            topicTuition = topicTuition,
            topicHousing = topicHousing,
            jobSolicitationMarker = jobSolicitationMarker,
            d10SponsorTrap = d10SponsorTrap,
            e7TaxOrWorkerTrap = e7TaxOrWorkerTrap,
            accountRental = accountRental,
            moneyRequest = moneyRequest,
            credentialRequest = credentialRequest,
            threat = threat,
            tooGood = tooGood,
            deceptionLink = hasSuspiciousUrl || nonOfficialWithClaim,
            hasAnyUrl = hasAnyUrl
        )

        if (visaEval.forceScam) {
            classification = MessageClassification.SCAM
        } else if (visaEval.forceSuspicious && classification == MessageClassification.LEGITIMATE) {
            classification = MessageClassification.SUSPICIOUS
        }

        // ---- Score (severity signal, not a probability) ----
        var score = 0
        if (credentialRequest) score += 50
        if (accountRental) score += 50
        if (threat) score += 40
        if (moneyRequest) score += 30
        if (nonOfficialWithClaim) score += 30
        if (tooGood) score += 25
        if (secrecy) score += 25
        if (hasSuspiciousUrl) score += 25
        if (impersonation) score += 10
        if (urgency) score += 8
        if (clickCta) score += 8
        score += visaEval.assessment.scoreBoost
        score = score.coerceIn(0, 100)

        val risk = riskFor(score, classification)
        val category = pickCategory(
            classification = classification,
            accountRental = accountRental,
            topicJob = topicJob,
            topicImmigration = topicImmigration,
            topicGov = topicGov,
            topicDelivery = topicDelivery,
            credentialRequest = credentialRequest,
            topicTuition = topicTuition,
            topicHousing = topicHousing,
            topicInvestment = topicInvestment,
            topicRomance = topicRomance,
            topicMessenger = topicMessenger,
            topicBanking = topicBanking,
            topicVoucher = topicVoucher,
            topicBrand = topicBrand
        )

        // ---- Evidence (only real signals, each with a bilingual explanation) ----
        val indicators = buildIndicators(
            credentialRequest, accountRental, threat, moneyRequest, tooGood, secrecy,
            nonOfficialWithClaim, hasSuspiciousUrl, impersonation, urgency, clickCta, hasAnyUrl,
            visaEval.extraIndicator
        )

        val reasonsEn = mutableListOf<String>()
        val reasonsKo = mutableListOf<String>()
        if (indicators.isEmpty()) {
            reasonsEn.add("No scam request, threat, credential ask, or deceptive link was found — only ordinary content.")
            reasonsKo.add("사기 요청, 협박, 인증정보 요구, 기만 링크 없이 일반적인 내용만 있습니다.")
        } else {
            for (ind in indicators) {
                reasonsEn.add("${ind.titleEn}: ${ind.explanationEn}")
                reasonsKo.add("${ind.titleKo}: ${ind.explanationKo}")
            }
        }

        val intent = describeIntent(credentialRequest, accountRental, moneyRequest, threat, tooGood, hasAnyUrl, classification)
        val action = describeAction(credentialRequest, accountRental, moneyRequest, clickCta, hasAnyUrl, threat, classification)

        val claimsOfficial = impersonation || topicImmigration || topicGov || topicDelivery || topicBanking || topicTuition
        val hasRelevantTopic = claimsOfficial || topicJob || accountRental || topicHousing || topicInvestment || topicVoucher || topicBrand
        val verification = if (hasAnyUrl || hasRelevantTopic || classification != MessageClassification.LEGITIMATE) {
            OfficialSourceVerifier.verify(
                message = trimmed,
                claimsOfficial = claimsOfficial,
                category = category,
                hasRelevantContext = hasRelevantTopic || classification != MessageClassification.LEGITIMATE,
                liveCheckAvailable = liveCheckAvailable
            )
        } else null

        return baseResult(
            message = message,
            classification = classification,
            risk = risk,
            score = score,
            category = category,
            indicators = indicators,
            intentEn = intent.first,
            intentKo = intent.second,
            actionEn = action.first,
            actionKo = action.second,
            reasonsEn = reasonsEn,
            reasonsKo = reasonsKo,
            adviceEn = adviceFor(category, classification, true),
            adviceKo = adviceFor(category, classification, false),
            verification = verification,
            visaContext = visaEval.assessment
        )
    }

    /**
     * Returns true when the deterministic on-device engine is uncertain, borderline, or sees
     * unverified links / weak signals where Gemini or OpenAI cloud analysis adds clarity.
     */
    fun needsCloudBackup(result: AnalysisResult, message: String): Boolean {
        val trimmed = message.trim()
        if (trimmed.isBlank() || !AiScamAnalysisService.hasEmbeddedCloudKeys()) return false

        if (result.classification == MessageClassification.UNCERTAIN ||
            result.classification == MessageClassification.SUSPICIOUS
        ) {
            return true
        }

        if (result.classification == MessageClassification.LEGITIMATE && result.riskScore >= 10) {
            return true
        }

        val hasUnrecognizedUrl = OfficialSourceVerifier.extractUrls(trimmed).any {
            !it.isOfficialGoKr && !it.isKnownOfficial && !it.isKnownBank &&
                !it.isKnownUniversity && !it.isKnownCourier
        }
        return result.classification == MessageClassification.LEGITIMATE && hasUnrecognizedUrl
    }

    /**
     * Runs on-device contextual analysis first and automatically invokes Gemini / OpenAI
     * cloud fallback (via [AiScamAnalysisService]) when on-device analysis needs backup.
     * Must be invoked from an IO / background thread.
     */
    fun analyzeWithCloudFallback(
        message: String,
        visaCategory: StudentVisaCategory = StudentVisaCategory.D2_UNIVERSITY,
        visaContextBoostEnabled: Boolean = true,
        forceCloud: Boolean = false
    ): AnalysisResult {
        val onDevice = analyze(message, visaCategory, visaContextBoostEnabled)
        if (!forceCloud && !needsCloudBackup(onDevice, message)) {
            return onDevice
        }

        val cloudResult = AiScamAnalysisService.analyzeWithCloudFallback(
            message = message,
            visaCategory = visaCategory,
            visaBoostEnabled = visaContextBoostEnabled
        )
        if (cloudResult != null) {
            return cloudResult.copy(
                visaContext = cloudResult.visaContext ?: onDevice.visaContext,
                officialVerification = cloudResult.officialVerification ?: onDevice.officialVerification
            )
        }

        return if (forceCloud) {
            AiScamAnalysisService.analyzeOnDeviceAi(message, visaCategory, visaContextBoostEnabled)
        } else {
            onDevice
        }
    }

    // ------------------------------------------------------------------ helpers

    private fun classify(
        credentialRequest: Boolean,
        accountRental: Boolean,
        moneyRequest: Boolean,
        threat: Boolean,
        tooGood: Boolean,
        secrecy: Boolean,
        deceptionLink: Boolean,
        impersonation: Boolean,
        urgency: Boolean,
        topicSensitive: Boolean,
        hasAnyUrl: Boolean,
        voucherLure: Boolean = false
    ): MessageClassification {
        // 1. Asking for OTP / password / ID photo / card PIN / identity verification is a hallmark of phishing.
        if (credentialRequest) return MessageClassification.SCAM
        // 2. Renting/buying a bank account or acting as a cash courier is always a crime.
        if (accountRental) return MessageClassification.SCAM
        // 3. A money demand combined with pressure (link, threat, impersonation, urgency, secrecy).
        if (moneyRequest && (deceptionLink || threat || impersonation || urgency || secrecy)) return MessageClassification.SCAM
        // 4. Threats combined with authority, demand, urgency, or an unverified link.
        if (threat && (impersonation || moneyRequest || urgency || deceptionLink || hasAnyUrl)) return MessageClassification.SCAM
        // 5. Deceptive link tied to a sensitive/official topic, brand, or voucher lure.
        if (deceptionLink && (topicSensitive || impersonation || tooGood || voucherLure || threat)) return MessageClassification.SCAM
        // 6. Too-good-to-be-true offer tied to money, an external link, or voucher.
        if (tooGood && (moneyRequest || deceptionLink || accountRental || hasAnyUrl || voucherLure)) return MessageClassification.SCAM
        // 7. A single weak signal — not enough for a confident scam verdict.
        if (moneyRequest || threat || tooGood || secrecy) return MessageClassification.SUSPICIOUS
        // 8. A bare link with no context — cannot decide.
        if (hasAnyUrl && deceptionLink) return MessageClassification.UNCERTAIN
        // 9. Otherwise nothing risk-bearing was found.
        return MessageClassification.LEGITIMATE
    }

    private fun riskFor(score: Int, classification: MessageClassification): ScamRiskLevel = when {
        classification == MessageClassification.LEGITIMATE -> ScamRiskLevel.LOW
        score >= 80 -> ScamRiskLevel.CRITICAL
        score >= 50 -> ScamRiskLevel.HIGH
        score >= 25 -> ScamRiskLevel.MEDIUM
        else -> ScamRiskLevel.LOW
    }

    private fun pickCategory(
        classification: MessageClassification,
        accountRental: Boolean,
        topicJob: Boolean,
        topicImmigration: Boolean,
        topicGov: Boolean,
        topicDelivery: Boolean,
        credentialRequest: Boolean,
        topicTuition: Boolean,
        topicHousing: Boolean,
        topicInvestment: Boolean,
        topicRomance: Boolean,
        topicMessenger: Boolean,
        topicBanking: Boolean,
        topicVoucher: Boolean = false,
        topicBrand: Boolean = false
    ): ScamCategory {
        if (classification == MessageClassification.LEGITIMATE) return ScamCategory.NONE
        return when {
            accountRental || topicJob -> ScamCategory.JOB_EMPLOYMENT
            topicImmigration -> ScamCategory.IMMIGRATION_VISA
            topicGov -> ScamCategory.GOVERNMENT_IMPERSONATION
            topicDelivery -> ScamCategory.DELIVERY_PARCEL
            topicMessenger -> ScamCategory.MESSENGER_PHISHING
            topicBanking -> ScamCategory.BANKING_FINANCIAL
            credentialRequest -> ScamCategory.PHISHING_CREDENTIAL
            topicVoucher || topicBrand -> ScamCategory.PHISHING_CREDENTIAL
            topicInvestment -> ScamCategory.INVESTMENT_CRYPTO
            topicRomance -> ScamCategory.ROMANCE_SOCIAL_ENGINEERING
            topicHousing -> ScamCategory.HOUSING_RENTAL
            topicTuition -> ScamCategory.UNIVERSITY_TUITION
            else -> ScamCategory.OTHER_SUSPICIOUS
        }
    }

    private fun buildIndicators(
        credentialRequest: Boolean,
        accountRental: Boolean,
        threat: Boolean,
        moneyRequest: Boolean,
        tooGood: Boolean,
        secrecy: Boolean,
        nonOfficialWithClaim: Boolean,
        hasSuspiciousUrl: Boolean,
        impersonation: Boolean,
        urgency: Boolean,
        clickCta: Boolean,
        hasAnyUrl: Boolean,
        visaIndicator: ScamIndicator? = null
    ): List<ScamIndicator> {
        val list = mutableListOf<ScamIndicator>()
        if (visaIndicator != null) list.add(visaIndicator)
        if (credentialRequest) list.add(ind("SIG_CREDENTIAL", 50, ScamCategory.PHISHING_CREDENTIAL,
            "Credential / code request", "인증번호·비밀번호 요구",
            "Asks you to reveal a verification code, password, PIN, or a photo of your ID/card.",
            "인증번호, 비밀번호, PIN 또는 신분증·카드 사진을 요구합니다."))
        if (accountRental) list.add(ind("SIG_ACCOUNT_RENTAL", 50, ScamCategory.JOB_EMPLOYMENT,
            "Bank account / card rental offer", "통장·체크카드 대여 유혹",
            "Offers money to use your bank account, card, or to act as a cash courier.",
            "통장·체크카드 사용이나 현금 전달책 역할을 미끼로 돈을 제안합니다."))
        if (threat) list.add(ind("SIG_THREAT", 40, ScamCategory.GOVERNMENT_IMPERSONATION,
            "Threat / intimidation", "협박·강압 표현",
            "Uses threats such as deportation, arrest, suspension, or account freeze.",
            "강제출국, 체포, 정지, 계좌 동결 등 협박성 표현을 사용합니다."))
        if (moneyRequest) list.add(ind("SIG_MONEY", 30, ScamCategory.BANKING_FINANCIAL,
            "Money / payment demand", "송금·결제 요구",
            "Asks you to pay, transfer, or deposit money.",
            "돈을 지불, 송금, 예치하도록 요구합니다."))
        if (nonOfficialWithClaim) list.add(ind("SIG_FAKE_DOMAIN", 30, ScamCategory.PHISHING_CREDENTIAL,
            "Official claim, non-official link", "공공기관 사칭·비공식 링크",
            "Claims an official body but links to a non-official domain (not .go.kr).",
            "공식 기관을 내세우지만 공식 도메인(.go.kr)이 아닌 링크를 제공합니다."))
        if (tooGood) list.add(ind("SIG_TOO_GOOD", 25, ScamCategory.JOB_EMPLOYMENT,
            "Unrealistic offer", "비현실적 고수익 제안",
            "Promises guaranteed or unusually high returns/pay.",
            "보장된 수익이나 비현실적으로 높은 보수를 약속합니다."))
        if (secrecy) list.add(ind("SIG_SECRECY", 25, ScamCategory.OTHER_SUSPICIOUS,
            "Secrecy / isolation pressure", "비밀 유지·고립 압박",
            "Tells you not to tell anyone or not to hang up.",
            "아무에게도 알리지 말거나 전화를 끊지 말라고 합니다."))
        if (hasSuspiciousUrl) list.add(ind("SIG_SHORT_LINK", 25, ScamCategory.PHISHING_CREDENTIAL,
            "Obfuscated / app-download link", "단축·앱 다운로드 링크",
            "Contains a shortened, IP-based, or .apk download link.",
            "단축 URL, IP 주소 또는 .apk 다운로드 링크가 포함되어 있습니다."))
        if (impersonation) list.add(ind("SIG_IMPERSONATION", 10, ScamCategory.GOVERNMENT_IMPERSONATION,
            "Authority impersonation", "공공기관·기관 사칭",
            "Claims to be an official body, bank, university, or courier.",
            "공식 기관, 은행, 대학, 택배 등을 사칭합니다."))
        if (urgency) list.add(ind("SIG_URGENCY", 8, ScamCategory.OTHER_SUSPICIOUS,
            "Artificial urgency", "인위적 긴급성",
            "Pressures you to act immediately within a short deadline.",
            "짧은 마감 시한으로 즉시 행동을 압박합니다."))
        if (clickCta) list.add(ind("SIG_CLICK", 8, ScamCategory.PHISHING_CREDENTIAL,
            "Click-to-verify hook", "클릭 유도 문구",
            "Uses 'click to check / tap here' style prompts.",
            "'클릭하여 확인' 등 링크 접속을 유도하는 문구입니다."))
        return list
    }

    private fun ind(
        id: String, weight: Int, category: ScamCategory,
        titleEn: String, titleKo: String, expEn: String, expKo: String
    ) = ScamIndicator(id, titleEn, titleKo, expEn, expKo, weight, category)

    private fun describeIntent(
        credential: Boolean, rental: Boolean, money: Boolean, threat: Boolean,
        tooGood: Boolean, hasUrl: Boolean, classification: MessageClassification
    ): Pair<String, String> {
        val en: String
        val ko: String
        when {
            credential -> { en = "Tries to obtain your verification code, password, or ID."; ko = "인증번호, 비밀번호 또는 신분증을 알아내려 합니다." }
            rental -> { en = "Tries to recruit you to lend your bank account or move cash."; ko = "통장 대여나 현금 전달에 당신을 끌어들이려 합니다." }
            money -> { en = "Tries to make you pay or transfer money."; ko = "돈을 지불하거나 송금하게 하려 합니다." }
            threat -> { en = "Tries to frighten you with legal or immigration action."; ko = "법적·출입국 조치로 겁주려 합니다." }
            tooGood -> { en = "Tries to lure you with an unrealistic reward."; ko = "비현실적인 보상으로 유혹하려 합니다." }
            hasUrl && classification == MessageClassification.UNCERTAIN -> { en = "Purpose unclear; contains only a link."; ko = "목적 불명; 링크만 포함되어 있습니다." }
            else -> { en = "Informational message with no harmful request."; ko = "피해를 유발하는 요청이 없는 정보성 메시지입니다." }
        }
        return en to ko
    }

    private fun describeAction(
        credential: Boolean, rental: Boolean, money: Boolean, click: Boolean,
        hasUrl: Boolean, threat: Boolean, classification: MessageClassification
    ): Pair<String, String> {
        val en: String
        val ko: String
        when {
            credential -> { en = "Send a code / PIN / ID photo."; ko = "코드·PIN·신분증 사진을 보내도록 요구." }
            rental -> { en = "Hand over your bank card / account or deliver cash."; ko = "체크카드·계좌를 넘기거나 현금을 전달하도록 요구." }
            money -> { en = "Pay money via a link or transfer."; ko = "링크나 송금으로 돈을 지불하도록 요구." }
            click || hasUrl -> { en = "Click a link / install an app."; ko = "링크 클릭 또는 앱 설치를 유도." }
            threat -> { en = "Comply to avoid a penalty."; ko = "불이익을 피하려면 따르라고 압박." }
            classification == MessageClassification.LEGITIMATE -> { en = "No action requested."; ko = "요청된 조치 없음." }
            else -> { en = "No clear action requested."; ko = "명확한 요청 조치 없음." }
        }
        return en to ko
    }

    private fun requestForMoney(norm: String): Boolean {
        val requestVerb = any(norm, "pay", "have to pay", "must pay", "transfer", "send money", "wire transfer",
            "deposit", "송금", "입금", "결제", "납부", "이체", "보내", "결제해", "송금해", "입금해", "납부해")
        val moneyContext = any(norm, "won", "krw", "원", "$", "usd", "money", "cash", "fee", "요금", "수수료",
            "범칙금", "과태료", "보증금", "선입금", "금액", "redelivery", "customs", "processing", "안전계좌", "예금", "전액")
        // A past-tense notification ("출금 완료", "withdrawal complete") is not a request.
        val isPastNotification = any(norm, "출금 완료", "withdrawal complete", "received successfully", "입금 완료", "결제 완료")
        return requestVerb && moneyContext && !isPastNotification
    }

    private fun requestForCredentials(norm: String): Boolean {
        return any(norm, "verification code", "6-digit", "6 digit", "6자리", "one-time password", "otp",
            "password", "비밀번호", "pin number", "핀번호", "핀 번호", "보안카드", "security code", "cvc", "cvv",
            "card number", "카드번호", "인증번호", "인증 번호", "send me the code", "forward the code",
            "photo of your id", "picture of your id", "id card photo", "사진 찍어", "사진 보내", "신분증 사진",
            "verify your identity", "verify identity", "identity verification", "verify your account",
            "confirm your identity", "confirm identity", "authenticate your account", "본인인증", "계좌 인증",
            "본인 확인", "신원 확인", "인증하기", "본인확인", "verify immediately")
    }

    private fun adviceFor(category: ScamCategory, classification: MessageClassification, en: Boolean): List<String> {
        if (classification == MessageClassification.LEGITIMATE) {
            return if (en) listOf(
                "This looks like a normal message — no action required.",
                "Stay cautious: never share passwords or OTP codes even if a message looks routine."
            ) else listOf(
                "정상적인 메시지로 보입니다 — 조치가 필요하지 않습니다.",
                "평소에도 비밀번호나 OTP 인증번호는 절대 공유하지 마세요."
            )
        }
        if (classification == MessageClassification.UNCERTAIN) {
            return if (en) listOf(
                "Not enough context to decide. Do not click the link; verify the sender another way.",
                "If a request for money or codes appears, treat it as a scam."
            ) else listOf(
                "판단할 문맥이 부족합니다. 링크를 클릭하지 말고 다른 경로로 발신자를 확인하세요.",
                "돈이나 인증번호를 요구하면 사기로 간주하세요."
            )
        }
        val base = when (category) {
            ScamCategory.IMMIGRATION_VISA -> if (en)
                listOf("Korean Immigration never asks for money or ARC delivery via text/link.",
                    "Verify your status only via 1345 or the official Hi Korea site.")
            else listOf("출입국은 문자·링크로 돈이나 외국인등록증 배송을 요구하지 않습니다.",
                "본인 체류 상태는 1345 또는 하이코리아 공식 사이트에서만 확인하세요.")

            ScamCategory.GOVERNMENT_IMPERSONATION -> if (en)
                listOf("Police/prosecutors never demand transfers to a 'safe account'.",
                    "Hang up and call 112 or 1301 to verify.")
            else listOf("경찰·검찰은 '안전계좌'로 송금을 요구하지 않습니다.",
                "전화를 끊고 112 또는 1301로 확인하세요.")

            ScamCategory.JOB_EMPLOYMENT -> if (en)
                listOf("Renting your account/card or moving cash makes you a criminal accomplice.",
                    "Reject any job that involves your bank account or handling others' money.")
            else listOf("통장·카드 대여나 현금 전달은 범죄 공범이 됩니다.",
                "계좌나 타인의 돈을 다루는 일자리는 거절하세요.")

            ScamCategory.DELIVERY_PARCEL -> if (en)
                listOf("Couriers never ask you to install an APK or pay via a text link.",
                    "Track the parcel on the official courier app/site instead.")
            else listOf("택배사는 APK 설치나 문자 링크 결제를 요구하지 않습니다.",
                "공식 택배 앱/사이트에서 운송장을 조회하세요.")

            ScamCategory.PHISHING_CREDENTIAL -> if (en)
                listOf("Never share OTPs, passwords, PINs, or ID photos.",
                    "A real institution will never ask for these in a chat.")
            else listOf("OTP, 비밀번호, PIN, 신분증 사진을 절대 공유하지 마세요.",
                "진짜 기관은 채팅으로 이를 요구하지 않습니다.")

            ScamCategory.UNIVERSITY_TUITION -> if (en)
                listOf("Confirm tuition requests through the university's official portal.",
                    "Never pay to a personal account.")
            else listOf("등록금 요청은 대학 공식 포털에서 확인하세요.",
                "개인 계좌로 결제하지 마세요.")

            ScamCategory.HOUSING_RENTAL -> if (en)
                listOf("Never send a deposit before viewing the property and verifying the owner.",
                    "Use a written contract and official platform.")
            else listOf("매물 확인·소유자 신원 확인 전에는 보증금을 보내지 마세요.",
                "공식 플랫폼과 계약서를 이용하세요.")

            ScamCategory.INVESTMENT_CRYPTO -> if (en)
                listOf("Guaranteed returns are always a scam.",
                    "Never deposit crypto to an unknown platform or person.")
            else listOf("확정 수익은 항상 사기입니다.",
                "알 수 없는 플랫폼이나 개인에게 코인을 예치하지 마세요.")

            ScamCategory.ROMANCE_SOCIAL_ENGINEERING -> if (en)
                listOf("Never send money to someone you have not met in person.",
                    "Video-call to confirm identity before any transfer.")
            else listOf("직접 만나지 않은 사람에게 돈을 보내지 마세요.",
                "송금 전 영상통화로 신원을 확인하세요.")

            ScamCategory.BANKING_FINANCIAL -> if (en)
                listOf("Contact your bank via its official app or number.",
                    "Never share card numbers or authorize unknown transfers.")
            else listOf("은행 공식 앱이나 번호로 문의하세요.",
                "카드번호를 공유하거나 알 수 없는 이체를 승인하지 마세요.")

            else -> if (en)
                listOf("Do not click unverified links or send money.",
                    "Verify with the official source or call 112.")
            else listOf("출처 불분명한 링크를 클릭하거나 송금하지 마세요.",
                "공식 출처를 확인하거나 112에 문의하세요.")
        }
        return base
    }

    private fun contactsFor(category: ScamCategory): List<EmergencyContact> = when (category) {
        ScamCategory.IMMIGRATION_VISA -> listOf(EmergencyContact.IMMIGRATION, EmergencyContact.POLICE)
    ScamCategory.GOVERNMENT_IMPERSONATION -> listOf(EmergencyContact.POLICE, EmergencyContact.PROSECUTION, EmergencyContact.FINANCIAL_SUPERVISORY_SERVICE)
    ScamCategory.JOB_EMPLOYMENT, ScamCategory.ILLEGAL_PART_TIME_JOB -> listOf(EmergencyContact.POLICE, EmergencyContact.FINANCIAL_SUPERVISORY_SERVICE)
    ScamCategory.DELIVERY_PARCEL, ScamCategory.DELIVERY_CUSTOMS_SMISHING -> listOf(EmergencyContact.KISA_CYBER, EmergencyContact.POLICE)
    ScamCategory.PHISHING_CREDENTIAL, ScamCategory.MESSENGER_PHISHING -> listOf(EmergencyContact.POLICE, EmergencyContact.FINANCIAL_SUPERVISORY_SERVICE)
    ScamCategory.FINANCIAL_LOAN, ScamCategory.BANKING_FINANCIAL -> listOf(EmergencyContact.FINANCIAL_SUPERVISORY_SERVICE, EmergencyContact.POLICE)
    else -> listOf(EmergencyContact.POLICE)
}

    private data class VisaEvalInternal(
        val assessment: VisaContextAssessment,
        val extraIndicator: ScamIndicator? = null,
        val forceScam: Boolean = false,
        val forceSuspicious: Boolean = false
    )

    private fun evaluateVisaContext(
        visaCategory: StudentVisaCategory,
        enabled: Boolean,
        classification: MessageClassification,
        topicImmigration: Boolean,
        topicGov: Boolean,
        topicJob: Boolean,
        topicBanking: Boolean,
        topicTuition: Boolean,
        topicHousing: Boolean,
        jobSolicitationMarker: Boolean,
        d10SponsorTrap: Boolean,
        e7TaxOrWorkerTrap: Boolean,
        accountRental: Boolean,
        moneyRequest: Boolean,
        credentialRequest: Boolean,
        threat: Boolean,
        tooGood: Boolean,
        deceptionLink: Boolean,
        hasAnyUrl: Boolean
    ): VisaEvalInternal {
        if (!enabled || visaCategory == StudentVisaCategory.GENERAL_RESIDENT) {
            return VisaEvalInternal(
                assessment = VisaContextAssessment(
                    visaCategory = visaCategory,
                    visaRiskElevated = false,
                    scoreBoost = 0,
                    alertTitleEn = "${visaCategory.code} Context Active",
                    alertTitleKo = "${visaCategory.code} 문맥 검사",
                    impactEn = if (classification == MessageClassification.LEGITIMATE) {
                        "No visa-targeted threat detected for ${visaCategory.titleEn}."
                    } else {
                        "Standard risk assessment applied (${visaCategory.workRuleSummaryEn})."
                    },
                    impactKo = if (classification == MessageClassification.LEGITIMATE) {
                        "${visaCategory.titleKo} 기준 비자 표적 위험이 감지되지 않았습니다."
                    } else {
                        "표준 사기 탐지 기준이 적용되었습니다 (${visaCategory.workRuleSummaryKo})."
                    }
                )
            )
        }

        val hasRiskSignal = credentialRequest || accountRental || moneyRequest || threat || tooGood || deceptionLink

        return when (visaCategory) {
            StudentVisaCategory.D4_LANGUAGE -> {
                val illegalWorkForD4 = topicJob && (jobSolicitationMarker || accountRental || tooGood || moneyRequest || hasAnyUrl)
                val studentTrap = (topicImmigration || topicTuition || topicHousing) && hasRiskSignal
                when {
                    illegalWorkForD4 -> {
                        val ind = ind(
                            "SIG_VISA_D4_WORK", 50, ScamCategory.ILLEGAL_PART_TIME_JOB,
                            "D-4 Visa Prohibited Work Trap", "D-4 어학연수 비자 불법 취업 위험",
                            "D-4 trainees are banned from part-time work for the first 6 months and require TOPIK 2+ & permit afterwards. This job offer risks visa cancellation.",
                            "D-4 비자는 입국 6개월간 취업이 전면 금지되며 이후에도 허가가 필요합니다. 이 알바 제안은 비자 취소 및 강제퇴거 위험이 있습니다."
                        )
                        VisaEvalInternal(
                            assessment = VisaContextAssessment(
                                visaCategory = visaCategory,
                                visaRiskElevated = true,
                                scoreBoost = 50,
                                alertTitleEn = "🚨 D-4 Visa Violation & Scam Alert",
                                alertTitleKo = "🚨 D-4 비자 위반 및 사기 고위험",
                                impactEn = "As a D-4 Language Trainee, unauthorized part-time work or cash-in-hand gigs violate Immigration Control Act Art. 18 and frequently serve as voice-phishing mule traps.",
                                impactKo = "D-4 어학연수생은 허가 없는 아르바이트 자체가 불법이며, '비자 무관·현금 지급' 알바는 대포통장·현금수거책 범죄에 악용됩니다."
                            ),
                            extraIndicator = ind,
                            forceScam = accountRental || tooGood || moneyRequest || jobSolicitationMarker,
                            forceSuspicious = true
                        )
                    }
                    studentTrap -> {
                        val ind = ind(
                            "SIG_VISA_D4_TARGET", 15, ScamCategory.IMMIGRATION_VISA,
                            "D-4 Student Status Exploitation", "D-4 체류자격 불안 악용",
                            "Exploits D-4 trainees' visa/academy/housing status to extract money or credentials.",
                            "D-4 어학연수생의 비자·어학원·숙소 계약을 악용하여 금전 또는 개인정보를 노립니다."
                        )
                        VisaEvalInternal(
                            assessment = VisaContextAssessment(
                                visaCategory = visaCategory,
                                visaRiskElevated = true,
                                scoreBoost = 15,
                                alertTitleEn = "⚠️ D-4 Language Student Target",
                                alertTitleKo = "⚠️ D-4 어학연수생 표적 위협",
                                impactEn = "This message targets D-4 visa/academy/housing fears. Verify directly through your language institute or 1345.",
                                impactKo = "어학연수생의 체류·등록금·숙소 불안을 노린 메시지입니다. 어학원 행정실 또는 1345로 직접 확인하세요."
                            ),
                            extraIndicator = ind
                        )
                    }
                    else -> VisaEvalInternal(
                        assessment = VisaContextAssessment(
                            visaCategory = visaCategory,
                            visaRiskElevated = false,
                            scoreBoost = 0,
                            alertTitleEn = if (classification == MessageClassification.LEGITIMATE) "D-4 Visa Context Safe" else "D-4 Context Evaluated",
                            alertTitleKo = if (classification == MessageClassification.LEGITIMATE) "D-4 비자 문맥 안전" else "D-4 비자 문맥 검토 완료",
                            impactEn = if (classification == MessageClassification.LEGITIMATE) {
                                "No D-4 visa work or immigration trap detected."
                            } else {
                                "Flagged under general scam rules. Never transfer money or click unverified links as a D-4 resident."
                            },
                            impactKo = if (classification == MessageClassification.LEGITIMATE) {
                                "D-4 비자 관련 불법 취업이나 출입국 사칭 징후가 없습니다."
                            } else {
                                "일반 사기 규칙으로 탐지되었습니다. D-4 체류 중 출처 불명의 링크 클릭이나 송금을 절대 삼가세요."
                            }
                        )
                    )
                }
            }

            StudentVisaCategory.D2_UNIVERSITY -> {
                val illegalWorkForD2 = (topicJob || accountRental) && (accountRental || tooGood || jobSolicitationMarker)
                val campusOrVisaTrap = (topicImmigration || topicTuition || topicHousing || topicGov) && hasRiskSignal
                when {
                    illegalWorkForD2 -> {
                        val ind = ind(
                            "SIG_VISA_D2_WORK", 20, ScamCategory.ILLEGAL_PART_TIME_JOB,
                            "D-2 Work Permit & Mule Risk", "D-2 시간제취업 위반·대포통장 위험",
                            "D-2 students require Immigration permit (시간제취업 허가). 'No visa needed', card rental, or cash courier offers lead to deportation.",
                            "D-2 유학생은 출입국 시간제취업 허가 없이 일하거나 통장·카드를 빌려주면 형사 처벌 및 강제퇴거 대상이 됩니다."
                        )
                        VisaEvalInternal(
                            assessment = VisaContextAssessment(
                                visaCategory = visaCategory,
                                visaRiskElevated = true,
                                scoreBoost = 20,
                                alertTitleEn = "🚨 D-2 Visa & Work Permit Risk",
                                alertTitleKo = "🚨 D-2 유학생 비자·취업 위험",
                                impactEn = "Violates D-2 Part-Time Work Permit rules (시간제취업 허가). Even claiming ignorance does not stop deportation under Korean law.",
                                impactKo = "D-2 시간제취업 허가 규정을 위반하며, 몰랐다고 해도 출입국관리법상 강제퇴거 처분을 받게 됩니다."
                            ),
                            extraIndicator = ind,
                            forceScam = accountRental || tooGood || moneyRequest
                        )
                    }
                    campusOrVisaTrap -> {
                        val ind = ind(
                            "SIG_VISA_D2_CAMPUS", 15, ScamCategory.IMMIGRATION_VISA,
                            "D-2 Academic / ARC Exploitation", "D-2 유학생 체류·등록금 악용",
                            "Targets D-2 students using fake ARC, tuition, scholarship, or housing deposit claims.",
                            "D-2 유학생의 외국인등록증(ARC), 등록금, 장학금, 보증금 문제를 사칭한 위협입니다."
                        )
                        VisaEvalInternal(
                            assessment = VisaContextAssessment(
                                visaCategory = visaCategory,
                                visaRiskElevated = true,
                                scoreBoost = 15,
                                alertTitleEn = "⚠️ D-2 Student Context Alert",
                                alertTitleKo = "⚠️ D-2 유학생 맞춤 경고",
                                impactEn = "Targets D-2 university students. Always verify tuition on your university portal (.ac.kr) and visa issues via 1345.",
                                impactKo = "D-2 정규 유학생을 노린 사칭입니다. 등록금은 대학 공식 포털(.ac.kr), 비자는 1345에서 직접 확인하세요."
                            ),
                            extraIndicator = ind
                        )
                    }
                    else -> VisaEvalInternal(
                        assessment = VisaContextAssessment(
                            visaCategory = visaCategory,
                            visaRiskElevated = false,
                            scoreBoost = 0,
                            alertTitleEn = if (classification == MessageClassification.LEGITIMATE) "D-2 Visa Context Safe" else "D-2 Context Evaluated",
                            alertTitleKo = if (classification == MessageClassification.LEGITIMATE) "D-2 비자 문맥 안전" else "D-2 비자 문맥 검토 완료",
                            impactEn = if (classification == MessageClassification.LEGITIMATE) {
                                "Message aligns with normal D-2 university life."
                            } else {
                                "General scam threat detected. Protect your D-2 status by never sharing OTPs, cards, or ARC photos."
                            },
                            impactKo = if (classification == MessageClassification.LEGITIMATE) {
                                "정상적인 D-2 대학 생활 메시지로 판단됩니다."
                            } else {
                                "일반 사기 위협이 감지되었습니다. D-2 비자 보호를 위해 OTP·카드·ARC 사진을 절대 공유하지 마세요."
                            }
                        )
                    )
                }
            }

            StudentVisaCategory.D10_JOB_SEEKER -> {
                val jobOrSponsorTrap = (d10SponsorTrap || topicJob || accountRental) &&
                    (moneyRequest || tooGood || deceptionLink || hasAnyUrl || accountRental || d10SponsorTrap)
                val immigrationTrap = topicImmigration && hasRiskSignal
                when {
                    jobOrSponsorTrap -> {
                        val ind = ind(
                            "SIG_VISA_D10_JOB", 20, ScamCategory.JOB_EMPLOYMENT,
                            "D-10 Visa Sponsorship / Payroll Trap", "D-10 구직비자 취업 사칭 위험",
                            "D-10 job seekers are targeted by fake E-7 visa sponsorship fees and illegal 'remote settlement' jobs.",
                            "D-10 구직자를 상대로 E-7 비자 스폰서 비용 선입금이나 불법 정산 대행 알바를 유도하는 위험이 있습니다."
                        )
                        VisaEvalInternal(
                            assessment = VisaContextAssessment(
                                visaCategory = visaCategory,
                                visaRiskElevated = true,
                                scoreBoost = 20,
                                alertTitleEn = "🚨 D-10 Job & E-7 Sponsorship Alert",
                                alertTitleKo = "🚨 D-10 구직·E-7 비자 사칭 경고",
                                impactEn = "D-10 holders can only perform Immigration-registered internships. Upfront E-7 visa fees or money-handling gigs jeopardize future work visas.",
                                impactKo = "D-10 비자는 신고된 인턴십만 가능합니다. 선입금 요구나 자금 정산 알바는 향후 취업비자 발급을 영구 제한할 수 있습니다."
                            ),
                            extraIndicator = ind,
                            forceScam = moneyRequest || deceptionLink || accountRental || (d10SponsorTrap && hasAnyUrl)
                        )
                    }
                    immigrationTrap -> {
                        val ind = ind(
                            "SIG_VISA_D10_IMM", 15, ScamCategory.IMMIGRATION_VISA,
                            "D-10 Extension / Point Trap", "D-10 비자 연장·점수제 사칭",
                            "Exploits D-10 visa renewal anxiety with fake penalties or non-official links.",
                            "D-10 구직비자 연장 및 점수제 심사를 사칭해 범칙금이나 링크 클릭을 유도합니다."
                        )
                        VisaEvalInternal(
                            assessment = VisaContextAssessment(
                                visaCategory = visaCategory,
                                visaRiskElevated = true,
                                scoreBoost = 15,
                                alertTitleEn = "⚠️ D-10 Extension Phishing Alert",
                                alertTitleKo = "⚠️ D-10 체류 연장 피싱 주의",
                                impactEn = "Verify D-10 extensions and score notices strictly on HiKorea (hikorea.go.kr) or 1345.",
                                impactKo = "D-10 연장 및 점수 통보는 반드시 하이코리아(hikorea.go.kr) 또는 1345에서 확인하세요."
                            ),
                            extraIndicator = ind
                        )
                    }
                    else -> VisaEvalInternal(
                        assessment = VisaContextAssessment(
                            visaCategory = visaCategory,
                            visaRiskElevated = false,
                            scoreBoost = 0,
                            alertTitleEn = if (classification == MessageClassification.LEGITIMATE) "D-10 Visa Context Safe" else "D-10 Context Evaluated",
                            alertTitleKo = if (classification == MessageClassification.LEGITIMATE) "D-10 비자 문맥 안전" else "D-10 비자 문맥 검토 완료",
                            impactEn = if (classification == MessageClassification.LEGITIMATE) {
                                "No D-10 employment or visa-broker trap detected."
                            } else {
                                "Protect your D-10 transition to E-7 by rejecting unverified fees and credential links."
                            },
                            impactKo = if (classification == MessageClassification.LEGITIMATE) {
                                "D-10 구직비자 관련 취업 브로커 사기 징후가 없습니다."
                            } else {
                                "E-7 전환을 안전하게 지키기 위해 출처 불명의 수수료·인증 링크를 거부하세요."
                            }
                        )
                    )
                }
            }

            StudentVisaCategory.E7_GRADUATE_WORKER -> {
                val workerTrap = (e7TaxOrWorkerTrap || topicBanking || topicGov) && hasRiskSignal
                if (workerTrap) {
                    val ind = ind(
                        "SIG_VISA_E7_WORKER", 15, ScamCategory.BANKING_FINANCIAL,
                        "E-7 Tax / Worker Financial Target", "E-7 취업자 세금·대출 스미싱",
                        "Targets foreign professionals with fake NTS tax refunds, insurance updates, or worker loans.",
                        "E-7 취업비자 체류자를 노린 가짜 국세청 환급, 건강보험 정산, 근로자 대출 사기 위험이 있습니다."
                    )
                    VisaEvalInternal(
                        assessment = VisaContextAssessment(
                            visaCategory = visaCategory,
                            visaRiskElevated = true,
                            scoreBoost = 15,
                            alertTitleEn = "⚠️ E-7 Worker Financial & Tax Alert",
                            alertTitleKo = "⚠️ E-7 취업자 금융·세금 사칭 경고",
                            impactEn = "Check tax refunds only on Hometax (hometax.go.kr). Side-hustle account lending risks E-7 revocation.",
                            impactKo = "세금 환급은 홈택스(hometax.go.kr)에서만 확인하세요. 겸업 알바나 통장 대여 시 E-7 비자가 취소됩니다."
                        ),
                        extraIndicator = ind
                    )
                } else {
                    VisaEvalInternal(
                        assessment = VisaContextAssessment(
                            visaCategory = visaCategory,
                            visaRiskElevated = false,
                            scoreBoost = 0,
                            alertTitleEn = if (classification == MessageClassification.LEGITIMATE) "E-7 Visa Context Safe" else "E-7 Context Evaluated",
                            alertTitleKo = if (classification == MessageClassification.LEGITIMATE) "E-7 비자 문맥 안전" else "E-7 비자 문맥 검토 완료",
                            impactEn = if (classification == MessageClassification.LEGITIMATE) {
                                "No E-7 tax or financial impersonation detected."
                            } else {
                                "General scam risk flagged. Keep your employer-sponsored E-7 status safe."
                            },
                            impactKo = if (classification == MessageClassification.LEGITIMATE) {
                                "E-7 비자 관련 세금·금융 사칭 징후가 없습니다."
                            } else {
                                "일반 사기 위협이 감지되었습니다. 취업 비자 보호를 위해 링크·송금 요청을 무시하세요."
                            }
                        )
                    )
                }
            }

            StudentVisaCategory.GENERAL_RESIDENT -> error("Handled above")
        }
    }

    private fun baseResult(
        message: String,
        classification: MessageClassification,
        risk: ScamRiskLevel,
        score: Int,
        category: ScamCategory,
        indicators: List<ScamIndicator>,
        intentEn: String,
        intentKo: String,
        actionEn: String,
        actionKo: String,
        reasonsEn: List<String>,
        reasonsKo: List<String>,
        adviceEn: List<String>,
        adviceKo: List<String>,
        verification: OfficialVerification? = null,
        visaContext: VisaContextAssessment? = null
    ): AnalysisResult = AnalysisResult(
        rawMessage = message,
        classification = classification,
        riskLevel = risk,
        riskScore = score,
        primaryCategory = category,
        secondaryCategories = emptyList(),
        confidence = null,
        intentEn = intentEn,
        intentKo = intentKo,
        requestedActionEn = actionEn,
        requestedActionKo = actionKo,
        matchedIndicators = indicators,
        reasonsEn = reasonsEn,
        reasonsKo = reasonsKo,
        adviceEn = adviceEn,
        adviceKo = adviceKo,
        officialVerification = verification,
        visaContext = visaContext,
        emergencyContacts = if (classification == MessageClassification.LEGITIMATE) emptyList() else contactsFor(category),
        engineSource = EngineSource.OFFLINE_RULES
    )

    private fun normalize(s: String): String =
        s.lowercase(Locale.ROOT).replace("\\s+".toRegex(), " ")

    private fun any(text: String, vararg needles: String): Boolean =
        needles.any { text.contains(it.lowercase(Locale.ROOT)) }

    companion object {
        /** Convenience for callers that know they have no live connectivity. */
        fun offline(): ScamDetectionEngine = ScamDetectionEngine(liveCheckAvailable = false)
    }
}