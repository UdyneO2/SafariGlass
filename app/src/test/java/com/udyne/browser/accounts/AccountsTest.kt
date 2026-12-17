package com.udyne.browser.accounts

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountsTest {
    private val account = Account(1, "contoh.id", "budi", "a\tb\nc é")

    @Test
    fun codecKeepsSpecialCharacters() =
        assertEquals(listOf(account), Accounts.decode(Accounts.encode(listOf(account))))

    @Test
    fun brokenLineIsSkipped() = assertEquals(emptyList<Account>(), Accounts.decode("1\tx\n"))

    @Test
    fun mergeReplacesSameLoginAndAddsOthers() {
        val changed = account.copy(id = 9, site = "Contoh.ID", password = "baru")
        val other = Account(1, "lain.id", "budi", "x")
        assertEquals(
            listOf(account.copy(password = "baru"), other.copy(id = 2)),
            Accounts.merge(listOf(account), listOf(changed, other)),
        )
    }

    @Test
    fun sealedDataOpensOnlyWithSamePassphrase() {
        val plain = "rahasia".toByteArray()
        val sealed = AccountCrypto.seal(plain, "frasa-sandi")
        assertArrayEquals(plain, AccountCrypto.open(sealed, "frasa-sandi")!!)
        assertNull(AccountCrypto.open(sealed, "frasa-salah"))
        assertNull(AccountCrypto.open("bukan file ekspor".toByteArray(), "frasa-sandi"))
    }
}
