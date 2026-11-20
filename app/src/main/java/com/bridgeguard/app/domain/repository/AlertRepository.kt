package com.bridgeguard.app.domain.repository

import androidx.compose.runtime.mutableStateListOf
import com.bridgeguard.app.domain.model.InterceptedAlert

object AlertRepository {
    val alerts = mutableStateListOf<InterceptedAlert>()

    fun addAlert(alert: InterceptedAlert) {
        alerts.add(0, alert) // Keep latest at top
    }

    fun clearAlerts() {
        alerts.clear()
    }
}
