package com.udyne.browser.dns

/** [key] disimpan di setelan; untuk DNS kustom, key adalah URL DoH-nya. */
data class DnsChoice(val key: String, val label: String, val endpoint: String?) {
    companion object {
        val SYSTEM = DnsChoice("system", "Sistem", null)
        val presets = listOf(
            SYSTEM,
            DnsChoice("cloudflare", "Cloudflare", "https://cloudflare-dns.com/dns-query"),
            DnsChoice("google", "Google", "https://dns.google/dns-query"),
            DnsChoice("quad9", "Quad9", "https://dns.quad9.net/dns-query"),
            DnsChoice("adguard", "AdGuard", "https://dns.adguard-dns.com/dns-query"),
        )

        fun custom(url: String): DnsChoice? {
            val text = url.trim()
            val valid = text.startsWith("https://") && text.length > 8 && ' ' !in text
            return if (valid) DnsChoice(text, "Kustom", text) else null
        }

        fun of(key: String?): DnsChoice =
            presets.firstOrNull { it.key == key } ?: key?.let(::custom) ?: SYSTEM
    }
}
