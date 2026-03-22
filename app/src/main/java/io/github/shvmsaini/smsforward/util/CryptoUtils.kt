package io.github.shvmsaini.smsforward.util

import android.util.Base64
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object CryptoUtils {
    private const val ALGORITHM = "AES/GCM/NoPadding"
    private const val TAG_LENGTH_BIT = 128
    private const val IV_LENGTH_BYTE = 12

    private fun getSecretKey(pairingCode: String): SecretKeySpec {
        val digest = MessageDigest.getInstance("SHA-256")
        val keyBytes = digest.digest(pairingCode.toByteArray(Charsets.UTF_8))
        return SecretKeySpec(keyBytes, "AES")
    }

    /**
     * Generates a unique ID for the database path that is different from the encryption key.
     * This ensures the server never sees the secret used for encryption.
     */
    fun getRoutingId(pairingCode: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest("routing_$pairingCode".toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(hashBytes, Base64.NO_WRAP)
            .replace("/", "_")
            .replace("+", "-")
            .replace("=", "")
    }

    fun encrypt(plainText: String, pairingCode: String): String {
        val cipher = Cipher.getInstance(ALGORITHM)
        val key = getSecretKey(pairingCode)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val encryptedBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        
        // Combine IV and encrypted bytes
        val combined = ByteArray(iv.size + encryptedBytes.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(encryptedBytes, 0, combined, iv.size, encryptedBytes.size)
        
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    fun decrypt(encryptedText: String, pairingCode: String): String {
        return try {
            val combined = Base64.decode(encryptedText, Base64.NO_WRAP)
            val iv = combined.sliceArray(0 until IV_LENGTH_BYTE)
            val encryptedBytes = combined.sliceArray(IV_LENGTH_BYTE until combined.size)

            val cipher = Cipher.getInstance(ALGORITHM)
            val key = getSecretKey(pairingCode)
            val spec = GCMParameterSpec(TAG_LENGTH_BIT, iv)
            cipher.init(Cipher.DECRYPT_MODE, key, spec)
            
            String(cipher.doFinal(encryptedBytes), Charsets.UTF_8)
        } catch (e: Exception) {
            "Error decrypting message"
        }
    }
}
