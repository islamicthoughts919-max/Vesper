package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.AspectRatioPreset
import com.example.data.model.DecoderPreference
import com.example.data.model.GlassFrostIntensity
import com.example.data.model.HomeLayoutPreset
import com.example.data.model.MediaType
import com.example.data.model.MyListItem
import com.example.data.model.PlayerOverlayStyle
import com.example.data.model.PosterCardStyle
import com.example.data.model.QualityPreference
import com.example.data.model.SubtitleStylePreset
import com.example.data.model.WatchHistoryItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.vesperDataStore: DataStore<Preferences> by preferencesDataStore(name = "vesper_cinema_prefs")

class AppPreferencesRepository(private val context: Context) {

    private object Keys {
        val METADATA_MANIFEST_URL = stringPreferencesKey("metadata_manifest_url")
        val STREAM_MANIFEST_URL = stringPreferencesKey("stream_manifest_url")
        val EXTRA_STREAM_URLS_JSON = stringPreferencesKey("extra_stream_urls_json")
        val HTTP_PROXY = stringPreferencesKey("http_proxy")
        val INCOGNITO_MODE = booleanPreferencesKey("incognito_mode")

        val HOME_LAYOUT = stringPreferencesKey("home_layout")
        val POSTER_STYLE = stringPreferencesKey("poster_style")
        val FROST_INTENSITY = stringPreferencesKey("frost_intensity")
        val PLAYER_OVERLAY_STYLE = stringPreferencesKey("player_overlay_style")

        val DEFAULT_QUALITY = stringPreferencesKey("default_quality")
        val DEFAULT_ASPECT_RATIO = stringPreferencesKey("default_aspect_ratio")
        val AUTO_HIDE_SECONDS = intPreferencesKey("auto_hide_seconds")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val DECODER_PREF = stringPreferencesKey("decoder_pref")

        val SUB_FONT_SCALE = floatPreferencesKey("sub_font_scale")
        val SUB_BG_OPACITY = floatPreferencesKey("sub_bg_opacity")
        val SUB_PRESET = stringPreferencesKey("sub_preset")

        val WATCH_HISTORY_JSON = stringPreferencesKey("watch_history_json")
        val MY_LIST_JSON = stringPreferencesKey("my_list_json")
    }

    val settingsFlow: Flow<AppSettings> = context.vesperDataStore.data.map { prefs ->
        AppSettings(
            metadataManifestUrl = prefs[Keys.METADATA_MANIFEST_URL].orEmpty(),
            streamManifestUrl = prefs[Keys.STREAM_MANIFEST_URL].orEmpty(),
            extraStreamManifestUrls = decodeStringList(prefs[Keys.EXTRA_STREAM_URLS_JSON]),
            httpProxy = prefs[Keys.HTTP_PROXY].orEmpty(),
            incognitoMode = prefs[Keys.INCOGNITO_MODE] ?: false,
            homeLayout = HomeLayoutPreset.fromId(prefs[Keys.HOME_LAYOUT]),
            posterStyle = PosterCardStyle.fromId(prefs[Keys.POSTER_STYLE]),
            frostIntensity = GlassFrostIntensity.fromId(prefs[Keys.FROST_INTENSITY]),
            playerOverlayStyle = PlayerOverlayStyle.fromId(prefs[Keys.PLAYER_OVERLAY_STYLE]),
            defaultQuality = QualityPreference.fromId(prefs[Keys.DEFAULT_QUALITY]),
            defaultAspectRatio = AspectRatioPreset.fromId(prefs[Keys.DEFAULT_ASPECT_RATIO]),
            autoHideSeconds = (prefs[Keys.AUTO_HIDE_SECONDS] ?: 5).coerceIn(3, 12),
            autoPlayNextEpisode = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            decoderPreference = DecoderPreference.fromId(prefs[Keys.DECODER_PREF]),
            subtitleFontScale = (prefs[Keys.SUB_FONT_SCALE] ?: 1.0f).coerceIn(0.75f, 1.75f),
            subtitleBgOpacity = (prefs[Keys.SUB_BG_OPACITY] ?: 0.65f).coerceIn(0f, 1f),
            subtitlePreset = SubtitleStylePreset.fromId(prefs[Keys.SUB_PRESET])
        )
    }

    val watchHistoryFlow: Flow<List<WatchHistoryItem>> = context.vesperDataStore.data.map { prefs ->
        decodeWatchHistory(prefs[Keys.WATCH_HISTORY_JSON]).sortedByDescending { it.updatedAt }
    }

    val myListFlow: Flow<List<MyListItem>> = context.vesperDataStore.data.map { prefs ->
        decodeMyList(prefs[Keys.MY_LIST_JSON]).sortedByDescending { it.addedAt }
    }

    suspend fun saveManifestUrls(
        metadataUrl: String,
        streamUrl: String,
        extraStreamUrls: List<String>
    ) {
        context.vesperDataStore.edit { prefs ->
            prefs[Keys.METADATA_MANIFEST_URL] = metadataUrl.trim()
            prefs[Keys.STREAM_MANIFEST_URL] = streamUrl.trim()
            prefs[Keys.EXTRA_STREAM_URLS_JSON] = encodeStringList(
                extraStreamUrls.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            )
        }
    }

    suspend fun saveHttpProxy(proxy: String) {
        context.vesperDataStore.edit { prefs ->
            prefs[Keys.HTTP_PROXY] = proxy.trim()
        }
    }

    suspend fun setIncognitoMode(enabled: Boolean) {
        context.vesperDataStore.edit { prefs ->
            prefs[Keys.INCOGNITO_MODE] = enabled
        }
    }

    suspend fun updateAppearance(
        homeLayout: HomeLayoutPreset? = null,
        posterStyle: PosterCardStyle? = null,
        frostIntensity: GlassFrostIntensity? = null,
        playerOverlayStyle: PlayerOverlayStyle? = null
    ) {
        context.vesperDataStore.edit { prefs ->
            homeLayout?.let { prefs[Keys.HOME_LAYOUT] = it.id }
            posterStyle?.let { prefs[Keys.POSTER_STYLE] = it.id }
            frostIntensity?.let { prefs[Keys.FROST_INTENSITY] = it.id }
            playerOverlayStyle?.let { prefs[Keys.PLAYER_OVERLAY_STYLE] = it.id }
        }
    }

    suspend fun updatePlayerSettings(
        defaultQuality: QualityPreference? = null,
        defaultAspectRatio: AspectRatioPreset? = null,
        autoHideSeconds: Int? = null,
        autoPlayNextEpisode: Boolean? = null,
        decoderPreference: DecoderPreference? = null,
        subtitleFontScale: Float? = null,
        subtitleBgOpacity: Float? = null,
        subtitlePreset: SubtitleStylePreset? = null
    ) {
        context.vesperDataStore.edit { prefs ->
            defaultQuality?.let { prefs[Keys.DEFAULT_QUALITY] = it.id }
            defaultAspectRatio?.let { prefs[Keys.DEFAULT_ASPECT_RATIO] = it.id }
            autoHideSeconds?.let { prefs[Keys.AUTO_HIDE_SECONDS] = it.coerceIn(3, 12) }
            autoPlayNextEpisode?.let { prefs[Keys.AUTO_PLAY_NEXT] = it }
            decoderPreference?.let { prefs[Keys.DECODER_PREF] = it.id }
            subtitleFontScale?.let { prefs[Keys.SUB_FONT_SCALE] = it.coerceIn(0.75f, 1.75f) }
            subtitleBgOpacity?.let { prefs[Keys.SUB_BG_OPACITY] = it.coerceIn(0f, 1f) }
            subtitlePreset?.let { prefs[Keys.SUB_PRESET] = it.id }
        }
    }

    suspend fun saveWatchProgress(item: WatchHistoryItem) {
        val currentSettings = settingsFlow.first()
        if (currentSettings.incognitoMode) return
        if (item.positionMs < 3_000L && item.durationMs <= 0L) return

        context.vesperDataStore.edit { prefs ->
            val current = decodeWatchHistory(prefs[Keys.WATCH_HISTORY_JSON]).toMutableList()
            // Replace existing entry for same mediaId + season + episode (and also update show-level latest)
            current.removeAll { existing ->
                if (item.type == MediaType.SERIES) {
                    existing.id == item.id && existing.season == item.season && existing.episode == item.episode
                } else {
                    existing.id == item.id
                }
            }
            // Keep max 60 entries
            current.add(0, item.copy(updatedAt = System.currentTimeMillis()))
            val trimmed = current.sortedByDescending { it.updatedAt }.take(60)
            prefs[Keys.WATCH_HISTORY_JSON] = encodeWatchHistory(trimmed)
        }
    }

    suspend fun removeWatchHistoryItem(historyKey: String) {
        context.vesperDataStore.edit { prefs ->
            val current = decodeWatchHistory(prefs[Keys.WATCH_HISTORY_JSON])
                .filterNot { it.historyKey == historyKey }
            prefs[Keys.WATCH_HISTORY_JSON] = encodeWatchHistory(current)
        }
    }

    suspend fun clearAllWatchHistory() {
        context.vesperDataStore.edit { prefs ->
            prefs[Keys.WATCH_HISTORY_JSON] = "[]"
        }
    }

    suspend fun toggleMyList(item: MyListItem): Boolean {
        var added = false
        context.vesperDataStore.edit { prefs ->
            val current = decodeMyList(prefs[Keys.MY_LIST_JSON]).toMutableList()
            val exists = current.any { it.id == item.id && it.type == item.type }
            if (exists) {
                current.removeAll { it.id == item.id && it.type == item.type }
                added = false
            } else {
                current.add(0, item.copy(addedAt = System.currentTimeMillis()))
                added = true
            }
            prefs[Keys.MY_LIST_JSON] = encodeMyList(current.take(200))
        }
        return added
    }

    private fun encodeStringList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun decodeStringList(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    private fun encodeWatchHistory(items: List<WatchHistoryItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("type", item.type.apiValue)
                    put("title", item.title)
                    put("poster", item.poster ?: JSONObject.NULL)
                    put("background", item.background ?: JSONObject.NULL)
                    put("positionMs", item.positionMs)
                    put("durationMs", item.durationMs)
                    put("season", item.season ?: JSONObject.NULL)
                    put("episode", item.episode ?: JSONObject.NULL)
                    put("episodeTitle", item.episodeTitle ?: JSONObject.NULL)
                    put("updatedAt", item.updatedAt)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeWatchHistory(json: String?): List<WatchHistoryItem> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    if (id.isBlank()) continue
                    add(
                        WatchHistoryItem(
                            id = id,
                            type = MediaType.fromApi(obj.optString("type")),
                            title = obj.optString("title"),
                            poster = obj.optString("poster").takeIf { it.isNotBlank() && it != "null" },
                            background = obj.optString("background").takeIf { it.isNotBlank() && it != "null" },
                            positionMs = obj.optLong("positionMs", 0L),
                            durationMs = obj.optLong("durationMs", 0L),
                            season = if (obj.isNull("season")) null else obj.optInt("season"),
                            episode = if (obj.isNull("episode")) null else obj.optInt("episode"),
                            episodeTitle = obj.optString("episodeTitle").takeIf { it.isNotBlank() && it != "null" },
                            updatedAt = obj.optLong("updatedAt", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeMyList(items: List<MyListItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("type", item.type.apiValue)
                    put("title", item.title)
                    put("poster", item.poster ?: JSONObject.NULL)
                    put("background", item.background ?: JSONObject.NULL)
                    put("year", item.year ?: JSONObject.NULL)
                    put("imdbRating", item.imdbRating ?: JSONObject.NULL)
                    put("addedAt", item.addedAt)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeMyList(json: String?): List<MyListItem> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    if (id.isBlank()) continue
                    add(
                        MyListItem(
                            id = id,
                            type = MediaType.fromApi(obj.optString("type")),
                            title = obj.optString("title"),
                            poster = obj.optString("poster").takeIf { it.isNotBlank() && it != "null" },
                            background = obj.optString("background").takeIf { it.isNotBlank() && it != "null" },
                            year = if (obj.isNull("year")) null else obj.optInt("year"),
                            imdbRating = obj.optString("imdbRating").takeIf { it.isNotBlank() && it != "null" },
                            addedAt = obj.optLong("addedAt", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
