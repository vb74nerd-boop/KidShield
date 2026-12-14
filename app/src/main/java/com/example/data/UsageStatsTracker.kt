package com.example.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.example.data.local.AppRuleEntity
import com.example.model.AppUsageInfo
import com.example.model.DailyUsageBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class InstalledAppMeta(
    val packageName: String,
    val appName: String,
    val categoryLabel: String,
    val iconBitmap: Bitmap?
)

data class UsageSnapshot(
    val hasUsagePermission: Boolean,
    val apps: List<AppUsageInfo>,
    val totalUsageMillisToday: Long,
    val weeklyBars: List<DailyUsageBar>
)

class UsageStatsTracker(private val context: Context) {

    private val iconCache = mutableMapOf<String, Bitmap?>()

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return if (mode == AppOpsManager.MODE_DEFAULT) {
            context.checkCallingOrSelfPermission(android.Manifest.permission.PACKAGE_USAGE_STATS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            mode == AppOpsManager.MODE_ALLOWED
        }
    }

    fun openUsageAccessSettings() {
        val packageSpecific = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallback = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(packageSpecific)
        } catch (_: Exception) {
            try {
                context.startActivity(fallback)
            } catch (_: Exception) {
                // Handled gracefully if settings intent is unavailable on a custom ROM
            }
        }
    }

    suspend fun loadUsageSnapshot(rules: Map<String, AppRuleEntity>): UsageSnapshot =
        withContext(Dispatchers.IO) {
            val hasPermission = hasUsageStatsPermission()
            val installedApps = queryLaunchableApps()

            val usageManager =
                context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

            val (todayDurations, lastUsedMap) = if (hasPermission && usageManager != null) {
                computeTodayForegroundDurations(usageManager)
            } else {
                emptyMap<String, Long>() to emptyMap()
            }

            val weeklyBars = if (hasPermission && usageManager != null) {
                computeSevenDayTrend(usageManager)
            } else {
                buildEmptySevenDayTrend()
            }

            val mergedApps = installedApps.values
                .filter { it.packageName != context.packageName }
                .map { meta ->
                    val rule = rules[meta.packageName]
                    AppUsageInfo(
                        packageName = meta.packageName,
                        appName = meta.appName,
                        categoryLabel = meta.categoryLabel,
                        usageMillisToday = todayDurations[meta.packageName] ?: 0L,
                        lastUsedTimestamp = lastUsedMap[meta.packageName] ?: 0L,
                        iconBitmap = meta.iconBitmap,
                        dailyLimitMinutes = rule?.dailyLimitMinutes ?: 0,
                        isBlocked = rule?.isBlocked ?: false
                    )
                }
                .sortedWith(
                    compareByDescending<AppUsageInfo> { it.usageMillisToday }
                        .thenByDescending { it.isBlocked || it.dailyLimitMinutes > 0 }
                        .thenBy { it.appName.lowercase(Locale.getDefault()) }
                )

            val totalMillis = mergedApps.sumOf { it.usageMillisToday }
            UsageSnapshot(
                hasUsagePermission = hasPermission,
                apps = mergedApps,
                totalUsageMillisToday = totalMillis,
                weeklyBars = weeklyBars
            )
        }

    private fun queryLaunchableApps(): Map<String, InstalledAppMeta> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val result = linkedMapOf<String, InstalledAppMeta>()
        for (info in resolveInfos) {
            val appInfo = info.activityInfo?.applicationInfo ?: continue
            val pkg = appInfo.packageName ?: continue
            if (result.containsKey(pkg)) continue

            val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
            val category = resolveCategoryLabel(appInfo)
            val icon = iconCache.getOrPut(pkg) {
                runCatching { drawableToBitmap(info.loadIcon(pm)) }.getOrNull()
            }
            result[pkg] = InstalledAppMeta(
                packageName = pkg,
                appName = label,
                categoryLabel = category,
                iconBitmap = icon
            )
        }
        return result
    }

    private fun computeTodayForegroundDurations(
        usageManager: UsageStatsManager
    ): Pair<Map<String, Long>, Map<String, Long>> {
        val now = System.currentTimeMillis()
        val startOfDay = startOfDayMillis(0)

        val durations = mutableMapOf<String, Long>()
        val lastUsed = mutableMapOf<String, Long>()
        val activeStart = mutableMapOf<String, Long>()

        val events = runCatching { usageManager.queryEvents(startOfDay, now) }.getOrNull()
        if (events != null) {
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED,
                    @Suppress("DEPRECATION")
                    UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                        if (!activeStart.containsKey(pkg)) {
                            activeStart[pkg] = event.timeStamp
                        }
                        val prevLast = lastUsed[pkg] ?: 0L
                        if (event.timeStamp > prevLast) {
                            lastUsed[pkg] = event.timeStamp
                        }
                    }

                    UsageEvents.Event.ACTIVITY_PAUSED,
                    @Suppress("DEPRECATION")
                    UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                        val start = activeStart.remove(pkg)
                        if (start != null && event.timeStamp > start) {
                            durations[pkg] = (durations[pkg] ?: 0L) + (event.timeStamp - start)
                        }
                        val prevLast = lastUsed[pkg] ?: 0L
                        if (event.timeStamp > prevLast) {
                            lastUsed[pkg] = event.timeStamp
                        }
                    }
                }
            }
            // Close out any app still in foreground up to now
            for ((pkg, start) in activeStart) {
                if (now > start) {
                    durations[pkg] = (durations[pkg] ?: 0L) + (now - start)
                }
            }
        }

        // Fallback to queryUsageStats if queryEvents returned nothing on devices with aggregated buckets
        if (durations.isEmpty()) {
            val stats = runCatching {
                usageManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDay, now)
            }.getOrNull().orEmpty()
            for (stat in stats) {
                if (stat.totalTimeInForeground > 0L) {
                    durations[stat.packageName] =
                        (durations[stat.packageName] ?: 0L) + stat.totalTimeInForeground
                    val prevLast = lastUsed[stat.packageName] ?: 0L
                    if (stat.lastTimeUsed > prevLast) {
                        lastUsed[stat.packageName] = stat.lastTimeUsed
                    }
                }
            }
        }

        return durations to lastUsed
    }

    private fun computeSevenDayTrend(usageManager: UsageStatsManager): List<DailyUsageBar> {
        val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
        val bars = mutableListOf<DailyUsageBar>()
        val now = System.currentTimeMillis()

        for (offset in 6 downTo 0) {
            val dayStart = startOfDayMillis(-offset)
            val dayEnd = if (offset == 0) now else startOfDayMillis(-(offset - 1)) - 1L
            val cal = Calendar.getInstance().apply { timeInMillis = dayStart }
            val label = dayFormat.format(cal.time).take(3)

            val totalMs = if (offset == 0) {
                computeTodayForegroundDurations(usageManager).first.values.sum()
            } else {
                val stats = runCatching {
                    usageManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, dayStart, dayEnd)
                }.getOrNull().orEmpty()
                stats.sumOf { it.totalTimeInForeground }
            }

            bars += DailyUsageBar(
                dayLabel = label,
                minutes = (totalMs / 60_000L).toInt(),
                isToday = offset == 0
            )
        }
        return bars
    }

    private fun buildEmptySevenDayTrend(): List<DailyUsageBar> {
        val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
        return (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            DailyUsageBar(
                dayLabel = dayFormat.format(cal.time).take(3),
                minutes = 0,
                isToday = offset == 0
            )
        }
    }

    private fun startOfDayMillis(dayOffset: Int): Long {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, dayOffset)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun resolveCategoryLabel(appInfo: ApplicationInfo): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return "Apps"
        return when (appInfo.category) {
            ApplicationInfo.CATEGORY_GAME -> "Games"
            ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_AUDIO -> "Media"
            ApplicationInfo.CATEGORY_SOCIAL -> "Social"
            ApplicationInfo.CATEGORY_NEWS -> "News"
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> "Productivity"
            ApplicationInfo.CATEGORY_MAPS -> "Navigation"
            else -> "Apps"
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, 96, 96, true)
        }
        val size = 96
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
