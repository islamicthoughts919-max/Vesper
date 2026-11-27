package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.EpisodeItem
import com.example.data.model.MediaType
import com.example.data.model.MetaPreview
import com.example.data.model.WatchHistoryItem
import com.example.ui.components.FrostedGlassPanel
import com.example.ui.components.GlassActionButton
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassRowSectionHeader
import com.example.ui.components.QualityBadge
import com.example.ui.components.StreamPickerDialog
import com.example.ui.components.tvGlassFocusable
import com.example.ui.theme.GlassBorderDark
import com.example.ui.theme.IndigoBright
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianCardBase
import com.example.ui.theme.RatingGold
import com.example.ui.theme.TabularMonoSmall
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPure
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.DetailUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    detailState: DetailUiState,
    isInMyList: Boolean,
    watchHistory: List<WatchHistoryItem>,
    onBack: () -> Unit,
    onQuickPlay: (MetaPreview, EpisodeItem?) -> Unit,
    onOpenStreamPicker: (EpisodeItem?) -> Unit,
    onDismissStreamPicker: () -> Unit,
    onSelectStream: (Int) -> Unit,
    onToggleMyList: (MetaPreview) -> Unit,
    onSelectSeason: (Int) -> Unit
) {
    BackHandler { onBack() }

    val preview = detailState.preview ?: return
    val detail = detailState.detail
    val episodes = detail?.videos.orEmpty()
    val seasons = remember(episodes) {
        episodes.map { it.season }.filter { it > 0 }.distinct().sorted()
    }
    val seasonEpisodes = remember(episodes, detailState.selectedSeason) {
        episodes.filter { it.season == detailState.selectedSeason }
    }

    val historyByEp = remember(watchHistory, preview.id) {
        watchHistory
            .filter { it.id == preview.id }
            .associateBy { "${it.season ?: 0}:${it.episode ?: 0}" }
    }

    val resumeEpisode = remember(preview, episodes, watchHistory) {
        if (preview.type != MediaType.SERIES) null
        else {
            val last = watchHistory.firstOrNull { it.id == preview.id && it.type == MediaType.SERIES }
            if (last?.season != null && last.episode != null) {
                episodes.firstOrNull { it.season == last.season && it.episode == last.episode }
            } else {
                episodes.firstOrNull { it.season > 0 } ?: episodes.firstOrNull()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Cinematic Backdrop Header
            item(key = "detail_backdrop") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                ) {
                    AsyncImage(
                        model = preview.background ?: preview.poster,
                        contentDescription = preview.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to ObsidianCanvas.copy(alpha = 0.55f),
                                        0.45f to Color.Transparent,
                                        0.82f to ObsidianCanvas.copy(alpha = 0.88f),
                                        1.0f to ObsidianCanvas
                                    )
                                )
                            )
                    )

                    // Top Back Button
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        modifier = Modifier
                            .statusBarsPadding()
                            .padding(16.dp)
                            .testTag("detail_back_btn")
                    )

                    // Title + Poster Overlay at bottom of header
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (!preview.poster.isNullOrBlank()) {
                            AsyncImage(
                                model = preview.poster,
                                contentDescription = preview.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(104.dp)
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = preview.name,
                                style = MaterialTheme.typography.headlineLarge,
                                color = TextPure,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!preview.imdbRating.isNullOrBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.Star, null, tint = RatingGold, modifier = Modifier.size(15.dp))
                                        Text(preview.imdbRating, style = TabularMonoSmall, color = TextPure)
                                    }
                                }
                                preview.year?.let { QualityBadge(text = it.toString()) }
                                preview.runtime?.let { QualityBadge(text = it) }
                                QualityBadge(text = preview.type.label, highlighted = true)
                            }
                        }
                    }
                }
            }

            // Primary Action Buttons (Play, Sources, My List)
            item(key = "detail_actions") {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val playLabel = if (resumeEpisode != null) {
                        "Play S${resumeEpisode.season}:E${resumeEpisode.episode}"
                    } else {
                        "Play Now"
                    }
                    GlassActionButton(
                        text = playLabel,
                        icon = Icons.Default.PlayArrow,
                        primary = true,
                        onClick = { onQuickPlay(preview, resumeEpisode) },
                        modifier = Modifier.testTag("detail_play_btn")
                    )
                    GlassActionButton(
                        text = "Sources",
                        icon = Icons.Default.Layers,
                        onClick = { onOpenStreamPicker(resumeEpisode) },
                        modifier = Modifier.testTag("detail_sources_btn")
                    )
                    GlassActionButton(
                        text = if (isInMyList) "Listed" else "List",
                        icon = if (isInMyList) Icons.Default.Check else Icons.Default.Add,
                        onClick = { onToggleMyList(preview) },
                        modifier = Modifier.testTag("detail_list_btn")
                    )
                }
            }

            // Synopsis, Genres, Cast
            item(key = "detail_meta") {
                FrostedGlassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (detailState.isLoadingMeta) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = IndigoBright, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Loading full metadata…", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }

                        if (preview.genres.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                preview.genres.forEach { genre ->
                                    QualityBadge(text = genre)
                                }
                            }
                        }

                        if (preview.description.isNotBlank()) {
                            Text(
                                text = preview.description,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary
                            )
                        }

                        if (preview.cast.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("CAST", style = TabularMonoSmall, color = TextMuted)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    preview.cast.take(10).forEach { actor ->
                                        Box(
                                            modifier = Modifier
                                                .background(ObsidianCardBase, RoundedCornerShape(8.dp))
                                                .border(1.dp, GlassBorderDark, RoundedCornerShape(8.dp))
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Text(actor, style = MaterialTheme.typography.labelMedium, color = TextPure)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Series Season Selector + Episode Cards
            if (preview.type == MediaType.SERIES && seasons.isNotEmpty()) {
                item(key = "season_selector") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassRowSectionHeader(
                            title = "Episodes",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(seasons) { seasonNum ->
                                GlassFilterChip(
                                    label = "Season $seasonNum",
                                    selected = detailState.selectedSeason == seasonNum,
                                    onClick = { onSelectSeason(seasonNum) },
                                    modifier = Modifier.testTag("season_chip_$seasonNum")
                                )
                            }
                        }
                    }
                }

                items(seasonEpisodes, key = { it.id }) { ep ->
                    val watchedItem = historyByEp["${ep.season}:${ep.episode}"]
                    EpisodeRowCard(
                        episode = ep,
                        fallbackBackdrop = preview.background ?: preview.poster,
                        watchedProgress = watchedItem?.progressFraction ?: 0f,
                        onPlay = { onOpenStreamPicker(ep) },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }
        }

        // Built-in Stream Picker Sheet / Dialog
        if (detailState.showStreamPicker) {
            StreamPickerDialog(
                title = preview.name,
                subtitle = detailState.streamPickerEpisode?.let { "S${it.season}:E${it.episode} · ${it.title}" },
                isLoading = detailState.isLoadingStreams,
                error = detailState.streamError,
                streams = detailState.streams,
                onSelectStream = onSelectStream,
                onDismiss = onDismissStreamPicker
            )
        }
    }
}

@Composable
private fun EpisodeRowCard(
    episode: EpisodeItem,
    fallbackBackdrop: String?,
    watchedProgress: Float,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    FrostedGlassPanel(
        modifier = modifier
            .fillMaxWidth()
            .tvGlassFocusable(shape = shape, focusScale = 1.02f, onClick = onPlay)
            .testTag("episode_card_${episode.season}_${episode.episode}"),
        shape = shape
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(136.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianCardBase)
            ) {
                AsyncImage(
                    model = episode.thumbnail ?: fallbackBackdrop,
                    contentDescription = episode.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(34.dp)
                        .background(IndigoPrimary.copy(alpha = 0.82f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play episode",
                        tint = TextPure,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (watchedProgress > 0.02f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color.White.copy(alpha = 0.2f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(watchedProgress.coerceIn(0.05f, 1f))
                                .height(3.dp)
                                .background(IndigoBright)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "E${episode.episode}",
                        style = TabularMonoSmall,
                        color = IndigoBright
                    )
                    episode.released?.let {
                        Text(text = it, style = TabularMonoSmall, color = TextMuted)
                    }
                }
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPure,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (episode.overview.isNotBlank()) {
                    Text(
                        text = episode.overview,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
