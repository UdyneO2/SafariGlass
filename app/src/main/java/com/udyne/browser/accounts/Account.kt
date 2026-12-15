package com.udyne.browser.accounts

import java.util.Base64

data class Account(val id: Long, val site: String, val user: String, val password: String)

/** Format teks akun. Tiap isian di-Base64 agar tab dan baris baru di kata sandi aman. */
object Accounts {
    fun encode(list: List<Account>): String = list.joinToString("\n") { account ->
        listOf(account.site, account.user, account.password)
            .joinToString("\t", prefix = "${account.id}\t") {
                Base64.getEncoder().encodeToString(it.toByteArray())
            }
    }

    fun decode(text: String): List<Account> = text.lines().mapNotNull { line ->
        runCatching {
            val columns = line.split('\t')
            require(columns.size == 4)
            val (site, user, password) = columns.drop(1)
                .map { String(Base64.getDecoder().decode(it)) }
            Account(columns[0].toLong(), site, user, password)
        }.getOrNull()
    }

    /** Akun dengan situs dan pengguna sama ditimpa kata sandinya, sisanya ditambahkan. */
    fun merge(current: List<Account>, incoming: List<Account>): List<Account> =
        incoming.fold(current) { list, new ->
            val old = list.firstOrNull {
                it.site.equals(new.site, ignoreCase = true) && it.user == new.user
            }
            if (old != null) list.map { if (it === old) old.copy(password = new.password) else it }
            else list + new.copy(id = (list.maxOfOrNull { it.id } ?: 0) + 1)
        }
}
