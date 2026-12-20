package com.dhunplay.app.feature.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhunplay.app.BuildConfig
import com.dhunplay.app.core.designsystem.DhunCard
import com.dhunplay.app.core.designsystem.DhunColors
import com.dhunplay.app.core.designsystem.DhunSpacing
import com.dhunplay.app.core.designsystem.ProviderBadge
import com.dhunplay.app.core.designsystem.dhunTextFieldColors
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.domain.model.ThemeMode

@Composable
fun SettingsScreen(
    hasAudioPermission: Boolean,
    onRequestAudioPermission: () -> Unit,
    onNavigateToYouTubeHub: () -> Unit,
    onNavigateToSpotifyHub: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var editingKeyType by remember { mutableStateOf<ProviderType?>(null) }
    var showThemeDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = DhunSpacing.ScreenHorizontal,
            end = DhunSpacing.ScreenHorizontal,
            top = 18.dp,
            bottom = 160.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Settings", style = MaterialTheme.typography.headlineMedium, color = DhunColors.TextPrimary)
                Text("Appearance, provider connections, playback & privacy", style = MaterialTheme.typography.bodyMedium, color = DhunColors.TextSecondary)
            }
        }

        // Appearance
        item {
            SettingsGroupTitle("Appearance")
            DhunCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsActionRow(
                        title = "Theme",
                        subtitle = state.prefs.themeMode.displayName,
                        onClick = { showThemeDialog = true }
                    )
                    HorizontalDivider(color = DhunColors.BorderSubtle)
                    SettingsSwitchRow(
                        title = "Provider accent glow",
                        subtitle = "Tint player & previews using the active provider color",
                        checked = state.prefs.dynamicAccents,
                        onCheckedChange = viewModel::setDynamicAccents
                    )
                    HorizontalDivider(color = DhunColors.BorderSubtle)
                    SettingsSwitchRow(
                        title = "Reduced animations",
                        subtitle = "Prefer subtle transitions across screens",
                        checked = state.prefs.reducedAnimations,
                        onCheckedChange = viewModel::setReducedAnimations
                    )
                }
            }
        }

        // Provider Connections & API Credentials
        item {
            SettingsGroupTitle("Providers & Integrations")
            DhunCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsProviderRow(
                        provider = ProviderType.YOUTUBE,
                        status = if (state.youTubeKeyConfigured) "Data API key configured" else "oEmbed preview active (API key optional)",
                        onConfigure = { editingKeyType = ProviderType.YOUTUBE },
                        onOpenHub = onNavigateToYouTubeHub
                    )
                    HorizontalDivider(color = DhunColors.BorderSubtle)
                    SettingsProviderRow(
                        provider = ProviderType.SPOTIFY,
                        status = when {
                            state.isSpotifyConnected -> "Account connected via OAuth 2.0 (PKCE)"
                            state.spotifyClientIdConfigured -> "Client ID ready — tap to connect"
                            else -> "oEmbed preview active (Client ID optional)"
                        },
                        onConfigure = { editingKeyType = ProviderType.SPOTIFY },
                        onOpenHub = {
                            if (state.spotifyClientIdConfigured && !state.isSpotifyConnected) {
                                viewModel.connectSpotify().onFailure {
                                    Toast.makeText(context, it.message, Toast.LENGTH_LONG).show()
                                }
                            } else {
                                onNavigateToSpotifyHub()
                            }
                        }
                    )
                    HorizontalDivider(color = DhunColors.BorderSubtle)
                    SettingsProviderRow(
                        provider = ProviderType.SOUNDCLOUD,
                        status = if (state.soundCloudKeyConfigured) "Client ID stored encrypted" else "oEmbed preview active",
                        onConfigure = { editingKeyType = ProviderType.SOUNDCLOUD },
                        onOpenHub = { editingKeyType = ProviderType.SOUNDCLOUD }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Credentials entered here are encrypted via Android Keystore (AES-256-GCM). Spotify redirect URI: ${state.spotifyRedirectUri}",
                style = MaterialTheme.typography.labelSmall,
                color = DhunColors.TextMuted
            )
        }

        // Playback Preferences
        item {
            SettingsGroupTitle("Playback")
            DhunCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSwitchRow(
                        title = "Auto-play next local track",
                        subtitle = "Continue smoothly through your playback queue",
                        checked = state.prefs.autoPlayNext,
                        onCheckedChange = viewModel::setAutoPlayNext
                    )
                    HorizontalDivider(color = DhunColors.BorderSubtle)
                    SettingsSwitchRow(
                        title = "Media notifications",
                        subtitle = "Show playback controls in notification shade & lock screen",
                        checked = state.prefs.mediaNotificationsEnabled,
                        onCheckedChange = viewModel::setNotificationsEnabled
                    )
                    HorizontalDivider(color = DhunColors.BorderSubtle)
                    SettingsSwitchRow(
                        title = "Clear queue on exit",
                        subtitle = "Reset active queue when DhunPlay is closed",
                        checked = state.prefs.clearQueueOnExit,
                        onCheckedChange = viewModel::setClearQueueOnExit
                    )
                }
            }
        }

        // Permissions
        item {
            SettingsGroupTitle("Permissions")
            DhunCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsActionRow(
                        title = "Local Audio Access",
                        subtitle = if (hasAudioPermission) "Granted — device songs available" else "Not granted — tap to request",
                        trailing = {
                            if (hasAudioPermission) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = DhunColors.Success, modifier = Modifier.size(20.dp))
                            } else {
                                Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = DhunColors.TextMuted)
                            }
                        },
                        onClick = onRequestAudioPermission
                    )
                    HorizontalDivider(color = DhunColors.BorderSubtle)
                    SettingsActionRow(
                        title = "System App Settings",
                        subtitle = "Manage notifications, audio & default link opening",
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            context.startActivity(intent)
                        }
                    )
                }
            }
        }

        // Privacy & Data
        item {
            SettingsGroupTitle("Privacy & Data")
            DhunCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsActionRow(
                        title = "Clipboard privacy",
                        subtitle = "DhunPlay only reads your clipboard when you tap Paste. Nothing is uploaded automatically.",
                        onClick = {}
                    )
                    HorizontalDivider(color = DhunColors.BorderSubtle)
                    SettingsActionRow(
                        title = "Clear listening history",
                        subtitle = "Remove all recorded playback & external-open history",
                        trailing = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = DhunColors.TextMuted) },
                        onClick = {
                            viewModel.clearHistory()
                            Toast.makeText(context, "Listening history cleared", Toast.LENGTH_SHORT).show()
                        }
                    )
                    HorizontalDivider(color = DhunColors.BorderSubtle)
                    SettingsActionRow(
                        title = "Clear recent links & searches",
                        subtitle = "Remove saved URL previews and search queries",
                        trailing = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = DhunColors.TextMuted) },
                        onClick = {
                            viewModel.clearRecentLinks()
                            viewModel.clearRecentSearches()
                            Toast.makeText(context, "Links and searches cleared", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }

        // About
        item {
            SettingsGroupTitle("About DhunPlay")
            DhunCard {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("DhunPlay v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium, color = DhunColors.TextPrimary)
                    Text("All Your Music. One Experience.", style = MaterialTheme.typography.bodySmall, color = DhunColors.VioletBright)
                    Text(
                        "Built natively with Kotlin, Jetpack Compose, Material 3, Hilt, Room, DataStore, and AndroidX Media3. Honors provider rules: no ad blocking, no protected audio extraction, and no fake streams.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DhunColors.TextSecondary
                    )
                    TextButton(onClick = viewModel::resetOnboarding, modifier = Modifier.align(Alignment.End)) {
                        Text("Replay Onboarding", color = DhunColors.VioletBright)
                    }
                }
            }
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = DhunColors.SurfaceElevated,
            title = { Text("Choose Theme", color = DhunColors.TextPrimary) },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setThemeMode(mode)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = state.prefs.themeMode == mode,
                                onClick = {
                                    viewModel.setThemeMode(mode)
                                    showThemeDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = DhunColors.VioletPrimary)
                            )
                            Text(mode.displayName, color = DhunColors.TextPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Close", color = DhunColors.VioletBright)
                }
            }
        )
    }

    editingKeyType?.let { provider ->
        ApiKeyConfigDialog(
            provider = provider,
            onDismiss = { editingKeyType = null },
            onSave = { value ->
                when (provider) {
                    ProviderType.YOUTUBE -> viewModel.saveYouTubeApiKey(value)
                    ProviderType.SPOTIFY -> viewModel.saveSpotifyClientId(value)
                    ProviderType.SOUNDCLOUD -> viewModel.saveSoundCloudClientId(value)
                    else -> Unit
                }
                editingKeyType = null
                Toast.makeText(context, "${provider.displayName} credential updated securely", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun SettingsGroupTitle(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = DhunColors.VioletBright,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = {
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = DhunColors.TextMuted)
    }
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = DhunColors.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary)
        }
        trailing?.invoke()
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = DhunColors.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = DhunColors.VioletPrimary,
                uncheckedThumbColor = DhunColors.TextMuted,
                uncheckedTrackColor = DhunColors.SurfaceElevated
            )
        )
    }
}

@Composable
private fun SettingsProviderRow(
    provider: ProviderType,
    status: String,
    onConfigure: () -> Unit,
    onOpenHub: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenHub)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ProviderBadge(provider, compact = true)
            Text(status, style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary)
        }
        TextButton(onClick = onConfigure) {
            Icon(Icons.Outlined.Key, contentDescription = null, tint = DhunColors.VioletBright, modifier = Modifier.size(16.dp))
            Text(" Key", color = DhunColors.VioletBright)
        }
    }
}

@Composable
private fun ApiKeyConfigDialog(
    provider: ProviderType,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var value by remember { mutableStateOf("") }
    val label = when (provider) {
        ProviderType.YOUTUBE -> "YouTube Data API v3 Key"
        ProviderType.SPOTIFY -> "Spotify Client ID (PKCE)"
        ProviderType.SOUNDCLOUD -> "SoundCloud Client ID"
        else -> "API Key"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DhunColors.SurfaceElevated,
        title = { Text("Configure ${provider.displayName}", color = DhunColors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Stored encrypted using Android Keystore AES-256-GCM. Leave blank to clear override and fall back to build configuration.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DhunColors.TextSecondary
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    placeholder = { Text(label) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = dhunTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(value) }) {
                Text("Save", color = DhunColors.VioletBright)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = DhunColors.TextSecondary)
            }
        }
    )
}
