package com.bridgeguard.app.domain.model

/**
 * Full, structured result of analyzing one message.
 *
 * Design goals:
 *  - Separate *classification* (what it is) from *risk* (how dangerous) and *category* (what kind).
 *  - Carry the *intent* and *requested action* so the verdict is explainable, not keyword-based.
 *  - [confidence] is nullable on purpose: the offline engine has no calibrated probability and
 *    must NOT fabricate one. Only a model that genuinely returns a confidence fills this in.
 */
data class AnalysisResult(
    val rawMessage: String,
    val classification: MessageClassification,
    val riskLevel: ScamRiskLevel,
    val riskScore: Int, // 0 - 100, internal severity signal (not a calibrated probability)
    val primaryCategory: ScamCategory,
    val secondaryCategories: List<ScamCategory> = emptyList(),
    val confidence: Int? = null, // 0-100 only when a model genuinely provides it
    val intentEn: String,
    val intentKo: String,
    val requestedActionEn: String,
    val requestedActionKo: String,
    val matchedIndicators: List<ScamIndicator>,
    val reasonsEn: List<String>,
    val reasonsKo: List<String>,
    val adviceEn: List<String>,
    val adviceKo: List<String>,
    val officialVerification: OfficialVerification? = null,
    val visaContext: VisaContextAssessment? = null,
    val emergencyContacts: List<EmergencyContact>,
    val engineSource: EngineSource = EngineSource.OFFLINE_RULES,
    val timestamp: Long = System.currentTimeMillis()
)

enum class EngineSource {
    /** Deterministic on-device contextual analysis. */
    OFFLINE_RULES,

    /** On-device contextual AI engine (no API key required). */
    ON_DEVICE_AI,

    /** Cloud LLM fallback/analysis via Google Gemini. */
    GEMINI_AI,

    /** Cloud LLM fallback/analysis via OpenAI. */
    OPENAI_AI
}