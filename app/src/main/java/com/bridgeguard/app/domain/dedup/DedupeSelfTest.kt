package com.bridgeguard.app.domain.dedup

/**
 * JVM-only self-test for [NotificationDeduplicator].
 *
 * Proves that re-posted / updated notifications collapse into a single detection while
 * genuinely different messages still pass through. Runs in the app's "Engine Self-Test"
 * tab and from `main()` for offline verification.
 */
object DedupeSelfTest {

    data class DedupeCheckResult(
        val id: String,
        val nameEn: String,
        val nameKo: String,
        val passed: Boolean,
        val detail: String
    )

    private const val PKG = "com.whatsapp"
    private const val SENDER = "Mom"

    fun run(): List<DedupeCheckResult> {
        NotificationDeduplicator.reset()
        val results = mutableListOf<DedupeCheckResult>()

        // 1. Exact same notification re-posted -> suppressed.
        val msg = "Your ARC card is here. Pay 10000 won now."
        val first = NotificationDeduplicator.shouldRecord(PKG, SENDER, msg, now = 1_000L)
        val second = NotificationDeduplicator.shouldRecord(PKG, SENDER, msg, now = 2_000L)
        results.add(
            DedupeCheckResult(
                "DD_01",
                "Identical notification re-post is suppressed",
                "동일한 알림 재게시 1회만 처리",
                first && !second,
                "first=$first second=$second"
            )
        )

        // 2. Different content still passes.
        val other = NotificationDeduplicator.shouldRecord(PKG, SENDER, "Different message", now = 3_000L)
        results.add(
            DedupeCheckResult(
                "DD_02",
                "Different message is still detected",
                "다른 메시지는 계속 감지",
                other,
                "accepted=$other"
            )
        )

        // 3. Updated notification only contributes the new line.
        val seen1 = NotificationDeduplicator.filterNewLines(PKG, SENDER, listOf("old line", "new line"), now = 4_000L)
        val seen2 = NotificationDeduplicator.filterNewLines(PKG, SENDER, listOf("old line", "new line", "newer line"), now = 5_000L)
        results.add(
            DedupeCheckResult(
                "DD_03",
                "Updated notification yields only the new line",
                "업데이트된 알림은 새 줄만 분석",
                seen1.size == 2 && seen2 == listOf("newer line"),
                "first=${seen1.size} second=$seen2"
            )
        )

        // 4. After the window expires, the same content is allowed again.
        val afterWindow = NotificationDeduplicator.shouldRecord(
            PKG, SENDER, msg,
            now = 2_000L + NotificationDeduplicator.DEFAULT_WINDOW_MS + 1
        )
        results.add(
            DedupeCheckResult(
                "DD_04",
                "Same content allowed again after the window",
                "시간 창 이후 동일 내용 재허용",
                afterWindow,
                "accepted=$afterWindow"
            )
        )

        // 5. Formatting-only differences map to the same identity.
        val sameId = NotificationDeduplicator.notificationId(PKG, SENDER, "Hello   World") ==
            NotificationDeduplicator.notificationId(PKG, SENDER, "hello world")
        results.add(
            DedupeCheckResult(
                "DD_05",
                "Formatting-only changes share one notification id",
                "공백/대소문자 차이는 동일 알림 ID",
                sameId,
                "sameId=$sameId"
            )
        )

        NotificationDeduplicator.reset()
        return results
    }

    @JvmStatic
    fun main(args: Array<String>) {
        val results = run()
        println("==================================================")
        println("BridgeGuard Notification Dedupe Verification")
        println("Total: ${results.size} | Passed: ${results.count { it.passed }}")
        println("==================================================")
        for (r in results) {
            println("${if (r.passed) "[PASS]" else "[FAIL]"} ${r.id}: ${r.nameEn} (${r.detail})")
        }
        if (results.any { !it.passed }) kotlin.system.exitProcess(1)
    }
}