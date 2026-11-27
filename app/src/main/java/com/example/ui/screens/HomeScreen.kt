package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.HomeLayoutPreset
import com.example.data.model.MediaType
import com.example.data.model.MetaPreview
import com.example.data.model.MyListItem
import com.example.data.model.WatchHistoryItem
import com.example.ui.components.CinemaPosterCard
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.FrostedGlassPanel
import com.example.ui.components.GlassActionButton
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassRowSectionHeader
import com.example.ui.components.IncognitoPill
import com.example.ui.components.QualityBadge
import com.example.ui.components.tvGlassFocusable
import com.example.ui.theme.IndigoBright
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianCardBase
import com.example.ui.theme.RatingGold
import com.example.ui.theme.TabularMonoSmall
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPure
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.HomeUiState

@Composable
fun HomeScreen(
    homeState: HomeUiState,
    settings: AppSettings,
    watchHistory: List<WatchHistoryItem>,
    myList: List<MyListItem>,
    onRefresh: () -> Unit,
    onOpenSettingsAddons: () -> Unit,
    onOpenDiscover: () -> Unit,
    onToggleIncognito: () -> Unit,
    onOpenDetail: (MetaPreview) -> Unit,
    onQuickPlay: (MetaPreview) -> Unit,
    onToggleMyList: (MetaPreview) -> Unit,
    onResumeHistory: (WatchHistoryItem) -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
    onOpenMyListItem: (MyListItem) -> Unit,
    contentBottomPadding: PaddingValues = PaddingValues(bottom = 24.dp)
) {
    if (settings.metadataManifestUrl.isBlank()) {
        UnconfiguredHomeState(
            onOpenSettingsAddons = onOpenSettingsAddons
        )
        return
    }

    when (settings.homeLayout) {
        HomeLayoutPreset.NETFLIX_HERO -> NetflixHeroHomeLayout(
            homeState = homeState,
            settings = settings,
            watchHistory = watchHistory,
            myList = myList,
            onRefresh = onRefresh,
            onOpenDiscover = onOpenDiscover,
            onToggleIncognito = onToggleIncognito,
            onOpenDetail = onOpenDetail,
            onQuickPlay = onQuickPlay,
            onToggleMyList = onToggleMyList,
            onResumeHistory = onResumeHistory,
            onRemoveHistoryItem = onRemoveHistoryItem,
            onOpenMyListItem = onOpenMyListItem,
            contentBottomPadding = contentBottomPadding
        )

        HomeLayoutPreset.NUVIO_GLASS_GRID -> NuvioGlassGridHomeLayout(
            homeState = homeState,
            settings = settings,
            watchHistory = watchHistory,
            onRefresh = onRefresh,
            onOpenDiscover = onOpenDiscover,
            onToggleIncognito = onToggleIncognito,
            onOpenDetail = onOpenDetail,
            onResumeHistory = onResumeHistory,
            onRemoveHistoryItem = onRemoveHistoryItem,
            contentBottomPadding = contentBottomPadding
        )

        HomeLayoutPreset.STREMIO_CLASSIC -> StremioClassicHomeLayout(
            homeState = homeState,
            settings = settings,
            watchHistory = watchHistory,
            myList = myList,
            onRefresh = onRefresh,
            onToggleIncognito = onToggleIncognito,
            onOpenDetail = onOpenDetail,
            onResumeHistory = onResumeHistory,
            onRemoveHistoryItem = onRemoveHistoryItem,
            onOpenMyListItem = onOpenMyListItem,
            contentBottomPadding = contentBottomPadding
        )
    }
}

@Composable
private fun UnconfiguredHomeState(
    onOpenSettingsAddons: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_cinema_backdrop),
            contentDescription = "Cinema atmosphere",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianCanvas.copy(alpha = 0.58f),
                            ObsidianCanvas.copy(alpha = 0.88f),
                            ObsidianCanvas
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            FrostedGlassPanel(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(26.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Extension,
                        contentDescription = null,
                        tint = IndigoBright,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "Connect Your Stremio Addons",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPure
                    )
                    Text(
                        text = "Configure your Metadata & Catalog manifest and Stream Provider manifest in Settings to unlock live movies, series, and playback.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    GlassActionButton(
                        text = "Configure Addons",
                        icon = Icons.Default.Extension,
                        primary = true,
                        onClick = onOpenSettingsAddons,
                        modifier = Modifier.testTag("home_setup_addons_btn")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NetflixHeroHomeLayout(
    homeState: HomeUiState,
    settings: AppSettings,
    watchHistory: List<WatchHistoryItem>,
    myList: List<MyListItem>,
    onRefresh: () -> Unit,
    onOpenDiscover: () -> Unit,
    onToggleIncognito: () -> Unit,
    onOpenDetail: (MetaPreview) -> Unit,
    onQuickPlay: (MetaPreview) -> Unit,
    onToggleMyList: (MetaPreview) -> Unit,
    onResumeHistory: (WatchHistoryItem) -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
    onOpenMyListItem: (MyListItem) -> Unit,
    contentBottomPadding: PaddingValues
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas),
        contentPadding = contentBottomPadding,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Full-bleed Hero Spotlight Banner
        item(key = "hero_banner") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(460.dp)
            ) {
                val hero = homeState.heroItem
                if (hero != null && (!hero.background.isNullOrBlank() || !hero.poster.isNullOrBlank())) {
                    AsyncImage(
                        model = hero.background ?: hero.poster,
                        contentDescription = hero.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_cinema_backdrop),
                        contentDescription = "Vesper Cinema",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Multi-stop cinematic obsidian scrim
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to ObsidianCanvas.copy(alpha = 0.62f),
                                    0.35f to Color.Transparent,
                                    0.72f to ObsidianCanvas.copy(alpha = 0.78f),
                                    1.0f to ObsidianCanvas
                                )
                            )
                        )
                )

                // Top floating status bar (Brand + Incognito + Search + Refresh)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "VESPER",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPure
                        )
                        if (settings.incognitoMode) {
                            IncognitoPill(onClick = onToggleIncognito)
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassIconButton(
                            icon = Icons.Default.VisibilityOff,
                            contentDescription = "Toggle Incognito",
                            tint = if (settings.incognitoMode) IndigoBright else TextSecondary,
                            onClick = onToggleIncognito,
                            size = 44.dp,
                            modifier = Modifier.testTag("home_incognito_btn")
                        )
                        GlassIconButton(
                            icon = Icons.Default.Search,
                            contentDescription = "Search & Discover",
                            onClick = onOpenDiscover,
                            size = 44.dp,
                            modifier = Modifier.testTag("home_search_btn")
                        )
                        GlassIconButton(
                            icon = Icons.Default.Refresh,
                            contentDescription = "Refresh catalogs",
                            onClick = onRefresh,
                            size = 44.dp,
                            modifier = Modifier.testTag("home_refresh_btn")
                        )
                    }
                }

                // Hero Metadata + Play / Details / List CTAs
                if (hero != null) {
                    val inList = myList.any { it.id == hero.id && it.type == hero.type }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = hero.name,
                            style = MaterialTheme.typography.displayMedium,
                            color = TextPure,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!hero.imdbRating.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = RatingGold,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = hero.imdbRating,
                                        style = TabularMonoSmall,
                                        color = TextPure
                                    )
                                }
                            }
                            hero.year?.let { QualityBadge(text = it.toString()) }
                            hero.runtime?.let { QualityBadge(text = it) }
                            hero.genres.take(3).forEach { g ->
                                QualityBadge(text = g)
                            }
                        }

                        if (hero.description.isNotBlank()) {
                            Text(
                                text = hero.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassActionButton(
                                text = "Play",
                                icon = Icons.Default.PlayArrow,
                                primary = true,
                                onClick = { onQuickPlay(hero) },
                                modifier = Modifier.testTag("hero_play_btn")
                            )
                            GlassActionButton(
                                text = "Details",
                                icon = Icons.Default.Info,
                                onClick = { onOpenDetail(hero) },
                                modifier = Modifier.testTag("hero_details_btn")
                            )
                            GlassActionButton(
                                text = if (inList) "Listed" else "List",
                                icon = if (inList) Icons.Default.Check else Icons.Default.Add,
                                onClick = { onToggleMyList(hero) },
                                modifier = Modifier.testTag("hero_list_btn")
                            )
                        }
                    }
                } else if (homeState.isLoading) {
                    Box(
                        modifier = Modifier.align(Alignment.Center),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = IndigoBright)
                    }
                }
            }
        }

        // Error card if catalog fetch failed
        if (!homeState.error.isNullOrBlank()) {
            item(key = "error_banner") {
                FrostedGlassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = homeState.error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        GlassActionButton(text = "Retry", onClick = onRefresh, minHeight = 40.dp)
                    }
                }
            }
        }

        // Continue Watching Carousel
        if (watchHistory.isNotEmpty()) {
            item(key = "continue_watching") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassRowSectionHeader(
                        title = "Continue Watching",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(watchHistory, key = { it.historyKey }) { item ->
                            ContinueWatchingCard(
                                item = item,
                                onResumeClick = { onResumeHistory(item) },
                                onRemoveClick = { onRemoveHistoryItem(item.historyKey) }
                            )
                        }
                    }
                }
            }
        }

        // My List Carousel
        if (myList.isNotEmpty()) {
            item(key = "my_list_row") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassRowSectionHeader(
                        title = "My List",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(myList, key = { "${it.type.apiValue}:${it.id}" }) { saved ->
                            val preview = MetaPreview(
                                id = saved.id,
                                type = saved.type,
                                name = saved.title,
                                poster = saved.poster,
                                background = saved.background,
                                year = saved.year,
                                imdbRating = saved.imdbRating
                            )
                            CinemaPosterCard(
                                item = preview,
                                style = settings.posterStyle,
                                onClick = { onOpenMyListItem(saved) }
                            )
                        }
                    }
                }
            }
        }

        // Dynamic Metadata Addon Catalog Rows
        items(homeState.catalogRows, key = { it.id }) { row ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassRowSectionHeader(
                    title = row.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(row.items, key = { "${row.id}:${it.id}" }) { media ->
                        CinemaPosterCard(
                            item = media,
                            style = settings.posterStyle,
                            onClick = { onOpenDetail(media) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NuvioGlassGridHomeLayout(
    homeState: HomeUiState,
    settings: AppSettings,
    watchHistory: List<WatchHistoryItem>,
    onRefresh: () -> Unit,
    onOpenDiscover: () -> Unit,
    onToggleIncognito: () -> Unit,
    onOpenDetail: (MetaPreview) -> Unit,
    onResumeHistory: (WatchHistoryItem) -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
    contentBottomPadding: PaddingValues
) {
    var selectedRowId by remember { mutableStateOf("ALL") }
    val allItems = remember(homeState.catalogRows, selectedRowId) {
        if (selectedRowId == "ALL") {
            homeState.catalogRows.flatMap { it.items }.distinctBy { "${it.type.apiValue}:${it.id}" }
        } else {
            homeState.catalogRows.firstOrNull { it.id == selectedRowId }?.items.orEmpty()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
    ) {
        val columns = when {
            maxWidth >= 960.dp -> 6
            maxWidth >= 680.dp -> 4
            else -> 3
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = contentBottomPadding.calculateBottomPadding() + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Floating Frosted Glass Header & Filter Bar
            item(span = { GridItemSpan(maxLineSpan) }) {
                FrostedGlassPanel(
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("VESPER", style = MaterialTheme.typography.headlineMedium, color = TextPure)
                                if (settings.incognitoMode) IncognitoPill(onClick = onToggleIncognito)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassIconButton(Icons.Default.Search, "Discover", onOpenDiscover, size = 40.dp)
                                GlassIconButton(Icons.Default.Refresh, "Refresh", onRefresh, size = 40.dp)
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                GlassFilterChip(
                                    label = "All",
                                    selected = selectedRowId == "ALL",
                                    onClick = { selectedRowId = "ALL" }
                                )
                            }
                            items(homeState.catalogRows) { row ->
                                GlassFilterChip(
                                    label = row.title,
                                    selected = selectedRowId == row.id,
                                    onClick = { selectedRowId = row.id }
                                )
                            }
                        }
                    }
                }
            }

            if (watchHistory.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassRowSectionHeader(title = "Continue Watching", modifier = Modifier.fillMaxWidth())
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(watchHistory, key = { it.historyKey }) { item ->
                                ContinueWatchingCard(
                                    item = item,
                                    onResumeClick = { onResumeHistory(item) },
                                    onRemoveClick = { onRemoveHistoryItem(item.historyKey) }
                                )
                            }
                        }
                    }
                }
            }

            if (homeState.isLoading && allItems.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = IndigoBright)
                    }
                }
            }

            items(allItems, key = { "${it.type.apiValue}:${it.id}" }) { media ->
                CinemaPosterCard(
                    item = media,
                    style = settings.posterStyle,
                    onClick = { onOpenDetail(media) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun StremioClassicHomeLayout(
    homeState: HomeUiState,
    settings: AppSettings,
    watchHistory: List<WatchHistoryItem>,
    myList: List<MyListItem>,
    onRefresh: () -> Unit,
    onToggleIncognito: () -> Unit,
    onOpenDetail: (MetaPreview) -> Unit,
    onResumeHistory: (WatchHistoryItem) -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
    onOpenMyListItem: (MyListItem) -> Unit,
    contentBottomPadding: PaddingValues
) {
    var filterType by remember { mutableStateOf<MediaType?>(null) }
    val filteredRows = remember(homeState.catalogRows, filterType) {
        if (filterType == null) homeState.catalogRows
        else homeState.catalogRows.filter { it.type == filterType }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .statusBarsPadding()
    ) {
        // Compact Frosted Side Rail
        FrostedGlassPanel(
            modifier = Modifier
                .width(96.dp)
                .fillMaxHeight()
                .padding(start = 10.dp, top = 12.dp, bottom = 12.dp),
            shape = RoundedCornerShape(18.dp),
            contentPadding = PaddingValues(vertical = 14.dp, horizontal = 8.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("BOARD", style = TabularMonoSmall, color = IndigoBright)
                SideRailPill("All", filterType == null) { filterType = null }
                SideRailPill("Movies", filterType == MediaType.MOVIE) { filterType = MediaType.MOVIE }
                SideRailPill("Series", filterType == MediaType.SERIES) { filterType = MediaType.SERIES }
                Spacer(modifier = Modifier.weight(1f))
                GlassIconButton(
                    icon = Icons.Default.VisibilityOff,
                    contentDescription = "Incognito",
                    tint = if (settings.incognitoMode) IndigoBright else TextSecondary,
                    onClick = onToggleIncognito,
                    size = 40.dp
                )
                GlassIconButton(
                    icon = Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    onClick = onRefresh,
                    size = 40.dp
                )
            }
        }

        // Dense Catalog Rows
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                top = 12.dp,
                bottom = contentBottomPadding.calculateBottomPadding() + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (watchHistory.isNotEmpty()) {
                item(key = "classic_continue") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassRowSectionHeader(
                            title = "Continue Watching",
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(watchHistory, key = { it.historyKey }) { item ->
                                ContinueWatchingCard(
                                    item = item,
                                    onResumeClick = { onResumeHistory(item) },
                                    onRemoveClick = { onRemoveHistoryItem(item.historyKey) }
                                )
                            }
                        }
                    }
                }
            }

            if (myList.isNotEmpty()) {
                item(key = "classic_list") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassRowSectionHeader(
                            title = "My List",
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(myList) { saved ->
                                val preview = MetaPreview(
                                    id = saved.id,
                                    type = saved.type,
                                    name = saved.title,
                                    poster = saved.poster,
                                    background = saved.background,
                                    year = saved.year,
                                    imdbRating = saved.imdbRating
                                )
                                CinemaPosterCard(
                                    item = preview,
                                    style = settings.posterStyle,
                                    onClick = { onOpenMyListItem(saved) }
                                )
                            }
                        }
                    }
                }
            }

            items(filteredRows, key = { it.id }) { row ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassRowSectionHeader(
                        title = row.title,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(row.items, key = { "${row.id}:${it.id}" }) { media ->
                            CinemaPosterCard(
                                item = media,
                                style = settings.posterStyle,
                                onClick = { onOpenDetail(media) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SideRailPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .tvGlassFocusable(shape = shape, onClick = onClick)
            .background(if (selected) IndigoPrimary.copy(alpha = 0.3f) else ObsidianCardBase.copy(alpha = 0.5f), shape)
            .border(1.dp, if (selected) IndigoBright else Color.White.copy(alpha = 0.1f), shape)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) TextPure else TextMuted,
            maxLines = 1
        )
    }
}
