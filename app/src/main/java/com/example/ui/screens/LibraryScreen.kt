package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.MetaPreview
import com.example.data.model.MyListItem
import com.example.data.model.WatchHistoryItem
import com.example.ui.components.CinemaPosterCard
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.FrostedGlassPanel
import com.example.ui.components.GlassActionButton
import com.example.ui.components.GlassRowSectionHeader
import com.example.ui.theme.IncognitoViolet
import com.example.ui.theme.IndigoBright
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TextPure
import com.example.ui.theme.TextSecondary

@Composable
fun LibraryScreen(
    settings: AppSettings,
    watchHistory: List<WatchHistoryItem>,
    myList: List<MyListItem>,
    onToggleIncognito: (Boolean) -> Unit,
    onResumeHistory: (WatchHistoryItem) -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
    onClearAllHistory: () -> Unit,
    onOpenMyListItem: (MyListItem) -> Unit,
    contentBottomPadding: PaddingValues = PaddingValues(bottom = 24.dp)
) {
    var showClearDialog by remember { mutableStateOf(false) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = ObsidianSurfaceElevated,
            titleContentColor = TextPure,
            textContentColor = TextSecondary,
            title = { Text("Clear Watch History?") },
            text = { Text("This permanently removes all ${watchHistory.size} Continue Watching items and resume positions from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearAllHistory()
                    }
                ) {
                    Text("Clear All", color = RoseAlert)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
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
                bottom = contentBottomPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Privacy & Incognito Control Bar
            item(span = { GridItemSpan(maxLineSpan) }) {
                FrostedGlassPanel(
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = if (settings.incognitoMode) IncognitoViolet else IndigoBright
                            )
                            Column {
                                Text(
                                    text = "Incognito Mode",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPure
                                )
                                Text(
                                    text = if (settings.incognitoMode) {
                                        "Active — Watch progress is not recorded"
                                    } else {
                                        "Pause watch history & Continue Watching tracking"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = settings.incognitoMode,
                            onCheckedChange = onToggleIncognito,
                            colors = SwitchDefaults.colors(checkedTrackColor = IncognitoViolet),
                            modifier = Modifier.testTag("library_incognito_switch")
                        )
                    }
                }
            }

            // Watch History Section
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassRowSectionHeader(
                        title = "Watch History (${watchHistory.size})",
                        modifier = Modifier.fillMaxWidth(),
                        trailing = {
                            if (watchHistory.isNotEmpty()) {
                                GlassActionButton(
                                    text = "Clear History",
                                    icon = Icons.Default.DeleteSweep,
                                    onClick = { showClearDialog = true },
                                    minHeight = 40.dp,
                                    modifier = Modifier.testTag("clear_watch_history_btn")
                                )
                            }
                        }
                    )

                    if (watchHistory.isEmpty()) {
                        FrostedGlassPanel(
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, tint = IndigoBright)
                                Text(
                                    text = "Your watch history is empty. Start playing any movie or episode to resume right where you left off.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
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

            // My List Header
            item(span = { GridItemSpan(maxLineSpan) }) {
                GlassRowSectionHeader(
                    title = "My List (${myList.size})",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (myList.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    FrostedGlassPanel(
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.Bookmark, contentDescription = null, tint = IndigoBright)
                            Text(
                                text = "Bookmark movies and series from Home or Details to build your personal watchlist.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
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
                        onClick = { onOpenMyListItem(saved) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
