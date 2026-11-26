package com.bridgeguard.app.domain.engine

import android.content.Context
import com.bridgeguard.app.domain.model.AnalysisResult
import com.bridgeguard.app.domain.model.EmergencyContact
import com.bridgeguard.app.domain.model.EngineSource
import com.bridgeguard.app.domain.model.MessageClassification
import com.bridgeguard.app.domain.model.OfficialVerification
import com.bridgeguard.app.domain.model.ScamCategory
import com.bridgeguard.app.domain.model.ScamRiskLevel
import com.bridgeguard.app.domain.model.VerificationStatus
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Optional cloud LLM analysis. This is ONLY ever invoked from an explicit user action
 * (the "AI" button); BridgeGuard never auto-uploads private message content.
 * On any failure (no key, no network, bad response) callers fall back to the offline engine.
 */
object AiScamAnalysisService {

    private const val PREFS_NAME = "bridgeguard_ai_prefs"
    private const val KEY_GEMINI_API_KEY = "gemini_api_key"
    private const val KEY_AI_ENABLED = "ai_enabled"

    fun getApiKey(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_GEMINI_API_KEY, "") ?: ""

    fun setApiKey(context: Context, key: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_GEMINI_API_KEY, key.trim()).apply()
    }

    fun isAiEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_AI_ENABLED, true)

    fun setAiEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_AI_ENABLED, enabled).apply()
    }

    /**
     * Sends the message to Google Gemini for contextual analysis. Returns null on any failure
     * so the caller can fall back to the deterministic offline engine.
     */
    fun analyzeWithGemini(apiKey: String, message: String): AnalysisResult? {
        if (apiKey.isBlank() || message.isBlank()) return null

        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey"

        val prompt = """
            You are BridgeGuard AI, a cybersecurity assistant detecting scams targeting international students in South Korea.
            Analyze the message's ACTUAL intent and context. Mentioning immigration/ARC/visa/a bank is NOT itself a scam.
            Only classify as a scam when there is a deceptive request, threat, credential ask, or deceptive link.

            Message:
            $message

            Respond with RAW JSON only (no markdown), using this exact schema:
            {
              "classification": "SCAM" | "SUSPICIOUS" | "LEGITIMATE" | "UNCERTAIN",
              "riskLevel": "LOW" | "MEDIUM" | "HIGH" | "CRITICAL",
              "riskScore": <integer 0-100>,
              "primaryCategory": one of ["IMMIGRATION_VISA","JOB_EMPLOYMENT","BANKING_FINANCIAL","DELIVERY_PARCEL","UNIVERSITY_TUITION","HOUSING_RENTAL","PHISHING_CREDENTIAL","GOVERNMENT_IMPERSONATION","INVESTMENT_CRYPTO","ROMANCE_SOCIAL_ENGINEERING","OTHER_SUSPICIOUS","NONE"],
              "confidence": <integer 0-100 if you are genuinely calibrated, otherwise null>,
              "intentEn": "<one sentence>", "intentKo": "<한 문장>",
              "requestedActionEn": "<what the sender wants>", "requestedActionKo": "<발신자가 원하는 것>",
              "reasonsEn": ["<specific indicator>"], "reasonsKo": ["<구체적 지표>"],
              "adviceEn": ["<action>"], "adviceKo": ["<조치>"]
            }
        """.trimIndent()

        try {
            val url = URL(endpoint)
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.doOutput = true

            val requestJson = JSONObject().apply {
                val contentObj = JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                }
                put("contents", JSONArray().put(contentObj))
            }

            OutputStreamWriter(conn.outputStream).use { it.write(requestJson.toString()); it.flush() }

            if (conn.responseCode == 200) {
                val responseText = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                return parseGeminiResponse(message, responseText)
            }
        } catch (_: Exception) {
            // Fall back silently to the offline engine.
        }
        return null
    }

    private fun parseGeminiResponse(rawMessage: String, responseJsonStr: String): AnalysisResult? {
        try {
            val root = JSONObject(responseJsonStr)
            val candidates = root.optJSONArray("candidates") ?: return null
            if (candidates.length() == 0) return null
            val content = candidates.getJSONObject(0).optJSONObject("content") ?: return null
            val parts = content.optJSONArray("parts") ?: return null
            if (parts.length() == 0) return null

            val rawOutput = parts.getJSONObject(0).optString("text", "")
            val cleanJson = rawOutput.replace("```json", "").replace("```", "").trim()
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

            // Confidence is only used when the model genuinely provides a number; otherwise null.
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

            val verification = OfficialVerification(
                status = VerificationStatus.LIVE_CHECK_UNAVAILABLE,
                sourceNameEn = "AI assessment (not live-verified)",
                sourceNameKo = "AI 평가 (실시간 검증 아님)",
                sourceUrl = null,
                summaryEn = "This is an AI-generated assessment, not a live check of any official website.",
                summaryKo = "이것은 AI가 생성한 평가이며 공식 웹사이트를 실시간으로 확인한 것이 아닙니다.",
                liveVerificationPerformed = false
            )

            return AnalysisResult(
                rawMessage = rawMessage,
                classification = classification,
                riskLevel = riskLevel,
                riskScore = score,
                primaryCategory = category,
                secondaryCategories = emptyList(),
                confidence = confidence,
                intentEn = ai.optString("intentEn", "AI could not determine intent."),
                intentKo = ai.optString("intentKo", "AI가 의도를 파악하지 못했습니다."),
                requestedActionEn = ai.optString("requestedActionEn", "Unknown."),
                requestedActionKo = ai.optString("requestedActionKo", "알 수 없음."),
                matchedIndicators = emptyList(),
                reasonsEn = if (reasonsEn.isNotEmpty()) reasonsEn else listOf("AI flagged suspicious characteristics."),
                reasonsKo = if (reasonsKo.isNotEmpty()) reasonsKo else listOf("AI가 의심스러운 특징을 발견했습니다."),
                adviceEn = if (adviceEn.isNotEmpty()) adviceEn else listOf("Do not click links or send money."),
                adviceKo = if (adviceKo.isNotEmpty()) adviceKo else listOf("링크 클릭이나 송금을 하지 마세요."),
                officialVerification = verification,
                emergencyContacts = contacts,
                engineSource = EngineSource.GEMINI_AI
            )
        } catch (_: Exception) {
            return null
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