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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.DiscoverSort
import com.example.data.model.DiscoverTypeFilter
import com.example.data.model.MetaPreview
import com.example.ui.components.CinemaPosterCard
import com.example.ui.components.FrostedGlassPanel
import com.example.ui.components.GlassActionButton
import com.example.ui.components.GlassFilterChip
import com.example.ui.theme.GlassBorderDark
import com.example.ui.theme.IndigoBright
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TabularMonoSmall
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPure
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.DiscoverUiState
import com.example.viewmodel.SUPPORTED_LANGUAGES
import com.example.viewmodel.YEAR_FILTERS

@Composable
fun DiscoverScreen(
    discoverState: DiscoverUiState,
    filteredItems: List<MetaPreview>,
    settings: AppSettings,
    onSearchQueryChange: (String) -> Unit,
    onTypeChange: (DiscoverTypeFilter) -> Unit,
    onGenreChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onYearChange: (String) -> Unit,
    onSortChange: (DiscoverSort) -> Unit,
    onResetFilters: () -> Unit,
    onOpenDetail: (MetaPreview) -> Unit,
    contentBottomPadding: PaddingValues = PaddingValues(bottom = 24.dp)
) {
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                FrostedGlassPanel(
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FilterList,
                                    contentDescription = null,
                                    tint = IndigoBright
                                )
                                Text(
                                    text = "Discover",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPure
                                )
                            }
                            Text(
                                text = "${filteredItems.size} titles",
                                style = TabularMonoSmall,
                                color = TextSecondary
                            )
                        }

                        // Live Search Input
                        OutlinedTextField(
                            value = discoverState.searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = {
                                Text("Search movies, series, cast…", color = TextMuted)
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, tint = IndigoBright)
                            },
                            trailingIcon = {
                                if (discoverState.searchQuery.isNotBlank()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = TextSecondary)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = IndigoBright,
                                unfocusedBorderColor = GlassBorderDark,
                                focusedContainerColor = ObsidianSurface.copy(alpha = 0.72f),
                                unfocusedContainerColor = ObsidianSurface.copy(alpha = 0.55f),
                                focusedTextColor = TextPure,
                                unfocusedTextColor = TextPure
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("discover_search_input")
                        )

                        // Row 1: Type & Sort
                        FilterStripLabel("Type & Sort")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DiscoverTypeFilter.entries) { type ->
                                GlassFilterChip(
                                    label = type.label,
                                    selected = discoverState.typeFilter == type,
                                    onClick = { onTypeChange(type) },
                                    modifier = Modifier.testTag("filter_type_${type.name.lowercase()}")
                                )
                            }
                            items(DiscoverSort.entries) { sort ->
                                GlassFilterChip(
                                    label = "Sort: ${sort.label}",
                                    selected = discoverState.sort == sort,
                                    onClick = { onSortChange(sort) }
                                )
                            }
                        }

                        // Row 2: Genre
                        FilterStripLabel("Genre")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(discoverState.availableGenres) { genre ->
                                GlassFilterChip(
                                    label = genre,
                                    selected = discoverState.selectedGenre == genre,
                                    onClick = { onGenreChange(genre) }
                                )
                            }
                        }

                        // Row 3: Language
                        FilterStripLabel("Language")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SUPPORTED_LANGUAGES) { lang ->
                                GlassFilterChip(
                                    label = lang,
                                    selected = discoverState.selectedLanguage == lang,
                                    onClick = { onLanguageChange(lang) }
                                )
                            }
                        }

                        // Row 4: Release Year / Decade
                        FilterStripLabel("Release Year / Decade")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(YEAR_FILTERS) { yr ->
                                GlassFilterChip(
                                    label = yr,
                                    selected = discoverState.selectedYear == yr,
                                    onClick = { onYearChange(yr) }
                                )
                            }
                            item {
                                GlassActionButton(
                                    text = "Reset",
                                    onClick = onResetFilters,
                                    minHeight = 40.dp,
                                    modifier = Modifier.testTag("discover_reset_btn")
                                )
                            }
                        }
                    }
                }
            }

            if (discoverState.isSearching) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = IndigoBright, modifier = Modifier.size(30.dp))
                    }
                }
            }

            if (!discoverState.isSearching && filteredItems.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    FrostedGlassPanel(
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = discoverState.statusNote ?: "No matching titles found",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPure
                            )
                            Text(
                                text = "Try adjusting Genre, Language, Year, or Search filters.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            GlassActionButton(text = "Reset Filters", onClick = onResetFilters, minHeight = 42.dp)
                        }
                    }
                }
            }

            items(filteredItems, key = { "${it.type.apiValue}:${it.id}" }) { media ->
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
private fun FilterStripLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = TabularMonoSmall,
        color = TextMuted
    )
}
