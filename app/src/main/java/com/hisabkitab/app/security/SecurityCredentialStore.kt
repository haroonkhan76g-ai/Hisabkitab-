package com.hisabkitab.app.security

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.hisabkitab.app.models.AutoLockTimeout
import com.hisabkitab.app.models.LockoutRecord
import com.hisabkitab.app.models.PinVerifierRecord
import com.hisabkitab.app.models.SecurityVaultState
import org.json.JSONObject
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.util.concurrent.atomic.AtomicReference
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface SecurityClock {
    fun wallTimeMillis(): Long
    fun elapsedRealtimeMillis(): Long
    fun bootCount(): Int
}

class AndroidSecurityClock(private val context: Context) : SecurityClock {
    override fun wallTimeMillis(): Long = System.currentTimeMillis()
    override fun elapsedRealtimeMillis(): Long = SystemClock.elapsedRealtime()
    override fun bootCount(): Int = runCatching {
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
    }.getOrDefault(0)
}

interface SecurityStorageBackend {
    fun readSerialized(): String?
    fun writeSerialized(serialized: String)
    fun clear()
}

/**
 * Stores security metadata & PBKDF2 verifiers in private app-internal storage encrypted via
 * Android Keystore AES-256-GCM (never in Room, DataStore, logs, or backups).
 */
class AndroidKeystoreSecurityStorage(
    private val context: Context
) : SecurityStorageBackend {

    private val lock = Any()
    private val vaultFile: File
        get() = File(File(context.filesDir, "security").apply { mkdirs() }, "vault_v1.enc")

    override fun readSerialized(): String? = synchronized(lock) {
        val file = vaultFile
        if (!file.exists() || file.length() == 0L) return null
        val envelope = file.readText(StandardCharsets.UTF_8)
        val parts = envelope.split('|')
        if (parts.size != 3 || parts[0] != ENVELOPE_VERSION) {
            throw IllegalStateException("Corrupted security vault envelope.")
        }
        val iv = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipherBytes = Base64.decode(parts[2], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(GCM_TAG_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), spec)
        val plain = cipher.doFinal(cipherBytes)
        String(plain, StandardCharsets.UTF_8)
    }

    override fun writeSerialized(serialized: String) = synchronized(lock) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(serialized.toByteArray(StandardCharsets.UTF_8))
        val envelope = buildString {
            append(ENVELOPE_VERSION)
            append('|')
            append(Base64.encodeToString(iv, Base64.NO_WRAP))
            append('|')
            append(Base64.encodeToString(cipherBytes, Base64.NO_WRAP))
        }
        val target = vaultFile
        val temp = File(target.parentFile, "vault_v1.tmp")
        temp.writeText(envelope, StandardCharsets.UTF_8)
        temp.setReadable(true, true)
        temp.setWritable(true, true)
        if (target.exists()) {
            target.delete()
        }
        if (!temp.renameTo(target)) {
            target.writeText(envelope, StandardCharsets.UTF_8)
            temp.delete()
        }
        target.setReadable(true, true)
        target.setWritable(true, true)
        Unit
    }

    override fun clear() = synchronized(lock) {
        val target = vaultFile
        if (target.exists()) {
            target.delete()
        }
        Unit
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "hisabkitab_security_master_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val ENVELOPE_VERSION = "HKSEC1"
    }
}

class InMemorySecurityStorageBackend : SecurityStorageBackend {
    private val ref = AtomicReference<String?>(null)
    override fun readSerialized(): String? = ref.get()
    override fun writeSerialized(serialized: String) {
        ref.set(serialized)
    }
    override fun clear() {
        ref.set(null)
    }
}

class SecurityCredentialStore(
    private val backend: SecurityStorageBackend
) {
    fun readState(): SecurityVaultState {
        val raw = runCatching { backend.readSerialized() }.getOrNull() ?: return SecurityVaultState()
        return runCatching { decodeState(raw) }.getOrDefault(SecurityVaultState())
    }

    fun writeState(state: SecurityVaultState) {
        backend.writeSerialized(encodeState(state))
    }

    fun clearAll() {
        backend.clear()
    }

    private fun encodeState(state: SecurityVaultState): String {
        val root = JSONObject().apply {
            put("appLockEnabled", state.appLockEnabled)
            put("fingerprintEnabled", state.fingerprintEnabled)
            put("autoLockTimeout", state.autoLockTimeout.key)
            put("biometricInvalidatedNotice", state.biometricInvalidatedNotice)

            state.pinVerifier?.let { pin ->
                put("pinVerifier", JSONObject().apply {
                    put("algorithm", pin.algorithm)
                    put("iterations", pin.iterations)
                    put("saltBase64", pin.saltBase64)
                    put("verifierBase64", pin.verifierBase64)
                    put("pinLength", pin.pinLength)
                    put("updatedAtMillis", pin.updatedAtMillis)
                })
            }

            put("lockout", JSONObject().apply {
                put("failedAttempts", state.lockout.failedAttempts)
                put("lockoutDurationMillis", state.lockout.lockoutDurationMillis)
                put("lockoutStartedWallMillis", state.lockout.lockoutStartedWallMillis)
                put("lockoutEndsWallMillis", state.lockout.lockoutEndsWallMillis)
                put("lockoutStartedElapsedMillis", state.lockout.lockoutStartedElapsedMillis)
                put("lockoutEndsElapsedMillis", state.lockout.lockoutEndsElapsedMillis)
                put("lockoutBootCount", state.lockout.lockoutBootCount)
            })
        }
        return root.toString()
    }

    private fun decodeState(json: String): SecurityVaultState {
        val root = JSONObject(json)
        val pinObj = root.optJSONObject("pinVerifier")
        val pinVerifier = pinObj?.let { obj ->
            PinVerifierRecord(
                algorithm = obj.getString("algorithm"),
                iterations = obj.getInt("iterations"),
                saltBase64 = obj.getString("saltBase64"),
                verifierBase64 = obj.getString("verifierBase64"),
                pinLength = obj.getInt("pinLength"),
                updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
            )
        }
        val lockObj = root.optJSONObject("lockout")
        val lockout = if (lockObj != null) {
            LockoutRecord(
                failedAttempts = lockObj.optInt("failedAttempts", 0).coerceAtLeast(0),
                lockoutDurationMillis = lockObj.optLong("lockoutDurationMillis", 0L).coerceAtLeast(0L),
                lockoutStartedWallMillis = lockObj.optLong("lockoutStartedWallMillis", 0L),
                lockoutEndsWallMillis = lockObj.optLong("lockoutEndsWallMillis", 0L),
                lockoutStartedElapsedMillis = lockObj.optLong("lockoutStartedElapsedMillis", 0L),
                lockoutEndsElapsedMillis = lockObj.optLong("lockoutEndsElapsedMillis", 0L),
                lockoutBootCount = lockObj.optInt("lockoutBootCount", 0)
            )
        } else {
            LockoutRecord()
        }
        return SecurityVaultState(
            appLockEnabled = root.optBoolean("appLockEnabled", false) && pinVerifier != null,
            fingerprintEnabled = root.optBoolean("fingerprintEnabled", false) && pinVerifier != null,
            autoLockTimeout = AutoLockTimeout.fromKey(root.optString("autoLockTimeout")),
            pinVerifier = pinVerifier,
            lockout = lockout,
            biometricInvalidatedNotice = root.optBoolean("biometricInvalidatedNotice", false)
        )
    }
}
