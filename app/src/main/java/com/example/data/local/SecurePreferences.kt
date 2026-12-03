package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "madrasati_secure_prefs")

data class AppPreferencesState(
    val activeChildId: String? = null,
    val selectedSemester: Int = 1,
    val offlineOnlyMode: Boolean = false,
    val requirePinForChildSwitch: Boolean = false,
    val cloudEndpointUrl: String = "",
    val lastSyncTimestamp: Long = 0L,
    val isDarkTheme: Boolean = false
)

class SecurePreferences(private val context: Context) {

    private object Keys {
        val ACTIVE_CHILD_ID = stringPreferencesKey("active_child_id")
        val SELECTED_SEMESTER = androidx.datastore.preferences.core.intPreferencesKey("selected_semester")
        val OFFLINE_ONLY = booleanPreferencesKey("offline_only_mode")
        val REQUIRE_PIN_SWITCH = booleanPreferencesKey("require_pin_child_switch")
        val CLOUD_ENDPOINT = stringPreferencesKey("cloud_endpoint_url")
        val LAST_SYNC_AT = longPreferencesKey("last_sync_timestamp")
        val PIN_HASH = stringPreferencesKey("parent_pin_hash")
        val PIN_SALT = stringPreferencesKey("parent_pin_salt")
        val DARK_THEME = booleanPreferencesKey("is_dark_theme")
    }

    val preferencesFlow: Flow<AppPreferencesState> = context.dataStore.data.map { prefs ->
        AppPreferencesState(
            activeChildId = prefs[Keys.ACTIVE_CHILD_ID],
            selectedSemester = prefs[Keys.SELECTED_SEMESTER] ?: 1,
            offlineOnlyMode = prefs[Keys.OFFLINE_ONLY] ?: false,
            requirePinForChildSwitch = prefs[Keys.REQUIRE_PIN_SWITCH] ?: false,
            cloudEndpointUrl = prefs[Keys.CLOUD_ENDPOINT] ?: "",
            lastSyncTimestamp = prefs[Keys.LAST_SYNC_AT] ?: 0L,
            isDarkTheme = prefs[Keys.DARK_THEME] ?: false
        )
    }

    suspend fun setActiveChildId(childId: String) {
        context.dataStore.edit { it[Keys.ACTIVE_CHILD_ID] = childId }
    }

    suspend fun setSelectedSemester(semester: Int) {
        context.dataStore.edit { it[Keys.SELECTED_SEMESTER] = semester }
    }

    suspend fun setOfflineOnlyMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OFFLINE_ONLY] = enabled }
    }

    suspend fun setRequirePinForChildSwitch(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REQUIRE_PIN_SWITCH] = enabled }
    }

    suspend fun setCloudEndpointUrl(url: String) {
        context.dataStore.edit { it[Keys.CLOUD_ENDPOINT] = url.trim() }
    }

    suspend fun setLastSyncTimestamp(timestamp: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNC_AT] = timestamp }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun saveParentPin(rawPin: String): String {
        val saltBytes = ByteArray(16)
        SecureRandom().nextBytes(saltBytes)
        val salt = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hash = hashPinWithSalt(rawPin, salt)
        context.dataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = salt
            prefs[Keys.PIN_HASH] = hash
        }
        return hash
    }

    suspend fun verifyParentPin(rawPin: String): Boolean {
        val prefs = context.dataStore.data.first()
        val salt = prefs[Keys.PIN_SALT] ?: return false
        val expectedHash = prefs[Keys.PIN_HASH] ?: return false
        return hashPinWithSalt(rawPin, salt) == expectedHash
    }

    suspend fun hasParentPin(): Boolean {
        val prefs = context.dataStore.data.first()
        return !prefs[Keys.PIN_HASH].isNullOrEmpty()
    }

    private fun hashPinWithSalt(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val combined = "$salt:$pin".toByteArray(Charsets.UTF_8)
        val hashed = digest.digest(combined)
        return hashed.joinToString("") { "%02x".format(it) }
    }
}
