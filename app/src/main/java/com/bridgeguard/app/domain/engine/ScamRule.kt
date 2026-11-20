package com.bridgeguard.app.domain.engine

import com.bridgeguard.app.domain.model.ScamCategory
import com.bridgeguard.app.domain.model.ScamIndicator

data class ScamRule(
    val id: String,
    val category: ScamCategory,
    val weight: Int,
    val titleEn: String,
    val titleKo: String,
    val explanationEn: String,
    val explanationKo: String,
    val matcher: (normalizedText: String, originalText: String) -> Boolean
) {
    fun toIndicator(): ScamIndicator = ScamIndicator(
        id = id,
        titleEn = titleEn,
        titleKo = titleKo,
        explanationEn = explanationEn,
        explanationKo = explanationKo,
        weight = weight,
        category = category
    )
}
