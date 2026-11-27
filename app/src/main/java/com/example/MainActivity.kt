package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.player.PlayerScreen
import com.example.ui.components.FrostedGlassPanel
import com.example.ui.components.tvGlassFocusable
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.IndigoBright
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPure
import com.example.ui.theme.VesperTheme
import com.example.viewmodel.AppDestination
import com.example.viewmodel.CinemaViewModel
import com.example.viewmodel.RootTab
import com.example.viewmodel.SettingsSection
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            VesperApp()
        }
    }
}

@Composable
fun VesperApp(viewModel: CinemaViewModel = viewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val watchHistory by viewModel.watchHistory.collectAsStateWithLifecycle()
    val myList by viewModel.myList.collectAsStateWithLifecycle()
    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val discoverState by viewModel.discoverState.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val settingsSection by viewModel.settingsSection.collectAsStateWithLifecycle()
    val metadataTest by viewModel.metadataTestResult.collectAsStateWithLifecycle()
    val streamTest by viewModel.streamTestResult.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2_600L)
            viewModel.clearToast()
        }
    }

    VesperTheme(frostIntensity = settings.frostIntensity) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianCanvas)
        ) {
            when (val dest = destination) {
                is AppDestination.Player -> {
                    PlayerScreen(
                        request = dest.request,
                        settings = settings,
                        onSaveProgress = { req, pos, dur -> viewModel.saveWatchProgress(req, pos, dur) },
                        onSwitchEpisode = { ep -> viewModel.switchPlayerEpisode(dest.request, ep) },
                        onUpdateOverlayStyle = { style -> viewModel.updateAppearance(playerOverlayStyle = style) },
                        onUpdateAutoHide = { sec -> viewModel.updatePlayerSettings(autoHideSeconds = sec) },
                        onUpdateAutoPlayNext = { enabled -> viewModel.updatePlayerSettings(autoPlayNextEpisode = enabled) },
                        onUpdateDecoder = { dec -> viewModel.updatePlayerSettings(decoderPreference = dec) },
                        onUpdateSubtitleAppearance = { scale, opacity, preset ->
                            viewModel.updatePlayerSettings(
                                subtitleFontScale = scale,
                                subtitleBgOpacity = opacity,
                                subtitlePreset = preset
                            )
                        },
                        onBack = { viewModel.navigateBack() }
                    )
                }

                is AppDestination.Detail -> {
                    val preview = detailState.preview ?: dest.preview
                    DetailScreen(
                        detailState = detailState,
                        isInMyList = myList.any { it.id == preview.id && it.type == preview.type },
                        watchHistory = watchHistory,
                        onBack = { viewModel.navigateBack() },
                        onQuickPlay = { item, ep -> viewModel.quickPlay(item, ep) },
                        onOpenStreamPicker = { ep -> viewModel.openStreamPickerForCurrent(ep) },
                        onDismissStreamPicker = { viewModel.dismissStreamPicker() },
                        onSelectStream = { idx -> viewModel.launchSelectedStreamFromPicker(idx) },
                        onToggleMyList = { item -> viewModel.toggleMyList(item) },
                        onSelectSeason = { season -> viewModel.selectSeason(season) }
                    )
                }

                is AppDestination.Main -> {
                    val filteredDiscover = remember(discoverState, homeState.catalogRows) {
                        viewModel.computeFilteredDiscoverItems()
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 720.dp

                        if (useRail) {
                            // Adaptive NavigationRail for Tablets & Android TV
                            Row(modifier = Modifier.fillMaxSize()) {
                                FrostedNavigationRail(
                                    activeTab = dest.tab,
                                    onSelectTab = { viewModel.selectTab(it) }
                                )
                                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                    MainTabContent(
                                        tab = dest.tab,
                                        homeState = homeState,
                                        discoverState = discoverState,
                                        filteredDiscover = filteredDiscover,
                                        settings = settings,
                                        watchHistory = watchHistory,
                                        myList = myList,
                                        settingsSection = settingsSection,
                                        metadataTest = metadataTest,
                                        streamTest = streamTest,
                                        viewModel = viewModel,
                                        contentBottomPadding = PaddingValues(bottom = 28.dp)
                                    )
                                }
                            }
                        } else {
                            // Mobile Floating Frosted-Glass Bottom Bar with navigationBarsPadding()
                            Box(modifier = Modifier.fillMaxSize()) {
                                MainTabContent(
                                    tab = dest.tab,
                                    homeState = homeState,
                                    discoverState = discoverState,
                                    filteredDiscover = filteredDiscover,
                                    settings = settings,
                                    watchHistory = watchHistory,
                                    myList = myList,
                                    settingsSection = settingsSection,
                                    metadataTest = metadataTest,
                                    streamTest = streamTest,
                                    viewModel = viewModel,
                                    contentBottomPadding = PaddingValues(bottom = 98.dp)
                                )

                                FrostedBottomNavigationBar(
                                    activeTab = dest.tab,
                                    onSelectTab = { viewModel.selectTab(it) },
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        }
                    }
                }
            }

            // Frosted Glass Toast Notification
            AnimatedVisibility(
                visible = toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 14.dp, start = 20.dp, end = 20.dp)
            ) {
                FrostedGlassPanel(
                    shape = RoundedCornerShape(50),
                    borderColor = IndigoBright.copy(alpha = 0.55f),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = toastMessage.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPure
                    )
                }
            }
        }
    }
}

@Composable
private fun MainTabContent(
    tab: RootTab,
    homeState: com.example.viewmodel.HomeUiState,
    discoverState: com.example.viewmodel.DiscoverUiState,
    filteredDiscover: List<com.example.data.model.MetaPreview>,
    settings: com.example.data.model.AppSettings,
    watchHistory: List<com.example.data.model.WatchHistoryItem>,
    myList: List<com.example.data.model.MyListItem>,
    settingsSection: SettingsSection,
    metadataTest: com.example.data.model.AddonTestResult,
    streamTest: com.example.data.model.AddonTestResult,
    viewModel: CinemaViewModel,
    contentBottomPadding: PaddingValues
) {
    when (tab) {
        RootTab.HOME -> HomeScreen(
            homeState = homeState,
            settings = settings,
            watchHistory = watchHistory,
            myList = myList,
            onRefresh = { viewModel.loadHomeCatalogs(forceRefresh = true) },
            onOpenSettingsAddons = { viewModel.openSettingsSection(SettingsSection.ADDONS) },
            onOpenDiscover = { viewModel.selectTab(RootTab.DISCOVER) },
            onToggleIncognito = { viewModel.toggleIncognitoMode() },
            onOpenDetail = { viewModel.navigateToDetail(it) },
            onQuickPlay = { viewModel.quickPlay(it) },
            onToggleMyList = { viewModel.toggleMyList(it) },
            onResumeHistory = { viewModel.navigateToDetailFromHistory(it) },
            onRemoveHistoryItem = { viewModel.removeWatchHistoryItem(it) },
            onOpenMyListItem = { viewModel.navigateToDetailFromMyList(it) },
            contentBottomPadding = contentBottomPadding
        )

        RootTab.DISCOVER -> DiscoverScreen(
            discoverState = discoverState,
            filteredItems = filteredDiscover,
            settings = settings,
            onSearchQueryChange = { viewModel.updateSearchQuery(it) },
            onTypeChange = { viewModel.updateDiscoverType(it) },
            onGenreChange = { viewModel.updateDiscoverGenre(it) },
            onLanguageChange = { viewModel.updateDiscoverLanguage(it) },
            onYearChange = { viewModel.updateDiscoverYear(it) },
            onSortChange = { viewModel.updateDiscoverSort(it) },
            onResetFilters = { viewModel.resetDiscoverFilters() },
            onOpenDetail = { viewModel.navigateToDetail(it) },
            contentBottomPadding = contentBottomPadding
        )

        RootTab.LIBRARY -> LibraryScreen(
            settings = settings,
            watchHistory = watchHistory,
            myList = myList,
            onToggleIncognito = { viewModel.setIncognitoMode(it) },
            onResumeHistory = { viewModel.navigateToDetailFromHistory(it) },
            onRemoveHistoryItem = { viewModel.removeWatchHistoryItem(it) },
            onClearAllHistory = { viewModel.clearAllWatchHistory() },
            onOpenMyListItem = { viewModel.navigateToDetailFromMyList(it) },
            contentBottomPadding = contentBottomPadding
        )

        RootTab.SETTINGS -> SettingsScreen(
            settings = settings,
            activeSection = settingsSection,
            watchHistoryCount = watchHistory.size,
            metadataTestResult = metadataTest,
            streamTestResult = streamTest,
            onSelectSection = { viewModel.openSettingsSection(it) },
            onTestMetadata = { viewModel.testMetadataManifest(it) },
            onTestStream = { viewModel.testStreamManifest(it) },
            onSaveAddons = { meta, stream, extra -> viewModel.saveAddonUrls(meta, stream, extra) },
            onRefreshCatalogs = { viewModel.loadHomeCatalogs(forceRefresh = true) },
            onSaveHttpProxy = { viewModel.saveHttpProxy(it) },
            onSetIncognito = { viewModel.setIncognitoMode(it) },
            onClearWatchHistory = { viewModel.clearAllWatchHistory() },
            onUpdateAppearance = { layout, poster, frost, overlay ->
                viewModel.updateAppearance(layout, poster, frost, overlay)
            },
            onUpdatePlayerSettings = { q, ar, hide, autoNext, dec, subScale, subBg, subPreset ->
                viewModel.updatePlayerSettings(q, ar, hide, autoNext, dec, subScale, subBg, subPreset)
            },
            contentBottomPadding = contentBottomPadding
        )
    }
}

@Composable
private fun FrostedBottomNavigationBar(
    activeTab: RootTab,
    onSelectTab: (RootTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        FrostedGlassPanel(
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RootTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val (selectedIcon, unselectedIcon) = tabIcons(tab)
                    val shape = RoundedCornerShape(16.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 52.dp)
                            .tvGlassFocusable(shape = shape, focusScale = 1.04f) { onSelectTab(tab) }
                            .background(
                                if (selected) IndigoPrimary.copy(alpha = 0.24f) else Color.Transparent,
                                shape
                            )
                            .then(
                                if (selected) Modifier.border(1.dp, IndigoBright.copy(alpha = 0.45f), shape)
                                else Modifier
                            )
                            .padding(vertical = 6.dp)
                            .testTag("nav_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) selectedIcon else unselectedIcon,
                                contentDescription = tab.label,
                                tint = if (selected) IndigoBright else TextMuted,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) TextPure else TextMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FrostedNavigationRail(
    activeTab: RootTab,
    onSelectTab: (RootTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
    ) {
        FrostedGlassPanel(
            modifier = Modifier
                .width(86.dp)
                .fillMaxHeight(),
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(vertical = 18.dp, horizontal = 8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "V",
                    style = MaterialTheme.typography.headlineMedium,
                    color = IndigoBright
                )
                Spacer(modifier = Modifier.height(8.dp))
                RootTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val (selectedIcon, unselectedIcon) = tabIcons(tab)
                    val shape = RoundedCornerShape(14.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                            .tvGlassFocusable(shape = shape, focusScale = 1.06f) { onSelectTab(tab) }
                            .background(
                                if (selected) IndigoPrimary.copy(alpha = 0.28f) else Color.Transparent,
                                shape
                            )
                            .then(
                                if (selected) Modifier.border(1.dp, IndigoBright.copy(alpha = 0.55f), shape)
                                else Modifier
                            )
                            .padding(vertical = 8.dp)
                            .testTag("rail_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) selectedIcon else unselectedIcon,
                                contentDescription = tab.label,
                                tint = if (selected) IndigoBright else TextMuted,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) TextPure else TextMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun tabIcons(tab: RootTab): Pair<ImageVector, ImageVector> = when (tab) {
    RootTab.HOME -> Icons.Filled.Home to Icons.Outlined.Home
    RootTab.DISCOVER -> Icons.Filled.Explore to Icons.Outlined.Explore
    RootTab.LIBRARY -> Icons.Filled.Bookmark to Icons.Outlined.BookmarkBorder
    RootTab.SETTINGS -> Icons.Filled.Settings to Icons.Outlined.Settings
}
