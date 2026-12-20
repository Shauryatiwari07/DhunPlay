package com.dhunplay.app.feature.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhunplay.app.BuildConfig
import com.dhunplay.app.core.common.ExternalAppLauncher
import com.dhunplay.app.core.designsystem.DhunCard
import com.dhunplay.app.core.designsystem.DhunColors
import com.dhunplay.app.core.designsystem.DhunSpacing
import com.dhunplay.app.core.designsystem.LocalDhunAccent
import com.dhunplay.app.core.designsystem.ProviderBadge
import com.dhunplay.app.domain.model.AccentPalette
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.domain.model.ThemeMode
import com.dhunplay.app.domain.model.UiDensity
import java.util.Locale

/**
 * Single comprehensive Settings destination reached from the top app bar.
 * - Zero developer API-key inputs for regular users
 * - Every switch & control is genuinely wired to runtime behavior
 */
@Composable
fun SettingsScreen(
    hasAudioPermission: Boolean,
    onBack: () -> Unit,
    onRequestAudioPermission: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val accent = LocalDhunAccent.current

    var showThemeDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showDensityDialog by remember { mutableStateOf(false) }
    var showHomeSectionsDialog by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var showLicencesDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = DhunColors.TextPrimary)
            }
            Text("Settings", style = MaterialTheme.typography.titleLarge, color = DhunColors.TextPrimary)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = DhunSpacing.ScreenHorizontal,
                end = DhunSpacing.ScreenHorizontal,
                top = 4.dp,
                bottom = 148.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Appearance
            item {
                SectionLabel("Appearance")
                DhunCard {
                    Column {
                        ActionRow("Theme", state.prefs.themeMode.displayName) { showThemeDialog = true }
                        RowDivider()
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text("Accent color", style = MaterialTheme.typography.titleSmall, color = DhunColors.TextPrimary)
                            Row(
                                modifier = Modifier.padding(top = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AccentPalette.entries.forEach { palette ->
                                    val selected = state.prefs.accentPalette == palette
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color(palette.primaryHex))
                                            .border(
                                                width = if (selected) 2.5.dp else 0.dp,
                                                color = if (selected) Color.White else Color.Transparent,
                                                shape = CircleShape
                                            )
                                            .clickable { viewModel.setAccentPalette(palette) }
                                    )
                                }
                            }
                        }
                        RowDivider()
                        SwitchRow(
                            title = "Dynamic artwork colors",
                            subtitle = "Adapt player & mini-player accents to active source",
                            checked = state.prefs.dynamicArtworkColors,
                            onCheckedChange = viewModel::setDynamicArtworkColors
                        )
                        RowDivider()
                        ActionRow("Interface density", state.prefs.uiDensity.displayName) { showDensityDialog = true }
                    }
                }
            }

            // Playback (100% wired to ExoPlayer + PlaybackService!)
            item {
                SectionLabel("Playback")
                DhunCard {
                    Column {
                        ActionRow("Default playback speed", "${state.prefs.defaultPlaybackSpeed}x") { showSpeedDialog = true }
                        RowDivider()
                        SwitchRow(
                            title = "Resume playback",
                            subtitle = "Show Continue Listening at your last saved position",
                            checked = state.prefs.resumePlayback,
                            onCheckedChange = viewModel::setResumePlayback
                        )
                        RowDivider()
                        SwitchRow(
                            title = "Autoplay next",
                            subtitle = "Advance automatically through the playback queue",
                            checked = state.prefs.autoPlayNext,
                            onCheckedChange = viewModel::setAutoPlayNext
                        )
                        RowDivider()
                        SwitchRow(
                            title = "Skip silence",
                            subtitle = "Trim silent gaps in local audio tracks",
                            checked = state.prefs.skipSilenceEnabled,
                            onCheckedChange = viewModel::setSkipSilence
                        )
                        RowDivider()
                        SwitchRow(
                            title = "Pause on headphone disconnect",
                            subtitle = "Automatically pause when audio output unplugs",
                            checked = state.prefs.pauseOnHeadphoneDisconnect,
                            onCheckedChange = viewModel::setPauseOnHeadphoneDisconnect
                        )
                        RowDivider()
                        SwitchRow(
                            title = "Clear queue on exit",
                            subtitle = "Reset playback queue when swiped from recents",
                            checked = state.prefs.clearQueueOnExit,
                            onCheckedChange = viewModel::setClearQueueOnExit
                        )
                    }
                }
            }

            // Audio Effects (Real Android AudioFX attached to ExoPlayer session)
            item {
                SectionLabel("Audio Effects")
                DhunCard {
                    val fx = state.audioEffects
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!fx.isAttachedToSession) {
                            Text(
                                "Start playing a local audio track to attach the device Equalizer, Bass Boost, and Virtualizer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DhunColors.TextSecondary
                            )
                        } else {
                            if (fx.isEqualizerSupported) {
                                Text("Equalizer preset", style = MaterialTheme.typography.titleSmall)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(
                                            selected = fx.currentPresetIndex < 0,
                                            onClick = { viewModel.setEqPreset(-1) },
                                            label = { Text("Flat") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = accent.primary,
                                                selectedLabelColor = Color.White,
                                                containerColor = DhunColors.SurfaceElevated
                                            ),
                                            border = null
                                        )
                                    }
                                    itemsIndexed(fx.presetNames) { idx, name ->
                                        FilterChip(
                                            selected = fx.currentPresetIndex == idx,
                                            onClick = { viewModel.setEqPreset(idx) },
                                            label = { Text(name) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = accent.primary,
                                                selectedLabelColor = Color.White,
                                                containerColor = DhunColors.SurfaceElevated
                                            ),
                                            border = null
                                        )
                                    }
                                }
                            } else {
                                Text("Equalizer not exposed by this device.", style = MaterialTheme.typography.bodySmall, color = DhunColors.TextMuted)
                            }

                            if (fx.isBassBoostSupported) {
                                Column {
                                    Text("Bass boost (${fx.bassBoostStrength / 10}%)", style = MaterialTheme.typography.titleSmall)
                                    Slider(
                                        value = fx.bassBoostStrength.toFloat(),
                                        onValueChange = { viewModel.setBassBoost(it.toInt()) },
                                        valueRange = 0f..1000f,
                                        colors = SliderDefaults.colors(thumbColor = accent.light, activeTrackColor = accent.primary)
                                    )
                                }
                            }

                            if (fx.isVirtualizerSupported) {
                                Column {
                                    Text("Virtualizer (${fx.virtualizerStrength / 10}%)", style = MaterialTheme.typography.titleSmall)
                                    Slider(
                                        value = fx.virtualizerStrength.toFloat(),
                                        onValueChange = { viewModel.setVirtualizer(it.toInt()) },
                                        valueRange = 0f..1000f,
                                        colors = SliderDefaults.colors(thumbColor = accent.light, activeTrackColor = accent.primary)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Library & Storage
            item {
                SectionLabel("Library & Storage")
                DhunCard {
                    Column {
                        ActionRow("Customize Home sections", "Choose which feeds appear on Home") {
                            showHomeSectionsDialog = true
                        }
                        RowDivider()
                        ActionRow(
                            "Local device audio",
                            "${state.storage.localTrackCount} tracks · ${formatBytes(state.storage.localTotalBytes)}",
                            trailing = null
                        ) {}
                        RowDivider()
                        ActionRow(
                            "Artwork & app cache",
                            formatBytes(state.storage.cacheBytes),
                            trailing = {
                                TextButton(onClick = {
                                    viewModel.clearCache()
                                    Toast.makeText(context, "Cache cleared", Toast.LENGTH_SHORT).show()
                                }) {
                                    Text("Clear", color = accent.light)
                                }
                            }
                        ) {}
                        RowDivider()
                        ActionRow(
                            "Clear listening history",
                            "Remove recorded playback & opened links",
                            trailing = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = DhunColors.TextMuted) }
                        ) {
                            viewModel.clearHistory()
                            Toast.makeText(context, "History cleared", Toast.LENGTH_SHORT).show()
                        }
                        RowDivider()
                        ActionRow(
                            "Clear recent links & searches",
                            "Reset resolved link history and search queries",
                            trailing = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = DhunColors.TextMuted) }
                        ) {
                            viewModel.clearRecentLinks()
                            viewModel.clearRecentSearches()
                            Toast.makeText(context, "Links & searches cleared", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }

            // Integrations (NO API-key input fields for normal users!)
            item {
                SectionLabel("Integrations")
                DhunCard {
                    Column {
                        ProviderStatusRow(
                            provider = ProviderType.YOUTUBE,
                            status = if (state.isYouTubeConfigured) {
                                "Discovery & link previews available"
                            } else {
                                "Link previews available · Discovery not configured in this build"
                            }
                        )
                        RowDivider()
                        ProviderStatusRow(
                            provider = ProviderType.SPOTIFY,
                            status = when {
                                state.isSpotifyConnected -> "Account connected"
                                state.isSpotifyConfigured -> "Not connected — tap to sign in"
                                else -> "Link previews available · Account sign-in not configured in this build"
                            },
                            actionLabel = when {
                                state.isSpotifyConnected -> "Disconnect"
                                state.isSpotifyConfigured -> "Connect"
                                else -> null
                            },
                            onAction = when {
                                state.isSpotifyConnected -> ({ viewModel.disconnectSpotify() })
                                state.isSpotifyConfigured -> ({
                                    viewModel.connectSpotify().onFailure {
                                        Toast.makeText(context, it.message, Toast.LENGTH_LONG).show()
                                    }
                                })
                                else -> null
                            }
                        )
                        RowDivider()
                        ProviderStatusRow(
                            provider = ProviderType.SOUNDCLOUD,
                            status = "Link previews available · Playback opens in SoundCloud"
                        )
                    }
                }
            }

            // Privacy
            item {
                SectionLabel("Privacy")
                DhunCard {
                    Column {
                        ActionRow(
                            "Clipboard behavior",
                            "Read only when you tap Paste in Link Player",
                            trailing = null
                        ) {}
                        RowDivider()
                        ActionRow(
                            "Local audio permission",
                            if (hasAudioPermission) "Granted" else "Tap to grant permission",
                            trailing = {
                                if (hasAudioPermission) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = DhunColors.Success, modifier = Modifier.size(20.dp))
                                } else {
                                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = DhunColors.TextMuted)
                                }
                            }
                        ) { onRequestAudioPermission() }
                        RowDivider()
                        ActionRow("System app settings", "Notifications, permissions & default links") {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            context.startActivity(intent)
                        }
                        RowDivider()
                        ActionRow(
                            "Clear all app data",
                            "Delete playlists, likes, history, links & preferences",
                            trailing = { Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = DhunColors.Error) }
                        ) { showClearAllDialog = true }
                    }
                }
            }

            // About
            item {
                SectionLabel("About")
                DhunCard {
                    Column {
                        ActionRow("Version", "${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})", trailing = null) {}
                        RowDivider()
                        ActionRow("GitHub repository", "Shauryatiwari07/DhunPlay") {
                            ExternalAppLauncher.openUrl(context, "https://github.com/Shauryatiwari07/DhunPlay")
                        }
                        RowDivider()
                        ActionRow("Open-source licences", "Kotlin, Compose, Media3, Room, Hilt, Coil, Retrofit") {
                            showLicencesDialog = true
                        }
                        RowDivider()
                        ActionRow("Replay onboarding", "Show welcome guide on next launch") {
                            viewModel.resetOnboarding()
                            Toast.makeText(context, "Onboarding reset", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    if (showThemeDialog) {
        RadioOptionDialog(
            title = "Theme",
            options = ThemeMode.entries,
            selected = state.prefs.themeMode,
            label = { it.displayName },
            onSelect = {
                viewModel.setThemeMode(it)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showDensityDialog) {
        RadioOptionDialog(
            title = "Interface density",
            options = UiDensity.entries,
            selected = state.prefs.uiDensity,
            label = { it.displayName },
            onSelect = {
                viewModel.setUiDensity(it)
                showDensityDialog = false
            },
            onDismiss = { showDensityDialog = false }
        )
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        RadioOptionDialog(
            title = "Default playback speed",
            options = speeds,
            selected = state.prefs.defaultPlaybackSpeed,
            label = { "${it}x" },
            onSelect = {
                viewModel.setDefaultSpeed(it)
                showSpeedDialog = false
            },
            onDismiss = { showSpeedDialog = false }
        )
    }

    if (showHomeSectionsDialog) {
        val sections = state.prefs.homeSections
        AlertDialog(
            onDismissRequest = { showHomeSectionsDialog = false },
            containerColor = DhunColors.SurfaceElevated,
            title = { Text("Home sections", color = DhunColors.TextPrimary) },
            text = {
                Column {
                    SwitchRow("Continue Listening", "", sections.showContinueListening) { v ->
                        viewModel.updateHomeSections { it.copy(showContinueListening = v) }
                    }
                    SwitchRow("Recently Played", "", sections.showRecentlyPlayed) { v ->
                        viewModel.updateHomeSections { it.copy(showRecentlyPlayed = v) }
                    }
                    SwitchRow("Popular Music", "", sections.showDiscovery) { v ->
                        viewModel.updateHomeSections { it.copy(showDiscovery = v) }
                    }
                    SwitchRow("On This Device", "", sections.showDeviceMusic) { v ->
                        viewModel.updateHomeSections { it.copy(showDeviceMusic = v) }
                    }
                    SwitchRow("Recent Links", "", sections.showRecentLinks) { v ->
                        viewModel.updateHomeSections { it.copy(showRecentLinks = v) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHomeSectionsDialog = false }) {
                    Text("Done", color = accent.light)
                }
            }
        )
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            containerColor = DhunColors.SurfaceElevated,
            title = { Text("Clear all app data?", color = DhunColors.TextPrimary) },
            text = {
                Text(
                    "This deletes all playlists, favourites, listening history, saved links, caches, and signs out of connected accounts. Your device audio files are untouched.",
                    color = DhunColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAllAppData()
                    showClearAllDialog = false
                    Toast.makeText(context, "App data cleared", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Clear All", color = DhunColors.Error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text("Cancel", color = DhunColors.TextSecondary)
                }
            }
        )
    }

    if (showLicencesDialog) {
        AlertDialog(
            onDismissRequest = { showLicencesDialog = false },
            containerColor = DhunColors.SurfaceElevated,
            title = { Text("Open-source licences", color = DhunColors.TextPrimary) },
            text = {
                Text(
                    "DhunPlay uses:\n• Kotlin & Coroutines (Apache 2.0)\n• Jetpack Compose & Material 3 (Apache 2.0)\n• AndroidX Media3 / ExoPlayer (Apache 2.0)\n• Room & DataStore (Apache 2.0)\n• Hilt / Dagger (Apache 2.0)\n• Retrofit & OkHttp (Apache 2.0)\n• Coil Image Loader (Apache 2.0)\n\nDesign inspired by Spotify and NewPipe. No GPL-licensed NewPipe extraction source code is bundled in this build.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DhunColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicencesDialog = false }) {
                    Text("Close", color = accent.light)
                }
            }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = DhunColors.TextMuted,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun RowDivider() {
    HorizontalDivider(color = DhunColors.BorderSubtle, modifier = Modifier.padding(horizontal = 16.dp))
}

@Composable
private fun ActionRow(
    title: String,
    subtitle: String,
    trailing: (@Composable () -> Unit)? = {
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = DhunColors.TextMuted, modifier = Modifier.size(18.dp))
    },
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = DhunColors.TextPrimary)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary)
            }
        }
        trailing?.invoke()
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val accent = LocalDhunAccent.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = DhunColors.TextPrimary)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent.primary,
                uncheckedThumbColor = DhunColors.TextMuted,
                uncheckedTrackColor = DhunColors.SurfaceElevated
            )
        )
    }
}

@Composable
private fun ProviderStatusRow(
    provider: ProviderType,
    status: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ProviderBadge(provider, compact = true)
            Text(status, style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary)
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = if (actionLabel == "Disconnect") DhunColors.Error else LocalDhunAccent.current.light)
            }
        }
    }
}

@Composable
private fun <T> RadioOptionDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalDhunAccent.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DhunColors.SurfaceElevated,
        title = { Text(title, color = DhunColors.TextPrimary) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = option == selected,
                            onClick = { onSelect(option) },
                            colors = RadioButtonDefaults.colors(selectedColor = accent.primary)
                        )
                        Text(label(option), color = DhunColors.TextPrimary)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = accent.light)
            }
        }
    )
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.US, "%.1f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.1f MB", mb)
    }
}
