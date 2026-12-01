package com.bridgeguard.app.domain.engine

import com.bridgeguard.app.domain.model.AnalysisResult
import com.bridgeguard.app.domain.model.EmergencyContact
import com.bridgeguard.app.domain.model.EngineSource
import com.bridgeguard.app.domain.model.MessageClassification
import com.bridgeguard.app.domain.model.ScamCategory
import com.bridgeguard.app.domain.model.ScamIndicator
import com.bridgeguard.app.domain.model.ScamRiskLevel
import com.bridgeguard.app.domain.model.StudentVisaCategory
import com.bridgeguard.app.domain.model.VerificationStatus
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.min

/**
 * BridgeGuard AI Scam Analysis Service.
 *
 * Combines:
 *  1. An on-device contextual & linguistic AI analyzer (works offline with zero network dependency).
 *  2. Multi-provider cloud AI fallback (Google Gemini + OpenAI) backed by private app-embedded keys
 *     in [EMBEDDED_API_KEYS]. Keys are kept strictly internal and never exposed in UI or logs.
 */
object AiScamAnalysisService {

    /**
     * Optional API key pool (Gemini & OpenAI).
     * Left empty in source control so no credentials are committed; the app automatically
     * uses the on-device contextual AI analyzer when no cloud keys are configured.
     */
    private val EMBEDDED_API_KEYS: Array<String> = emptyArray()

    private enum class CloudProvider { GEMINI, OPENAI }

    private val protectedBrandRoots = listOf(
        "hikorea" to "hikorea.go.kr",
        "immigration" to "immigration.go.kr",
        "hometax" to "hometax.go.kr",
        "epost" to "epost.go.kr",
        "kpost" to "epost.go.kr",
        "cjlogistics" to "cjlogistics.com",
        "coupang" to "coupang.com",
        "copung" to "coupang.com",
        "kbstar" to "kbstar.com",
        "shinhan" to "shinhan.com",
        "hanabank" to "hanabank.com",
        "wooribank" to "wooribank.com",
        "kakaobank" to "kakaobank.com",
        "work24" to "work24.go.kr",
        "worknet" to "work24.go.kr"
    )

    fun hasEmbeddedCloudKeys(): Boolean = EMBEDDED_API_KEYS.any { it.isNotBlank() }

    /**
     * Primary AI analysis entry point.
     * Tries embedded cloud AI providers (Gemini, OpenAI) and seamlessly falls back
     * to the on-device AI engine when offline or if cloud calls fail.
     */
    fun analyzeMessage(
        message: String,
        visaCategory: StudentVisaCategory = StudentVisaCategory.D2_UNIVERSITY,
        visaBoostEnabled: Boolean = true
    ): AnalysisResult {
        val trimmed = message.trim()
        if (trimmed.isBlank()) {
            return ScamDetectionEngine.offline().analyze(trimmed, visaCategory, visaBoostEnabled)
        }

        analyzeWithCloudFallback(trimmed, visaCategory, visaBoostEnabled)?.let { return it }
        return analyzeOnDeviceAi(trimmed, visaCategory, visaBoostEnabled)
    }

    /**
     * Attempts cloud analysis across all configured providers in [EMBEDDED_API_KEYS]
     * (Gemini and OpenAI). Must be invoked from a background/IO thread.
     * Returns null if network is unavailable or all providers fail.
     */
    fun analyzeWithCloudFallback(
        message: String,
        visaCategory: StudentVisaCategory = StudentVisaCategory.D2_UNIVERSITY,
        visaBoostEnabled: Boolean = true
    ): AnalysisResult? {
        val trimmed = message.trim()
        if (trimmed.isBlank()) return null

        for (rawKey in EMBEDDED_API_KEYS) {
            val key = rawKey.trim()
            if (key.isEmpty()) continue
            val cloudResult = when (providerForKey(key)) {
                CloudProvider.GEMINI -> analyzeWithGeminiKey(key, trimmed, visaCategory)
                CloudProvider.OPENAI -> analyzeWithOpenAiKey(key, trimmed, visaCategory)
                null -> null
            }
            if (cloudResult != null) {
                val baseVisaContext = ScamDetectionEngine.offline()
                    .analyze(trimmed, visaCategory, visaBoostEnabled)
                    .visaContext
                return cloudResult.copy(visaContext = baseVisaContext)
            }
        }
        return null
    }

    private fun providerForKey(key: String): CloudProvider? = when {
        key.startsWith("sk-") -> CloudProvider.OPENAI
        key.startsWith("AIza") || key.startsWith("AQ.") -> CloudProvider.GEMINI
        else -> null
    }

    /**
     * On-Device AI Contextual Analyzer (zero network / API key dependency).
     * Combines contextual rule extraction, social-engineering tactic profiling,
     * domain typosquatting forensics, and calibrated confidence scoring.
     */
    fun analyzeOnDeviceAi(
        message: String,
        visaCategory: StudentVisaCategory = StudentVisaCategory.D2_UNIVERSITY,
        visaBoostEnabled: Boolean = true
    ): AnalysisResult {
        val baseEngine = ScamDetectionEngine(liveCheckAvailable = false)
        val baseResult = baseEngine.analyze(message, visaCategory, visaBoostEnabled)
        val norm = message.lowercase(Locale.ROOT).replace("\\s+".toRegex(), " ")
        val urls = OfficialSourceVerifier.extractUrls(message)

        val spoofFindings = detectDomainSpoofing(urls)
        val extraIndicators = mutableListOf<ScamIndicator>()
        extraIndicators.addAll(baseResult.matchedIndicators)

        var aiScore = baseResult.riskScore
        val aiReasonsEn = baseResult.reasonsEn.toMutableList()
        val aiReasonsKo = baseResult.reasonsKo.toMutableList()

        if (spoofFindings.isNotEmpty()) {
            aiScore = (aiScore + 22).coerceIn(0, 100)
            spoofFindings.forEach { finding ->
                extraIndicators.add(
                    ScamIndicator(
                        id = "AI_SPOOF_DOMAIN",
                        titleEn = "AI Lookalike / Spoofed Domain",
                        titleKo = "AI 유사·사칭 도메인 탐지",
                        explanationEn = finding.first,
                        explanationKo = finding.second,
                        weight = 22,
                        category = baseResult.primaryCategory
                    )
                )
                aiReasonsEn.add("AI Domain Forensics: ${finding.first}")
                aiReasonsKo.add("AI 도메인 포렌식: ${finding.second}")
            }
        }

        val tactic = profileSocialEngineeringTactic(norm, urls, baseResult)
        if (tactic != null) {
            aiScore = (aiScore + tactic.bonusScore).coerceIn(0, 100)
            aiReasonsEn.add("AI Tactic Profile: ${tactic.en}")
            aiReasonsKo.add("AI 심리 조종 패턴: ${tactic.ko}")
        }

        val finalClassification = when {
            spoofFindings.isNotEmpty() && baseResult.classification != MessageClassification.SCAM ->
                MessageClassification.SCAM
            baseResult.classification == MessageClassification.UNCERTAIN && tactic != null && aiScore >= 45 ->
                MessageClassification.SUSPICIOUS
            else -> baseResult.classification
        }

        val finalRisk = when {
            finalClassification == MessageClassification.LEGITIMATE -> ScamRiskLevel.LOW
            aiScore >= 80 -> ScamRiskLevel.CRITICAL
            aiScore >= 50 -> ScamRiskLevel.HIGH
            aiScore >= 25 -> ScamRiskLevel.MEDIUM
            else -> ScamRiskLevel.LOW
        }

        val calibratedConfidence = calibrateConfidence(
            score = aiScore,
            signalCount = extraIndicators.size,
            classification = finalClassification,
            hasSpoof = spoofFindings.isNotEmpty()
        )

        val verification = OfficialSourceVerifier.verify(
            message = message,
            claimsOfficial = baseResult.officialVerification?.status == VerificationStatus.NON_OFFICIAL_DOMAIN ||
                baseResult.primaryCategory in listOf(
                    ScamCategory.IMMIGRATION_VISA,
                    ScamCategory.GOVERNMENT_IMPERSONATION,
                    ScamCategory.BANKING_FINANCIAL,
                    ScamCategory.DELIVERY_PARCEL,
                    ScamCategory.DELIVERY_CUSTOMS_SMISHING,
                    ScamCategory.UNIVERSITY_TUITION
                ),
            category = baseResult.primaryCategory,
            hasRelevantContext = finalClassification != MessageClassification.LEGITIMATE ||
                baseResult.officialVerification != null,
            liveCheckAvailable = false
        )

        val (intentEn, intentKo) = if (tactic != null) {
            tactic.intentEn to tactic.intentKo
        } else {
            baseResult.intentEn to baseResult.intentKo
        }

        return baseResult.copy(
            classification = finalClassification,
            riskLevel = finalRisk,
            riskScore = aiScore,
            confidence = calibratedConfidence,
            intentEn = intentEn,
            intentKo = intentKo,
            matchedIndicators = extraIndicators.distinctBy { it.id + it.titleEn },
            reasonsEn = aiReasonsEn.distinct(),
            reasonsKo = aiReasonsKo.distinct(),
            officialVerification = verification,
            engineSource = EngineSource.ON_DEVICE_AI
        )
    }

    private data class TacticProfile(
        val en: String,
        val ko: String,
        val intentEn: String,
        val intentKo: String,
        val bonusScore: Int
    )

    private fun profileSocialEngineeringTactic(
        norm: String,
        urls: List<OfficialSourceVerifier.UrlInfo>,
        baseResult: AnalysisResult
    ): TacticProfile? {
        if (baseResult.classification == MessageClassification.LEGITIMATE) return null

        val hasUrgency = norm.contains("urgent") || norm.contains("immediately") || norm.contains("within") ||
            norm.contains("긴급") || norm.contains("즉시") || norm.contains("이내") || norm.contains("17시")
        val hasThreat = norm.contains("suspend") || norm.contains("deport") || norm.contains("arrest") ||
            norm.contains("정지") || norm.contains("강제출국") || norm.contains("영장") || norm.contains("동결")
        val hasFinancialBait = norm.contains("won") || norm.contains("원") || norm.contains("voucher") ||
            norm.contains("쿠폰") || norm.contains("상품권") || norm.contains("일당") || norm.contains("고수익")
        val hasOffPlatform = norm.contains("telegram") || norm.contains("텔레그램") || norm.contains("whatsapp")
        val hasNonOfficialUrl = urls.any { !it.isOfficialGoKr && !it.isKnownOfficial && !it.isKnownBank && !it.isKnownCourier }

        return when {
            hasThreat && hasUrgency -> TacticProfile(
                en = "Coercive Panic Induction (Authority Threat + Short Deadline)",
                ko = "강압적 공포 유도 (기관 위협 + 촉박한 마감 시한)",
                intentEn = "AI detected coercive panic tactics designed to make you act or pay before verifying with an official portal.",
                intentKo = "AI가 공식 기관 확인 전에 당황하여 송금·클릭하도록 만드는 강압적 공포 유도 패턴을 탐지했습니다.",
                bonusScore = 8
            )
            hasOffPlatform && (baseResult.primaryCategory == ScamCategory.JOB_EMPLOYMENT ||
                baseResult.primaryCategory == ScamCategory.ILLEGAL_PART_TIME_JOB ||
                baseResult.primaryCategory == ScamCategory.INVESTMENT_CRYPTO) -> TacticProfile(
                en = "Off-Platform Migration (Luring victims to untraceable messengers)",
                ko = "비공식 메신저 이동 유도 (추적 회피용 텔레그램·외부 채팅)",
                intentEn = "AI identified off-platform recruitment designed to bypass official job/financial safeguards.",
                intentKo = "AI가 공식 구인·금융 보호망을 우회해 추적이 어려운 메신저로 유도하는 수법을 포착했습니다.",
                bonusScore = 10
            )
            hasFinancialBait && hasNonOfficialUrl -> TacticProfile(
                en = "Reward / Fee Bait + Unverified Redirect",
                ko = "금전·쿠폰 미끼 + 비공식 외부 링크 유도",
                intentEn = "AI detected a reward or fee hook steering you toward an unverified third-party domain.",
                intentKo = "AI가 보상·수수료 미끼를 이용해 비공식 외부 사이트로 유인하는 피싱 구조를 감지했습니다.",
                bonusScore = 8
            )
            else -> null
        }
    }

    private fun detectDomainSpoofing(urls: List<OfficialSourceVerifier.UrlInfo>): List<Pair<String, String>> {
        val findings = mutableListOf<Pair<String, String>>()
        for (url in urls) {
            if (url.isOfficialGoKr || url.isKnownOfficial || url.isKnownBank || url.isKnownUniversity || url.isKnownCourier) {
                continue
            }
            val host = url.host
            val primaryLabel = host.substringBefore('.')
            for ((keyword, realDomain) in protectedBrandRoots) {
                if (host.contains(keyword) && !host.endsWith(realDomain)) {
                    findings.add(
                        "'$host' embeds '$keyword' to mimic official '$realDomain'." to
                            "'$host' 도메인이 '$keyword' 문구를 포함해 공식 '$realDomain'을 사칭하고 있습니다."
                    )
                    break
                }
                if (primaryLabel.length >= 5 && levenshtein(primaryLabel, keyword) in 1..2) {
                    findings.add(
                        "'$host' closely resembles official '$realDomain' (typosquatting)." to
                            "'$host' 도메인이 공식 '$realDomain'과 철자가 매우 유사한 타이포스쿼팅 사칭입니다."
                    )
                    break
                }
            }
            if (url.isApk) {
                findings.add(
                    "Direct Android package (.apk) download detected at '$host' — high malware/smishing risk." to
                        "'$host'에서 안드로이드 설치 파일(.apk) 직접 다운로드를 유도합니다 — 스미싱 악성앱 고위험."
                )
            }
        }
        return findings
    }

    private fun calibrateConfidence(
        score: Int,
        signalCount: Int,
        classification: MessageClassification,
        hasSpoof: Boolean
    ): Int = when (classification) {
        MessageClassification.SCAM -> (74 + (score / 5) + (signalCount * 2) + if (hasSpoof) 4 else 0).coerceIn(78, 99)
        MessageClassification.SUSPICIOUS -> (62 + (score / 4) + signalCount * 2).coerceIn(62, 84)
        MessageClassification.UNCERTAIN -> 55
        MessageClassification.LEGITIMATE -> (86 - (score / 4)).coerceIn(75, 96)
    }

    private fun levenshtein(a: String, b: String): Int {
        val dp = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) dp[i][0] = i
        for (j in 0..b.length) dp[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[i][j] = min(min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost)
            }
        }
        return dp[a.length][b.length]
    }

    // ------------------------------------------------------------------ Cloud LLM Providers (Gemini & OpenAI)

    private fun buildAnalysisPrompt(message: String, visaCategory: StudentVisaCategory): String = """
        You are BridgeGuard AI, a cybersecurity assistant detecting scams targeting international students (${visaCategory.code}: ${visaCategory.titleEn}) in South Korea.
        Analyze the message's ACTUAL intent and context. Mentioning immigration/ARC/visa/a bank is NOT itself a scam.
        Only classify as SCAM or SUSPICIOUS when there is a deceptive request, threat, credential ask, illegal work/account-rental offer, or deceptive link.

        Message:
        $message

        Respond with RAW JSON only (no markdown), using this exact schema:
        {
          "classification": "SCAM" | "SUSPICIOUS" | "LEGITIMATE" | "UNCERTAIN",
          "riskLevel": "LOW" | "MEDIUM" | "HIGH" | "CRITICAL",
          "riskScore": <integer 0-100>,
          "primaryCategory": one of ["IMMIGRATION_VISA","JOB_EMPLOYMENT","ILLEGAL_PART_TIME_JOB","BANKING_FINANCIAL","FINANCIAL_LOAN","DELIVERY_PARCEL","DELIVERY_CUSTOMS_SMISHING","UNIVERSITY_TUITION","HOUSING_RENTAL","PHISHING_CREDENTIAL","MESSENGER_PHISHING","GOVERNMENT_IMPERSONATION","INVESTMENT_CRYPTO","ROMANCE_SOCIAL_ENGINEERING","OTHER_SUSPICIOUS","NONE"],
          "confidence": <integer 0-100>,
          "intentEn": "<one sentence>", "intentKo": "<한 문장>",
          "requestedActionEn": "<what the sender wants>", "requestedActionKo": "<발신자가 원하는 것>",
          "reasonsEn": ["<specific indicator>"], "reasonsKo": ["<구체적 지표>"],
          "adviceEn": ["<action>"], "adviceKo": ["<조치>"]
        }
    """.trimIndent()

    private fun analyzeWithGeminiKey(
        apiKey: String,
        message: String,
        visaCategory: StudentVisaCategory
    ): AnalysisResult? {
        val prompt = buildAnalysisPrompt(message, visaCategory)
        val requestJson = JSONObject().apply {
            val contentObj = JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            }
            put("contents", JSONArray().put(contentObj))
            put("generationConfig", JSONObject().put("temperature", 0.1))
        }.toString()

        val models = listOf("gemini-2.5-flash", "gemini-2.0-flash")
        for (model in models) {
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
            val responseText = postJson(
                endpoint = endpoint,
                headers = mapOf("x-goog-api-key" to apiKey),
                body = requestJson
            ) ?: continue

            val rawModelText = extractGeminiText(responseText) ?: continue
            parseCloudJsonResponse(message, rawModelText, EngineSource.GEMINI_AI)?.let { return it }
        }
        return null
    }

    private fun analyzeWithOpenAiKey(
        apiKey: String,
        message: String,
        visaCategory: StudentVisaCategory
    ): AnalysisResult? {
        val prompt = buildAnalysisPrompt(message, visaCategory)
        val requestJson = JSONObject().apply {
            put("model", "gpt-4o-mini")
            put("temperature", 0.1)
            put("response_format", JSONObject().put("type", "json_object"))
            put(
                "messages",
                JSONArray()
                    .put(
                        JSONObject()
                            .put("role", "system")
                            .put("content", "You are BridgeGuard AI. Output strictly valid JSON matching the requested schema.")
                    )
                    .put(
                        JSONObject()
                            .put("role", "user")
                            .put("content", prompt)
                    )
            )
        }.toString()

        val responseText = postJson(
            endpoint = "https://api.openai.com/v1/chat/completions",
            headers = mapOf("Authorization" to "Bearer $apiKey"),
            body = requestJson
        ) ?: return null

        val rawModelText = extractOpenAiText(responseText) ?: return null
        return parseCloudJsonResponse(message, rawModelText, EngineSource.OPENAI_AI)
    }

    private fun postJson(
        endpoint: String,
        headers: Map<String, String>,
        body: String
    ): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                for ((k, v) in headers) {
                    setRequestProperty(k, v)
                }
                connectTimeout = 8000
                readTimeout = 9000
                doOutput = true
            }
            OutputStreamWriter(conn.outputStream).use {
                it.write(body)
                it.flush()
            }
            if (conn.responseCode == 200) {
                BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Exception) {
            }
        }
    }

    private fun extractGeminiText(responseJsonStr: String): String? {
        return try {
            val root = JSONObject(responseJsonStr)
            val candidates = root.optJSONArray("candidates") ?: return null
            if (candidates.length() == 0) {
                null
            } else {
                val content = candidates.getJSONObject(0).optJSONObject("content") ?: return null
                val parts = content.optJSONArray("parts") ?: return null
                if (parts.length() == 0) null else parts.getJSONObject(0).optString("text", "").takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractOpenAiText(responseJsonStr: String): String? {
        return try {
            val root = JSONObject(responseJsonStr)
            val choices = root.optJSONArray("choices") ?: return null
            if (choices.length() == 0) {
                null
            } else {
                choices.getJSONObject(0)
                    .optJSONObject("message")
                    ?.optString("content", "")
                    ?.takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseCloudJsonResponse(
        rawMessage: String,
        rawModelText: String,
        engineSource: EngineSource
    ): AnalysisResult? {
        return try {
            val cleanJson = rawModelText.replace("```json", "").replace("```", "").trim()
            val ai = JSONObject(cleanJson)

            val classification = when (ai.optString("classification", "UNCERTAIN").uppercase()) {
                "SCAM" -> MessageClassification.SCAM
                "SUSPICIOUS" -> MessageClassification.SUSPICIOUS
                "LEGITIMATE" -> MessageClassification.LEGITIMATE
                else -> MessageClassification.UNCERTAIN
            }
            val riskLevel = when (ai.optString("riskLevel", "LOW").uppercase()) {
                "CRITICAL" -> ScamRiskLevel.CRITICAL
                "HIGH" -> ScamRiskLevel.HIGH
                "MEDIUM" -> ScamRiskLevel.MEDIUM
                else -> ScamRiskLevel.LOW
            }
            val score = ai.optInt("riskScore", 0).coerceIn(0, 100)
            val category = categoryFrom(ai.optString("primaryCategory", "NONE"))
            val confidence: Int? = if (ai.isNull("confidence")) null
            else ai.optInt("confidence", -1).let { if (it in 0..100) it else null }

            val reasonsEn = jsonArrayToList(ai.optJSONArray("reasonsEn"))
            val reasonsKo = jsonArrayToList(ai.optJSONArray("reasonsKo"))
            val adviceEn = jsonArrayToList(ai.optJSONArray("adviceEn"))
            val adviceKo = jsonArrayToList(ai.optJSONArray("adviceKo"))

            val contacts = when (category) {
                ScamCategory.IMMIGRATION_VISA -> listOf(EmergencyContact.IMMIGRATION, EmergencyContact.POLICE)
                ScamCategory.GOVERNMENT_IMPERSONATION -> listOf(EmergencyContact.POLICE, EmergencyContact.PROSECUTION)
                ScamCategory.JOB_EMPLOYMENT, ScamCategory.ILLEGAL_PART_TIME_JOB -> listOf(EmergencyContact.POLICE, EmergencyContact.FINANCIAL_SUPERVISORY_SERVICE)
                ScamCategory.DELIVERY_PARCEL, ScamCategory.DELIVERY_CUSTOMS_SMISHING -> listOf(EmergencyContact.KISA_CYBER, EmergencyContact.POLICE)
                ScamCategory.PHISHING_CREDENTIAL, ScamCategory.MESSENGER_PHISHING -> listOf(EmergencyContact.POLICE, EmergencyContact.FINANCIAL_SUPERVISORY_SERVICE)
                ScamCategory.BANKING_FINANCIAL, ScamCategory.FINANCIAL_LOAN -> listOf(EmergencyContact.FINANCIAL_SUPERVISORY_SERVICE, EmergencyContact.POLICE)
                else -> emptyList()
            }

            val claimsOfficial = category in listOf(
                ScamCategory.IMMIGRATION_VISA,
                ScamCategory.GOVERNMENT_IMPERSONATION,
                ScamCategory.DELIVERY_PARCEL,
                ScamCategory.DELIVERY_CUSTOMS_SMISHING,
                ScamCategory.BANKING_FINANCIAL,
                ScamCategory.FINANCIAL_LOAN
            )

            val verification = OfficialSourceVerifier.verify(
                message = rawMessage,
                claimsOfficial = claimsOfficial,
                category = category,
                hasRelevantContext = claimsOfficial || classification != MessageClassification.LEGITIMATE,
                liveCheckAvailable = true
            )

            AnalysisResult(
                rawMessage = rawMessage,
                classification = classification,
                riskLevel = riskLevel,
                riskScore = score,
                primaryCategory = category,
                secondaryCategories = emptyList(),
                confidence = confidence,
                intentEn = ai.optString("intentEn", "AI evaluated context and intent."),
                intentKo = ai.optString("intentKo", "AI가 메시지의 맥락과 의도를 분석했습니다."),
                requestedActionEn = ai.optString("requestedActionEn", "Action evaluated by AI."),
                requestedActionKo = ai.optString("requestedActionKo", "AI가 요구 행동을 평가했습니다."),
                matchedIndicators = emptyList(),
                reasonsEn = if (reasonsEn.isNotEmpty()) reasonsEn else listOf("AI flagged contextual threat indicators."),
                reasonsKo = if (reasonsKo.isNotEmpty()) reasonsKo else listOf("AI가 맥락적 위협 징후를 감지했습니다."),
                adviceEn = if (adviceEn.isNotEmpty()) adviceEn else listOf("Do not click links or send funds."),
                adviceKo = if (adviceKo.isNotEmpty()) adviceKo else listOf("링크 클릭이나 송금을 하지 마세요."),
                officialVerification = verification,
                emergencyContacts = contacts,
                engineSource = engineSource
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun categoryFrom(s: String): ScamCategory = when (s.uppercase()) {
        "IMMIGRATION_VISA" -> ScamCategory.IMMIGRATION_VISA
        "JOB_EMPLOYMENT" -> ScamCategory.JOB_EMPLOYMENT
        "BANKING_FINANCIAL" -> ScamCategory.BANKING_FINANCIAL
        "DELIVERY_PARCEL" -> ScamCategory.DELIVERY_PARCEL
        "UNIVERSITY_TUITION" -> ScamCategory.UNIVERSITY_TUITION
        "HOUSING_RENTAL" -> ScamCategory.HOUSING_RENTAL
        "PHISHING_CREDENTIAL" -> ScamCategory.PHISHING_CREDENTIAL
        "GOVERNMENT_IMPERSONATION" -> ScamCategory.GOVERNMENT_IMPERSONATION
        "INVESTMENT_CRYPTO" -> ScamCategory.INVESTMENT_CRYPTO
        "ROMANCE_SOCIAL_ENGINEERING" -> ScamCategory.ROMANCE_SOCIAL_ENGINEERING
        "OTHER_SUSPICIOUS" -> ScamCategory.OTHER_SUSPICIOUS
        "ILLEGAL_PART_TIME_JOB" -> ScamCategory.ILLEGAL_PART_TIME_JOB
        "DELIVERY_CUSTOMS_SMISHING" -> ScamCategory.DELIVERY_CUSTOMS_SMISHING
        "MESSENGER_PHISHING" -> ScamCategory.MESSENGER_PHISHING
        "FINANCIAL_LOAN" -> ScamCategory.FINANCIAL_LOAN
        else -> ScamCategory.NONE
    }

    private fun jsonArrayToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val item = arr.optString(i, "")
            if (item.isNotBlank()) list.add(item)
        }
        return list
    }
}
