package com.jewale.data.repository

import android.app.ActivityManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import com.jewale.core.model.AppSecurityInfo
import com.jewale.core.model.DeviceSecurityStatus
import com.jewale.core.model.RiskLevel
import com.jewale.data.database.JewaleDatabase
import com.jewale.detection.rules.PermissionRiskAnalyzer
import com.jewale.monitoring.vpn.JewaleVpnService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext

class AppRepository(private val context: Context) {

    private val db = JewaleDatabase.getInstance(context)
    private val pm = context.packageManager

    suspend fun getInstalledApplications(): List<AppSecurityInfo> = withContext(Dispatchers.IO) {
        val apps = mutableListOf<AppSecurityInfo>()
        val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)

        val usageMap = getForegroundUsageMap()

        for (pkg in packages) {
            val appInfo = pkg.applicationInfo ?: continue
            val appName = pm.getApplicationLabel(appInfo).toString()
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0

            val requested = pkg.requestedPermissions?.toList() ?: emptyList()
            val sensitive = requested.filter { p ->
                val pl = p.lowercase()
                pl.contains("accessibility") || pl.contains("alert_window") ||
                pl.contains("sms") || pl.contains("location") ||
                pl.contains("camera") || pl.contains("record_audio") ||
                pl.contains("install_packages")
            }

            val hasLauncher = pm.getLaunchIntentForPackage(pkg.packageName) != null
            val isEnabled = appInfo.enabled

            val baseApp = AppSecurityInfo(
                packageName = pkg.packageName,
                appName = appName,
                versionName = pkg.versionName ?: "1.0",
                versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkg.longVersionCode else pkg.versionCode.toLong(),
                targetSdk = appInfo.targetSdkVersion,
                isSystemApp = isSystem,
                installTime = pkg.firstInstallTime,
                lastUpdateTime = pkg.lastUpdateTime,
                requestedPermissions = requested,
                grantedPermissions = requested, // Best effort
                sensitivePermissions = sensitive,
                foregroundTimeMillis = usageMap[pkg.packageName] ?: 0L,
                hasLauncherIcon = hasLauncher,
                isEnabled = isEnabled
            )

            val evaluation = PermissionRiskAnalyzer.evaluate(baseApp)
            apps.add(
                baseApp.copy(
                    riskScore = evaluation.riskScore,
                    riskLevel = evaluation.riskLevel,
                    riskExplanations = evaluation.explanations
                )
            )
        }

        // Sort by risk descending, then by app name
        apps.sortedWith(compareByDescending<AppSecurityInfo> { it.riskScore }.thenBy { it.appName })
    }

    private fun getForegroundUsageMap(): Map<String, Long> {
        val map = mutableMapOf<String, Long>()
        try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            val endTime = System.currentTimeMillis()
            val startTime = endTime - 24 * 60 * 60 * 1000L // past 24h
            val stats = usm?.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, endTime)
            stats?.forEach { stat ->
                map[stat.packageName] = stat.totalTimeInForeground
            }
        } catch (_: Exception) {}
        return map
    }

    fun getDeviceSecurityStatusFlow(): Flow<DeviceSecurityStatus> {
        return combine(
            JewaleVpnService.isMonitoring,
            db.connectionDao().getConnectionCountFlow(),
            db.threatDao().getActiveThreatCountFlow(),
            db.callerDao().getSpamCountFlow()
        ) { isMonitoring, connCount, threatCount, spamCount ->
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)

            val totalMb = memInfo.totalMem / (1024 * 1024)
            val availMb = memInfo.availMem / (1024 * 1024)
            val usedMb = totalMb - availMb
            val ramPercent = if (totalMb > 0) ((usedMb.toDouble() / totalMb) * 100).toInt() else 50

            // Transparent, explainable device risk calculation
            var score = 100
            if (!isMonitoring) score -= 15
            score -= (threatCount * 12).coerceAtMost(50)
            score -= (spamCount * 3).coerceAtMost(15)
            val finalScore = score.coerceIn(10, 100)

            val rating = when {
                finalScore >= 90 -> "Excellent"
                finalScore >= 75 -> "Good"
                finalScore >= 50 -> "Moderate"
                else -> "At Risk"
            }

            DeviceSecurityStatus(
                securityScore = finalScore,
                rating = rating,
                isVpnActive = isMonitoring,
                totalApps = 0, // populated on UI load
                totalConnections = connCount,
                totalThreats = threatCount,
                totalSpamCalls = spamCount,
                ramUsagePercent = ramPercent,
                availableRamMb = availMb,
                totalRamMb = totalMb,
                uptimeMillis = SystemClock.elapsedRealtime(),
                batteryPercent = 95
            )
        }.flowOn(Dispatchers.IO)
    }
}
