package com.jewale.monitoring.vpn.packet

import java.net.InetAddress
import java.nio.ByteBuffer

data class ParsedPacket(
    val version: Int,
    val protocol: Int, // 6 = TCP, 17 = UDP, 1 = ICMP
    val protocolName: String,
    val sourceIp: String,
    val destinationIp: String,
    val sourcePort: Int,
    val destinationPort: Int,
    val payloadOffset: Int,
    val payloadLength: Int,
    val totalLength: Int,
    val tcpFlags: String = "",
    val isDns: Boolean = false,
    val isTls: Boolean = false
)

object PacketParser {

    fun parse(buffer: ByteBuffer, length: Int): ParsedPacket? {
        if (length < 20) return null

        try {
            val firstByte = buffer.get(0).toInt() and 0xFF
            val version = firstByte ushr 4

            if (version == 4) {
                return parseIpv4(buffer, length)
            } else if (version == 6) {
                return parseIpv6(buffer, length)
            }
        } catch (_: Exception) {
            // Safe parsing: gracefully ignore malformed packets
        }
        return null
    }

    private fun parseIpv4(buffer: ByteBuffer, length: Int): ParsedPacket? {
        val ihl = (buffer.get(0).toInt() and 0x0F) * 4
        if (length < ihl) return null

        val totalLength = buffer.getShort(2).toInt() and 0xFFFF
        val protocol = buffer.get(9).toInt() and 0xFF

        val srcIpBytes = ByteArray(4)
        val dstIpBytes = ByteArray(4)
        for (i in 0 until 4) {
            srcIpBytes[i] = buffer.get(12 + i)
            dstIpBytes[i] = buffer.get(16 + i)
        }
        val srcIp = InetAddress.getByAddress(srcIpBytes).hostAddress ?: "0.0.0.0"
        val dstIp = InetAddress.getByAddress(dstIpBytes).hostAddress ?: "0.0.0.0"

        var srcPort = 0
        var dstPort = 0
        var payloadOffset = ihl
        var payloadLength = 0
        var tcpFlags = ""
        var protocolName = "OTHER"

        when (protocol) {
            6 -> { // TCP
                protocolName = "TCP"
                if (length >= ihl + 20) {
                    srcPort = buffer.getShort(ihl).toInt() and 0xFFFF
                    dstPort = buffer.getShort(ihl + 2).toInt() and 0xFFFF
                    val dataOffset = ((buffer.get(ihl + 12).toInt() and 0xF0) ushr 4) * 4
                    val flags = buffer.get(ihl + 13).toInt() and 0xFF
                    tcpFlags = buildTcpFlags(flags)
                    payloadOffset = ihl + dataOffset
                    payloadLength = maxOf(0, length - payloadOffset)
                }
            }
            17 -> { // UDP
                protocolName = "UDP"
                if (length >= ihl + 8) {
                    srcPort = buffer.getShort(ihl).toInt() and 0xFFFF
                    dstPort = buffer.getShort(ihl + 2).toInt() and 0xFFFF
                    payloadOffset = ihl + 8
                    payloadLength = maxOf(0, length - payloadOffset)
                }
            }
            1 -> protocolName = "ICMP"
        }

        val isDns = (srcPort == 53 || dstPort == 53)
        val isTls = (dstPort == 443 || srcPort == 443)

        return ParsedPacket(
            version = 4,
            protocol = protocol,
            protocolName = if (isDns) "DNS" else protocolName,
            sourceIp = srcIp,
            destinationIp = dstIp,
            sourcePort = srcPort,
            destinationPort = dstPort,
            payloadOffset = payloadOffset,
            payloadLength = payloadLength,
            totalLength = length,
            tcpFlags = tcpFlags,
            isDns = isDns,
            isTls = isTls
        )
    }

    private fun parseIpv6(buffer: ByteBuffer, length: Int): ParsedPacket? {
        if (length < 40) return null

        val nextHeader = buffer.get(6).toInt() and 0xFF
        val srcIpBytes = ByteArray(16)
        val dstIpBytes = ByteArray(16)
        for (i in 0 until 16) {
            srcIpBytes[i] = buffer.get(8 + i)
            dstIpBytes[i] = buffer.get(24 + i)
        }
        val srcIp = InetAddress.getByAddress(srcIpBytes).hostAddress ?: "::"
        val dstIp = InetAddress.getByAddress(dstIpBytes).hostAddress ?: "::"

        var srcPort = 0
        var dstPort = 0
        val payloadOffset = 40
        var payloadLength = maxOf(0, length - 40)
        var protocolName = "OTHER"

        when (nextHeader) {
            6 -> {
                protocolName = "TCP"
                if (length >= 60) {
                    srcPort = buffer.getShort(40).toInt() and 0xFFFF
                    dstPort = buffer.getShort(42).toInt() and 0xFFFF
                }
            }
            17 -> {
                protocolName = "UDP"
                if (length >= 48) {
                    srcPort = buffer.getShort(40).toInt() and 0xFFFF
                    dstPort = buffer.getShort(42).toInt() and 0xFFFF
                }
            }
        }

        return ParsedPacket(
            version = 6,
            protocol = nextHeader,
            protocolName = protocolName,
            sourceIp = srcIp,
            destinationIp = dstIp,
            sourcePort = srcPort,
            destinationPort = dstPort,
            payloadOffset = payloadOffset,
            payloadLength = payloadLength,
            totalLength = length
        )
    }

    private fun buildTcpFlags(flags: Int): String {
        val list = mutableListOf<String>()
        if ((flags and 0x02) != 0) list.add("SYN")
        if ((flags and 0x10) != 0) list.add("ACK")
        if ((flags and 0x01) != 0) list.add("FIN")
        if ((flags and 0x04) != 0) list.add("RST")
        if ((flags and 0x08) != 0) list.add("PSH")
        return list.joinToString("|")
    }

    /**
     * Synthesizes a valid IPv4 + UDP packet to relay responses back to the TUN interface.
     */
    fun buildIpv4UdpPacket(
        srcIp: String,
        dstIp: String,
        srcPort: Int,
        dstPort: Int,
        payload: ByteArray
    ): ByteArray {
        val totalLength = 20 + 8 + payload.size
        val packet = ByteArray(totalLength)
        val buf = ByteBuffer.wrap(packet)

        // IP Header
        buf.put(0x45.toByte())
        buf.put(0x00.toByte())
        buf.putShort(totalLength.toShort())
        buf.putShort(0x4321.toShort())
        buf.putShort(0x4000.toShort())
        buf.put(64.toByte())
        buf.put(17.toByte()) // Protocol 17 = UDP
        buf.putShort(0.toShort())

        val srcBytes = InetAddress.getByName(srcIp).address
        val dstBytes = InetAddress.getByName(dstIp).address
        buf.put(srcBytes)
        buf.put(dstBytes)

        // Calculate IPv4 Header Checksum
        var sum = 0
        for (i in 0 until 10) {
            val word = (packet[i * 2].toInt() and 0xFF shl 8) or (packet[i * 2 + 1].toInt() and 0xFF)
            sum += word
        }
        while (sum ushr 16 > 0) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        val ipChecksum = (sum.inv() and 0xFFFF).toShort()
        packet[10] = (ipChecksum.toInt() ushr 8).toByte()
        packet[11] = (ipChecksum.toInt() and 0xFF).toByte()

        // UDP Header
        buf.position(20)
        buf.putShort(srcPort.toShort())
        buf.putShort(dstPort.toShort())
        buf.putShort((8 + payload.size).toShort())
        buf.putShort(0.toShort()) // UDP checksum is optional in IPv4

        // Payload
        buf.put(payload)
        return packet
    }
}
