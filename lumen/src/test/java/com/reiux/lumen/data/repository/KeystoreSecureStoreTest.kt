package com.reiux.lumen.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class KeystoreSecureStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    // Simple reversible framing + XOR cipher for JVM unit tests (AndroidKeyStore isn't available on host JVM).
    private fun fakeEncrypt(plain: ByteArray): ByteArray {
        val iv = ByteArray(KeystoreSecureStore.IV_SIZE_BYTES) { 0x5A }
        val body = ByteArray(plain.size) { i -> (plain[i].toInt() xor 0x33).toByte() }
        return iv + body
    }

    private fun fakeDecrypt(payload: ByteArray): ByteArray {
        val body = payload.copyOfRange(KeystoreSecureStore.IV_SIZE_BYTES, payload.size)
        return ByteArray(body.size) { i -> (body[i].toInt() xor 0x33).toByte() }
    }

    @Test
    fun `commit persists encrypted data and reloads cleanly`() {
        val file = tempFolder.newFile("lumen_accounts.enc").apply { delete() }
        val store = KeystoreSecureStore(file, ::fakeEncrypt, ::fakeDecrypt)

        var notifiedKey: String? = null
        store.registerOnSharedPreferenceChangeListener { _, key -> notifiedKey = key }

        assertTrue(store.edit().putString("accounts", "[{\"email\":\"a@b.com\"}]").commit())
        assertEquals("accounts", notifiedKey)
        assertTrue(file.exists())

        // Verify raw file contents are not plaintext.
        val raw = file.readText(Charsets.ISO_8859_1)
        assertFalse(raw.contains("a@b.com"))

        // Reload in a fresh instance.
        val reloaded = KeystoreSecureStore(file, ::fakeEncrypt, ::fakeDecrypt)
        assertEquals("[{\"email\":\"a@b.com\"}]", reloaded.getString("accounts", null))

        // Remove & clear deletes the backing file.
        assertTrue(reloaded.edit().remove("accounts").commit())
        assertNull(reloaded.getString("accounts", null))
        assertFalse(file.exists())
    }
}
