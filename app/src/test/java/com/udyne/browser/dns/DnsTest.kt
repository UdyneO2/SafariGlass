package com.udyne.browser.dns

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import org.junit.Assert.assertEquals
import org.junit.Test

class DnsTest {
    /** Jawaban tiruan: satu record A dengan nama terkompresi. */
    private fun response(query: ByteArray): ByteArray {
        val bytes = ByteArrayOutputStream()
        val out = DataOutputStream(bytes)
        listOf(0, 0x8180, 1, 1, 0, 0).forEach(out::writeShort)
        out.write(query, 12, query.size - 12)
        listOf(0xC00C, TYPE_A, 1).forEach(out::writeShort)
        out.writeInt(300)
        out.writeShort(4)
        out.write(byteArrayOf(127, 0, 0, 1))
        return bytes.toByteArray()
    }

    @Test
    fun answerIsParsed() {
        val answers = DnsMessage.answers(response(DnsMessage.query("contoh.test", TYPE_A)))
        assertEquals("127.0.0.1", answers.single().address.hostAddress)
        assertEquals(300L, answers.single().ttlSeconds)
    }

    @Test
    fun resolverCachesAnswers() {
        var calls = 0
        val resolver = DohResolver { query -> calls++; response(query) }
        repeat(3) { resolver.resolve("contoh.test") }
        assertEquals(1, calls)
    }

    @Test
    fun customDnsMustBeHttps() =
        assertEquals(DnsChoice.SYSTEM, DnsChoice.of("http://dns.contoh.test/dns-query"))
}
