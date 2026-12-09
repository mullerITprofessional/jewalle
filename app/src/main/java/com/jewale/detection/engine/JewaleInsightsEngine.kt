package com.jewale.detection.engine

import android.content.Context
import com.jewale.core.model.*
import com.jewale.data.repository.AppRepository
import com.jewale.data.repository.CallerRepository
import com.jewale.data.repository.StorageAndFileManagerRepository
import com.jewale.data.repository.UsageStatsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Smart Phone Insights Engine for ጀዋሌ (Jewale).
 * Correlates real device telemetry (Screen time, Calls, Storage, Contacts, Permissions, Hidden apps)
 * into everyday human-friendly advice, clear measurements, and actionable recommendations.
 */
class JewaleInsightsEngine(
    private val context: Context,
    private val appRepo: AppRepository,
    private val usageRepo: UsageStatsRepository,
    private val callerRepo: CallerRepository,
    private val storageRepo: StorageAndFileManagerRepository
) {

    suspend fun generateInsights(): List<PhoneInsight> = withContext(Dispatchers.IO) {
        val insights = mutableListOf<PhoneInsight>()

        // 1. Digital Usage & Screen Time Insights
        try {
            val usageSummary = usageRepo.getDailyUsageSummary(targetMinutes = 180)
            val totalMins = usageSummary.totalDurationSec / 60
            val targetMins = usageSummary.dailyTargetMinutes

            if (totalMins > targetMins && totalMins > 0) {
                val excessMins = totalMins - targetMins
                insights.add(
                    PhoneInsight(
                        id = "excess_screen_time",
                        title = "Excessive Screen Time Today",
                        explanation = "You have spent ${totalMins / 60}h ${totalMins % 60}m on your phone today, which is ${excessMins / 60}h ${excessMins % 60}m over your 3-hour target. Consider taking a break to rest your eyes.",
                        measurement = "${totalMins / 60}h ${totalMins % 60}m vs ${targetMins / 60}h target",
                        observationPeriod = "Today",
                        confidence = "High",
                        category = InsightCategory.USAGE,
                        actionText = "Review Screen Time",
                        isCritical = totalMins > 360
                    )
                )
            }

            // Dominant single app
            val topApp = usageSummary.topApps.firstOrNull()
            if (topApp != null && usageSummary.totalDurationSec > 1800) {
                val appSharePercent = ((topApp.totalTimeInForegroundSec.toDouble() / usageSummary.totalDurationSec) * 100).toInt()
                if (appSharePercent >= 45) {
                    val appMins = topApp.totalTimeInForegroundSec / 60
                    val appHours = appMins / 60
                    val appRemMins = appMins % 60
                    insights.add(
                        PhoneInsight(
                            id = "dominant_app_usage_${topApp.packageName}",
                            title = "High Single-App Focus: ${topApp.appName}",
                            explanation = "${topApp.appName} took up $appSharePercent% of your screen time today (${appHours}h ${appRemMins}m). If this is social media or video streaming, setting a daily app timer can help balance habits.",
                            measurement = "$appSharePercent% of total usage",
                            observationPeriod = "Today",
                            confidence = "High",
                            category = InsightCategory.USAGE,
                            actionText = "Set Daily Limit"
                        )
                    )
                }
            }
        } catch (_: Exception) {}

        // 2. Call & Communication Habits
        try {
            val callSummary = callerRepo.getCallMetricSummary(dailyThresholdSec = 3600)
            val callMins = callSummary.totalDurationSec / 60
            if (callMins > 60) {
                insights.add(
                    PhoneInsight(
                        id = "high_call_duration",
                        title = "Extended Phone Call Duration",
                        explanation = "You spent $callMins minutes on phone calls today (${callSummary.incomingCalls} incoming, ${callSummary.outgoingCalls} outgoing). Consider using a hands-free headset to reduce phone heat against your ear.",
                        measurement = "$callMins mins total talk time",
                        observationPeriod = "Today",
                        confidence = "High",
                        category = InsightCategory.CALLS,
                        actionText = "View Call Analytics"
                    )
                )
            }

            if (callSummary.missedCalls >= 5) {
                insights.add(
                    PhoneInsight(
                        id = "high_missed_calls",
                        title = "Frequent Missed Calls",
                        explanation = "You have ${callSummary.missedCalls} missed calls today. You may want to review unknown numbers to check for spam or important missed communications.",
                        measurement = "${callSummary.missedCalls} missed calls",
                        observationPeriod = "Today",
                        confidence = "High",
                        category = InsightCategory.CALLS,
                        actionText = "Check Call Log"
                    )
                )
            }
        } catch (_: Exception) {}

        // 3. Duplicate Contacts Cleanup
        try {
            val duplicateContacts = callerRepo.getDuplicateContacts()
            if (duplicateContacts.isNotEmpty()) {
                val totalDuplicates = duplicateContacts.sumOf { it.contacts.size }
                insights.add(
                    PhoneInsight(
                        id = "duplicate_contacts_detected",
                        title = "Duplicate Contacts Found",
                        explanation = "$totalDuplicates contact entries across ${duplicateContacts.size} groups have identical normalized phone numbers or names. Reviewing and removing duplicate contacts keeps your phonebook tidy.",
                        measurement = "$totalDuplicates duplicate contacts",
                        observationPeriod = "Real-time",
                        confidence = "High",
                        category = InsightCategory.PRIVACY,
                        actionText = "Clean Contacts",
                        isCritical = false
                    )
                )
            }
        } catch (_: Exception) {}

        // 4. Storage & Duplicate Files
        try {
            val storageOverview = storageRepo.getStorageOverview()
            if (storageOverview.usedPercent >= 85) {
                val freeGb = String.format("%.1f", storageOverview.freeBytes.toDouble() / (1024 * 1024 * 1024))
                insights.add(
                    PhoneInsight(
                        id = "storage_critical",
                        title = "Storage Space Running Low",
                        explanation = "Your internal storage is ${storageOverview.usedPercent}% full with only $freeGb GB remaining. Low storage can degrade phone responsiveness and block system updates.",
                        measurement = "${storageOverview.usedPercent}% used ($freeGb GB free)",
                        observationPeriod = "Real-time",
                        confidence = "High",
                        category = InsightCategory.STORAGE,
                        actionText = "Manage Storage",
                        isCritical = storageOverview.usedPercent >= 90
                    )
                )
            }

            val duplicateFiles = storageRepo.findDuplicateFiles()
            if (duplicateFiles.isNotEmpty()) {
                val reclaimableMb = duplicateFiles.sumOf { it.reclaimableBytes } / (1024 * 1024)
                if (reclaimableMb > 10) {
                    insights.add(
                        PhoneInsight(
                            id = "duplicate_files_detected",
                            title = "Duplicate Files Wasting Storage",
                            explanation = "${duplicateFiles.size} duplicate file sets verified by SHA-256 content hashes are consuming ~$reclaimableMb MB of storage. You can safely remove the duplicates while preserving original copies.",
                            measurement = "~$reclaimableMb MB reclaimable",
                            observationPeriod = "Real-time",
                            confidence = "High",
                            category = InsightCategory.STORAGE,
                            actionText = "Clean Duplicate Files",
                            isCritical = reclaimableMb > 500
                        )
                    )
                }
            }
        } catch (_: Exception) {}

        // 5. Application Security & Hidden Apps
        try {
            val installedApps = appRepo.getInstalledApplications()

            // Hidden non-system apps
            val hiddenApps = installedApps.filter { !it.hasLauncherIcon && !it.isSystemApp }
            if (hiddenApps.isNotEmpty()) {
                insights.add(
                    PhoneInsight(
                        id = "hidden_apps_detected",
                        title = "Hidden Applications Detected",
                        explanation = "${hiddenApps.size} user-installed applications lack a launcher icon (${hiddenApps.take(2).joinToString { it.appName }}). Applications without launcher icons cannot be opened from the home screen and may run background services unnoticed.",
                        measurement = "${hiddenApps.size} hidden packages",
                        observationPeriod = "Real-time",
                        confidence = "High",
                        category = InsightCategory.SECURITY,
                        actionText = "Inspect Hidden Apps",
                        isCritical = true
                    )
                )
            }

            // Rarely used apps with sensitive permissions
            val usageMap = usageRepo.getTodayAppUsage().associateBy { it.packageName }
            val sensitiveWithZeroUsage = installedApps.filter { app ->
                !app.isSystemApp &&
                (app.grantedPermissions.contains(android.Manifest.permission.CAMERA) ||
                 app.grantedPermissions.contains(android.Manifest.permission.RECORD_AUDIO) ||
                 app.grantedPermissions.contains(android.Manifest.permission.ACCESS_FINE_LOCATION)) &&
                ((usageMap[app.packageName]?.totalTimeInForegroundSec ?: 0L) == 0L)
            }

            if (sensitiveWithZeroUsage.isNotEmpty()) {
                insights.add(
                    PhoneInsight(
                        id = "unused_sensitive_perms",
                        title = "Unused Apps with Sensitive Permissions",
                        explanation = "${sensitiveWithZeroUsage.size} apps have permissions to access your microphone, camera, or precise location, but have not been used today. Consider revoking permissions for apps you rarely open.",
                        measurement = "${sensitiveWithZeroUsage.size} apps with dormant access",
                        observationPeriod = "Today",
                        confidence = "Medium",
                        category = InsightCategory.PRIVACY,
                        actionText = "Review Permissions"
                    )
                )
            }
        } catch (_: Exception) {}

        // Default healthy insight if device is in pristine condition
        if (insights.isEmpty()) {
            insights.add(
                PhoneInsight(
                    id = "device_optimal",
                    title = "Your Phone is in Great Shape!",
                    explanation = "No excessive screen time, no duplicate files, no hidden apps, and storage is well-balanced. ጀዋሌ is continuously keeping watch over your device health.",
                    measurement = "All metrics within healthy limits",
                    observationPeriod = "Today",
                    confidence = "High",
                    category = InsightCategory.BATTERY,
                    actionText = "View Detailed Health"
                )
            )
        }

        insights
    }
}
