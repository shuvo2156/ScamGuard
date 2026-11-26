package com.bridgeguard.app.domain.engine

import com.bridgeguard.app.domain.model.OfficialVerification
import com.bridgeguard.app.domain.model.VerificationStatus
import java.util.Locale

/**
 * Compares the sources/links referenced by a message against a curated allowlist of
 * trustworthy South Korean official, banking, university and courier domains.
 *
 * This performs a *domain-reputation* check only. It never fetches a page, never invents an
 * announcement, and always reports [OfficialVerification.liveVerificationPerformed] honestly.
 */
object OfficialSourceVerifier {

    data class UrlInfo(
        val raw: String,
        val host: String,
        val schemeIsHttps: Boolean,
        val isOfficialGoKr: Boolean,
        val isKnownOfficial: Boolean,
        val isKnownBank: Boolean,
        val isKnownUniversity: Boolean,
        val isKnownCourier: Boolean,
        val isShortener: Boolean,
        val isIpHost: Boolean,
        val isApk: Boolean
    )

    // Curated allowlists (host suffixes). Kept small and explicit on purpose.
    private val officialHosts = listOf(
        "go.kr", "gov.kr", "mil.kr", "ac.kr",           // government / military / academic TLDs
        "immigration.go.kr", "hikorea.go.kr", "gov.kr",
        "police.go.kr", "spo.go.kr", "scourt.go.kr", "kisa.or.kr", "fss.or.kr",
        "nts.go.kr", "mss.go.kr", "moj.go.kr", "kpostal.go.kr", "epost.go.kr"
    )
    private val bankHosts = listOf(
        "kbstar.com", "kb.com", "shinhan.com", "hanabank.com", "wooribank.com",
        "nhbank.com", "ibk.co.kr", "suplasbank.co.kr", "toss.im", "kakaobank.com", "samsungcard.com"
    )
    private val universityHosts = listOf("ac.kr", "ac.jp", "edu")
    private val courierHosts = listOf(
        "cjlogistics.com", "lotteglogis.com", "hanjin.co.kr", "epost.go.kr", "kpostal.go.kr", "dhl.com"
    )
    private val shortenerHosts = listOf(
        "bit.ly", "me2.do", "tinyurl.com", "t.co", "cutt.ly", "rb.gy", "vo.la",
        "kko.to", "goo.gl", "is.gd", "buff.ly", "ow.ly", "s.id", "rebrand.ly"
    )

    private val urlRegex = Regex(
        "(?i)\\b((?:https?://|www\\.)[^\\s]+|(?:[a-z0-9-]+\\.)+(?:com|net|org|kr|do|top|xyz|cc|app|me|info|site|online|club|vip|live|co|go|or|ac)(?:/[^\\s]*)?)"
    )

    fun extractUrls(text: String): List<UrlInfo> {
        val results = mutableListOf<UrlInfo>()
        for (m in urlRegex.findAll(text)) {
            val raw = m.value.trim().trimEnd('.', ',', ')', ']', '>')
            val host = hostOf(raw) ?: continue
            results.add(
                UrlInfo(
                    raw = raw,
                    host = host,
                    schemeIsHttps = raw.startsWith("https://", ignoreCase = true),
                    isOfficialGoKr = host.endsWith(".go.kr") || host == "go.kr" ||
                        host.endsWith(".gov.kr") || host == "gov.kr",
                    isKnownOfficial = matchesAny(host, officialHosts),
                    isKnownBank = matchesAny(host, bankHosts),
                    isKnownUniversity = matchesAny(host, universityHosts),
                    isKnownCourier = matchesAny(host, courierHosts),
                    isShortener = matchesAny(host, shortenerHosts),
                    isIpHost = host.matches(Regex("\\d{1,3}(\\.\\d{1,3}){3}")),
                    isApk = raw.contains(".apk", ignoreCase = true)
                )
            )
        }
        return results
    }

    /**
     * @param claimsOfficial whether the message text claims to represent an official body.
     * @param liveCheckAvailable whether the caller confirmed live internet access. We still do
     *        not fetch page content here; this only affects how honestly we phrase the summary.
     */
    fun verify(
        message: String,
        claimsOfficial: Boolean,
        liveCheckAvailable: Boolean = false
    ): OfficialVerification {
        val urls = extractUrls(message)
        val liveNote = if (liveCheckAvailable) {
            "Live content was not fetched; this is an automated domain check only."
        } else {
            "Live web verification could not be completed (no internet). Domain check only."
        }
        val liveNoteKo = if (liveCheckAvailable) {
            "실제 웹페이지 내용은 확인하지 않았으며, 자동 도메인 점검만 수행했습니다."
        } else {
            "인터넷이 없어 실시간 웹 검증을 완료할 수 없었습니다. 도메인 점검만 수행했습니다."
        }

        if (urls.isEmpty()) {
            return if (claimsOfficial) {
                OfficialVerification(
                    status = VerificationStatus.NO_LINK_PRESENT,
                    sourceNameEn = "Official source (no link in message)",
                    sourceNameKo = "공식 출처 (메시지에 링크 없음)",
                    sourceUrl = null,
                    summaryEn = "The message refers to an official process but includes no link. " +
                        "Check the matter yourself on the official website. $liveNote",
                    summaryKo = "메시지는 공식 절차를 언급하지만 링크가 없습니다. " +
                        "공식 웹사이트에서 직접 확인하세요. $liveNoteKo",
                    liveVerificationPerformed = false
                )
            } else {
                OfficialVerification(
                    status = VerificationStatus.NOT_APPLICABLE,
                    sourceNameEn = "No official source referenced",
                    sourceNameKo = "언급된 공식 출처 없음",
                    sourceUrl = null,
                    summaryEn = "This message does not reference an official service or link.",
                    summaryKo = "이 메시지는 공식 서비스나 링크를 언급하지 않습니다.",
                    liveVerificationPerformed = false
                )
            }
        }

        val officialMatch = urls.any {
            it.isOfficialGoKr || it.isKnownOfficial || it.isKnownBank ||
                it.isKnownUniversity || it.isKnownCourier
        }
        val suspicious = urls.any { it.isShortener || it.isIpHost || it.isApk }

        return when {
            suspicious && !officialMatch -> OfficialVerification(
                status = VerificationStatus.UNVERIFIED_DOMAIN,
                sourceNameEn = "Unverified / obfuscated link",
                sourceNameKo = "확인되지 않은 / 단축 링크",
                sourceUrl = urls.first().raw,
                summaryEn = "The message uses a shortened, IP-based, or app-download link that cannot " +
                    "be tied to a known official domain. $liveNote",
                summaryKo = "단축 URL, IP 주소, 또는 앱 다운로드 링크로 알려진 공식 도메인과 연결할 수 없습니다. $liveNoteKo",
                liveVerificationPerformed = false
            )

            claimsOfficial && officialMatch -> OfficialVerification(
                status = VerificationStatus.OFFICIAL_DOMAIN_MATCH,
                sourceNameEn = "Official domain detected",
                sourceNameKo = "공식 도메인 감지",
                sourceUrl = urls.firstOrNull { it.isOfficialGoKr || it.isKnownOfficial || it.isKnownBank || it.isKnownCourier }?.raw
                    ?: urls.first().raw,
                summaryEn = "A link points to a recognized official domain. This does not prove the " +
                    "message is genuine — verify the request through the official app/site. $liveNote",
                summaryKo = "알려진 공식 도메인의 링크가 있습니다. 다만 메시지가 진짜라는 증거는 아니므로 " +
                    "공식 앱/사이트에서 요청을 확인하세요. $liveNoteKo",
                liveVerificationPerformed = false
            )

            claimsOfficial -> OfficialVerification(
                status = VerificationStatus.NON_OFFICIAL_DOMAIN,
                sourceNameEn = "Non-official domain",
                sourceNameKo = "비공식 도메인",
                sourceUrl = urls.first().raw,
                summaryEn = "The message claims an official body but the link is NOT on an official " +
                    "domain (e.g. not .go.kr). Treat with strong suspicion. $liveNote",
                summaryKo = "공식 기관을 사칭하지만 링크가 공식 도메인(.go.kr 등)이 아닙니다. 강하게 의심하세요. $liveNoteKo",
                liveVerificationPerformed = false
            )

            else -> OfficialVerification(
                status = VerificationStatus.UNVERIFIED_DOMAIN,
                sourceNameEn = "Unrecognized domain",
                sourceNameKo = "알 수 없는 도메인",
                sourceUrl = urls.first().raw,
                summaryEn = "The link domain is not on any list we can verify. $liveNote",
                summaryKo = "링크 도메인이 확인 가능한 목록에 없습니다. $liveNoteKo",
                liveVerificationPerformed = false
            )
        }
    }

    private fun hostOf(raw: String): String? {
        var s = raw
        if (s.contains("://")) s = s.substringAfter("://")
        s = s.substringBefore('/').substringBefore('?')
        if (s.startsWith("www.")) s = s.removePrefix("www.")
        if (s.isEmpty() || s.contains(' ')) return null
        return s.lowercase(Locale.ROOT)
    }

    private fun matchesAny(host: String, list: List<String>): Boolean =
        list.any { host == it || host.endsWith(".$it") }
}