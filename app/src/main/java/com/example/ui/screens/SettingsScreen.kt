package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AddonTestResult
import com.example.data.model.AppSettings
import com.example.data.model.AspectRatioPreset
import com.example.data.model.DecoderPreference
import com.example.data.model.GlassFrostIntensity
import com.example.data.model.HomeLayoutPreset
import com.example.data.model.PlayerOverlayStyle
import com.example.data.model.PosterCardStyle
import com.example.data.model.QualityPreference
import com.example.data.model.SubtitleStylePreset
import com.example.ui.components.FrostedGlassPanel
import com.example.ui.components.GlassActionButton
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.GlassIconButton
import com.example.ui.components.tvGlassFocusable
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GlassBorderDark
import com.example.ui.theme.IncognitoViolet
import com.example.ui.theme.IndigoBright
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianCardBase
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TabularMonoSmall
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPure
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.SettingsSection

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    activeSection: SettingsSection,
    watchHistoryCount: Int,
    metadataTestResult: AddonTestResult,
    streamTestResult: AddonTestResult,
    onSelectSection: (SettingsSection) -> Unit,
    onTestMetadata: (String) -> Unit,
    onTestStream: (String) -> Unit,
    onSaveAddons: (String, String, List<String>) -> Unit,
    onRefreshCatalogs: () -> Unit,
    onSaveHttpProxy: (String) -> Unit,
    onSetIncognito: (Boolean) -> Unit,
    onClearWatchHistory: () -> Unit,
    onUpdateAppearance: (HomeLayoutPreset?, PosterCardStyle?, GlassFrostIntensity?, PlayerOverlayStyle?) -> Unit,
    onUpdatePlayerSettings: (
        QualityPreference?,
        AspectRatioPreset?,
        Int?,
        Boolean?,
        DecoderPreference?,
        Float?,
        Float?,
        SubtitleStylePreset?
    ) -> Unit,
    contentBottomPadding: PaddingValues = PaddingValues(bottom = 24.dp)
) {
    val clipboard = LocalClipboardManager.current

    var metadataInput by remember(settings.metadataManifestUrl) { mutableStateOf(settings.metadataManifestUrl) }
    var streamInput by remember(settings.streamManifestUrl) { mutableStateOf(settings.streamManifestUrl) }
    var newExtraInput by remember { mutableStateOf("") }
    val extraUrls = remember { mutableStateListOf<String>() }
    var proxyInput by remember(settings.httpProxy) { mutableStateOf(settings.httpProxy) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }

    LaunchedEffect(settings.extraStreamManifestUrls) {
        extraUrls.clear()
        extraUrls.addAll(settings.extraStreamManifestUrls)
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            containerColor = ObsidianSurfaceElevated,
            titleContentColor = TextPure,
            textContentColor = TextSecondary,
            title = { Text("Clear Watch History?") },
            text = { Text("Remove all $watchHistoryCount saved Continue Watching entries and resume timestamps?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearHistoryDialog = false
                        onClearWatchHistory()
                    }
                ) {
                    Text("Clear All", color = RoseAlert)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 14.dp,
                bottom = contentBottomPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "settings_header") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPure
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SettingsSection.entries) { section ->
                            val icon = when (section) {
                                SettingsSection.ADDONS -> Icons.Default.Extension
                                SettingsSection.APPEARANCE -> Icons.Default.Palette
                                SettingsSection.PLAYER -> Icons.Default.PlayCircle
                                SettingsSection.PRIVACY -> Icons.Default.Security
                            }
                            GlassFilterChip(
                                label = section.label,
                                leadingIcon = icon,
                                selected = activeSection == section,
                                onClick = { onSelectSection(section) },
                                modifier = Modifier.testTag("settings_tab_${section.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            when (activeSection) {
                SettingsSection.ADDONS -> {
                    item(key = "addons_intro") {
                        if (!settings.hasConfiguredAddons) {
                            FrostedGlassPanel(
                                shape = RoundedCornerShape(18.dp),
                                borderColor = IndigoBright.copy(alpha = 0.55f),
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Welcome to Vesper Cinema",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IndigoBright
                                    )
                                    Text(
                                        text = "No private manifest URLs are preloaded. Paste your Metadata & Catalog addon manifest and your Stream Provider addon manifest below, then tap Save.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    // 1. Metadata & Catalog Addon Manifest URL
                    item(key = "metadata_addon_card") {
                        FrostedGlassPanel(
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "1. Metadata & Catalog Addon Manifest URL",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPure
                                )
                                Text(
                                    text = "Provides Movies & Series catalogs, posters, backdrops, cast, ratings, genres, and episode lists.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                ManifestUrlTextField(
                                    value = metadataInput,
                                    onValueChange = { metadataInput = it },
                                    placeholder = "https://your-metadata-addon/manifest.json",
                                    tag = "metadata_manifest_input"
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GlassActionButton(
                                        text = "Paste",
                                        icon = Icons.Default.ContentPaste,
                                        minHeight = 42.dp,
                                        onClick = {
                                            clipboard.getText()?.text?.trim()?.let { metadataInput = it }
                                        },
                                        modifier = Modifier.testTag("metadata_paste_btn")
                                    )
                                    GlassActionButton(
                                        text = "Test",
                                        icon = Icons.Default.NetworkCheck,
                                        minHeight = 42.dp,
                                        onClick = { onTestMetadata(metadataInput) },
                                        modifier = Modifier.testTag("metadata_test_btn")
                                    )
                                    GlassActionButton(
                                        text = "Save",
                                        icon = Icons.Default.Save,
                                        primary = true,
                                        minHeight = 42.dp,
                                        onClick = { onSaveAddons(metadataInput, streamInput, extraUrls.toList()) },
                                        modifier = Modifier.testTag("metadata_save_btn")
                                    )
                                }
                                AddonTestBadge(metadataTestResult)
                            }
                        }
                    }

                    // 2. Stream Provider Addon Manifest URL
                    item(key = "stream_addon_card") {
                        FrostedGlassPanel(
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "2. Stream Provider Addon Manifest URL",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPure
                                )
                                Text(
                                    text = "Resolves playable movie & episode streams with automatic %3A / raw : fallback, proxy headers, and subtitle discovery.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                ManifestUrlTextField(
                                    value = streamInput,
                                    onValueChange = { streamInput = it },
                                    placeholder = "https://your-stream-addon/manifest.json",
                                    tag = "stream_manifest_input"
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GlassActionButton(
                                        text = "Paste",
                                        icon = Icons.Default.ContentPaste,
                                        minHeight = 42.dp,
                                        onClick = {
                                            clipboard.getText()?.text?.trim()?.let { streamInput = it }
                                        },
                                        modifier = Modifier.testTag("stream_paste_btn")
                                    )
                                    GlassActionButton(
                                        text = "Test",
                                        icon = Icons.Default.NetworkCheck,
                                        minHeight = 42.dp,
                                        onClick = { onTestStream(streamInput) },
                                        modifier = Modifier.testTag("stream_test_btn")
                                    )
                                    GlassActionButton(
                                        text = "Save",
                                        icon = Icons.Default.Save,
                                        primary = true,
                                        minHeight = 42.dp,
                                        onClick = { onSaveAddons(metadataInput, streamInput, extraUrls.toList()) },
                                        modifier = Modifier.testTag("stream_save_btn")
                                    )
                                }
                                AddonTestBadge(streamTestResult)
                            }
                        }
                    }

                    // 3. Optional Extra Stream Addon URLs
                    item(key = "extra_stream_addons") {
                        FrostedGlassPanel(
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Optional Extra Stream Addons",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPure
                                )
                                Text(
                                    text = "Add backup stream providers queried alongside your primary provider for failover.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                ManifestUrlTextField(
                                    value = newExtraInput,
                                    onValueChange = { newExtraInput = it },
                                    placeholder = "https://backup-stream-addon/manifest.json",
                                    tag = "extra_stream_input"
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassActionButton(
                                        text = "Paste",
                                        icon = Icons.Default.ContentPaste,
                                        minHeight = 42.dp,
                                        onClick = {
                                            clipboard.getText()?.text?.trim()?.let { newExtraInput = it }
                                        }
                                    )
                                    GlassActionButton(
                                        text = "Add",
                                        icon = Icons.Default.Add,
                                        primary = true,
                                        minHeight = 42.dp,
                                        onClick = {
                                            val candidate = newExtraInput.trim()
                                            if (candidate.isNotBlank() && candidate !in extraUrls) {
                                                extraUrls.add(candidate)
                                                newExtraInput = ""
                                                onSaveAddons(metadataInput, streamInput, extraUrls.toList())
                                            }
                                        },
                                        modifier = Modifier.testTag("add_extra_stream_btn")
                                    )
                                }
                                extraUrls.forEachIndexed { idx, url ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(ObsidianCardBase, RoundedCornerShape(12.dp))
                                            .border(1.dp, GlassBorderDark, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = url,
                                            style = TabularMonoSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        GlassIconButton(
                                            icon = Icons.Default.Delete,
                                            contentDescription = "Remove extra stream addon",
                                            tint = RoseAlert,
                                            size = 36.dp,
                                            onClick = {
                                                extraUrls.removeAt(idx)
                                                onSaveAddons(metadataInput, streamInput, extraUrls.toList())
                                            }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                GlassActionButton(
                                    text = "Refresh 30m Catalog Cache",
                                    icon = Icons.Default.Refresh,
                                    onClick = onRefreshCatalogs,
                                    minHeight = 44.dp,
                                    modifier = Modifier.testTag("refresh_cache_btn")
                                )
                            }
                        }
                    }
                }

                SettingsSection.APPEARANCE -> {
                    item(key = "home_layout_preset") {
                        FrostedGlassPanel(
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Home Frontend Layout", style = MaterialTheme.typography.titleMedium, color = TextPure)
                                HomeLayoutPreset.entries.forEach { preset ->
                                    val selected = settings.homeLayout == preset
                                    val rowShape = RoundedCornerShape(14.dp)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .tvGlassFocusable(shape = rowShape, focusScale = 1.02f) {
                                                onUpdateAppearance(preset, null, null, null)
                                            }
                                            .background(
                                                if (selected) IndigoPrimary.copy(alpha = 0.24f) else ObsidianCardBase.copy(alpha = 0.72f),
                                                rowShape
                                            )
                                            .border(1.dp, if (selected) IndigoBright else GlassBorderDark, rowShape)
                                            .padding(14.dp)
                                            .testTag("layout_preset_${preset.id}"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(preset.label, style = MaterialTheme.typography.titleSmall, color = TextPure)
                                            Text(preset.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        }
                                        if (selected) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = IndigoBright)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "poster_and_frost") {
                        FrostedGlassPanel(
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text("Poster Card Style", style = MaterialTheme.typography.titleMedium, color = TextPure)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PosterCardStyle.entries.forEach { style ->
                                        GlassFilterChip(
                                            label = style.label,
                                            selected = settings.posterStyle == style,
                                            onClick = { onUpdateAppearance(null, style, null, null) }
                                        )
                                    }
                                }

                                Text("Glass Blur / Frost Intensity", style = MaterialTheme.typography.titleMedium, color = TextPure)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GlassFrostIntensity.entries.forEach { frost ->
                                        GlassFilterChip(
                                            label = frost.label,
                                            selected = settings.frostIntensity == frost,
                                            onClick = { onUpdateAppearance(null, null, frost, null) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSection.PLAYER -> {
                    item(key = "player_overlay_style") {
                        FrostedGlassPanel(
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Player Overlay Style", style = MaterialTheme.typography.titleMedium, color = TextPure)
                                PlayerOverlayStyle.entries.forEach { style ->
                                    val selected = settings.playerOverlayStyle == style
                                    val rowShape = RoundedCornerShape(14.dp)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .tvGlassFocusable(shape = rowShape, focusScale = 1.02f) {
                                                onUpdateAppearance(null, null, null, style)
                                            }
                                            .background(
                                                if (selected) IndigoPrimary.copy(alpha = 0.24f) else ObsidianCardBase.copy(alpha = 0.72f),
                                                rowShape
                                            )
                                            .border(1.dp, if (selected) IndigoBright else GlassBorderDark, rowShape)
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(style.label, style = MaterialTheme.typography.titleSmall, color = TextPure)
                                            Text(style.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        }
                                        if (selected) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = IndigoBright)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "player_defaults") {
                        FrostedGlassPanel(
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text("Default Quality Preference", style = MaterialTheme.typography.titleMedium, color = TextPure)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    QualityPreference.entries.forEach { q ->
                                        GlassFilterChip(
                                            label = q.label,
                                            selected = settings.defaultQuality == q,
                                            onClick = { onUpdatePlayerSettings(q, null, null, null, null, null, null, null) }
                                        )
                                    }
                                }

                                Text("Default Aspect Ratio", style = MaterialTheme.typography.titleMedium, color = TextPure)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AspectRatioPreset.entries.forEach { ar ->
                                        GlassFilterChip(
                                            label = ar.label,
                                            selected = settings.defaultAspectRatio == ar,
                                            onClick = { onUpdatePlayerSettings(null, ar, null, null, null, null, null, null) }
                                        )
                                    }
                                }

                                Text("Auto-Hide Controls Timeout", style = MaterialTheme.typography.titleMedium, color = TextPure)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(3, 5, 8).forEach { sec ->
                                        GlassFilterChip(
                                            label = "${sec}s",
                                            selected = settings.autoHideSeconds == sec,
                                            onClick = { onUpdatePlayerSettings(null, null, sec, null, null, null, null, null) }
                                        )
                                    }
                                }

                                Text("Video Decoder Preference", style = MaterialTheme.typography.titleMedium, color = TextPure)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DecoderPreference.entries.forEach { dec ->
                                        GlassFilterChip(
                                            label = dec.label,
                                            selected = settings.decoderPreference == dec,
                                            onClick = { onUpdatePlayerSettings(null, null, null, null, dec, null, null, null) }
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Auto-Play Next Episode", style = MaterialTheme.typography.titleSmall, color = TextPure)
                                        Text("Show countdown overlay and start next episode automatically", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    Switch(
                                        checked = settings.autoPlayNextEpisode,
                                        onCheckedChange = {
                                            onUpdatePlayerSettings(null, null, null, it, null, null, null, null)
                                        },
                                        colors = SwitchDefaults.colors(checkedTrackColor = IndigoPrimary)
                                    )
                                }
                            }
                        }
                    }

                    item(key = "subtitle_presets") {
                        FrostedGlassPanel(
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Subtitle Appearance", style = MaterialTheme.typography.titleMedium, color = TextPure)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SubtitleStylePreset.entries.forEach { preset ->
                                        GlassFilterChip(
                                            label = preset.label,
                                            selected = settings.subtitlePreset == preset,
                                            onClick = {
                                                onUpdatePlayerSettings(null, null, null, null, null, null, null, preset)
                                            }
                                        )
                                    }
                                }
                                Text(
                                    text = "Font Size: ${(settings.subtitleFontScale * 100).toInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Slider(
                                    value = settings.subtitleFontScale,
                                    onValueChange = {
                                        onUpdatePlayerSettings(null, null, null, null, null, it, null, null)
                                    },
                                    valueRange = 0.75f..1.65f,
                                    colors = SliderDefaults.colors(thumbColor = TextPure, activeTrackColor = IndigoBright)
                                )
                                Text(
                                    text = "Background Opacity: ${(settings.subtitleBgOpacity * 100).toInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Slider(
                                    value = settings.subtitleBgOpacity,
                                    onValueChange = {
                                        onUpdatePlayerSettings(null, null, null, null, null, null, it, null)
                                    },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(thumbColor = TextPure, activeTrackColor = IndigoBright)
                                )
                            }
                        }
                    }
                }

                SettingsSection.PRIVACY -> {
                    item(key = "privacy_incognito") {
                        FrostedGlassPanel(
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                                            Text("Incognito Mode", style = MaterialTheme.typography.titleMedium, color = TextPure)
                                            Text(
                                                text = "When enabled, nothing you watch is saved to Continue Watching or Watch History.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = settings.incognitoMode,
                                        onCheckedChange = onSetIncognito,
                                        colors = SwitchDefaults.colors(checkedTrackColor = IncognitoViolet),
                                        modifier = Modifier.testTag("settings_incognito_switch")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Watch History", style = MaterialTheme.typography.titleMedium, color = TextPure)
                                        Text(
                                            text = "$watchHistoryCount items currently stored locally in DataStore",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    GlassActionButton(
                                        text = "Clear History",
                                        icon = Icons.Default.DeleteSweep,
                                        onClick = { showClearHistoryDialog = true },
                                        minHeight = 42.dp,
                                        modifier = Modifier.testTag("settings_clear_history_btn")
                                    )
                                }
                            }
                        }
                    }

                    item(key = "network_proxy") {
                        FrostedGlassPanel(
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Optional HTTP Proxy", style = MaterialTheme.typography.titleMedium, color = TextPure)
                                Text(
                                    text = "Route addon metadata, stream manifests, and Media3 ExoPlayer segments through an HTTP proxy (host:port).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                ManifestUrlTextField(
                                    value = proxyInput,
                                    onValueChange = { proxyInput = it },
                                    placeholder = "127.0.0.1:8080",
                                    tag = "http_proxy_input"
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassActionButton(
                                        text = "Save Proxy",
                                        icon = Icons.Default.Save,
                                        primary = true,
                                        minHeight = 42.dp,
                                        onClick = { onSaveHttpProxy(proxyInput) },
                                        modifier = Modifier.testTag("save_proxy_btn")
                                    )
                                    if (proxyInput.isNotBlank()) {
                                        GlassActionButton(
                                            text = "Clear",
                                            minHeight = 42.dp,
                                            onClick = {
                                                proxyInput = ""
                                                onSaveHttpProxy("")
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ManifestUrlTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    tag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = TextMuted) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = IndigoBright,
            unfocusedBorderColor = GlassBorderDark,
            focusedContainerColor = ObsidianSurface.copy(alpha = 0.8f),
            unfocusedContainerColor = ObsidianSurface.copy(alpha = 0.55f),
            focusedTextColor = TextPure,
            unfocusedTextColor = TextPure
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    )
}

@Composable
private fun AddonTestBadge(result: AddonTestResult) {
    if (!result.isTesting && result.message.isBlank()) return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianCardBase.copy(alpha = 0.72f), RoundedCornerShape(10.dp))
            .border(
                1.dp,
                when (result.success) {
                    true -> EmeraldLive.copy(alpha = 0.55f)
                    false -> RoseAlert.copy(alpha = 0.55f)
                    null -> IndigoBright.copy(alpha = 0.4f)
                },
                RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        when {
            result.isTesting -> CircularProgressIndicator(
                color = IndigoBright,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp)
            )
            result.success == true -> Icon(
                Icons.Default.CheckCircle,
                contentDescription = "Success",
                tint = EmeraldLive,
                modifier = Modifier.size(18.dp)
            )
            else -> Icon(
                Icons.Default.Error,
                contentDescription = "Error",
                tint = RoseAlert,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = result.message,
            style = MaterialTheme.typography.bodySmall,
            color = TextPure
        )
    }
}
