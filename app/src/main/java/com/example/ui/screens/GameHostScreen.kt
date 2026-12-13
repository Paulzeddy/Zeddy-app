package com.example.ui.screens

import androidx.compose.runtime.Composable
import com.example.games.arcade.*
import com.example.games.brain.*
import com.example.games.casual.*
import com.example.games.puzzle.*
import com.example.games.sports.*
import com.example.games.strategy.*
import com.example.model.GameDefinition
import com.example.model.GameRuntime
import com.example.ui.components.GameShell

/**
 * Modular dispatcher connecting every registered GameDefinition ID to its real playable implementation.
 * To expand the arcade to 105+ games, register a new GameDefinition in GameRegistry and add its branch here.
 */
@Composable
fun GameHostScreen(
    game: GameDefinition,
    highScore: Int,
    isFavorite: Boolean,
    initialDifficulty: Int,
    hapticsEnabled: Boolean,
    soundEffectsEnabled: Boolean,
    musicEnabled: Boolean,
    selectedBoardTheme: Int,
    lastEarnedXp: Int,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onRecordResult: (score: Int, won: Boolean, difficulty: Int) -> Unit
) {
    GameShell(
        game = game,
        highScore = highScore,
        isFavorite = isFavorite,
        initialDifficulty = initialDifficulty,
        hapticsEnabled = hapticsEnabled,
        soundEffectsEnabled = soundEffectsEnabled,
        musicEnabled = musicEnabled,
        selectedBoardTheme = selectedBoardTheme,
        lastEarnedXp = lastEarnedXp,
        onBack = onBack,
        onToggleFavorite = onToggleFavorite,
        onToggleSound = onToggleSound,
        onToggleMusic = onToggleMusic,
        onRecordResult = onRecordResult
    ) { runtime ->
        RenderPlayableGame(gameId = game.id, runtime = runtime)
    }
}

@Composable
private fun RenderPlayableGame(gameId: String, runtime: GameRuntime) {
    when (gameId) {
        // A. Puzzle Games (1 - 20)
        "sudoku" -> SudokuGame(runtime)
        "game_2048" -> Game2048(runtime)
        "word_guess" -> WordGuessGame(runtime)
        "word_search" -> WordSearchGame(runtime)
        "crossword" -> CrosswordGame(runtime)
        "minesweeper" -> MinesweeperGame(runtime)
        "mahjong" -> MahjongSolitaireGame(runtime)
        "block_puzzle" -> BlockFitGame(runtime)
        "match_3" -> Match3Game(runtime)
        "nonogram" -> NonogramGame(runtime)
        "jigsaw" -> MosaicJigsawGame(runtime)
        "anagrams" -> AnagramBlitzGame(runtime)
        "slide_15" -> Slide15Game(runtime)
        "flow_puzzle" -> FlowConnectGame(runtime)
        "connect_dots" -> ConstellationDotsGame(runtime)
        "kakuro" -> KakuroSumGame(runtime)
        "takuzu" -> TakuzuBinaryGame(runtime)
        "futoshiki" -> FutoshikiGame(runtime)
        "pipe_rotate" -> PipePlumberGame(runtime)
        "sokoban" -> SokobanGame(runtime)

        // B. Arcade Games (21 - 40)
        "snake" -> SnakeGame(runtime)
        "brick_breaker" -> BrickBreakerGame(runtime)
        "space_shooter" -> SpaceShooterGame(runtime)
        "endless_runner" -> EndlessRunnerGame(runtime)
        "bubble_shooter" -> BubbleShooterGame(runtime)
        "flappy" -> FlappyGame(runtime)
        "pinball" -> PinballGame(runtime)
        "pong" -> PongGame(runtime)
        "tetris" -> TetrisGame(runtime)
        "whack_a_mole" -> WhackAMoleGame(runtime)
        "fruit_slice" -> FruitSliceGame(runtime)
        "balloon_pop" -> BalloonPopGame(runtime)
        "target_shoot" -> TargetShootGame(runtime)
        "racing" -> RacingGame(runtime)
        "platform_jumper" -> PlatformJumperGame(runtime)
        "asteroids" -> AsteroidsGame(runtime)
        "missile_defense" -> MissileDefenseGame(runtime)
        "tunnel_dodge" -> TunnelDodgeGame(runtime)
        "laser_bounce" -> LaserDeflectorGame(runtime)
        "coin_catcher" -> CoinCatcherGame(runtime)
        "dream_soccer" -> DreamSoccerGame(runtime)
        "basketball_shootout" -> BasketballShootoutGame(runtime)
        "penalty_duel" -> PenaltyDuelGame(runtime)
        "pool_8ball" -> Pool8BallGame(runtime)
        "air_hockey" -> AirHockeyGame(runtime)

        // C. Strategy Games (41 - 60)
        "chess" -> ChessGame(runtime)
        "checkers" -> CheckersGame(runtime)
        "tic_tac_toe" -> TicTacToeGame(runtime)
        "connect_four" -> ConnectFourGame(runtime)
        "reversi" -> ReversiGame(runtime)
        "tower_defense" -> TowerDefenseGame(runtime)
        "mastermind" -> MastermindGame(runtime)
        "lights_out" -> LightsOutGame(runtime)
        "nim" -> NimGame(runtime)
        "peg_solitaire" -> PegSolitaireGame(runtime)
        "gomoku" -> GomokuGame(runtime)
        "hex_game" -> HexTerritoryGame(runtime)
        "dots_boxes" -> DotsAndBoxesGame(runtime)
        "mancala" -> MancalaGame(runtime)
        "battleship" -> BattleshipGame(runtime)
        "map_color" -> MapColoringGame(runtime)
        "flood_it" -> TerritoryFloodGame(runtime)
        "knights_tour" -> KnightsTourGame(runtime)
        "n_queens" -> NQueensGame(runtime)
        "tower_hanoi" -> TowerOfHanoiGame(runtime)

        // D. Memory & Brain Training (61 - 80)
        "memory_match" -> MemoryMatchGame(runtime)
        "number_memory" -> NumberMemoryGame(runtime)
        "color_memory" -> ColorMemoryGame(runtime)
        "pattern_recog" -> PatternIQGame(runtime)
        "reaction_test" -> ReactionTestGame(runtime)
        "simon_says" -> SimonSaysGame(runtime)
        "fast_tap" -> FastTapGame(runtime)
        "sequence_memory" -> SequenceMemoryGame(runtime)
        "mental_math" -> MentalMathGame(runtime)
        "visual_memory" -> VisualMemoryGame(runtime)
        "stroop_test" -> StroopTestGame(runtime)
        "chimp_test" -> ChimpTestGame(runtime)
        "n_back" -> DualNBackGame(runtime)
        "odd_one_out" -> OddOneOutGame(runtime)
        "equation_balance" -> EquationBalanceGame(runtime)
        "higher_lower" -> HigherLowerGame(runtime)
        "direction_reflex" -> DirectionReflexGame(runtime)
        "schulte_table" -> SchulteTableGame(runtime)
        "mirror_symmetry" -> MirrorSymmetryGame(runtime)
        "logic_true_false" -> LogicTrueFalseGame(runtime)

        // E. Casual Games (81 - 100)
        "water_sort" -> WaterSortGame(runtime)
        "ball_sort" -> BallSortGame(runtime)
        "parking_jam" -> ParkingJamGame(runtime)
        "color_fill" -> ColorFillRollerGame(runtime)
        "draw_one_line" -> DrawOneLineGame(runtime)
        "physics_puzzle" -> PhysicsCannonGame(runtime)
        "rope_cutting" -> RopeCutterGame(runtime)
        "tile_matching" -> TileMatchingTrayGame(runtime)
        "bubble_pop" -> BubblePopBlastGame(runtime)
        "mini_golf" -> MiniGolfGame(runtime)
        "stack_tower" -> StackTowerGame(runtime)
        "color_switch" -> ColorSwitchGame(runtime)
        "knife_hit" -> KnifeHitGame(runtime)
        "plinko_drop" -> PlinkoDropGame(runtime)
        "ball_bounce" -> BouncePadsGame(runtime)
        "dice_roller" -> YahtzeeSoloGame(runtime)
        "blackjack_21" -> Blackjack21Game(runtime)
        "rps_arena" -> RpsArenaGame(runtime)
        "trivia_blitz" -> TriviaBlitzGame(runtime)
        "star_clicker" -> StarClickerGame(runtime)
        else -> Game2048(runtime)
    }
}
