package com.bridgeguard.app.domain.training

import android.content.Context
import com.bridgeguard.app.backup.GoogleCloudBackupManager
import com.bridgeguard.app.domain.model.EmergencyContact
import com.bridgeguard.app.domain.model.ScamCategory
import com.bridgeguard.app.domain.model.StudentVisaCategory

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

/**
 * A highlighted clue inside a scam message anatomy lesson.
 */
data class LessonClue(
    val triggerText: String,
    val clueTitleEn: String,
    val clueTitleKo: String,
    val explanationEn: String,
    val explanationKo: String
)

/**
 * Structured interactive Scam Detection Lesson tailored to international students in Korea.
 */
data class ScamLesson(
    val id: String,
    val lessonNumber: Int,
    val durationMinutes: Int,
    val category: ScamCategory,
    val targetVisas: List<StudentVisaCategory>,
    val titleEn: String,
    val titleKo: String,
    val subtitleEn: String,
    val subtitleKo: String,
    val overviewEn: String,
    val overviewKo: String,
    val sampleScamMessage: String,
    val clues: List<LessonClue>,
    val visaLawImpactEn: String,
    val visaLawImpactKo: String,
    val checkQuestionEn: String,
    val checkQuestionKo: String,
    val checkOptionsEn: List<String>,
    val checkOptionsKo: List<String>,
    val checkCorrectIndex: Int,
    val checkExplanationEn: String,
    val checkExplanationKo: String
)

object LessonProgressManager {
    private const val PREFS_NAME = "bridgeguard_lessons_prefs"
    private const val KEY_COMPLETED_SET = "completed_lesson_ids"

    fun getCompletedLessonIds(context: Context): Set<String> {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_COMPLETED_SET, emptySet())?.toSet() ?: emptySet()
    }

    fun markCompleted(context: Context, lessonId: String): Set<String> {
        val current = getCompletedLessonIds(context).toMutableSet()
        current.add(lessonId)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_COMPLETED_SET, current).apply()
        GoogleCloudBackupManager.notifySettingsChanged(context)
        return current
    }

    fun setCompletedLessonIds(context: Context, ids: Set<String>) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_COMPLETED_SET, HashSet(ids)).apply()
        GoogleCloudBackupManager.notifySettingsChanged(context)
    }

    fun resetProgress(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().remove(KEY_COMPLETED_SET).apply()
        GoogleCloudBackupManager.notifySettingsChanged(context)
    }
}
