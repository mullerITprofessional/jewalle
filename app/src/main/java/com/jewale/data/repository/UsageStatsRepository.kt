package com.jewale.data.repository

import android.app.AppOpsManager
import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Process
import android.provider.Settings
import com.jewale.core.model.AppUsageInfo
import com.jewale.core.model.DailyUsageSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

class UsageStatsRepository(private val context: Context) {

    private val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
    private val pm = context.packageManager

    fun hasUsagePermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun getUsageAccessSettingsIntent(): Intent {
        return Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
    }

    fun openUsageAccessSettings() {
        try {
            val intent = getUsageAccessSettingsIntent().apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {}
    }

    suspend fun getDailyUsageSummary(targetMinutes: Long = 180): DailyUsageSummary {
        return getTodayUsageSummary(targetMinutes * 60 * 1000L)
    }

    suspend fun getTodayAppUsage(): List<AppUsageInfo> {
        return getTodayUsageSummary().appUsages
    }

    suspend fun getTodayUsageSummary(targetDurationMillis: Long = 4 * 3600 * 1000L): DailyUsageSummary = withContext(Dispatchers.IO) {
        if (!hasUsagePermission() || usm == null) {
            return@withContext DailyUsageSummary(targetScreenTimeMillis = targetDurationMillis)
        }

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startTime = calendar.timeInMillis
        val endTime = System.currentTimeMillis()

        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, endTime)
        if (stats.isNullOrEmpty()) {
            return@withContext DailyUsageSummary(targetScreenTimeMillis = targetDurationMillis)
        }

        val appUsageList = mutableListOf<AppUsageInfo>()
        var totalScreenTime = 0L

        // Group by package name and aggregate time
        val aggregatedMap = mutableMapOf<String, Pair<Long, Long>>() // pkg -> (time, lastUsed)
        for (stat in stats) {
            if (stat.totalTimeInForeground <= 0) continue
            val existing = aggregatedMap[stat.packageName]
            val newTime = (existing?.first ?: 0L) + stat.totalTimeInForeground
            val lastUsed = maxOf(existing?.second ?: 0L, stat.lastTimeUsed)
            aggregatedMap[stat.packageName] = Pair(newTime, lastUsed)
        }

        for ((pkg, pair) in aggregatedMap) {
            val (time, lastUsed) = pair
            val appName = try {
                val appInfo = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(appInfo).toString()
            } catch (_: Exception) {
                pkg.substringAfterLast(".")
            }

            // Exclude system launchers or self if desired, but keep transparency
            totalScreenTime += time
            appUsageList.add(
                AppUsageInfo(
                    packageName = pkg,
                    appName = appName,
                    foregroundTimeMillis = time,
                    lastTimeUsed = lastUsed
                )
            )
        }

        // Sort by usage time descending
        val sortedApps = appUsageList.sortedByDescending { it.foregroundTimeMillis }

        DailyUsageSummary(
            totalScreenTimeMillis = totalScreenTime,
            appUsages = sortedApps,
            targetScreenTimeMillis = targetDurationMillis
        )
    }
}
