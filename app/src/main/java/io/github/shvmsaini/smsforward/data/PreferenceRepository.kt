package io.github.shvmsaini.smsforward.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.io.File

class PreferenceRepository(context: Context) {

    companion object {
        @Volatile
        private var INSTANCE: DataStore<UserPreferences>? = null

        private fun getDataStore(context: Context): DataStore<UserPreferences> {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDataStore(context).also { INSTANCE = it }
            }
        }

        private fun buildDataStore(context: Context): DataStore<UserPreferences> {
            AeadConfig.register()
            val aead = AndroidKeysetManager.Builder()
                .withSharedPref(context.applicationContext, "tink_keyset", "tink_prefs")
                .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
                .withMasterKeyUri("android-keystore://tink_master_key")
                .build().keysetHandle.getPrimitive(Aead::class.java)

            return DataStoreFactory.create(
                serializer = UserPreferencesSerializer(aead),
                produceFile = { File(context.applicationContext.filesDir, "user_prefs.pb") }
            )
        }
    }

    private val dataStore: DataStore<UserPreferences> = getDataStore(context)

    val userPreferencesFlow: Flow<UserPreferences> = dataStore.data

    suspend fun getDeviceRole(): DeviceRole {
        val prefs = userPreferencesFlow.first()
        return try {
            DeviceRole.valueOf(prefs.deviceRole.ifEmpty { DeviceRole.UNKNOWN.name })
        } catch (e: IllegalArgumentException) {
            DeviceRole.UNKNOWN
        }
    }

    suspend fun setDeviceRole(role: DeviceRole) {
        dataStore.updateData { currentPrefs ->
            currentPrefs.toBuilder().setDeviceRole(role.name).build()
        }
    }

    suspend fun isPaired(): Boolean {
        return userPreferencesFlow.first().isPaired
    }

    suspend fun setPaired(paired: Boolean) {
        dataStore.updateData { currentPrefs ->
            currentPrefs.toBuilder().setIsPaired(paired).build()
        }
    }

    suspend fun updatePairing(paired: Boolean, identifier: String?) {
        dataStore.updateData { currentPrefs ->
            currentPrefs.toBuilder()
                .setIsPaired(paired)
                .setActivePairingIdentifier(identifier ?: "")
                .build()
        }
    }

    suspend fun getActivePairingIdentifier(): String? {
        val identifier = userPreferencesFlow.first().activePairingIdentifier
        return if (identifier.isNullOrEmpty()) null else identifier
    }

    suspend fun setActivePairingIdentifier(identifier: String?) {
        dataStore.updateData { currentPrefs ->
            currentPrefs.toBuilder().setActivePairingIdentifier(identifier ?: "").build()
        }
    }

    suspend fun clearAll() {
        dataStore.updateData { UserPreferences.getDefaultInstance() }
    }

    suspend fun saveMessages(messages: List<SmsMessageData>) {
        dataStore.updateData { currentPrefs ->
            val savedSmsList = messages.map { msg ->
                SavedSms.newBuilder()
                    .setId(msg.id)
                    .setSender(msg.sender)
                    .setBody(msg.body)
                    .setTimestamp(msg.timestamp)
                    .build()
            }
            currentPrefs.toBuilder()
                .clearSmsHistory()
                .addAllSmsHistory(savedSmsList)
                .build()
        }
    }

    suspend fun clearMessages() {
        dataStore.updateData { currentPrefs ->
            currentPrefs.toBuilder().clearSmsHistory().build()
        }
    }
}
