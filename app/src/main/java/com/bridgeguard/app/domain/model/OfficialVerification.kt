package com.bridgeguard.app.domain.model

/**
 * Result of comparing a message's claimed source / links against known official domains.
 *
 * IMPORTANT: This is an automated *domain-reputation* check only. It does NOT fetch or read
 * the content of any website, and it never invents announcements or verification results.
 * When live web access is unavailable the status is [LIVE_CHECK_UNAVAILABLE] and the UI must
 * say so explicitly.
 */
data class OfficialResourceLink(
    val labelEn: String,
    val labelKo: String,
    val url: String,
    val descriptionEn: String = "",
    val descriptionKo: String = ""
)

data class OfficialVerification(
    val status: VerificationStatus,
    val sourceNameEn: String,
    val sourceNameKo: String,
    val sourceUrl: String?,
    val summaryEn: String,
    val summaryKo: String,
    val liveVerificationPerformed: Boolean,
    val authorityNameEn: String = "",
    val authorityNameKo: String = "",
    val officialPortalUrl: String = "",
    val officialReferenceNoticeEn: String = "",
    val officialReferenceNoticeKo: String = "",
    val officialHelpline: String = "",
    val officialLinks: List<OfficialResourceLink> = emptyList(),
    val verificationChecklistEn: List<String> = emptyList(),
    val verificationChecklistKo: List<String> = emptyList()
)

enum class VerificationStatus {
    /** A link in the message matched a known official domain (e.g. .go.kr, a real bank). */
    OFFICIAL_DOMAIN_MATCH,

    /** The message claims an official body but the link uses a non-official domain. */
    NON_OFFICIAL_DOMAIN,

    /** The message references an official process but contains no link to check. */
    NO_LINK_PRESENT,

    /** Nothing in the message relates to an official source. */
    NOT_APPLICABLE,

    /** A link exists but its domain is unknown / not on any list we can verify. */
    UNVERIFIED_DOMAIN,

    /** Live web verification could not be completed (no internet / not attempted). */
    LIVE_CHECK_UNAVAILABLE
}