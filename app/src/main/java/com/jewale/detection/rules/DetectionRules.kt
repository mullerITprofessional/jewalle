package com.jewale.detection.rules

import com.jewale.core.model.FindingStatus
import com.jewale.core.model.NetworkConnection
import com.jewale.core.model.SecurityFinding
import com.jewale.core.model.Severity
import com.jewale.detection.engine.DetectionRule
import com.jewale.detection.indicators.LocalIocDatabase
import java.util.UUID
import kotlin.math.ln

class MaliciousDestinationRule : DetectionRule {
    override val ruleId = "RULE_IOC_DESTINATION"
    override val name = "Known Malicious Destination Match"
    override val description = "Identifies traffic to destinations present in the local Threat Intelligence database."
    override val defaultSeverity = Severity.CRITICAL

    override fun evaluate(connection: NetworkConnection): SecurityFinding? {
        val domainMatch = LocalIocDatabase.matchDomain(connection.domain)
        if (domainMatch != null) {
            val sev = try { Severity.valueOf(domainMatch.severity) } catch (_: Exception) { defaultSeverity }
            return SecurityFinding(
                id = UUID.randomUUID().toString(),
                title = "Malicious Domain Contact: ${connection.domain}",
                description = domainMatch.description,
                severity = sev,
                confidence = domainMatch.confidence,
                affectedTarget = connection.appName ?: connection.appPackageName ?: "Unknown Application",
                destination = connection.domain,
                detectionSource = "Offline Threat Intel IOC",
                evidence = "Observed ${connection.protocol} outbound to ${connection.domain} (${connection.destinationIp}:${connection.destinationPort}).",
                recommendation = "Inspect application background permissions, isolate device from sensitive networks, and run an APK scan.",
                timestamp = connection.timestamp,
                status = FindingStatus.NEW
            )
        }

        val ipMatch = LocalIocDatabase.matchIp(connection.destinationIp)
        if (ipMatch != null) {
            val sev = try { Severity.valueOf(ipMatch.severity) } catch (_: Exception) { Severity.HIGH }
            return SecurityFinding(
                id = UUID.randomUUID().toString(),
                title = "Suspicious Connection to ${connection.destinationIp}",
                description = ipMatch.description,
                severity = sev,
                confidence = ipMatch.confidence,
                affectedTarget = connection.appName ?: connection.appPackageName ?: "Unknown Application",
                destination = connection.destinationIp,
                detectionSource = "Offline Threat Intel IOC",
                evidence = "Observed connection to known suspicious IP ${connection.destinationIp} on port ${connection.destinationPort}.",
                recommendation = "Investigate the owning application and verify if communication was authorized.",
                timestamp = connection.timestamp,
                status = FindingStatus.NEW
            )
        }

        return null
    }
}

class SuspiciousDnsRule : DetectionRule {
    override val ruleId = "RULE_DNS_ANOMALY"
    override val name = "Suspicious DNS Resolution Pattern"
    override val description = "Detects Domain Generation Algorithm (DGA) heuristics and excessive subdomain entropy."
    override val defaultSeverity = Severity.MEDIUM

    override fun evaluate(connection: NetworkConnection): SecurityFinding? {
        val domain = connection.domain ?: return null
        if (domain.endsWith(".in-addr.arpa") || domain.endsWith(".local")) return null

        val parts = domain.split(".")
        if (parts.size >= 2) {
            val subdomain = parts[0]
            if (subdomain.length >= 16) {
                val entropy = calculateShannonEntropy(subdomain)
                if (entropy > 3.65) {
                    return SecurityFinding(
                        id = UUID.randomUUID().toString(),
                        title = "High Entropy Domain Detected: $domain",
                        description = "The requested domain exhibits unusually high character randomness characteristic of Domain Generation Algorithms (DGA).",
                        severity = Severity.MEDIUM,
                        confidence = 0.72f,
                        affectedTarget = connection.appName ?: connection.appPackageName ?: "Unknown App",
                        destination = domain,
                        detectionSource = "Heuristic DNS Analyzer",
                        evidence = "Subdomain '$subdomain' entropy: ${String.format("%.2f", entropy)} (threshold: 3.65).",
                        recommendation = "Review if the querying application is a known VPN, CDN client, or adware.",
                        timestamp = connection.timestamp,
                        status = FindingStatus.NEW
                    )
                }
            }
        }
        return null
    }

    private fun calculateShannonEntropy(str: String): Double {
        val n = str.length.toDouble()
        val freq = mutableMapOf<Char, Int>()
        for (c in str) {
            freq[c] = (freq[c] ?: 0) + 1
        }
        var entropy = 0.0
        for ((_, count) in freq) {
            val p = count / n
            entropy -= p * (ln(p) / ln(2.0))
        }
        return entropy
    }
}

class BeaconingRule : DetectionRule {
    override val ruleId = "RULE_BEACONING_ANALYZER"
    override val name = "Potential C2 Beaconing Activity"
    override val description = "Identifies repeated outbound connections occurring at highly regular intervals."
    override val defaultSeverity = Severity.HIGH

    // Ring buffer of connection timestamps per destination
    private val history = mutableMapOf<String, MutableList<Long>>()

    @Synchronized
    override fun evaluate(connection: NetworkConnection): SecurityFinding? {
        val dest = connection.domain ?: connection.destinationIp
        val list = history.getOrPut(dest) { mutableListOf() }
        list.add(connection.timestamp)

        if (list.size > 8) {
            list.removeAt(0)
        }

        if (list.size >= 5) {
            val intervals = mutableListOf<Long>()
            for (i in 1 until list.size) {
                intervals.add(list[i] - list[i - 1])
            }
            val avg = intervals.average()
            if (avg in 15000.0..300000.0) { // between 15 seconds and 5 minutes
                val variance = intervals.map { (it - avg) * (it - avg) }.average()
                val stdDev = kotlin.math.sqrt(variance)
                // Low standard deviation relative to average indicates regular periodic polling
                if (stdDev / avg < 0.15) {
                    return SecurityFinding(
                        id = UUID.randomUUID().toString(),
                        title = "Beaconing Pattern to $dest",
                        description = "Observed periodic connection pulses with very low jitter, indicating possible automated beaconing or heartbeats.",
                        severity = Severity.HIGH,
                        confidence = 0.78f,
                        affectedTarget = connection.appName ?: connection.appPackageName ?: "Unknown App",
                        destination = dest,
                        detectionSource = "Interval Correlation Engine",
                        evidence = "Observed ${intervals.size} intervals averaging ${avg.toLong() / 1000}s with stdDev of ${stdDev.toLong() / 1000}s.",
                        recommendation = "Check if the destination is a normal cloud service or an unauthorized command server.",
                        timestamp = connection.timestamp,
                        status = FindingStatus.NEW
                    )
                }
            }
        }
        return null
    }
}
