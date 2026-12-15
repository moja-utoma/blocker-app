package com.whatever.blocker.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

object SelfProtection {
    // System UI plus the screens needed to (re-)enable the accessibility service and permissions
    private val ALWAYS_PROTECTED = setOf(
        "com.android.systemui",
        "com.android.settings",
        "com.google.android.permissioncontroller",
        "com.android.permissioncontroller",
        "com.google.android.packageinstaller",
        "com.android.packageinstaller"
    )

    fun compute(context: Context): Set<String> {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val launchers = context.packageManager
            .queryIntentActivities(home, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
            .map { it.activityInfo.packageName }
        return ALWAYS_PROTECTED + launchers + context.packageName
    }
}