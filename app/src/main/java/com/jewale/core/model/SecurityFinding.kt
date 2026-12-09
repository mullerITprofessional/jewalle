package com.jewale.core.model

enum class Severity {
    CRITICAL, HIGH, MEDIUM, LOW, INFO
}

enum class FindingStatus {
    NEW, INVESTIGATING, CONFIRMED, FALSE_POSITIVE, RESOLVED, DISMISSED
}

data class SecurityFinding(
    val id: String,
    val title: String,
    val description: String,
    val severity: Severity,
    val confidence: Float,
    val affectedTarget: String,
    val destination: String? = null,
    val detectionSource: String,
    val evidence: String,
    val recommendation: String,
    val timestamp: Long,
    val status: FindingStatus = FindingStatus.NEW
)
