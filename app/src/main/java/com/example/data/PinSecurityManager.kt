package com.example.data

import android.content.Context
import android.content.ContextWrapper
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

private val Context.securityDataStore: DataStore<Preferences> by preferencesDataStore(name = "hisab_security")

class PinSecurityManager(private val context: Context) {
    private val appContext = context.applicationContext

    private object Keys {
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val LOCK_ON_START = booleanPreferencesKey("lock_on_start")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val LAST_ACTIVE_MS = longPreferencesKey("last_active_ms")
        val AUTO_LOCK_SEC = longPreferencesKey("auto_lock_sec")
        val RECOVERY_CODE_HASH = stringPreferencesKey("recovery_code_hash")
        val RECOVERY_SALT = stringPreferencesKey("recovery_salt")
    }

    suspend fun hasPin(): Boolean {
        val prefs = appContext.securityDataStore.data.first()
        return !prefs[Keys.PIN_HASH].isNullOrBlank()
    }

    suspend fun isLockOnStartEnabled(): Boolean {
        val prefs = appContext.securityDataStore.data.first()
        return prefs[Keys.LOCK_ON_START] ?: false
    }

    suspend fun isBiometricEnabled(): Boolean {
        val prefs = appContext.securityDataStore.data.first()
        return prefs[Keys.BIOMETRIC_ENABLED] ?: false
    }

    suspend fun getAutoLockSeconds(): Long {
        val prefs = appContext.securityDataStore.data.first()
        return prefs[Keys.AUTO_LOCK_SEC] ?: 120L
    }

    suspend fun setPin(pin: String, recoveryAnswer: String? = null) {
        val salt = generateSalt()
        val hash = sha256(salt, pin)
        appContext.securityDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = salt
            prefs[Keys.PIN_HASH] = hash
            prefs[Keys.LOCK_ON_START] = true
            if (!recoveryAnswer.isNullOrBlank()) {
                val rSalt = generateSalt()
                prefs[Keys.RECOVERY_SALT] = rSalt
                prefs[Keys.RECOVERY_CODE_HASH] = sha256(rSalt, recoveryAnswer.trim().lowercase())
            }
        }
    }

    suspend fun clearPin() {
        appContext.securityDataStore.edit { prefs ->
            prefs.remove(Keys.PIN_HASH)
            prefs.remove(Keys.PIN_SALT)
            prefs[Keys.LOCK_ON_START] = false
            prefs[Keys.BIOMETRIC_ENABLED] = false
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = appContext.securityDataStore.data.first()
        val salt = prefs[Keys.PIN_SALT] ?: return false
        val expected = prefs[Keys.PIN_HASH] ?: return false
        return MessageDigest.isEqual(
            sha256(salt, pin).toByteArray(Charsets.UTF_8),
            expected.toByteArray(Charsets.UTF_8)
        )
    }

    suspend fun verifyRecoveryAnswer(answer: String): Boolean {
        val prefs = appContext.securityDataStore.data.first()
        val salt = prefs[Keys.RECOVERY_SALT] ?: return false
        val expected = prefs[Keys.RECOVERY_CODE_HASH] ?: return false
        return MessageDigest.isEqual(
            sha256(salt, answer.trim().lowercase()).toByteArray(Charsets.UTF_8),
            expected.toByteArray(Charsets.UTF_8)
        )
    }

    suspend fun hasRecoveryAnswer(): Boolean {
        val prefs = appContext.securityDataStore.data.first()
        return !prefs[Keys.RECOVERY_CODE_HASH].isNullOrBlank()
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        appContext.securityDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setLockOnStart(enabled: Boolean) {
        appContext.securityDataStore.edit { it[Keys.LOCK_ON_START] = enabled }
    }

    suspend fun setAutoLockSeconds(seconds: Long) {
        appContext.securityDataStore.edit { it[Keys.AUTO_LOCK_SEC] = seconds }
    }

    suspend fun markActive() {
        appContext.securityDataStore.edit { it[Keys.LAST_ACTIVE_MS] = System.currentTimeMillis() }
    }

    suspend fun shouldLockAfterPause(): Boolean {
        val prefs = appContext.securityDataStore.data.first()
        if (prefs[Keys.PIN_HASH].isNullOrBlank()) return false
        val timeoutSec = prefs[Keys.AUTO_LOCK_SEC] ?: 120L
        if (timeoutSec <= 0L) return false
        val last = prefs[Keys.LAST_ACTIVE_MS] ?: return false
        return (System.currentTimeMillis() - last) >= timeoutSec * 1000L
    }

    fun isBiometricAvailable(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return try {
            val bm = appContext.getSystemService(BiometricManager::class.java) ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
            } else {
                @Suppress("DEPRECATION")
                bm.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
            }
        } catch (_: Exception) {
            false
        }
    }

    fun promptBiometric(
        uiContext: Context,
        title: String,
        subtitle: String,
        negativeLabel: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onError("Biometric authentication requires Android 9 or newer.")
            return
        }
        val activity = uiContext.findHostActivity() ?: run {
            onError("Unable to show biometric prompt.")
            return
        }
        try {
            val executor = activity.mainExecutor
            val prompt = BiometricPrompt.Builder(activity)
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButton(negativeLabel, executor) { _, _ -> }
                .build()
            prompt.authenticate(
                CancellationSignal(),
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onSuccess()
                    }
                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        onError(errString?.toString() ?: "Biometric cancelled")
                    }
                }
            )
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Biometric unavailable")
        }
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun sha256(salt: String, value: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val combined = "$salt:$value".toByteArray(Charsets.UTF_8)
        return digest.digest(combined).joinToString("") { "%02x".format(it) }
    }

    private tailrec fun Context?.findHostActivity(): android.app.Activity? = when (this) {
        is android.app.Activity -> this
        is ContextWrapper -> baseContext.findHostActivity()
        else -> null
    }
}
