package com.udyne.browser.site

enum class Policy { ASK, ALLOW, BLOCK }

enum class SitePermission(val fallback: Policy) {
    JAVASCRIPT(Policy.ALLOW),
    POPUP(Policy.BLOCK),
    REDIRECT(Policy.ASK),
    EXTERNAL_APP(Policy.ASK),
    LOCATION(Policy.ASK),
    CAMERA(Policy.ASK),
    MICROPHONE(Policy.ASK),
    DOWNLOAD(Policy.ASK),
}

const val ALL_SITES = "*"

/** Urutan berlaku: setelan situs, lalu setelan semua situs, lalu bawaan. */
data class SitePolicies(private val entries: Map<String, Policy> = emptyMap()) {
    private fun key(permission: SitePermission, host: String) = "$host|${permission.name}"

    fun override(permission: SitePermission, host: String): Policy? =
        entries[key(permission, host)]

    fun resolve(permission: SitePermission, host: String?): Policy =
        host?.let { override(permission, it) }
            ?: override(permission, ALL_SITES)
            ?: permission.fallback

    fun combined(permissions: List<SitePermission>, host: String?): Policy {
        val policies = permissions.map { resolve(it, host) }
        return when {
            Policy.BLOCK in policies -> Policy.BLOCK
            policies.all { it == Policy.ALLOW } -> Policy.ALLOW
            else -> Policy.ASK
        }
    }

    /** [policy] null menghapus setelan sehingga kembali ke tingkat di atasnya. */
    fun with(permission: SitePermission, host: String, policy: Policy?) = SitePolicies(
        if (policy == null) entries - key(permission, host)
        else entries + (key(permission, host) to policy),
    )

    fun encode(): Set<String> = entries.map { "${it.key}|${it.value.name}" }.toSet()

    companion object {
        fun decode(lines: Set<String>) = SitePolicies(
            lines.mapNotNull { line ->
                val value = line.substringAfterLast('|')
                val policy = Policy.entries.firstOrNull { it.name == value }
                policy?.let { line.substringBeforeLast('|') to it }
            }.toMap(),
        )
    }
}
