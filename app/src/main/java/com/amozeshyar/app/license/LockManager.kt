package com.amozeshyar.app.license

import android.content.Context
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object LockManager {
    private const val K_ENABLED = "lock_enabled_v1"
    private const val K_SALT = "lock_salt_v1"
    private const val K_HASH = "lock_hash_v1"
    private const val K_BIO = "lock_bio_v1"
    private const val ITERATIONS = 120_000

    var initialized by mutableStateOf(false)
        private set
    var enabled by mutableStateOf(false)
        private set
    var biometricEnabled by mutableStateOf(false)
        private set
    var locked by mutableStateOf(false)
        private set

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        enabled = SecureStore.get(context, K_ENABLED) == "1" && hasPin(context)
        biometricEnabled = enabled && SecureStore.get(context, K_BIO) == "1"
        // Lock only after a real device lock event; do not lock on normal app start/minimize.
        locked = false
    }

    fun hasPin(context: Context): Boolean = SecureStore.get(context, K_HASH) != null

    fun setPin(context: Context, pin: String): Boolean {
        if (pin.length < 4) return false
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = hash(pin, salt)
        SecureStore.put(context, K_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
        SecureStore.put(context, K_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
        SecureStore.put(context, K_ENABLED, "1")
        enabled = true
        locked = false
        return true
    }

    fun verifyPin(context: Context, pin: String): Boolean {
        val saltText = SecureStore.get(context, K_SALT) ?: return false
        val hashText = SecureStore.get(context, K_HASH) ?: return false
        val salt = runCatching { Base64.decode(saltText, Base64.NO_WRAP) }.getOrNull() ?: return false
        val expected = runCatching { Base64.decode(hashText, Base64.NO_WRAP) }.getOrNull() ?: return false
        val actual = hash(pin, salt)
        return MessageDigest.isEqual(expected, actual)
    }

    fun unlockWithPin(context: Context, pin: String): Boolean {
        val ok = verifyPin(context, pin)
        if (ok) locked = false
        return ok
    }

    fun disable(context: Context, pin: String): Boolean {
        if (!verifyPin(context, pin)) return false
        SecureStore.remove(context, K_ENABLED)
        SecureStore.remove(context, K_SALT)
        SecureStore.remove(context, K_HASH)
        SecureStore.remove(context, K_BIO)
        enabled = false
        biometricEnabled = false
        locked = false
        return true
    }

    fun setBiometric(context: Context, on: Boolean) {
        if (on && !enabled) return
        SecureStore.put(context, K_BIO, if (on) "1" else "0")
        biometricEnabled = on
    }

    fun lock() {
        if (enabled) locked = true
    }

    fun unlock() {
        locked = false
    }

    private fun hash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
    }
}
