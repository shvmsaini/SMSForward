package io.github.shvmsaini.smsforward.data

import androidx.datastore.core.Serializer
import com.google.crypto.tink.Aead
import java.io.InputStream
import java.io.OutputStream

class UserPreferencesSerializer(private val aead: Aead) : Serializer<UserPreferences> {
    override val defaultValue: UserPreferences = UserPreferences.getDefaultInstance()

    override suspend fun readFrom(input: InputStream): UserPreferences {
        return try {
            val encryptedBytes = input.readBytes()
            if (encryptedBytes.isEmpty()) {
                return defaultValue
            }
            val decryptedBytes = aead.decrypt(encryptedBytes, null)
            UserPreferences.parseFrom(decryptedBytes)
        } catch (e: Exception) {
            defaultValue
        }
    }

    override suspend fun writeTo(t: UserPreferences, output: OutputStream) {
        val bytes = t.toByteArray()
        val encryptedBytes = aead.encrypt(bytes, null)
        output.write(encryptedBytes)
    }
}
