package com.jewale.core.model

enum class AttributionConfidence {
    CONFIRMED, BEST_EFFORT, UNKNOWN
}

data class NetworkConnection(
    val id: Long = 0,
    val timestamp: Long,
    val sourceIp: String,
    val destinationIp: String,
    val sourcePort: Int,
    val destinationPort: Int,
    val protocol: String, // TCP, UDP, DNS
    val domain: String? = null,
    val uploadBytes: Long = 0,
    val downloadBytes: Long = 0,
    val appUid: Int? = null,
    val appPackageName: String? = null,
    val appName: String? = null,
    val attributionConfidence: AttributionConfidence = AttributionConfidence.UNKNOWN,
    val isSuspicious: Boolean = false,
    val riskReason: String? = null
)
