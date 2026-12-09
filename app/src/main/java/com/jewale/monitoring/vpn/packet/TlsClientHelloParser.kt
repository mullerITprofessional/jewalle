package com.jewale.monitoring.vpn.packet

import java.nio.ByteBuffer

object TlsClientHelloParser {

    /**
     * Extracts Server Name Indication (SNI) from TLS ClientHello record.
     * ContentType: 22 (Handshake)
     * HandshakeType: 1 (ClientHello)
     */
    fun extractSni(buffer: ByteBuffer, payloadOffset: Int, payloadLength: Int): String? {
        if (payloadLength < 43) return null

        try {
            val contentType = buffer.get(payloadOffset).toInt() and 0xFF
            if (contentType != 22) return null // Not TLS Handshake

            val versionMajor = buffer.get(payloadOffset + 1).toInt() and 0xFF
            if (versionMajor != 3) return null // TLS version 3.x (SSL 3.0 / TLS 1.0 - 1.3)

            val recordLength = buffer.getShort(payloadOffset + 3).toInt() and 0xFFFF
            val handshakeOffset = payloadOffset + 5
            if (payloadOffset + 5 + recordLength > buffer.limit()) return null

            val handshakeType = buffer.get(handshakeOffset).toInt() and 0xFF
            if (handshakeType != 1) return null // Not ClientHello

            var pos = handshakeOffset + 4 // Skip Handshake Type (1) & 3-byte Length
            pos += 2 // Skip Client Version (2 bytes)
            pos += 32 // Skip Random (32 bytes)

            if (pos >= payloadOffset + payloadLength) return null
            val sessionIdLen = buffer.get(pos).toInt() and 0xFF
            pos += 1 + sessionIdLen

            if (pos + 2 > payloadOffset + payloadLength) return null
            val cipherSuitesLen = buffer.getShort(pos).toInt() and 0xFFFF
            pos += 2 + cipherSuitesLen

            if (pos + 1 > payloadOffset + payloadLength) return null
            val compressionMethodsLen = buffer.get(pos).toInt() and 0xFF
            pos += 1 + compressionMethodsLen

            if (pos + 2 > payloadOffset + payloadLength) return null
            val extensionsLen = buffer.getShort(pos).toInt() and 0xFFFF
            pos += 2

            val extensionsEnd = minOf(pos + extensionsLen, payloadOffset + payloadLength)
            while (pos + 4 <= extensionsEnd) {
                val extType = buffer.getShort(pos).toInt() and 0xFFFF
                val extLen = buffer.getShort(pos + 2).toInt() and 0xFFFF
                pos += 4

                if (extType == 0) { // server_name extension
                    if (pos + 2 <= extensionsEnd) {
                        val serverNameListLen = buffer.getShort(pos).toInt() and 0xFFFF
                        var snPos = pos + 2
                        val snLimit = minOf(snPos + serverNameListLen, extensionsEnd)
                        while (snPos + 3 <= snLimit) {
                            val nameType = buffer.get(snPos).toInt() and 0xFF
                            val nameLen = buffer.getShort(snPos + 1).toInt() and 0xFFFF
                            snPos += 3
                            if (nameType == 0 && snPos + nameLen <= snLimit) { // host_name
                                val nameBytes = ByteArray(nameLen)
                                for (i in 0 until nameLen) {
                                    nameBytes[i] = buffer.get(snPos + i)
                                }
                                return String(nameBytes, Charsets.US_ASCII).lowercase()
                            }
                            snPos += nameLen
                        }
                    }
                }
                pos += extLen
            }
        } catch (_: Exception) {
            // Safe fallback
        }
        return null
    }
}
