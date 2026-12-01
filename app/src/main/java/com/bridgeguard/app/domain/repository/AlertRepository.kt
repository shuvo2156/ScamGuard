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

    @Synchronized
    fun recordScan(alert: InterceptedAlert) {
        // Content deduplication: If identical notification content was already recorded
        // from the same app & sender within the last 60 seconds, suppress duplicate insertion.
        val normMsg = alert.originalMessage.trim().lowercase().replace(Regex("\\s+"), " ")
        val isDuplicate = allScans.any { existing ->
            existing.packageName == alert.packageName &&
            existing.sender == alert.sender &&
            existing.originalMessage.trim().lowercase().replace(Regex("\\s+"), " ") == normMsg &&
            Math.abs(alert.timestamp - existing.timestamp) < 60_000L
        }
        if (isDuplicate) {
            return
        }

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

    @Synchronized
    fun deleteScan(alertId: String): Boolean {
        val removedFromAll = allScans.removeAll { it.id == alertId }
        val removedFromAlerts = alerts.removeAll { it.id == alertId }
        if (removedFromAll || removedFromAlerts) {
            totalScannedCount = (totalScannedCount - 1).coerceAtLeast(allScans.size)
            val latest = allScans.firstOrNull()
            lastScannedApp = latest?.appName
            lastScannedTime = latest?.timestamp
            if (allScans.isEmpty()) {
                totalScannedCount = 0
            }
            return true
        }
        return false
    }

    fun clearAlerts() {
        alerts.clear()
        allScans.clear()
        totalScannedCount = 0
        lastScannedApp = null
        lastScannedTime = null
    }
}
