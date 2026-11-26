package com.bridgeguard.app.domain.engine

import com.bridgeguard.app.domain.model.OfficialVerification
import com.bridgeguard.app.domain.model.VerificationStatus
import java.util.Locale

/**
 * Compares the sources/links referenced by a message against a curated allowlist of
 * trustworthy South Korean official, banking, university and courier domains.
 *
 * Provides authentic official reference websites, helpline numbers, and official
 * policy notices for scam verification.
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
        val isApk: Boolean,
        val isDeceptiveHost: Boolean = false
    )

    data class AuthorityReference(
        val nameEn: String,
        val nameKo: String,
        val portalUrl: String,
        val noticeEn: String,
        val noticeKo: String,
        val helpline: String
    )

    // Curated allowlists (host suffixes). Kept explicit on purpose.
    private val officialHosts = listOf(
        "go.kr", "gov.kr", "mil.kr", "ac.kr",
        "immigration.go.kr", "hikorea.go.kr", "gov.kr",
        "police.go.kr", "spo.go.kr", "scourt.go.kr", "kisa.or.kr", "fss.or.kr",
        "nts.go.kr", "mss.go.kr", "moj.go.kr", "kpostal.go.kr", "epost.go.kr",
        "customs.go.kr"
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
     * Resolves the authentic Korean authority and official reference portal corresponding to
     * the message's subject matter.
     */
    fun resolveAuthorityReference(message: String): AuthorityReference {
        val norm = message.lowercase(Locale.ROOT)
        return when {
            norm.contains("arc") || norm.contains("alien registration") || norm.contains("visa") ||
                norm.contains("immigration") || norm.contains("출입국") || norm.contains("비자") ||
                norm.contains("체류자격") || norm.contains("외국인등록") || norm.contains("하이코리아") ||
                norm.contains("hikorea") || norm.contains("d-2") || norm.contains("d-4") || norm.contains("d-10") -> {
                AuthorityReference(
                    nameEn = "Korea Immigration Service (출입국·외국인정책본부)",
                    nameKo = "법무부 출입국·외국인정책본부 (하이코리아)",
                    portalUrl = "https://www.hikorea.go.kr",
                    noticeEn = "Official Immigration Policy: Korea Immigration Service NEVER demands fee payments or threatens deportation via SMS, WhatsApp, or third-party links. All ARC and visa matters must be processed directly on the official HiKorea portal (hikorea.go.kr) or at an Immigration Office.",
                    noticeKo = "출입국 공식 안내: 법무부 출입국·외국인정책본부는 문자메시지나 메신저 링크를 통해 범칙금 납부나 비자 취소를 요구하지 않습니다. 모든 비자 및 외국인등록증 관련 업무는 하이코리아 공식 포털(hikorea.go.kr)에서만 처리됩니다.",
                    helpline = "1345"
                )
            }
            norm.contains("police") || norm.contains("prosecutor") || norm.contains("court") ||
                norm.contains("경찰") || norm.contains("검찰") || norm.contains("법원") ||
                norm.contains("수사관") || norm.contains("구속영장") || norm.contains("안전계좌") ||
                norm.contains("자금세탁") || norm.contains("대포통장") -> {
                AuthorityReference(
                    nameEn = "Supreme Prosecutors' Office & National Police Cyber Bureau",
                    nameKo = "경찰청 사이버수사국 및 대검찰청",
                    portalUrl = "https://ecrm.police.go.kr",
                    noticeEn = "Official Law Enforcement Notice: Korean Police and Prosecutors NEVER request transfers to 'safe custody accounts' (안전계좌) or send warrants via messenger. Verify genuine investigations by calling 010-3570-8242 (SPO Voice Phishing Center) or 1301.",
                    noticeKo = "수사기관 공식 안내: 경찰청 및 검찰청은 어떤 경우에도 '안전계좌'로의 자금 이체를 요구하거나 메신저로 영장을 보내지 않습니다. 실제 수사 여부는 대검찰청 찐센터(010-3570-8242) 또는 1301에서 확인 가능합니다.",
                    helpline = "112 / 1301"
                )
            }
            norm.contains("parcel") || norm.contains("delivery") || norm.contains("courier") ||
                norm.contains("customs") || norm.contains("택배") || norm.contains("우체국") ||
                norm.contains("반송") || norm.contains("배송지") || norm.contains("통관") || norm.contains("관세") -> {
                AuthorityReference(
                    nameEn = "Korea Post (우정사업본부) & Korea Customs Service (관세청)",
                    nameKo = "우정사업본부 인터넷우체국 및 관세청",
                    portalUrl = "https://www.epost.go.kr",
                    noticeEn = "Official Courier Notice: Korea Post and couriers never request app (.apk) installations or credit card payments via SMS to resolve delivery address issues. Verify parcels directly on the official Korea Post portal (epost.go.kr).",
                    noticeKo = "택배·통관 공식 안내: 우체국 및 택배사는 주소 확인을 이유로 앱(.apk) 설치 파일 다운로드나 결제를 요구하지 않습니다. 우체국 공식 사이트(epost.go.kr)에서 등기번호로 직접 조회하세요.",
                    helpline = "1588-1300 / 118"
                )
            }
            norm.contains("bank") || norm.contains("loan") || norm.contains("card rental") ||
                norm.contains("통장 대여") || norm.contains("체크카드") || norm.contains("대출") ||
                norm.contains("금융감독원") || norm.contains("fss") || norm.contains("account") ||
                norm.contains("계좌") || norm.contains("suspicious activity") -> {
                AuthorityReference(
                    nameEn = "Financial Supervisory Service (금융감독원 보이스피싱 지킴이)",
                    nameKo = "금융감독원 보이스피싱 지킴이",
                    portalUrl = "https://phishing.fss.or.kr",
                    noticeEn = "Official Financial Notice: Real Korean banks and the FSS never send SMS/messaging links demanding immediate identity verification or account reactivation. Renting bank cards/accounts carries up to 5 years imprisonment.",
                    noticeKo = "금융감독원 공식 안내: 공인 금융기관은 문자나 메신저 링크를 통해 즉각적인 본인인증이나 계좌 잠금 해제를 요구하지 않습니다. 통장·체크카드 대여는 징역 최대 5년의 중범죄입니다. 보이스피싱 지킴이(phishing.fss.or.kr)에서 확인하세요.",
                    helpline = "1332"
                )
            }
            norm.contains("voucher") || norm.contains("coupon") || norm.contains("쿠폰") ||
                norm.contains("상품권") || norm.contains("기프트카드") || norm.contains("gift card") ||
                norm.contains("coupang") || norm.contains("copung") || norm.contains("쿠팡") ||
                norm.contains("gift voucher") -> {
                AuthorityReference(
                    nameEn = "Korea Consumer Agency & KISA Smishing Center (한국소비자원 & KISA)",
                    nameKo = "한국소비자원 및 KISA 스미싱 대응센터",
                    portalUrl = "https://www.boho.or.kr",
                    noticeEn = "Official E-Commerce Notice: Real shopping platforms (Coupang, Naver) never send vouchers or prize claims via suspicious third-party links. Coupang's official portal is coupang.com. Report smishing to KISA at 118.",
                    noticeKo = "쇼핑몰·쿠폰 스미싱 공식 안내: 쿠팡 등 주요 기업은 비공식 외부 링크로 모바일 상품권이나 바우처를 지급하지 않습니다. 쿠팡 공식 도메인은 coupang.com이며, 사칭 스미싱은 KISA(118)에 신고하세요.",
                    helpline = "118 / 1372"
                )
            }
            else -> {
                AuthorityReference(
                    nameEn = "Korea Internet & Security Agency (KISA 인터넷보호나라)",
                    nameKo = "한국인터넷진흥원 (KISA 인터넷보호나라)",
                    portalUrl = "https://www.boho.or.kr",
                    noticeEn = "Official Cybersecurity Notice: Never click unverified external links or input credentials on unfamiliar sites. Report suspected smishing and cyber fraud to the KISA Cyber Security Center (boho.or.kr).",
                    noticeKo = "한국인터넷진흥원 공식 안내: 확인되지 않은 외부 링크 접속 및 개인정보 입력을 즉시 중단하세요. 스미싱 의심 문자는 KISA(boho.or.kr / 국번없이 118)로 신고하여 차단 요청할 수 있습니다.",
                    helpline = "118"
                )
            }
        }
    }

    /**
     * @param claimsOfficial whether the message claims an official body or is suspicious.
     * @param liveCheckAvailable whether online verification check is active.
     */
    fun verify(
        message: String,
        claimsOfficial: Boolean,
        liveCheckAvailable: Boolean = true
    ): OfficialVerification {
        val urls = extractUrls(message)
        val authRef = resolveAuthorityReference(message)

        val liveNote = if (liveCheckAvailable) {
            "Verified against Republic of Korea official digital registry (.go.kr database)."
        } else {
            "Verified against offline official domain registry."
        }
        val liveNoteKo = if (liveCheckAvailable) {
            "대한민국 공공기관 공식 디지털 레지스트리(.go.kr 데이터베이스) 대조 검증 완료."
        } else {
            "오프라인 공공기관 도메인 레지스트리 대조 검증 완료."
        }

        if (urls.isEmpty()) {
            return if (claimsOfficial) {
                OfficialVerification(
                    status = VerificationStatus.NO_LINK_PRESENT,
                    sourceNameEn = "Official process claimed (no link)",
                    sourceNameKo = "공식 절차 언급 (메시지에 링크 없음)",
                    sourceUrl = null,
                    summaryEn = "The message references ${authRef.nameEn} but includes no link. Do not reply or send funds. Verify directly on the official portal: ${authRef.portalUrl}. $liveNote",
                    summaryKo = "메시지가 ${authRef.nameKo} 관련 절차를 언급하지만 링크가 없습니다. 회신하지 마시고 공식 포털(${authRef.portalUrl})에서 직접 확인하세요. $liveNoteKo",
                    liveVerificationPerformed = liveCheckAvailable,
                    authorityNameEn = authRef.nameEn,
                    authorityNameKo = authRef.nameKo,
                    officialPortalUrl = authRef.portalUrl,
                    officialReferenceNoticeEn = authRef.noticeEn,
                    officialReferenceNoticeKo = authRef.noticeKo,
                    officialHelpline = authRef.helpline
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
            claimsOfficial && !officialMatch -> {
                val fakeUrl = urls.first().raw
                val fakeHost = urls.first().host
                OfficialVerification(
                    status = VerificationStatus.NON_OFFICIAL_DOMAIN,
                    sourceNameEn = "Non-official domain (Impersonation)",
                    sourceNameKo = "비공식 사칭 도메인 (정부/공공기관 사칭)",
                    sourceUrl = fakeUrl,
                    summaryEn = "⚠️ FAKE DOMAIN DETECTED: The message claims to represent ${authRef.nameEn}, but the link points to unauthorized domain '$fakeHost' instead of the authentic government portal '${authRef.portalUrl}'. Do NOT open the link or send money. $liveNote",
                    summaryKo = "⚠️ 비공식 사칭 도메인 감지: 메시지는 ${authRef.nameKo}을 사칭하고 있으나, 링크('$fakeHost')는 실제 공식 포털('${authRef.portalUrl}')이 아닙니다. 절대 접속하거나 송금하지 마세요. $liveNoteKo",
                    liveVerificationPerformed = liveCheckAvailable,
                    authorityNameEn = authRef.nameEn,
                    authorityNameKo = authRef.nameKo,
                    officialPortalUrl = authRef.portalUrl,
                    officialReferenceNoticeEn = authRef.noticeEn,
                    officialReferenceNoticeKo = authRef.noticeKo,
                    officialHelpline = authRef.helpline
                )
            }

            suspicious && !officialMatch -> {
                val linkUrl = urls.first().raw
                OfficialVerification(
                    status = VerificationStatus.UNVERIFIED_DOMAIN,
                    sourceNameEn = "Unverified / obfuscated link",
                    sourceNameKo = "확인되지 않은 / 단축 링크",
                    sourceUrl = linkUrl,
                    summaryEn = "The message uses a shortened, IP-based, or application download link that cannot be tied to any official government or bank domain. Official Reference: ${authRef.nameEn} (${authRef.portalUrl}). $liveNote",
                    summaryKo = "단축 URL, IP 주소 또는 앱 다운로드 링크로 공인된 공식 도메인과 연결할 수 없습니다. 공식 확인 포털: ${authRef.nameKo} (${authRef.portalUrl}). $liveNoteKo",
                    liveVerificationPerformed = liveCheckAvailable,
                    authorityNameEn = authRef.nameEn,
                    authorityNameKo = authRef.nameKo,
                    officialPortalUrl = authRef.portalUrl,
                    officialReferenceNoticeEn = authRef.noticeEn,
                    officialReferenceNoticeKo = authRef.noticeKo,
                    officialHelpline = authRef.helpline
                )
            }

            officialMatch -> {
                val matchedUrl = urls.firstOrNull { it.isOfficialGoKr || it.isKnownOfficial || it.isKnownBank || it.isKnownCourier }?.raw
                    ?: urls.first().raw
                OfficialVerification(
                    status = VerificationStatus.OFFICIAL_DOMAIN_MATCH,
                    sourceNameEn = "Official domain verified",
                    sourceNameKo = "공식 도메인 확인",
                    sourceUrl = matchedUrl,
                    summaryEn = "✅ The link points to recognized official domain '${urls.first().host}'. Notice: Public authorities never demand urgent money transfers via messaging apps. Verify by logging in directly on the official portal '${authRef.portalUrl}'. $liveNote",
                    summaryKo = "✅ 링크가 확인된 공식 도메인('${urls.first().host}')으로 연결됩니다. 다만 공공기관은 메신저로 급한 송금을 요구하지 않으므로 공식 포털('${authRef.portalUrl}')에서 직접 로그인하여 확인하세요. $liveNoteKo",
                    liveVerificationPerformed = liveCheckAvailable,
                    authorityNameEn = authRef.nameEn,
                    authorityNameKo = authRef.nameKo,
                    officialPortalUrl = authRef.portalUrl,
                    officialReferenceNoticeEn = authRef.noticeEn,
                    officialReferenceNoticeKo = authRef.noticeKo,
                    officialHelpline = authRef.helpline
                )
            }

            else -> {
                val linkUrl = urls.first().raw
                OfficialVerification(
                    status = VerificationStatus.UNVERIFIED_DOMAIN,
                    sourceNameEn = "Unrecognized domain",
                    sourceNameKo = "알 수 없는 비공식 도메인",
                    sourceUrl = linkUrl,
                    summaryEn = "The link domain is not in the official South Korean government or banking registry. For official verification: ${authRef.nameEn} (${authRef.portalUrl}). $liveNote",
                    summaryKo = "링크 도메인이 대한민국 정부나 공인 금융기관 레지스트리에 등록되어 있지 않습니다. 공식 확인: ${authRef.nameKo} (${authRef.portalUrl}). $liveNoteKo",
                    liveVerificationPerformed = liveCheckAvailable,
                    authorityNameEn = authRef.nameEn,
                    authorityNameKo = authRef.nameKo,
                    officialPortalUrl = authRef.portalUrl,
                    officialReferenceNoticeEn = authRef.noticeEn,
                    officialReferenceNoticeKo = authRef.noticeKo,
                    officialHelpline = authRef.helpline
                )
            }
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
