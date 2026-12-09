package com.jewale.core.model

enum class CallerStatus {
    UNKNOWN, ALLOWED, BLOCKED, REPORTED
}

data class CallerInfo(
    val id: Long = 0,
    val phoneNumber: String,
    val contactName: String? = null,
    val country: String = "Ethiopia",
    val countryCode: String = "+251",
    val region: String = "Addis Ababa",
    val carrier: String = "Ethio Telecom",
    val numberType: String = "Mobile",
    val spamScore: Int = 0, // 0 - 100
    val reportsCount: Int = 0,
    val isSpam: Boolean = false,
    val status: CallerStatus = CallerStatus.UNKNOWN,
    val lastTimestamp: Long = System.currentTimeMillis()
)
