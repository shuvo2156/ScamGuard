package com.bridgeguard.app.domain.repository

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.bridgeguard.app.domain.model.InterceptedAlert
import com.bridgeguard.app.domain.model.MessageClassification

object AlertRepository {
    // Threats only (SUSPICIOUS and DANGEROUS)
    val alerts = mutableStateListOf<InterceptedAlert>()

    // All real-time intercepted notifications (including SAFE messages for full transparency)
    val allScans = mutableStateListOf<InterceptedAlert>()

    var totalScannedCount by mutableStateOf(0)
    var lastScannedApp by mutableStateOf<String?>(null)
    var lastScannedTime by mutableStateOf<Long?>(null)

    fun recordScan(alert: InterceptedAlert) {
        totalScannedCount++
        lastScannedApp = alert.appName
        lastScannedTime = alert.timestamp

        // Prepend to all scans feed (capped at 100 items)
        allScans.add(0, alert)
        if (allScans.size > 100) {
            allScans.removeAt(allScans.size - 1)
        }

        // If it's a threat, also record in alerts
        if (alert.analysisResult.classification == MessageClassification.SCAM ||
            alert.analysisResult.classification == MessageClassification.SUSPICIOUS
        ) {
            alerts.add(0, alert)
            if (alerts.size > 100) {
                alerts.removeAt(alerts.size - 1)
            }
        }
    }

    fun addAlert(alert: InterceptedAlert) {
        recordScan(alert)
    }

    fun clearAlerts() {
        alerts.clear()
        allScans.clear()
        totalScannedCount = 0
        lastScannedApp = null
        lastScannedTime = null
    }
}
