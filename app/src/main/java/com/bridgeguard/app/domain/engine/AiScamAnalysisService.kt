package com.bridgeguard.app.domain.engine

import android.content.Context
import android.content.SharedPreferences
import com.bridgeguard.app.domain.model.AnalysisResult
import com.bridgeguard.app.domain.model.EmergencyContact
import com.bridgeguard.app.domain.model.ScamCategory
import com.bridgeguard.app.domain.model.ScamRiskLevel
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object AiScamAnalysisService {

    private const val PREFS_NAME = "bridgeguard_ai_prefs"
    private const val KEY_GEMINI_API_KEY = "gemini_api_key"
    private const val KEY_AI_ENABLED = "ai_enabled"

    fun getApiKey(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_GEMINI_API_KEY, "") ?: ""
    }

    fun setApiKey(context: Context, key: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_GEMINI_API_KEY, key.trim()).apply()
    }

    fun isAiEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_AI_ENABLED, true)
    }

    fun setAiEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_AI_ENABLED, enabled).apply()
    }

    /**
     * Calls Google Gemini API (free tier / gemini-1.5-flash or gemini-2.0-flash)
     * to perform deep contextual AI threat analysis on the message.
     */
    fun analyzeWithGemini(apiKey: String, message: String): AnalysisResult? {
        if (apiKey.isBlank() || message.isBlank()) return null

        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey"

        val prompt = """
            You are BridgeGuard AI, a cybersecurity system detecting scams, smishing, and voice phishing in South Korea targeting international students.
            Analyze this message:
            "$message"

            Respond strictly in valid raw JSON with no Markdown code fences:
            {
              "riskLevel": "DANGEROUS" or "SUSPICIOUS" or "SAFE",
              "riskScore": (integer between 0 and 100),
              "primaryCategory": "IMMIGRATION_VISA" or "GOVERNMENT_IMPERSONATION" or "ILLEGAL_PART_TIME_JOB" or "DELIVERY_CUSTOMS_SMISHING" or "MESSENGER_PHISHING" or "FINANCIAL_LOAN" or "NONE",
              "reasonsEn": ["specific reason in English"],
              "reasonsKo": ["specific reason in Korean"],
              "adviceEn": ["safety advice in English"],
              "adviceKo": ["safety advice in Korean"]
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

            // Build Gemini request body
            val requestJson = JSONObject().apply {
                val contents = JSONArray().apply {
                    val contentObj = JSONObject().apply {
                        val parts = JSONArray().apply {
                            put(JSONObject().put("text", prompt))
                        }
                        put("parts", parts)
                    }
                    put(contentObj)
                }
                put("contents", contents)
            }

            OutputStreamWriter(conn.outputStream).use { writer ->
                writer.write(requestJson.toString())
                writer.flush()
            }

            val responseCode = conn.responseCode
            if (responseCode == 200) {
                val responseText = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                return parseGeminiResponse(message, responseText)
            }
        } catch (_: Exception) {
            // Network failure or timeout falls back smoothly to local engine
        }
        return null
    }

    private fun parseGeminiResponse(rawMessage: String, responseJsonStr: String): AnalysisResult? {
        try {
            val root = JSONObject(responseJsonStr)
            val candidates = root.optJSONArray("candidates") ?: return null
            if (candidates.length() == 0) return null

            val candidate = candidates.getJSONObject(0)
            val content = candidate.optJSONObject("content") ?: return null
            val parts = content.optJSONArray("parts") ?: return null
            if (parts.length() == 0) return null

            val rawOutput = parts.getJSONObject(0).optString("text", "")
            val cleanJson = rawOutput.replace("```json", "").replace("```", "").trim()

            val aiResult = JSONObject(cleanJson)
            val levelStr = aiResult.optString("riskLevel", "SAFE").uppercase()
            val score = aiResult.optInt("riskScore", 0).coerceIn(0, 100)
            val catStr = aiResult.optString("primaryCategory", "NONE").uppercase()

            val riskLevel = when (levelStr) {
                "DANGEROUS" -> ScamRiskLevel.DANGEROUS
                "SUSPICIOUS" -> ScamRiskLevel.SUSPICIOUS
                else -> ScamRiskLevel.SAFE
            }

            val category = when (catStr) {
                "IMMIGRATION_VISA" -> ScamCategory.IMMIGRATION_VISA
                "GOVERNMENT_IMPERSONATION" -> ScamCategory.GOVERNMENT_IMPERSONATION
                "ILLEGAL_PART_TIME_JOB" -> ScamCategory.ILLEGAL_PART_TIME_JOB
                "DELIVERY_CUSTOMS_SMISHING" -> ScamCategory.DELIVERY_CUSTOMS_SMISHING
                "MESSENGER_PHISHING" -> ScamCategory.MESSENGER_PHISHING
                "FINANCIAL_LOAN" -> ScamCategory.FINANCIAL_LOAN
                else -> ScamCategory.NONE
            }

            val reasonsEn = jsonArrayToList(aiResult.optJSONArray("reasonsEn"))
            val reasonsKo = jsonArrayToList(aiResult.optJSONArray("reasonsKo"))
            val adviceEn = jsonArrayToList(aiResult.optJSONArray("adviceEn"))
            val adviceKo = jsonArrayToList(aiResult.optJSONArray("adviceKo"))

            val contacts = when (category) {
                ScamCategory.IMMIGRATION_VISA -> listOf(EmergencyContact.IMMIGRATION, EmergencyContact.POLICE)
                ScamCategory.GOVERNMENT_IMPERSONATION -> listOf(EmergencyContact.PROSECUTION, EmergencyContact.POLICE)
                ScamCategory.ILLEGAL_PART_TIME_JOB -> listOf(EmergencyContact.FINANCIAL_SUPERVISORY_SERVICE, EmergencyContact.POLICE)
                ScamCategory.DELIVERY_CUSTOMS_SMISHING -> listOf(EmergencyContact.KISA_CYBER, EmergencyContact.POLICE)
                else -> listOf(EmergencyContact.POLICE, EmergencyContact.IMMIGRATION)
            }

            return AnalysisResult(
                rawMessage = rawMessage,
                riskLevel = riskLevel,
                riskScore = score,
                primaryCategory = category,
                matchedIndicators = emptyList(),
                reasonsEn = if (reasonsEn.isNotEmpty()) reasonsEn else listOf("Gemini AI detected scam indicators"),
                reasonsKo = if (reasonsKo.isNotEmpty()) reasonsKo else listOf("Gemini AI가 피싱 패턴을 식별했습니다"),
                adviceEn = if (adviceEn.isNotEmpty()) adviceEn else listOf("Do not click links or send funds."),
                adviceKo = if (adviceKo.isNotEmpty()) adviceKo else listOf("링크 클릭이나 송금을 절대 하지 마세요."),
                emergencyContacts = contacts
            )
        } catch (_: Exception) {
            return null
        }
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
