package com.bridgeguard.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bridgeguard.app.MainActivity
import com.bridgeguard.app.domain.engine.ScamDetectionEngine
import com.bridgeguard.app.domain.model.InterceptedAlert
import com.bridgeguard.app.domain.model.ScamRiskLevel
import com.bridgeguard.app.domain.repository.AlertRepository

class BridgeGuardNotificationListenerService : NotificationListenerService() {

    private val engine = ScamDetectionEngine()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val pkg = sbn.packageName ?: return
        // Never analyze BridgeGuard's own notifications to prevent notification loops
        if (pkg == applicationContext.packageName) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getString("android.title") ?: extras.getCharSequence("android.title")?.toString() ?: ""
        val text = extras.getCharSequence("android.text")?.toString() ?: ""
        val bigText = extras.getCharSequence("android.bigText")?.toString() ?: ""

        val fullContent = listOf(title, text, bigText)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString("\n")

        if (fullContent.isBlank()) return

        processAndAlert(
            context = applicationContext,
            packageName = pkg,
            sender = title.ifBlank { resolveAppName(pkg) },
            message = fullContent,
            engine = engine
        )
    }

    companion object {
        const val CHANNEL_ID = "bridgeguard_scam_alerts"
        const val CHANNEL_NAME = "BridgeGuard Scam Shield"

        fun isPermissionGranted(context: Context): Boolean {
            val pkgName = context.packageName
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            return flat != null && flat.contains(pkgName)
        }

        fun openPermissionSettings(context: Context) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }

        fun resolveAppName(packageName: String): String {
            return when (packageName) {
                "com.kakao.talk" -> "KakaoTalk"
                "com.whatsapp" -> "WhatsApp"
                "org.telegram.messenger" -> "Telegram"
                "com.google.android.apps.messaging",
                "com.samsung.android.messaging",
                "com.android.mms" -> "SMS / Messages"
                "jp.naver.line.android" -> "LINE"
                else -> packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
            }
        }

        fun processAndAlert(
            context: Context,
            packageName: String,
            sender: String,
            message: String,
            engine: ScamDetectionEngine = ScamDetectionEngine()
        ): InterceptedAlert? {
            val analysis = engine.analyze(message)
            if (analysis.riskLevel == ScamRiskLevel.SAFE) {
                return null
            }

            val appName = resolveAppName(packageName)
            val alert = InterceptedAlert(
                packageName = packageName,
                appName = appName,
                sender = sender,
                originalMessage = message,
                analysisResult = analysis
            )

            AlertRepository.addAlert(alert)
            showWarningNotification(context, alert)
            return alert
        }

        fun showWarningNotification(context: Context, alert: InterceptedAlert) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alerts for high-risk scam messages detected in real-time"
                    enableVibration(true)
                }
                notificationManager.createNotificationChannel(channel)
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("alert_id", alert.id)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                alert.id.hashCode(),
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val riskEmoji = if (alert.analysisResult.riskLevel == ScamRiskLevel.DANGEROUS) "🚨" else "⚠️"
            val categoryTitle = alert.analysisResult.primaryCategory.displayNameEn

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("$riskEmoji [BridgeGuard Warning] $categoryTitle")
                .setContentText("Detected from ${alert.appName}: Do not tap links or send money!")
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(
                            "Source: ${alert.appName} (${alert.sender})\n" +
                            "Risk: ${alert.analysisResult.riskLevel.titleEn} (${alert.analysisResult.riskScore}/100)\n" +
                            "Threat: ${alert.analysisResult.reasonsEn.firstOrNull() ?: "Suspicious pattern detected"}\n" +
                            "Action: Tap here to view full safety advice & official helplines."
                        )
                )
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            try {
                NotificationManagerCompat.from(context).notify(alert.id.hashCode(), notification)
            } catch (_: SecurityException) {
                // In case POST_NOTIFICATIONS is not yet granted by user, repository already holds the alert
            }
        }
    }
}
