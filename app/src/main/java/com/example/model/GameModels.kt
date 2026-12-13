package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CatArcadeCoral
import com.example.ui.theme.CatBrainMint
import com.example.ui.theme.CatCasualViolet
import com.example.ui.theme.CatPuzzleCyan
import com.example.ui.theme.CatStrategyGold

enum class GameCategory(
    val displayName: String,
    val shortName: String,
    val subtitle: String,
    val accent: Color,
    val icon: ImageVector
) {
    PUZZLE(
        displayName = "Puzzle Games",
        shortName = "Puzzle",
        subtitle = "Logic, words, grids & spatial challenges",
        accent = CatPuzzleCyan,
        icon = Icons.Rounded.Extension
    ),
    ARCADE(
        displayName = "Arcade Games",
        shortName = "Arcade",
        subtitle = "Fast action, physics & reflex classics",
        accent = CatArcadeCoral,
        icon = Icons.Rounded.SportsEsports
    ),
    STRATEGY(
        displayName = "Strategy Games",
        shortName = "Strategy",
        subtitle = "Board tactics, AI duels & planning",
        accent = CatStrategyGold,
        icon = Icons.Rounded.WorkspacePremium
    ),
    BRAIN(
        displayName = "Memory & Brain",
        shortName = "Brain",
        subtitle = "Recall, focus, math & speed training",
        accent = CatBrainMint,
        icon = Icons.Rounded.Psychology
    ),
    CASUAL(
        displayName = "Casual Games",
        shortName = "Casual",
        subtitle = "Satisfying sorting, timing & physics fun",
        accent = CatCasualViolet,
        icon = Icons.Rounded.AutoAwesome
    )
}

data class GameDefinition(
    val id: String,
    val title: String,
    val category: GameCategory,
    val tagline: String,
    val instructions: String,
    val icon: ImageVector,
    val accentColor: Color = category.accent,
    val supportsPause: Boolean = true,
    val dailyTargetBase: Int = 100,
    val supportsTwoPlayer: Boolean = false
)

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val target: Int,
    val xpReward: Int,
    val icon: ImageVector
)

enum class GameStatus {
    PLAYING,
    PAUSED,
    VICTORY,
    GAME_OVER
}

/**
 * Unified runtime controller handed to every mini-game so it integrates cleanly
 * with the shared HUD, Pause/Restart/Victory/GameOver modals, and Room persistence.
 */
data class GameRuntime(
    val difficulty: Int, // 1 = Classic, 2 = Pro, 3 = Master
    val stage: Int = 1, // Endless stage / round counter (1, 2, 3, ... ∞)
    val isPaused: Boolean,
    val resetSignal: Int,
    val hapticsEnabled: Boolean,
    val isTwoPlayer: Boolean = false,
    val onScoreChange: (Int) -> Unit,
    val onStatusText: (String) -> Unit,
    val onVictory: (finalScore: Int, summary: String) -> Unit,
    val onGameOver: (finalScore: Int, summary: String) -> Unit
)
