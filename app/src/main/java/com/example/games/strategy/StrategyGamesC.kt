package com.example.games.strategy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

// =========================================================================
// 51. GOMOKU (9x9 Five-in-a-Row vs Threat-Evaluating AI)
// =========================================================================
private fun gomokuWin(b: List<Int>, n: Int, who: Int): Boolean {
    val dirs = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)
    for (r in 0 until n) for (c in 0 until n) {
        if (b[r * n + c] != who) continue
        for ((dr, dc) in dirs) {
            if ((0..4).all { k ->
                val nr = r + dr * k; val nc = c + dc * k
                nr in 0 until n && nc in 0 until n && b[nr * n + nc] == who
            }) return true
        }
    }
    return false
}

@Composable
fun GomokuGame(runtime: GameRuntime) {
    val n = 9
    var board by remember { mutableStateOf(List(n * n) { 0 }) }
    var playerTurn by remember { mutableStateOf(true) }
    var moves by remember { mutableIntStateOf(0) }
    var ended by remember { mutableStateOf(false) }

    fun lineScore(b: List<Int>, idx: Int, who: Int): Int {
        val r = idx / n; val c = idx % n
        var best = 0
        for ((dr, dc) in listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)) {
            var cnt = 1
            for (s in listOf(-1, 1)) {
                var k = 1
                while (k <= 4) {
                    val nr = r + dr * k * s; val nc = c + dc * k * s
                    if (nr in 0 until n && nc in 0 until n && b[nr * n + nc] == who) { cnt++; k++ } else break
                }
            }
            if (cnt > best) best = cnt
        }
        return best
    }

    LaunchedEffect(playerTurn, ended, runtime.isTwoPlayer) {
        if (!playerTurn && !ended && !runtime.isTwoPlayer) {
            delay(280L)
            val empty = board.indices.filter { board[it] == 0 }
            if (empty.isEmpty()) {
                ended = true; runtime.onGameOver(moves * 10, "Board full — Draw!")
            } else {
                val pick = empty.maxByOrNull { idx ->
                    val aiS = lineScore(board, idx, -1)
                    val plS = lineScore(board, idx, 1)
                    val center = 8 - (abs(idx / n - 4) + abs(idx % n - 4))
                    aiS * aiS * 12 + plS * plS * 10 + center + Random.nextInt(4)
                }!!
                val next = board.toMutableList().apply { this[pick] = -1 }
                board = next
                if (gomokuWin(next, n, -1)) {
                    ended = true; runtime.onGameOver(moves * 12, "AI connected 5 stones in a row!")
                } else {
                    playerTurn = true
                    runtime.onStatusText("Your Turn (Cyan) • Align 5 stones in any direction")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        runtime.onStatusText(
            if (runtime.isTwoPlayer) "Player 1 (Cyan) Turn • Connect 5 in a row!"
            else "Place Cyan stones on 9x9 board to connect 5 in a row!"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 370.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF1A223B))
            .border(1.5.dp, CatStrategyGold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(4.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0 until n) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until n) {
                        val idx = r * n + c
                        val v = board[idx]
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(Color(0xFF11182C))
                                .clickable(enabled = (playerTurn || runtime.isTwoPlayer) && v == 0 && !ended && !runtime.isPaused) {
                                    val who = if (playerTurn) 1 else -1
                                    val next = board.toMutableList().apply { this[idx] = who }
                                    board = next
                                    moves++
                                    runtime.onScoreChange(moves * 15)
                                    if (gomokuWin(next, n, who)) {
                                        ended = true
                                        val msg = if (runtime.isTwoPlayer) {
                                            if (who == 1) "Player 1 (Cyan) connected 5 stones!"
                                            else "Player 2 (Coral) connected 5 stones!"
                                        } else "5-in-a-row Gomoku victory!"
                                        runtime.onVictory(220 + moves * 10, msg)
                                    } else if (next.none { it == 0 }) {
                                        ended = true
                                        runtime.onGameOver(moves * 10, "Board full — Draw!")
                                    } else {
                                        playerTurn = !playerTurn
                                        if (runtime.isTwoPlayer) {
                                            runtime.onStatusText(if (playerTurn) "Player 1 (Cyan) Turn" else "Player 2 (Coral) Turn")
                                        }
                                    }
                                }
                        ) {
                            if (v != 0) {
                                Box(Modifier.size(22.dp).clip(CircleShape).background(if (v == 1) CatPuzzleCyan else CatArcadeCoral))
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 52. HEX TERRITORY (6x6 Bridge Connection Strategy)
// =========================================================================
@Composable
fun HexTerritoryGame(runtime: GameRuntime) {
    val n = 6
    var board by remember { mutableStateOf(List(n * n) { 0 }) } // 1=player (Top-Bottom), -1=AI (Left-Right)
    var playerTurn by remember { mutableStateOf(true) }
    var ended by remember { mutableStateOf(false) }

    fun hexNeighbors(idx: Int): List<Int> {
        val r = idx / n; val c = idx % n
        return listOf(-1 to 0, -1 to 1, 0 to -1, 0 to 1, 1 to -1, 1 to 0).mapNotNull { (dr, dc) ->
            val nr = r + dr; val nc = c + dc
            if (nr in 0 until n && nc in 0 until n) nr * n + nc else null
        }
    }

    fun hasBridge(b: List<Int>, who: Int): Boolean {
        val q = ArrayDeque<Int>()
        val vis = mutableSetOf<Int>()
        for (i in 0 until n) {
            val start = if (who == 1) i else i * n
            if (b[start] == who) { q.add(start); vis.add(start) }
        }
        while (q.isNotEmpty()) {
            val u = q.removeFirst()
            if (who == 1 && u / n == n - 1) return true
            if (who == -1 && u % n == n - 1) return true
            hexNeighbors(u).forEach { nb ->
                if (b[nb] == who && vis.add(nb)) q.add(nb)
            }
        }
        return false
    }

    LaunchedEffect(playerTurn, ended, runtime.isTwoPlayer) {
        if (!playerTurn && !ended && !runtime.isTwoPlayer) {
            delay(320L)
            val empty = board.indices.filter { board[it] == 0 }
            if (empty.isNotEmpty()) {
                val pick = empty.maxByOrNull { idx ->
                    val adjAi = hexNeighbors(idx).count { board[it] == -1 }
                    val adjPl = hexNeighbors(idx).count { board[it] == 1 }
                    adjAi * 8 + adjPl * 5 + Random.nextInt(6)
                }!!
                val next = board.toMutableList().apply { this[pick] = -1 }
                board = next
                if (hasBridge(next, -1)) {
                    ended = true; runtime.onGameOver(next.count { it == 1 } * 12, "AI bridged Left to Right!")
                } else {
                    playerTurn = true
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        runtime.onStatusText(
            if (runtime.isTwoPlayer) "P1 (Gold: Top↔Bottom) vs P2 (Coral: Left↔Right)"
            else "Connect GOLD top-to-bottom before CORAL bridges left-to-right!"
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)).background(CatStrategyGold))
        for (r in 0 until n) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(start = (r * 10).dp)
            ) {
                for (c in 0 until n) {
                    val idx = r * n + c
                    val v = board[idx]
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                when (v) {
                                    1 -> CatStrategyGold
                                    -1 -> CatArcadeCoral
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            )
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                            .clickable(enabled = (playerTurn || runtime.isTwoPlayer) && v == 0 && !ended && !runtime.isPaused) {
                                val who = if (playerTurn) 1 else -1
                                val next = board.toMutableList().apply { this[idx] = who }
                                board = next
                                val sc = next.count { it != 0 } * 12
                                runtime.onScoreChange(sc)
                                if (hasBridge(next, who)) {
                                    ended = true
                                    val msg = if (runtime.isTwoPlayer) {
                                        if (who == 1) "Player 1 (Gold) bridged Top to Bottom!"
                                        else "Player 2 (Coral) bridged Left to Right!"
                                    } else "Gold territory bridged Top to Bottom!"
                                    runtime.onVictory(sc + 180, msg)
                                } else {
                                    playerTurn = !playerTurn
                                    if (runtime.isTwoPlayer) {
                                        runtime.onStatusText(
                                            if (playerTurn) "Player 1 (Gold: Top↔Bottom) Turn"
                                            else "Player 2 (Coral: Left↔Right) Turn"
                                        )
                                    }
                                }
                            }
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)).background(CatStrategyGold))
    }
}

// =========================================================================
// 53. DOTS & BOXES (4x4 Boxes vs AI)
// =========================================================================
@Composable
fun DotsAndBoxesGame(runtime: GameRuntime) {
    val n = 4 // 4x4 boxes, 5x5 dots
    var hEdges by remember { mutableStateOf(List((n + 1) * n) { false }) }
    var vEdges by remember { mutableStateOf(List(n * (n + 1)) { false }) }
    var owners by remember { mutableStateOf(List(n * n) { 0 }) } // 1=player, -1=AI
    var playerTurn by remember { mutableStateOf(true) }

    fun boxClosed(h: List<Boolean>, v: List<Boolean>, r: Int, c: Int): Boolean =
        h[r * n + c] && h[(r + 1) * n + c] && v[r * (n + 1) + c] && v[r * (n + 1) + c + 1]

    fun claimEdge(isH: Boolean, idx: Int, who: Int) {
        val nh = if (isH) hEdges.toMutableList().apply { this[idx] = true } else hEdges
        val nv = if (!isH) vEdges.toMutableList().apply { this[idx] = true } else vEdges
        val no = owners.toMutableList()
        var scored = 0
        for (r in 0 until n) for (c in 0 until n) {
            if (no[r * n + c] == 0 && boxClosed(nh, nv, r, c)) {
                no[r * n + c] = who
                scored++
            }
        }
        hEdges = nh; vEdges = nv; owners = no
        val pPts = no.count { it == 1 }; val aPts = no.count { it == -1 }
        runtime.onScoreChange(maxOf(pPts, aPts) * 25)
        if (no.none { it == 0 }) {
            if (runtime.isTwoPlayer) {
                val winText = when {
                    pPts > aPts -> "Player 1 (Cyan) wins $pPts to $aPts boxes!"
                    aPts > pPts -> "Player 2 (Coral) wins $aPts to $pPts boxes!"
                    else -> "Draw! Both claimed $pPts boxes!"
                }
                runtime.onVictory(maxOf(pPts, aPts) * 25 + 100, winText)
            } else {
                if (pPts >= aPts) runtime.onVictory(pPts * 25 + 100, "Claimed $pPts of 16 boxes!")
                else runtime.onGameOver(pPts * 25, "AI claimed $aPts boxes to your $pPts.")
            }
            return
        }
        val nextTurn = if (scored == 0) !playerTurn else playerTurn
        playerTurn = nextTurn
        runtime.onStatusText(
            if (runtime.isTwoPlayer) {
                val whoTurn = if (nextTurn) "P1 (Cyan)" else "P2 (Coral)"
                "$whoTurn Turn • P1: $pPts • P2: $aPts"
            } else {
                "You: $pPts boxes • AI: $aPts boxes"
            }
        )
    }

    LaunchedEffect(playerTurn, owners, runtime.isTwoPlayer) {
        if (!playerTurn && !runtime.isTwoPlayer && owners.any { it == 0 }) {
            delay(320L)
            val openH = hEdges.indices.filter { !hEdges[it] }.map { true to it }
            val openV = vEdges.indices.filter { !vEdges[it] }.map { false to it }
            val all = openH + openV
            if (all.isNotEmpty()) {
                // Prefer any edge that completes a box
                val scoring = all.firstOrNull { (isH, idx) ->
                    val nh = if (isH) hEdges.toMutableList().apply { this[idx] = true } else hEdges
                    val nv = if (!isH) vEdges.toMutableList().apply { this[idx] = true } else vEdges
                    (0 until n).any { r -> (0 until n).any { c -> owners[r * n + c] == 0 && boxClosed(nh, nv, r, c) } }
                } ?: all.random()
                claimEdge(scoring.first, scoring.second, -1)
            }
        }
    }

    LaunchedEffect(Unit) {
        runtime.onStatusText(
            if (runtime.isTwoPlayer) "P1 (Cyan) Turn • Tap edges to close boxes!"
            else "Tap dashed segments between dots to close boxes!"
        )
    }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        for (r in 0..n) {
            // Dot + Horizontal edge row
            Row(verticalAlignment = Alignment.CenterVertically) {
                for (c in 0..n) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(Color.White))
                    if (c < n) {
                        val idx = r * n + c
                        val drawn = hEdges[idx]
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .height(18.dp)
                                .clickable(enabled = (playerTurn || runtime.isTwoPlayer) && !drawn && !runtime.isPaused) {
                                    claimEdge(true, idx, if (playerTurn) 1 else -1)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(if (drawn) 6.dp else 3.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(if (drawn) CatStrategyGold else Color.White.copy(alpha = 0.16f))
                            )
                        }
                    }
                }
            }
            // Vertical edges + Box interiors
            if (r < n) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    for (c in 0..n) {
                        val vIdx = r * (n + 1) + c
                        val drawn = vEdges[vIdx]
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(52.dp)
                                .clickable(enabled = (playerTurn || runtime.isTwoPlayer) && !drawn && !runtime.isPaused) {
                                    claimEdge(false, vIdx, if (playerTurn) 1 else -1)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                Modifier
                                    .width(if (drawn) 6.dp else 3.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(if (drawn) CatStrategyGold else Color.White.copy(alpha = 0.16f))
                            )
                        }
                        if (c < n) {
                            val own = owners[r * n + c]
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when (own) {
                                            1 -> CatPuzzleCyan.copy(alpha = 0.45f)
                                            -1 -> CatArcadeCoral.copy(alpha = 0.45f)
                                            else -> Color.Transparent
                                        }
                                    )
                            ) {
                                if (own != 0) Text(if (own == 1) "YOU" else "AI", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 54. MANCALA KALAH (14-Pit Sowing Board vs AI)
// =========================================================================
@Composable
fun MancalaGame(runtime: GameRuntime) {
    // 0..5 = player pits (left->right), 6 = player store, 7..12 = AI pits (right->left), 13 = AI store
    var pits by remember { mutableStateOf(List(14) { i -> if (i == 6 || i == 13) 0 else 4 }) }
    var playerTurn by remember { mutableStateOf(true) }
    var ended by remember { mutableStateOf(false) }

    fun sow(startPit: Int, isPlayer: Boolean) {
        val next = pits.toMutableList()
        var stones = next[startPit]
        if (stones == 0) return
        next[startPit] = 0
        var idx = startPit
        while (stones > 0) {
            idx = (idx + 1) % 14
            if (isPlayer && idx == 13) continue
            if (!isPlayer && idx == 6) continue
            next[idx]++
            stones--
        }
        // Capture opposite pit if landed in own empty pit
        if (isPlayer && idx in 0..5 && next[idx] == 1 && next[12 - idx] > 0) {
            next[6] += next[12 - idx] + 1
            next[idx] = 0; next[12 - idx] = 0
        } else if (!isPlayer && idx in 7..12 && next[idx] == 1 && next[12 - idx] > 0) {
            next[13] += next[12 - idx] + 1
            next[idx] = 0; next[12 - idx] = 0
        }
        // Check end of game
        val pSum = (0..5).sumOf { next[it] }
        val aSum = (7..12).sumOf { next[it] }
        if (pSum == 0 || aSum == 0) {
            next[6] += pSum; next[13] += aSum
            for (i in 0..5) next[i] = 0
            for (i in 7..12) next[i] = 0
            pits = next
            ended = true
            runtime.onScoreChange(next[6] * 10)
            if (next[6] >= next[13]) runtime.onVictory(next[6] * 10 + 100, "Mancala victory! ${next[6]} to ${next[13]} stones!")
            else runtime.onGameOver(next[6] * 10, "AI collected ${next[13]} stones to your ${next[6]}.")
            return
        }
        pits = next
        runtime.onScoreChange(next[6] * 10)
        val extraTurn = (isPlayer && idx == 6) || (!isPlayer && idx == 13)
        if (!extraTurn) playerTurn = !isPlayer
        runtime.onStatusText(if (extraTurn) "Extra Turn! Landed in Store!" else if (playerTurn) "Your Turn • Tap a bottom pit" else "AI Turn...")
    }

    LaunchedEffect(playerTurn, pits, ended) {
        if (!playerTurn && !ended) {
            delay(480L)
            val valid = (7..12).filter { pits[it] > 0 }
            if (valid.isNotEmpty()) {
                val extra = valid.firstOrNull { (it + pits[it]) % 14 == 13 }
                sow(extra ?: valid.random(), false)
            }
        }
    }

    LaunchedEffect(Unit) { runtime.onStatusText("Tap any of your bottom 6 pits to sow stones counter-clockwise!") }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.5.dp, CatStrategyGold.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // AI Store (left)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(50.dp)
                    .height(144.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CatArcadeCoral.copy(alpha = 0.25f))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("AI", style = MaterialTheme.typography.labelSmall, color = CatArcadeCoral)
                    Text("${pits[13]}", fontFamily = MonoFont, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = CatArcadeCoral)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Top row: AI pits 12 downTo 7
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 12 downTo 7) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF1F2742))
                        ) {
                            Text("${pits[i]}", fontFamily = MonoFont, fontWeight = FontWeight.Bold, color = CatArcadeCoral)
                        }
                    }
                }
                // Bottom row: Player pits 0..5
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 0..5) {
                        val canTap = playerTurn && pits[i] > 0 && !ended && !runtime.isPaused
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (canTap) CatStrategyGold.copy(alpha = 0.28f) else Color(0xFF151C30))
                                .border(1.dp, if (canTap) CatStrategyGold else Color.Transparent, RoundedCornerShape(14.dp))
                                .clickable(enabled = canTap) { sow(i, true) }
                        ) {
                            Text("${pits[i]}", fontFamily = MonoFont, fontWeight = FontWeight.ExtraBold, color = CatStrategyGold)
                        }
                    }
                }
            }

            // Player Store (right)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(50.dp)
                    .height(144.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CatStrategyGold.copy(alpha = 0.25f))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("YOU", style = MaterialTheme.typography.labelSmall, color = CatStrategyGold)
                    Text("${pits[6]}", fontFamily = MonoFont, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = CatStrategyGold)
                }
            }
        }
    }
}

// =========================================================================
// 55. NAVAL BATTLESHIP (8x8 Hidden Fleet Radar Hunt)
// =========================================================================
@Composable
fun BattleshipGame(runtime: GameRuntime) {
    val shipCells = remember(runtime.resetSignal) {
        val occupied = mutableSetOf<Int>()
        for (len in listOf(4, 3, 3, 2, 2)) {
            var placed = false
            repeat(80) {
                if (placed) return@repeat
                val horiz = Random.nextBoolean()
                val r0 = Random.nextInt(if (horiz) 8 else 9 - len)
                val c0 = Random.nextInt(if (horiz) 9 - len else 8)
                val cells = (0 until len).map { k -> (r0 + if (horiz) 0 else k) * 8 + (c0 + if (horiz) k else 0) }
                if (cells.none { it in occupied }) {
                    occupied.addAll(cells)
                    placed = true
                }
            }
        }
        occupied.toSet()
    }
    var fired by remember(shipCells) { mutableStateOf<Set<Int>>(emptySet()) }
    val maxAmmo = 44 - runtime.difficulty * 5

    LaunchedEffect(fired) {
        val hits = fired.count { it in shipCells }
        val left = maxAmmo - fired.size
        val score = hits * 25
        runtime.onScoreChange(score)
        runtime.onStatusText("Hits: $hits/${shipCells.size} • Torpedoes left: $left")
        if (hits == shipCells.size) {
            runtime.onVictory(score + left * 10, "Entire enemy fleet sunk with $left torpedoes left!")
        } else if (left <= 0) {
            runtime.onGameOver(score, "Out of torpedoes! Found $hits/${shipCells.size} ship segments.")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 365.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF071626))
            .border(2.dp, CatPuzzleCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(6.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0 until 8) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until 8) {
                        val idx = r * 8 + c
                        val shot = idx in fired
                        val isHit = shot && idx in shipCells
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when {
                                        isHit -> CatArcadeCoral
                                        shot -> Color(0xFF1A2D46)
                                        else -> Color(0xFF0E233A)
                                    }
                                )
                                .clickable(enabled = !shot && !runtime.isPaused) { fired = fired + idx }
                        ) {
                            if (isHit) Text("✕", color = Color.White, fontWeight = FontWeight.ExtraBold)
                            else if (shot) Box(Modifier.size(7.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f)))
                        }
                    }
                }
            }
        }
    }
}
