package com.jewale.detection.indicators

object LocalIocDatabase {

    data class ThreatIoc(
        val value: String,
        val type: String, // DOMAIN, IP, HASH
        val threatName: String,
        val severity: String,
        val confidence: Float,
        val description: String
    )

    // Offline sample indicator database for testing and baseline protection
    private val KNOWN_INDICATORS = listOf(
        ThreatIoc(
            value = "malware-example.com",
            type = "DOMAIN",
            threatName = "Trojan.AndroidOS.Generic",
            severity = "CRITICAL",
            confidence = 0.95f,
            description = "Known Android banking trojan command-and-control server (Seed IOC)."
        ),
        ThreatIoc(
            value = "phish-bank.top",
            type = "DOMAIN",
            threatName = "Phishing.CredentialHarvester",
            severity = "HIGH",
            confidence = 0.88f,
            description = "Phishing campaign domain targeting mobile financial credentials."
        ),
        ThreatIoc(
            value = "c2-mining.org",
            type = "DOMAIN",
            threatName = "Coinminer.MobilePool",
            severity = "HIGH",
            confidence = 0.90f,
            description = "Known illicit cryptocurrency mining stratum pool."
        ),
        ThreatIoc(
            value = "192.168.1.100",
            type = "IP",
            threatName = "Suspicious Internal Probe",
            severity = "HIGH",
            confidence = 0.85f,
            description = "Repeated suspicious port scan destination observed on local subnet."
        ),
        ThreatIoc(
            value = "45.11.22.33",
            type = "IP",
            threatName = "Malicious C2 Node",
            severity = "CRITICAL",
            confidence = 0.92f,
            description = "Known active command-and-control IP address."
        ),
        ThreatIoc(
            value = "198.51.100.25",
            type = "IP",
            threatName = "Data Exfiltration Endpoint",
            severity = "HIGH",
            confidence = 0.80f,
            description = "Destination associated with unauthorized mobile telemetry exfiltration."
        ),
        ThreatIoc(
            value = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            type = "HASH",
            threatName = "Malware.Android.FakeApp",
            severity = "CRITICAL",
            confidence = 0.99f,
            description = "Trojanized APK dropper matching known malware sample."
        )
    )

    fun matchDomain(domain: String?): ThreatIoc? {
        if (domain == null) return null
        val clean = domain.lowercase().trim()
        return KNOWN_INDICATORS.firstOrNull { it.type == "DOMAIN" && (clean == it.value || clean.endsWith(".${it.value}")) }
    }

    fun matchIp(ip: String?): ThreatIoc? {
        if (ip == null) return null
        val clean = ip.trim()
        return KNOWN_INDICATORS.firstOrNull { it.type == "IP" && clean == it.value }
    }

    fun matchHash(sha256: String?): ThreatIoc? {
        if (sha256 == null) return null
        val clean = sha256.lowercase().trim()
        return KNOWN_INDICATORS.firstOrNull { it.type == "HASH" && clean == it.value }
    }
}
