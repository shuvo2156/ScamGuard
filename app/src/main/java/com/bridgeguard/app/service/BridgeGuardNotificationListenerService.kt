package com.bridgeguard.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bridgeguard.app.MainActivity
import com.bridgeguard.app.R
import com.bridgeguard.app.domain.dedup.NotificationDeduplicator
import com.bridgeguard.app.domain.engine.ScamDetectionEngine
import com.bridgeguard.app.domain.model.InterceptedAlert
import com.bridgeguard.app.domain.model.MessageClassification
import com.bridgeguard.app.domain.model.NotificationExclusionManager
import com.bridgeguard.app.domain.model.ScamRiskLevel
import com.bridgeguard.app.domain.model.VisaProfileManager
import com.bridgeguard.app.domain.repository.AlertRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

data class ExtractedNotificationContent(
    val title: String,
    val body: String,
    val combinedText: String,
    val lines: List<String> = emptyList()
)

class BridgeGuardNotificationListenerService : NotificationListenerService() {

    private val engine = ScamDetectionEngine(liveCheckAvailable = true)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onListenerConnected() {
        super.onListenerConnected()
        isServiceConnected = true
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        isServiceConnected = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                requestRebind(ComponentName(this, BridgeGuardNotificationListenerService::class.java))
            } catch (_: Exception) {}
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val pkg = sbn.packageName ?: return
        // Never analyze BridgeGuard's own notifications to prevent notification loops
        if (pkg == applicationContext.packageName) return

        val notification = sbn.notification ?: return

        // 1. Drop group summary notifications: Messaging apps (WhatsApp, Telegram, etc.) post
        // both an individual message notification and a group summary notification.
        // Group summaries are visual Android containers and are the primary cause of double notifications.
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        // 2. Drop ongoing notifications (music players, persistent services, progress meters)
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0 || sbn.isOngoing) return

        // Respect user shield toggle
        if (!VisaProfileManager.isAppScanEnabled(applicationContext)) return

        // Record observed package so users can easily exclude monitoring/camera apps in UI
        val friendlyName = resolveAppLabel(applicationContext, pkg)
        NotificationExclusionManager.recordObservedApp(applicationContext, pkg, friendlyName)

        // Enforce user-configured notification exclusion list (allowlist)
        if (NotificationExclusionManager.isAppExcluded(applicationContext, pkg)) return

        val extras = notification.extras ?: return

        val extracted = extractNotification(extras)
        if (extracted.combinedText.isBlank()) return

        val sender = extracted.title.ifBlank { resolveAppName(pkg) }

        // A notification is re-posted on every conversation update. Keep only lines that
        // are genuinely new, so one incoming message yields exactly one detection.
        val candidateLines = extracted.lines.ifEmpty {
            listOfNotNull(
                extracted.body.takeIf { it.isNotBlank() }
                    ?: extracted.combinedText.takeIf { it.isNotBlank() }
            )
        }
        val freshLines = NotificationDeduplicator.filterNewLines(pkg, sender, candidateLines)
        if (freshLines.isEmpty()) return

        val messageToAnalyze = freshLines.joinToString("\n").trim()
        if (messageToAnalyze.isBlank()) return

        val appContext = applicationContext
        serviceScope.launch {
            processAndAlert(
                context = appContext,
                packageName = pkg,
                sender = sender,
                message = messageToAnalyze,
                engine = engine,
                allowCloudFallback = true
            )
        }
    }

    companion object {
        const val CHANNEL_ID = "bridgeguard_scam_alerts"
        const val CHANNEL_NAME = "BridgeGuard Scam Shield"

        var isServiceConnected by mutableStateOf(false)

        fun isPermissionGranted(context: Context): Boolean {
            val enabled = NotificationManagerCompat.getEnabledListenerPackages(context)
            if (enabled.contains(context.packageName)) return true
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            return flat != null && flat.contains(context.packageName)
        }

        fun rebindService(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                try {
                    NotificationListenerService.requestRebind(
                        ComponentName(context, BridgeGuardNotificationListenerService::class.java)
                    )
                } catch (_: Exception) {}
            }
            try {
                val pm = context.packageManager
                val component = ComponentName(context, BridgeGuardNotificationListenerService::class.java)
                pm.setComponentEnabledSetting(component, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
                pm.setComponentEnabledSetting(component, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
            } catch (_: Exception) {}
        }

        fun openPermissionSettings(context: Context) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }

        fun extractNotification(extras: Bundle): ExtractedNotificationContent {
            val title = extras.getString("android.title")
                ?: extras.getCharSequence("android.title")?.toString()
                ?: extras.getCharSequence("android.title.big")?.toString()
                ?: ""

            val text = extras.getCharSequence("android.text")?.toString() ?: ""
            val bigText = extras.getCharSequence("android.bigText")?.toString() ?: ""
            val subText = extras.getCharSequence("android.subText")?.toString() ?: ""

            val lines = mutableListOf<String>()
            val seen = mutableSetOf<String>()

            fun addLine(raw: String?) {
                val str = raw?.trim() ?: return
                if (str.isBlank()) return
                // Case/whitespace-insensitive de-duplication inside a single notification:
                // the same text often arrives via android.text AND android.messages.
                if (seen.add(NotificationDeduplicator.normalize(str))) lines.add(str)
            }

            // 1. Direct message text & bigText
            addLine(text)
            if (bigText.trim() != text.trim()) addLine(bigText)

            // 2. Multi-line InboxStyle (android.textLines)
            extras.getCharSequenceArray("android.textLines")?.forEach { addLine(it?.toString()) }

            // 3. MessagingStyle messages (WhatsApp, Telegram, Signal, Google Messages)
            val messagesParcelable = extras.getParcelableArray("android.messages")
                ?: (extras.get("android.messages") as? Array<*>)
            var currentMessageCount = 0
            if (messagesParcelable != null) {
                for (item in messagesParcelable) {
                    if (item is Bundle) {
                        val msgText = item.getCharSequence("text")?.toString()
                        if (!msgText.isNullOrBlank()) currentMessageCount++
                        addLine(msgText)
                    }
                }
            }

            // 4. Historic messages are OLD messages replayed on every update. Only fall
            //    back to them when the notification carries no current message at all,
            //    otherwise old scam text would be re-analysed and re-alerted forever.
            if (currentMessageCount == 0) {
                val historicParcelable = extras.getParcelableArray("android.messages.historic")
                    ?: (extras.get("android.messages.historic") as? Array<*>)
                if (historicParcelable != null) {
                    for (item in historicParcelable) {
                        if (item is Bundle) {
                            addLine(item.getCharSequence("text")?.toString())
                        }
                    }
                }
            }

            val body = lines.joinToString("\n")
            val combined = if (body.isNotBlank()) {
                if (title.isNotBlank() && !body.contains(title)) "$title\n$body" else body
            } else {
                title
            }

            return ExtractedNotificationContent(
                title = title.trim(),
                body = body.trim(),
                combinedText = combined.trim(),
                lines = lines
            )
        }

        fun resolveAppLabel(context: Context, packageName: String): String {
            val pmLabel = runCatching {
                val info = context.packageManager.getApplicationInfo(packageName, 0)
                context.packageManager.getApplicationLabel(info).toString()
            }.getOrNull()?.takeIf { it.isNotBlank() }
            return pmLabel ?: resolveAppName(packageName)
        }

        fun resolveAppName(packageName: String): String {
            return when {
                packageName.startsWith("com.whatsapp") -> "WhatsApp"
                packageName == "com.kakao.talk" -> "KakaoTalk"
                packageName.contains("telegram") -> "Telegram"
                packageName.contains("line") -> "LINE"
                packageName in listOf(
                    "com.google.android.apps.messaging",
                    "com.samsung.android.messaging",
                    "com.android.mms"
                ) -> "SMS / Messages"
                else -> packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
            }
        }

        fun processAndAlert(
            context: Context,
            packageName: String,
            sender: String,
            message: String,
            engine: ScamDetectionEngine = ScamDetectionEngine(),
            allowCloudFallback: Boolean = false
        ): InterceptedAlert {
            val visaCategory = VisaProfileManager.getVisaCategory(context)
            val visaBoost = VisaProfileManager.isVisaBoostEnabled(context)

            // Content-level guard before running network fallback so duplicates do not trigger extra API calls.
            val shouldRecord = !VisaProfileManager.isSilentDedupEnabled(context) ||
                NotificationDeduplicator.shouldRecord(packageName, sender, message)

            val analysis = if (allowCloudFallback && shouldRecord) {
                engine.analyzeWithCloudFallback(message, visaCategory, visaBoost)
            } else {
                engine.analyze(message, visaCategory, visaBoost)
            }

            val appName = resolveAppName(packageName)
            val alert = InterceptedAlert(
                packageName = packageName,
                appName = appName,
                sender = sender,
                originalMessage = message,
                analysisResult = analysis
            )

            if (!shouldRecord) {
                return alert
            }

            // Record into live repository on the main thread (Compose state) and alert if needed
            val dispatchResult = {
                if (analysis.classification != MessageClassification.LEGITIMATE ||
                    VisaProfileManager.isSafeLogsEnabled(context)
                ) {
                    AlertRepository.recordScan(alert)
                }

                // If a threat is detected (SCAM or SUSPICIOUS), dispatch high-priority warning notification
                if (analysis.classification == MessageClassification.SCAM ||
                    analysis.classification == MessageClassification.SUSPICIOUS
                ) {
                    showWarningNotification(context, alert)
                }
            }
            if (Looper.myLooper() == Looper.getMainLooper()) {
                dispatchResult()
            } else {
                Handler(Looper.getMainLooper()).post(dispatchResult)
            }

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
                    vibrationPattern = longArrayOf(0, 400, 200, 400)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                notificationManager.createNotificationChannel(channel)
            }

            // Stable id per message content: a duplicate post updates the existing alert
            // instead of adding a second heads-up notification to the tray.
            val notificationId = NotificationDeduplicator.notificationId(
                alert.packageName,
                alert.sender,
                alert.originalMessage
            )

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("alert_id", alert.id)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val riskEmoji = if (alert.analysisResult.riskLevel == ScamRiskLevel.CRITICAL ||
                alert.analysisResult.riskLevel == ScamRiskLevel.HIGH) "🚨" else "⚠️"
            val categoryTitle = alert.analysisResult.primaryCategory.displayNameEn

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_shield_notification)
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
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            try {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
            } catch (_: SecurityException) {
                // Handled if runtime POST_NOTIFICATIONS is not yet permitted
            }
        }
    }
}
