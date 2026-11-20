package com.bridgeguard.app.domain.model

data class ScamIndicator(
    val id: String,
    val titleEn: String,
    val titleKo: String,
    val explanationEn: String,
    val explanationKo: String,
    val weight: Int,
    val category: ScamCategory
)
