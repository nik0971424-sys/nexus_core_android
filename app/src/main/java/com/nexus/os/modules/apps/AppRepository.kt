package com.nexus.os.modules.apps

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes

 data class AppEntry(
    val label: String,
    val packageName: String,
    val icon: android.graphics.drawable.Drawable
)

class AppRepository(context: Context) {
    private val packageManager = context.packageManager

    fun loadApps(): List<AppEntry> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .map { info ->
                AppEntry(
                    label = info.loadLabel(packageManager).toString(),
                    packageName = info.activityInfo.packageName,
                    icon = info.loadIcon(packageManager)
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun filterApps(apps: List<AppEntry>, query: String): List<AppEntry> {
        val normalized = query.trim().lowercase()
        return if (normalized.isEmpty()) apps else apps.filter {
            it.label.lowercase().contains(normalized) || it.packageName.lowercase().contains(normalized)
        }
    }

    fun launch(context: Context, app: AppEntry): Boolean {
        val launchIntent = packageManager.getLaunchIntentForPackage(app.packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
        return true
    }
}
