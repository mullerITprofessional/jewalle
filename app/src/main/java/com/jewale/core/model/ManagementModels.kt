package com.jewale.core.model

// --- Digital Usage & Screen Time Models ---
data class AppUsageInfo(
    val packageName: String,
    val appName: String,
    val foregroundTimeMillis: Long,
    val lastTimeUsed: Long
) {
    val totalTimeInForegroundSec: Long
        get() = foregroundTimeMillis / 1000L
}

data class DailyUsageSummary(
    val totalScreenTimeMillis: Long = 0L,
    val appUsages: List<AppUsageInfo> = emptyList(),
    val targetScreenTimeMillis: Long = 4 * 3600 * 1000L // default 4-hour daily target
) {
    val totalDurationSec: Long
        get() = totalScreenTimeMillis / 1000L
    val dailyTargetMinutes: Long
        get() = targetScreenTimeMillis / (60 * 1000L)
    val topApps: List<AppUsageInfo>
        get() = appUsages
}

// --- Call Analytics & Contact Management Models ---
data class CallMetricSummary(
    val totalCalls: Int = 0,
    val totalIncomingDurationSec: Long = 0L,
    val totalOutgoingDurationSec: Long = 0L,
    val totalDurationSec: Long = 0L,
    val incomingCalls: Int = 0,
    val outgoingCalls: Int = 0,
    val missedCalls: Int = 0,
    val mostCalledContact: String? = null,
    val mostCalledCount: Int = 0,
    val mostTalkedContact: String? = null,
    val mostTalkedDurationSec: Long = 0L,
    val dailyDurationThresholdSec: Long = 3600L // default 1 hour
)

data class ContactItem(
    val id: String,
    val name: String,
    val phoneNumbers: List<String>,
    val normalizedNumber: String,
    val accountType: String? = null,
    val hasMultipleNumbers: Boolean = false
)

enum class DuplicateContactType {
    EXACT_NUMBER,
    SAME_NAME,
    MULTIPLE_ENTRIES
}

data class DuplicateContactGroup(
    val normalizedKey: String,
    val type: DuplicateContactType,
    val contacts: List<ContactItem>
) {
    val primaryIdentifier: String
        get() = contacts.firstOrNull()?.name ?: normalizedKey
}

// --- Storage, File Management & Duplicate Cleaner Models ---
data class StorageOverview(
    val totalBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val imagesBytes: Long = 0L,
    val videosBytes: Long = 0L,
    val audioBytes: Long = 0L,
    val documentsBytes: Long = 0L,
    val downloadsBytes: Long = 0L,
    val apksBytes: Long = 0L
) {
    val usedPercent: Int
        get() = if (totalBytes > 0) ((usedBytes.toDouble() / totalBytes) * 100).toInt() else 0
}

enum class FileCategory {
    ALL,
    IMAGES,
    VIDEOS,
    AUDIO,
    DOCUMENTS,
    ARCHIVES,
    APKS,
    DOWNLOADS,
    OTHER
}

data class FileItem(
    val uriString: String,
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val lastModified: Long,
    val mimeType: String,
    val extension: String,
    val category: FileCategory = FileCategory.OTHER,
    val sha256: String? = null,
    val isSuspicious: Boolean = false
)

data class DuplicateFileGroup(
    val fileKey: String,
    val original: FileItem,
    val duplicates: List<FileItem>,
    val reclaimableBytes: Long
)

// --- Smart Phone Insights Models ---
enum class InsightCategory {
    USAGE,
    CALLS,
    STORAGE,
    PRIVACY,
    SECURITY,
    BATTERY
}

data class PhoneInsight(
    val id: String,
    val title: String,
    val explanation: String,
    val measurement: String,
    val observationPeriod: String = "Today",
    val confidence: String = "High",
    val category: InsightCategory,
    val actionText: String? = null,
    val isCritical: Boolean = false
)
