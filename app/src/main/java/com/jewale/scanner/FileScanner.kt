package com.jewale.scanner

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import com.jewale.core.model.ScanResult
import com.jewale.core.model.ScanStatus
import com.jewale.data.database.JewaleDatabase
import com.jewale.data.database.ScanEntity
import com.jewale.detection.indicators.LocalIocDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

class FileScanner(private val context: Context) {

    private val db = JewaleDatabase.getInstance(context)

    suspend fun scanUri(uri: Uri, displayName: String): ScanResult = withContext(Dispatchers.IO) {
        val scanId = UUID.randomUUID().toString()
        val tempFile = File(context.cacheDir, "scan_${System.currentTimeMillis()}_$displayName")

        try {
            // Copy URI stream to temp file to inspect SHA-256 and parse APK structure
            val digest = MessageDigest.getInstance("SHA-256")
            var fileSize = 0L

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        digest.update(buffer, 0, bytesRead)
                        output.write(buffer, 0, bytesRead)
                        fileSize += bytesRead
                    }
                }
            }

            val sha256 = digest.digest().joinToString("") { "%02x".format(it) }
            val isApk = displayName.endsWith(".apk", ignoreCase = true)

            var extractedPackageName: String? = null
            var extractedVersionName: String? = null
            val extractedPermissions = mutableListOf<String>()
            val indicators = mutableListOf<String>()
            var riskScore = 0

            // 1. Hash check against offline threat intelligence IOCs
            val hashMatch = LocalIocDatabase.matchHash(sha256)
            if (hashMatch != null) {
                indicators.add("CRITICAL: Matches known malicious file hash in threat database (${hashMatch.threatName}).")
                riskScore += 95
            }

            // 2. APK Static Inspection (if APK file)
            if (isApk) {
                try {
                    val archiveInfo = context.packageManager.getPackageArchiveInfo(
                        tempFile.absolutePath,
                        PackageManager.GET_PERMISSIONS or PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES
                    )

                    if (archiveInfo != null) {
                        extractedPackageName = archiveInfo.packageName
                        extractedVersionName = archiveInfo.versionName
                        archiveInfo.requestedPermissions?.let { perms ->
                            extractedPermissions.addAll(perms)
                        }

                        // Inspect sensitive permissions
                        val permsLower = extractedPermissions.map { it.lowercase() }
                        if (permsLower.any { it.contains("bind_accessibility_service") }) {
                            indicators.add("Declares Accessibility Service: can observe user UI actions.")
                            riskScore += 30
                        }
                        if (permsLower.any { it.contains("system_alert_window") }) {
                            indicators.add("Requests Overlay (System Alert Window) permission.")
                            riskScore += 20
                        }
                        if (permsLower.any { it.contains("sms") }) {
                            indicators.add("Requests SMS read/send permissions.")
                            riskScore += 25
                        }
                        if (permsLower.any { it.contains("request_install_packages") }) {
                            indicators.add("Capability to request installation of secondary APK packages.")
                            riskScore += 15
                        }
                    } else {
                        indicators.add("APK package metadata could not be fully parsed (corrupted or malformed archive).")
                        riskScore += 20
                    }
                } catch (e: Exception) {
                    indicators.add("APK inspection warning: ${e.localizedMessage}")
                }
            }

            val status = when {
                hashMatch != null -> ScanStatus.MALICIOUS
                riskScore >= 40 -> ScanStatus.SUSPICIOUS
                else -> ScanStatus.SAFE
            }

            val result = ScanResult(
                id = scanId,
                fileName = displayName,
                filePath = tempFile.absolutePath,
                fileSize = fileSize,
                fileType = if (isApk) "Android Package (APK)" else "Generic File",
                sha256 = sha256,
                scanTime = System.currentTimeMillis(),
                status = status,
                riskScore = riskScore.coerceIn(0, 100),
                indicators = indicators,
                extractedPackageName = extractedPackageName,
                extractedVersionName = extractedVersionName,
                extractedPermissions = extractedPermissions
            )

            // Save to Room
            db.scanDao().insert(
                ScanEntity(
                    id = result.id,
                    fileName = result.fileName,
                    filePath = result.filePath,
                    fileSize = result.fileSize,
                    fileType = result.fileType,
                    sha256 = result.sha256,
                    scanTime = result.scanTime,
                    status = result.status.name,
                    riskScore = result.riskScore,
                    indicatorsCsv = result.indicators.joinToString(";;"),
                    extractedPackageName = result.extractedPackageName,
                    extractedVersionName = result.extractedVersionName,
                    extractedPermissionsCsv = result.extractedPermissions.joinToString(";;")
                )
            )

            return@withContext result
        } finally {
            // Clean up temporary file safely
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }
}
