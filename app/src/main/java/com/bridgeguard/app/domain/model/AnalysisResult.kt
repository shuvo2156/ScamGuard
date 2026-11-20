package com.bridgeguard.app.domain.model

data class AnalysisResult(
    val rawMessage: String,
    val riskLevel: ScamRiskLevel,
    val riskScore: Int, // 0 - 100
    val primaryCategory: ScamCategory,
    val matchedIndicators: List<ScamIndicator>,
    val reasonsEn: List<String>,
    val reasonsKo: List<String>,
    val adviceEn: List<String>,
    val adviceKo: List<String>,
    val emergencyContacts: List<EmergencyContact>,
    val timestamp: Long = System.currentTimeMillis()
)
