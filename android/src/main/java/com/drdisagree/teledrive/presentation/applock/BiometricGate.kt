package com.drdisagree.teledrive.presentation.applock

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import androidx.annotation.RequiresApi
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val GATE_KEY_ALIAS = "teledrive_device_owner_gate_v1"
private const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
private val GATE_CHALLENGE = "teledrive-gate".toByteArray(Charsets.UTF_8)

/**
 * Prompts the device owner using BiometricPrompt. On Android 11+ (API 30+), binds the prompt
 * to an AndroidKeyStore AES-GCM CryptoObject and verifies the unlocked cipher performed an
 * authenticated encryption (prevents non-crypto callback bypass).
 * Falls through without a secure lock so users are never locked out.
 */
fun requireDeviceOwner(
    activity: FragmentActivity?,
    title: String,
    subtitle: String,
    onDenied: (String?) -> Unit = {},
    onConfirmed: () -> Unit
) {
    val host = activity ?: run {
        onConfirmed()
        return
    }
    val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL
    if (BiometricManager.from(host).canAuthenticate(authenticators) !=
        BiometricManager.BIOMETRIC_SUCCESS
    ) {
        onConfirmed()
        return
    }

    val cryptoCipher = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        createGateCipher()
    } else {
        null
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && cryptoCipher == null) {
        onDenied("Unable to initialize secure authentication key")
        return
    }

    val prompt = BiometricPrompt(
        host,
        ContextCompat.getMainExecutor(host),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val verified = try {
                        val unlockedCipher = result.cryptoObject?.cipher ?: return onDenied(null)
                        unlockedCipher.doFinal(GATE_CHALLENGE).isNotEmpty()
                    } catch (_: Exception) {
                        false
                    }
                    if (verified) onConfirmed() else onDenied("Authentication verification failed")
                } else {
                    onConfirmed()
                }
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                val silent = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                    errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                    errorCode == BiometricPrompt.ERROR_CANCELED
                onDenied(if (silent) null else errString.toString())
            }
        }
    )

    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setAllowedAuthenticators(authenticators)
        .build()

    try {
        if (cryptoCipher != null) {
            prompt.authenticate(info, BiometricPrompt.CryptoObject(cryptoCipher))
        } else {
            prompt.authenticate(info)
        }
    } catch (_: Exception) {
        onDenied("Authentication could not be started")
    }
}

@RequiresApi(Build.VERSION_CODES.R)
private fun createGateCipher(): Cipher? = try {
    initGateCipher(getOrCreateGateKey(recreate = false))
} catch (_: KeyPermanentlyInvalidatedException) {
    try {
        initGateCipher(getOrCreateGateKey(recreate = true))
    } catch (_: Exception) {
        null
    }
} catch (_: Exception) {
    null
}

private fun initGateCipher(key: SecretKey): Cipher =
    Cipher.getInstance(CIPHER_TRANSFORMATION).apply {
        init(Cipher.ENCRYPT_MODE, key)
    }

@RequiresApi(Build.VERSION_CODES.R)
private fun getOrCreateGateKey(recreate: Boolean): SecretKey {
    val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    if (recreate && keyStore.containsAlias(GATE_KEY_ALIAS)) {
        keyStore.deleteEntry(GATE_KEY_ALIAS)
    }
    val existing = keyStore.getKey(GATE_KEY_ALIAS, null) as? SecretKey
    if (existing != null) return existing

    val spec = KeyGenParameterSpec.Builder(
        GATE_KEY_ALIAS,
        KeyProperties.PURPOSE_ENCRYPT
    )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setUserAuthenticationRequired(true)
        .setUserAuthenticationParameters(
            0,
            KeyProperties.AUTH_BIOMETRIC_STRONG or KeyProperties.AUTH_DEVICE_CREDENTIAL
        )
        .setInvalidatedByBiometricEnrollment(false)
        .build()

    return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE).run {
        init(spec)
        generateKey()
    }
}
