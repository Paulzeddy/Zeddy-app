package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.PlayerAvatars
import com.example.ui.theme.AppThemeCatalog
import com.example.ui.theme.SuccessGreen
import com.example.util.ApkShareHelper
import com.example.util.ArcadeMusicPlaylist
import com.example.util.ArcadeSoundEngine
import com.example.viewmodel.ArcadeUiState
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    uiState: ArcadeUiState,
    onUpdateName: (String) -> Unit,
    onUpdateAvatar: (Int) -> Unit,
    onUpdateTheme: (Int) -> Unit,
    onUpdateHaptics: (Boolean) -> Unit,
    onUpdateSound: (Boolean) -> Unit,
    onUpdateMusic: (Boolean) -> Unit,
    onUpdateMusicPlaylistMode: (Int) -> Unit,
    onUpdateOnlineRadio: (Boolean) -> Unit,
    onExportProgress: suspend (Uri) -> Result<Unit>,
    onImportProgress: suspend (Uri) -> Result<Int>,
    onResetStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nowPlaying by ArcadeMusicPlaylist.nowPlayingTitle.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var nameInput by remember(uiState.profile.playerName) { mutableStateOf(uiState.profile.playerName) }
    var showResetDialog by remember { mutableStateOf(false) }
    var isPreparingShare by remember { mutableStateOf(false) }
    var isTransferringBackup by remember { mutableStateOf(false) }
    val playerLevel = (uiState.profile.totalXp / 250) + 1

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            isTransferringBackup = true
            scope.launch {
                val result = onExportProgress(uri)
                isTransferringBackup = false
                val msg = if (result.isSuccess) {
                    context.getString(R.string.backup_export_success)
                } else {
                    context.getString(R.string.backup_export_error)
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isTransferringBackup = true
            scope.launch {
                val result = onImportProgress(uri)
                isTransferringBackup = false
                val msg = result.fold(
                    onSuccess = { count ->
                        context.getString(R.string.backup_import_success, count)
                    },
                    onFailure = {
                        context.getString(R.string.backup_import_error)
                    }
                )
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Customize your profile, unlockable avatars, audio, offline backups, and APK sharing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Player Profile Name & Unlockable Avatars
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PlayerAvatarBadge(avatarIndex = uiState.profile.avatarIndex, size = 50.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Local Player Profile", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${uiState.profile.activePlayerTitle} • Lv $playerLevel • ${uiState.profile.arcadeCoins} 🪙",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it.take(24) },
                            label = { Text("Display Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_name_input")
                        )
                        Button(
                            onClick = {
                                ArcadeSoundEngine.playTap()
                                onUpdateName(nameInput)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("settings_save_name")
                        ) {
                            Text("Save")
                        }
                    }

                    HorizontalDivider()

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Unlockable Arcade Avatars", style = MaterialTheme.typography.titleSmall)
                        PlayerAvatars.options.chunked(4).forEach { rowOptions ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowOptions.forEach { option ->
                                    val unlocked = playerLevel >= option.unlockLevel
                                    val selected = uiState.profile.avatarIndex == option.index
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                                else Color.Transparent
                                            )
                                            .clickable(enabled = unlocked) {
                                                ArcadeSoundEngine.playTap()
                                                onUpdateAvatar(option.index)
                                            }
                                            .padding(vertical = 8.dp, horizontal = 4.dp)
                                            .testTag("avatar_option_${option.index}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            PlayerAvatarBadge(
                                                avatarIndex = option.index,
                                                size = 48.dp,
                                                borderColor = if (selected) MaterialTheme.colorScheme.primary else null,
                                                modifier = Modifier.alpha(if (unlocked) 1f else 0.35f)
                                            )
                                            if (!unlocked) {
                                                Icon(
                                                    Icons.Rounded.Lock,
                                                    contentDescription = "Locked until level ${option.unlockLevel}",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (unlocked) option.title else "LVL ${option.unlockLevel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Beautiful Full-App Appearance Themes (6 curated palettes!)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("App Theme Collection", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Switch the entire look and atmosphere of Jean Paul Zeddy's Game instantly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AppThemeCatalog.presets.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { preset ->
                                val selected = uiState.profile.darkThemeMode == preset.mode
                                Surface(
                                    onClick = {
                                        ArcadeSoundEngine.playTap()
                                        onUpdateTheme(preset.mode)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(
                                        width = if (selected) 1.8.dp else 1.dp,
                                        color = if (selected) preset.swatchPrimary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_mode_${preset.mode}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(preset.swatchBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(13.dp)
                                                    .clip(CircleShape)
                                                    .background(preset.swatchPrimary)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = preset.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = preset.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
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

        // Gameplay Preferences
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Audio & Haptics", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Synthesized Arcade Sound", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Retro chimes, score tones, stage fanfares & game-over cues",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.profile.soundEffectsEnabled,
                            onCheckedChange = { enabled ->
                                ArcadeSoundEngine.enabled = enabled
                                onUpdateSound(enabled)
                                if (enabled) ArcadeSoundEngine.playScore()
                            },
                            modifier = Modifier.testTag("settings_sound_switch")
                        )
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Switching Music Playlist", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "6 built-in tracks that rotate automatically while you play & match each game",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.profile.musicEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateMusic(enabled)
                            },
                            modifier = Modifier.testTag("settings_music_switch")
                        )
                    }
                    if (uiState.profile.musicEnabled) {
                        // Now Playing + Skip Bar
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Playing: $nowPlaying",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = { ArcadeMusicPlaylist.skipToNextTrack() },
                                    modifier = Modifier.testTag("settings_music_skip")
                                ) {
                                    Text("Next ⏭")
                                }
                            }
                        }

                        // Playlist Mood Selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ArcadeMusicPlaylist.playlistModeLabels.forEach { (modeId, label) ->
                                FilterChip(
                                    selected = uiState.profile.musicPlaylistMode == modeId,
                                    onClick = {
                                        ArcadeSoundEngine.playTap()
                                        onUpdateMusicPlaylistMode(modeId)
                                    },
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("music_mood_$modeId")
                                )
                            }
                        }

                        // Optional Free Online Radio Streams toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Free Online Radio Streams", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Stream free non-commercial SomaFM radio when online (auto-switches back to offline tracks anytime)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.profile.onlineRadioEnabled,
                                onCheckedChange = onUpdateOnlineRadio,
                                modifier = Modifier.testTag("settings_online_radio_switch")
                            )
                        }
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Haptic Feedback", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Subtle tactile pulse on game wins, records, and actions",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.profile.hapticsEnabled,
                            onCheckedChange = onUpdateHaptics,
                            modifier = Modifier.testTag("settings_haptics_switch")
                        )
                    }
                }
            }
        }

        // Offline Progress Backup & Restore
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.SaveAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Offline Progress Backup", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Save all high scores, achievements, favorites, and streaks to a JSON file or restore them on any phone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                ArcadeSoundEngine.playTap()
                                exportLauncher.launch("jean_paul_zeddys_game_backup.json")
                            },
                            enabled = !isTransferringBackup,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_export_backup")
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export")
                        }
                        OutlinedButton(
                            onClick = {
                                ArcadeSoundEngine.playTap()
                                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            enabled = !isTransferringBackup,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_import_backup")
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                }
            }
        }

        // Share App APK via Bluetooth / Xender
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Share Jean Paul Zeddy's Game", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Send the standalone universal APK directly to nearby Android phones via Bluetooth, Xender, or Quick Share.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (!isPreparingShare) {
                                ArcadeSoundEngine.playTap()
                                isPreparingShare = true
                                scope.launch {
                                    val result = ApkShareHelper.shareInstalledApk(context)
                                    isPreparingShare = false
                                    if (result.isFailure) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.share_apk_error),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        },
                        enabled = !isPreparingShare,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("settings_share_apk_button")
                    ) {
                        Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isPreparingShare) "Preparing APK..." else "Share APK via Bluetooth / Xender")
                    }
                }
            }
        }

        // Offline Engine Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.OfflinePin, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(30.dp))
                    Column {
                        Text("100% Offline & Universal APK", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "All 105 endless games—including Dream Pitch Soccer (with Referee, Live Commentator, 76 Stars, Kit Designer, Free Kicks & Subs), Basketball, 8-Ball Pool, Air Hockey, Penalty Duel, Arcade Shop & Family Leaderboard—play offline anytime, with optional free online radio when connected.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Reset Stats
        item {
            OutlinedButton(
                onClick = { showResetDialog = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("settings_reset_button")
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Reset All Progress & High Scores")
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Arcade Progress?") },
            text = { Text("This clears all local high scores, play counts, favorites, streaks, and unlocked achievements.") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetStats()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Reset Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }
}
