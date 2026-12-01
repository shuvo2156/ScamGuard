package com.bridgeguard.app.domain.engine

import com.bridgeguard.app.domain.model.OfficialResourceLink
import com.bridgeguard.app.domain.model.OfficialVerification
import com.bridgeguard.app.domain.model.ScamCategory
import com.bridgeguard.app.domain.model.VerificationStatus
import java.util.Locale

/**
 * Compares the sources/links referenced by a message against a curated allowlist of
 * trustworthy South Korean official, banking, employment, university and courier domains.
 *
 * Provides category-specific verification guidance, helpline numbers, and live official
 * website links so users can verify job offers, visa/immigration claims, parcel notices,
 * bank alerts, and government notices directly.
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
        val helpline: String,
        val links: List<OfficialResourceLink> = emptyList(),
        val checklistEn: List<String> = emptyList(),
        val checklistKo: List<String> = emptyList()
    )

    // Curated allowlists (host suffixes). Kept explicit on purpose.
    private val officialHosts = listOf(
        "go.kr", "gov.kr", "mil.kr", "ac.kr",
        "immigration.go.kr", "hikorea.go.kr", "visa.go.kr",
        "police.go.kr", "spo.go.kr", "scourt.go.kr", "kisa.or.kr", "boho.or.kr",
        "fss.or.kr", "payinfo.or.kr", "kofiu.go.kr",
        "nts.go.kr", "hometax.go.kr", "mss.go.kr", "moj.go.kr",
        "work24.go.kr", "work.go.kr", "moel.go.kr", "eps.go.kr",
        "kpostal.go.kr", "epost.go.kr", "customs.go.kr",
        "studyinkorea.go.kr", "iros.go.kr", "molit.go.kr", "klac.or.kr", "kca.go.kr"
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
        "kko.to", "goo.gl", "is.gd", "buff.ly", "ow.ly", "s.id", "rebrand.ly",
        "han.gl", "url.kr", "zrr.kr"
    )
    private val trustedPlatformHosts = listOf(
        "naver.com", "kakao.com", "daum.net", "coupang.com",
        "google.com", "android.com", "apple.com", "github.com",
        "wikipedia.org", "youtube.com"
    )

    fun registryCategoryForHost(host: String): String? {
        val h = host.lowercase(Locale.ROOT)
        return when {
            h.endsWith(".go.kr") || h == "go.kr" || h.endsWith(".gov.kr") || h == "gov.kr" ->
                "Republic of Korea Government (.go.kr)"
            matchesAny(h, officialHosts) -> "Korean Public Authority Registry"
            matchesAny(h, bankHosts) -> "Verified Korean Bank / Finance"
            matchesAny(h, universityHosts) -> "Verified Academic Institution"
            matchesAny(h, courierHosts) -> "Verified Courier / Logistics"
            matchesAny(h, trustedPlatformHosts) -> "Verified Major Platform"
            else -> null
        }
    }

    fun isShortenerHost(host: String): Boolean = matchesAny(host.lowercase(Locale.ROOT), shortenerHosts)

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
     * Resolves the authentic Korean authority, live official portals, and verification checklist
     * corresponding to the scam category and message subject matter.
     */
    fun resolveAuthorityReference(
        message: String,
        category: ScamCategory? = null
    ): AuthorityReference {
        val norm = message.lowercase(Locale.ROOT)
        val resolvedCategory = when {
            category != null &&
                category != ScamCategory.NONE &&
                category != ScamCategory.OTHER_SUSPICIOUS &&
                category != ScamCategory.GENERAL_SUSPICIOUS -> category
            else -> inferTopicCategory(norm)
        }

        return when (resolvedCategory) {
            ScamCategory.JOB_EMPLOYMENT,
            ScamCategory.ILLEGAL_PART_TIME_JOB -> jobAuthorityReference()

            ScamCategory.IMMIGRATION_VISA -> immigrationAuthorityReference()

            ScamCategory.DELIVERY_PARCEL,
            ScamCategory.DELIVERY_CUSTOMS_SMISHING -> parcelAuthorityReference()

            ScamCategory.BANKING_FINANCIAL,
            ScamCategory.FINANCIAL_LOAN -> bankingAuthorityReference()

            ScamCategory.GOVERNMENT_IMPERSONATION -> {
                if (norm.contains("국세청") || norm.contains("hometax") || norm.contains("tax") || norm.contains("연말정산")) {
                    taxAndGovAuthorityReference()
                } else {
                    lawEnforcementAuthorityReference()
                }
            }

            ScamCategory.UNIVERSITY_TUITION -> universityAuthorityReference()

            ScamCategory.HOUSING_RENTAL -> housingAuthorityReference()

            ScamCategory.INVESTMENT_CRYPTO -> investmentAuthorityReference()

            ScamCategory.PHISHING_CREDENTIAL,
            ScamCategory.MESSENGER_PHISHING,
            ScamCategory.ROMANCE_SOCIAL_ENGINEERING,
            ScamCategory.OTHER_SUSPICIOUS,
            ScamCategory.GENERAL_SUSPICIOUS,
            ScamCategory.NONE -> phishingOrGeneralAuthorityReference(norm)
        }
    }

    private fun inferTopicCategory(norm: String): ScamCategory = when {
        norm.contains("arc") || norm.contains("alien registration") || norm.contains("visa") ||
            norm.contains("immigration") || norm.contains("출입국") || norm.contains("비자") ||
            norm.contains("체류자격") || norm.contains("외국인등록") || norm.contains("하이코리아") ||
            norm.contains("hikorea") || norm.contains("d-2") || norm.contains("d-4") || norm.contains("d-10") -> {
            if (norm.contains("job") || norm.contains("알바") || norm.contains("아르바이트") ||
                norm.contains("hiring") || norm.contains("sponsorship") || norm.contains("구인")
            ) {
                ScamCategory.JOB_EMPLOYMENT
            } else {
                ScamCategory.IMMIGRATION_VISA
            }
        }
        norm.contains("job") || norm.contains("알바") || norm.contains("아르바이트") ||
            norm.contains("hiring") || norm.contains("recruit") || norm.contains("구인") ||
            norm.contains("채용") || norm.contains("part-time") || norm.contains("part time") ||
            norm.contains("통장 대여") || norm.contains("체크카드 대여") || norm.contains("수거책") -> ScamCategory.JOB_EMPLOYMENT
        norm.contains("parcel") || norm.contains("delivery") || norm.contains("courier") ||
            norm.contains("customs") || norm.contains("택배") || norm.contains("우체국") ||
            norm.contains("반송") || norm.contains("배송") || norm.contains("통관") || norm.contains("관세") -> ScamCategory.DELIVERY_PARCEL
        norm.contains("police") || norm.contains("prosecutor") || norm.contains("court") ||
            norm.contains("경찰") || norm.contains("검찰") || norm.contains("법원") ||
            norm.contains("국세청") || norm.contains("hometax") || norm.contains("tax refund") ||
            norm.contains("안전계좌") || norm.contains("대포통장") -> ScamCategory.GOVERNMENT_IMPERSONATION
        norm.contains("bank") || norm.contains("loan") || norm.contains("대출") ||
            norm.contains("금융감독원") || norm.contains("fss") || norm.contains("account") ||
            norm.contains("계좌") || norm.contains("은행") -> ScamCategory.BANKING_FINANCIAL
        norm.contains("tuition") || norm.contains("등록금") || norm.contains("scholarship") ||
            norm.contains("장학금") || norm.contains("university") -> ScamCategory.UNIVERSITY_TUITION
        norm.contains("rent") || norm.contains("rental") || norm.contains("lease") ||
            norm.contains("보증금") || norm.contains("월세") || norm.contains("전세") -> ScamCategory.HOUSING_RENTAL
        norm.contains("crypto") || norm.contains("bitcoin") || norm.contains("invest") ||
            norm.contains("투자") || norm.contains("코인") -> ScamCategory.INVESTMENT_CRYPTO
        else -> ScamCategory.OTHER_SUSPICIOUS
    }

    private fun jobAuthorityReference() = AuthorityReference(
        nameEn = "Employment24 (Worknet) & Ministry of Employment and Labor",
        nameKo = "고용24(워크넷) · 고용노동부 및 하이코리아",
        portalUrl = "https://www.work24.go.kr",
        noticeEn = "Official Job Verification: Check registered Korean employers on Employment24 (work24.go.kr) and labor rules on MOEL (moel.go.kr). International students (D-2/D-4) must obtain a Part-Time Work Permit via HiKorea before starting work, and never lend bank cards or pay upfront visa sponsorship fees.",
        noticeKo = "구인·취업 공식 확인: 고용24(work24.go.kr)에서 정상 등록 사업장 여부를 확인하고, 유학생(D-2/D-4)은 하이코리아(hikorea.go.kr)에서 시간제취업 허가를 먼저 받아야 합니다. 통장·체크카드 대여나 선입금 요구는 100% 불법·사기입니다.",
        helpline = "1350 / 1345",
        links = listOf(
            OfficialResourceLink(
                labelEn = "Employment24 (Work24) — Official Job Portal",
                labelKo = "고용24 (Work24) — 정부 공식 채용 포털",
                url = "https://www.work24.go.kr",
                descriptionEn = "Verify legitimate Korean employers & registered job postings",
                descriptionKo = "국내 정상 등록 사업장 및 공식 채용 공고 확인"
            ),
            OfficialResourceLink(
                labelEn = "Ministry of Employment & Labor (MOEL)",
                labelKo = "고용노동부 공식 홈페이지",
                url = "https://www.moel.go.kr",
                descriptionEn = "Check labor rights, minimum wage & report illegal recruiters",
                descriptionKo = "근로기준법, 최저임금 확인 및 불법 알선 신고"
            ),
            OfficialResourceLink(
                labelEn = "HiKorea — Student Part-Time Work Permit",
                labelKo = "하이코리아 — 유학생 시간제취업 허가",
                url = "https://www.hikorea.go.kr",
                descriptionEn = "Confirm your visa work eligibility & register part-time permits",
                descriptionKo = "비자별 취업 가능 여부 확인 및 시간제취업 신고"
            )
        ),
        checklistEn = listOf(
            "Search the company name and business number on Employment24 (work24.go.kr).",
            "Confirm D-2 / D-4 / D-10 work permit rules on HiKorea (hikorea.go.kr) or call 1345.",
            "Reject any offer requiring bank card rental, cash courier work, or upfront sponsorship fees."
        ),
        checklistKo = listOf(
            "고용24(work24.go.kr)에서 업체명과 실제 채용 공고 등록 여부를 확인하세요.",
            "D-2·D-4·D-10 비자의 취업 허가 요건을 하이코리아(hikorea.go.kr) 또는 1345에서 확인하세요.",
            "통장·체크카드 대여, 현금 전달, 비자 스폰서 선입금을 요구하면 즉시 거절하세요."
        )
    )

    private fun immigrationAuthorityReference() = AuthorityReference(
        nameEn = "Korea Immigration Service (HiKorea & Visa Portal)",
        nameKo = "법무부 출입국·외국인정책본부 (하이코리아 · 비자포털)",
        portalUrl = "https://www.hikorea.go.kr",
        noticeEn = "Official Immigration Policy: Korea Immigration Service NEVER demands fines, ARC delivery fees, or threatens deportation via SMS, WhatsApp, or non-.go.kr links. Check your status directly on HiKorea or Korea Visa Portal.",
        noticeKo = "출입국 공식 안내: 법무부 출입국·외국인정책본부는 문자나 메신저 링크로 범칙금 납부, 외국인등록증 배송료, 강제출국 경고를 보내지 않습니다. 체류 및 비자 상태는 반드시 하이코리아 또는 비자포털에서 직접 확인하세요.",
        helpline = "1345",
        links = listOf(
            OfficialResourceLink(
                labelEn = "HiKorea — Official E-Gov Immigration Portal",
                labelKo = "하이코리아 (HiKorea) — 공식 전자민원 포털",
                url = "https://www.hikorea.go.kr",
                descriptionEn = "Verify ARC status, visa extensions & e-application notices",
                descriptionKo = "외국인등록증(ARC), 체류기간 연장 및 민원 결과 직접 조회"
            ),
            OfficialResourceLink(
                labelEn = "Korea Visa Portal (visa.go.kr)",
                labelKo = "대한민국 비자포털 (visa.go.kr)",
                url = "https://www.visa.go.kr",
                descriptionEn = "Verify visa issuance status and official visa requirements",
                descriptionKo = "비자 발급 진행 상황 및 공식 체류자격 안내 확인"
            ),
            OfficialResourceLink(
                labelEn = "Korea Immigration Service (immigration.go.kr)",
                labelKo = "출입국·외국인정책본부 공식 사이트",
                url = "https://www.immigration.go.kr",
                descriptionEn = "Official notices, regional office contacts & legal policies",
                descriptionKo = "법무부 출입국 공식 공지 및 관할 출입국사무소 안내"
            )
        ),
        checklistEn = listOf(
            "Open hikorea.go.kr or visa.go.kr directly in your browser (never click SMS links).",
            "Call 1345 (Immigration Contact Center, multilingual) to verify any claimed fine or ARC issue.",
            "Confirm the domain ends strictly with .go.kr before entering any passport or ARC number."
        ),
        checklistKo = listOf(
            "문자 링크를 누르지 말고 브라우저에 hikorea.go.kr 또는 visa.go.kr을 직접 입력해 확인하세요.",
            "외국인등록증 정지나 범칙금 안내가 오면 1345(외국인종합안내센터)로 전화해 사실 여부를 확인하세요.",
            "여권·외국인등록번호 입력 전 반드시 공식 정부 도메인(.go.kr)인지 확인하세요."
        )
    )

    private fun parcelAuthorityReference() = AuthorityReference(
        nameEn = "Korea Post, Korea Customs & Courier Tracking",
        nameKo = "인터넷우체국 · 관세청 유니패스 · 공식 택배 조회",
        portalUrl = "https://www.epost.go.kr",
        noticeEn = "Official Parcel Notice: Couriers and Korea Customs never send .apk downloads or credit-card payment links over SMS for address errors or customs holds. Track your waybill directly on official courier portals or UNI-PASS.",
        noticeKo = "택배·통관 공식 안내: 우체국, 택배사, 관세청은 배송지 오류나 통관 보류를 이유로 앱(.apk) 설치 또는 문자 링크 결제를 요구하지 않습니다. 공식 택배 사이트나 관세청 유니패스에서 운송장 번호를 직접 조회하세요.",
        helpline = "1588-1300 / 125",
        links = listOf(
            OfficialResourceLink(
                labelEn = "Korea Post — Official Parcel Tracking",
                labelKo = "우체국 택배 (epost.go.kr) — 공식 배송 조회",
                url = "https://www.epost.go.kr",
                descriptionEn = "Track domestic & EMS parcels directly with your tracking number",
                descriptionKo = "등기·택배·국제우편(EMS) 운송장 직접 조회"
            ),
            OfficialResourceLink(
                labelEn = "Korea Customs UNI-PASS — Import Clearance",
                labelKo = "관세청 유니패스 (unipass.customs.go.kr)",
                url = "https://unipass.customs.go.kr",
                descriptionEn = "Verify international parcel customs status & Personal Customs Code",
                descriptionKo = "해외직구 통관 진행 현황 및 개인통관고유부호 확인"
            ),
            OfficialResourceLink(
                labelEn = "CJ Logistics — Official Parcel Tracking",
                labelKo = "CJ대한통운 — 공식 택배 배송조회",
                url = "https://www.cjlogistics.com",
                descriptionEn = "Check real courier delivery status without SMS links",
                descriptionKo = "문자 링크 없이 CJ대한통운 공식 페이지에서 배송 확인"
            )
        ),
        checklistEn = listOf(
            "Copy only the tracking number and check it directly on epost.go.kr or cjlogistics.com.",
            "For international customs notices, verify directly on unipass.customs.go.kr (helpline 125).",
            "Never install an .apk file or enter card/PCCC details on an unfamiliar link."
        ),
        checklistKo = listOf(
            "링크를 누르지 말고 운송장 번호만 복사해 epost.go.kr 또는 cjlogistics.com에서 직접 조회하세요.",
            "해외 통관·관세 안내 문자는 관세청 유니패스(unipass.customs.go.kr, 125)에서 확인하세요.",
            "택배 문자로 온 .apk 설치 파일이나 카드 정보 입력 화면은 즉시 닫으세요."
        )
    )

    private fun bankingAuthorityReference() = AuthorityReference(
        nameEn = "Financial Supervisory Service (금융감독원)",
        nameKo = "금융감독원 보이스피싱 지킴이 · 금융소비자포털",
        portalUrl = "https://phishing.fss.or.kr",
        noticeEn = "Official Financial Notice: Real Korean banks and the FSS never send SMS links demanding urgent identity verification, account unlocking, or upfront loan fees. Always verify inside your bank's official app.",
        noticeKo = "금융감독원 공식 안내: 국내 은행과 금감원은 문자·메신저 링크로 계좌 잠금 해제, 본인인증, 대출 선입금을 요구하지 않습니다. 반드시 공식 은행 앱이나 대표번호로 확인하세요.",
        helpline = "1332",
        links = listOf(
            OfficialResourceLink(
                labelEn = "FSS Voice Phishing Guard (phishing.fss.or.kr)",
                labelKo = "금감원 보이스피싱 지킴이 (phishing.fss.or.kr)",
                url = "https://phishing.fss.or.kr",
                descriptionEn = "Verify financial scam alerts & report phishing accounts",
                descriptionKo = "보이스피싱·금융 사기 유형 확인 및 피해 신고"
            ),
            OfficialResourceLink(
                labelEn = "FSS FINE — Licensed Lender & Bank Check",
                labelKo = "금감원 파인 (fine.fss.or.kr) — 제도권 금융사 조회",
                url = "https://fine.fss.or.kr",
                descriptionEn = "Verify if a bank or loan company is legally registered in Korea",
                descriptionKo = "등록된 정식 금융회사·대부업체 여부 공식 조회"
            ),
            OfficialResourceLink(
                labelEn = "Account Info (payinfo.or.kr)",
                labelKo = "계좌정보통합관리서비스 (payinfo.or.kr)",
                url = "https://www.payinfo.or.kr",
                descriptionEn = "Inspect all accounts under your name & check unauthorized activity",
                descriptionKo = "내 명의 계좌 일괄 조회 및 지급정지 확인"
            )
        ),
        checklistEn = listOf(
            "Open your bank's official mobile app directly rather than tapping links in SMS/chat.",
            "Verify any loan offer's institution on fine.fss.or.kr before sharing ID or paying fees.",
            "Call 1332 (FSS) or your bank's official number immediately if money was sent."
        ),
        checklistKo = listOf(
            "문자 링크 대신 휴대폰에 설치된 공식 은행 앱을 직접 열어 계좌 상태를 확인하세요.",
            "대출 제안은 금감원 파인(fine.fss.or.kr)에서 정식 등록 금융사인지 먼저 조회하세요.",
            "의심되거나 송금한 경우 즉시 1332 또는 거래 은행 고객센터로 지급정지를 요청하세요."
        )
    )

    private fun lawEnforcementAuthorityReference() = AuthorityReference(
        nameEn = "National Police Cyber Bureau & Supreme Prosecutors' Office",
        nameKo = "경찰청 사이버수사국 · 대검찰청",
        portalUrl = "https://ecrm.police.go.kr",
        noticeEn = "Official Law Enforcement Notice: Korean Police and Prosecutors NEVER demand transfers to 'safe custody accounts' (안전계좌) or send arrest warrants over messenger. Verify real investigations via 112 or 1301.",
        noticeKo = "수사기관 공식 안내: 경찰과 검찰은 어떠한 경우에도 '안전계좌' 송금이나 메신저 영장 확인을 요구하지 않습니다. 실제 수사 여부는 112 또는 대검찰청(1301)으로 직접 확인하세요.",
        helpline = "112 / 1301",
        links = listOf(
            OfficialResourceLink(
                labelEn = "Police Cyber Crime Portal (ecrm.police.go.kr)",
                labelKo = "경찰청 사이버범죄 신고시스템 (ecrm.police.go.kr)",
                url = "https://ecrm.police.go.kr",
                descriptionEn = "Report voice phishing, smishing & verify official police notices",
                descriptionKo = "사이버 사기·보이스피싱 신고 및 공식 안내 확인"
            ),
            OfficialResourceLink(
                labelEn = "Supreme Prosecutors' Office (spo.go.kr)",
                labelKo = "대검찰청 공식 홈페이지 (spo.go.kr)",
                url = "https://www.spo.go.kr",
                descriptionEn = "Official prosecution portal (verify summons via 1301 / 010-3570-8242)",
                descriptionKo = "검찰 공식 포털 및 보이스피싱 진위 확인 안내(1301)"
            )
        ),
        checklistEn = listOf(
            "Hang up immediately if anyone asks for a 'safe custody account' transfer or secrecy.",
            "Verify genuine warrants or summons by dialing 112 (Police) or 1301 (Prosecutors)."
        ),
        checklistKo = listOf(
            "안전계좌 송금이나 비밀 유지를 요구하면 100% 보이스피싱이므로 즉시 전화를 끊으세요.",
            "실제 사건 여부는 112(경찰) 또는 1301(검찰)에 직접 전화해 확인하세요."
        )
    )

    private fun taxAndGovAuthorityReference() = AuthorityReference(
        nameEn = "National Tax Service (Hometax)",
        nameKo = "국세청 홈택스 (Hometax)",
        portalUrl = "https://www.hometax.go.kr",
        noticeEn = "Official Tax Notice: Korea's National Tax Service processes tax refunds and year-end settlements strictly inside Hometax (hometax.go.kr), never via external verification links or personal transfers.",
        noticeKo = "국세청 공식 안내: 연말정산 환급이나 세금 납부는 반드시 국세청 홈택스(hometax.go.kr) 공식 사이트/앱에서만 확인되며 외부 링크로 계좌 인증을 요구하지 않습니다.",
        helpline = "126",
        links = listOf(
            OfficialResourceLink(
                labelEn = "NTS Hometax (hometax.go.kr)",
                labelKo = "국세청 홈택스 공식 포털 (hometax.go.kr)",
                url = "https://www.hometax.go.kr",
                descriptionEn = "Verify real tax refunds, notices & filings directly",
                descriptionKo = "실제 국세 환급금 및 세금 고지 내역 직접 조회"
            ),
            OfficialResourceLink(
                labelEn = "KISA Internet Protection (boho.or.kr)",
                labelKo = "KISA 인터넷보호나라 (boho.or.kr)",
                url = "https://www.boho.or.kr",
                descriptionEn = "Check & report government-impersonation smishing links",
                descriptionKo = "기관 사칭 스미싱 링크 검증 및 차단 신고"
            )
        ),
        checklistEn = listOf(
            "Log in directly at hometax.go.kr or call 126 to verify any tax refund or penalty.",
            "Never enter bank passwords or security card numbers on external tax refund pages."
        ),
        checklistKo = listOf(
            "홈택스(hometax.go.kr)에 직접 로그인하거나 국세상담센터(126)로 환급 여부를 확인하세요.",
            "외부 링크 페이지에 계좌 비밀번호나 보안카드 번호를 절대 입력하지 마세요."
        )
    )

    private fun universityAuthorityReference() = AuthorityReference(
        nameEn = "Study in Korea (Ministry of Education) & University Portal",
        nameKo = "교육부 한국유학종합시스템 · 대학 공식 포털",
        portalUrl = "https://www.studyinkorea.go.kr",
        noticeEn = "Official University Notice: Verify all tuition invoices, virtual accounts, and scholarship notices directly on your university's .ac.kr portal or Office of International Affairs.",
        noticeKo = "대학·등록금 공식 안내: 등록금 고지서, 가상계좌, 장학금 안내 문자는 반드시 소속 대학의 공식 포털(.ac.kr) 및 국제처에 직접 확인하세요.",
        helpline = "1345",
        links = listOf(
            OfficialResourceLink(
                labelEn = "Study in Korea (studyinkorea.go.kr)",
                labelKo = "한국유학종합시스템 (studyinkorea.go.kr)",
                url = "https://www.studyinkorea.go.kr",
                descriptionEn = "Verify accredited Korean universities & official GKS scholarships",
                descriptionKo = "대한민국 인증 대학 및 정부초청장학금(GKS) 공식 확인"
            ),
            OfficialResourceLink(
                labelEn = "HiKorea (hikorea.go.kr)",
                labelKo = "하이코리아 (hikorea.go.kr)",
                url = "https://www.hikorea.go.kr",
                descriptionEn = "Verify student enrollment & visa status rules",
                descriptionKo = "유학생 학적 및 체류자격 관련 공식 안내 확인"
            )
        ),
        checklistEn = listOf(
            "Verify tuition payment accounts directly inside your university's .ac.kr student portal.",
            "Contact your university's International Student Office before paying any fee."
        ),
        checklistKo = listOf(
            "소속 대학의 공식 학생 포털(.ac.kr)에서 등록금 납부 계좌와 금액을 직접 확인하세요.",
            "의심스러운 장학금·등록금 연락은 학교 국제처에 먼저 문의하세요."
        )
    )

    private fun housingAuthorityReference() = AuthorityReference(
        nameEn = "Supreme Court Registry & MOLIT Housing Portal",
        nameKo = "대법원 인터넷등기소 · 국토교통부 실거래가 공개시스템",
        portalUrl = "https://www.iros.go.kr",
        noticeEn = "Official Housing Notice: Never transfer a deposit before viewing the property in person, confirming the real owner on the Property Register (iros.go.kr), and signing a written contract.",
        noticeKo = "주거·임대 공식 안내: 실물 확인과 대법원 인터넷등기소(iros.go.kr) 소유자·근저당 확인, 정식 계약서 작성 전에는 어떠한 가계약금·보증금도 선입금하지 마세요.",
        helpline = "132 / 112",
        links = listOf(
            OfficialResourceLink(
                labelEn = "Internet Registry Office (iros.go.kr)",
                labelKo = "대법원 인터넷등기소 (iros.go.kr)",
                url = "https://www.iros.go.kr",
                descriptionEn = "Verify property ownership, landlord identity & mortgage liens",
                descriptionKo = "등기부등본 열람으로 실제 집주인 및 근저당 확인"
            ),
            OfficialResourceLink(
                labelEn = "MOLIT Real Transaction Prices (rt.molit.go.kr)",
                labelKo = "국토교통부 실거래가 공개시스템",
                url = "https://rt.molit.go.kr",
                descriptionEn = "Compare real market rent & deposit prices to spot fake listings",
                descriptionKo = "해당 지역 실제 전·월세 시세 비교로 허위매물 판별"
            ),
            OfficialResourceLink(
                labelEn = "Korea Legal Aid Corp (klac.or.kr)",
                labelKo = "대한법률구조공단 (klac.or.kr)",
                url = "https://www.klac.or.kr",
                descriptionEn = "Free legal counseling for rental & deposit fraud (call 132)",
                descriptionKo = "임대차·보증금 사기 무료 법률 상담 (국번없이 132)"
            )
        ),
        checklistEn = listOf(
            "Verify the landlord matches the owner listed on iros.go.kr before sending any deposit.",
            "Compare the rent/deposit against rt.molit.go.kr to detect unrealistically cheap fake listings."
        ),
        checklistKo = listOf(
            "보증금 송금 전 등기부등본(iros.go.kr)상 소유자와 계약자 신분증이 일치하는지 확인하세요.",
            "시세보다 지나치게 저렴한 매물은 국토부 실거래가(rt.molit.go.kr)로 시세를 비교하세요."
        )
    )

    private fun investmentAuthorityReference() = AuthorityReference(
        nameEn = "Financial Supervisory Service & KoFIU",
        nameKo = "금융감독원 · 금융정보분석원 (KoFIU)",
        portalUrl = "https://www.kofiu.go.kr",
        noticeEn = "Official Investment Notice: Check whether any crypto exchange is legally registered with KoFIU (kofiu.go.kr) and verify investment firms on FSS FINE (fine.fss.or.kr). Guaranteed high returns are fraudulent.",
        noticeKo = "투자·가상자산 공식 안내: 가상자산 거래소는 금융정보분석원(kofiu.go.kr) 정식 신고 사업자 여부를 확인하고, 투자업체는 금감원 파인(fine.fss.or.kr)에서 조회하세요. 확정 고수익 보장은 불법 사기입니다.",
        helpline = "1332",
        links = listOf(
            OfficialResourceLink(
                labelEn = "KoFIU — Registered Crypto Exchanges",
                labelKo = "금융정보분석원 (kofiu.go.kr) — 정식 가상자산사업자",
                url = "https://www.kofiu.go.kr",
                descriptionEn = "Check legally registered Virtual Asset Service Providers in Korea",
                descriptionKo = "국내 정식 신고된 가상자산 거래소 목록 확인"
            ),
            OfficialResourceLink(
                labelEn = "FSS FINE — Registered Investment Firms",
                labelKo = "금감원 파인 (fine.fss.or.kr) — 정식 금융투자회사 조회",
                url = "https://fine.fss.or.kr",
                descriptionEn = "Verify licensed financial & investment companies",
                descriptionKo = "제도권 금융투자업 등록 여부 확인"
            )
        ),
        checklistEn = listOf(
            "Confirm the platform is listed on kofiu.go.kr or fine.fss.or.kr before depositing any funds.",
            "Reject Telegram/WhatsApp 'guaranteed return' investment groups."
        ),
        checklistKo = listOf(
            "입금 전 kofiu.go.kr 또는 fine.fss.or.kr에서 정식 등록 업체인지 확인하세요.",
            "메신저에서 확정 수익을 약속하며 송금을 유도하는 리딩방·투자방은 즉시 차단하세요."
        )
    )

    private fun phishingOrGeneralAuthorityReference(norm: String): AuthorityReference {
        val mentionsCoupang = norm.contains("coupang") || norm.contains("copung") || norm.contains("쿠팡")
        val mentionsNaver = norm.contains("naver") || norm.contains("네이버")
        val mentionsKakao = norm.contains("kakao") || norm.contains("카카오")

        val extraLinks = mutableListOf<OfficialResourceLink>()
        if (mentionsCoupang) {
            extraLinks.add(
                OfficialResourceLink(
                    labelEn = "Coupang Official Website (coupang.com)",
                    labelKo = "쿠팡 공식 홈페이지 (coupang.com)",
                    url = "https://www.coupang.com",
                    descriptionEn = "Verify genuine Coupang vouchers & orders only on coupang.com",
                    descriptionKo = "쿠팡 이벤트·쿠폰은 반드시 공식 도메인(coupang.com)에서 확인"
                )
            )
        }
        if (mentionsNaver) {
            extraLinks.add(
                OfficialResourceLink(
                    labelEn = "Naver Official Website (naver.com)",
                    labelKo = "네이버 공식 홈페이지 (naver.com)",
                    url = "https://www.naver.com",
                    descriptionEn = "Verify Naver security alerts directly on naver.com",
                    descriptionKo = "네이버 계정·보안 알림은 naver.com에서 직접 확인"
                )
            )
        }
        if (mentionsKakao) {
            extraLinks.add(
                OfficialResourceLink(
                    labelEn = "Kakao Official Support (cs.kakao.com)",
                    labelKo = "카카오 공식 고객센터 (cs.kakao.com)",
                    url = "https://cs.kakao.com",
                    descriptionEn = "Verify Kakao account alerts & report impersonators",
                    descriptionKo = "카카오 사칭·계정 보안 문제 공식 확인"
                )
            )
        }

        val baseLinks = listOf(
            OfficialResourceLink(
                labelEn = "KISA Internet Protection (boho.or.kr)",
                labelKo = "KISA 인터넷보호나라 (boho.or.kr)",
                url = "https://www.boho.or.kr",
                descriptionEn = "Check smishing links, malware warnings & report cyber scams",
                descriptionKo = "스미싱 링크 진위 확인 및 악성 URL 차단 신고"
            ),
            OfficialResourceLink(
                labelEn = "Police Cyber Crime Portal (ecrm.police.go.kr)",
                labelKo = "경찰청 사이버범죄 신고시스템 (ecrm.police.go.kr)",
                url = "https://ecrm.police.go.kr",
                descriptionEn = "Report phishing links, messenger scams & account theft",
                descriptionKo = "피싱·메신저 사칭 피해 접수 및 상담"
            ),
            OfficialResourceLink(
                labelEn = "Korea Consumer Agency (kca.go.kr)",
                labelKo = "한국소비자원 (kca.go.kr)",
                url = "https://www.kca.go.kr",
                descriptionEn = "Check e-commerce, voucher & shopping scam alerts",
                descriptionKo = "쇼핑몰·쿠폰·상품권 사기 피해 주의보 확인"
            )
        )

        return AuthorityReference(
            nameEn = "KISA Cyber Security Center & Police Cyber Bureau",
            nameKo = "한국인터넷진흥원 (KISA 보호나라) · 경찰청 사이버수사국",
            portalUrl = "https://www.boho.or.kr",
            noticeEn = "Official Verification Notice: Never click unverified links, claim external gift vouchers, or share 6-digit OTP codes/ID photos. Verify suspicious domains and report smishing at KISA (boho.or.kr / 118).",
            noticeKo = "공식 검증 안내: 출처 불명의 외부 링크 접속, 상품권·쿠폰 수령 유도, 6자리 인증번호(OTP)·신분증 사진 전송을 즉시 중단하세요. 스미싱 의심 링크는 KISA 보호나라(boho.or.kr / 118)에서 확인·신고할 수 있습니다.",
            helpline = "118 / 112",
            links = extraLinks + baseLinks,
            checklistEn = listOf(
                "Never share OTP codes, passwords, gift card PINs, or ID photos in chat.",
                "Verify suspicious URLs or brand claims at KISA (boho.or.kr) or the brand's official app."
            ),
            checklistKo = listOf(
                "채팅으로 6자리 인증번호(OTP), 비밀번호, 상품권 핀번호, 신분증 사진을 절대 보내지 마세요.",
                "의심 링크는 KISA 보호나라(boho.or.kr) 또는 해당 기업 공식 앱에서 직접 확인하세요."
            )
        )
    }

    /**
     * @param claimsOfficial whether the message claims an official body.
     * @param category resolved scam category so verification links & guidance stay aligned.
     * @param hasRelevantContext whether category-relevant official links should be provided even without a URL.
     * @param liveCheckAvailable whether online verification check is active.
     */
    fun verify(
        message: String,
        claimsOfficial: Boolean,
        category: ScamCategory? = null,
        hasRelevantContext: Boolean = claimsOfficial || (category != null && category != ScamCategory.NONE),
        liveCheckAvailable: Boolean = true
    ): OfficialVerification {
        val urls = extractUrls(message)
        val authRef = resolveAuthorityReference(message, category)

        val liveNote = if (liveCheckAvailable) {
            "Verified against Republic of Korea official domain registry (.go.kr / licensed portals)."
        } else {
            "Matched against on-device Korean official portal registry (tap live links below to verify online)."
        }
        val liveNoteKo = if (liveCheckAvailable) {
            "대한민국 공식 기관 도메인 레지스트리(.go.kr 및 공인 포털) 대조 완료."
        } else {
            "온디바이스 공식 기관 레지스트리 대조 완료 (아래 라이브 링크로 공식 사이트에서 직접 확인 가능)."
        }

        if (urls.isEmpty()) {
            return if (hasRelevantContext) {
                OfficialVerification(
                    status = VerificationStatus.NO_LINK_PRESENT,
                    sourceNameEn = if (claimsOfficial) "Official process claimed (no link)" else "Verify via official portal",
                    sourceNameKo = if (claimsOfficial) "공식 절차 언급 (메시지에 링크 없음)" else "공식 포털 직접 확인 권장",
                    sourceUrl = null,
                    summaryEn = "Use the official verification links below (${authRef.nameEn}) to confirm this message directly. $liveNote",
                    summaryKo = "아래 공식 확인 링크(${authRef.nameKo})에서 진위 여부를 직접 확인하세요. $liveNoteKo",
                    liveVerificationPerformed = liveCheckAvailable,
                    authorityNameEn = authRef.nameEn,
                    authorityNameKo = authRef.nameKo,
                    officialPortalUrl = authRef.portalUrl,
                    officialReferenceNoticeEn = authRef.noticeEn,
                    officialReferenceNoticeKo = authRef.noticeKo,
                    officialHelpline = authRef.helpline,
                    officialLinks = authRef.links,
                    verificationChecklistEn = authRef.checklistEn,
                    verificationChecklistKo = authRef.checklistKo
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
                    sourceNameKo = "비공식 사칭 도메인 (기관·브랜드 사칭)",
                    sourceUrl = fakeUrl,
                    summaryEn = "⚠️ FAKE DOMAIN DETECTED: The link points to unauthorized domain '$fakeHost' instead of official portals (${authRef.portalUrl}). Do NOT open the link or send money. $liveNote",
                    summaryKo = "⚠️ 비공식 사칭 도메인 감지: 링크('$fakeHost')는 공식 포털('${authRef.portalUrl}')이 아닙니다. 절대 접속하거나 송금하지 마세요. $liveNoteKo",
                    liveVerificationPerformed = liveCheckAvailable,
                    authorityNameEn = authRef.nameEn,
                    authorityNameKo = authRef.nameKo,
                    officialPortalUrl = authRef.portalUrl,
                    officialReferenceNoticeEn = authRef.noticeEn,
                    officialReferenceNoticeKo = authRef.noticeKo,
                    officialHelpline = authRef.helpline,
                    officialLinks = authRef.links,
                    verificationChecklistEn = authRef.checklistEn,
                    verificationChecklistKo = authRef.checklistKo
                )
            }

            suspicious && !officialMatch -> {
                val linkUrl = urls.first().raw
                OfficialVerification(
                    status = VerificationStatus.UNVERIFIED_DOMAIN,
                    sourceNameEn = "Unverified / obfuscated link",
                    sourceNameKo = "확인되지 않은 / 단축·APK 링크",
                    sourceUrl = linkUrl,
                    summaryEn = "The message uses a shortened, IP-based, or .apk download link that cannot be tied to any official portal. Verify directly via ${authRef.nameEn}. $liveNote",
                    summaryKo = "단축 URL, IP 주소 또는 .apk 다운로드 링크로 공식 도메인과 연결되지 않습니다. ${authRef.nameKo} 공식 사이트에서 직접 확인하세요. $liveNoteKo",
                    liveVerificationPerformed = liveCheckAvailable,
                    authorityNameEn = authRef.nameEn,
                    authorityNameKo = authRef.nameKo,
                    officialPortalUrl = authRef.portalUrl,
                    officialReferenceNoticeEn = authRef.noticeEn,
                    officialReferenceNoticeKo = authRef.noticeKo,
                    officialHelpline = authRef.helpline,
                    officialLinks = authRef.links,
                    verificationChecklistEn = authRef.checklistEn,
                    verificationChecklistKo = authRef.checklistKo
                )
            }

            officialMatch -> {
                val matchedUrl = urls.firstOrNull {
                    it.isOfficialGoKr || it.isKnownOfficial || it.isKnownBank || it.isKnownUniversity || it.isKnownCourier
                }?.raw ?: urls.first().raw
                OfficialVerification(
                    status = VerificationStatus.OFFICIAL_DOMAIN_MATCH,
                    sourceNameEn = "Official domain verified",
                    sourceNameKo = "공식 도메인 확인",
                    sourceUrl = matchedUrl,
                    summaryEn = "✅ The link points to recognized official domain '${urls.first().host}'. Verify directly on the official portal links below. $liveNote",
                    summaryKo = "✅ 링크가 확인된 공식 도메인('${urls.first().host}')으로 연결됩니다. 아래 공식 포털 링크에서 직접 로그인해 확인하세요. $liveNoteKo",
                    liveVerificationPerformed = liveCheckAvailable,
                    authorityNameEn = authRef.nameEn,
                    authorityNameKo = authRef.nameKo,
                    officialPortalUrl = authRef.portalUrl,
                    officialReferenceNoticeEn = authRef.noticeEn,
                    officialReferenceNoticeKo = authRef.noticeKo,
                    officialHelpline = authRef.helpline,
                    officialLinks = authRef.links,
                    verificationChecklistEn = authRef.checklistEn,
                    verificationChecklistKo = authRef.checklistKo
                )
            }

            else -> {
                val linkUrl = urls.first().raw
                OfficialVerification(
                    status = VerificationStatus.UNVERIFIED_DOMAIN,
                    sourceNameEn = "Unrecognized domain",
                    sourceNameKo = "알 수 없는 비공식 도메인",
                    sourceUrl = linkUrl,
                    summaryEn = "The link domain is not in the official Korean registry. Verify via ${authRef.nameEn} (${authRef.portalUrl}). $liveNote",
                    summaryKo = "링크 도메인이 대한민국 공식 기관·금융·채용 레지스트리에 등록되어 있지 않습니다. ${authRef.nameKo}에서 직접 확인하세요. $liveNoteKo",
                    liveVerificationPerformed = liveCheckAvailable,
                    authorityNameEn = authRef.nameEn,
                    authorityNameKo = authRef.nameKo,
                    officialPortalUrl = authRef.portalUrl,
                    officialReferenceNoticeEn = authRef.noticeEn,
                    officialReferenceNoticeKo = authRef.noticeKo,
                    officialHelpline = authRef.helpline,
                    officialLinks = authRef.links,
                    verificationChecklistEn = authRef.checklistEn,
                    verificationChecklistKo = authRef.checklistKo
                )
            }
        }
    }

    private fun hostOf(raw: String): String? {
        var s = raw
        if (s.contains("://")) s = s.substringAfter("://")
        if (s.contains('@')) s = s.substringAfterLast('@')
        s = s.substringBefore('/').substringBefore('?').substringBefore(':')
        if (s.startsWith("www.")) s = s.removePrefix("www.")
        if (s.isEmpty() || s.contains(' ')) return null
        return s.lowercase(Locale.ROOT)
    }

    private fun matchesAny(host: String, list: List<String>): Boolean =
        list.any { host == it || host.endsWith(".$it") }
}
