package com.bridgeguard.app.domain.model

import java.util.UUID

data class InterceptedAlert(
    val id: String = UUID.randomUUID().toString(),
    val packageName: String,
    val appName: String,
    val sender: String,
    val originalMessage: String,
    val analysisResult: AnalysisResult,
    val timestamp: Long = System.currentTimeMillis()
)
