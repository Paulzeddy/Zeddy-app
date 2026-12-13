package com.example.games.puzzle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameRuntime
import com.example.ui.components.ArcadeDPad
import com.example.ui.theme.*
import kotlin.math.abs
import kotlin.random.Random

// =========================================================================
// 1. SUDOKU (9x9 generated unique solvable puzzles)
// =========================================================================
@Composable
fun SudokuGame(runtime: GameRuntime) {
    val puzzleData = remember(runtime.resetSignal, runtime.difficulty) {
        generateSudokuPuzzle(runtime.difficulty)
    }
    val solution = puzzleData.first
    val fixedMask = puzzleData.second
    var board by remember(puzzleData) {
        mutableStateOf(
            IntArray(81) { i -> if (fixedMask[i]) solution[i] else 0 }.toList()
        )
    }
    var selected by remember(puzzleData) { mutableIntStateOf(-1) }
    var mistakes by remember(puzzleData) { mutableIntStateOf(0) }
    var hintsLeft by remember(puzzleData) { mutableIntStateOf(3) }

    LaunchedEffect(board, mistakes) {
        val filled = board.indices.count { !fixedMask[it] && board[it] == solution[it] }
        val totalToFill = fixedMask.count { !it }
        val score = (filled * 10 - mistakes * 15).coerceAtLeast(0)
        runtime.onScoreChange(score)
        runtime.onStatusText("Filled $filled/$totalToFill • Mistakes $mistakes/5 • Hints $hintsLeft")
        if (mistakes >= 5) {
            runtime.onGameOver(score, "Too many conflicting numbers!")
        } else if (filled == totalToFill && totalToFill > 0) {
            runtime.onVictory(score + 150 * runtime.difficulty, "Sudoku grid solved cleanly!")
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // 9x9 Grid
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 370.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(2.dp, CatPuzzleCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                .padding(3.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0 until 9) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until 9) {
                            val idx = r * 9 + c
                            val value = board[idx]
                            val isFixed = fixedMask[idx]
                            val isSelected = selected == idx
                            val isWrong = !isFixed && value != 0 && value != solution[idx]
                            val sameRowCol = selected >= 0 && (selected / 9 == r || selected % 9 == c)
                            val bg = when {
                                isSelected -> CatPuzzleCyan.copy(alpha = 0.35f)
                                isWrong -> DangerRed.copy(alpha = 0.25f)
                                sameRowCol -> MaterialTheme.colorScheme.surfaceContainerHigh
                                ((r / 3) + (c / 3)) % 2 == 0 -> MaterialTheme.colorScheme.surface
                                else -> MaterialTheme.colorScheme.surfaceContainer
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(bg)
                                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                    .clickable { selected = idx }
                            ) {
                                if (value != 0) {
                                    Text(
                                        text = value.toString(),
                                        fontFamily = MonoFont,
                                        fontWeight = if (isFixed) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = when {
                                            isWrong -> DangerRed
                                            isFixed -> MaterialTheme.colorScheme.onSurface
                                            else -> CatPuzzleCyan
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Number Pad & Tools
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (num in 1..9) {
                    Surface(
                        onClick = {
                            if (selected in 0..80 && !fixedMask[selected] && !runtime.isPaused) {
                                val next = board.toMutableList()
                                next[selected] = num
                                board = next
                                if (num != solution[selected]) mistakes++
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, CatPuzzleCyan.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("$num", style = MaterialTheme.typography.titleMedium, color = CatPuzzleCyan)
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (selected in 0..80 && !fixedMask[selected]) {
                            val next = board.toMutableList()
                            next[selected] = 0
                            board = next
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Erase") }
                Button(
                    onClick = {
                        if (hintsLeft > 0) {
                            val target = if (selected in 0..80 && !fixedMask[selected] && board[selected] != solution[selected]) {
                                selected
                            } else {
                                board.indices.firstOrNull { !fixedMask[it] && board[it] != solution[it] } ?: -1
                            }
                            if (target >= 0) {
                                val next = board.toMutableList()
                                next[target] = solution[target]
                                board = next
                                selected = target
                                hintsLeft--
                            }
                        }
                    },
                    enabled = hintsLeft > 0,
                    modifier = Modifier.weight(1f)
                ) { Text("Hint ($hintsLeft)") }
            }
        }
    }
}

private fun generateSudokuPuzzle(difficulty: Int): Pair<IntArray, BooleanArray> {
    val base = IntArray(81) { idx ->
        val r = idx / 9
        val c = idx % 9
        ((r * 3 + r / 3 + c) % 9) + 1
    }
    val digits = (1..9).shuffled()
    val rowOrder = listOf(0, 1, 2).shuffled().flatMap { b -> (0..2).shuffled().map { b * 3 + it } }
    val colOrder = listOf(0, 1, 2).shuffled().flatMap { b -> (0..2).shuffled().map { b * 3 + it } }
    val solution = IntArray(81)
    for (r in 0 until 9) {
        for (c in 0 until 9) {
            solution[r * 9 + c] = digits[base[rowOrder[r] * 9 + colOrder[c]] - 1]
        }
    }
    val clues = when (difficulty) {
        1 -> 44
        2 -> 35
        else -> 28
    }
    val fixed = BooleanArray(81) { false }
    (0 until 81).shuffled().take(clues).forEach { fixed[it] = true }
    return solution to fixed
}

// =========================================================================
// 2. 2048 NEON
// =========================================================================
@Composable
fun Game2048(runtime: GameRuntime) {
    var grid by remember { mutableStateOf(spawn2048Tile(spawn2048Tile(List(16) { 0 }))) }
    var score by remember { mutableIntStateOf(0) }
    var milestone by remember { mutableIntStateOf(2048) }

    fun move(dir: Int) { // 0=Up, 1=Right, 2=Down, 3=Left
        if (runtime.isPaused) return
        val (nextGrid, gained, moved) = slide2048(grid, dir)
        if (!moved) return
        val spawned = spawn2048Tile(nextGrid)
        grid = spawned
        score += gained
        val maxTile = spawned.maxOrNull() ?: 0
        if (maxTile >= milestone) {
            score += milestone / 2
            milestone *= 2
        }
        runtime.onScoreChange(score)
        runtime.onStatusText("Highest Tile: $maxTile • Next Milestone: $milestone • Endless")
        if (!canMove2048(spawned)) {
            runtime.onGameOver(score, "Board full! Highest tile forged: $maxTile")
        }
    }

    LaunchedEffect(Unit) {
        runtime.onStatusText("Swipe board or use arrows to merge tiles")
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        var dragX by remember { mutableFloatStateOf(0f) }
        var dragY by remember { mutableFloatStateOf(0f) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 340.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.5.dp, CatPuzzleCyan.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { dragX = 0f; dragY = 0f },
                        onDragEnd = {
                            if (abs(dragX) > 28f || abs(dragY) > 28f) {
                                if (abs(dragX) > abs(dragY)) {
                                    move(if (dragX > 0) 1 else 3)
                                } else {
                                    move(if (dragY > 0) 2 else 0)
                                }
                            }
                        }
                    ) { _, dragAmount ->
                        dragX += dragAmount.x
                        dragY += dragAmount.y
                    }
                }
                .padding(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                for (r in 0 until 4) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until 4) {
                            val v = grid[r * 4 + c]
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tile2048Color(v))
                            ) {
                                if (v > 0) {
                                    Text(
                                        text = v.toString(),
                                        fontFamily = MonoFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = if (v >= 1024) 18.sp else 22.sp,
                                        color = if (v <= 4) Color(0xFF10162B) else Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        ArcadeDPad(
            onUp = { move(0) },
            onRight = { move(1) },
            onDown = { move(2) },
            onLeft = { move(3) },
            accent = CatPuzzleCyan
        )
    }
}

private fun tile2048Color(v: Int): Color = when (v) {
    0 -> Color(0xFF1E2642)
    2 -> Color(0xFFE0F2FE)
    4 -> Color(0xFFBAE6FD)
    8 -> Color(0xFF38BDF8)
    16 -> Color(0xFF0EA5E9)
    32 -> Color(0xFF6366F1)
    64 -> Color(0xFF8B5CF6)
    128 -> Color(0xFFA855F7)
    256 -> Color(0xFFEC4899)
    512 -> Color(0xFFFF3D71)
    1024 -> Color(0xFFF59E0B)
    else -> Color(0xFF10D981)
}

private fun spawn2048Tile(board: List<Int>): List<Int> {
    val empties = board.indices.filter { board[it] == 0 }
    if (empties.isEmpty()) return board
    val pick = empties.random()
    return board.toMutableList().apply { this[pick] = if (Random.nextFloat() < 0.9f) 2 else 4 }
}

private fun slideLine(line: List<Int>): Pair<List<Int>, Int> {
    val nonZero = line.filter { it != 0 }.toMutableList()
    val merged = mutableListOf<Int>()
    var gained = 0
    var i = 0
    while (i < nonZero.size) {
        if (i + 1 < nonZero.size && nonZero[i] == nonZero[i + 1]) {
            val v = nonZero[i] * 2
            merged.add(v)
            gained += v
            i += 2
        } else {
            merged.add(nonZero[i])
            i++
        }
    }
    while (merged.size < 4) merged.add(0)
    return merged to gained
}

private fun slide2048(board: List<Int>, dir: Int): Triple<List<Int>, Int, Boolean> {
    val out = IntArray(16)
    var totalGain = 0
    for (i in 0 until 4) {
        val line = when (dir) {
            3 -> listOf(board[i * 4], board[i * 4 + 1], board[i * 4 + 2], board[i * 4 + 3])
            1 -> listOf(board[i * 4 + 3], board[i * 4 + 2], board[i * 4 + 1], board[i * 4])
            0 -> listOf(board[i], board[4 + i], board[8 + i], board[12 + i])
            else -> listOf(board[12 + i], board[8 + i], board[4 + i], board[i])
        }
        val (slid, gain) = slideLine(line)
        totalGain += gain
        for (j in 0 until 4) {
            when (dir) {
                3 -> out[i * 4 + j] = slid[j]
                1 -> out[i * 4 + (3 - j)] = slid[j]
                0 -> out[j * 4 + i] = slid[j]
                else -> out[(3 - j) * 4 + i] = slid[j]
            }
        }
    }
    val next = out.toList()
    return Triple(next, totalGain, next != board)
}

private fun canMove2048(board: List<Int>): Boolean {
    if (board.any { it == 0 }) return true
    for (r in 0 until 4) {
        for (c in 0 until 4) {
            val v = board[r * 4 + c]
            if (c < 3 && board[r * 4 + c + 1] == v) return true
            if (r < 3 && board[(r + 1) * 4 + c] == v) return true
        }
    }
    return false
}

// =========================================================================
// 3. WORD GUESS (Wordle-style 5-letter deduction)
// =========================================================================
private val WORDLE_WORDS = listOf(
    "APPLE", "BRAVE", "CRISP", "DRIFT", "EMBER", "FLAME", "GLIDE", "HEART", "IVORY", "JOKER",
    "KNIFE", "LASER", "MAGIC", "NOBLE", "OCEAN", "PRISM", "QUEST", "RADAR", "SOLAR", "TIGER",
    "ULTRA", "VIVID", "WHALE", "XENON", "YACHT", "ZEBRA", "ARCADE".take(5), "BLAZE", "CLOUD",
    "DREAM", "EAGLE", "FROST", "GIANT", "HONEY", "INDEX", "JELLY", "KOALA", "LEMON", "MANGO",
    "NIGHT", "ORBIT", "PEARL", "QUART", "RIVER", "STORM", "TRAIN", "UNITY", "VAULT", "WINGS",
    "PIXEL", "CHESS", "LOGIC", "SMART", "SCORE", "POWER", "LEVEL", "TURBO", "CYBER", "PULSE",
    "SPARK", "CROWN", "SWORD", "TOWER", "LIGHT", "FLASH", "STONE", "METAL", "PLANT", "GLOBE"
).filter { it.length == 5 }.distinct()

@Composable
fun WordGuessGame(runtime: GameRuntime) {
    val secret = remember(runtime.resetSignal) { WORDLE_WORDS.random() }
    var guesses by remember { mutableStateOf<List<String>>(emptyList()) }
    var current by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("Guess the 5-letter secret word") }

    val letterColors = remember(guesses, secret) {
        val map = mutableMapOf<Char, Int>() // 3=green, 2=gold, 1=gray
        guesses.forEach { word ->
            word.forEachIndexed { idx, ch ->
                val rank = when {
                    secret[idx] == ch -> 3
                    secret.contains(ch) -> 2
                    else -> 1
                }
                if ((map[ch] ?: 0) < rank) map[ch] = rank
            }
        }
        map
    }

    LaunchedEffect(message) { runtime.onStatusText(message) }

    fun submit() {
        if (current.length < 5) {
            message = "Enter all 5 letters first"
            return
        }
        val next = guesses + current
        guesses = next
        if (current == secret) {
            val pts = (7 - next.size) * 50 + 50
            runtime.onScoreChange(pts)
            runtime.onVictory(pts, "Solved \"$secret\" in ${next.size}/6 tries!")
        } else if (next.size >= 6) {
            runtime.onGameOver(20, "Secret word was $secret")
        } else {
            val hits = current.indices.count { current[it] == secret[it] }
            runtime.onScoreChange(next.size * 15 + hits * 10)
            message = "${6 - next.size} attempts remaining"
        }
        current = ""
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // 6x5 Board
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in 0 until 6) {
                val word = when {
                    row < guesses.size -> guesses[row]
                    row == guesses.size -> current.padEnd(5, ' ')
                    else -> "     "
                }
                val isSubmitted = row < guesses.size
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (col in 0 until 5) {
                        val ch = word[col]
                        val bg = if (!isSubmitted) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            when {
                                secret[col] == ch -> SuccessGreen
                                secret.contains(ch) -> WarningAmber
                                else -> Color(0xFF334155)
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .border(
                                    1.5.dp,
                                    if (row == guesses.size && col == current.length) CatPuzzleCyan else Color.Transparent,
                                    RoundedCornerShape(10.dp)
                                )
                        ) {
                            Text(
                                text = if (ch == ' ') "" else ch.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isSubmitted && bg == WarningAmber) Color.Black else Color.White
                            )
                        }
                    }
                }
            }
        }

        // QWERTY Keyboard
        val rows = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            rows.forEachIndexed { rIdx, keys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                ) {
                    if (rIdx == 2) {
                        KeyCap("GO", CatPuzzleCyan, Color.Black, Modifier.weight(1.4f)) { submit() }
                    }
                    keys.forEach { ch ->
                        val rank = letterColors[ch] ?: 0
                        val bg = when (rank) {
                            3 -> SuccessGreen
                            2 -> WarningAmber
                            1 -> Color(0xFF283149)
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        val fg = if (rank == 2) Color.Black else MaterialTheme.colorScheme.onSurface
                        KeyCap(ch.toString(), bg, fg, Modifier.weight(1f)) {
                            if (current.length < 5 && !runtime.isPaused) current += ch
                        }
                    }
                    if (rIdx == 2) {
                        KeyCap("⌫", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Modifier.weight(1.4f)) {
                            if (current.isNotEmpty()) current = current.dropLast(1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyCap(label: String, bg: Color, fg: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = bg,
        modifier = modifier.height(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = fg)
        }
    }
}

// =========================================================================
// 4. WORD SEARCH (8x8 Interactive Letter Grid)
// =========================================================================
private data class WordSearchPuzzle(
    val size: Int,
    val grid: List<Char>,
    val targets: Map<String, List<Int>>
)

private fun buildWordSearch(difficulty: Int): WordSearchPuzzle {
    val size = 8
    val bank = listOf(
        "ARCADE", "PIXEL", "NEON", "LASER", "ORBIT", "QUEST", "CHESS", "TURBO",
        "LOGIC", "PRISM", "SPARK", "CROWN", "PULSE", "STORM", "ROBOT", "COMET"
    ).shuffled()
    val desiredCount = 4 + difficulty
    val board = CharArray(size * size) { ' ' }
    val placed = mutableMapOf<String, List<Int>>()
    val dirs = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)

    for (word in bank) {
        if (placed.size >= desiredCount) break
        var success = false
        repeat(40) {
            if (success) return@repeat
            val (dr, dc) = dirs.random()
            val r0 = Random.nextInt(size)
            val c0 = Random.nextInt(size)
            val cells = mutableListOf<Int>()
            var ok = true
            for (k in word.indices) {
                val r = r0 + dr * k
                val c = c0 + dc * k
                if (r !in 0 until size || c !in 0 until size) { ok = false; break }
                val existing = board[r * size + c]
                if (existing != ' ' && existing != word[k]) { ok = false; break }
                cells.add(r * size + c)
            }
            if (ok) {
                cells.forEachIndexed { idx, cellIdx -> board[cellIdx] = word[idx] }
                placed[word] = cells
                success = true
            }
        }
    }
    val letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    for (i in board.indices) if (board[i] == ' ') board[i] = letters.random()
    return WordSearchPuzzle(size, board.toList(), placed)
}

@Composable
fun WordSearchGame(runtime: GameRuntime) {
    val puzzle = remember(runtime.resetSignal, runtime.difficulty) { buildWordSearch(runtime.difficulty) }
    var foundWords by remember(puzzle) { mutableStateOf(setOf<String>()) }
    var startCell by remember(puzzle) { mutableIntStateOf(-1) }

    val highlightedCells = remember(foundWords, puzzle) {
        foundWords.flatMap { puzzle.targets[it].orEmpty() }.toSet()
    }

    LaunchedEffect(foundWords) {
        val score = foundWords.size * 40
        runtime.onScoreChange(score)
        runtime.onStatusText("Found ${foundWords.size}/${puzzle.targets.size} • Tap first then last letter")
        if (foundWords.size == puzzle.targets.size && puzzle.targets.isNotEmpty()) {
            runtime.onVictory(score + 100, "All hidden words discovered!")
        }
    }

    fun tryMatch(a: Int, b: Int) {
        val match = puzzle.targets.entries.firstOrNull { (word, cells) ->
            word !in foundWords && ((cells.first() == a && cells.last() == b) || (cells.first() == b && cells.last() == a))
        }
        if (match != null) {
            foundWords = foundWords + match.key
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Word chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            puzzle.targets.keys.chunked(3).forEach { colWords ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    colWords.forEach { w ->
                        val done = w in foundWords
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (done) SuccessGreen.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = w,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (done) SuccessGreen else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // 8x8 Grid
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(6.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in 0 until puzzle.size) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (c in 0 until puzzle.size) {
                            val idx = r * puzzle.size + c
                            val isFound = idx in highlightedCells
                            val isStart = idx == startCell
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isStart -> CatPuzzleCyan
                                            isFound -> SuccessGreen.copy(alpha = 0.35f)
                                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        }
                                    )
                                    .clickable {
                                        if (startCell < 0) {
                                            startCell = idx
                                        } else if (startCell == idx) {
                                            startCell = -1
                                        } else {
                                            tryMatch(startCell, idx)
                                            startCell = -1
                                        }
                                    }
                            ) {
                                Text(
                                    text = puzzle.grid[idx].toString(),
                                    fontFamily = MonoFont,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isStart) Color.Black else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 5. MINI CROSSWORD (Curated 5x5 Interlocking Crosswords)
// =========================================================================
private data class MiniCrosswordData(
    val grid: List<String>, // 5 rows of 5 chars; '#' = black block
    val acrossClues: List<String>,
    val downClues: List<String>
)

private val CROSSWORDS = listOf(
    MiniCrosswordData(
        grid = listOf("STAR#", "HOPE#", "OPAL#", "PALES", "#NEST"),
        acrossClues = listOf("1. Night sky light", "5. Optimistic wish", "6. Iridescent gem", "7. Loses color", "8. Bird's home"),
        downClues = listOf("1. Retail store", "2. Summit / highest", "3. Without color", "4. Reels / fishing gear", "7. Ready to go (SET)")
    ),
    MiniCrosswordData(
        grid = listOf("GAME#", "APEX#", "LAVA#", "AXELS", "#DEEP"),
        acrossClues = listOf("1. Playable pastime", "5. Peak or summit", "6. Molten rock", "7. Skating jumps", "8. Far below surface"),
        downClues = listOf("1. Big party", "2. Top point", "3. Strong winds", "4. Examines closely", "7. Small drink (SIP)")
    ),
    MiniCrosswordData(
        grid = listOf("CODE#", "OVEN#", "LION#", "DARTS", "#NEST"),
        acrossClues = listOf("1. Program instructions", "5. Baking appliance", "6. King of savanna", "7. Pub target game", "8. Cozy bird home"),
        downClues = listOf("1. Chilly weather", "2. Egg shaped", "3. Small dent", "4. Closes or finishes", "7. Sits down")
    )
)

@Composable
fun CrosswordGame(runtime: GameRuntime) {
    val puzzle = remember(runtime.resetSignal, runtime.difficulty, runtime.stage) {
        CROSSWORDS[(runtime.stage - 1 + runtime.resetSignal + runtime.difficulty) % CROSSWORDS.size]
    }
    val solution = remember(puzzle) { puzzle.grid.joinToString("") }
    var entries by remember(puzzle) {
        mutableStateOf(List(25) { i -> if (solution[i] == '#') '#' else ' ' })
    }
    var selected by remember(puzzle) { mutableIntStateOf(0) }

    LaunchedEffect(entries) {
        val total = solution.count { it != '#' }
        val correct = entries.indices.count { solution[it] != '#' && entries[it] == solution[it] }
        val score = correct * 10
        runtime.onScoreChange(score)
        runtime.onStatusText("Correct letters: $correct/$total")
        if (correct == total) {
            runtime.onVictory(score + 120, "Mini Crossword completed!")
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 5x5 grid
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.size(195.dp)
            ) {
                for (r in 0 until 5) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                        for (c in 0 until 5) {
                            val idx = r * 5 + c
                            val isBlock = solution[idx] == '#'
                            val isSel = selected == idx
                            val isRight = !isBlock && entries[idx] == solution[idx]
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when {
                                            isBlock -> Color(0xFF0A0D18)
                                            isSel -> CatPuzzleCyan.copy(alpha = 0.4f)
                                            isRight -> SuccessGreen.copy(alpha = 0.25f)
                                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        }
                                    )
                                    .clickable(enabled = !isBlock) { selected = idx }
                            ) {
                                if (!isBlock) {
                                    Text(
                                        text = entries[idx].toString().trim(),
                                        fontFamily = MonoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Clues
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("ACROSS", style = MaterialTheme.typography.labelSmall, color = CatPuzzleCyan)
                puzzle.acrossClues.forEach {
                    Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
            }
        }

        // Compact A-Z Keyboard
        val rows = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
            rows.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                ) {
                    row.forEach { ch ->
                        KeyCap(ch.toString(), MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f)) {
                            if (selected in 0..24 && solution[selected] != '#') {
                                val next = entries.toMutableList()
                                next[selected] = ch
                                entries = next
                                // advance to next open cell
                                val nextIdx = (selected + 1..24).firstOrNull { solution[it] != '#' }
                                if (nextIdx != null) selected = nextIdx
                            }
                        }
                    }
                    if (idx == 2) {
                        KeyCap("⌫", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Modifier.weight(1.5f)) {
                            if (selected in 0..24 && solution[selected] != '#') {
                                val next = entries.toMutableList()
                                next[selected] = ' '
                                entries = next
                            }
                        }
                    }
                }
            }
        }
    }
}
