package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BrowserBookmark
import com.example.model.CalcHistoryItem
import com.example.model.EqPreset
import com.example.model.OsPreferences
import com.example.ui.theme.AccentPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.ratDataStore: DataStore<Preferences> by preferencesDataStore(name = "rat_os_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val HOLO_EFFECTS = booleanPreferencesKey("holo_effects")
        val CLOCK_24H = booleanPreferencesKey("clock_24h")
        val CLOCK_SECONDS = booleanPreferencesKey("clock_seconds")
        val USE_CELSIUS = booleanPreferencesKey("use_celsius")
        val COMPACT_GRID = booleanPreferencesKey("compact_grid")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val FOCUS_MODE = booleanPreferencesKey("focus_mode")
        val AUTO_REFRESH_WEATHER = booleanPreferencesKey("auto_refresh_weather")
        val WEATHER_CITY_QUERY = stringPreferencesKey("weather_city_query")
        val WEATHER_LAT = doublePreferencesKey("weather_lat")
        val WEATHER_LON = doublePreferencesKey("weather_lon")
        val WEATHER_CITY_NAME = stringPreferencesKey("weather_city_name")
        val BROWSER_HOME_DEMO = booleanPreferencesKey("browser_home_demo")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val BOOKMARKS_JSON = stringPreferencesKey("bookmarks_json")
        val BROWSER_HISTORY_JSON = stringPreferencesKey("browser_history_json")
        val CALC_HISTORY_JSON = stringPreferencesKey("calc_history_json")
    }

    val preferencesFlow: Flow<OsPreferences> = context.ratDataStore.data.map { prefs ->
        OsPreferences(
            accentPreset = AccentPreset.fromKey(prefs[Keys.ACCENT_PRESET] ?: AccentPreset.NEON_BLUE.key),
            holoEffectsEnabled = prefs[Keys.HOLO_EFFECTS] ?: true,
            use24HourClock = prefs[Keys.CLOCK_24H] ?: true,
            showClockSeconds = prefs[Keys.CLOCK_SECONDS] ?: true,
            useCelsius = prefs[Keys.USE_CELSIUS] ?: true,
            compactGrid = prefs[Keys.COMPACT_GRID] ?: false,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            focusMode = prefs[Keys.FOCUS_MODE] ?: false,
            autoRefreshWeather = prefs[Keys.AUTO_REFRESH_WEATHER] ?: true,
            weatherCityQuery = prefs[Keys.WEATHER_CITY_QUERY] ?: "",
            weatherLat = prefs[Keys.WEATHER_LAT],
            weatherLon = prefs[Keys.WEATHER_LON],
            weatherCityName = prefs[Keys.WEATHER_CITY_NAME] ?: "",
            browserHomeDemoMode = prefs[Keys.BROWSER_HOME_DEMO] ?: true,
            eqPreset = EqPreset.fromKey(prefs[Keys.EQ_PRESET] ?: EqPreset.FLAT.key),
        )
    }

    val bookmarksFlow: Flow<List<BrowserBookmark>> = context.ratDataStore.data.map { prefs ->
        val raw = prefs[Keys.BOOKMARKS_JSON]
        if (raw.isNullOrBlank()) {
            defaultBookmarks()
        } else {
            runCatching { decodeBookmarks(raw) }.getOrElse { defaultBookmarks() }
        }
    }

    val browserHistoryFlow: Flow<List<String>> = context.ratDataStore.data.map { prefs ->
        val raw = prefs[Keys.BROWSER_HISTORY_JSON] ?: return@map emptyList()
        runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    val calcHistoryFlow: Flow<List<CalcHistoryItem>> = context.ratDataStore.data.map { prefs ->
        val raw = prefs[Keys.CALC_HISTORY_JSON] ?: return@map emptyList()
        runCatching { decodeCalcHistory(raw) }.getOrDefault(emptyList())
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.ratDataStore.edit { it[Keys.ACCENT_PRESET] = preset.key }
    }

    suspend fun setHoloEffects(enabled: Boolean) {
        context.ratDataStore.edit { it[Keys.HOLO_EFFECTS] = enabled }
    }

    suspend fun setClock24Hour(use24h: Boolean) {
        context.ratDataStore.edit { it[Keys.CLOCK_24H] = use24h }
    }

    suspend fun setClockSeconds(show: Boolean) {
        context.ratDataStore.edit { it[Keys.CLOCK_SECONDS] = show }
    }

    suspend fun setUseCelsius(celsius: Boolean) {
        context.ratDataStore.edit { it[Keys.USE_CELSIUS] = celsius }
    }

    suspend fun setCompactGrid(compact: Boolean) {
        context.ratDataStore.edit { it[Keys.COMPACT_GRID] = compact }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.ratDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setFocusMode(enabled: Boolean) {
        context.ratDataStore.edit { it[Keys.FOCUS_MODE] = enabled }
    }

    suspend fun setAutoRefreshWeather(enabled: Boolean) {
        context.ratDataStore.edit { it[Keys.AUTO_REFRESH_WEATHER] = enabled }
    }

    suspend fun saveWeatherLocation(name: String, lat: Double, lon: Double) {
        context.ratDataStore.edit {
            it[Keys.WEATHER_CITY_NAME] = name
            it[Keys.WEATHER_CITY_QUERY] = name
            it[Keys.WEATHER_LAT] = lat
            it[Keys.WEATHER_LON] = lon
        }
    }

    suspend fun setBrowserHomeDemoMode(enabled: Boolean) {
        context.ratDataStore.edit { it[Keys.BROWSER_HOME_DEMO] = enabled }
    }

    suspend fun setEqPreset(preset: EqPreset) {
        context.ratDataStore.edit { it[Keys.EQ_PRESET] = preset.key }
    }

    suspend fun saveBookmarks(bookmarks: List<BrowserBookmark>) {
        val arr = JSONArray()
        bookmarks.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("title", b.title)
                    put("url", b.url)
                }
            )
        }
        context.ratDataStore.edit { it[Keys.BOOKMARKS_JSON] = arr.toString() }
    }

    suspend fun addBrowserHistory(url: String) {
        context.ratDataStore.edit { prefs ->
            val current = prefs[Keys.BROWSER_HISTORY_JSON]?.let { raw ->
                runCatching {
                    val arr = JSONArray(raw)
                    (0 until arr.length()).map { arr.getString(it) }
                }.getOrDefault(emptyList())
            }.orEmpty()
            val updated = (listOf(url) + current.filterNot { it == url }).take(30)
            prefs[Keys.BROWSER_HISTORY_JSON] = JSONArray(updated).toString()
        }
    }

    suspend fun clearBrowserHistory() {
        context.ratDataStore.edit { it.remove(Keys.BROWSER_HISTORY_JSON) }
    }

    suspend fun addCalcHistory(item: CalcHistoryItem) {
        context.ratDataStore.edit { prefs ->
            val current = prefs[Keys.CALC_HISTORY_JSON]?.let { raw ->
                runCatching { decodeCalcHistory(raw) }.getOrDefault(emptyList())
            }.orEmpty()
            val updated = (listOf(item) + current).take(40)
            val arr = JSONArray()
            updated.forEach { entry ->
                arr.put(
                    JSONObject().apply {
                        put("id", entry.id)
                        put("expression", entry.expression)
                        put("result", entry.result)
                        put("timestamp", entry.timestampLabel)
                    }
                )
            }
            prefs[Keys.CALC_HISTORY_JSON] = arr.toString()
        }
    }

    suspend fun clearCalcHistory() {
        context.ratDataStore.edit { it.remove(Keys.CALC_HISTORY_JSON) }
    }

    suspend fun resetAllPreferences() {
        context.ratDataStore.edit { it.clear() }
    }

    private fun decodeBookmarks(raw: String): List<BrowserBookmark> {
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            BrowserBookmark(
                id = obj.optString("id", UUID.randomUUID().toString()),
                title = obj.getString("title"),
                url = obj.getString("url"),
            )
        }
    }

    private fun decodeCalcHistory(raw: String): List<CalcHistoryItem> {
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            CalcHistoryItem(
                id = obj.optString("id", UUID.randomUUID().toString()),
                expression = obj.getString("expression"),
                result = obj.getString("result"),
                timestampLabel = obj.optString("timestamp", "--:--"),
            )
        }
    }

    private fun defaultBookmarks(): List<BrowserBookmark> = listOf(
        BrowserBookmark("bm_wiki", "Wikipedia", "https://pt.wikipedia.org"),
        BrowserBookmark("bm_android", "Android Developers", "https://developer.android.com"),
        BrowserBookmark("bm_meteo", "Open-Meteo", "https://open-meteo.com"),
        BrowserBookmark("bm_github", "GitHub", "https://github.com"),
    )
}
