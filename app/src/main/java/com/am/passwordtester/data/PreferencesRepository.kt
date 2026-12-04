package com.am.passwordtester.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.am.passwordtester.domain.AppSettings
import com.am.passwordtester.domain.ConnectionErrorCategory
import com.am.passwordtester.domain.TestHistoryEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.amDataStore: DataStore<Preferences> by preferencesDataStore(name = "am_password_tester_prefs")

class PreferencesRepository(
    context: Context,
    private val cryptoManager: SecureCryptoManager = SecureCryptoManager()
) {
    private val dataStore = context.applicationContext.amDataStore

    private object Keys {
        val SAVE_PASSWORDS = booleanPreferencesKey("save_passwords_locally")
        val TIMEOUT_SECONDS = intPreferencesKey("connection_timeout_seconds")
        val GROUP_DUPLICATE_SSIDS = booleanPreferencesKey("group_duplicate_ssids")
        val SHOW_HIDDEN_NETWORKS = booleanPreferencesKey("show_hidden_networks")
        val SAVED_PASSWORDS_MAP = stringPreferencesKey("encrypted_saved_passwords")
        val TEST_HISTORY_JSON = stringPreferencesKey("test_history_json")
    }

    val settingsFlow: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            savePasswordsLocally = prefs[Keys.SAVE_PASSWORDS] ?: false,
            connectionTimeoutSeconds = prefs[Keys.TIMEOUT_SECONDS] ?: 25,
            groupDuplicateSsids = prefs[Keys.GROUP_DUPLICATE_SSIDS] ?: false,
            showHiddenNetworks = prefs[Keys.SHOW_HIDDEN_NETWORKS] ?: true
        )
    }

    val historyFlow: Flow<List<TestHistoryEntry>> = dataStore.data.map { prefs ->
        parseHistory(prefs[Keys.TEST_HISTORY_JSON].orEmpty())
    }

    val savedPasswordsFlow: Flow<List<String>> = dataStore.data.map { prefs ->
        val shouldSave = prefs[Keys.SAVE_PASSWORDS] ?: false
        if (!shouldSave) {
            listOf("", "", "", "")
        } else {
            parseEncryptedPasswords(prefs[Keys.SAVED_PASSWORDS_MAP].orEmpty())
        }
    }

    suspend fun updateSavePasswordsLocally(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.SAVE_PASSWORDS] = enabled
            if (!enabled) {
                prefs.remove(Keys.SAVED_PASSWORDS_MAP)
            }
        }
    }

    suspend fun updateTimeoutSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(10, 60)
        dataStore.edit { prefs ->
            prefs[Keys.TIMEOUT_SECONDS] = clamped
        }
    }

    suspend fun updateGroupDuplicateSsids(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.GROUP_DUPLICATE_SSIDS] = enabled
        }
    }

    suspend fun updateShowHiddenNetworks(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.SHOW_HIDDEN_NETWORKS] = enabled
        }
    }

    suspend fun saveLocalPasswords(passwords: List<String>) {
        val normalized = (0 until 4).map { idx -> passwords.getOrNull(idx).orEmpty() }
        val jsonArray = JSONArray()
        normalized.forEach { pwd ->
            val encrypted = if (pwd.isEmpty()) "" else cryptoManager.encrypt(pwd) ?: ""
            jsonArray.put(encrypted)
        }
        dataStore.edit { prefs ->
            if (prefs[Keys.SAVE_PASSWORDS] == true) {
                prefs[Keys.SAVED_PASSWORDS_MAP] = jsonArray.toString()
            }
        }
    }

    suspend fun clearSavedPasswords() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.SAVED_PASSWORDS_MAP)
        }
    }

    suspend fun addHistoryEntry(entry: TestHistoryEntry) {
        dataStore.edit { prefs ->
            val current = parseHistory(prefs[Keys.TEST_HISTORY_JSON].orEmpty()).toMutableList()
            current.add(0, entry)
            val trimmed = current.take(100)
            prefs[Keys.TEST_HISTORY_JSON] = serializeHistory(trimmed)
        }
    }

    suspend fun clearHistory() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.TEST_HISTORY_JSON)
        }
    }

    private fun parseEncryptedPasswords(rawJson: String): List<String> {
        if (rawJson.isBlank()) return listOf("", "", "", "")
        return try {
            val array = JSONArray(rawJson)
            (0 until 4).map { index ->
                val payload = array.optString(index, "")
                if (payload.isEmpty()) "" else cryptoManager.decrypt(payload)
            }
        } catch (_: Exception) {
            listOf("", "", "", "")
        }
    }

    private fun serializeHistory(entries: List<TestHistoryEntry>): String {
        val array = JSONArray()
        entries.forEach { entry ->
            val obj = JSONObject().apply {
                put("id", entry.id)
                put("ssid", entry.ssid)
                put("bssid", entry.bssid)
                put("slot", entry.passwordSlotNumber)
                put("ts", entry.timestampMillis)
                put("label", entry.resultLabel)
                put("success", entry.isSuccess)
                put("err", entry.errorCategory?.name ?: "")
                put("summary", entry.diagnosticSummary)
                put("internet", entry.hasInternetAccess)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun parseHistory(rawJson: String): List<TestHistoryEntry> {
        if (rawJson.isBlank()) return emptyList()
        return try {
            val array = JSONArray(rawJson)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val errName = obj.optString("err", "")
                    val errorCategory = if (errName.isNotEmpty()) {
                        runCatching { ConnectionErrorCategory.valueOf(errName) }.getOrNull()
                    } else null
                    add(
                        TestHistoryEntry(
                            id = obj.optString("id"),
                            ssid = obj.optString("ssid"),
                            bssid = obj.optString("bssid"),
                            passwordSlotNumber = obj.optInt("slot", 1),
                            timestampMillis = obj.optLong("ts", 0L),
                            resultLabel = obj.optString("label", "FAILED"),
                            isSuccess = obj.optBoolean("success", false),
                            errorCategory = errorCategory,
                            diagnosticSummary = obj.optString("summary", ""),
                            hasInternetAccess = obj.optBoolean("internet", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
