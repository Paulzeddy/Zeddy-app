package com.example.games.puzzle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameRuntime
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

// =========================================================================
// 11. MOSAIC JIGSAW (Tile Swapping Geometric Art Puzzle)
// =========================================================================
@Composable
fun MosaicJigsawGame(runtime: GameRuntime) {
    val gridN = 2 + runtime.difficulty // 3x3, 4x4, 5x5
    val total = gridN * gridN
    var tiles by remember(runtime.resetSignal, gridN) {
        mutableStateOf((0 until total).shuffled().let { if (it == (0 until total).toList()) it.reversed() else it })
    }
    var selected by remember { mutableIntStateOf(-1) }
    var swaps by remember { mutableIntStateOf(0) }
    var showPreview by remember { mutableStateOf(false) }

    LaunchedEffect(tiles) {
        val correct = tiles.indices.count { tiles[it] == it }
        val score = (correct * 20 - swaps * 2).coerceAtLeast(0)
        runtime.onScoreChange(score)
        runtime.onStatusText("Correct pieces: $correct/$total • Swaps: $swaps")
        if (correct == total) {
            runtime.onVictory(score + 120 * runtime.difficulty, "Geometric mosaic assembled in $swaps swaps!")
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FilterChip(
            selected = showPreview,
            onClick = { showPreview = !showPreview },
            label = { Text(if (showPreview) "Hide Reference Order" else "Peek Reference") }
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 350.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(6.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxSize()) {
                for (r in 0 until gridN) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until gridN) {
                            val pos = r * gridN + c
                            val pieceId = if (showPreview) pos else tiles[pos]
                            val pRow = pieceId / gridN
                            val pCol = pieceId % gridN
                            val hue1 = Color(
                                red = (0.15f + 0.7f * (pCol.toFloat() / gridN)),
                                green = (0.25f + 0.65f * (1f - pRow.toFloat() / gridN)),
                                blue = (0.85f - 0.3f * (pCol.toFloat() / gridN))
                            )
                            val hue2 = Color(
                                red = (0.85f - 0.4f * (pRow.toFloat() / gridN)),
                                green = (0.18f + 0.55f * (pCol.toFloat() / gridN)),
                                blue = (0.4f + 0.5f * (pRow.toFloat() / gridN))
                            )
                            val isSel = selected == pos && !showPreview
                            val inPlace = tiles[pos] == pos
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Brush.linearGradient(listOf(hue1, hue2)))
                                    .border(
                                        if (isSel) 3.dp else 1.dp,
                                        if (isSel) Color.White else if (inPlace) SuccessGreen else Color.Black.copy(alpha = 0.25f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable(enabled = !showPreview && !runtime.isPaused) {
                                        if (selected < 0) selected = pos
                                        else if (selected == pos) selected = -1
                                        else {
                                            val next = tiles.toMutableList()
                                            val tmp = next[selected]
                                            next[selected] = next[pos]
                                            next[pos] = tmp
                                            tiles = next
                                            selected = -1
                                            swaps++
                                        }
                                    }
                            ) {
                                Text(
                                    text = "${pieceId + 1}",
                                    fontFamily = MonoFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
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
// 12. ANAGRAM BLITZ (Timed Word Unscrambler)
// =========================================================================
private val ANAGRAM_BANK = listOf(
    "PLANET", "ROCKET", "GALAXY", "PUZZLE", "ARCADE", "WIZARD", "CASTLE", "DRAGON",
    "KNIGHT", "MIRROR", "QUARTZ", "SILVER", "JUNGLE", "ISLAND", "BRIDGE", "CANYON",
    "STREAM", "FALCON", "SHADOW", "CRYSTAL", "HORIZON", "COMPASS", "DIAMOND", "PHOENIX",
    "GRAVITY", "VOLTAGE", "SPECTRUM", "VICTORY", "THUNDER", "NEBULA"
)

@Composable
fun AnagramBlitzGame(runtime: GameRuntime) {
    val words = remember(runtime.resetSignal) { ANAGRAM_BANK.shuffled() }
    var wordIndex by remember { mutableIntStateOf(0) }
    val target = words[wordIndex % words.size]
    var scrambled by remember(wordIndex) {
        mutableStateOf(target.toList().shuffled().let { if (it.joinToString("") == target) it.reversed() else it })
    }
    var usedIndices by remember(wordIndex) { mutableStateOf<List<Int>>(emptyList()) }
    var timeLeft by remember { mutableIntStateOf(55 - runtime.difficulty * 8) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }

    val builtWord = usedIndices.map { scrambled[it] }.joinToString("")

    LaunchedEffect(runtime.isPaused) {
        while (timeLeft > 0) {
            delay(1000L)
            if (!runtime.isPaused) {
                timeLeft--
                runtime.onStatusText("Time: ${timeLeft}s • Streak: ${streak}x")
                if (timeLeft <= 0) {
                    if (score >= 120) runtime.onVictory(score, "Solved $wordIndex anagrams!")
                    else runtime.onGameOver(score, "Time's up! Word was $target")
                }
            }
        }
    }

    LaunchedEffect(builtWord) {
        if (builtWord == target) {
            streak++
            score += target.length * 10 + streak * 10
            timeLeft += 4
            runtime.onScoreChange(score)
            wordIndex++
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Text(
            text = "UNSCRAMBLE THE WORD",
            style = MaterialTheme.typography.labelMedium,
            color = CatPuzzleCyan
        )

        // Answer slots
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in target.indices) {
                val ch = builtWord.getOrNull(i)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (ch != null) CatPuzzleCyan.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainer)
                        .border(1.5.dp, CatPuzzleCyan.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                ) {
                    Text(ch?.toString() ?: "", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Scrambled letter tiles
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            scrambled.forEachIndexed { idx, ch ->
                val used = idx in usedIndices
                Surface(
                    onClick = { if (!used && !runtime.isPaused) usedIndices = usedIndices + idx },
                    shape = RoundedCornerShape(12.dp),
                    color = if (used) MaterialTheme.colorScheme.surfaceContainer else CatPuzzleCyan,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = ch.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (used) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f) else Color.Black
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { usedIndices = usedIndices.dropLast(1) }) { Text("Backspace") }
            OutlinedButton(onClick = { usedIndices = emptyList() }) { Text("Clear") }
            FilledTonalButton(onClick = { streak = 0; wordIndex++ }) { Text("Skip") }
        }
    }
}

// =========================================================================
// 13. 15-SLIDE PUZZLE (Guaranteed Solvable Shuffle)
// =========================================================================
@Composable
fun Slide15Game(runtime: GameRuntime) {
    val n = if (runtime.difficulty == 1) 3 else 4
    val total = n * n
    var board by remember(runtime.resetSignal, n) {
        val arr = (1 until total).toMutableList().apply { add(0) }
        var blank = total - 1
        repeat(80 * runtime.difficulty) {
            val r = blank / n; val c = blank % n
            val adj = listOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1)
                .filter { (nr, nc) -> nr in 0 until n && nc in 0 until n }
                .map { (nr, nc) -> nr * n + nc }
            val pick = adj.random()
            arr[blank] = arr[pick]
            arr[pick] = 0
            blank = pick
        }
        mutableStateOf(arr.toList())
    }
    var moves by remember { mutableIntStateOf(0) }

    LaunchedEffect(board) {
        val inPlace = (0 until total - 1).count { board[it] == it + 1 }
        val score = (inPlace * 15 - moves / 2).coerceAtLeast(0)
        runtime.onScoreChange(score)
        runtime.onStatusText("Moves: $moves • Ordered: $inPlace/${total - 1}")
        if (inPlace == total - 1 && board.last() == 0) {
            runtime.onVictory(250 + (120 - moves).coerceAtLeast(20), "Solved in $moves slides!")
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
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0 until n) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until n) {
                        val idx = r * n + c
                        val v = board[idx]
                        val correct = v == idx + 1
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        v == 0 -> Color.Transparent
                                        correct -> SuccessGreen.copy(alpha = 0.3f)
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                )
                                .border(
                                    1.5.dp,
                                    if (v == 0) Color.Transparent else if (correct) SuccessGreen else CatPuzzleCyan.copy(alpha = 0.45f),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable(enabled = v != 0 && !runtime.isPaused) {
                                    val blank = board.indexOf(0)
                                    val br = blank / n; val bc = blank % n
                                    if (abs(r - br) + abs(c - bc) == 1) {
                                        val next = board.toMutableList()
                                        next[blank] = v
                                        next[idx] = 0
                                        board = next
                                        moves++
                                    }
                                }
                        ) {
                            if (v != 0) {
                                Text(
                                    text = "$v",
                                    fontFamily = MonoFont,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (correct) SuccessGreen else MaterialTheme.colorScheme.onSurface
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
// 14. FLOW CONNECT (Connect Matching Color Endpoints Without Crossing)
// =========================================================================
private data class FlowLevel(val n: Int, val pairs: List<Pair<Int, Int>>)

private val FLOW_LEVELS = listOf(
    FlowLevel(5, listOf(0 to 20, 1 to 17, 4 to 24, 6 to 18)),
    FlowLevel(5, listOf(0 to 22, 2 to 14, 4 to 24, 10 to 21)),
    FlowLevel(5, listOf(0 to 12, 3 to 23, 4 to 19, 15 to 22))
)
private val FLOW_COLORS = listOf(CatPuzzleCyan, CatArcadeCoral, CatStrategyGold, CatBrainMint, CatCasualViolet)

private fun rotateFlowIdx(idx: Int, n: Int, turns: Int): Int {
    var r = idx / n
    var c = idx % n
    repeat(turns % 4) {
        val nr = c
        val nc = n - 1 - r
        r = nr
        c = nc
    }
    return r * n + c
}

@Composable
fun FlowConnectGame(runtime: GameRuntime) {
    val level = remember(runtime.resetSignal, runtime.difficulty, runtime.stage) {
        val base = FLOW_LEVELS[(runtime.stage - 1 + runtime.resetSignal + runtime.difficulty) % FLOW_LEVELS.size]
        val rot = (runtime.stage - 1 + runtime.resetSignal) % 4
        if (rot == 0) base else FlowLevel(
            base.n,
            base.pairs.map { (a, b) -> rotateFlowIdx(a, base.n, rot) to rotateFlowIdx(b, base.n, rot) }
        )
    }
    val n = level.n
    var paths by remember(level) { mutableStateOf<Map<Int, List<Int>>>(emptyMap()) }
    var activeColor by remember(level) { mutableIntStateOf(-1) }

    val endpointMap = remember(level) {
        buildMap {
            level.pairs.forEachIndexed { colorIdx, (a, b) ->
                put(a, colorIdx); put(b, colorIdx)
            }
        }
    }

    val completedCount = level.pairs.indices.count { c ->
        val p = paths[c].orEmpty()
        val (a, b) = level.pairs[c]
        p.size >= 2 && ((p.first() == a && p.last() == b) || (p.first() == b && p.last() == a))
    }

    LaunchedEffect(completedCount) {
        val score = completedCount * 50
        runtime.onScoreChange(score)
        runtime.onStatusText("Connected $completedCount/${level.pairs.size} pairs • Tap dot, then trace adjacent tiles")
        if (completedCount == level.pairs.size) {
            runtime.onVictory(score + 100, "All neon energy flows linked!")
        }
    }

    fun cellOwner(idx: Int): Int? =
        endpointMap[idx] ?: paths.entries.firstOrNull { idx in it.value }?.key

    fun tapCell(idx: Int) {
        if (runtime.isPaused) return
        val ep = endpointMap[idx]
        if (ep != null) {
            val curPath = paths[activeColor].orEmpty()
            if (activeColor == ep && curPath.isNotEmpty()) {
                val last = curPath.last()
                val adj = abs(last / n - idx / n) + abs(last % n - idx % n) == 1
                if (adj && idx !in curPath) {
                    paths = paths + (ep to (curPath + idx))
                    activeColor = -1
                    return
                }
            }
            activeColor = ep
            paths = paths + (ep to listOf(idx))
            return
        }
        if (activeColor >= 0) {
            val curPath = paths[activeColor].orEmpty()
            if (curPath.isNotEmpty()) {
                val last = curPath.last()
                val adj = abs(last / n - idx / n) + abs(last % n - idx % n) == 1
                val occupiedByOther = paths.any { (k, v) -> k != activeColor && idx in v }
                if (adj && !occupiedByOther) {
                    val trimmed = if (idx in curPath) curPath.take(curPath.indexOf(idx) + 1) else curPath + idx
                    paths = paths + (activeColor to trimmed)
                }
            }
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
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0 until n) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until n) {
                        val idx = r * n + c
                        val owner = cellOwner(idx)
                        val isEp = idx in endpointMap
                        val col = if (owner != null) FLOW_COLORS[owner % FLOW_COLORS.size] else MaterialTheme.colorScheme.surfaceContainerHigh
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (owner != null) col.copy(alpha = if (isEp) 0.45f else 0.7f) else col)
                                .border(
                                    if (owner == activeColor && activeColor >= 0) 2.dp else 0.5.dp,
                                    if (owner != null) col else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { tapCell(idx) }
                        ) {
                            if (isEp) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(2.dp, Color.White, CircleShape)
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
// 15. CONSTELLATION DOTS (Ordered Star Tracing)
// =========================================================================
private val CONSTELLATIONS = listOf(
    "Diamond Star" to listOf(0.5f to 0.1f, 0.85f to 0.35f, 0.72f to 0.82f, 0.5f to 0.62f, 0.28f to 0.82f, 0.15f to 0.35f, 0.5f to 0.38f, 0.5f to 0.15f),
    "Rocket Ship" to listOf(0.5f to 0.08f, 0.7f to 0.3f, 0.7f to 0.65f, 0.88f to 0.85f, 0.62f to 0.78f, 0.5f to 0.92f, 0.38f to 0.78f, 0.12f to 0.85f, 0.3f to 0.65f, 0.3f to 0.3f),
    "Royal Crown" to listOf(0.14f to 0.78f, 0.14f to 0.28f, 0.34f to 0.52f, 0.5f to 0.16f, 0.66f to 0.52f, 0.86f to 0.28f, 0.86f to 0.78f, 0.5f to 0.78f)
)

@Composable
fun ConstellationDotsGame(runtime: GameRuntime) {
    val (name, pts) = remember(runtime.resetSignal, runtime.difficulty, runtime.stage) {
        val idx = runtime.stage - 1
        if (idx < CONSTELLATIONS.size) {
            CONSTELLATIONS[(idx + runtime.difficulty - 1) % CONSTELLATIONS.size]
        } else {
            val rng = Random(runtime.stage * 733 + runtime.resetSignal * 19 + runtime.difficulty)
            val count = 7 + (runtime.stage % 6)
            val baseAngle = rng.nextFloat() * 6.283f
            val generated = (0 until count).map { i ->
                val ang = baseAngle + i * (6.283185f / count) + (rng.nextFloat() - 0.5f) * 0.25f
                val rad = if (i % 2 == 0) 0.36f else (0.18f + rng.nextFloat() * 0.14f)
                val fx = (0.5f + kotlin.math.cos(ang.toDouble()).toFloat() * rad).coerceIn(0.12f, 0.88f)
                val fy = (0.5f + kotlin.math.sin(ang.toDouble()).toFloat() * rad).coerceIn(0.12f, 0.88f)
                fx to fy
            }
            "Nebula #${runtime.stage}" to generated
        }
    }
    var nextDot by remember(pts) { mutableIntStateOf(0) }
    var timeLeft by remember(pts) { mutableIntStateOf((24 - runtime.difficulty * 3 + (pts.size - 8).coerceAtLeast(0)).coerceAtLeast(14)) }

    LaunchedEffect(runtime.isPaused, pts) {
        while (timeLeft > 0 && nextDot < pts.size) {
            delay(1000L)
            if (!runtime.isPaused) {
                timeLeft--
                runtime.onStatusText("Tap star #${nextDot + 1} • Time: ${timeLeft}s")
                if (timeLeft <= 0) {
                    runtime.onGameOver(nextDot * 20, "Time ran out before completing $name!")
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0A1024))
            .border(1.5.dp, CatPuzzleCyan.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
    ) {
        val w = maxWidth
        val h = maxHeight

        Canvas(modifier = Modifier.fillMaxSize()) {
            for (i in 0 until (nextDot - 1).coerceAtLeast(0)) {
                val p1 = Offset(pts[i].first * size.width, pts[i].second * size.height)
                val p2 = Offset(pts[i + 1].first * size.width, pts[i + 1].second * size.height)
                drawLine(CatPuzzleCyan, p1, p2, strokeWidth = 8f, cap = StrokeCap.Round)
            }
        }

        pts.forEachIndexed { idx, (fx, fy) ->
            val connected = idx < nextDot
            val isNext = idx == nextDot
            val xOff = w * fx - 22.dp
            val yOff = h * fy - 22.dp
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(x = xOff, y = yOff)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            connected -> SuccessGreen
                            isNext -> CatPuzzleCyan
                            else -> Color(0xFF1F2A4D)
                        }
                    )
                    .border(2.dp, Color.White.copy(alpha = if (isNext) 1f else 0.35f), CircleShape)
                    .clickable(enabled = !runtime.isPaused) {
                        if (idx == nextDot) {
                            nextDot++
                            val sc = nextDot * 25 + timeLeft * 5
                            runtime.onScoreChange(sc)
                            if (nextDot >= pts.size) {
                                runtime.onVictory(sc + 80, "Constellation \"$name\" illuminated!")
                            }
                        }
                    }
            ) {
                Text(
                    text = "${idx + 1}",
                    fontFamily = MonoFont,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (connected || isNext) Color.Black else Color.White
                )
            }
        }
    }
}
