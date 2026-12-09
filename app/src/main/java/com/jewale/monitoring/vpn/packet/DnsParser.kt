package com.jewale.monitoring.vpn.packet

import java.nio.ByteBuffer

object DnsParser {

    data class DnsQuery(
        val transactionId: Int,
        val domain: String,
        val queryType: Int,
        val queryTypeName: String
    )

    fun parseQuery(buffer: ByteBuffer, payloadOffset: Int, payloadLength: Int): DnsQuery? {
        if (payloadLength < 12) return null
        try {
            val transactionId = buffer.getShort(payloadOffset).toInt() and 0xFFFF
            val flags = buffer.getShort(payloadOffset + 2).toInt() and 0xFFFF
            val isResponse = (flags and 0x8000) != 0
            val qdCount = buffer.getShort(payloadOffset + 4).toInt() and 0xFFFF
            if (qdCount < 1) return null

            var offset = payloadOffset + 12
            val limit = payloadOffset + payloadLength
            val domainBuilder = StringBuilder()

            while (offset < limit) {
                val labelLen = buffer.get(offset).toInt() and 0xFF
                offset++
                if (labelLen == 0) break // End of domain
                if (labelLen > 63 || offset + labelLen > limit) return null // Corrupted/pointer

                if (domainBuilder.isNotEmpty()) domainBuilder.append('.')
                for (i in 0 until labelLen) {
                    domainBuilder.append(buffer.get(offset + i).toInt().toChar())
                }
                offset += labelLen
            }

            var queryType = 1
            if (offset + 2 <= limit) {
                queryType = buffer.getShort(offset).toInt() and 0xFFFF
            }

            val typeName = when (queryType) {
                1 -> "A"
                28 -> "AAAA"
                5 -> "CNAME"
                15 -> "MX"
                16 -> "TXT"
                else -> "TYPE_$queryType"
            }

            val domain = domainBuilder.toString().lowercase()
            if (domain.isBlank()) return null

            return DnsQuery(
                transactionId = transactionId,
                domain = domain,
                queryType = queryType,
                queryTypeName = typeName
            )
        } catch (_: Exception) {
            return null
        }
    }
}
