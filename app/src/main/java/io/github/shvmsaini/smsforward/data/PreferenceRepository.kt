package io.github.shvmsaini.smsforward.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class PreferenceRepository(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val sharedPreferences: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "pairing_prefs_encrypted",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    companion object {
        private const val KEY_DEVICE_ROLE = "device_role"
        private const val KEY_IS_PAIRED = "is_paired"
        private const val KEY_ACTIVE_PAIRING_IDENTIFIER = "active_pairing_identifier"
    }

    fun getDeviceRole(): DeviceRole {
        val roleName = sharedPreferences.getString(KEY_DEVICE_ROLE, DeviceRole.UNKNOWN.name)
        return try {
            DeviceRole.valueOf(roleName ?: DeviceRole.UNKNOWN.name)
        } catch (e: IllegalArgumentException) {
            DeviceRole.UNKNOWN
        }
    }

    fun setDeviceRole(role: DeviceRole) {
        sharedPreferences.edit().putString(KEY_DEVICE_ROLE, role.name).apply()
    }

    fun isPaired(): Boolean {
        return sharedPreferences.getBoolean(KEY_IS_PAIRED, false)
    }

    fun setPaired(paired: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_IS_PAIRED, paired).apply()
    }

    fun getActivePairingIdentifier(): String? {
        return sharedPreferences.getString(KEY_ACTIVE_PAIRING_IDENTIFIER, null)
    }

    fun setActivePairingIdentifier(identifier: String?) {
        sharedPreferences.edit().putString(KEY_ACTIVE_PAIRING_IDENTIFIER, identifier).apply()
    }

    fun clearAll() {
        sharedPreferences.edit().clear().apply()
    }
}
