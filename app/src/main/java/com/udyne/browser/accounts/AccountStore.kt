package com.udyne.browser.accounts

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val ALIAS = "peramban.accounts"
private const val IV_SIZE = 12

/** Akun tersimpan, dienkripsi dengan kunci Android Keystore yang tidak keluar dari HP. */
class AccountStore private constructor(private val file: File) {
    private val mutableAccounts = MutableStateFlow(load())
    val accounts = mutableAccounts.asStateFlow()

    fun save(account: Account) = edit { list ->
        if (list.any { it.id == account.id }) list.map { if (it.id == account.id) account else it }
        else list + account.copy(id = (list.maxOfOrNull { it.id } ?: 0) + 1)
    }

    fun remove(account: Account) = edit { it - account }

    fun import(list: List<Account>) = edit { Accounts.merge(it, list) }

    @Synchronized
    private fun edit(change: (List<Account>) -> List<Account>) {
        val next = change(mutableAccounts.value)
        runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key())
            file.writeBytes(cipher.iv + cipher.doFinal(Accounts.encode(next).toByteArray()))
            mutableAccounts.value = next
        }
    }

    private fun load(): List<Account> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val data = file.readBytes()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val iv = GCMParameterSpec(128, data, 0, IV_SIZE)
            cipher.init(Cipher.DECRYPT_MODE, key(), iv)
            Accounts.decode(String(cipher.doFinal(data, IV_SIZE, data.size - IV_SIZE)))
        }.getOrElse {
            // File yang tidak bisa dibuka disisihkan agar tidak tertimpa daftar kosong.
            file.renameTo(File(file.path + ".bad"))
            emptyList()
        }
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val purposes = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        val spec = KeyGenParameterSpec.Builder(ALIAS, purposes)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            .apply { init(spec) }
            .generateKey()
    }

    companion object {
        @Volatile private var instance: AccountStore? = null

        fun of(context: Context): AccountStore = instance ?: synchronized(this) {
            instance ?: AccountStore(File(context.applicationContext.filesDir, "accounts.bin"))
                .also { instance = it }
        }
    }
}
