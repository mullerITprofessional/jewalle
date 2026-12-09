package com.jewale.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.jewale.core.model.*

@Entity(tableName = "connections")
data class ConnectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val sourceIp: String,
    val destinationIp: String,
    val sourcePort: Int,
    val destinationPort: Int,
    val protocol: String,
    val domain: String?,
    val uploadBytes: Long,
    val downloadBytes: Long,
    val appUid: Int?,
    val appPackageName: String?,
    val appName: String?,
    val attributionConfidence: String,
    val isSuspicious: Boolean,
    val riskReason: String?
)

@Entity(tableName = "threats")
data class ThreatEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val severity: String,
    val confidence: Float,
    val affectedTarget: String,
    val destination: String?,
    val detectionSource: String,
    val evidence: String,
    val recommendation: String,
    val timestamp: Long,
    val status: String
)

@Entity(tableName = "callers")
data class CallerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val phoneNumber: String,
    val contactName: String?,
    val country: String,
    val countryCode: String,
    val region: String,
    val carrier: String,
    val numberType: String,
    val spamScore: Int,
    val reportsCount: Int,
    val isSpam: Boolean,
    val status: String,
    val lastTimestamp: Long
)

@Entity(tableName = "scans")
data class ScanEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val filePath: String,
    val fileSize: Long,
    val fileType: String,
    val sha256: String,
    val scanTime: Long,
    val status: String,
    val riskScore: Int,
    val indicatorsCsv: String,
    val extractedPackageName: String?,
    val extractedVersionName: String?,
    val extractedPermissionsCsv: String
)
