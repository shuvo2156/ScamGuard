package com.bridgeguard.app.domain.dedup

/**
 * Pure-Kotlin duplicate suppression for intercepted notifications.
 *
 * Why this exists:
 * Android does not post a notification only once. Messaging apps (WhatsApp, KakaoTalk,
 * Telegram, Google Messages) re-post the SAME StatusBarNotification every time the
 * conversation changes, and MessagingStyle notifications also replay older messages
 * through `android.messages.historic`. Each re-post used to create a new alert and a
 * new heads-up notification, so a single incoming scam message appeared twice (or more)
 * in the app feed and in the system tray.
 *
 * This class gives us two independent guards:
 *  1. [filterNewLines]  - drops individual message lines already seen recently, so an
 *     updated notification only contributes genuinely new content.
 *  2. [shouldRecord]    - drops whole notifications whose full content was already
 *     processed inside the time window.
 *
 * It is deliberately free of Android dependencies so it can be unit-tested on the JVM.
 */
object NotificationDeduplicator {

    /** Default suppression window. Long enough to absorb notification update bursts. */
    const val DEFAULT_WINDOW_MS = 90_000L

    private const val MAX_ENTRIES = 256
    private val WHITESPACE = Regex("\\s+")

    private val seenLines = object : LinkedHashMap<String, Long>(MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>): Boolean =
            size > MAX_ENTRIES
    }

    private val seenNotifications = object : LinkedHashMap<String, Long>(MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>): Boolean =
            size > MAX_ENTRIES
    }

    /** Lower-cases and collapses whitespace so trivial formatting changes still match. */
    fun normalize(text: String): String = text.lowercase().replace(WHITESPACE, " ").trim()

    /**
     * Stable identity for a message. Used both for suppression and for the Android
     * notification id, so a repeated message replaces its own alert instead of stacking.
     */
    fun fingerprint(packageName: String, sender: String, message: String): String {
        val raw = "$packageName|$sender|${normalize(message)}"
        return try {
            java.security.MessageDigest.getInstance("SHA-256")
                .digest(raw.toByteArray())
                .joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            // SHA-256 is always available on Android/JVM; fall back defensively.
            raw.hashCode().toString()
        }
    }

    /**
     * Returns only the lines that have not been seen for [packageName]/[sender] within
     * the window, and marks them as seen. Empty result means "nothing new here".
     */
    @Synchronized
    fun filterNewLines(
        packageName: String,
        sender: String,
        lines: List<String>,
        now: Long = System.currentTimeMillis(),
        windowMs: Long = DEFAULT_WINDOW_MS
    ): List<String> {
        val fresh = mutableListOf<String>()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isBlank()) continue
            val key = "$packageName|$sender|${normalize(trimmed)}"
            val last = seenLines[key]
            if (last != null && now - last < windowMs) continue
            seenLines[key] = now
            fresh.add(trimmed)
        }
        return fresh
    }

    /**
     * True when this exact notification content should be recorded/notified.
     * False when the same content was already handled inside the window.
     */
    @Synchronized
    fun shouldRecord(
        packageName: String,
        sender: String,
        message: String,
        now: Long = System.currentTimeMillis(),
        windowMs: Long = DEFAULT_WINDOW_MS
    ): Boolean {
        val fp = fingerprint(packageName, sender, message)
        val last = seenNotifications[fp]
        if (last != null && now - last < windowMs) return false
        seenNotifications[fp] = now
        return true
    }

    /** Deterministic notification id: identical content maps to the same tray entry. */
    @Synchronized
    fun notificationId(packageName: String, sender: String, message: String): Int =
        fingerprint(packageName, sender, message).hashCode()

    /** Test helper / user-triggered "clear history" hook. */
    @Synchronized
    fun reset() {
        seenLines.clear()
        seenNotifications.clear()
    }
}