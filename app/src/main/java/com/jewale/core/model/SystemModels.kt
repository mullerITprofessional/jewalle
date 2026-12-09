package com.jewale.core.model

enum class ScanStatus {
    SAFE, SUSPICIOUS, MALICIOUS, UNSUPPORTED, INCOMPLETE
}

data class ScanResult(
    val id: String,
    val fileName: String,
    val filePath: String,
    val fileSize: Long,
    val fileType: String,
    val sha256: String,
    val scanTime: Long,
    val status: ScanStatus,
    val riskScore: Int,
    val indicators: List<String> = emptyList(),
    val extractedPackageName: String? = null,
    val extractedVersionName: String? = null,
    val extractedPermissions: List<String> = emptyList()
)

data class LocationShareSession(
    val sessionId: String,
    val sharerName: String,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val lastUpdated: Long,
    val expiresAt: Long,
    val isActive: Boolean = true
)

data class DeviceSecurityStatus(
    val securityScore: Int = 98,
    val rating: String = "Excellent",
    val isVpnActive: Boolean = false,
    val totalApps: Int = 0,
    val totalConnections: Long = 0,
    val totalThreats: Int = 0,
    val totalSpamCalls: Int = 0,
    val ramUsagePercent: Int = 50,
    val availableRamMb: Long = 0,
    val totalRamMb: Long = 0,
    val uptimeMillis: Long = 0,
    val batteryPercent: Int = 100,
    val networkType: String = "Wi-Fi"
)
