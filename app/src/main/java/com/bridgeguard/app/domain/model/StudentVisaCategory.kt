package com.bridgeguard.app.domain.model

import android.content.Context
import com.bridgeguard.app.backup.GoogleCloudBackupManager

/**
 * Student & graduate visa categories in South Korea used by BridgeGuard's
 * context-based scam detection system.
 */
enum class StudentVisaCategory(
    val code: String,
    val titleEn: String,
    val titleKo: String,
    val subtitleEn: String,
    val subtitleKo: String,
    val workRuleSummaryEn: String,
    val workRuleSummaryKo: String,
    val primaryScamVectorsEn: List<String>,
    val primaryScamVectorsKo: List<String>,
    val dailyTipEn: String,
    val dailyTipKo: String
) {
    D2_UNIVERSITY(
        code = "D-2",
        titleEn = "D-2 Degree Student",
        titleKo = "D-2 정규과정 유학생",
        subtitleEn = "Associate, Bachelor's, Master's & PhD students",
        subtitleKo = "전문학사·학사·석사·박사 과정 외국인 유학생",
        workRuleSummaryEn = "Part-time work requires prior Immigration permit (시간제취업 허가). Delivery rider, construction, cash courier & bank card lending are strictly illegal.",
        workRuleSummaryKo = "아르바이트는 출입국 '시간제취업 허가'가 필수입니다. 배달대행·건설·현금 수거·통장 대여는 전면 불법이며 강제퇴거 사유입니다.",
        primaryScamVectorsEn = listOf(
            "Fake tuition / scholarship deposit portals",
            "Illegal 'no-visa-needed' high-pay part-time & bank card rental",
            "Spoofed Immigration ARC revocation / deportation calls",
            "Campus housing / Jeonse & Wolse deposit fraud"
        ),
        primaryScamVectorsKo = listOf(
            "등록금·장학금 납부 사칭 가짜 대학 포털 링크",
            "'비자 무관 고액 알바' 미끼 통장·체크카드 대여 및 현금 수거",
            "출입국관리사무소 사칭 외국인등록증 말소·강제출국 협박",
            "학교 주변 원룸·보증금 선입금 부동산 사기"
        ),
        dailyTipEn = "D-2 Tip: Never share your ARC photo or accept 'no permit needed' part-time jobs—unauthorized work risks deportation.",
        dailyTipKo = "D-2 팁: '허가 불필요·비자 무관' 알바 제안은 100% 불법입니다. 외국인등록증 사진을 타인에게 보내지 마세요."
    ),
    D4_LANGUAGE(
        code = "D-4",
        titleEn = "D-4 Language Trainee",
        titleKo = "D-4 어학연수생",
        subtitleEn = "Korean language institute (어학원) students",
        subtitleKo = "대학 부설 어학원 및 일반 연수생",
        workRuleSummaryEn = "NO part-time work is permitted during the first 6 months after entry. After 6 months, TOPIK 2+ and Immigration permit are mandatory.",
        workRuleSummaryKo = "입국 후 최초 6개월간은 어떠한 아르바이트도 전면 금지됩니다. 6개월 이후에도 TOPIK 2급 이상 및 체류자격외 활동허가가 필수입니다.",
        primaryScamVectorsEn = listOf(
            "Illegal cash-in-hand / 'first 6-month allowed' job traps",
            "Language academy tuition & dorm fee phishing links",
            "Goshiwon / short-term studio deposit scams",
            "Fake 1345 Immigration address-update smishing"
        ),
        primaryScamVectorsKo = listOf(
            "'입국 6개월 이내도 가능'이라며 속이는 불법 아르바이트·수거책 유인",
            "어학원 등록금·기숙사비 추가 납부 사칭 스미싱",
            "고시원·단기 원룸 계약금 선입금 사기",
            "1345 출입국 체류지 변경·비자 연장 사칭 링크"
        ),
        dailyTipEn = "D-4 Tip: Any part-time job offer in your first 6 months in Korea is illegal and often a voice-phishing mule trap.",
        dailyTipKo = "D-4 팁: 어학연수 입국 후 6개월 이내 아르바이트 알선은 모두 불법이며 보이스피싱 수거책 함정일 가능성이 높습니다."
    ),
    D10_JOB_SEEKER(
        code = "D-10",
        titleEn = "D-10 Job Seeker",
        titleKo = "D-10 구직비자",
        subtitleEn = "Graduates seeking employment or internships in Korea",
        subtitleKo = "졸업 후 취업 준비 및 인턴 활동 체류자",
        workRuleSummaryEn = "Only registered internships reported to Immigration are allowed. Paid remote 'payment processing' or non-contract gigs violate visa rules.",
        workRuleSummaryKo = "출입국에 신고된 인턴십만 허용됩니다. 계약서 없는 고액 단기 알바나 '결제·정산 대행' 업무는 불법 취업 및 범죄 공범 위험이 큽니다.",
        primaryScamVectorsEn = listOf(
            "Fake E-7 visa sponsorship fees & job broker fraud",
            "Remote 'payroll / crypto settlement' money-laundering jobs",
            "Fake corporate interview / HR onboarding APK links",
            "HiKorea point-score / visa extension penalty smishing"
        ),
        primaryScamVectorsKo = listOf(
            "E-7 취업비자 스폰서 비용 선입금 요구 가짜 에이전시 사기",
            "재택 '결제 정산·코인 대행' 위장 자금세탁 공범 모집",
            "가짜 기업 면접·입사 서류 확인 악성 앱(.apk) 설치 유도",
            "하이코리아 점수제·체류 연장 과태료 사칭 문자"
        ),
        dailyTipEn = "D-10 Tip: Legitimate Korean employers never charge upfront fees to sponsor an E-7 visa or ask you to move money via your personal account.",
        dailyTipKo = "D-10 팁: 정상적인 한국 기업은 E-7 비자 스폰서 명목으로 수수료를 선요구하거나 개인 계좌로 자금 이체를 시키지 않습니다."
    ),
    E7_GRADUATE_WORKER(
        code = "E-7",
        titleEn = "E-7 / F-2 Graduate Worker",
        titleKo = "E-7 전문직·취업비자",
        subtitleEn = "Foreign professionals & post-graduation workers",
        subtitleKo = "대학 졸업 후 국내 취업 비자 보유자",
        workRuleSummaryEn = "Restricted to designated employer & occupation. Side-hustle cash gigs or crypto-exchange account lending lead to visa revocation.",
        workRuleSummaryKo = "지정된 근무처·직종 외 부업은 불법이며, 계좌 대여·암호화폐 환전 대행은 비자 취소 및 형사 처벌 대상입니다.",
        primaryScamVectorsEn = listOf(
            "Fake National Tax Service (NTS) year-end tax refund smishing",
            "Low-interest foreign worker loan & advance fee scams",
            "Prosecutor / FSS 'safe custody account' voice phishing",
            "Guaranteed-return crypto & overseas remittance fraud"
        ),
        primaryScamVectorsKo = listOf(
            "국세청 연말정산 환급금·건강보험료 정산 사칭 스미싱",
            "외국인 근로자 저금리 대출 선입금 사기",
            "검찰·금감원 사칭 '안전계좌' 보이스피싱",
            "고수익 보장 코인 투자·해외 송금 대행 사기"
        ),
        dailyTipEn = "E-7 Tip: Check year-end tax refunds only on Hometax (hometax.go.kr)—never tap SMS links claiming tax refunds.",
        dailyTipKo = "E-7 팁: 연말정산 환급이나 세금 안내는 반드시 홈택스(hometax.go.kr) 앱에서 직접 확인하세요."
    ),
    GENERAL_RESIDENT(
        code = "General",
        titleEn = "General Resident",
        titleKo = "일반 체류자",
        subtitleEn = "Standard context protection without visa-specific elevation",
        subtitleKo = "비자 특화 가중치 없는 표준 문맥 사기 탐지",
        workRuleSummaryEn = "Standard Korean law protections against smishing, voice phishing, credential theft, and mule accounts.",
        workRuleSummaryKo = "보이스피싱, 스미싱, 인증정보 탈취 및 대포통장에 대한 기본 보안 탐지가 적용됩니다.",
        primaryScamVectorsEn = listOf(
            "Government / Prosecutor impersonation",
            "Bank phishing & credential theft",
            "Parcel / Customs APK smishing",
            "Voucher & brand typo-squatting lures"
        ),
        primaryScamVectorsKo = listOf(
            "수사기관 및 공공기관 사칭",
            "은행 사칭 및 인증정보 탈취",
            "택배·통관 악성 APK 스미싱",
            "상품권·쿠폰 사칭 가짜 도메인 피싱"
        ),
        dailyTipEn = "Security Tip: Guaranteed high returns and urgent SMS verification links are always red flags.",
        dailyTipKo = "보안 팁: 원금 보장 고수익 제안과 문자의 긴급 본인인증 링크는 항상 사기 징후입니다."
    );

    companion object {
        fun fromCode(code: String?): StudentVisaCategory =
            values().firstOrNull { it.name == code || it.code.equals(code, ignoreCase = true) }
                ?: D2_UNIVERSITY
    }
}

/**
 * Visa-specific contextual risk evaluation attached to an [AnalysisResult].
 */
data class VisaContextAssessment(
    val visaCategory: StudentVisaCategory,
    val visaRiskElevated: Boolean,
    val scoreBoost: Int,
    val alertTitleEn: String,
    val alertTitleKo: String,
    val impactEn: String,
    val impactKo: String
)

/**
 * Persists the user's active Student Visa Category and protection preferences locally.
 */
object VisaProfileManager {
    private const val PREFS_NAME = "bridgeguard_profile_prefs"
    private const val KEY_VISA_CATEGORY = "student_visa_category"
    private const val KEY_VISA_BOOST_ENABLED = "visa_context_boost_enabled"
    private const val KEY_SAFE_LOGS_ENABLED = "show_safe_logs_enabled"
    private const val KEY_DEDUP_QUARANTINE = "silent_dedup_enabled"
    private const val KEY_OFFICIAL_CHECK_ENABLED = "official_registry_check_enabled"
    private const val KEY_LINK_APK_SHIELD = "link_apk_shield_enabled"
    private const val KEY_APP_SCAN_ENABLED = "app_notification_scan_enabled"
    private const val KEY_LANGUAGE_IS_KOREAN = "app_language_is_korean"

    fun isKoreanLanguage(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_LANGUAGE_IS_KOREAN, false)

    fun setKoreanLanguage(context: Context, isKorean: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_LANGUAGE_IS_KOREAN, isKorean).apply()
        GoogleCloudBackupManager.notifySettingsChanged(context)
    }

    fun getVisaCategory(context: Context): StudentVisaCategory {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return StudentVisaCategory.fromCode(prefs.getString(KEY_VISA_CATEGORY, StudentVisaCategory.D2_UNIVERSITY.name))
    }

    fun setVisaCategory(context: Context, category: StudentVisaCategory) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_VISA_CATEGORY, category.name).apply()
        GoogleCloudBackupManager.notifySettingsChanged(context)
    }

    fun isVisaBoostEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_VISA_BOOST_ENABLED, true)

    fun setVisaBoostEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_VISA_BOOST_ENABLED, enabled).apply()
        GoogleCloudBackupManager.notifySettingsChanged(context)
    }

    fun isSafeLogsEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SAFE_LOGS_ENABLED, true)

    fun setSafeLogsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_SAFE_LOGS_ENABLED, enabled).apply()
        GoogleCloudBackupManager.notifySettingsChanged(context)
    }

    fun isSilentDedupEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_DEDUP_QUARANTINE, true)

    fun setSilentDedupEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_DEDUP_QUARANTINE, enabled).apply()
        GoogleCloudBackupManager.notifySettingsChanged(context)
    }

    fun isOfficialCheckEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_OFFICIAL_CHECK_ENABLED, true)

    fun setOfficialCheckEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_OFFICIAL_CHECK_ENABLED, enabled).apply()
        GoogleCloudBackupManager.notifySettingsChanged(context)
    }

    fun isLinkApkShieldEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_LINK_APK_SHIELD, true)

    fun setLinkApkShieldEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_LINK_APK_SHIELD, enabled).apply()
        GoogleCloudBackupManager.notifySettingsChanged(context)
    }

    fun isAppScanEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_APP_SCAN_ENABLED, true)

    fun setAppScanEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_APP_SCAN_ENABLED, enabled).apply()
        GoogleCloudBackupManager.notifySettingsChanged(context)
    }
}
