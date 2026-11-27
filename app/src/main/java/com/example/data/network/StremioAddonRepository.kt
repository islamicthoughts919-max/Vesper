package com.example.data.network

import com.example.data.model.CatalogDescriptor
import com.example.data.model.EpisodeItem
import com.example.data.model.MediaType
import com.example.data.model.MetaDetail
import com.example.data.model.MetaPreview
import com.example.data.model.QualityPreference
import com.example.data.model.StreamSource
import com.example.data.model.StremioManifest
import com.example.data.model.SubtitleTrackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class StremioAddonRepository {

    private data class CacheEntry<T>(
        val data: T,
        val expiresAtMs: Long
    )

    private val cacheTtlMs = 30L * 60L * 1000L // 30 minutes
    private val cache = ConcurrentHashMap<String, CacheEntry<Any>>()

    @Volatile
    private var proxySpec: String = ""

    @Volatile
    private var client: OkHttpClient = NetworkClientFactory.createClient()

    fun updateProxy(newProxy: String) {
        val normalized = newProxy.trim()
        if (normalized != proxySpec) {
            proxySpec = normalized
            client = NetworkClientFactory.createClient(httpProxySpec = normalized)
        }
    }

    fun clearCache() {
        cache.clear()
    }

    private fun <T : Any> getCached(key: String): T? {
        val entry = cache[key] ?: return null
        if (System.currentTimeMillis() > entry.expiresAtMs) {
            cache.remove(key)
            return null
        }
        @Suppress("UNCHECKED_CAST")
        return entry.data as? T
    }

    private fun putCached(key: String, value: Any) {
        cache[key] = CacheEntry(value, System.currentTimeMillis() + cacheTtlMs)
    }

    fun normalizeManifestUrl(rawUrl: String): String {
        val cleaned = rawUrl.trim()
        if (cleaned.isBlank()) return ""
        val withScheme = when {
            cleaned.startsWith("stremio://", ignoreCase = true) -> "https://" + cleaned.substring(10)
            cleaned.startsWith("http://", ignoreCase = true) || cleaned.startsWith("https://", ignoreCase = true) -> cleaned
            else -> "https://$cleaned"
        }
        return if (withScheme.endsWith("/manifest.json", ignoreCase = true)) {
            withScheme
        } else {
            withScheme.trimEnd('/') + "/manifest.json"
        }
    }

    fun manifestToBaseUrl(rawUrl: String): String {
        val manifestUrl = normalizeManifestUrl(rawUrl)
        return manifestUrl.removeSuffix("/manifest.json").trimEnd('/')
    }

    suspend fun fetchManifest(rawUrl: String, forceRefresh: Boolean = false): Result<StremioManifest> =
        withContext(Dispatchers.IO) {
            runCatching {
                val manifestUrl = normalizeManifestUrl(rawUrl)
                require(manifestUrl.isNotBlank()) { "Manifest URL is empty" }

                val cacheKey = "manifest:$manifestUrl"
                if (!forceRefresh) {
                    getCached<StremioManifest>(cacheKey)?.let { return@runCatching it }
                }

                val body = executeGet(manifestUrl)
                val json = JSONObject(body)
                val manifest = parseManifest(json, manifestUrl.removeSuffix("/manifest.json"))
                putCached(cacheKey, manifest)
                manifest
            }
        }

    suspend fun fetchCatalog(
        manifestUrl: String,
        type: String,
        catalogId: String,
        genre: String? = null,
        search: String? = null,
        skip: Int? = null,
        catalogDisplayName: String = "",
        forceRefresh: Boolean = false
    ): Result<List<MetaPreview>> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = manifestToBaseUrl(manifestUrl)
            require(baseUrl.isNotBlank()) { "Metadata manifest URL is not configured" }

            val extras = mutableListOf<String>()
            if (!genre.isNullOrBlank()) extras.add("genre=${encodePathSegment(genre)}")
            if (!search.isNullOrBlank()) extras.add("search=${encodePathSegment(search)}")
            if (skip != null && skip > 0) extras.add("skip=$skip")

            val path = if (extras.isEmpty()) {
                "$baseUrl/catalog/${encodePathSegment(type)}/${encodePathSegment(catalogId)}.json"
            } else {
                "$baseUrl/catalog/${encodePathSegment(type)}/${encodePathSegment(catalogId)}/${extras.joinToString("&")}.json"
            }

            val cacheKey = "catalog:$path"
            if (!forceRefresh) {
                getCached<List<MetaPreview>>(cacheKey)?.let { return@runCatching it }
            }

            val body = executeGet(path)
            val json = JSONObject(body)
            val metas = json.optJSONArray("metas") ?: JSONArray()
            val items = buildList {
                for (i in 0 until metas.length()) {
                    val obj = metas.optJSONObject(i) ?: continue
                    parseMetaPreview(obj, fallbackType = type, catalogName = catalogDisplayName)?.let { add(it) }
                }
            }
            putCached(cacheKey, items)
            items
        }
    }

    suspend fun fetchMetaDetail(
        manifestUrl: String,
        type: MediaType,
        id: String,
        forceRefresh: Boolean = false
    ): Result<MetaDetail> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = manifestToBaseUrl(manifestUrl)
            require(baseUrl.isNotBlank()) { "Metadata manifest URL is not configured" }

            val cacheKey = "meta:$baseUrl:${type.apiValue}:$id"
            if (!forceRefresh) {
                getCached<MetaDetail>(cacheKey)?.let { return@runCatching it }
            }

            val encodedId = encodePathSegment(id)
            val candidateUrls = listOf(
                "$baseUrl/meta/${type.apiValue}/$encodedId.json",
                "$baseUrl/meta/${type.apiValue}/$id.json"
            ).distinct()

            var lastError: Throwable? = null
            for (url in candidateUrls) {
                try {
                    val body = executeGet(url)
                    val json = JSONObject(body)
                    val metaObj = json.optJSONObject("meta") ?: continue
                    val detail = parseMetaDetail(metaObj, type)
                    putCached(cacheKey, detail)
                    return@runCatching detail
                } catch (e: Throwable) {
                    lastError = e
                }
            }
            throw lastError ?: IllegalStateException("Metadata not found for $id")
        }
    }

    suspend fun fetchStreams(
        streamManifestUrls: List<String>,
        type: MediaType,
        mediaId: String,
        season: Int? = null,
        episode: Int? = null,
        qualityPref: QualityPreference = QualityPreference.AUTO
    ): List<StreamSource> = coroutineScope {
        val validUrls = streamManifestUrls.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (validUrls.isEmpty()) return@coroutineScope emptyList()

        val deferredResults = validUrls.map { manifestUrl ->
            async(Dispatchers.IO) {
                fetchStreamsFromSingleAddon(
                    manifestUrl = manifestUrl,
                    type = type,
                    mediaId = mediaId,
                    season = season,
                    episode = episode
                )
            }
        }

        val combined = deferredResults.awaitAll().flatten()
            .distinctBy { it.url }

        rankStreams(combined, qualityPref)
    }

    private suspend fun fetchStreamsFromSingleAddon(
        manifestUrl: String,
        type: MediaType,
        mediaId: String,
        season: Int?,
        episode: Int?
    ): List<StreamSource> {
        val baseUrl = manifestToBaseUrl(manifestUrl)
        if (baseUrl.isBlank()) return emptyList()

        val addonName = fetchManifest(manifestUrl).getOrNull()?.name ?: baseUrl.substringAfter("://").substringBefore("/")
        val rawResourceId = if (type == MediaType.SERIES && season != null && episode != null) {
            "$mediaId:$season:$episode"
        } else {
            mediaId
        }
        val encodedResourceId = encodePathSegment(rawResourceId)
        val encodedMediaOnly = if (type == MediaType.SERIES && season != null && episode != null) {
            "${encodePathSegment(mediaId)}:$season:$episode"
        } else {
            encodedResourceId
        }

        // Automatic fallback between URL-encoded %3A and raw : IDs
        val candidateUrls = listOf(
            "$baseUrl/stream/${type.apiValue}/$encodedResourceId.json",
            "$baseUrl/stream/${type.apiValue}/$rawResourceId.json",
            "$baseUrl/stream/${type.apiValue}/$encodedMediaOnly.json"
        ).distinct()

        for (url in candidateUrls) {
            try {
                val body = executeGet(url)
                val json = JSONObject(body)
                val streamsArr = json.optJSONArray("streams") ?: continue
                val parsed = parseStreamsArray(streamsArr, addonName)
                if (parsed.isNotEmpty()) {
                    return parsed
                }
            } catch (_: Throwable) {
                // Try next URL encoding variant
            }
        }
        return emptyList()
    }

    suspend fun fetchSubtitles(
        manifestUrls: List<String>,
        type: MediaType,
        mediaId: String,
        season: Int? = null,
        episode: Int? = null
    ): List<SubtitleTrackItem> = coroutineScope {
        val validUrls = manifestUrls.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (validUrls.isEmpty()) return@coroutineScope emptyList()

        val rawId = if (type == MediaType.SERIES && season != null && episode != null) {
            "$mediaId:$season:$episode"
        } else {
            mediaId
        }
        val encodedId = encodePathSegment(rawId)

        val allDeferred = validUrls.map { manifestUrl ->
            async(Dispatchers.IO) {
                val baseUrl = manifestToBaseUrl(manifestUrl)
                val candidates = listOf(
                    "$baseUrl/subtitles/${type.apiValue}/$encodedId.json",
                    "$baseUrl/subtitles/${type.apiValue}/$rawId.json"
                ).distinct()

                for (url in candidates) {
                    try {
                        val body = executeGet(url)
                        val json = JSONObject(body)
                        val arr = json.optJSONArray("subtitles") ?: continue
                        val list = parseSubtitlesArray(arr)
                        if (list.isNotEmpty()) return@async list
                    } catch (_: Throwable) {
                        // Try next fallback
                    }
                }
                emptyList()
            }
        }

        allDeferred.awaitAll().flatten().distinctBy { it.url }
    }

    private fun executeGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", NetworkClientFactory.DEFAULT_USER_AGENT)
            .header("Accept", "application/json, */*")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code} from ${url.substringBefore("?")}")
            }
            return bodyStr
        }
    }

    private fun parseManifest(json: JSONObject, baseUrl: String): StremioManifest {
        val types = jsonArrayToStrings(json.optJSONArray("types"))
        val resources = buildList {
            val resArr = json.optJSONArray("resources")
            if (resArr != null) {
                for (i in 0 until resArr.length()) {
                    val item = resArr.opt(i)
                    when (item) {
                        is String -> add(item)
                        is JSONObject -> item.optString("name").takeIf { it.isNotBlank() }?.let { add(it) }
                    }
                }
            }
        }
        val catalogs = buildList {
            val catArr = json.optJSONArray("catalogs")
            if (catArr != null) {
                for (i in 0 until catArr.length()) {
                    val obj = catArr.optJSONObject(i) ?: continue
                    val type = obj.optString("type").takeIf { it.isNotBlank() } ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("name").ifBlank { "$id (${type.replaceFirstChar { it.uppercase() }})" }

                    val genres = mutableListOf<String>()
                    genres.addAll(jsonArrayToStrings(obj.optJSONArray("genres")))
                    var supportsSearch = false
                    var supportsGenre = genres.isNotEmpty()
                    var isSearchRequired = false

                    val extraArr = obj.optJSONArray("extra")
                    if (extraArr != null) {
                        for (j in 0 until extraArr.length()) {
                            val ex = extraArr.optJSONObject(j) ?: continue
                            val exName = ex.optString("name")
                            if (exName.equals("search", ignoreCase = true)) {
                                supportsSearch = true
                                if (ex.optBoolean("isRequired", false)) isSearchRequired = true
                            }
                            if (exName.equals("genre", ignoreCase = true)) {
                                supportsGenre = true
                                genres.addAll(jsonArrayToStrings(ex.optJSONArray("options")))
                            }
                        }
                    }

                    val extraSupported = jsonArrayToStrings(obj.optJSONArray("extraSupported"))
                    if (extraSupported.any { it.equals("search", ignoreCase = true) }) supportsSearch = true
                    if (extraSupported.any { it.equals("genre", ignoreCase = true) }) supportsGenre = true
                    val extraRequired = jsonArrayToStrings(obj.optJSONArray("extraRequired"))
                    if (extraRequired.any { it.equals("search", ignoreCase = true) }) isSearchRequired = true

                    add(
                        CatalogDescriptor(
                            type = type,
                            id = id,
                            name = name,
                            genres = genres.distinct(),
                            supportsSearch = supportsSearch,
                            supportsGenre = supportsGenre,
                            isSearchRequired = isSearchRequired
                        )
                    )
                }
            }
        }

        return StremioManifest(
            id = json.optString("id", "addon"),
            name = json.optString("name", "Stremio Addon"),
            version = json.optString("version", "1.0.0"),
            description = json.optString("description", ""),
            baseUrl = baseUrl,
            types = types,
            resources = resources,
            catalogs = catalogs
        )
    }

    private fun parseMetaPreview(obj: JSONObject, fallbackType: String, catalogName: String): MetaPreview? {
        val id = obj.optString("id").ifBlank { obj.optString("imdb_id") }
        val name = obj.optString("name").ifBlank { obj.optString("title") }
        if (id.isBlank() || name.isBlank()) return null

        val type = MediaType.fromApi(obj.optString("type").ifBlank { fallbackType })
        val releaseInfo = obj.optString("releaseInfo").ifBlank { obj.optString("year") }
        val parsedYear = extractYear(releaseInfo) ?: obj.optInt("year", 0).takeIf { it in 1900..2100 }
        val ratingRaw = obj.opt("imdbRating")?.toString()?.takeIf { it.isNotBlank() && it != "null" && it != "N/A" }
        val genres = (jsonArrayToStrings(obj.optJSONArray("genres")) + jsonArrayToStrings(obj.optJSONArray("genre"))).distinct()

        val languages = buildList {
            val langVal = obj.opt("language")
            when (langVal) {
                is String -> langVal.split(",", "/", "|").map { it.trim() }.filter { it.isNotBlank() }.forEach { add(it) }
                is JSONArray -> addAll(jsonArrayToStrings(langVal))
            }
            addAll(jsonArrayToStrings(obj.optJSONArray("languages")))
        }.distinct()

        return MetaPreview(
            id = id,
            type = type,
            name = name,
            poster = cleanImageUrl(obj.optString("poster")),
            background = cleanImageUrl(obj.optString("background").ifBlank { obj.optString("backdrop") }),
            logo = cleanImageUrl(obj.optString("logo")),
            description = obj.optString("description").ifBlank { obj.optString("overview") },
            releaseInfo = releaseInfo,
            year = parsedYear,
            imdbRating = ratingRaw,
            runtime = obj.optString("runtime").takeIf { it.isNotBlank() && it != "null" },
            genres = genres,
            languages = languages,
            cast = jsonArrayToStrings(obj.optJSONArray("cast")),
            director = jsonArrayToStrings(obj.optJSONArray("director")),
            catalogName = catalogName
        )
    }

    private fun parseMetaDetail(obj: JSONObject, fallbackType: MediaType): MetaDetail {
        val preview = parseMetaPreview(obj, fallbackType.apiValue, "") ?: MetaPreview(
            id = obj.optString("id"),
            type = fallbackType,
            name = obj.optString("name", "Untitled")
        )
        val videos = buildList {
            val arr = obj.optJSONArray("videos")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val v = arr.optJSONObject(i) ?: continue
                    val season = v.optInt("season", 1)
                    val epNum = v.optInt("episode", v.optInt("number", i + 1))
                    if (season < 0) continue
                    add(
                        EpisodeItem(
                            id = v.optString("id").ifBlank { "${preview.id}:$season:$epNum" },
                            title = v.optString("name").ifBlank { v.optString("title", "Episode $epNum") },
                            season = season,
                            episode = epNum,
                            thumbnail = cleanImageUrl(v.optString("thumbnail")),
                            overview = v.optString("overview").ifBlank { v.optString("description") },
                            released = v.optString("released").takeIf { it.isNotBlank() && it != "null" }?.take(10),
                            runtime = v.optString("runtime").takeIf { it.isNotBlank() && it != "null" }
                        )
                    )
                }
            }
        }.sortedWith(compareBy<EpisodeItem> { it.season }.thenBy { it.episode })

        return MetaDetail(
            preview = preview,
            videos = videos,
            country = obj.optString("country").takeIf { it.isNotBlank() && it != "null" },
            awards = obj.optString("awards").takeIf { it.isNotBlank() && it != "null" }
        )
    }

    internal fun parseStreamsArray(streamsArr: JSONArray, addonName: String): List<StreamSource> {
        return buildList {
            for (i in 0 until streamsArr.length()) {
                val obj = streamsArr.optJSONObject(i) ?: continue

                // Ignore non-playable items that only have externalUrl or no direct URL
                val rawUrl = obj.optString("url").trim()
                if (rawUrl.isBlank()) continue
                if (!rawUrl.startsWith("http://", ignoreCase = true) && !rawUrl.startsWith("https://", ignoreCase = true)) {
                    continue
                }

                // Extract Kodi pipe headers if present (e.g. https://.../master.m3u8|User-Agent=...&Referer=...)
                val (cleanUrl, pipeHeaders) = splitKodiPipeUrl(rawUrl)

                // Collect headers from all standard Stremio locations
                val mergedHeaders = linkedMapOf<String, String>()
                val behaviorHints = obj.optJSONObject("behaviorHints")
                val proxyHeaders = behaviorHints?.optJSONObject("proxyHeaders")?.optJSONObject("request")
                putHeadersFromJson(mergedHeaders, proxyHeaders)
                putHeadersFromJson(mergedHeaders, behaviorHints?.optJSONObject("headers"))
                putHeadersFromJson(mergedHeaders, obj.optJSONObject("headers"))
                pipeHeaders.forEach { (k, v) -> mergedHeaders[k] = v }

                val sanitizedHeaders = stripHopByHopHeaders(mergedHeaders)

                val name = obj.optString("name").trim().ifBlank { addonName }
                val title = obj.optString("title").trim()
                val description = obj.optString("description").trim()
                val combinedMeta = "$name $title $description $cleanUrl"

                val isHls = cleanUrl.contains(".m3u8", ignoreCase = true) ||
                    combinedMeta.contains("hls", ignoreCase = true)
                val isDash = cleanUrl.contains(".mpd", ignoreCase = true) ||
                    combinedMeta.contains("dash", ignoreCase = true)
                val isHttps = cleanUrl.startsWith("https://", ignoreCase = true)

                val badges = extractQualityBadges(combinedMeta, isHls, isDash)
                val resolutionRank = extractResolutionRank(combinedMeta)
                val fileSize = extractFileSize(combinedMeta)
                val inlineSubs = parseSubtitlesArray(obj.optJSONArray("subtitles"))

                val reliabilityScore = computeReliabilityScore(
                    isHttps = isHttps,
                    isHls = isHls,
                    isDash = isDash,
                    hasHeaders = sanitizedHeaders.isNotEmpty(),
                    combinedMeta = combinedMeta,
                    resolutionRank = resolutionRank
                )

                add(
                    StreamSource(
                        id = "${addonName}_${i}_${cleanUrl.hashCode()}",
                        url = cleanUrl,
                        name = name,
                        title = title.ifBlank { description.lineSequence().firstOrNull().orEmpty().ifBlank { name } },
                        description = description.ifBlank { title },
                        addonName = addonName,
                        headers = sanitizedHeaders,
                        qualityBadges = badges,
                        resolutionRank = resolutionRank,
                        isHls = isHls,
                        isDash = isDash,
                        isHttps = isHttps,
                        reliabilityScore = reliabilityScore,
                        fileSizeText = fileSize,
                        inlineSubtitles = inlineSubs
                    )
                )
            }
        }
    }

    private fun parseSubtitlesArray(arr: JSONArray?): List<SubtitleTrackItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("url").trim()
                if (url.isBlank()) continue
                val lang = obj.optString("lang").ifBlank { obj.optString("language", "Unknown") }
                val id = obj.optString("id").ifBlank { "sub_${i}_${url.hashCode()}" }
                val label = formatLanguageLabel(lang)
                add(
                    SubtitleTrackItem(
                        id = id,
                        url = url,
                        lang = lang,
                        label = label,
                        isEmbedded = false
                    )
                )
            }
        }
    }

    internal fun splitKodiPipeUrl(rawUrl: String): Pair<String, Map<String, String>> {
        val pipeIndex = rawUrl.indexOf('|')
        if (pipeIndex < 0) return rawUrl to emptyMap()
        val baseUrl = rawUrl.substring(0, pipeIndex).trim()
        val headerPart = rawUrl.substring(pipeIndex + 1).trim()
        val headers = linkedMapOf<String, String>()
        headerPart.split("&").forEach { pair ->
            val eqIdx = pair.indexOf('=')
            if (eqIdx > 0) {
                val key = decodeUrlComponent(pair.substring(0, eqIdx)).trim()
                val value = decodeUrlComponent(pair.substring(eqIdx + 1)).trim()
                if (key.isNotBlank() && value.isNotBlank()) {
                    headers[key] = value
                }
            }
        }
        return baseUrl to headers
    }

    private fun putHeadersFromJson(target: MutableMap<String, String>, json: JSONObject?) {
        if (json == null) return
        val keys = json.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = json.optString(k).trim()
            if (k.isNotBlank() && v.isNotBlank()) {
                target[k] = v
            }
        }
    }

    internal fun stripHopByHopHeaders(headers: Map<String, String>): Map<String, String> {
        val forbidden = setOf(
            "host",
            "content-length",
            "connection",
            "keep-alive",
            "proxy-authenticate",
            "proxy-authorization",
            "te",
            "trailers",
            "transfer-encoding",
            "upgrade",
            "accept-encoding"
        )
        return headers.filterKeys { key -> key.trim().lowercase(Locale.US) !in forbidden }
    }

    private fun extractQualityBadges(text: String, isHls: Boolean, isDash: Boolean): List<String> {
        val upper = text.uppercase(Locale.US)
        val badges = mutableListOf<String>()
        when {
            upper.contains("2160P") || upper.contains("4K") || upper.contains("UHD") -> badges.add("4K")
            upper.contains("1080P") || upper.contains("FHD") -> badges.add("1080p")
            upper.contains("720P") -> badges.add("720p")
            upper.contains("480P") -> badges.add("480p")
            upper.contains("AUTO") -> badges.add("Auto")
        }
        if (upper.contains("DOLBY VISION") || upper.contains("DOVI") || Regex("\\bDV\\b").containsMatchIn(upper)) {
            badges.add("DV")
        } else if (upper.contains("HDR10+") || upper.contains("HDR10") || upper.contains("HDR")) {
            badges.add("HDR")
        }
        when {
            upper.contains("HEVC") || upper.contains("H265") || upper.contains("H.265") || upper.contains("X265") -> badges.add("HEVC")
            upper.contains("AV1") -> badges.add("AV1")
            upper.contains("H264") || upper.contains("H.264") || upper.contains("X264") || upper.contains("AVC") -> badges.add("AVC")
        }
        when {
            isHls -> badges.add("HLS")
            isDash -> badges.add("DASH")
            else -> badges.add("Direct")
        }
        extractFileSize(text)?.let { badges.add(it) }
        return badges.distinct().take(5)
    }

    private fun extractResolutionRank(text: String): Int {
        val upper = text.uppercase(Locale.US)
        return when {
            upper.contains("2160P") || upper.contains("4K") || upper.contains("UHD") -> 2160
            upper.contains("1080P") || upper.contains("FHD") -> 1080
            upper.contains("720P") -> 720
            upper.contains("480P") -> 480
            upper.contains("AUTO") -> 1081 // Adaptive Auto HLS prioritized alongside 1080p
            else -> 900
        }
    }

    private fun extractFileSize(text: String): String? {
        val match = Regex("""(\d+(?:\.\d+)?)\s*(GB|MB|GiB|MiB)""", RegexOption.IGNORE_CASE).find(text)
        return match?.let { "${it.groupValues[1]} ${it.groupValues[2].uppercase(Locale.US)}" }
    }

    private fun computeReliabilityScore(
        isHttps: Boolean,
        isHls: Boolean,
        isDash: Boolean,
        hasHeaders: Boolean,
        combinedMeta: String,
        resolutionRank: Int
    ): Int {
        var score = 0
        if (isHttps) score += 45
        if (isHls) score += 35
        if (isDash) score += 20
        if (combinedMeta.contains("auto", ignoreCase = true) && isHls) score += 25
        if (combinedMeta.contains("fast", ignoreCase = true) || combinedMeta.contains("cdn", ignoreCase = true)) score += 10
        if (hasHeaders) score += 5
        if (resolutionRank >= 1080) score += 10
        if (combinedMeta.contains("cam", ignoreCase = true) || combinedMeta.contains("ts ", ignoreCase = true)) score -= 40
        return score
    }

    private fun rankStreams(streams: List<StreamSource>, pref: QualityPreference): List<StreamSource> {
        return streams.sortedByDescending { stream ->
            var score = stream.reliabilityScore
            score += when (pref) {
                QualityPreference.AUTO -> {
                    (if (stream.isHls && stream.isHttps) 40 else 0) +
                        (if (stream.resolutionRank == 1081) 30 else 0) +
                        (if (stream.resolutionRank == 1080) 20 else 0)
                }
                QualityPreference.UHD_4K -> if (stream.resolutionRank >= 2160) 70 else stream.resolutionRank / 40
                QualityPreference.FHD_1080P -> if (stream.resolutionRank in 1080..1081) 70 else 0
                QualityPreference.HD_720P -> if (stream.resolutionRank == 720) 70 else 0
            }
            score
        }
    }

    private fun jsonArrayToStrings(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                arr.optString(i).trim().takeIf { it.isNotBlank() && it != "null" }?.let { add(it) }
            }
        }
    }

    private fun extractYear(text: String?): Int? {
        if (text.isNullOrBlank()) return null
        val match = Regex("""(19\d{2}|20\d{2})""").find(text)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    private fun cleanImageUrl(raw: String?): String? {
        val t = raw?.trim().orEmpty()
        return t.takeIf { it.isNotBlank() && it != "null" && (it.startsWith("http://") || it.startsWith("https://")) }
    }

    private fun encodePathSegment(segment: String): String =
        URLEncoder.encode(segment, "UTF-8").replace("+", "%20")

    private fun decodeUrlComponent(value: String): String =
        runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)

    private fun formatLanguageLabel(code: String): String {
        val clean = code.trim()
        return when (clean.lowercase(Locale.US)) {
            "en", "eng" -> "English"
            "hi", "hin" -> "Hindi"
            "ta", "tam" -> "Tamil"
            "te", "tel" -> "Telugu"
            "ml", "mal" -> "Malayalam"
            "kn", "kan" -> "Kannada"
            "ko", "kor" -> "Korean"
            "ja", "jpn" -> "Japanese"
            "es", "spa" -> "Spanish"
            "fr", "fre", "fra" -> "French"
            "de", "ger", "deu" -> "German"
            "it", "ita" -> "Italian"
            "pt", "por" -> "Portuguese"
            "ar", "ara" -> "Arabic"
            else -> clean.replaceFirstChar { it.uppercase(Locale.US) }
        }
    }
}
