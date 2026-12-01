package com.bridgeguard.app.domain.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.security.MessageDigest
import java.util.Locale

data class FileScanResult(
    val fileName: String,
    val fileSizeBytes: Long,
    val extension: String,
    val sha256: String,
    val isApkOrAndroidPackage: Boolean,
    val isExecutableOrScript: Boolean,
    val isArchive: Boolean,
    val hasZipMagicBytes: Boolean,
    val hasExeMagicBytes: Boolean,
    val riskVerdict: FileRiskVerdict,
    val reasonsEn: List<String>,
    val reasonsKo: List<String>,
    val adviceEn: String,
    val adviceKo: String
)

enum class FileRiskVerdict(val labelEn: String, val labelKo: String) {
    HIGH_RISK("High Risk", "고위험"),
    CAUTION("Review Carefully", "주의 필요"),
    LOW_RISK("Low Risk", "낮은 위험")
}

object FileSecurityScanner {

    private val suspiciousKeywords = listOf(
        "kpost", "epost", "cj", "coupang", "hikorea", "immigration", "police",
        "prosecutor", "court", "bank", "kb", "shinhan", "nh", "hana", "woori",
        "security", "vaccine", "support", "remote", "teamviewer", "anydesk", "update", "verify"
    )

    fun scanUri(context: Context, uri: Uri): FileScanResult {
        var displayName = "unknown_file"
        var fileSize = -1L

        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) fileSize = cursor.getLong(sizeIdx)
            }
        }

        val lowerName = displayName.lowercase(Locale.ROOT)
        val ext = lowerName.substringAfterLast('.', "")

        val digest = MessageDigest.getInstance("SHA-256")
        val header = ByteArray(8)
        var headerLen = 0
        var computedBytes = 0L

        context.contentResolver.openInputStream(uri)?.use { stream ->
            val buf = ByteArray(8192)
            while (true) {
                val read = stream.read(buf)
                if (read <= 0) break
                if (headerLen < 8) {
                    val copyLen = minOf(8 - headerLen, read)
                    System.arraycopy(buf, 0, header, headerLen, copyLen)
                    headerLen += copyLen
                }
                digest.update(buf, 0, read)
                computedBytes += read
            }
        }

        if (fileSize < 0) fileSize = computedBytes
        val sha256 = digest.digest().joinToString("") { "%02x".format(it) }

        val isZipHeader = headerLen >= 4 &&
            header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() &&
            (header[2] == 0x03.toByte() || header[2] == 0x05.toByte())
        val isExeHeader = headerLen >= 2 &&
            header[0] == 0x4D.toByte() && header[1] == 0x5A.toByte() // MZ

        val isApk = ext == "apk" || ext == "apks" || ext == "xapk" || ext == "aab"
        val isExec = ext in listOf("exe", "bat", "cmd", "sh", "jar", "msi", "scr", "vbs", "js") || isExeHeader
        val isArchive = ext in listOf("zip", "rar", "7z", "tar", "gz")
        val matchesScamLureName = suspiciousKeywords.any { lowerName.contains(it) }

        val reasonsEn = mutableListOf<String>()
        val reasonsKo = mutableListOf<String>()

        if (isApk) {
            reasonsEn.add("Android installer package (.$ext) detected. Sideloaded APKs received via SMS or chat are the #1 voice-phishing spyware vector in Korea.")
            reasonsKo.add("안드로이드 설치 파일(.$ext)입니다. 문자나 메신저로 받은 APK 파일은 한국 스미싱·원격제어 악성코드의 핵심 유포 수단입니다.")
        }
        if (isExec) {
            reasonsEn.add("Executable or script file detected (.$ext). Do not run untrusted binaries.")
            reasonsKo.add("실행 파일 또는 스크립트(.$ext)가 감지되었습니다. 출처 불명의 파일은 실행하지 마세요.")
        }
        if (isArchive) {
            reasonsEn.add("Archive container (.$ext) can conceal hidden APKs or scripts inside.")
            reasonsKo.add("압축 파일(.$ext) 내부에 숨겨진 APK 또는 악성 파일이 포함될 수 있습니다.")
        }
        if (matchesScamLureName) {
            reasonsEn.add("Filename matches common impersonation themes (courier, bank, immigration, remote support).")
            reasonsKo.add("파일명이 택배·은행·출입국·원격지원 사칭 스미싱에서 자주 쓰이는 키워드와 일치합니다.")
        }
        if (!isApk && isZipHeader && ext !in listOf("zip", "docx", "xlsx", "pptx", "jar")) {
            reasonsEn.add("File has ZIP/APK binary signature despite its '.$ext' extension (extension spoofing).")
            reasonsKo.add("확장자(.$ext)와 달리 실제 내부 바이너리가 ZIP/APK 구조입니다 (확장자 위장 의심).")
        }

        val verdict = when {
            isApk || isExec || (isZipHeader && ext !in listOf("zip", "docx", "xlsx", "pptx", "jar")) -> FileRiskVerdict.HIGH_RISK
            isArchive || matchesScamLureName -> FileRiskVerdict.CAUTION
            else -> FileRiskVerdict.LOW_RISK
        }

        if (reasonsEn.isEmpty()) {
            reasonsEn.add("No executable signature, APK payload, or deceptive filename markers found in local inspection.")
            reasonsKo.add("로컬 검사에서 실행 파일 시그니처, APK 구조 또는 사칭 파일명 징후가 발견되지 않았습니다.")
        }

        val (adviceEn, adviceKo) = when (verdict) {
            FileRiskVerdict.HIGH_RISK ->
                "Do NOT install or open this file. Delete it immediately. Real Korean banks, couriers, and Immigration never send .apk installers." to
                    "이 파일을 절대 설치하거나 실행하지 말고 즉시 삭제하세요. 은행·택배사·출입국사무소는 .apk 설치 파일을 보내지 않습니다."
            FileRiskVerdict.CAUTION ->
                "Verify the sender through an official app or phone number before extracting or opening." to
                    "압축 해제나 실행 전 반드시 공식 앱 또는 기관 대표번호로 발신 진위를 확인하세요."
            FileRiskVerdict.LOW_RISK ->
                "Local fingerprint check passed. Still avoid opening attachments from unknown senders." to
                    "로컬 파일 지문 검사에서 특이 위협이 발견되지 않았습니다. 단, 모르는 발신자의 파일은 항상 주의하세요."
        }

        return FileScanResult(
            fileName = displayName,
            fileSizeBytes = fileSize,
            extension = ext.ifBlank { "none" },
            sha256 = sha256,
            isApkOrAndroidPackage = isApk,
            isExecutableOrScript = isExec,
            isArchive = isArchive,
            hasZipMagicBytes = isZipHeader,
            hasExeMagicBytes = isExeHeader,
            riskVerdict = verdict,
            reasonsEn = reasonsEn,
            reasonsKo = reasonsKo,
            adviceEn = adviceEn,
            adviceKo = adviceKo
        )
    }
}
