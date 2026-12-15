package com.whatever.blocker.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledApp(val label: String, val packageName: String)

class InstalledAppsRepository(
    context: Context,
    private val protectedPackages: () -> Set<String>
) {
    private val pm: PackageManager = context.applicationContext.packageManager

    /** Launchable apps, minus the ones that must never be blocked (launcher, Settings, this app...). */
    suspend fun load(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val skip = protectedPackages()
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(launcher, PackageManager.ResolveInfoFlags.of(0L))
            .map { InstalledApp(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .filter { it.packageName !in skip }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun labelOf(packageName: String): String = try {
        pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
            .loadLabel(pm).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        packageName
    }

    suspend fun loadIcon(packageName: String, sizePx: Int): ImageBitmap? =
        withContext(Dispatchers.Default) {
            try {
                pm.getApplicationIcon(packageName).toImageBitmap(sizePx)
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
        }

    private fun Drawable.toImageBitmap(sizePx: Int): ImageBitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        setBounds(0, 0, sizePx, sizePx)
        draw(Canvas(bitmap))
        return bitmap.asImageBitmap()
    }
}