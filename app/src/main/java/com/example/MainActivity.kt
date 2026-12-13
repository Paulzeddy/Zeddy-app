package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.GameRegistry
import com.example.ui.components.ArcadeSplashOverlay
import com.example.ui.screens.*
import com.example.ui.theme.MegaArcadeTheme
import com.example.util.ArcadeMusicPlaylist
import com.example.util.ArcadeSoundEngine
import com.example.viewmodel.ArcadeTab
import com.example.viewmodel.ArcadeUiState
import com.example.viewmodel.ArcadeViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: ArcadeViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var showSplash by rememberSaveable { mutableStateOf(true) }

            val lifecycleOwner = LocalLifecycleOwner.current
            LaunchedEffect(uiState.profile.soundEffectsEnabled) {
                ArcadeSoundEngine.enabled = uiState.profile.soundEffectsEnabled
            }
            LaunchedEffect(uiState.profile.musicEnabled) {
                ArcadeSoundEngine.setMusicEnabled(uiState.profile.musicEnabled)
            }
            LaunchedEffect(uiState.profile.musicPlaylistMode) {
                ArcadeMusicPlaylist.setPlaylistMode(uiState.profile.musicPlaylistMode)
            }
            LaunchedEffect(uiState.profile.onlineRadioEnabled) {
                ArcadeMusicPlaylist.setOnlineRadioEnabled(uiState.profile.onlineRadioEnabled)
            }
            LaunchedEffect(uiState.activeGameId) {
                if (uiState.activeGameId == null) {
                    ArcadeMusicPlaylist.onAppContextChanged(1)
                }
            }
            DisposableEffect(lifecycleOwner, uiState.profile.musicEnabled) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> ArcadeSoundEngine.setMusicEnabled(false)
                        Lifecycle.Event.ON_START -> ArcadeSoundEngine.setMusicEnabled(uiState.profile.musicEnabled)
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    ArcadeSoundEngine.setMusicEnabled(false)
                }
            }

            MegaArcadeTheme(darkThemeMode = uiState.profile.darkThemeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    MegaArcadeApp(uiState = uiState, viewModel = viewModel)
                    if (showSplash) {
                        ArcadeSplashOverlay(onFinished = { showSplash = false })
                    }
                }
            }
        }
    }
}

@Composable
private fun MegaArcadeApp(
    uiState: ArcadeUiState,
    viewModel: ArcadeViewModel
) {
    val activeGame = uiState.activeGameId?.let { GameRegistry.byId[it] }

    if (activeGame != null) {
        val rec = uiState.records[activeGame.id]
        GameHostScreen(
            game = activeGame,
            highScore = rec?.highScore ?: 0,
            isFavorite = rec?.isFavorite == true,
            initialDifficulty = rec?.preferredDifficulty ?: 1,
            hapticsEnabled = uiState.profile.hapticsEnabled,
            soundEffectsEnabled = uiState.profile.soundEffectsEnabled,
            musicEnabled = uiState.profile.musicEnabled,
            selectedBoardTheme = uiState.profile.selectedBoardTheme,
            lastEarnedXp = uiState.lastEarnedXp,
            onBack = { viewModel.closeGame() },
            onToggleFavorite = { viewModel.toggleFavorite(activeGame.id) },
            onToggleSound = { viewModel.updateSoundEffects(!uiState.profile.soundEffectsEnabled) },
            onToggleMusic = { viewModel.updateMusicEnabled(!uiState.profile.musicEnabled) },
            onRecordResult = { score, won, diff ->
                viewModel.recordGameResult(activeGame.id, score, won, diff)
            }
        )
    } else {
        if (uiState.selectedTab != ArcadeTab.HOME) {
            BackHandler { viewModel.selectTab(ArcadeTab.HOME) }
        }
        DashboardScaffold(uiState = uiState, viewModel = viewModel)
    }
}

private fun tabIcon(tab: ArcadeTab): ImageVector = when (tab) {
    ArcadeTab.HOME -> Icons.Rounded.Home
    ArcadeTab.LIBRARY -> Icons.Rounded.GridView
    ArcadeTab.DAILY -> Icons.Rounded.LocalFireDepartment
    ArcadeTab.AWARDS -> Icons.Rounded.EmojiEvents
    ArcadeTab.SETTINGS -> Icons.Rounded.Settings
}

@Composable
private fun DashboardScaffold(
    uiState: ArcadeUiState,
    viewModel: ArcadeViewModel
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        if (useRail) {
            Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        Spacer(Modifier.height(12.dp))
                        ArcadeTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = uiState.selectedTab == tab,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(tabIcon(tab), contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                    DashboardContent(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        } else {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        ArcadeTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = uiState.selectedTab == tab,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(tabIcon(tab), contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                DashboardContent(
                    uiState = uiState,
                    viewModel = viewModel,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }
        }
    }
}

@Composable
private fun DashboardContent(
    uiState: ArcadeUiState,
    viewModel: ArcadeViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Crossfade(targetState = uiState.selectedTab, label = "tab_fade", modifier = modifier) { tab ->
        when (tab) {
            ArcadeTab.HOME -> HomeScreen(
                uiState = uiState,
                onPlayGame = { viewModel.launchGame(it) },
                onOpenCategory = { viewModel.openCategory(it) },
                onOpenFavorites = { viewModel.openFavorites() },
                onOpenDaily = { viewModel.selectTab(ArcadeTab.DAILY) }
            )
            ArcadeTab.LIBRARY -> LibraryScreen(
                uiState = uiState,
                onSearchChange = { viewModel.updateSearch(it) },
                onSelectCategory = { viewModel.selectCategoryFilter(it) },
                onToggleFavorites = { viewModel.toggleFavoritesFilter() },
                onSelectSort = { viewModel.selectSort(it) },
                onPlayGame = { viewModel.launchGame(it) },
                onToggleFavoriteGame = { viewModel.toggleFavorite(it) }
            )
            ArcadeTab.DAILY -> DailyScreen(
                uiState = uiState,
                onPlayGame = { viewModel.launchGame(it) }
            )
            ArcadeTab.AWARDS -> AwardsScreen(
                uiState = uiState,
                onBuyTheme = { idx, price -> viewModel.buyOrEquipBoardTheme(idx, price) },
                onBuyTitle = { title, price -> viewModel.buyOrEquipTitle(title, price) },
                onSwitchPlayer = { name, avatar -> viewModel.switchLocalPlayer(name, avatar) }
            )
            ArcadeTab.SETTINGS -> SettingsScreen(
                uiState = uiState,
                onUpdateName = { viewModel.updatePlayerName(it) },
                onUpdateAvatar = { viewModel.updateAvatarIndex(it) },
                onUpdateTheme = { viewModel.updateThemeMode(it) },
                onUpdateHaptics = { viewModel.updateHaptics(it) },
                onUpdateSound = { viewModel.updateSoundEffects(it) },
                onUpdateMusic = { viewModel.updateMusicEnabled(it) },
                onUpdateMusicPlaylistMode = { viewModel.updateMusicPlaylistMode(it) },
                onUpdateOnlineRadio = { viewModel.updateOnlineRadioEnabled(it) },
                onExportProgress = { uri -> viewModel.exportProgressToUri(context, uri) },
                onImportProgress = { uri -> viewModel.importProgressFromUri(context, uri) },
                onResetStats = { viewModel.resetStats() }
            )
        }
    }
}
