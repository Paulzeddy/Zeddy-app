package com.example.games.puzzle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameRuntime
import com.example.ui.theme.*
import kotlin.math.abs
import kotlin.random.Random

// =========================================================================
// 6. MINESWEEPER
// =========================================================================
@Composable
fun MinesweeperGame(runtime: GameRuntime) {
    val gridSize = when (runtime.difficulty) {
        1 -> 7
        2 -> 8
        else -> 9
    }
    val mineCount = when (runtime.difficulty) {
        1 -> 8
        2 -> 12
        else -> 16
    }
    var mines by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var revealed by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var flagged by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var flagMode by remember { mutableStateOf(false) }

    fun neighbors(idx: Int): List<Int> {
        val r = idx / gridSize
        val c = idx % gridSize
        val out = mutableListOf<Int>()
        for (dr in -1..1) for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val nr = r + dr
            val nc = c + dc
            if (nr in 0 until gridSize && nc in 0 until gridSize) out.add(nr * gridSize + nc)
        }
        return out
    }

    fun adjacentMines(idx: Int, mineSet: Set<Int>) = neighbors(idx).count { it in mineSet }

    fun reveal(startIdx: Int) {
        if (runtime.isPaused || startIdx in flagged || startIdx in revealed) return
        var activeMines = mines
        if (activeMines.isEmpty()) {
            val safeZone = (neighbors(startIdx) + startIdx).toSet()
            activeMines = (0 until gridSize * gridSize).filter { it !in safeZone }.shuffled().take(mineCount).toSet()
            mines = activeMines
        }
        if (startIdx in activeMines) {
            revealed = revealed + activeMines
            runtime.onGameOver(revealed.size * 5, "You triggered a hidden mine!")
            return
        }
        val queue = ArrayDeque<Int>()
        val nextRev = revealed.toMutableSet()
        queue.add(startIdx)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            if (!nextRev.add(cur)) continue
            if (adjacentMines(cur, activeMines) == 0) {
                neighbors(cur).forEach { n -> if (n !in nextRev && n !in flagged) queue.add(n) }
            }
        }
        revealed = nextRev
        val safeTotal = gridSize * gridSize - mineCount
        val score = nextRev.size * 6
        runtime.onScoreChange(score)
        runtime.onStatusText("Mines: ${mineCount - flagged.size} • Safe cleared: ${nextRev.size}/$safeTotal")
        if (nextRev.size >= safeTotal) {
            runtime.onVictory(score + 150, "Minefield cleared safely!")
        }
    }

    LaunchedEffect(Unit) { runtime.onStatusText("Tap safe squares • Toggle Flag to mark mines") }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(selected = !flagMode, onClick = { flagMode = false }, label = { Text("Dig Mode") })
            FilterChip(
                selected = flagMode,
                onClick = { flagMode = true },
                label = { Text("Flag (${flagged.size}/$mineCount)") },
                leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(5.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxSize()) {
                for (r in 0 until gridSize) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until gridSize) {
                            val idx = r * gridSize + c
                            val isRev = idx in revealed
                            val isFlag = idx in flagged
                            val isMine = idx in mines
                            val adj = if (isRev && !isMine) adjacentMines(idx, mines) else 0
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when {
                                            isRev && isMine -> DangerRed
                                            isRev -> MaterialTheme.colorScheme.surface
                                            isFlag -> WarningAmber.copy(alpha = 0.25f)
                                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        }
                                    )
                                    .clickable {
                                        if (flagMode) {
                                            if (!isRev) flagged = if (isFlag) flagged - idx else flagged + idx
                                        } else {
                                            reveal(idx)
                                        }
                                    }
                            ) {
                                when {
                                    isRev && isMine -> Text("✹", color = Color.White, fontWeight = FontWeight.Bold)
                                    isRev && adj > 0 -> Text(
                                        "$adj",
                                        fontFamily = MonoFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = when (adj) {
                                            1 -> CatPuzzleCyan
                                            2 -> SuccessGreen
                                            3 -> DangerRed
                                            else -> CatCasualViolet
                                        }
                                    )
                                    isFlag -> Text("⚑", color = WarningAmber, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 7. MAHJONG SOLITAIRE (Free-Side Pair Clearing)
// =========================================================================
private val MAHJONG_SYMBOLS = listOf("龍", "風", "火", "水", "竹", "蘭", "菊", "梅", "星", "月", "日", "山", "金", "玉", "雷", "雪")

@Composable
fun MahjongSolitaireGame(runtime: GameRuntime) {
    val cols = 6
    val rows = 6
    val initialTiles = remember(runtime.resetSignal, runtime.difficulty) {
        val pairCount = 14 + runtime.difficulty * 2
        val pairs = (0 until pairCount).flatMap { i ->
            val sym = MAHJONG_SYMBOLS[i % MAHJONG_SYMBOLS.size]
            listOf(sym, sym)
        }.shuffled()
        val board = MutableList<String?>(cols * rows) { null }
        val slots = (0 until cols * rows).shuffled().take(pairs.size)
        slots.forEachIndexed { idx, slot -> board[slot] = pairs[idx] }
        board.toList()
    }
    var board by remember(initialTiles) { mutableStateOf(initialTiles) }
    var selected by remember(initialTiles) { mutableIntStateOf(-1) }
    var score by remember(initialTiles) { mutableIntStateOf(0) }

    fun isFree(idx: Int): Boolean {
        if (board[idx] == null) return false
        val c = idx % cols
        val leftOpen = c == 0 || board[idx - 1] == null
        val rightOpen = c == cols - 1 || board[idx + 1] == null
        return leftOpen || rightOpen
    }

    LaunchedEffect(board) {
        val remaining = board.count { it != null }
        runtime.onScoreChange(score)
        runtime.onStatusText("Tiles left: $remaining • Match tiles with an open left or right edge")
        if (remaining == 0) {
            runtime.onVictory(score + 150, "All Mahjong pairs cleared!")
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
                for (r in 0 until rows) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until cols) {
                            val idx = r * cols + c
                            val sym = board[idx]
                            val free = isFree(idx)
                            val isSel = selected == idx
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            sym == null -> Color.Transparent
                                            isSel -> CatPuzzleCyan
                                            free -> Color(0xFF223052)
                                            else -> Color(0xFF141B30)
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        when {
                                            sym == null -> Color.Transparent
                                            isSel -> Color.White
                                            free -> CatPuzzleCyan.copy(alpha = 0.55f)
                                            else -> Color.White.copy(alpha = 0.08f)
                                        },
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable(enabled = free && !runtime.isPaused) {
                                        if (selected < 0) {
                                            selected = idx
                                        } else if (selected == idx) {
                                            selected = -1
                                        } else if (board[selected] == sym) {
                                            val next = board.toMutableList()
                                            next[selected] = null
                                            next[idx] = null
                                            board = next
                                            selected = -1
                                            score += 25
                                        } else {
                                            selected = idx
                                        }
                                    }
                            ) {
                                if (sym != null) {
                                    Text(
                                        text = sym,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) Color.Black else if (free) Color.White else Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        OutlinedButton(onClick = {
            val remainingSyms = board.filterNotNull().shuffled()
            val positions = board.indices.filter { board[it] != null }
            val next = MutableList<String?>(cols * rows) { null }
            positions.forEachIndexed { i, pos -> next[pos] = remainingSyms[i] }
            board = next
            selected = -1
        }) { Text("Shuffle Remaining Tiles") }
    }
}

// =========================================================================
// 8. BLOCK FIT PUZZLE (8x8 Polyomino Line Clearer)
// =========================================================================
private val POLYOMINOES = listOf(
    listOf(0 to 0),
    listOf(0 to 0, 0 to 1),
    listOf(0 to 0, 1 to 0),
    listOf(0 to 0, 0 to 1, 0 to 2),
    listOf(0 to 0, 1 to 0, 2 to 0),
    listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1),
    listOf(0 to 0, 1 to 0, 1 to 1),
    listOf(0 to 0, 0 to 1, 0 to 2, 1 to 1),
    listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2)
)

@Composable
fun BlockFitGame(runtime: GameRuntime) {
    var board by remember { mutableStateOf(List(64) { false }) }
    var tray by remember { mutableStateOf<List<List<Pair<Int, Int>>?>>(List(3) { POLYOMINOES.random() }) }
    var selectedPiece by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }

    fun canPlace(shape: List<Pair<Int, Int>>, r0: Int, c0: Int, b: List<Boolean>): Boolean {
        return shape.all { (dr, dc) ->
            val r = r0 + dr
            val c = c0 + dc
            r in 0..7 && c in 0..7 && !b[r * 8 + c]
        }
    }

    fun anyMoveLeft(b: List<Boolean>, pieces: List<List<Pair<Int, Int>>?>): Boolean {
        return pieces.filterNotNull().any { shape ->
            (0..7).any { r -> (0..7).any { c -> canPlace(shape, r, c, b) } }
        }
    }

    fun placeAt(r0: Int, c0: Int) {
        if (runtime.isPaused) return
        val shape = tray.getOrNull(selectedPiece) ?: return
        if (!canPlace(shape, r0, c0, board)) return

        val next = board.toMutableList()
        shape.forEach { (dr, dc) -> next[(r0 + dr) * 8 + (c0 + dc)] = true }
        var linesCleared = 0
        val fullRows = (0..7).filter { r -> (0..7).all { c -> next[r * 8 + c] } }
        val fullCols = (0..7).filter { c -> (0..7).all { r -> next[r * 8 + c] } }
        fullRows.forEach { r -> (0..7).forEach { c -> next[r * 8 + c] = false }; linesCleared++ }
        fullCols.forEach { c -> (0..7).forEach { r -> next[r * 8 + c] = false }; linesCleared++ }

        board = next
        score += shape.size * 5 + linesCleared * linesCleared * 40
        runtime.onScoreChange(score)

        val nextTray = tray.toMutableList()
        nextTray[selectedPiece] = null
        val finalTray = if (nextTray.all { it == null }) List(3) { POLYOMINOES.random() } else nextTray
        tray = finalTray
        selectedPiece = finalTray.indexOfFirst { it != null }.coerceAtLeast(0)
        runtime.onStatusText("Select a block below, then tap where its top-left fits")

        if (!anyMoveLeft(next, finalTray)) {
            runtime.onGameOver(score, "No space remaining for your blocks!")
        }
    }

    LaunchedEffect(Unit) { runtime.onStatusText("Pick a shape below, then tap the 8x8 grid to place") }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 330.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(6.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxSize()) {
                for (r in 0 until 8) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until 8) {
                            val filled = board[r * 8 + c]
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (filled) CatPuzzleCyan else MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable { placeAt(r, c) }
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            tray.forEachIndexed { idx, shape ->
                val isSel = idx == selectedPiece && shape != null
                Surface(
                    onClick = { if (shape != null) selectedPiece = idx },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSel) CatPuzzleCyan.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) CatPuzzleCyan else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.weight(1f).height(92.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (shape != null) {
                            val maxR = shape.maxOf { it.first } + 1
                            val maxC = shape.maxOf { it.second } + 1
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                for (r in 0 until maxR) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        for (c in 0 until maxC) {
                                            val active = (r to c) in shape
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(if (active) CatPuzzleCyan else Color.Transparent)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Text("Used", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 9. GEM MATCH-3 (Swap, Cascade & Score)
// =========================================================================
private val GEM_COLORS = listOf(CatPuzzleCyan, CatArcadeCoral, CatStrategyGold, CatBrainMint, CatCasualViolet)
private val GEM_ICONS = listOf("◆", "●", "▲", "★", "■")

@Composable
fun Match3Game(runtime: GameRuntime) {
    val size = 7
    val targetScore = 200 + runtime.difficulty * 120
    var board by remember { mutableStateOf(List(size * size) { Random.nextInt(GEM_COLORS.size) }) }
    var selected by remember { mutableIntStateOf(-1) }
    var movesLeft by remember { mutableIntStateOf(22 - runtime.difficulty * 2) }
    var score by remember { mutableIntStateOf(0) }

    fun findMatches(b: List<Int>): Set<Int> {
        val matched = mutableSetOf<Int>()
        for (r in 0 until size) {
            var c = 0
            while (c < size) {
                val v = b[r * size + c]
                var end = c + 1
                while (end < size && b[r * size + end] == v) end++
                if (end - c >= 3) (c until end).forEach { matched.add(r * size + it) }
                c = end
            }
        }
        for (c in 0 until size) {
            var r = 0
            while (r < size) {
                val v = b[r * size + c]
                var end = r + 1
                while (end < size && b[end * size + c] == v) end++
                if (end - r >= 3) (r until end).forEach { matched.add(it * size + c) }
                r = end
            }
        }
        return matched
    }

    fun resolveCascades(startBoard: List<Int>): Pair<List<Int>, Int> {
        var cur = startBoard.toMutableList()
        var gained = 0
        var combo = 1
        while (true) {
            val matches = findMatches(cur)
            if (matches.isEmpty()) break
            gained += matches.size * 12 * combo
            combo++
            matches.forEach { cur[it] = -1 }
            // Gravity collapse
            for (c in 0 until size) {
                val colGems = (size - 1 downTo 0).map { cur[it * size + c] }.filter { it >= 0 }
                for (r in size - 1 downTo 0) {
                    val idxFromBottom = (size - 1) - r
                    cur[r * size + c] = if (idxFromBottom < colGems.size) colGems[idxFromBottom] else Random.nextInt(GEM_COLORS.size)
                }
            }
        }
        return cur to gained
    }

    LaunchedEffect(score, movesLeft) {
        runtime.onScoreChange(score)
        runtime.onStatusText("Target: $targetScore • Moves left: $movesLeft")
        if (score >= targetScore) {
            runtime.onVictory(score + movesLeft * 15, "Gem target shattered with $movesLeft moves left!")
        } else if (movesLeft <= 0) {
            runtime.onGameOver(score, "Out of moves! Target was $targetScore")
        }
    }

    fun tapCell(idx: Int) {
        if (runtime.isPaused || movesLeft <= 0) return
        if (selected < 0) {
            selected = idx
            return
        }
        if (selected == idx) {
            selected = -1
            return
        }
        val r1 = selected / size; val c1 = selected % size
        val r2 = idx / size; val c2 = idx % size
        if (abs(r1 - r2) + abs(c1 - c2) != 1) {
            selected = idx
            return
        }
        val swapped = board.toMutableList()
        val tmp = swapped[selected]
        swapped[selected] = swapped[idx]
        swapped[idx] = tmp
        selected = -1
        if (findMatches(swapped).isNotEmpty()) {
            val (resolved, pts) = resolveCascades(swapped)
            board = resolved
            score += pts
            movesLeft--
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(6.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0 until size) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until size) {
                        val idx = r * size + c
                        val gem = board[idx]
                        val isSel = idx == selected
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(GEM_COLORS[gem].copy(alpha = if (isSel) 0.95f else 0.25f))
                                .border(
                                    if (isSel) 2.5.dp else 1.dp,
                                    if (isSel) Color.White else GEM_COLORS[gem].copy(alpha = 0.6f),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { tapCell(idx) }
                        ) {
                            Text(
                                text = GEM_ICONS[gem],
                                fontSize = 20.sp,
                                color = if (isSel) Color.Black else GEM_COLORS[gem]
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 10. NONOGRAM (Picross Pixel Art Logic)
// =========================================================================
private val NONOGRAM_PATTERNS = listOf(
    "Heart" to listOf("01010", "11111", "11111", "01110", "00100"),
    "Rocket" to listOf("00100", "01110", "01110", "11111", "10101"),
    "Crown" to listOf("10101", "11111", "11111", "01110", "01110"),
    "Smile" to listOf("01010", "01010", "00000", "10001", "01110"),
    "Sword" to listOf("00011", "00110", "01100", "11000", "10000")
)

private fun computeRuns(bits: List<Boolean>): String {
    val runs = mutableListOf<Int>()
    var cur = 0
    bits.forEach { b ->
        if (b) cur++ else if (cur > 0) { runs.add(cur); cur = 0 }
    }
    if (cur > 0) runs.add(cur)
    return if (runs.isEmpty()) "0" else runs.joinToString(" ")
}

@Composable
fun NonogramGame(runtime: GameRuntime) {
    val (name, pattern) = remember(runtime.resetSignal, runtime.difficulty, runtime.stage) {
        val idx = runtime.stage - 1
        if (idx < NONOGRAM_PATTERNS.size) {
            NONOGRAM_PATTERNS[(idx + runtime.difficulty - 1) % NONOGRAM_PATTERNS.size]
        } else {
            val rng = Random(runtime.stage * 997 + runtime.resetSignal * 31 + runtime.difficulty * 7)
            val rows = List(5) {
                var row = (0..4).map { if (rng.nextFloat() < 0.56f) '1' else '0' }.joinToString("")
                if (!row.contains('1')) row = "01010"
                row
            }
            "Matrix #${runtime.stage}" to rows
        }
    }
    val solution = remember(pattern) { pattern.flatMap { row -> row.map { it == '1' } } }
    var state by remember(pattern) { mutableStateOf(List(25) { 0 }) } // 0=blank, 1=filled, 2=marked X
    var markMode by remember { mutableStateOf(false) }

    val rowClues = remember(solution) { (0..4).map { r -> computeRuns((0..4).map { c -> solution[r * 5 + c] }) } }
    val colClues = remember(solution) { (0..4).map { c -> computeRuns((0..4).map { r -> solution[r * 5 + c] }) } }

    LaunchedEffect(state) {
        val correctFills = state.indices.count { (state[it] == 1) == solution[it] }
        runtime.onScoreChange(correctFills * 8)
        runtime.onStatusText("Match row & column run clues to reveal the pixel art")
        if (state.indices.all { (state[it] == 1) == solution[it] }) {
            runtime.onVictory(250, "Pixel art unlocked: $name!")
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(selected = !markMode, onClick = { markMode = false }, label = { Text("Fill ■") })
            FilterChip(selected = markMode, onClick = { markMode = true }, label = { Text("Mark ✕") })
        }

        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Top column clues
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                Spacer(Modifier.width(56.dp))
                colClues.forEach { clue ->
                    Box(Modifier.size(46.dp), contentAlignment = Alignment.BottomCenter) {
                        Text(
                            text = clue.replace(" ", "\n"),
                            style = MaterialTheme.typography.labelSmall,
                            color = CatPuzzleCyan,
                            lineHeight = 13.sp
                        )
                    }
                }
            }
            for (r in 0 until 5) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(56.dp), contentAlignment = Alignment.CenterEnd) {
                        Text(rowClues[r], style = MaterialTheme.typography.labelMedium, color = CatPuzzleCyan)
                    }
                    for (c in 0 until 5) {
                        val idx = r * 5 + c
                        val cell = state[idx]
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when (cell) {
                                        1 -> CatPuzzleCyan
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                )
                                .clickable {
                                    val next = state.toMutableList()
                                    next[idx] = if (markMode) {
                                        if (cell == 2) 0 else 2
                                    } else {
                                        if (cell == 1) 0 else 1
                                    }
                                    state = next
                                }
                        ) {
                            if (cell == 2) Text("✕", color = DangerRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
