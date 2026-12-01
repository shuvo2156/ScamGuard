package com.bridgeguard.app.backup

import android.app.backup.BackupAgentHelper
import android.app.backup.SharedPreferencesBackupHelper

/**
 * Android BackupAgentHelper backed by Google Backup Transport.
 * Ensures BridgeGuard preferences (visa profile, shield toggles, excluded apps,
 * language, and lesson progress) are included in Google account device backups
 * and restored when reinstalling or switching devices.
 */
class BridgeGuardBackupAgent : BackupAgentHelper() {
    override fun onCreate() {
        super.onCreate()
        val helper = SharedPreferencesBackupHelper(
            this,
            "bridgeguard_profile_prefs",
            "bridgeguard_exclusion_prefs",
            "bridgeguard_lessons_prefs",
            "bridgeguard_cloud_account_prefs"
        )
        addHelper(PREFS_BACKUP_KEY, helper)
    }

    companion object {
        private const val PREFS_BACKUP_KEY = "bridgeguard_all_settings_backup"
    }
}
