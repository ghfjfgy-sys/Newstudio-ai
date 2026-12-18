package com.example.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.example.model.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class DeviceAppScanner(private val context: Context) {

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

    suspend fun scanLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val categories = listOf(
            Intent.CATEGORY_LAUNCHER,
            Intent.CATEGORY_LEANBACK_LAUNCHER,
            Intent.CATEGORY_INFO
        )

        val allResolveInfos = mutableListOf<ResolveInfo>()
        categories.forEach { category ->
            val queryIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(category)
            }
            val found = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    queryIntent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(queryIntent, 0)
            }
            allResolveInfos.addAll(found)
        }

        val selfPkg = context.packageName
        allResolveInfos
            .asSequence()
            .mapNotNull { info ->
                val activityInfo = info.activityInfo ?: return@mapNotNull null
                val pkg = activityInfo.packageName ?: return@mapNotNull null
                if (pkg == selfPkg) return@mapNotNull null

                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                    .ifEmpty { pkg.substringAfterLast('.') }
                val appInfo = activityInfo.applicationInfo
                val isSystem = appInfo != null &&
                    ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0)
                val isGame = detectIsGame(appInfo, pkg)
                val catLabel = if (isGame) "Games" else resolveCategoryLabel(appInfo)
                InstalledAppInfo(
                    packageName = pkg,
                    label = label,
                    isSystemApp = isSystem,
                    isGame = isGame,
                    categoryLabel = catLabel,
                    launchActivityName = activityInfo.name
                )
            }
            .distinctBy { it.packageName }
            .sortedWith(
                compareBy<InstalledAppInfo> { it.isSystemApp }
                    .thenByDescending { it.isGame }
                    .thenBy { it.label.lowercase() }
            )
            .toList()
    }

    suspend fun loadAppIcon(packageName: String): ImageBitmap? = withContext(Dispatchers.IO) {
        iconCache[packageName]?.let { return@withContext it }
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val bitmap = drawable.toBitmap(width = 128, height = 128).asImageBitmap()
            iconCache[packageName] = bitmap
            bitmap
        }.getOrNull()
    }

    fun launchOriginalApp(packageName: String, launchActivityName: String? = null): Boolean {
        val pm = context.packageManager
        return runCatching {
            val intent = pm.getLaunchIntentForPackage(packageName)
                ?: pm.getLeanbackLaunchIntentForPackage(packageName)
                ?: launchActivityName?.let { act ->
                    Intent(Intent.ACTION_MAIN).apply {
                        component = ComponentName(packageName, act)
                    }
                }
                ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    private fun detectIsGame(appInfo: ApplicationInfo?, packageName: String): Boolean {
        if (appInfo == null) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            appInfo.category == ApplicationInfo.CATEGORY_GAME
        ) {
            return true
        }
        if ((appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0) {
            return true
        }
        val lower = packageName.lowercase()
        return lower.contains(".game") || lower.contains("play.games")
    }

    private fun resolveCategoryLabel(appInfo: ApplicationInfo?): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
            return when (appInfo.category) {
                ApplicationInfo.CATEGORY_AUDIO -> "Audio & Music"
                ApplicationInfo.CATEGORY_GAME -> "Games"
                ApplicationInfo.CATEGORY_IMAGE -> "Photo & Media"
                ApplicationInfo.CATEGORY_MAPS -> "Maps & Travel"
                ApplicationInfo.CATEGORY_NEWS -> "News & Reading"
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> "Productivity"
                ApplicationInfo.CATEGORY_SOCIAL -> "Social & Chat"
                ApplicationInfo.CATEGORY_VIDEO -> "Video & Stream"
                ApplicationInfo.CATEGORY_ACCESSIBILITY -> "Utility"
                else -> "App"
            }
        }
        return "App"
    }
}
