package com.bridgeguard.app.domain.engine

import android.content.Context
import com.bridgeguard.app.domain.model.AnalysisResult
import com.bridgeguard.app.domain.model.EmergencyContact
import com.bridgeguard.app.domain.model.EngineSource
import com.bridgeguard.app.domain.model.MessageClassification
import com.bridgeguard.app.domain.model.OfficialVerification
import com.bridgeguard.app.domain.model.ScamCategory
import com.bridgeguard.app.domain.model.ScamRiskLevel
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Optional cloud LLM analysis using Google Gemini. This is ONLY ever invoked from an explicit user action
 * (the "AI" button); BridgeGuard never auto-uploads private message content.
 *
 * Validates API keys against Google AI Studio (generativelanguage.googleapis.com) to prevent random keys
 * from falsely displaying as connected.
 */
object AiScamAnalysisService {

    private const val PREFS_NAME = "bridgeguard_ai_prefs"
    private const val KEY_GEMINI_API_KEY = "gemini_api_key"
    private const val KEY_AI_ENABLED = "ai_enabled"
    private const val KEY_KEY_VERIFIED = "key_verified"

    fun getApiKey(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_GEMINI_API_KEY, "") ?: ""

    fun setApiKey(context: Context, key: String) {
        val trimmed = key.trim()
        val formatOk = checkKeyFormat(trimmed).first
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GEMINI_API_KEY, trimmed)
            .putBoolean(KEY_KEY_VERIFIED, formatOk && isKeyVerified(context))
            .apply()
    }

    fun isKeyVerified(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_KEY_VERIFIED, false)

    fun setKeyVerified(context: Context, verified: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_KEY_VERIFIED, verified)
            .apply()
    }

    fun isAiEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_AI_ENABLED, true)

    fun setAiEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_AI_ENABLED, enabled).apply()
    }

    /**
     * Fast local validation of Gemini API key format.
     * Google AI Studio Gemini API keys start with "AIzaSy" and are exactly 39 characters.
     */
    fun checkKeyFormat(key: String): Pair<Boolean, String> {
        val trimmed = key.trim()
        if (trimmed.isBlank()) {
            return Pair(false, "API Key cannot be blank.")
        }
        if (!trimmed.startsWith("AIzaSy")) {
            return Pair(false, "Invalid format: Google Gemini API keys must start with 'AIzaSy'.")
        }
        if (trimmed.length != 39) {
            return Pair(false, "Invalid format: Google Gemini API keys must be 39 characters (entered: ${trimmed.length}).")
        }
        return Pair(true, "Format valid.")
    }

    /**
     * Validates the API key live against Google AI Studio (generativelanguage.googleapis.com).
     * Must be called from IO dispatcher / background thread.
     */
    fun validateApiKeyLive(apiKey: String): Pair<Boolean, String> {
        val formatCheck = checkKeyFormat(apiKey)
        if (!formatCheck.first) {
            return formatCheck
        }

        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models?key=${apiKey.trim()}"
        return try {
            val url = URL(endpoint)
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 7000
            conn.readTimeout = 7000

            val code = conn.responseCode
            if (code == 200) {
                Pair(true, "✅ Connected & Verified with Google AI Studio!")
            } else {
                val errorBody = try {
                    BufferedReader(InputStreamReader(conn.errorStream ?: conn.inputStream)).use { it.readText() }
                } catch (_: Exception) { "" }

                val reason = when {
                    code == 400 || code == 403 -> {
                        if (errorBody.contains("API_KEY_INVALID")) {
                            "❌ Invalid API key. Key was rejected by Google AI Studio. Check aistudio.google.com."
                        } else {
                            "❌ Google API rejected key (HTTP $code). Verify key at aistudio.google.com."
                        }
                    }
                    code == 429 -> "⚠️ Google AI API quota exceeded for this key."
                    else -> "❌ Google AI Studio returned HTTP $code."
                }
                Pair(false, reason)
            }
        } catch (e: Exception) {
            Pair(false, "⚠️ Connection failed: ${e.message ?: "Network error"}. Check internet connection.")
        }
    }

    /**
     * Sends the message to Google Gemini for contextual analysis with detailed error reporting.
     */
    fun analyzeWithGeminiDetailed(apiKey: String, message: String): Pair<AnalysisResult?, String?> {
        val trimmedKey = apiKey.trim()
        val format = checkKeyFormat(trimmedKey)
        if (!format.first) {
            return Pair(null, format.second)
        }
        if (message.isBlank()) {
            return Pair(null, "Message is empty.")
        }

        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$trimmedKey"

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
              "confidence": <integer 0-100 if calibrated, otherwise null>,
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
            conn.connectTimeout = 9000
            conn.readTimeout = 9000
            conn.doOutput = true

            val requestJson = JSONObject().apply {
                val contentObj = JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                }
                put("contents", JSONArray().put(contentObj))
            }

            OutputStreamWriter(conn.outputStream).use { it.write(requestJson.toString()); it.flush() }

            val code = conn.responseCode
            if (code == 200) {
                val responseText = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                val parsed = parseGeminiResponse(message, responseText)
                return if (parsed != null) Pair(parsed, null) else Pair(null, "Failed to parse Gemini response.")
            } else {
                val errText = try {
                    BufferedReader(InputStreamReader(conn.errorStream ?: conn.inputStream)).use { it.readText() }
                } catch (_: Exception) { "" }

                val errMsg = if (errText.contains("API_KEY_INVALID")) {
                    "Google Gemini API Key is invalid or expired. Please check aistudio.google.com."
                } else if (code == 429) {
                    "Google Gemini API quota exceeded."
                } else {
                    "Google Gemini API error HTTP $code."
                }
                return Pair(null, errMsg)
            }
        } catch (e: Exception) {
            return Pair(null, "Network connection error: ${e.message}")
        }
    }

    /**
     * Backward-compatible helper for callers expecting AnalysisResult?
     */
    fun analyzeWithGemini(apiKey: String, message: String): AnalysisResult? {
        return analyzeWithGeminiDetailed(apiKey, message).first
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

            // Cross-reference official Korean government registry and attach official portal reference
            val claimsOfficial = category in listOf(
                ScamCategory.IMMIGRATION_VISA,
                ScamCategory.GOVERNMENT_IMPERSONATION,
                ScamCategory.DELIVERY_PARCEL,
                ScamCategory.DELIVERY_CUSTOMS_SMISHING,
                ScamCategory.BANKING_FINANCIAL,
                ScamCategory.FINANCIAL_LOAN
            ) || classification == MessageClassification.SCAM || classification == MessageClassification.SUSPICIOUS

            val verification = OfficialSourceVerifier.verify(
                message = rawMessage,
                claimsOfficial = claimsOfficial,
                liveCheckAvailable = true
            )

            return AnalysisResult(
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
