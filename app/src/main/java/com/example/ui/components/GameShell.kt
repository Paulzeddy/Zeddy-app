package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.GameCategory
import com.example.model.GameDefinition
import com.example.model.GameRuntime
import com.example.model.GameStatus
import com.example.ui.screens.ArcadeShopCatalog
import com.example.ui.theme.MonoFont
import com.example.ui.theme.SuccessGreen
import com.example.util.ArcadeMusicPlaylist
import com.example.util.ArcadeSoundEngine

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameShell(
    game: GameDefinition,
    highScore: Int,
    isFavorite: Boolean,
    initialDifficulty: Int,
    hapticsEnabled: Boolean,
    soundEffectsEnabled: Boolean,
    musicEnabled: Boolean = false,
    selectedBoardTheme: Int = 0,
    lastEarnedXp: Int,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit = {},
    onRecordResult: (score: Int, won: Boolean, difficulty: Int) -> Unit,
    content: @Composable (GameRuntime) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var forceLandscape by remember(game.id) { mutableStateOf(false) }

    DisposableEffect(activity) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(game.id, game.category) {
        val mood = when {
            game.id in setOf("dream_soccer", "basketball_shootout", "penalty_duel", "pool_8ball", "air_hockey") -> 2
            game.category == GameCategory.PUZZLE || game.category == GameCategory.BRAIN -> 3
            else -> 1
        }
        ArcadeMusicPlaylist.onAppContextChanged(mood)
    }

    val boardTheme = remember(selectedBoardTheme) { ArcadeShopCatalog.themeFor(selectedBoardTheme) }
    val activeAccent = if (selectedBoardTheme > 0) boardTheme.accent else game.accentColor
    var difficulty by remember(game.id) { mutableIntStateOf(initialDifficulty.coerceIn(1, 3)) }
    var isTwoPlayer by remember(game.id) { mutableStateOf(false) }
    var stage by remember(game.id) { mutableIntStateOf(1) }
    var bankedScore by remember(game.id) { mutableIntStateOf(0) }
    var stageScore by remember(game.id) { mutableIntStateOf(0) }
    val totalRunScore = bankedScore + stageScore
    val animatedScore by animateIntAsState(
        targetValue = totalRunScore,
        animationSpec = tween(durationMillis = 220),
        label = "hud_score"
    )
    var baselineHighScore by remember(game.id) { mutableIntStateOf(highScore) }
    var beatBestThisRun by remember(game.id) { mutableStateOf(false) }
    var confettiKey by remember(game.id) { mutableIntStateOf(0) }
    var comboCount by remember(game.id) { mutableIntStateOf(0) }
    var lastScoreAtMs by remember(game.id) { mutableLongStateOf(0L) }
    var shakeSignal by remember(game.id) { mutableIntStateOf(0) }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(shakeSignal) {
        if (shakeSignal > 0) {
            listOf(-6f, 6f, -4f, 4f, -2f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 36))
            }
        }
    }

    var statusText by remember(game.id) { mutableStateOf("Ready") }
    var gameStatus by remember(game.id) { mutableStateOf(GameStatus.PLAYING) }
    var resultSummary by remember(game.id) { mutableStateOf("") }
    var resetSignal by remember(game.id) { mutableIntStateOf(0) }
    var showInstructions by remember(game.id) { mutableStateOf(false) }
    var sessionRecorded by remember(game.id) { mutableStateOf(false) }

    LaunchedEffect(soundEffectsEnabled) {
        ArcadeSoundEngine.enabled = soundEffectsEnabled
    }

    val restartRun: () -> Unit = {
        ArcadeSoundEngine.playTap()
        baselineHighScore = maxOf(highScore, totalRunScore)
        beatBestThisRun = false
        stage = 1
        bankedScore = 0
        stageScore = 0
        comboCount = 0
        lastScoreAtMs = 0L
        statusText = "Ready"
        gameStatus = GameStatus.PLAYING
        resultSummary = ""
        sessionRecorded = false
        resetSignal++
    }

    val advanceEndlessStage: () -> Unit = {
        ArcadeSoundEngine.playStageUp()
        bankedScore += stageScore
        stageScore = 0
        stage++
        statusText = "Endless Stage $stage"
        gameStatus = GameStatus.PLAYING
        resultSummary = ""
        sessionRecorded = false
        resetSignal++
    }

    BackHandler {
        if (showInstructions) {
            showInstructions = false
        } else if (gameStatus == GameStatus.PLAYING && totalRunScore > 0 && !sessionRecorded) {
            sessionRecorded = true
            onRecordResult(totalRunScore, false, difficulty)
            onBack()
        } else {
            onBack()
        }
    }

    val runtime = remember(difficulty, stage, gameStatus, resetSignal, hapticsEnabled, bankedScore, isTwoPlayer) {
        GameRuntime(
            difficulty = difficulty,
            stage = stage,
            isPaused = gameStatus != GameStatus.PLAYING || showInstructions,
            resetSignal = resetSignal,
            hapticsEnabled = hapticsEnabled,
            isTwoPlayer = isTwoPlayer,
            onScoreChange = { newStageScore ->
                val prevTotal = bankedScore + stageScore
                val nextTotal = bankedScore + newStageScore
                val delta = nextTotal - prevTotal
                stageScore = newStageScore
                if (delta > 0) {
                    val nowMs = System.currentTimeMillis()
                    comboCount = if (nowMs - lastScoreAtMs <= 4200L) (comboCount + 1).coerceAtMost(99) else 1
                    lastScoreAtMs = nowMs
                    if (delta >= 40) shakeSignal++
                    if (!beatBestThisRun && baselineHighScore > 0 && nextTotal > baselineHighScore) {
                        beatBestThisRun = true
                        confettiKey++
                        shakeSignal++
                        ArcadeSoundEngine.playNewBest()
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    } else {
                        ArcadeSoundEngine.playScore()
                    }
                }
            },
            onStatusText = { txt -> statusText = txt },
            onVictory = { finalStageScore, summary ->
                stageScore = finalStageScore
                val runTotal = bankedScore + finalStageScore
                if (baselineHighScore > 0 && runTotal > baselineHighScore) {
                    beatBestThisRun = true
                }
                resultSummary = summary
                gameStatus = GameStatus.VICTORY
                confettiKey++
                shakeSignal++
                ArcadeSoundEngine.playVictory()
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (!sessionRecorded) {
                    sessionRecorded = true
                    onRecordResult(runTotal, true, difficulty)
                }
            },
            onGameOver = { finalStageScore, summary ->
                stageScore = finalStageScore
                val runTotal = bankedScore + finalStageScore
                if (baselineHighScore > 0 && runTotal > baselineHighScore) {
                    beatBestThisRun = true
                }
                resultSummary = summary
                gameStatus = GameStatus.GAME_OVER
                ArcadeSoundEngine.playGameOver()
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (!sessionRecorded) {
                    sessionRecorded = true
                    onRecordResult(runTotal, false, difficulty)
                }
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (totalRunScore > 0 && !sessionRecorded) {
                                sessionRecorded = true
                                onRecordResult(totalRunScore, false, difficulty)
                            }
                            onBack()
                        },
                        modifier = Modifier.testTag("game_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to arcade")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isTwoPlayer) "${game.category.shortName.uppercase()} • 2P PASS & PLAY"
                            else "${game.category.shortName.uppercase()} • ENDLESS",
                            style = MaterialTheme.typography.labelSmall,
                            color = game.accentColor
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            ArcadeSoundEngine.playTap()
                            forceLandscape = !forceLandscape
                            activity?.requestedOrientation = if (forceLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            }
                        },
                        modifier = Modifier.testTag("game_rotate_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ScreenRotation,
                            contentDescription = "Rotate screen landscape or portrait",
                            tint = if (forceLandscape) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onToggleMusic,
                        modifier = Modifier.testTag("game_music_button")
                    ) {
                        Icon(
                            imageVector = if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                            contentDescription = "Toggle background music",
                            tint = if (musicEnabled) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            onToggleSound()
                        },
                        modifier = Modifier.testTag("game_sound_button")
                    ) {
                        Icon(
                            imageVector = if (soundEffectsEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Toggle arcade sound",
                            tint = if (soundEffectsEnabled) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("game_fav_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Toggle favorite",
                            tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showInstructions = true },
                        modifier = Modifier.testTag("game_help_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = "Instructions")
                    }
                    if (game.supportsPause) {
                        IconButton(
                            onClick = {
                                ArcadeSoundEngine.playTap()
                                if (gameStatus == GameStatus.PLAYING) gameStatus = GameStatus.PAUSED
                                else if (gameStatus == GameStatus.PAUSED) gameStatus = GameStatus.PLAYING
                            },
                            modifier = Modifier.testTag("game_pause_button")
                        ) {
                            Icon(
                                imageVector = if (gameStatus == GameStatus.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = "Pause or resume"
                            )
                        }
                    }
                    IconButton(
                        onClick = restartRun,
                        modifier = Modifier.testTag("game_restart_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Restart run")
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isLandscape = maxWidth > maxHeight
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Compact Left HUD Sidebar in Landscape so games get maximum widescreen room!
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.2.dp, activeAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .width(104.dp)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            HudMetric(label = "SCORE", value = animatedScore.toString(), accent = activeAccent)
                            HudMetric(label = "STAGE", value = "#$stage", accent = SuccessGreen)
                            HudMetric(label = "BEST", value = maxOf(highScore, totalRunScore).toString(), accent = MaterialTheme.colorScheme.tertiary)
                            if (comboCount >= 2 && gameStatus == GameStatus.PLAYING) {
                                Text(
                                    text = "x$comboCount 🔥",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                                    fontWeight = FontWeight.Bold,
                                    color = activeAccent
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                listOf(1 to "I", 2 to "II", 3 to "III").forEach { (lvl, label) ->
                                    val selected = difficulty == lvl
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (selected) activeAccent else MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .clickable {
                                                if (difficulty != lvl) {
                                                    difficulty = lvl
                                                    restartRun()
                                                }
                                            }
                                            .padding(horizontal = 7.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (game.supportsTwoPlayer) {
                                Surface(
                                    onClick = {
                                        isTwoPlayer = !isTwoPlayer
                                        restartRun()
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isTwoPlayer) activeAccent else MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = if (isTwoPlayer) "2P ON" else "1P AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isTwoPlayer) Color.Black else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Widescreen Playable Arena
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .offset(x = shakeOffset.value.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        key(game.id, resetSignal, difficulty, stage, isTwoPlayer) {
                            content(runtime)
                        }
                    }
                }
            } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                // HUD Strip
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.2.dp, activeAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HudMetric(label = "SCORE", value = animatedScore.toString(), accent = game.accentColor)
                        HudMetric(label = "STAGE", value = "#$stage", accent = SuccessGreen)
                        HudMetric(label = "BEST", value = maxOf(highScore, totalRunScore).toString(), accent = MaterialTheme.colorScheme.tertiary)

                        // Difficulty switcher chip
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(1 to "I", 2 to "II", 3 to "III").forEach { (lvl, label) ->
                                val selected = difficulty == lvl
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (selected) game.accentColor
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                        .clickable {
                                            if (difficulty != lvl) {
                                                difficulty = lvl
                                                restartRun()
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Optional 1P vs AI / 2P Local Pass-and-Play Toggle Bar
                if (game.supportsTwoPlayer) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, game.accentColor.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier.padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ModePillButton(
                                    label = "1P vs AI",
                                    icon = Icons.Rounded.SmartToy,
                                    selected = !isTwoPlayer,
                                    accent = game.accentColor,
                                    testTag = "mode_1p_button",
                                    onClick = {
                                        if (isTwoPlayer) {
                                            isTwoPlayer = false
                                            restartRun()
                                        }
                                    }
                                )
                                ModePillButton(
                                    label = "2P Pass & Play",
                                    icon = Icons.Rounded.People,
                                    selected = isTwoPlayer,
                                    accent = game.accentColor,
                                    testTag = "mode_2p_button",
                                    onClick = {
                                        if (!isTwoPlayer) {
                                            isTwoPlayer = true
                                            restartRun()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // Status + Live Combo Streak + New High Score Indicator
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (beatBestThisRun && gameStatus == GameStatus.PLAYING) {
                        NewHighScoreBadge()
                        Spacer(Modifier.width(8.dp))
                    }
                    if (comboCount >= 2 && gameStatus == GameStatus.PLAYING) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = activeAccent.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "COMBO x$comboCount",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                                fontWeight = FontWeight.Bold,
                                color = activeAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    if (statusText.isNotBlank()) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Main Playable Arena (with subtle impact screen-shake & board theme trim)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .offset(x = shakeOffset.value.dp)
                        .clip(RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    key(game.id, resetSignal, difficulty, stage, isTwoPlayer) {
                        content(runtime)
                    }
                }
            }
            } // end portrait/landscape branch

            // Pause Overlay (works in both Portrait & Landscape!)
            androidx.compose.animation.AnimatedVisibility(
                visible = gameStatus == GameStatus.PAUSED,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                exit = fadeOut()
            ) {
                GameOverlayModal(
                    icon = Icons.Rounded.PauseCircle,
                    accent = game.accentColor,
                    title = "Game Paused",
                    subtitle = "Stage #$stage • ${game.tagline}",
                    score = totalRunScore,
                    best = maxOf(highScore, totalRunScore),
                    xpEarned = 0,
                    isNewBest = false,
                    primaryLabel = "Resume",
                    onPrimary = {
                        ArcadeSoundEngine.playTap()
                        gameStatus = GameStatus.PLAYING
                    },
                    secondaryLabel = "Restart Run",
                    onSecondary = restartRun
                )
            }

            // Victory Overlay -> Endless Stage Progression
            androidx.compose.animation.AnimatedVisibility(
                visible = gameStatus == GameStatus.VICTORY,
                enter = fadeIn() + scaleIn(initialScale = 0.9f),
                exit = fadeOut()
            ) {
                GameOverlayModal(
                    icon = Icons.Rounded.EmojiEvents,
                    accent = SuccessGreen,
                    title = if (isTwoPlayer) "Match Complete!" else "Stage #$stage Cleared!",
                    subtitle = resultSummary.ifBlank { "Score banked! Ready for the next endless stage?" },
                    score = totalRunScore,
                    best = maxOf(highScore, totalRunScore),
                    xpEarned = lastEarnedXp,
                    isNewBest = beatBestThisRun,
                    primaryLabel = if (isTwoPlayer) "Rematch →" else "Next Stage (#${stage + 1}) →",
                    onPrimary = advanceEndlessStage,
                    secondaryLabel = "Back to Hub",
                    onSecondary = onBack
                )
            }

            // Game Over Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = gameStatus == GameStatus.GAME_OVER,
                enter = fadeIn() + scaleIn(initialScale = 0.9f),
                exit = fadeOut()
            ) {
                GameOverlayModal(
                    icon = Icons.Rounded.SportsEsports,
                    accent = MaterialTheme.colorScheme.secondary,
                    title = "Run Ended • Stage #$stage",
                    subtitle = resultSummary.ifBlank { "Great endless run! Ready to push further?" },
                    score = totalRunScore,
                    best = maxOf(highScore, totalRunScore),
                    xpEarned = lastEarnedXp,
                    isNewBest = beatBestThisRun,
                    primaryLabel = "New Endless Run",
                    onPrimary = restartRun,
                    secondaryLabel = "Back to Hub",
                    onSecondary = onBack
                )
            }

            // Confetti Celebration Layer on top of gameplay & overlays
            ConfettiBurstOverlay(triggerKey = confettiKey)
        }
    }

    if (showInstructions) {
        AlertDialog(
            onDismissRequest = { showInstructions = false },
            icon = {
                Icon(
                    imageVector = game.icon,
                    contentDescription = null,
                    tint = game.accentColor,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = { Text("How to Play ${game.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(game.instructions, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = "Endless Mode: Every game plays endlessly! Bank your score across infinite escalating stages or use I / II / III in the HUD to jump straight to higher intensity.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showInstructions = false }) {
                    Text("Got It")
                }
            }
        )
    }
}

@Composable
private fun ModePillButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) accent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HudMetric(label: String, value: String, accent: Color) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFont),
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}

@Composable
private fun GameOverlayModal(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    score: Int,
    best: Int,
    xpEarned: Int,
    isNewBest: Boolean,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String,
    onSecondary: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.6f)),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .widthIn(max = 380.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(38.dp))
                }
                if (isNewBest) {
                    NewHighScoreBadge()
                }
                Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("SCORE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(score.toString(), style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFont), color = accent)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("BEST", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(best.toString(), style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFont), color = MaterialTheme.colorScheme.tertiary)
                    }
                    if (xpEarned > 0) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("XP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("+$xpEarned", style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFont), color = SuccessGreen)
                        }
                    }
                }
                Button(
                    onClick = onPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("overlay_primary_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(primaryLabel, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("overlay_secondary_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(secondaryLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun ArcadeDPad(
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        DPadBtn(Icons.Rounded.KeyboardArrowUp, "Up", accent) { ArcadeSoundEngine.playTap(); onUp() }
        Row(horizontalArrangement = Arrangement.spacedBy(42.dp)) {
            DPadBtn(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Left", accent) { ArcadeSoundEngine.playTap(); onLeft() }
            DPadBtn(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Right", accent) { ArcadeSoundEngine.playTap(); onRight() }
        }
        DPadBtn(Icons.Rounded.KeyboardArrowDown, "Down", accent) { ArcadeSoundEngine.playTap(); onDown() }
    }
}

@Composable
private fun DPadBtn(icon: ImageVector, desc: String, accent: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.size(54.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = desc, tint = accent, modifier = Modifier.size(30.dp))
        }
    }
}
