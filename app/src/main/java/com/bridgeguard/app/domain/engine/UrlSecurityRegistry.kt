package com.bridgeguard.app.domain.engine

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.bridgeguard.app.domain.model.AnalysisResult
import com.bridgeguard.app.domain.model.EmergencyContact
import com.bridgeguard.app.domain.model.EngineSource
import com.bridgeguard.app.domain.model.InterceptedAlert
import com.bridgeguard.app.domain.model.MessageClassification
import com.bridgeguard.app.domain.model.ScamCategory
import com.bridgeguard.app.domain.model.ScamIndicator
import com.bridgeguard.app.domain.model.ScamRiskLevel
import com.bridgeguard.app.domain.model.StudentVisaCategory
import com.bridgeguard.app.domain.repository.AlertRepository
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale
import kotlin.math.min

enum class UrlSecurityVerdict(
    val titleEn: String,
    val titleKo: String
) {
    VERIFIED_SAFE("Verified Official Registry", "공식 보안 레지스트리 검증 완료"),
    UNVERIFIED_CAUTION("Unverified External Link", "미확인 외부 링크 주의"),
    BLOCKED_DANGEROUS("Dangerous Threat Blocked", "고위험 악성·사칭 링크 차단")
}

data class UrlInspectionResult(
    val originalUrl: String,
    val normalizedUrl: String,
    val resolvedUrl: String,
    val host: String,
    val resolvedHost: String,
    val verdict: UrlSecurityVerdict,
    val riskScore: Int,
    val registryCategory: String?,
    val authorityReference: OfficialSourceVerifier.AuthorityReference,
    val reasonsEn: List<String>,
    val reasonsKo: List<String>,
    val isRedirected: Boolean = false,
    val isShortener: Boolean = false,
    val isSpoofed: Boolean = false,
    val isApk: Boolean = false,
    val isIpHost: Boolean = false,
    val isHttpOnly: Boolean = false,
    val liveChecked: Boolean = false
)

/**
 * Real-time URL security registry and link interceptor.
 *
 * Validates every incoming or tapped link against:
 * 1. BridgeGuard's South Korean & platform official domain registry ([OfficialSourceVerifier]).
 * 2. Brand impersonation, Levenshtein typosquatting, punycode/IDN homographs, and `@` userinfo spoofs.
 * 3. High-risk payload indicators (.apk/.exe downloads, raw IP hosts, shorteners, smishing TLDs).
 * 4. Optional live HTTP HEAD redirect resolution (up to 3 hops, never downloading body) to uncover
 *    hidden final destinations before allowing the link to open in an external browser.
 */
object UrlSecurityRegistry {

    private val protectedBrands = listOf(
        "hikorea" to "hikorea.go.kr",
        "immigration" to "immigration.go.kr",
        "visa" to "visa.go.kr",
        "hometax" to "hometax.go.kr",
        "epost" to "epost.go.kr",
        "kpost" to "epost.go.kr",
        "cjlogistics" to "cjlogistics.com",
        "coupang" to "coupang.com",
        "copung" to "coupang.com",
        "kbstar" to "kbstar.com",
        "shinhan" to "shinhan.com",
        "hanabank" to "hanabank.com",
        "wooribank" to "wooribank.com",
        "nhbank" to "nhbank.com",
        "kakaobank" to "kakaobank.com",
        "kakaopay" to "kakao.com",
        "naver" to "naver.com",
        "work24" to "work24.go.kr",
        "worknet" to "work24.go.kr",
        "police" to "police.go.kr"
    )

    private val highRiskExtensions = listOf(
        ".apk", ".exe", ".msi", ".dmg", ".scr", ".bat", ".cmd", ".jar", ".vbs"
    )

    private val riskyTlds = setOf(
        "xyz", "top", "click", "loan", "club", "vip", "icu", "buzz",
        "work", "cam", "rest", "shop", "site", "online", "tk", "ml",
        "ga", "cf", "gq", "info"
    )

    private val lureKeywords = listOf(
        "verify", "login", "signin", "auth", "arc", "fine", "penalty", "fee",
        "refund", "voucher", "coupon", "suspend", "unlock", "update", "confirm",
        "kakaopay", "otp", "customs", "parcel", "delivery"
    )

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('.', ',', ')', ']', '>')
        if (trimmed.isEmpty()) return trimmed
        return if (trimmed.contains("://")) trimmed else "https://$trimmed"
    }

    /**
     * Fast, deterministic on-device URL check against the secure registry and threat heuristics.
     */
    fun inspectOnDevice(rawUrl: String): UrlInspectionResult {
        val normalized = normalizeUrl(rawUrl)
        val authRef = OfficialSourceVerifier.resolveAuthorityReference(normalized)
        val reasonsEn = mutableListOf<String>()
        val reasonsKo = mutableListOf<String>()

        val lower = normalized.lowercase(Locale.ROOT)
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            reasonsEn.add("Unsupported or potentially unsafe non-web URI scheme.")
            reasonsKo.add("안전하지 않거나 허용되지 않은 비표준 URI 스킴입니다.")
            return UrlInspectionResult(
                originalUrl = rawUrl,
                normalizedUrl = normalized,
                resolvedUrl = normalized,
                host = "",
                resolvedHost = "",
                verdict = UrlSecurityVerdict.BLOCKED_DANGEROUS,
                riskScore = 95,
                registryCategory = null,
                authorityReference = authRef,
                reasonsEn = reasonsEn,
                reasonsKo = reasonsKo
            )
        }

        val parsed = runCatching { URI(normalized) }.getOrNull()
        val rawAuthority = parsed?.rawAuthority.orEmpty()
        val hasUserInfoSpoof = rawAuthority.contains("@")
        val host = (parsed?.host ?: extractFallbackHost(normalized)).lowercase(Locale.ROOT)
            .removePrefix("www.")
        val port = parsed?.port ?: -1

        val isHttpOnly = lower.startsWith("http://")
        val isIpHost = host.matches(Regex("\\d{1,3}(\\.\\d{1,3}){3}")) || host.contains(":")
        val isPunycode = host.split('.').any { it.startsWith("xn--") }
        val isApk = highRiskExtensions.any { lower.substringBefore('?').endsWith(it) || lower.contains("$it?") || lower.contains(".apk") }
        val isShortener = OfficialSourceVerifier.isShortenerHost(host)
        val registryCategory = if (!hasUserInfoSpoof && host.isNotBlank()) {
            OfficialSourceVerifier.registryCategoryForHost(host)
        } else {
            null
        }

        var score = 0
        var isSpoofed = false

        if (hasUserInfoSpoof) {
            score += 60
            isSpoofed = true
            reasonsEn.add("Deceptive '@' authority syntax detected — hides the true destination host '$host'.")
            reasonsKo.add("URL에 '@' 위장 문법이 포함되어 실제 접속 서버('$host')를 속이고 있습니다.")
        }

        if (isPunycode) {
            score += 45
            isSpoofed = true
            reasonsEn.add("Internationalized Punycode domain ('xn--') detected — possible homograph lookalike attack.")
            reasonsKo.add("퓨니코드('xn--') 위장 도메인이 감지되었습니다 — 유사 문자 사칭 피싱 위험.")
        }

        if (isIpHost) {
            score += 55
            reasonsEn.add("Raw IP address host ('$host') instead of a registered domain name.")
            reasonsKo.add("공식 도메인 대신 숫자 IP 주소('$host')로 직접 연결을 시도합니다.")
        }

        if (isApk) {
            score += 65
            reasonsEn.add("Direct executable/Android installer (.apk) download detected — high malware/smishing risk.")
            reasonsKo.add("외부 안드로이드 설치 파일(.apk) 또는 실행 파일 직접 다운로드 링크입니다 — 악성앱 감염 고위험.")
        }

        if (registryCategory == null && host.isNotBlank()) {
            val primaryLabel = host.substringBefore('.')
            for ((keyword, realDomain) in protectedBrands) {
                if (host.contains(keyword) && !host.endsWith(".$realDomain") && host != realDomain) {
                    score += 55
                    isSpoofed = true
                    reasonsEn.add("Impersonation alert: '$host' mimics official '$realDomain' without matching the verified registry.")
                    reasonsKo.add("기관·브랜드 사칭 감지: '$host'는 공식 '$realDomain' 레지스트리와 일치하지 않는 가짜 도메인입니다.")
                    break
                }
                if (primaryLabel.length >= 5 && keyword.length >= 5 && levenshtein(primaryLabel, keyword) in 1..2) {
                    score += 50
                    isSpoofed = true
                    reasonsEn.add("Typosquatting alert: '$host' closely resembles official '$realDomain'.")
                    reasonsKo.add("오타 위장(타이포스쿼팅) 감지: '$host'는 공식 '$realDomain'과 철자가 교묘히 비슷합니다.")
                    break
                }
            }
        }

        if (isShortener) {
            score += 30
            reasonsEn.add("URL shortener ('$host') obscures the final destination website.")
            reasonsKo.add("단축 URL('$host')은 실제 최종 목적지 주소를 숨깁니다.")
        }

        val tld = host.substringAfterLast('.', "")
        val pathAndQuery = ((parsed?.rawPath ?: "") + " " + (parsed?.rawQuery ?: "")).lowercase(Locale.ROOT)
        val hasLurePath = lureKeywords.any { pathAndQuery.contains(it) }

        if (registryCategory == null && tld in riskyTlds) {
            score += if (hasLurePath) 35 else 20
            reasonsEn.add("Uses high-risk or frequently abused TLD '.$tld'.")
            reasonsKo.add("스미싱·피싱에 자주 악용되는 비공식 도메인 확장자('.$tld')를 사용합니다.")
        }

        if (registryCategory == null && hasLurePath) {
            score += 18
            reasonsEn.add("Link path/query contains credential, payment, or visa/customs lure terms.")
            reasonsKo.add("URL 경로에 본인인증·결제·비자·통관 등을 유도하는 피싱 키워드가 포함되어 있습니다.")
        }

        if (isHttpOnly) {
            score += 15
            reasonsEn.add("Unencrypted HTTP connection (no HTTPS/TLS protection).")
            reasonsKo.add("암호화되지 않은 HTTP 연결입니다 (HTTPS 보안 인증 없음).")
        }

        if (port != -1 && port != 80 && port != 443) {
            score += 20
            reasonsEn.add("Non-standard network port (:$port) detected.")
            reasonsKo.add("비표준 네트워크 포트(:$port) 접속을 시도합니다.")
        }

        if (registryCategory != null && score == 0) {
            reasonsEn.add("Domain '$host' matched BridgeGuard's verified registry ($registryCategory).")
            reasonsKo.add("도메인 '$host'이(가) BridgeGuard 공식 보안 레지스트리($registryCategory)와 일치합니다.")
        } else if (registryCategory != null && isHttpOnly) {
            reasonsEn.add("Domain '$host' belongs to $registryCategory, but uses unencrypted HTTP.")
            reasonsKo.add("도메인 '$host'은(는) $registryCategory 소속이나 암호화되지 않은 HTTP를 사용 중입니다.")
        } else if (registryCategory == null && reasonsEn.isEmpty()) {
            score = 25
            reasonsEn.add("Domain '$host' is NOT listed in BridgeGuard's verified official/bank/courier registry.")
            reasonsKo.add("도메인 '$host'은(는) BridgeGuard 공식 기관·금융·택배 보안 레지스트리에 등록되어 있지 않습니다.")
        }

        val finalScore = score.coerceIn(0, 100)
        val verdict = when {
            isSpoofed || isApk || isIpHost || finalScore >= 55 -> UrlSecurityVerdict.BLOCKED_DANGEROUS
            registryCategory != null && !isHttpOnly -> UrlSecurityVerdict.VERIFIED_SAFE
            else -> UrlSecurityVerdict.UNVERIFIED_CAUTION
        }

        return UrlInspectionResult(
            originalUrl = rawUrl,
            normalizedUrl = normalized,
            resolvedUrl = normalized,
            host = host,
            resolvedHost = host,
            verdict = verdict,
            riskScore = finalScore,
            registryCategory = registryCategory,
            authorityReference = authRef,
            reasonsEn = reasonsEn,
            reasonsKo = reasonsKo,
            isRedirected = false,
            isShortener = isShortener,
            isSpoofed = isSpoofed,
            isApk = isApk,
            isIpHost = isIpHost,
            isHttpOnly = isHttpOnly,
            liveChecked = false
        )
    }

    /**
     * Real-time inspection suitable for calling on [kotlinx.coroutines.Dispatchers.IO].
     * Traces up to 3 HTTP HEAD redirects for shorteners or unverified links so hidden targets
     * are evaluated against the secure registry before opening.
     */
    fun inspectRealTime(rawUrl: String): UrlInspectionResult {
        val initial = inspectOnDevice(rawUrl)
        if (initial.verdict == UrlSecurityVerdict.BLOCKED_DANGEROUS ||
            (initial.verdict == UrlSecurityVerdict.VERIFIED_SAFE && !initial.isShortener)
        ) {
            return initial
        }

        val resolved = resolveRedirectsHeadOnly(initial.normalizedUrl)
        if (resolved == null || resolved == initial.normalizedUrl) {
            return initial.copy(liveChecked = resolved != null)
        }

        val destResult = inspectOnDevice(resolved)
        val combinedReasonsEn = mutableListOf<String>().apply {
            add("Redirect traced: '${initial.host}' -> '${destResult.host}'.")
            addAll(destResult.reasonsEn)
        }
        val combinedReasonsKo = mutableListOf<String>().apply {
            add("실시간 리디렉션 추적: '${initial.host}' → '${destResult.host}'")
            addAll(destResult.reasonsKo)
        }

        return destResult.copy(
            originalUrl = rawUrl,
            normalizedUrl = initial.normalizedUrl,
            resolvedUrl = resolved,
            host = initial.host,
            resolvedHost = destResult.host,
            isRedirected = true,
            isShortener = initial.isShortener || destResult.isShortener,
            reasonsEn = combinedReasonsEn,
            reasonsKo = combinedReasonsKo,
            liveChecked = true
        )
    }

    /**
     * Records an intercepted link inspection in [AlertRepository] for auditability.
     */
    fun recordLinkCheck(result: UrlInspectionResult, sourceLabel: String = "Link Guard") {
        val classification = when (result.verdict) {
            UrlSecurityVerdict.VERIFIED_SAFE -> MessageClassification.LEGITIMATE
            UrlSecurityVerdict.UNVERIFIED_CAUTION -> MessageClassification.SUSPICIOUS
            UrlSecurityVerdict.BLOCKED_DANGEROUS -> MessageClassification.SCAM
        }
        val riskLevel = when {
            result.riskScore >= 70 -> ScamRiskLevel.CRITICAL
            result.riskScore >= 45 -> ScamRiskLevel.HIGH
            result.riskScore >= 20 -> ScamRiskLevel.MEDIUM
            else -> ScamRiskLevel.LOW
        }
        val category = if (result.verdict == UrlSecurityVerdict.VERIFIED_SAFE) {
            ScamCategory.NONE
        } else {
            ScamCategory.PHISHING_CREDENTIAL
        }
        val indicators = buildList {
            if (result.isSpoofed) {
                add(
                    ScamIndicator(
                        id = "SIG_LINK_SPOOF",
                        titleEn = "Spoofed Domain",
                        titleKo = "사칭 도메인",
                        explanationEn = "Domain '${result.resolvedHost}' mimics an official registry domain.",
                        explanationKo = "도메인 '${result.resolvedHost}'이(가) 공식 기관·브랜드를 사칭합니다.",
                        weight = 50,
                        category = category
                    )
                )
            }
            if (result.isApk) {
                add(
                    ScamIndicator(
                        id = "SIG_LINK_APK",
                        titleEn = "Executable / APK Link",
                        titleKo = "악성 파일 다운로드 링크",
                        explanationEn = "Direct installer/executable link detected at '${result.resolvedUrl}'.",
                        explanationKo = "'${result.resolvedUrl}'에서 실행·설치 파일(.apk) 다운로드를 유도합니다.",
                        weight = 65,
                        category = category
                    )
                )
            }
            if (result.isShortener) {
                add(
                    ScamIndicator(
                        id = "SIG_SHORT_LINK",
                        titleEn = "URL Shortener",
                        titleKo = "단축 URL",
                        explanationEn = "Shortened domain '${result.host}' masks the real destination.",
                        explanationKo = "단축 도메인 '${result.host}'이(가) 실제 목적지를 가립니다.",
                        weight = 30,
                        category = category
                    )
                )
            }
            if (result.isIpHost) {
                add(
                    ScamIndicator(
                        id = "SIG_IP_HOST",
                        titleEn = "Raw IP Host",
                        titleKo = "IP 주소 링크",
                        explanationEn = "Raw IP address host '${result.host}' detected.",
                        explanationKo = "공식 도메인 대신 숫자 IP 주소('${result.host}')를 사용합니다.",
                        weight = 55,
                        category = category
                    )
                )
            }
        }
        val analysis = AnalysisResult(
            rawMessage = result.resolvedUrl,
            classification = classification,
            riskLevel = riskLevel,
            riskScore = result.riskScore,
            primaryCategory = category,
            intentEn = if (result.verdict == UrlSecurityVerdict.VERIFIED_SAFE)
                "Verified link matching BridgeGuard's secure domain registry."
            else
                "Incoming link intercepted and checked against BridgeGuard's secure domain registry.",
            intentKo = if (result.verdict == UrlSecurityVerdict.VERIFIED_SAFE)
                "BridgeGuard 공식 보안 레지스트리 검증을 통과한 안전 링크입니다."
            else
                "수신된 링크를 열기 전 실시간 보안 레지스트리로 검사했습니다.",
            requestedActionEn = "Inspect destination domain before opening in an external browser.",
            requestedActionKo = "외부 브라우저로 열기 전 실제 연결 도메인을 확인하세요.",
            matchedIndicators = indicators,
            reasonsEn = result.reasonsEn,
            reasonsKo = result.reasonsKo,
            adviceEn = listOf(
                if (result.verdict == UrlSecurityVerdict.BLOCKED_DANGEROUS)
                    "Do NOT open this link. Use the verified official portal (${result.authorityReference.portalUrl}) instead."
                else
                    "Always verify you are on an official .go.kr or bank domain before entering personal details."
            ),
            adviceKo = listOf(
                if (result.verdict == UrlSecurityVerdict.BLOCKED_DANGEROUS)
                    "절대 이 링크를 열지 마세요. 공식 포털(${result.authorityReference.portalUrl})을 직접 이용하세요."
                else
                    "개인정보 입력 전 반드시 공식 .go.kr 또는 공인 은행 도메인인지 확인하세요."
            ),
            officialVerification = OfficialSourceVerifier.verify(
                message = result.resolvedUrl,
                claimsOfficial = result.isSpoofed,
                category = category,
                liveCheckAvailable = result.liveChecked
            ),
            emergencyContacts = if (result.verdict == UrlSecurityVerdict.BLOCKED_DANGEROUS) {
                listOf(
                    EmergencyContact.KISA_CYBER,
                    EmergencyContact.POLICE,
                    EmergencyContact.FINANCIAL_SUPERVISORY_SERVICE
                )
            } else {
                emptyList()
            },
            engineSource = EngineSource.OFFLINE_RULES
        )
        AlertRepository.recordScan(
            InterceptedAlert(
                packageName = "com.bridgeguard.linkguard",
                appName = sourceLabel,
                sender = result.resolvedHost.ifBlank { result.host.ifBlank { "URL" } },
                originalMessage = result.resolvedUrl,
                analysisResult = analysis
            )
        )
    }

    /**
     * Opens a vetted URL in an external browser, explicitly excluding BridgeGuard itself
     * so `ACTION_VIEW` intent interception never loops back into BridgeGuard.
     */
    fun openInExternalBrowser(context: Context, rawUrl: String): Boolean {
        val normalized = normalizeUrl(rawUrl)
        val uri = runCatching { Uri.parse(normalized) }.getOrNull() ?: return false
        val baseIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val pm = context.packageManager
        val resolvedList = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(baseIntent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(baseIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        val externalCandidates = resolvedList
            .mapNotNull { it.activityInfo }
            .filter { it.packageName != context.packageName && it.exported }

        if (externalCandidates.isEmpty()) {
            return false
        }

        // Prefer common dedicated browsers if installed, else first non-BridgeGuard handler
        val preferredPackages = listOf(
            "com.android.chrome",
            "com.sec.android.app.sbrowser",
            "org.mozilla.firefox",
            "com.microsoft.emmx",
            "com.opera.browser"
        )
        val chosen = externalCandidates.firstOrNull { it.packageName in preferredPackages }
            ?: externalCandidates.first()

        val targetedIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            setClassName(chosen.packageName, chosen.name)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching {
            context.startActivity(targetedIntent)
            true
        }.getOrElse {
            false
        }
    }

    private fun resolveRedirectsHeadOnly(startUrl: String, maxHops: Int = 3): String? {
        var current = startUrl
        return runCatching {
            repeat(maxHops) {
                val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                    requestMethod = "HEAD"
                    instanceFollowRedirects = false
                    connectTimeout = 2500
                    readTimeout = 2500
                    setRequestProperty("User-Agent", "BridgeGuard-LinkGuard/2.0")
                }
                val code = try {
                    conn.responseCode
                } finally {
                    conn.disconnect()
                }
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")?.trim()
                    if (location.isNullOrBlank()) return current
                    current = URL(URL(current), location).toString()
                } else {
                    return current
                }
            }
            current
        }.getOrNull()
    }

    private fun extractFallbackHost(url: String): String {
        var s = url.substringAfter("://", url)
        if (s.contains('@')) s = s.substringAfterLast('@')
        return s.substringBefore('/').substringBefore('?').substringBefore(':')
    }

    private fun levenshtein(a: String, b: String): Int {
        val dp = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) dp[i][0] = i
        for (j in 0..b.length) dp[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[i][j] = min(min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost)
            }
        }
        return dp[a.length][b.length]
    }
}
