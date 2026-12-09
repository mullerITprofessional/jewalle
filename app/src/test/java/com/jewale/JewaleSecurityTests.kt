package com.jewale

import com.jewale.core.model.*
import com.jewale.detection.indicators.LocalIocDatabase
import com.jewale.detection.rules.BeaconingRule
import com.jewale.detection.rules.MaliciousDestinationRule
import com.jewale.detection.rules.PermissionRiskAnalyzer
import com.jewale.detection.rules.SuspiciousDnsRule
import com.jewale.monitoring.vpn.packet.DnsParser
import com.jewale.monitoring.vpn.packet.PacketParser
import com.jewale.monitoring.vpn.packet.TlsClientHelloParser
import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.security.MessageDigest

class JewaleSecurityTests {

    @Test
    fun testIpv4TcpPacketParsing() {
        // Construct synthetic IPv4 + TCP packet
        val packet = ByteArray(40)
        packet[0] = 0x45.toByte() // IPv4, IHL = 5 (20 bytes)
        packet[2] = 0x00.toByte()
        packet[3] = 40.toByte() // Total length 40
        packet[9] = 6.toByte() // Protocol: TCP (6)

        // Source IP: 10.0.0.2
        packet[12] = 10; packet[13] = 0; packet[14] = 0; packet[15] = 2
        // Dest IP: 192.168.1.1
        packet[16] = 192.toByte(); packet[17] = 168.toByte(); packet[18] = 1; packet[19] = 1

        // TCP header at offset 20: SrcPort 49152 (0xC000), DstPort 443 (0x01BB)
        packet[20] = 0xC0.toByte(); packet[21] = 0x00.toByte()
        packet[22] = 0x01.toByte(); packet[23] = 0xBB.toByte()
        // TCP Data offset = 5 (20 bytes), flags = SYN (0x02)
        packet[32] = 0x50.toByte()
        packet[33] = 0x02.toByte()

        val buffer = ByteBuffer.wrap(packet)
        val parsed = PacketParser.parse(buffer, packet.size)

        assertNotNull("Parsed packet should not be null", parsed)
        assertEquals(4, parsed?.version)
        assertEquals("TCP", parsed?.protocolName)
        assertEquals("10.0.0.2", parsed?.sourceIp)
        assertEquals("192.168.1.1", parsed?.destinationIp)
        assertEquals(49152, parsed?.sourcePort)
        assertEquals(443, parsed?.destinationPort)
        assertEquals("SYN", parsed?.tcpFlags)
    }

    @Test
    fun testIpv4UdpDnsPacketParsing() {
        val packet = ByteArray(28)
        packet[0] = 0x45.toByte() // IPv4
        packet[2] = 0x00; packet[3] = 28 // Total length 28
        packet[9] = 17.toByte() // Protocol: UDP (17)
        // Src IP 10.0.0.2, Dst IP 8.8.8.8
        packet[12] = 10; packet[13] = 0; packet[14] = 0; packet[15] = 2
        packet[16] = 8; packet[17] = 8; packet[18] = 8; packet[19] = 8

        // UDP header at offset 20: SrcPort 53211, DstPort 53 (DNS)
        packet[20] = 0xCF.toByte(); packet[21] = 0xDB.toByte()
        packet[22] = 0x00.toByte(); packet[23] = 0x35.toByte()
        packet[24] = 0x00.toByte(); packet[25] = 8.toByte() // UDP length

        val buffer = ByteBuffer.wrap(packet)
        val parsed = PacketParser.parse(buffer, packet.size)

        assertNotNull(parsed)
        assertEquals("DNS", parsed?.protocolName)
        assertEquals(53, parsed?.destinationPort)
        assertTrue(parsed?.isDns == true)
    }

    @Test
    fun testDnsQueryParser() {
        // Synthetic DNS Query for "google.com" (QTYPE A = 1)
        val dnsPayload = byteArrayOf(
            0x12, 0x34, // Transaction ID
            0x01, 0x00, // Flags (Standard query)
            0x00, 0x01, // Questions: 1
            0x00, 0x00, // Answer RRs: 0
            0x00, 0x00, // Authority RRs: 0
            0x00, 0x00, // Additional RRs: 0
            // QNAME: 6google3com0
            0x06, 'g'.code.toByte(), 'o'.code.toByte(), 'o'.code.toByte(), 'g'.code.toByte(), 'l'.code.toByte(), 'e'.code.toByte(),
            0x03, 'c'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
            0x00, // End of name
            0x00, 0x01, // Type A
            0x00, 0x01  // Class IN
        )

        val buffer = ByteBuffer.wrap(dnsPayload)
        val query = DnsParser.parseQuery(buffer, 0, dnsPayload.size)

        assertNotNull("DNS query should be parsed", query)
        assertEquals("google.com", query?.domain)
        assertEquals("A", query?.queryTypeName)
    }

    @Test
    fun testTlsClientHelloSniExtraction() {
        // Minimal TLS ClientHello structure with SNI "example.com"
        val sniHost = "example.com"
        val sniBytes = sniHost.toByteArray(Charsets.US_ASCII)

        val payload = ByteArray(256)
        payload[0] = 22 // ContentType: Handshake
        payload[1] = 3; payload[2] = 3 // TLS 1.2

        payload[5] = 1 // Handshake: ClientHello
        // Skip client version and random (offset 11 to 43)
        var pos = 43
        payload[pos++] = 0 // Session ID len 0
        payload[pos++] = 0; payload[pos++] = 2 // Cipher suites len 2
        payload[pos++] = 0x00; payload[pos++] = 0x2F
        payload[pos++] = 1; payload[pos++] = 0 // Compression methods

        // Extensions
        val extLen = 4 + 2 + 3 + sniBytes.size
        payload[pos++] = (extLen ushr 8).toByte()
        payload[pos++] = (extLen and 0xFF).toByte()

        // Extension: server_name (0)
        payload[pos++] = 0x00; payload[pos++] = 0x00
        val snExtLen = 2 + 3 + sniBytes.size
        payload[pos++] = (snExtLen ushr 8).toByte()
        payload[pos++] = (snExtLen and 0xFF).toByte()

        // ServerNameList
        val snListLen = 3 + sniBytes.size
        payload[pos++] = (snListLen ushr 8).toByte()
        payload[pos++] = (snListLen and 0xFF).toByte()

        // HostName (0)
        payload[pos++] = 0x00
        payload[pos++] = (sniBytes.size ushr 8).toByte()
        payload[pos++] = (sniBytes.size and 0xFF).toByte()
        System.arraycopy(sniBytes, 0, payload, pos, sniBytes.size)
        pos += sniBytes.size

        val totalLen = pos
        val recLen = totalLen - 5
        payload[3] = (recLen ushr 8).toByte()
        payload[4] = (recLen and 0xFF).toByte()

        val buffer = ByteBuffer.wrap(payload, 0, totalLen)
        val extractedSni = TlsClientHelloParser.extractSni(buffer, 0, totalLen)

        assertEquals("example.com", extractedSni)
    }

    @Test
    fun testSha256DigestCalculation() {
        val input = "Jewale Security Platform Test Sample"
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(input.toByteArray()).joinToString("") { "%02x".format(it) }

        assertEquals(64, hash.length)
        assertTrue(hash.all { it in "0123456789abcdef" })
    }

    @Test
    fun testOfflineIocMatching() {
        val maliciousDomain = "malware-example.com"
        val cleanDomain = "google.com"

        val match = LocalIocDatabase.matchDomain(maliciousDomain)
        assertNotNull("Known malicious domain should match offline IOC", match)
        assertEquals("Trojan.AndroidOS.Generic", match?.threatName)

        val cleanMatch = LocalIocDatabase.matchDomain(cleanDomain)
        assertNull("Legitimate domain should not match IOC", cleanMatch)

        val ipMatch = LocalIocDatabase.matchIp("45.11.22.33")
        assertNotNull("Known malicious IP should match", ipMatch)
    }

    @Test
    fun testDetectionRuleEvaluation() {
        val rule = MaliciousDestinationRule()
        val maliciousConn = NetworkConnection(
            timestamp = System.currentTimeMillis(),
            sourceIp = "10.0.0.2",
            destinationIp = "192.168.1.100",
            sourcePort = 54321,
            destinationPort = 80,
            protocol = "HTTP",
            domain = "malware-example.com",
            appName = "SuspiciousApp"
        )

        val finding = rule.evaluate(maliciousConn)
        assertNotNull("Detection rule must identify malicious destination", finding)
        assertEquals(Severity.CRITICAL, finding?.severity)
        assertTrue(finding?.title?.contains("malware-example.com") == true)
    }

    @Test
    fun testSuspiciousDnsEntropyRule() {
        val rule = SuspiciousDnsRule()
        // DGA-style high entropy domain
        val dgaConn = NetworkConnection(
            timestamp = System.currentTimeMillis(),
            sourceIp = "10.0.0.2",
            destinationIp = "8.8.8.8",
            sourcePort = 53000,
            destinationPort = 53,
            protocol = "DNS",
            domain = "xj9k2zq8w7lm4v1n0.evil-c2.net"
        )

        val finding = rule.evaluate(dgaConn)
        assertNotNull("High entropy DGA subdomain should be flagged", finding)
        assertEquals(Severity.MEDIUM, finding?.severity)
    }

    @Test
    fun testBeaconingRuleDetection() {
        val rule = BeaconingRule()
        val dest = "45.11.22.33"
        val baseTime = 1000000L

        // Feed periodic connections exactly 30 seconds apart
        var finding: SecurityFinding? = null
        for (i in 0 until 6) {
            val conn = NetworkConnection(
                timestamp = baseTime + (i * 30000L),
                sourceIp = "10.0.0.2",
                destinationIp = dest,
                sourcePort = 50000 + i,
                destinationPort = 443,
                protocol = "HTTPS"
            )
            val res = rule.evaluate(conn)
            if (res != null) finding = res
        }

        assertNotNull("Periodic connection intervals should trigger beaconing finding", finding)
        assertEquals(Severity.HIGH, finding?.severity)
    }

    @Test
    fun testPermissionRiskScoring() {
        val highRiskApp = AppSecurityInfo(
            packageName = "com.test.risky",
            appName = "ScreenRecorderHelper",
            versionName = "1.0",
            versionCode = 1,
            targetSdk = 34,
            isSystemApp = false,
            installTime = 0,
            lastUpdateTime = 0,
            requestedPermissions = listOf(
                "android.permission.BIND_ACCESSIBILITY_SERVICE",
                "android.permission.SYSTEM_ALERT_WINDOW",
                "android.permission.RECEIVE_SMS",
                "android.permission.INTERNET"
            )
        )

        val evaluation = PermissionRiskAnalyzer.evaluate(highRiskApp)
        assertTrue("High risk combination should have score >= 70", evaluation.riskScore >= 70)
        assertEquals(RiskLevel.CRITICAL, evaluation.riskLevel)
        assertTrue(evaluation.explanations.any { it.contains("Accessibility") })
    }
}
