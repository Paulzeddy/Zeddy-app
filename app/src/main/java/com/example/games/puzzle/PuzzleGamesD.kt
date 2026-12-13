package com.example.games.puzzle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameRuntime
import com.example.ui.components.ArcadeDPad
import com.example.ui.theme.*
import kotlin.random.Random

// =========================================================================
// 16. KAKURO SUM GRID (Cross-Sum Unique Digit Logic)
// =========================================================================
@Composable
fun KakuroSumGame(runtime: GameRuntime) {
    val n = if (runtime.difficulty == 1) 3 else 4
    val solution = remember(runtime.resetSignal, n) {
        // Generate valid Latin square with unique digits 1..9 in rows & cols
        val digits = (1..9).shuffled().take(n)
        List(n * n) { idx ->
            val r = idx / n; val c = idx % n
            digits[(r + c) % n]
        }
    }
    val rowSums = remember(solution) { (0 until n).map { r -> (0 until n).sumOf { c -> solution[r * n + c] } } }
    val colSums = remember(solution) { (0 until n).map { c -> (0 until n).sumOf { r -> solution[r * n + c] } } }
    var board by remember(solution) {
        mutableStateOf(List(n * n) { idx -> if (idx == 0) solution[0] else 0 })
    }
    var selected by remember(solution) { mutableIntStateOf(1) }

    LaunchedEffect(board) {
        val rowOk = (0 until n).count { r ->
            val vals = (0 until n).map { c -> board[r * n + c] }
            vals.none { it == 0 } && vals.distinct().size == n && vals.sum() == rowSums[r]
        }
        val colOk = (0 until n).count { c ->
            val vals = (0 until n).map { r -> board[r * n + c] }
            vals.none { it == 0 } && vals.distinct().size == n && vals.sum() == colSums[c]
        }
        val score = (rowOk + colOk) * 30
        runtime.onScoreChange(score)
        runtime.onStatusText("Satisfied sums: ${rowOk + colOk}/${n * 2} • No repeated digits per line")
        if (rowOk == n && colOk == n) {
            runtime.onVictory(score + 120 * runtime.difficulty, "All Kakuro cross-sums solved!")
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Header row with column sums
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                    Text("Σ", style = MaterialTheme.typography.titleLarge, color = CatPuzzleCyan)
                }
                colSums.forEach { sum ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(CatPuzzleCyan.copy(alpha = 0.2f))
                    ) {
                        Text("$sum", fontFamily = MonoFont, fontWeight = FontWeight.ExtraBold, color = CatPuzzleCyan)
                    }
                }
            }
            for (r in 0 until n) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(CatPuzzleCyan.copy(alpha = 0.2f))
                    ) {
                        Text("${rowSums[r]}", fontFamily = MonoFont, fontWeight = FontWeight.ExtraBold, color = CatPuzzleCyan)
                    }
                    for (c in 0 until n) {
                        val idx = r * n + c
                        val v = board[idx]
                        val isSel = selected == idx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) CatPuzzleCyan.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(1.5.dp, if (isSel) CatPuzzleCyan else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                                .clickable { selected = idx }
                        ) {
                            Text(if (v == 0) "" else "$v", fontFamily = MonoFont, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Digits 1..9
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            for (d in 1..9) {
                Surface(
                    onClick = {
                        if (selected in board.indices && !runtime.isPaused) {
                            val next = board.toMutableList()
                            next[selected] = d
                            board = next
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("$d", fontFamily = MonoFont, fontWeight = FontWeight.Bold, color = CatPuzzleCyan)
                    }
                }
            }
        }
    }
}

// =========================================================================
// 17. BINARY LOGIC / TAKUZU (6x6 0-and-1 Logic)
// =========================================================================
private val TAKUZU_SOLUTIONS = listOf(
    listOf(
        1, 0, 1, 0, 0, 1,
        0, 1, 0, 1, 1, 0,
        1, 0, 1, 1, 0, 0,
        0, 1, 0, 0, 1, 1,
        1, 1, 0, 1, 0, 0,
        0, 0, 1, 0, 1, 1
    ),
    listOf(
        0, 1, 1, 0, 1, 0,
        1, 0, 0, 1, 0, 1,
        0, 1, 0, 1, 1, 0,
        1, 0, 1, 0, 0, 1,
        0, 0, 1, 1, 0, 1,
        1, 1, 0, 0, 1, 0
    )
)

@Composable
fun TakuzuBinaryGame(runtime: GameRuntime) {
    val solution = remember(runtime.resetSignal, runtime.stage) {
        val base = TAKUZU_SOLUTIONS[(runtime.stage + runtime.resetSignal) % TAKUZU_SOLUTIONS.size]
        val invert = ((runtime.stage + runtime.resetSignal) % 2) == 1
        val flipH = ((runtime.stage / 2) % 2) == 1
        val flipV = ((runtime.stage / 4) % 2) == 1
        List(36) { idx ->
            val r = if (flipV) 5 - (idx / 6) else idx / 6
            val c = if (flipH) 5 - (idx % 6) else idx % 6
            val v = base[r * 6 + c]
            if (invert) 1 - v else v
        }
    }
    val locked = remember(runtime.resetSignal, runtime.difficulty, runtime.stage) {
        val count = (18 - runtime.difficulty * 3 - (runtime.stage / 4).coerceAtMost(3)).coerceAtLeast(10)
        (0 until 36).shuffled().take(count).toSet()
    }
    var board by remember(locked) {
        mutableStateOf(List(36) { idx -> if (idx in locked) solution[idx] else -1 })
    }

    fun lineValid(vals: List<Int>): Boolean {
        if (vals.any { it == -1 }) return false
        if (vals.count { it == 0 } != 3 || vals.count { it == 1 } != 3) return false
        for (i in 0..3) if (vals[i] == vals[i + 1] && vals[i + 1] == vals[i + 2]) return false
        return true
    }

    LaunchedEffect(board) {
        val validRows = (0..5).count { r -> lineValid((0..5).map { c -> board[r * 6 + c] }) }
        val validCols = (0..5).count { c -> lineValid((0..5).map { r -> board[r * 6 + c] }) }
        val score = (validRows + validCols) * 20
        runtime.onScoreChange(score)
        runtime.onStatusText("Valid lines: ${validRows + validCols}/12 • Tap to toggle 0 / 1")
        if (validRows == 6 && validCols == 6) {
            runtime.onVictory(score + 120, "Binary matrix balanced cleanly!")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 350.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0 until 6) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until 6) {
                        val idx = r * 6 + c
                        val v = board[idx]
                        val isLocked = idx in locked
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        v == 0 -> CatPuzzleCyan.copy(alpha = if (isLocked) 0.45f else 0.25f)
                                        v == 1 -> CatArcadeCoral.copy(alpha = if (isLocked) 0.45f else 0.25f)
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                )
                                .border(1.dp, if (isLocked) Color.White.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                                .clickable(enabled = !isLocked && !runtime.isPaused) {
                                    val next = board.toMutableList()
                                    next[idx] = when (v) {
                                        -1 -> 0
                                        0 -> 1
                                        else -> -1
                                    }
                                    board = next
                                }
                        ) {
                            if (v >= 0) {
                                Text(
                                    text = "$v",
                                    fontFamily = MonoFont,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (v == 0) CatPuzzleCyan else CatArcadeCoral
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
// 18. FUTOSHIKI (4x4 Inequality Latin Square)
// =========================================================================
@Composable
fun FutoshikiGame(runtime: GameRuntime) {
    val solution = remember(runtime.resetSignal) {
        val base = listOf(1, 2, 3, 4, 2, 3, 4, 1, 3, 4, 1, 2, 4, 1, 2, 3)
        val perm = (1..4).shuffled()
        base.map { perm[it - 1] }
    }
    // Horizontal inequalities between (r,c) and (r,c+1): true = '<', false = '>'
    val hConstraints = remember(solution, runtime.difficulty) {
        val all = (0..3).flatMap { r -> (0..2).map { c -> (r to c) to (solution[r * 4 + c] < solution[r * 4 + c + 1]) } }
        all.shuffled().take(5 + runtime.difficulty).toMap()
    }
    val locked = remember(solution, runtime.difficulty) {
        (0..15).shuffled().take(5 - runtime.difficulty).toSet()
    }
    var board by remember(solution) {
        mutableStateOf(List(16) { idx -> if (idx in locked) solution[idx] else 0 })
    }
    var selected by remember { mutableIntStateOf(0) }

    LaunchedEffect(board) {
        val rowsOk = (0..3).all { r -> (0..3).map { c -> board[r * 4 + c] }.toSet() == setOf(1, 2, 3, 4) }
        val colsOk = (0..3).all { c -> (0..3).map { r -> board[r * 4 + c] }.toSet() == setOf(1, 2, 3, 4) }
        val ineqOk = hConstraints.all { (pos, isLess) ->
            val a = board[pos.first * 4 + pos.second]
            val b = board[pos.first * 4 + pos.second + 1]
            a > 0 && b > 0 && if (isLess) a < b else a > b
        }
        val filled = board.count { it > 0 }
        runtime.onScoreChange(filled * 12)
        runtime.onStatusText("Fill 1–4 uniquely in each row & column obeying < and >")
        if (rowsOk && colsOk && ineqOk) {
            runtime.onVictory(240, "Futoshiki inequality square solved!")
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            for (r in 0 until 4) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (c in 0 until 4) {
                        val idx = r * 4 + c
                        val v = board[idx]
                        val isLocked = idx in locked
                        val isSel = selected == idx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isLocked -> CatPuzzleCyan.copy(alpha = 0.28f)
                                        isSel -> CatPuzzleCyan.copy(alpha = 0.45f)
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                )
                                .border(1.5.dp, if (isSel) Color.White else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .clickable(enabled = !isLocked) { selected = idx }
                        ) {
                            Text(if (v == 0) "" else "$v", fontFamily = MonoFont, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        if (c < 3) {
                            val sym = hConstraints[r to c]?.let { if (it) "<" else ">" } ?: " "
                            Text(
                                text = sym,
                                fontFamily = MonoFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp,
                                color = WarningAmber,
                                modifier = Modifier.width(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            for (d in 1..4) {
                Button(
                    onClick = {
                        if (selected in 0..15 && selected !in locked) {
                            val next = board.toMutableList()
                            next[selected] = d
                            board = next
                        }
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("$d", fontSize = 18.sp) }
            }
        }
    }
}

// =========================================================================
// 19. PIPE PLUMBER (Rotate Pipes to Connect Water Flow)
// =========================================================================
// Bitmask ports: 1=N, 2=E, 4=S, 8=W
private fun rotateMask(mask: Int, turns: Int): Int {
    var m = mask
    repeat(turns % 4) {
        val next = ((m and 1) shl 1) or ((m and 2) shl 1) or ((m and 4) shl 1) or ((m and 8) shr 3)
        m = next
    }
    return m
}

@Composable
fun PipePlumberGame(runtime: GameRuntime) {
    val n = 5
    // Procedurally generate a guaranteed solvable path from (0,0) to (4,4) every stage
    val baseMasks = remember(runtime.resetSignal, runtime.stage) {
        val rng = Random(runtime.stage * 613 + runtime.resetSignal * 29 + runtime.difficulty)
        val path = mutableListOf(0 to 0)
        val visited = mutableSetOf(0 to 0)
        var r = 0
        var c = 0
        var guard = 0
        while ((r != n - 1 || c != n - 1) && guard++ < 80) {
            val candidates = listOf(r + 1 to c, r to c + 1, r - 1 to c, r to c - 1).filter { (nr, nc) ->
                nr in 0 until n && nc in 0 until n && (nr to nc) !in visited
            }
            if (candidates.isEmpty()) break
            val forward = candidates.filter { (nr, nc) -> nr >= r && nc >= c }
            val pick = if (forward.isNotEmpty() && (rng.nextFloat() < 0.72f || path.size > 12)) {
                forward[rng.nextInt(forward.size)]
            } else {
                candidates[rng.nextInt(candidates.size)]
            }
            path.add(pick)
            visited.add(pick)
            r = pick.first
            c = pick.second
        }
        // Fallback deterministic staircase if walk dead-ended before (4,4)
        val finalPath = if (path.last() == (n - 1 to n - 1)) path else {
            val fb = mutableListOf(0 to 0)
            var fr = 0; var fc = 0
            while (fr < n - 1 || fc < n - 1) {
                if (fr < n - 1 && (fc == n - 1 || rng.nextBoolean())) fr++ else fc++
                fb.add(fr to fc)
            }
            fb
        }
        val masks = IntArray(n * n) { listOf(5, 3, 7).random(rng) }
        for (i in finalPath.indices) {
            var m = 0
            val (prCur, pcCur) = finalPath[i]
            if (i == 0) m = m or 8 // West source inlet
            if (i == finalPath.lastIndex) m = m or 2 // East drain outlet
            if (i > 0) {
                val (pr, pc) = finalPath[i - 1]
                m = m or when {
                    pr == prCur - 1 -> 1; pc == pcCur + 1 -> 2; pr == prCur + 1 -> 4; else -> 8
                }
            }
            if (i < finalPath.lastIndex) {
                val (nr, nc) = finalPath[i + 1]
                m = m or when {
                    nr == prCur - 1 -> 1; nc == pcCur + 1 -> 2; nr == prCur + 1 -> 4; else -> 8
                }
            }
            masks[prCur * n + pcCur] = m
        }
        masks.map { rotateMask(it, rng.nextInt(1, 4)) }
    }
    var masks by remember(baseMasks) { mutableStateOf(baseMasks) }
    var rotations by remember(baseMasks) { mutableIntStateOf(0) }

    val flooded = remember(masks) {
        val vis = mutableSetOf<Int>()
        if ((masks[0] and 8) != 0) {
            val q = ArrayDeque<Int>()
            q.add(0); vis.add(0)
            while (q.isNotEmpty()) {
                val u = q.removeFirst()
                val r = u / n; val c = u % n; val m = masks[u]
                if ((m and 1) != 0 && r > 0 && (masks[(r - 1) * n + c] and 4) != 0 && vis.add((r - 1) * n + c)) q.add((r - 1) * n + c)
                if ((m and 2) != 0 && c < n - 1 && (masks[r * n + c + 1] and 8) != 0 && vis.add(r * n + c + 1)) q.add(r * n + c + 1)
                if ((m and 4) != 0 && r < n - 1 && (masks[(r + 1) * n + c] and 1) != 0 && vis.add((r + 1) * n + c)) q.add((r + 1) * n + c)
                if ((m and 8) != 0 && c > 0 && (masks[r * n + c - 1] and 2) != 0 && vis.add(r * n + c - 1)) q.add(r * n + c - 1)
            }
        }
        vis
    }

    LaunchedEffect(flooded) {
        val score = flooded.size * 15
        runtime.onScoreChange(score)
        runtime.onStatusText("Tap pipes to rotate • Connect top-left IN to bottom-right OUT")
        if ((n * n - 1) in flooded && (masks.last() and 2) != 0) {
            runtime.onVictory(score + (160 - rotations * 2).coerceAtLeast(40), "Water flow restored in $rotations turns!")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 350.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0 until n) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until n) {
                        val idx = r * n + c
                        val m = masks[idx]
                        val wet = idx in flooded
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(
                                    1.5.dp,
                                    if (idx == 0) SuccessGreen else if (idx == n * n - 1) WarningAmber else Color.Transparent,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable(enabled = !runtime.isPaused) {
                                    val next = masks.toMutableList()
                                    next[idx] = rotateMask(m, 1)
                                    masks = next
                                    rotations++
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val col = if (wet) CatPuzzleCyan else Color(0xFF64748B)
                                val sw = size.minDimension * 0.24f
                                if ((m and 1) != 0) drawLine(col, Offset(cx, cy), Offset(cx, 0f), sw, StrokeCap.Round)
                                if ((m and 2) != 0) drawLine(col, Offset(cx, cy), Offset(size.width, cy), sw, StrokeCap.Round)
                                if ((m and 4) != 0) drawLine(col, Offset(cx, cy), Offset(cx, size.height), sw, StrokeCap.Round)
                                if ((m and 8) != 0) drawLine(col, Offset(cx, cy), Offset(0f, cy), sw, StrokeCap.Round)
                                drawCircle(col, radius = sw * 0.52f, center = Offset(cx, cy))
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 20. SOKOBAN WAREHOUSE (Multi-Level Crate Pushing)
// =========================================================================
private val SOKOBAN_MAPS = listOf(
    listOf(
        "#######",
        "#..G..#",
        "#.#B#.#",
        "#..P..#",
        "#.#B#.#",
        "#..G..#",
        "#######"
    ),
    listOf(
        "#######",
        "#G...G#",
        "#.B.B.#",
        "#..P..#",
        "#..B..#",
        "#..G..#",
        "#######"
    ),
    listOf(
        "#######",
        "#G.G..#",
        "#.BB#.#",
        "#..P..#",
        "#.#B..#",
        "#..G..#",
        "#######"
    )
)

@Composable
fun SokobanGame(runtime: GameRuntime) {
    val map = remember(runtime.resetSignal, runtime.difficulty, runtime.stage) {
        val raw = SOKOBAN_MAPS[(runtime.stage - 1 + runtime.resetSignal + runtime.difficulty - 1) % SOKOBAN_MAPS.size]
        val flipH = ((runtime.stage / SOKOBAN_MAPS.size) % 2) == 1
        val flipV = ((runtime.stage / (SOKOBAN_MAPS.size * 2)) % 2) == 1
        val horiz = if (flipH) raw.map { it.reversed() } else raw
        if (flipV) horiz.reversed() else horiz
    }
    val h = map.size
    val w = map[0].length
    val walls = remember(map) { (0 until h).flatMap { r -> (0 until w).filter { c -> map[r][c] == '#' }.map { r to it } }.toSet() }
    val goals = remember(map) { (0 until h).flatMap { r -> (0 until w).filter { c -> map[r][c] == 'G' }.map { r to it } }.toSet() }
    val initBoxes = remember(map) { (0 until h).flatMap { r -> (0 until w).filter { c -> map[r][c] == 'B' }.map { r to it } }.toSet() }
    val initPlayer = remember(map) { (0 until h).flatMap { r -> (0 until w).filter { c -> map[r][c] == 'P' }.map { r to it } }.first() }

    var player by remember(map) { mutableStateOf(initPlayer) }
    var boxes by remember(map) { mutableStateOf(initBoxes) }
    var steps by remember(map) { mutableIntStateOf(0) }

    LaunchedEffect(boxes, steps) {
        val parked = boxes.count { it in goals }
        val score = parked * 60 + (60 - steps).coerceAtLeast(0)
        runtime.onScoreChange(score)
        runtime.onStatusText("Crates on targets: $parked/${goals.size} • Steps: $steps")
        if (parked == goals.size && goals.isNotEmpty()) {
            runtime.onVictory(score + 120, "Warehouse organized in $steps steps!")
        }
    }

    fun step(dr: Int, dc: Int) {
        if (runtime.isPaused) return
        val nr = player.first + dr; val nc = player.second + dc
        val nextPos = nr to nc
        if (nextPos in walls) return
        if (nextPos in boxes) {
            val beyond = (nr + dr) to (nc + dc)
            if (beyond in walls || beyond in boxes) return
            boxes = (boxes - nextPos) + beyond
        }
        player = nextPos
        steps++
    }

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
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0E1428))
                .padding(6.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxSize()) {
                for (r in 0 until h) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until w) {
                            val pos = r to c
                            val isWall = pos in walls
                            val isGoal = pos in goals
                            val isBox = pos in boxes
                            val isPlayer = pos == player
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when {
                                            isWall -> Color(0xFF2B3556)
                                            isBox && isGoal -> SuccessGreen
                                            isBox -> WarningAmber
                                            isGoal -> CatStrategyGold.copy(alpha = 0.25f)
                                            else -> Color(0xFF141C35)
                                        }
                                    )
                            ) {
                                when {
                                    isPlayer -> Text("●", color = CatPuzzleCyan, fontSize = 22.sp)
                                    isBox -> Text("■", color = Color.Black, fontSize = 18.sp)
                                    isGoal -> Text("◎", color = WarningAmber, fontSize = 18.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        ArcadeDPad(
            onUp = { step(-1, 0) },
            onDown = { step(1, 0) },
            onLeft = { step(0, -1) },
            onRight = { step(0, 1) },
            accent = CatPuzzleCyan
        )
    }
}
