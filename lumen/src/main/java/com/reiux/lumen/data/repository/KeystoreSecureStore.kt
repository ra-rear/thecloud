package com.reiux.lumen.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.reiux.lumen.util.LumenLogger
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Lightweight, zero-deprecation SharedPreferences backed by Android Keystore AES-256-GCM
 * and an atomic encrypted file (`[12-byte IV][ciphertext + 128-bit GCM tag]`).
 *
 * Replaces deprecated `EncryptedSharedPreferences` / `MasterKeys`.
 */
internal class KeystoreSecureStore(
    private val file: File,
    private val encryptor: (ByteArray) -> ByteArray = ::defaultEncrypt,
    private val decryptor: (ByteArray) -> ByteArray = ::defaultDecrypt
) : SharedPreferences {

    private val lock = Any()
    private val data = LinkedHashMap<String, String>()
    private val listeners = LinkedHashSet<SharedPreferences.OnSharedPreferenceChangeListener>()

    init {
        loadFromDisk()
    }

    private fun loadFromDisk() {
        synchronized(lock) {
            if (!file.isFile) return
            val raw = runCatching { file.readBytes() }.getOrNull() ?: return
            if (raw.size <= IV_SIZE_BYTES) return
            val plain = decryptor(raw)
            val json = JSONObject(String(plain, Charsets.UTF_8))
            val keys = json.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (!json.isNull(k)) {
                    data[k] = json.getString(k)
                }
            }
        }
    }

    private fun saveToDiskLocked(): Boolean {
        return try {
            if (data.isEmpty()) {
                if (file.exists()) file.delete()
                return true
            }
            val json = JSONObject()
            for ((k, v) in data) {
                json.put(k, v)
            }
            val encrypted = encryptor(json.toString().toByteArray(Charsets.UTF_8))
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeBytes(encrypted)
            if (!tmp.renameTo(file)) {
                file.delete()
                tmp.renameTo(file)
            }
            true
        } catch (e: Exception) {
            LumenLogger.w("Storage") { "KeystoreSecureStore write failed: ${e.javaClass.simpleName}: ${e.message}" }
            false
        }
    }

    override fun getAll(): MutableMap<String, *> = synchronized(lock) { LinkedHashMap(data) }

    override fun getString(key: String?, defValue: String?): String? = synchronized(lock) {
        if (key == null) defValue else data[key] ?: defValue
    }

    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = defValues
    override fun getInt(key: String?, defValue: Int): Int = defValue
    override fun getLong(key: String?, defValue: Long): Long = defValue
    override fun getFloat(key: String?, defValue: Float): Float = defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = defValue
    override fun contains(key: String?): Boolean = synchronized(lock) { key != null && data.containsKey(key) }

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private var clearAll = false
        private val pendingPut = LinkedHashMap<String, String?>()
        private val pendingRemove = LinkedHashSet<String>()

        override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply {
            if (key != null) {
                if (value == null) {
                    pendingRemove.add(key)
                    pendingPut.remove(key)
                } else {
                    pendingPut[key] = value
                    pendingRemove.remove(key)
                }
            }
        }

        override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = this
        override fun putInt(key: String?, value: Int): SharedPreferences.Editor = this
        override fun putLong(key: String?, value: Long): SharedPreferences.Editor = this
        override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = this
        override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = this

        override fun remove(key: String?): SharedPreferences.Editor = apply {
            if (key != null) {
                pendingRemove.add(key)
                pendingPut.remove(key)
            }
        }

        override fun clear(): SharedPreferences.Editor = apply {
            clearAll = true
            pendingPut.clear()
            pendingRemove.clear()
        }

        override fun commit(): Boolean {
            val changed = mutableListOf<String>()
            val ok: Boolean
            synchronized(lock) {
                if (clearAll) {
                    changed.addAll(data.keys)
                    data.clear()
                }
                for (k in pendingRemove) {
                    if (data.remove(k) != null) changed.add(k)
                }
                for ((k, v) in pendingPut) {
                    if (v != null) {
                        data[k] = v
                        changed.add(k)
                    }
                }
                ok = saveToDiskLocked()
            }
            if (ok && changed.isNotEmpty()) {
                val snapshot = synchronized(lock) { listeners.toList() }
                for (listener in snapshot) {
                    for (k in changed.distinct()) {
                        listener.onSharedPreferenceChanged(this@KeystoreSecureStore, k)
                    }
                }
            }
            return ok
        }

        override fun apply() {
            commit()
        }
    }

    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
        if (listener != null) synchronized(lock) { listeners.add(listener) }
    }

    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
        if (listener != null) synchronized(lock) { listeners.remove(listener) }
    }

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "lumen_accounts_aes_gcm_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        internal const val IV_SIZE_BYTES = 12
        const val STORE_FILE_NAME = "lumen_accounts.enc"

        fun open(context: Context): KeystoreSecureStore {
            return KeystoreSecureStore(File(context.filesDir, STORE_FILE_NAME))
        }

        private fun getOrCreateKey(): SecretKey {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
            if (existing != null) return existing.secretKey

            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            generator.init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
            return generator.generateKey()
        }

        private fun defaultEncrypt(plain: ByteArray): ByteArray {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val cipherText = cipher.doFinal(plain)
            return ByteArray(iv.size + cipherText.size).apply {
                System.arraycopy(iv, 0, this, 0, iv.size)
                System.arraycopy(cipherText, 0, this, iv.size, cipherText.size)
            }
        }

        private fun defaultDecrypt(payload: ByteArray): ByteArray {
            val iv = payload.copyOfRange(0, IV_SIZE_BYTES)
            val cipherText = payload.copyOfRange(IV_SIZE_BYTES, payload.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            return cipher.doFinal(cipherText)
        }
    }
}
