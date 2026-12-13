package com.example.games.casual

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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameRuntime
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.*
import kotlin.random.Random

// =========================================================================
// 86. CANNON PHYSICS PUZZLE (Arc Shots + Wall Ricochet)
// =========================================================================
@Composable
fun PhysicsCannonGame(runtime: GameRuntime) {
    var angleDeg by remember { mutableFloatStateOf(45f) }
    var power by remember { mutableFloatStateOf(0.65f) }
    var targets by remember(runtime.resetSignal, runtime.difficulty) {
        mutableStateOf(
            List(3 + runtime.difficulty) { i ->
                Offset(0.55f + (i % 3) * 0.14f, 0.30f + (i / 3) * 0.25f + Random.nextFloat() * 0.12f)
            }
        )
    }
    var ball by remember { mutableStateOf<Offset?>(null) }
    var vel by remember { mutableStateOf(Offset.Zero) }
    var shotsLeft by remember { mutableIntStateOf(8) }
    var score by remember { mutableIntStateOf(0) }

    LaunchedEffect(ball, runtime.isPaused) {
        while (ball != null) {
            delay(18L)
            if (runtime.isPaused) continue
            val p = ball ?: break
            var vx = vel.x; var vy = vel.y + 0.0014f
            var nx = p.x + vx; var ny = p.y + vy
            if (nx > 0.96f) { nx = 0.96f; vx = -abs(vx) * 0.8f }
            if (nx < 0.04f) { nx = 0.04f; vx = abs(vx) * 0.8f }
            if (ny < 0.04f) { ny = 0.04f; vy = abs(vy) * 0.8f }

            val hit = targets.filter { hypot(it.x - nx, it.y - ny) < 0.068f }
            if (hit.isNotEmpty()) {
                targets = targets - hit.toSet()
                score += hit.size * 60
                runtime.onScoreChange(score)
                if (targets.isEmpty()) {
                    ball = null
                    runtime.onVictory(score + shotsLeft * 25, "All targets blasted with $shotsLeft shots left!")
                    break
                }
            }
            if (ny > 1.02f) {
                ball = null
                if (shotsLeft <= 0 && targets.isNotEmpty()) {
                    runtime.onGameOver(score, "Out of cannonballs! ${targets.size} targets left.")
                }
                break
            }
            ball = Offset(nx, ny); vel = Offset(vx, vy)
        }
    }

    LaunchedEffect(shotsLeft, targets.size) {
        runtime.onStatusText("Targets: ${targets.size} • Shots left: $shotsLeft • Aim angle & fire!")
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0A0F22))
                .border(1.5.dp, CatCasualViolet.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val origin = Offset(size.width * 0.1f, size.height * 0.86f)
                val rad = Math.toRadians(angleDeg.toDouble())
                val tip = Offset(origin.x + cos(rad).toFloat() * 75f, origin.y - sin(rad).toFloat() * 75f)
                drawLine(CatCasualViolet, origin, tip, 18f, StrokeCap.Round)
                drawCircle(Color.White, 16f, origin)

                targets.forEach { t ->
                    val c = Offset(t.x * size.width, t.y * size.height)
                    drawCircle(CatArcadeCoral, 22f, c)
                    drawCircle(CatStrategyGold, 10f, c)
                }
                ball?.let { b ->
                    drawCircle(CatPuzzleCyan, 13f, Offset(b.x * size.width, b.y * size.height))
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Angle ${angleDeg.toInt()}°", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(68.dp))
            Slider(value = angleDeg, onValueChange = { angleDeg = it }, valueRange = 15f..80f, modifier = Modifier.weight(1f))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Power ${(power * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(68.dp))
            Slider(value = power, onValueChange = { power = it }, valueRange = 0.35f..1.0f, modifier = Modifier.weight(1f))
            Button(
                onClick = {
                    if (ball == null && shotsLeft > 0 && !runtime.isPaused) {
                        shotsLeft--
                        val rad = Math.toRadians(angleDeg.toDouble())
                        val spd = 0.022f + power * 0.024f
                        ball = Offset(0.12f, 0.84f)
                        vel = Offset(cos(rad).toFloat() * spd, -sin(rad).toFloat() * spd)
                    }
                },
                enabled = ball == null && shotsLeft > 0
            ) { Text("FIRE!") }
        }
    }
}

// =========================================================================
// 87. ROPE CUTTER (Cut-the-Rope Gravity Swing)
// =========================================================================
@Composable
fun RopeCutterGame(runtime: GameRuntime) {
    var stage by remember { mutableIntStateOf(1) }
    val anchors = remember(stage, runtime.resetSignal) {
        when (stage) {
            1 -> listOf(Offset(0.28f, 0.12f), Offset(0.72f, 0.12f))
            2 -> listOf(Offset(0.22f, 0.14f), Offset(0.50f, 0.10f), Offset(0.80f, 0.18f))
            3 -> listOf(Offset(0.20f, 0.12f), Offset(0.82f, 0.12f))
            else -> {
                val rng = Random(stage * 521 + runtime.resetSignal * 17)
                if (stage % 2 == 0) {
                    listOf(
                        Offset(0.18f + rng.nextFloat() * 0.14f, 0.10f + rng.nextFloat() * 0.08f),
                        Offset(0.44f + rng.nextFloat() * 0.12f, 0.09f + rng.nextFloat() * 0.06f),
                        Offset(0.70f + rng.nextFloat() * 0.14f, 0.12f + rng.nextFloat() * 0.08f)
                    )
                } else {
                    listOf(
                        Offset(0.18f + rng.nextFloat() * 0.16f, 0.10f + rng.nextFloat() * 0.08f),
                        Offset(0.68f + rng.nextFloat() * 0.16f, 0.10f + rng.nextFloat() * 0.08f)
                    )
                }
            }
        }
    }
    var attached by remember(stage, runtime.resetSignal) { mutableStateOf(anchors.indices.toSet()) }
    var orb by remember(stage, runtime.resetSignal) {
        val rng = Random(stage * 317 + runtime.resetSignal)
        mutableStateOf(Offset(if (stage <= 3) 0.42f else 0.34f + rng.nextFloat() * 0.32f, 0.36f))
    }
    var vel by remember(stage, runtime.resetSignal) { mutableStateOf(Offset(0.008f, 0f)) }
    val goalX = remember(stage, runtime.resetSignal) {
        when (stage) {
            1 -> 0.50f
            2 -> 0.56f
            3 -> 0.50f
            else -> 0.25f + Random(stage * 829 + runtime.resetSignal).nextFloat() * 0.50f
        }
    }
    var stars by remember(stage, runtime.resetSignal) {
        mutableStateOf(listOf(Offset(goalX, 0.56f), Offset((goalX + 0.5f) / 2f, 0.70f)))
    }
    var score by remember { mutableIntStateOf(0) }

    LaunchedEffect(stage, runtime.isPaused, runtime.resetSignal) {
        while (true) {
            delay(18L)
            if (runtime.isPaused) continue
            var vx = vel.x * 0.992f
            var vy = vel.y * 0.992f + 0.0012f // gravity

            // Spring constraints from attached ropes
            attached.forEach { idx ->
                val a = anchors[idx]
                val dx = orb.x - a.x; val dy = orb.y - a.y
                val dist = hypot(dx, dy).coerceAtLeast(0.001f)
                val rest = 0.30f
                if (dist > rest) {
                    val pull = (dist - rest) * 0.09f
                    vx -= (dx / dist) * pull
                    vy -= (dy / dist) * pull
                }
            }
            val nx = (orb.x + vx).coerceIn(0.06f, 0.94f)
            val ny = orb.y + vy
            orb = Offset(nx, ny); vel = Offset(vx, vy)

            val grabbed = stars.filter { hypot(it.x - nx, it.y - ny) < 0.07f }
            if (grabbed.isNotEmpty()) {
                stars = stars - grabbed.toSet()
                score += grabbed.size * 45
                runtime.onScoreChange(score)
            }

            if (ny >= 0.85f && abs(nx - goalX) < 0.13f) {
                score += 80 + stage * 15
                runtime.onScoreChange(score)
                stage++
                break
            } else if (ny > 1.04f) {
                runtime.onGameOver(score, "Orb missed the goal basket on Stage #$stage!")
                break
            }
            runtime.onStatusText("Rope Stage #$stage (Endless) • Cut ropes below to drop into the goal!")
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0A0F22))
                .border(1.5.dp, CatCasualViolet.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                anchors.forEachIndexed { idx, a ->
                    val ap = Offset(a.x * size.width, a.y * size.height)
                    drawCircle(Color.White, 10f, ap)
                    if (idx in attached) {
                        drawLine(CatStrategyGold, ap, Offset(orb.x * size.width, orb.y * size.height), 6f, StrokeCap.Round)
                    }
                }
                stars.forEach { s ->
                    drawCircle(CatStrategyGold, 16f, Offset(s.x * size.width, s.y * size.height))
                }
                // Goal basket
                drawRoundRect(
                    SuccessGreen,
                    Offset((goalX - 0.12f) * size.width, size.height * 0.86f),
                    Size(size.width * 0.24f, 28f),
                    CornerRadius(14f, 14f)
                )
                drawCircle(CatCasualViolet, 24f, Offset(orb.x * size.width, orb.y * size.height))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            anchors.indices.forEach { idx ->
                val isIntact = idx in attached
                Button(
                    onClick = { attached = attached - idx },
                    enabled = isIntact && !runtime.isPaused,
                    modifier = Modifier.weight(1f).height(50.dp)
                ) { Text(if (isIntact) "CUT ROPE ${idx + 1}" else "CUT ✓") }
            }
        }
    }
}

// =========================================================================
// 88. TILE TRIPLE TRAY (Zen 7-Slot Match-3 Dock)
// =========================================================================
private val TRAY_SYMS = listOf("☀", "☾", "★", "❄", "⚡", "♦", "♣", "♠")

@Composable
fun TileMatchingTrayGame(runtime: GameRuntime) {
    val distinctKinds = 5 + runtime.difficulty // 6, 7, 8 kinds (x3 = 18..24 tiles)
    var board by remember(runtime.resetSignal, distinctKinds) {
        mutableStateOf<List<Int?>>((0 until distinctKinds).flatMap { listOf(it, it, it) }.shuffled())
    }
    var dock by remember(runtime.resetSignal, distinctKinds) { mutableStateOf<List<Int>>(emptyList()) }
    var score by remember { mutableIntStateOf(0) }

    fun pickTile(idx: Int) {
        if (runtime.isPaused) return
        val tile = board[idx] ?: return
        val nextBoard = board.toMutableList().apply { this[idx] = null }
        val nextDock = (dock + tile).sorted().toMutableList()
        // Check triple match
        val triple = nextDock.groupingBy { it }.eachCount().entries.firstOrNull { it.value >= 3 }?.key
        if (triple != null) {
            repeat(3) { nextDock.remove(triple) }
            score += 45
            runtime.onScoreChange(score)
        }
        board = nextBoard
        dock = nextDock
        val rem = nextBoard.count { it != null }
        runtime.onStatusText("Tiles left: $rem • Dock: ${nextDock.size}/7 • Collect 3 identical tiles!")
        if (rem == 0 && nextDock.isEmpty()) {
            runtime.onVictory(score + 120, "Every tile cleared cleanly!")
        } else if (nextDock.size >= 7) {
            runtime.onGameOver(score, "Dock overflowed (7/7)!")
        }
    }

    LaunchedEffect(Unit) { runtime.onStatusText("Tap tiles into the 7-slot tray — 3 identical tiles clear!") }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Tile Grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().widthIn(max = 350.dp)) {
            board.chunked(6).forEachIndexed { rIdx, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEachIndexed { cIdx, tile ->
                        val globalIdx = rIdx * 6 + cIdx
                        val col = if (tile != null) SORT_COLORS[tile % SORT_COLORS.size] else Color.Transparent
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (tile != null) col.copy(alpha = 0.25f) else Color.Transparent)
                                .border(1.5.dp, if (tile != null) col else Color.Transparent, RoundedCornerShape(12.dp))
                                .clickable(enabled = tile != null && dock.size < 7) { pickTile(globalIdx) }
                        ) {
                            if (tile != null) Text(TRAY_SYMS[tile % TRAY_SYMS.size], fontSize = 24.sp, color = col)
                        }
                    }
                }
            }
        }

        // 7-Slot Dock
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.5.dp, CatCasualViolet.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .padding(8.dp)
        ) {
            for (slot in 0 until 7) {
                val item = dock.getOrNull(slot)
                val col = if (item != null) SORT_COLORS[item % SORT_COLORS.size] else Color.Transparent
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (item != null) col.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    if (item != null) Text(TRAY_SYMS[item % TRAY_SYMS.size], fontSize = 22.sp, color = col)
                }
            }
        }
    }
}

// =========================================================================
// 89. BUBBLE POP BLAST (SameGame Cluster Popper)
// =========================================================================
@Composable
fun BubblePopBlastGame(runtime: GameRuntime) {
    val n = 8
    val colorCount = 3 + runtime.difficulty // 4, 5, 6 colors
    var grid by remember(runtime.resetSignal, colorCount) {
        mutableStateOf(List(n * n) { Random.nextInt(colorCount) })
    }
    var score by remember { mutableIntStateOf(0) }

    fun cluster(b: List<Int>, start: Int): Set<Int> {
        val c = b[start]
        if (c < 0) return emptySet()
        val vis = mutableSetOf<Int>()
        val q = ArrayDeque<Int>()
        q.add(start); vis.add(start)
        while (q.isNotEmpty()) {
            val u = q.removeFirst()
            val r = u / n; val col = u % n
            listOf(r - 1 to col, r + 1 to col, r to col - 1, r to col + 1).forEach { (nr, nc) ->
                if (nr in 0 until n && nc in 0 until n) {
                    val ni = nr * n + nc
                    if (b[ni] == c && vis.add(ni)) q.add(ni)
                }
            }
        }
        return vis
    }

    fun collapse(b: List<Int>): List<Int> {
        val cols = mutableListOf<List<Int>>()
        for (c in 0 until n) {
            val items = (n - 1 downTo 0).map { r -> b[r * n + c] }.filter { it >= 0 }
            if (items.isNotEmpty()) cols.add(items)
        }
        val out = MutableList(n * n) { -1 }
        cols.forEachIndexed { cIdx, colItems ->
            colItems.forEachIndexed { hIdx, v ->
                out[(n - 1 - hIdx) * n + cIdx] = v
            }
        }
        return out
    }

    LaunchedEffect(grid) {
        val rem = grid.count { it >= 0 }
        val anyCluster = grid.indices.any { grid[it] >= 0 && cluster(grid, it).size >= 2 }
        runtime.onStatusText("Bubbles left: $rem • Tap clusters of 2+ matching bubbles!")
        if (rem == 0) {
            runtime.onVictory(score + 250, "Full board cleared!")
        } else if (!anyCluster) {
            if (score >= 220) runtime.onVictory(score, "No moves left! Strong score: $score")
            else runtime.onGameOver(score, "No more groups of 2+! Score: $score")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0A0F20))
            .padding(6.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0 until n) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until n) {
                        val idx = r * n + c
                        val v = grid[idx]
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(if (v >= 0) SORT_COLORS[v % SORT_COLORS.size] else Color.Transparent)
                                .clickable(enabled = v >= 0 && !runtime.isPaused) {
                                    val grp = cluster(grid, idx)
                                    if (grp.size >= 2) {
                                        val next = grid.toMutableList()
                                        grp.forEach { next[it] = -1 }
                                        grid = collapse(next)
                                        score += grp.size * (grp.size - 1) * 5
                                        runtime.onScoreChange(score)
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// 90. NEON MINI GOLF (Aim, Putt & Wall Ricochet)
// =========================================================================
@Composable
fun MiniGolfGame(runtime: GameRuntime) {
    var hole by remember { mutableIntStateOf(1) }
    var ball by remember(hole, runtime.resetSignal) { mutableStateOf(Offset(0.5f, 0.85f)) }
    var vel by remember(hole, runtime.resetSignal) { mutableStateOf(Offset.Zero) }
    var aimDeg by remember { mutableFloatStateOf(90f) }
    var power by remember { mutableFloatStateOf(0.55f) }
    var strokes by remember(hole, runtime.resetSignal) { mutableIntStateOf(0) }
    var totalScore by remember { mutableIntStateOf(0) }

    val cup = remember(hole, runtime.resetSignal) {
        when (hole) {
            1 -> Offset(0.5f, 0.16f)
            2 -> Offset(0.78f, 0.18f)
            3 -> Offset(0.24f, 0.16f)
            else -> {
                val rng = Random(hole * 911 + runtime.resetSignal * 23)
                Offset(0.18f + rng.nextFloat() * 0.64f, 0.13f + rng.nextFloat() * 0.12f)
            }
        }
    }
    val wallRect = remember(hole, runtime.resetSignal) {
        when (hole) {
            1 -> listOf(0.28f, 0.48f, 0.72f, 0.54f) // x1,y1,x2,y2
            2 -> listOf(0.45f, 0.38f, 0.95f, 0.45f)
            3 -> listOf(0.05f, 0.42f, 0.65f, 0.49f)
            else -> {
                val rng = Random(hole * 467 + runtime.resetSignal * 13)
                val x1 = 0.08f + rng.nextFloat() * 0.35f
                val w = 0.32f + rng.nextFloat() * 0.24f
                val y1 = 0.36f + rng.nextFloat() * 0.20f
                listOf(x1, y1, (x1 + w).coerceAtMost(0.92f), y1 + 0.065f)
            }
        }
    }

    LaunchedEffect(vel, runtime.isPaused) {
        while (hypot(vel.x, vel.y) > 0.001f) {
            delay(16L)
            if (runtime.isPaused) continue
            var vx = vel.x * 0.972f; var vy = vel.y * 0.972f
            var nx = ball.x + vx; var ny = ball.y + vy
            if (nx < 0.05f) { nx = 0.05f; vx = abs(vx) }
            if (nx > 0.95f) { nx = 0.95f; vx = -abs(vx) }
            if (ny < 0.05f) { ny = 0.05f; vy = abs(vy) }
            if (ny > 0.95f) { ny = 0.95f; vy = -abs(vy) }
            // Bumper obstacle
            if (nx in wallRect[0]..wallRect[2] && ny in wallRect[1]..wallRect[3]) {
                vy = -vy
                ny = if (ball.y < wallRect[1]) wallRect[1] - 0.01f else wallRect[3] + 0.01f
            }
            ball = Offset(nx, ny); vel = Offset(vx, vy)
            if (hypot(nx - cup.x, ny - cup.y) < 0.065f) {
                val holePts = (130 - strokes * 18).coerceAtLeast(30)
                totalScore += holePts
                runtime.onScoreChange(totalScore)
                vel = Offset.Zero
                hole++
                break
            }
        }
        if (hypot(vel.x, vel.y) <= 0.001f) vel = Offset.Zero
    }

    LaunchedEffect(hole, strokes) { runtime.onStatusText("Hole #$hole (Endless) • Strokes: $strokes • Bank off walls into the green cup!") }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0C261E))
                .border(2.dp, CatBrainMint.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Obstacle wall
                drawRoundRect(
                    CatArcadeCoral,
                    Offset(wallRect[0] * size.width, wallRect[1] * size.height),
                    Size((wallRect[2] - wallRect[0]) * size.width, (wallRect[3] - wallRect[1]) * size.height),
                    CornerRadius(10f, 10f)
                )
                // Cup
                drawCircle(Color.Black, 24f, Offset(cup.x * size.width, cup.y * size.height))
                drawCircle(SuccessGreen, 24f, Offset(cup.x * size.width, cup.y * size.height), style = androidx.compose.ui.graphics.drawscope.Stroke(4f))
                // Aim line
                val bp = Offset(ball.x * size.width, ball.y * size.height)
                if (vel == Offset.Zero) {
                    val rad = Math.toRadians(aimDeg.toDouble())
                    drawLine(
                        CatStrategyGold,
                        bp,
                        bp + Offset(cos(rad).toFloat() * 90f * power, -sin(rad).toFloat() * 90f * power),
                        5f,
                        StrokeCap.Round
                    )
                }
                drawCircle(Color.White, 14f, bp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Aim ${aimDeg.toInt()}°", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(64.dp))
            Slider(value = aimDeg, onValueChange = { aimDeg = it }, valueRange = 10f..170f, modifier = Modifier.weight(1f))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Putt ${(power * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(64.dp))
            Slider(value = power, onValueChange = { power = it }, valueRange = 0.25f..1.0f, modifier = Modifier.weight(1f))
            Button(
                onClick = {
                    if (vel == Offset.Zero && !runtime.isPaused) {
                        strokes++
                        val rad = Math.toRadians(aimDeg.toDouble())
                        val spd = 0.014f + power * 0.026f
                        vel = Offset(cos(rad).toFloat() * spd, -sin(rad).toFloat() * spd)
                    }
                },
                enabled = vel == Offset.Zero
            ) { Text("PUTT") }
        }
    }
}
