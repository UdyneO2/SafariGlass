package com.udyne.browser.dns

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.IDN
import java.net.InetAddress

const val TYPE_A = 1
const val TYPE_AAAA = 28

data class DnsAnswer(val address: InetAddress, val ttlSeconds: Long)

/** Format kabel DNS (RFC 1035), dipakai DNS over HTTPS (RFC 8484). */
object DnsMessage {
    fun query(host: String, type: Int): ByteArray {
        val bytes = ByteArrayOutputStream()
        val out = DataOutputStream(bytes)
        // ID 0 sesuai anjuran RFC 8484; flag 0x0100 meminta rekursi.
        listOf(0, 0x0100, 1, 0, 0, 0).forEach(out::writeShort)
        IDN.toASCII(host.trimEnd('.')).split('.').forEach { label ->
            require(label.length in 1..63) { "label tidak valid" }
            out.writeByte(label.length)
            out.writeBytes(label)
        }
        out.writeByte(0)
        out.writeShort(type)
        out.writeShort(1)
        return bytes.toByteArray()
    }

    fun answers(response: ByteArray): List<DnsAnswer> {
        val input = DataInputStream(response.inputStream())
        input.readUnsignedShort()
        val flags = input.readUnsignedShort()
        val questions = input.readUnsignedShort()
        val count = input.readUnsignedShort()
        repeat(2) { input.readUnsignedShort() }
        val code = flags and 0x0F
        if (code != 0) throw IOException("DNS menjawab dengan kode $code")
        repeat(questions) {
            skipName(input)
            input.skipBytes(4)
        }
        return (0 until count).mapNotNull { readRecord(input) }
    }

    private fun readRecord(input: DataInputStream): DnsAnswer? {
        skipName(input)
        val type = input.readUnsignedShort()
        input.readUnsignedShort()
        val ttl = input.readInt().toLong() and 0xFFFFFFFFL
        val data = ByteArray(input.readUnsignedShort()).also(input::readFully)
        if (type != TYPE_A && type != TYPE_AAAA) return null
        return DnsAnswer(InetAddress.getByAddress(data), ttl)
    }

    private fun skipName(input: DataInputStream) {
        while (true) {
            val length = input.readUnsignedByte()
            if (length == 0) return
            // Dua bit teratas menandai penunjuk kompresi (2 byte).
            if (length and 0xC0 == 0xC0) {
                input.readUnsignedByte()
                return
            }
            input.skipBytes(length)
        }
    }
}
