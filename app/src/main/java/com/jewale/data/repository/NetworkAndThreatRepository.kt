package com.jewale.data.repository

import android.content.Context
import android.net.TrafficStats
import com.jewale.core.model.*
import com.jewale.data.database.ConnectionEntity
import com.jewale.data.database.JewaleDatabase
import com.jewale.data.database.ThreatEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class NetworkRepository(private val context: Context) {

    private val db = JewaleDatabase.getInstance(context)

    fun getRecentConnectionsFlow(limit: Int = 50): Flow<List<NetworkConnection>> {
        return db.connectionDao().getRecentFlow(limit).map { list ->
            list.map { it.toModel() }
        }
    }

    fun getSuspiciousConnectionsFlow(): Flow<List<NetworkConnection>> {
        return db.connectionDao().getSuspiciousFlow().map { list ->
            list.map { it.toModel() }
        }
    }

    fun getTotalUploadFlow(): Flow<Long> {
        return db.connectionDao().getTotalUploadBytesFlow().map { dbBytes ->
            val vpnBytes = dbBytes ?: 0L
            val deviceTx = TrafficStats.getTotalTxBytes()
            if (vpnBytes > 0) vpnBytes else if (deviceTx > 0) deviceTx else 0L
        }
    }

    fun getTotalDownloadFlow(): Flow<Long> {
        return db.connectionDao().getTotalDownloadBytesFlow().map { dbBytes ->
            val vpnBytes = dbBytes ?: 0L
            val deviceRx = TrafficStats.getTotalRxBytes()
            if (vpnBytes > 0) vpnBytes else if (deviceRx > 0) deviceRx else 0L
        }
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        db.connectionDao().clearAll()
    }

    private fun ConnectionEntity.toModel(): NetworkConnection {
        val conf = try { AttributionConfidence.valueOf(attributionConfidence) } catch (_: Exception) { AttributionConfidence.UNKNOWN }
        return NetworkConnection(
            id = id,
            timestamp = timestamp,
            sourceIp = sourceIp,
            destinationIp = destinationIp,
            sourcePort = sourcePort,
            destinationPort = destinationPort,
            protocol = protocol,
            domain = domain,
            uploadBytes = uploadBytes,
            downloadBytes = downloadBytes,
            appUid = appUid,
            appPackageName = appPackageName,
            appName = appName,
            attributionConfidence = conf,
            isSuspicious = isSuspicious,
            riskReason = riskReason
        )
    }
}

class ThreatRepository(private val context: Context) {

    private val db = JewaleDatabase.getInstance(context)

    fun getAllThreatsFlow(): Flow<List<SecurityFinding>> {
        return db.threatDao().getAllFlow().map { list ->
            list.map { it.toModel() }
        }
    }

    fun getRecentThreatsFlow(limit: Int = 5): Flow<List<SecurityFinding>> {
        return db.threatDao().getRecentFlow(limit).map { list ->
            list.map { it.toModel() }
        }
    }

    suspend fun updateThreatStatus(id: String, status: FindingStatus) = withContext(Dispatchers.IO) {
        db.threatDao().updateStatus(id, status.name)
    }

    /**
     * Performs a real security audit on installed applications and registers actual findings for apps with risky permission combinations.
     */
    suspend fun scanInstalledAppsForThreats(apps: List<AppSecurityInfo>): Int = withContext(Dispatchers.IO) {
        var newThreats = 0
        for (app in apps) {
            if (app.riskScore >= 45 && !app.isSystemApp) {
                val threatId = "perm-risk-${app.packageName}"
                val title = "High-Risk Permissions: ${app.appName}"
                val severity = if (app.riskScore >= 70) Severity.CRITICAL else Severity.HIGH
                val evidence = app.riskExplanations.joinToString("\n• ", prefix = "• ")
                val recommendation = "Review whether ${app.appName} genuinely requires these permissions. Consider revoking in Android App Settings."

                val entity = ThreatEntity(
                    id = threatId,
                    title = title,
                    description = "Application '${app.appName}' declares sensitive permission combinations that could allow background monitoring or data exfiltration.",
                    severity = severity.name,
                    confidence = 0.88f,
                    affectedTarget = "${app.appName} (${app.packageName})",
                    destination = null,
                    detectionSource = "Permission Risk Analyzer",
                    evidence = evidence,
                    recommendation = recommendation,
                    timestamp = app.lastUpdateTime.takeIf { it > 0 } ?: System.currentTimeMillis(),
                    status = FindingStatus.NEW.name
                )
                db.threatDao().insert(entity)
                newThreats++
            }
        }
        return@withContext newThreats
    }

    private fun ThreatEntity.toModel(): SecurityFinding {
        val s = try { Severity.valueOf(severity) } catch (_: Exception) { Severity.MEDIUM }
        val st = try { FindingStatus.valueOf(status) } catch (_: Exception) { FindingStatus.NEW }
        return SecurityFinding(
            id = id,
            title = title,
            description = description,
            severity = s,
            confidence = confidence,
            affectedTarget = affectedTarget,
            destination = destination,
            detectionSource = detectionSource,
            evidence = evidence,
            recommendation = recommendation,
            timestamp = timestamp,
            status = st
        )
    }
}
