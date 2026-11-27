package com.example.data.model

enum class MediaType(val apiValue: String, val label: String) {
    MOVIE("movie", "Movies"),
    SERIES("series", "Series");

    companion object {
        fun fromApi(value: String?): MediaType =
            if (value.equals("series", ignoreCase = true) || value.equals("tv", ignoreCase = true)) {
                SERIES
            } else {
                MOVIE
            }
    }
}

enum class HomeLayoutPreset(val id: String, val label: String, val subtitle: String) {
    NETFLIX_HERO("netflix_hero", "Netflix Hero", "Full-bleed spotlight + horizontal rails"),
    NUVIO_GLASS_GRID("nuvio_glass_grid", "Nuvio Glass Grid", "Frosted glass poster grid + floating filters"),
    STREMIO_CLASSIC("stremio_classic", "Stremio Classic", "Compact side rail + dense catalog rows");

    companion object {
        fun fromId(id: String?): HomeLayoutPreset = entries.firstOrNull { it.id == id } ?: NETFLIX_HERO
    }
}

enum class PosterCardStyle(val id: String, val label: String) {
    PORTRAIT_2_3("portrait", "Portrait (2:3)"),
    BACKDROP_16_9("backdrop", "Backdrop (16:9)"),
    COMPACT("compact", "Compact");

    companion object {
        fun fromId(id: String?): PosterCardStyle = entries.firstOrNull { it.id == id } ?: PORTRAIT_2_3
    }
}

enum class GlassFrostIntensity(val id: String, val label: String, val fillAlpha: Float, val borderAlpha: Float) {
    SUBTLE("subtle", "Subtle", 0.44f, 0.14f),
    MEDIUM("medium", "Medium", 0.66f, 0.20f),
    DEEP("deep", "Deep", 0.84f, 0.28f);

    companion object {
        fun fromId(id: String?): GlassFrostIntensity = entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

enum class PlayerOverlayStyle(val id: String, val label: String, val subtitle: String) {
    NUVIO_FLOATING_GLASS("nuvio_floating", "Nuvio Floating Glass", "Floating rounded frosted glass dock"),
    NETFLIX_MINIMAL("netflix_minimal", "Netflix Minimal", "Edge-to-edge sleek cinema bar");

    companion object {
        fun fromId(id: String?): PlayerOverlayStyle = entries.firstOrNull { it.id == id } ?: NUVIO_FLOATING_GLASS
    }
}

enum class QualityPreference(val id: String, val label: String) {
    AUTO("auto", "Auto"),
    UHD_4K("4k", "4K"),
    FHD_1080P("1080p", "1080p"),
    HD_720P("720p", "720p");

    companion object {
        fun fromId(id: String?): QualityPreference = entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class AspectRatioPreset(val id: String, val label: String) {
    FIT("fit", "Fit"),
    ZOOM("zoom", "Zoom"),
    STRETCH("stretch", "Stretch"),
    RATIO_4_3("4_3", "4:3");

    fun next(): AspectRatioPreset = when (this) {
        FIT -> ZOOM
        ZOOM -> STRETCH
        STRETCH -> RATIO_4_3
        RATIO_4_3 -> FIT
    }

    companion object {
        fun fromId(id: String?): AspectRatioPreset = entries.firstOrNull { it.id == id } ?: FIT
    }
}

enum class DecoderPreference(val id: String, val label: String) {
    AUTO("auto", "Auto"),
    HARDWARE("hardware", "Hardware"),
    SOFTWARE("software", "Software");

    companion object {
        fun fromId(id: String?): DecoderPreference = entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class SubtitleStylePreset(
    val id: String,
    val label: String,
    val foregroundArgb: Int,
    val edgeColorArgb: Int
) {
    CLASSIC_GLASS("classic_glass", "Classic Glass", 0xFFFFFFFF.toInt(), 0xCC000000.toInt()),
    CINEMA_YELLOW("cinema_yellow", "Cinema Gold", 0xFFFDE047.toInt(), 0xE6000000.toInt()),
    MINIMAL_OUTLINE("minimal_outline", "Minimal Outline", 0xFFF8FAFC.toInt(), 0xFF000000.toInt()),
    HIGH_CONTRAST("high_contrast", "High Contrast", 0xFFFFFFFF.toInt(), 0xFF000000.toInt());

    companion object {
        fun fromId(id: String?): SubtitleStylePreset = entries.firstOrNull { it.id == id } ?: CLASSIC_GLASS
    }
}

data class AppSettings(
    val metadataManifestUrl: String = "",
    val streamManifestUrl: String = "",
    val extraStreamManifestUrls: List<String> = emptyList(),
    val httpProxy: String = "",
    val incognitoMode: Boolean = false,
    val homeLayout: HomeLayoutPreset = HomeLayoutPreset.NETFLIX_HERO,
    val posterStyle: PosterCardStyle = PosterCardStyle.PORTRAIT_2_3,
    val frostIntensity: GlassFrostIntensity = GlassFrostIntensity.MEDIUM,
    val playerOverlayStyle: PlayerOverlayStyle = PlayerOverlayStyle.NUVIO_FLOATING_GLASS,
    val defaultQuality: QualityPreference = QualityPreference.AUTO,
    val defaultAspectRatio: AspectRatioPreset = AspectRatioPreset.FIT,
    val autoHideSeconds: Int = 5,
    val autoPlayNextEpisode: Boolean = true,
    val decoderPreference: DecoderPreference = DecoderPreference.AUTO,
    val subtitleFontScale: Float = 1.0f,
    val subtitleBgOpacity: Float = 0.65f,
    val subtitlePreset: SubtitleStylePreset = SubtitleStylePreset.CLASSIC_GLASS
) {
    val hasConfiguredAddons: Boolean
        get() = metadataManifestUrl.isNotBlank() || streamManifestUrl.isNotBlank()

    val allStreamManifestUrls: List<String>
        get() = (listOf(streamManifestUrl) + extraStreamManifestUrls)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
}

data class CatalogDescriptor(
    val type: String,
    val id: String,
    val name: String,
    val genres: List<String> = emptyList(),
    val supportsSearch: Boolean = false,
    val supportsGenre: Boolean = false,
    val isSearchRequired: Boolean = false
)

data class StremioManifest(
    val id: String,
    val name: String,
    val version: String,
    val description: String,
    val baseUrl: String,
    val types: List<String>,
    val resources: List<String>,
    val catalogs: List<CatalogDescriptor>
)

data class MetaPreview(
    val id: String,
    val type: MediaType,
    val name: String,
    val poster: String? = null,
    val background: String? = null,
    val logo: String? = null,
    val description: String = "",
    val releaseInfo: String = "",
    val year: Int? = null,
    val imdbRating: String? = null,
    val runtime: String? = null,
    val genres: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
    val cast: List<String> = emptyList(),
    val director: List<String> = emptyList(),
    val catalogName: String = ""
) {
    val numericRating: Double
        get() = imdbRating?.toDoubleOrNull() ?: 0.0
}

data class EpisodeItem(
    val id: String,
    val title: String,
    val season: Int,
    val episode: Int,
    val thumbnail: String? = null,
    val overview: String = "",
    val released: String? = null,
    val runtime: String? = null
)

data class MetaDetail(
    val preview: MetaPreview,
    val videos: List<EpisodeItem> = emptyList(),
    val country: String? = null,
    val awards: String? = null
)

data class SubtitleTrackItem(
    val id: String,
    val url: String,
    val lang: String,
    val label: String,
    val isEmbedded: Boolean = false
)

data class StreamSource(
    val id: String,
    val url: String,
    val name: String,
    val title: String,
    val description: String,
    val addonName: String,
    val headers: Map<String, String> = emptyMap(),
    val qualityBadges: List<String> = emptyList(),
    val resolutionRank: Int = 0,
    val isHls: Boolean = false,
    val isDash: Boolean = false,
    val isHttps: Boolean = true,
    val reliabilityScore: Int = 0,
    val fileSizeText: String? = null,
    val inlineSubtitles: List<SubtitleTrackItem> = emptyList()
)

data class CatalogRow(
    val id: String,
    val title: String,
    val type: MediaType,
    val items: List<MetaPreview>
)

data class WatchHistoryItem(
    val id: String,
    val type: MediaType,
    val title: String,
    val poster: String?,
    val background: String?,
    val positionMs: Long,
    val durationMs: Long,
    val season: Int? = null,
    val episode: Int? = null,
    val episodeTitle: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val historyKey: String
        get() = if (type == MediaType.SERIES && season != null && episode != null) {
            "$id:$season:$episode"
        } else {
            id
        }
}

data class MyListItem(
    val id: String,
    val type: MediaType,
    val title: String,
    val poster: String?,
    val background: String?,
    val year: Int? = null,
    val imdbRating: String? = null,
    val addedAt: Long = System.currentTimeMillis()
)

data class PlaybackRequest(
    val mediaId: String,
    val mediaType: MediaType,
    val title: String,
    val subtitle: String? = null,
    val poster: String? = null,
    val background: String? = null,
    val season: Int? = null,
    val episode: Int? = null,
    val episodes: List<EpisodeItem> = emptyList(),
    val streams: List<StreamSource> = emptyList(),
    val initialStreamIndex: Int = 0,
    val externalSubtitles: List<SubtitleTrackItem> = emptyList(),
    val resumePositionMs: Long = 0L
)

enum class DiscoverSort(val label: String) {
    POPULAR("Popular"),
    RATING("Rating"),
    NEWEST("Newest"),
    A_TO_Z("A–Z")
}

enum class DiscoverTypeFilter(val label: String) {
    ALL("All"),
    MOVIES("Movies"),
    SERIES("Series")
}

data class AddonTestResult(
    val isTesting: Boolean = false,
    val success: Boolean? = null,
    val message: String = ""
)
