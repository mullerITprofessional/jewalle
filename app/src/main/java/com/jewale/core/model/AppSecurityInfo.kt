package com.jewale.core.model

enum class RiskLevel {
    SAFE, LOW, MEDIUM, HIGH, CRITICAL
}

data class AppSecurityInfo(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val targetSdk: Int,
    val isSystemApp: Boolean,
    val installTime: Long,
    val lastUpdateTime: Long,
    val requestedPermissions: List<String> = emptyList(),
    val grantedPermissions: List<String> = emptyList(),
    val sensitivePermissions: List<String> = emptyList(),
    val riskScore: Int = 0, // 0 - 100
    val riskLevel: RiskLevel = RiskLevel.SAFE,
    val riskExplanations: List<String> = emptyList(),
    val foregroundTimeMillis: Long = 0,
    val lastUsedTimestamp: Long = 0,
    val hasLauncherIcon: Boolean = true,
    val isEnabled: Boolean = true
)
