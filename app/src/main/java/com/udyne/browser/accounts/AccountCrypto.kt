package com.udyne.browser.accounts

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

private val MAGIC = "PRA1".toByteArray()
private const val SALT = 16
private const val IV = 12
private const val ITERATIONS = 210_000
const val MIN_PASSPHRASE = 8

/** File ekspor: PRA1, salt, IV, lalu AES-GCM dengan kunci PBKDF2 dari frasa sandi. */
object AccountCrypto {
    fun seal(plain: ByteArray, passphrase: String): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(SALT).also(random::nextBytes)
        val iv = ByteArray(IV).also(random::nextBytes)
        return MAGIC + salt + iv + cipher(Cipher.ENCRYPT_MODE, passphrase, salt, iv).doFinal(plain)
    }

    /** null bila bukan file ekspor, rusak, atau frasa sandinya salah. */
    fun open(data: ByteArray, passphrase: String): ByteArray? = runCatching {
        val start = MAGIC.size + SALT + IV
        require(data.size > start && data.copyOf(MAGIC.size).contentEquals(MAGIC))
        val salt = data.copyOfRange(MAGIC.size, MAGIC.size + SALT)
        val iv = data.copyOfRange(MAGIC.size + SALT, start)
        cipher(Cipher.DECRYPT_MODE, passphrase, salt, iv).doFinal(data, start, data.size - start)
    }.getOrNull()

    private fun cipher(mode: Int, passphrase: String, salt: ByteArray, iv: ByteArray): Cipher {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, ITERATIONS, 256)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        }
    }
}
