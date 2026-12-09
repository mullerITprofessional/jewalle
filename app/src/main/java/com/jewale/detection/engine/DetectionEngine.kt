package com.jewale.detection.engine

import android.content.Context
import com.jewale.core.model.FindingStatus
import com.jewale.core.model.NetworkConnection
import com.jewale.core.model.SecurityFinding
import com.jewale.data.database.JewaleDatabase
import com.jewale.data.database.ThreatEntity
import com.jewale.detection.rules.BeaconingRule
import com.jewale.detection.rules.MaliciousDestinationRule
import com.jewale.detection.rules.SuspiciousDnsRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

class DetectionEngine(private val context: Context) {

    private val rules: List<DetectionRule> = listOf(
        MaliciousDestinationRule(),
        SuspiciousDnsRule(),
        BeaconingRule()
    )

    private val db = JewaleDatabase.getInstance(context)
    private val scope = CoroutineScope(Dispatchers.IO)
    private val deduplicationCache = ConcurrentHashMap<String, Long>()

    fun processConnection(connection: NetworkConnection) {
        scope.launch {
            for (rule in rules) {
                val finding = rule.evaluate(connection)
                if (finding != null) {
                    val dedupKey = "${finding.title}_${finding.affectedTarget}"
                    val lastSeen = deduplicationCache[dedupKey] ?: 0L
                    val now = System.currentTimeMillis()

                    // Deduplicate identical alerts within 10 minutes to prevent alert storms
                    if (now - lastSeen > 10 * 60 * 1000L) {
                        deduplicationCache[dedupKey] = now
                        saveFinding(finding)
                    }
                }
            }
        }
    }

    suspend fun saveFinding(finding: SecurityFinding) {
        db.threatDao().insert(
            ThreatEntity(
                id = finding.id,
                title = finding.title,
                description = finding.description,
                severity = finding.severity.name,
                confidence = finding.confidence,
                affectedTarget = finding.affectedTarget,
                destination = finding.destination,
                detectionSource = finding.detectionSource,
                evidence = finding.evidence,
                recommendation = finding.recommendation,
                timestamp = finding.timestamp,
                status = finding.status.name
            )
        )
    }

    suspend fun updateFindingStatus(id: String, status: FindingStatus) {
        db.threatDao().updateStatus(id, status.name)
    }
}
