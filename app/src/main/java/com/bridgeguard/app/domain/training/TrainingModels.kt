package com.bridgeguard.app.domain.training

import com.bridgeguard.app.domain.model.EmergencyContact
import com.bridgeguard.app.domain.model.ScamCategory

/**
 * Detailed real-world scam scenario flashcard to educate international students
 * on how fraudsters operate in South Korea and the severe legal ramifications.
 */
data class ScamScenarioFlashcard(
    val id: String,
    val category: ScamCategory,
    val titleEn: String,
    val titleKo: String,
    val targetVictimEn: String,
    val targetVictimKo: String,
    val simulatedMessage: String,
    val sourceChannel: String,
    val scamMechanismEn: String,
    val scamMechanismKo: String,
    val redFlagsEn: List<String>,
    val redFlagsKo: List<String>,
    val koreanLegalRisksEn: String,
    val koreanLegalRisksKo: String,
    val preventiveRulesEn: List<String>,
    val preventiveRulesKo: List<String>,
    val helpline: EmergencyContact
)

/**
 * Interactive bilingual quiz question testing a student's scam detection intuition.
 */
data class QuizQuestion(
    val id: String,
    val category: ScamCategory,
    val questionEn: String,
    val questionKo: String,
    val messageSnippet: String,
    val sourceChannel: String,
    val optionsEn: List<String>,
    val optionsKo: List<String>,
    val correctIndex: Int,
    val explanationEn: String,
    val explanationKo: String,
    val legalRiskNoteEn: String,
    val legalRiskNoteKo: String
)

/**
 * Summary of user performance in an interactive quiz session.
 */
data class QuizScoreSummary(
    val totalQuestions: Int,
    val correctCount: Int,
    val percentage: Int,
    val rankTitleEn: String,
    val rankTitleKo: String,
    val adviceEn: String,
    val adviceKo: String
)

/**
 * Reference article outlining Korean legal protections, laws, and emergency protocols.
 */
data class KnowledgeArticle(
    val id: String,
    val titleEn: String,
    val titleKo: String,
    val category: ScamCategory,
    val lawNameEn: String,
    val lawNameKo: String,
    val penaltyEn: String,
    val penaltyKo: String,
    val corePrincipleEn: String,
    val corePrincipleKo: String,
    val keyPointsEn: List<String>,
    val keyPointsKo: List<String>,
    val helpline: EmergencyContact
)

/**
 * Step-by-step 10-Minute Golden Hour Guide in case a student already fell for a scam.
 */
data class GoldenTimeStep(
    val stepNumber: Int,
    val titleEn: String,
    val titleKo: String,
    val urgencyLevel: String,
    val actionEn: String,
    val actionKo: String,
    val contactNumber: String,
    val agencyNameEn: String,
    val agencyNameKo: String
)
