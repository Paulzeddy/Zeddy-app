package com.example.games.strategy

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameRuntime
import com.example.ui.theme.*
import kotlin.math.abs
import kotlin.random.Random

// =========================================================================
// 56. FOUR-COLOR MAP (Planar Graph Coloring)
// =========================================================================
@Composable
fun MapColoringGame(runtime: GameRuntime) {
    val nodes = remember {
        listOf(
            0.50f to 0.14f, 0.20f to 0.30f, 0.80f to 0.30f,
            0.50f to 0.42f, 0.15f to 0.62f, 0.85f to 0.62f,
            0.35f to 0.72f, 0.65f to 0.72f, 0.50f to 0.90f
        )
    }
    val edges = remember {
        listOf(
            0 to 1, 0 to 2, 0 to 3,
            1 to 3, 2 to 3, 1 to 4, 2 to 5,
            3 to 4, 3 to 5, 3 to 6, 3 to 7,
            4 to 6, 5 to 7, 6 to 7, 6 to 8, 7 to 8, 4 to 8, 5 to 8
        )
    }
    val palette = listOf(CatPuzzleCyan, CatArcadeCoral, CatStrategyGold, CatBrainMint)
    var nodeColors by remember { mutableStateOf(List(nodes.size) { -1 }) }
    var activeBrush by remember { mutableIntStateOf(0) }

    val conflicts = remember(nodeColors) {
        edges.count { (a, b) -> nodeColors[a] >= 0 && nodeColors[a] == nodeColors[b] }
    }
    val colored = nodeColors.count { it >= 0 }

    LaunchedEffect(nodeColors) {
        val score = (colored * 20 - conflicts * 15).coerceAtLeast(0)
        runtime.onScoreChange(score)
        runtime.onStatusText("Colored: $colored/${nodes.size} • Clashes: $conflicts • No linked regions may match")
        if (colored == nodes.size && conflicts == 0) {
            runtime.onVictory(220, "Clean 4-color planar map solved!")
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 350.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0B1124))
                .border(1.5.dp, CatStrategyGold.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
        ) {
            val w = maxWidth; val h = maxHeight
            Canvas(modifier = Modifier.fillMaxSize()) {
                edges.forEach { (a, b) ->
                    val clash = nodeColors[a] >= 0 && nodeColors[a] == nodeColors[b]
                    drawLine(
                        color = if (clash) DangerRed else Color.White.copy(alpha = 0.25f),
                        start = Offset(nodes[a].first * size.width, nodes[a].second * size.height),
                        end = Offset(nodes[b].first * size.width, nodes[b].second * size.height),
                        strokeWidth = if (clash) 8f else 4f
                    )
                }
            }
            nodes.forEachIndexed { idx, (fx, fy) ->
                val c = nodeColors[idx]
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset(w * fx - 24.dp, h * fy - 24.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (c >= 0) palette[c] else Color(0xFF202B4A))
                        .border(2.dp, Color.White, CircleShape)
                        .clickable(enabled = !runtime.isPaused) {
                            val next = nodeColors.toMutableList()
                            next[idx] = activeBrush
                            nodeColors = next
                        }
                ) {
                    Text("${idx + 1}", fontWeight = FontWeight.Bold, color = if (c >= 0) Color.Black else Color.White)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            palette.forEachIndexed { idx, col ->
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(col)
                        .border(if (activeBrush == idx) 4.dp else 1.dp, Color.White, CircleShape)
                        .clickable { activeBrush = idx }
                )
            }
        }
    }
}

// =========================================================================
// 57. TERRITORY FLOOD (10x10 Flood-It)
// =========================================================================
@Composable
fun TerritoryFloodGame(runtime: GameRuntime) {
    val n = 10
    val palette = listOf(CatPuzzleCyan, CatArcadeCoral, CatStrategyGold, CatBrainMint, CatCasualViolet, Color(0xFF3B82F6))
    var board by remember { mutableStateOf(List(n * n) { Random.nextInt(palette.size) }) }
    val maxMoves = 25 - runtime.difficulty * 3
    var moves by remember { mutableIntStateOf(0) }

    fun flood(b: List<Int>, newColor: Int): List<Int> {
        val oldColor = b[0]
        if (oldColor == newColor) return b
        val next = b.toMutableList()
        val q = ArrayDeque<Int>()
        val vis = mutableSetOf<Int>()
        q.add(0); vis.add(0)
        while (q.isNotEmpty()) {
            val u = q.removeFirst()
            next[u] = newColor
            val r = u / n; val c = u % n
            listOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1).forEach { (nr, nc) ->
                if (nr in 0 until n && nc in 0 until n) {
                    val ni = nr * n + nc
                    if (b[ni] == oldColor && vis.add(ni)) q.add(ni)
                }
            }
        }
        return next
    }

    LaunchedEffect(board, moves) {
        val unified = board.all { it == board[0] }
        val dominant = board.count { it == board[0] }
        runtime.onScoreChange(dominant * 2)
        runtime.onStatusText("Moves: $moves/$maxMoves • Flood from top-left to unify board")
        if (unified) {
            runtime.onVictory(220 + (maxMoves - moves) * 15, "Entire board flooded in $moves moves!")
        } else if (moves >= maxMoves) {
            runtime.onGameOver(dominant * 2, "Out of moves! Covered $dominant/100 tiles.")
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 350.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0A0F20))
                .padding(5.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0 until n) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until n) {
                            Box(Modifier.weight(1f).fillMaxHeight().background(palette[board[r * n + c]]))
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            palette.forEachIndexed { idx, col ->
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(col)
                        .border(2.dp, Color.White.copy(alpha = if (board[0] == idx) 1f else 0.3f), CircleShape)
                        .clickable(enabled = !runtime.isPaused && board[0] != idx && moves < maxMoves) {
                            board = flood(board, idx)
                            moves++
                        }
                )
            }
        }
    }
}

// =========================================================================
// 58. KNIGHT'S TOUR (5x5 / 6x6 Chess Knight L-Jump Tour)
// =========================================================================
@Composable
fun KnightsTourGame(runtime: GameRuntime) {
    val n = if (runtime.difficulty == 1) 5 else 6
    var visited by remember(runtime.resetSignal, n) { mutableStateOf(listOf(0)) }

    val current = visited.last()
    val validNext = remember(visited) {
        val r = current / n; val c = current % n
        listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1).mapNotNull { (dr, dc) ->
            val nr = r + dr; val nc = c + dc
            val idx = nr * n + nc
            if (nr in 0 until n && nc in 0 until n && idx !in visited) idx else null
        }.toSet()
    }

    LaunchedEffect(visited) {
        val score = visited.size * 10
        runtime.onScoreChange(score)
        runtime.onStatusText("Squares visited: ${visited.size}/${n * n} • Tap glowing L-jump squares")
        if (visited.size == n * n) {
            runtime.onVictory(score + 200, "Complete ${n}x${n} Knight's Tour achieved!")
        } else if (validNext.isEmpty()) {
            runtime.onGameOver(score, "Knight trapped after visiting ${visited.size}/${n * n} squares!")
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 350.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .border(2.dp, CatStrategyGold.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0 until n) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until n) {
                            val idx = r * n + c
                            val order = visited.indexOf(idx)
                            val isCur = idx == current
                            val canJump = idx in validNext
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(
                                        when {
                                            isCur -> CatStrategyGold
                                            canJump -> SuccessGreen.copy(alpha = 0.42f)
                                            order >= 0 -> CatPuzzleCyan.copy(alpha = 0.25f)
                                            (r + c) % 2 == 0 -> Color(0xFF263150)
                                            else -> Color(0xFF151C32)
                                        }
                                    )
                                    .clickable(enabled = canJump && !runtime.isPaused) { visited = visited + idx }
                            ) {
                                when {
                                    isCur -> Text("♘", fontSize = 26.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                                    order >= 0 -> Text("${order + 1}", fontFamily = MonoFont, fontSize = 13.sp, color = CatPuzzleCyan)
                                    canJump -> Box(Modifier.size(10.dp).clip(CircleShape).background(SuccessGreen))
                                }
                            }
                        }
                    }
                }
            }
        }
        OutlinedButton(onClick = { if (visited.size > 1) visited = visited.dropLast(1) }) { Text("Undo Step") }
    }
}

// =========================================================================
// 59. N-QUEENS LOGIC CHALLENGE
// =========================================================================
@Composable
fun NQueensGame(runtime: GameRuntime) {
    val n = when (runtime.difficulty) {
        1 -> 5; 2 -> 6; else -> 8
    }
    var queens by remember(runtime.resetSignal, n) { mutableStateOf<Set<Int>>(emptySet()) }

    fun clashesWith(idx: Int): Boolean {
        val r = idx / n; val c = idx % n
        return queens.any { q ->
            q != idx && (q / n == r || q % n == c || abs(q / n - r) == abs(q % n - c))
        }
    }

    LaunchedEffect(queens) {
        val safe = queens.count { !clashesWith(it) }
        runtime.onScoreChange(safe * 30)
        runtime.onStatusText("Queens placed: ${queens.size}/$n • Safe: $safe • Tap squares to toggle Queens")
        if (queens.size == n && safe == n) {
            runtime.onVictory(220 + n * 25, "Solved the $n-Queens puzzle with zero attacks!")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 365.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .border(2.dp, CatStrategyGold.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            for (r in 0 until n) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until n) {
                        val idx = r * n + c
                        val hasQ = idx in queens
                        val clash = hasQ && clashesWith(idx)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(
                                    when {
                                        clash -> DangerRed.copy(alpha = 0.6f)
                                        hasQ -> SuccessGreen.copy(alpha = 0.35f)
                                        (r + c) % 2 == 0 -> Color(0xFF283452)
                                        else -> Color(0xFF151C32)
                                    }
                                )
                                .clickable(enabled = !runtime.isPaused) {
                                    queens = if (hasQ) queens - idx else if (queens.size < n) queens + idx else queens
                                }
                        ) {
                            if (hasQ) Text("♕", fontSize = if (n == 8) 22.sp else 28.sp, color = if (clash) Color.White else CatStrategyGold)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 60. TOWERS OF HANOI
// =========================================================================
@Composable
fun TowerOfHanoiGame(runtime: GameRuntime) {
    val discCount = 2 + runtime.difficulty // 3, 4, or 5 discs
    var pegs by remember(runtime.resetSignal, discCount) {
        mutableStateOf(listOf((discCount downTo 1).toList(), emptyList(), emptyList()))
    }
    var selectedPeg by remember { mutableIntStateOf(-1) }
    var moves by remember { mutableIntStateOf(0) }
    val optimal = (1 shl discCount) - 1
    val discColors = listOf(CatPuzzleCyan, CatBrainMint, CatStrategyGold, CatArcadeCoral, CatCasualViolet)

    LaunchedEffect(pegs, moves) {
        val score = (pegs[2].size * 40 + (optimal * 2 - moves).coerceAtLeast(0) * 5)
        runtime.onScoreChange(score)
        runtime.onStatusText("Moves: $moves (Optimal: $optimal) • Move full stack to Peg C")
        if (pegs[2].size == discCount) {
            runtime.onVictory(score + 150, "Tower transferred to Peg C in $moves moves!")
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val labels = listOf("A", "B", "C")
        pegs.forEachIndexed { pegIdx, stack ->
            val isSel = selectedPeg == pegIdx
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isSel) CatStrategyGold.copy(alpha = 0.2f) else Color(0xFF12182C))
                    .border(if (isSel) 2.dp else 1.dp, if (isSel) CatStrategyGold else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    .clickable(enabled = !runtime.isPaused) {
                        if (selectedPeg < 0) {
                            if (stack.isNotEmpty()) selectedPeg = pegIdx
                        } else if (selectedPeg == pegIdx) {
                            selectedPeg = -1
                        } else {
                            val fromStack = pegs[selectedPeg]
                            val moving = fromStack.last()
                            val destTop = stack.lastOrNull()
                            if (destTop == null || moving < destTop) {
                                val next = pegs.map { it.toMutableList() }
                                next[selectedPeg].removeAt(next[selectedPeg].lastIndex)
                                next[pegIdx].add(moving)
                                pegs = next
                                moves++
                            }
                            selectedPeg = -1
                        }
                    }
                    .padding(8.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.Bottom),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    stack.reversed().forEach { disc ->
                        val frac = 0.34f + (disc.toFloat() / discCount) * 0.62f
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(frac)
                                .height(26.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(discColors[(disc - 1) % discColors.size])
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("PEG ${labels[pegIdx]}", style = MaterialTheme.typography.labelMedium, color = CatStrategyGold)
            }
        }
    }
}
