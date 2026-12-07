package ir.familydatamanager.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "family_manager")
private val DEVICES_KEY = stringPreferencesKey("devices_json")
private val HOME_SSID_KEY = stringPreferencesKey("home_ssid")

class QuotaRepository(private val context: Context) {
    val devices: Flow<List<DeviceQuota>> = context.dataStore.data.map { prefs ->
        decodeDevices(prefs[DEVICES_KEY] ?: "[]")
    }

    suspend fun addDevice(device: DeviceQuota) {
        context.dataStore.edit { prefs ->
            val current = decodeDevices(prefs[DEVICES_KEY] ?: "[]")
            prefs[DEVICES_KEY] = encodeDevices(current + device)
        }
    }

    suspend fun removeDevice(id: String) {
        context.dataStore.edit { prefs ->
            val current = decodeDevices(prefs[DEVICES_KEY] ?: "[]")
            prefs[DEVICES_KEY] = encodeDevices(current.filterNot { it.id == id })
        }
    }

    suspend fun setHomeSsid(ssid: String) {
        context.dataStore.edit { it[HOME_SSID_KEY] = ssid }
    }

    fun homeSsid(): Flow<String> =
        context.dataStore.data.map { it[HOME_SSID_KEY].orEmpty() }

    private fun encodeDevices(items: List<DeviceQuota>): String {
        val array = JSONArray()
        items.forEach {
            array.put(JSONObject().apply {
                put("id", it.id)
                put("name", it.name)
                put("limit", it.dailyLimitBytes)
                put("used", it.usedBytes)
                put("dayKey", it.dayKey)
            })
        }
        return array.toString()
    }

    private fun decodeDevices(raw: String): List<DeviceQuota> = runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val obj = array.getJSONObject(i)
            DeviceQuota(
                id = obj.getString("id"),
                name = obj.getString("name"),
                dailyLimitBytes = obj.getLong("limit"),
                usedBytes = obj.optLong("used", 0L),
                dayKey = obj.optString("dayKey", java.time.LocalDate.now().toString())
            )
        }
    }.getOrDefault(emptyList())
}
