package com.example.games.arcade

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameRuntime
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.*
import kotlin.random.Random

// =========================================================================
// 26. SKY FLAPPER (Flappy-style Flying)
// =========================================================================
private data class FlappyPipe(val x: Float, val gapY: Float, val passed: Boolean = false)

@Composable
fun FlappyGame(runtime: GameRuntime) {
    var birdY by remember { mutableFloatStateOf(0.48f) }
    var vel by remember { mutableFloatStateOf(0f) }
    var pipes by remember { mutableStateOf(listOf(FlappyPipe(1.1f, 0.45f))) }
    var score by remember { mutableIntStateOf(0) }
    var alive by remember { mutableStateOf(true) }
    val gapH = 0.28f - runtime.difficulty * 0.025f

    LaunchedEffect(runtime.isPaused, alive) {
        while (alive) {
            delay(18L)
            if (runtime.isPaused) continue
            vel += 0.0022f
            birdY += vel
            val speed = 0.011f + runtime.difficulty * 0.0022f
            var nextPipes = pipes.map { it.copy(x = it.x - speed) }.filter { it.x > -0.15f }
            if (nextPipes.isEmpty() || nextPipes.last().x < 0.56f) {
                nextPipes = nextPipes + FlappyPipe(1.1f, Random.nextFloat() * 0.46f + 0.27f)
            }
            var gained = 0
            nextPipes = nextPipes.map { p ->
                if (!p.passed && p.x < 0.25f) {
                    gained += 15
                    p.copy(passed = true)
                } else p
            }
            if (gained > 0) {
                score += gained
                runtime.onScoreChange(score)
                runtime.onStatusText("Gates cleared: ${score / 15} • Tap to flap")
            }
            pipes = nextPipes

            val hit = birdY < 0.03f || birdY > 0.96f || nextPipes.any { p ->
                abs(p.x - 0.25f) < 0.07f && (birdY < p.gapY - gapH / 2f || birdY > p.gapY + gapH / 2f)
            }
            if (hit) {
                alive = false
                runtime.onGameOver(score, "Passed ${score / 15} energy gates!")
            }
        }
    }

    LaunchedEffect(Unit) { runtime.onStatusText("Tap anywhere to flap upward through energy gates!") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0A1024))
            .border(1.5.dp, CatArcadeCoral.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectTapGestures {
                    if (!runtime.isPaused && alive) vel = -0.028f
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            pipes.forEach { p ->
                val px = p.x * size.width
                val pw = size.width * 0.11f
                val topH = (p.gapY - gapH / 2f) * size.height
                val botY = (p.gapY + gapH / 2f) * size.height
                drawRoundRect(CatArcadeCoral, Offset(px - pw / 2f, 0f), Size(pw, topH), CornerRadius(12f, 12f))
                drawRoundRect(CatArcadeCoral, Offset(px - pw / 2f, botY), Size(pw, size.height - botY), CornerRadius(12f, 12f))
            }
            drawCircle(CatStrategyGold, 22f, Offset(size.width * 0.25f, birdY * size.height))
            drawCircle(Color.White, 8f, Offset(size.width * 0.25f + 7f, birdY * size.height - 5f))
        }
    }
}

// =========================================================================
// 27. NEON PINBALL
// =========================================================================
@Composable
fun PinballGame(runtime: GameRuntime) {
    var bx by remember { mutableFloatStateOf(0.55f) }
    var by by remember { mutableFloatStateOf(0.22f) }
    var vx by remember { mutableFloatStateOf(-0.008f) }
    var vy by remember { mutableFloatStateOf(0.004f) }
    var leftFlip by remember { mutableIntStateOf(0) }
    var rightFlip by remember { mutableIntStateOf(0) }
    var ballsLeft by remember { mutableIntStateOf(3) }
    var score by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(true) }

    val bumpers = remember { listOf(Offset(0.32f, 0.30f), Offset(0.68f, 0.30f), Offset(0.50f, 0.48f)) }

    LaunchedEffect(runtime.isPaused, running) {
        while (running) {
            delay(16L)
            if (runtime.isPaused) continue
            if (leftFlip > 0) leftFlip--
            if (rightFlip > 0) rightFlip--

            vy += 0.00085f // gravity
            var nx = bx + vx
            var ny = by + vy
            if (nx < 0.06f) { nx = 0.06f; vx = abs(vx) * 0.92f }
            if (nx > 0.94f) { nx = 0.94f; vx = -abs(vx) * 0.92f }
            if (ny < 0.05f) { ny = 0.05f; vy = abs(vy) * 0.92f }

            // Bumper collisions
            bumpers.forEach { bmp ->
                val dx = nx - bmp.x
                val dy = ny - bmp.y
                val dist = hypot(dx, dy)
                if (dist < 0.095f && dist > 0.001f) {
                    val push = 0.022f + runtime.difficulty * 0.002f
                    vx = (dx / dist) * push
                    vy = (dy / dist) * push
                    score += 30
                    runtime.onScoreChange(score)
                }
            }

            // Flipper zones at y ~ 0.85
            if (ny in 0.80f..0.90f && vy > 0f) {
                if (nx in 0.14f..0.48f) {
                    vy = if (leftFlip > 0) -0.032f else -abs(vy) * 0.72f
                    vx = if (leftFlip > 0) (nx - 0.25f) * 0.04f else vx + 0.004f
                    if (leftFlip > 0) { score += 10; runtime.onScoreChange(score) }
                } else if (nx in 0.52f..0.86f) {
                    vy = if (rightFlip > 0) -0.032f else -abs(vy) * 0.72f
                    vx = if (rightFlip > 0) (nx - 0.75f) * 0.04f else vx - 0.004f
                    if (rightFlip > 0) { score += 10; runtime.onScoreChange(score) }
                }
            }

            if (ny > 0.99f) {
                ballsLeft--
                if (ballsLeft <= 0) {
                    running = false
                    runtime.onGameOver(score, "Pinball session finished!")
                    break
                }
                nx = 0.35f + Random.nextFloat() * 0.3f
                ny = 0.16f
                vx = (Random.nextFloat() - 0.5f) * 0.014f
                vy = 0.003f
            }
            bx = nx; by = ny
            runtime.onStatusText("Balls left: $ballsLeft • Tap Left / Right Flippers!")
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0A0F22))
                .border(2.dp, CatArcadeCoral.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                bumpers.forEach { b ->
                    val c = Offset(b.x * size.width, b.y * size.height)
                    drawCircle(CatArcadeCoral.copy(alpha = 0.3f), 42f, c)
                    drawCircle(CatStrategyGold, 28f, c)
                }
                // Left Flipper
                val ly = size.height * 0.86f
                val lEndY = if (leftFlip > 0) ly - 44f else ly + 18f
                drawLine(CatPuzzleCyan, Offset(size.width * 0.14f, ly), Offset(size.width * 0.46f, lEndY), 18f, StrokeCap.Round)
                // Right Flipper
                val rEndY = if (rightFlip > 0) ly - 44f else ly + 18f
                drawLine(CatPuzzleCyan, Offset(size.width * 0.86f, ly), Offset(size.width * 0.54f, rEndY), 18f, StrokeCap.Round)
                // Ball
                drawCircle(Color.White, 15f, Offset(bx * size.width, by * size.height))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { leftFlip = 12 },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(56.dp)
            ) { Text("LEFT FLIPPER") }
            Button(
                onClick = { rightFlip = 12 },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(56.dp)
            ) { Text("RIGHT FLIPPER") }
        }
    }
}

// =========================================================================
// 28. CYBER PONG (vs Adaptive AI)
// =========================================================================
@Composable
fun PongGame(runtime: GameRuntime) {
    var playerX by remember { mutableFloatStateOf(0.5f) }
    var aiX by remember { mutableFloatStateOf(0.5f) }
    var bx by remember { mutableFloatStateOf(0.5f) }
    var by by remember { mutableFloatStateOf(0.5f) }
    var vx by remember { mutableFloatStateOf(0.011f) }
    var vy by remember { mutableFloatStateOf(0.014f) }
    var playerPts by remember { mutableIntStateOf(0) }
    var aiPts by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(true) }

    LaunchedEffect(runtime.isPaused, running) {
        val aiSpeed = 0.011f + runtime.difficulty * 0.0045f
        while (running) {
            delay(16L)
            if (runtime.isPaused) continue
            // AI tracks ball
            if (aiX < bx - 0.02f) aiX = (aiX + aiSpeed).coerceAtMost(0.86f)
            if (aiX > bx + 0.02f) aiX = (aiX - aiSpeed).coerceAtLeast(0.14f)

            var nx = bx + vx
            var ny = by + vy
            if (nx < 0.03f) { nx = 0.03f; vx = abs(vx) }
            if (nx > 0.97f) { nx = 0.97f; vx = -abs(vx) }

            // Player bottom paddle
            if (ny >= 0.87f && vy > 0f && abs(nx - playerX) < 0.14f) {
                vx = ((nx - playerX) / 0.14f) * 0.018f
                vy = -(abs(vy) * 1.03f).coerceAtMost(0.026f)
                ny = 0.86f
            }
            // AI top paddle
            if (ny <= 0.13f && vy < 0f && abs(nx - aiX) < 0.14f) {
                vx = ((nx - aiX) / 0.14f) * 0.018f
                vy = (abs(vy) * 1.03f).coerceAtMost(0.026f)
                ny = 0.14f
            }

            if (ny < 0.02f) {
                playerPts++
                runtime.onScoreChange(playerPts * 30)
                nx = 0.5f; ny = 0.5f; vy = 0.014f; vx = if (Random.nextBoolean()) 0.01f else -0.01f
            } else if (ny > 0.98f) {
                aiPts++
                nx = 0.5f; ny = 0.5f; vy = -0.014f; vx = if (Random.nextBoolean()) 0.01f else -0.01f
            }
            bx = nx; by = ny
            runtime.onStatusText("You $playerPts — $aiPts AI • First to 7 wins!")
            if (playerPts >= 7) {
                running = false
                runtime.onVictory(playerPts * 35 + (7 - aiPts) * 20, "You defeated Cyber AI $playerPts–$aiPts!")
            } else if (aiPts >= 7) {
                running = false
                runtime.onGameOver(playerPts * 30, "AI won $aiPts–$playerPts!")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF070C1C))
            .border(1.5.dp, CatArcadeCoral.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    playerX = (change.position.x / size.width.toFloat()).coerceIn(0.14f, 0.86f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLine(Color.White.copy(alpha = 0.14f), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 4f)
            val pw = size.width * 0.26f
            drawRoundRect(CatArcadeCoral, Offset(aiX * size.width - pw / 2f, size.height * 0.10f), Size(pw, 20f), CornerRadius(10f, 10f))
            drawRoundRect(CatPuzzleCyan, Offset(playerX * size.width - pw / 2f, size.height * 0.88f), Size(pw, 20f), CornerRadius(10f, 10f))
            drawCircle(Color.White, 14f, Offset(bx * size.width, by * size.height))
        }
    }
}

// =========================================================================
// 29. TETRO STACK (Full 7-Tetromino Tetris)
// =========================================================================
private val TETROMINOES = listOf(
    listOf(0 to 0, 0 to 1, 0 to 2, 0 to 3) to CatPuzzleCyan,     // I
    listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1) to CatStrategyGold,   // O
    listOf(0 to 1, 1 to 0, 1 to 1, 1 to 2) to CatCasualViolet,   // T
    listOf(0 to 1, 0 to 2, 1 to 0, 1 to 1) to CatBrainMint,      // S
    listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2) to CatArcadeCoral,    // Z
    listOf(0 to 0, 1 to 0, 1 to 1, 1 to 2) to Color(0xFF3B82F6), // J
    listOf(0 to 2, 1 to 0, 1 to 1, 1 to 2) to WarningAmber       // L
)

@Composable
fun TetrisGame(runtime: GameRuntime) {
    val cols = 10
    val rows = 18
    var board by remember { mutableStateOf(List(rows * cols) { -1 }) }
    var pieceType by remember { mutableIntStateOf(Random.nextInt(TETROMINOES.size)) }
    var cells by remember { mutableStateOf(TETROMINOES[pieceType].first) }
    var pr by remember { mutableIntStateOf(0) }
    var pc by remember { mutableIntStateOf(3) }
    var score by remember { mutableIntStateOf(0) }
    var lines by remember { mutableIntStateOf(0) }
    var alive by remember { mutableStateOf(true) }

    fun valid(testCells: List<Pair<Int, Int>>, r0: Int, c0: Int, b: List<Int>): Boolean {
        return testCells.all { (dr, dc) ->
            val r = r0 + dr; val c = c0 + dc
            r in 0 until rows && c in 0 until cols && b[r * cols + c] < 0
        }
    }

    fun lockAndSpawn() {
        val next = board.toMutableList()
        cells.forEach { (dr, dc) ->
            val r = pr + dr; val c = pc + dc
            if (r in 0 until rows && c in 0 until cols) next[r * cols + c] = pieceType
        }
        // Clear full rows
        val remainingRows = mutableListOf<List<Int>>()
        var cleared = 0
        for (r in 0 until rows) {
            val rowSlice = (0 until cols).map { c -> next[r * cols + c] }
            if (rowSlice.all { it >= 0 }) cleared++ else remainingRows.add(rowSlice)
        }
        val rebuilt = MutableList(cleared * cols) { -1 } + remainingRows.flatten()
        board = rebuilt
        if (cleared > 0) {
            lines += cleared
            score += cleared * cleared * 50
            runtime.onScoreChange(score)
        } else {
            score += 5
            runtime.onScoreChange(score)
        }
        runtime.onStatusText("Lines cleared: $lines")
        val nextType = Random.nextInt(TETROMINOES.size)
        val nextCells = TETROMINOES[nextType].first
        pieceType = nextType
        cells = nextCells
        pr = 0; pc = 3
        if (!valid(nextCells, 0, 3, rebuilt)) {
            alive = false
            runtime.onGameOver(score, "Stack reached the top! Lines: $lines")
        }
    }

    fun rotatePiece() {
        if (runtime.isPaused || !alive) return
        val maxR = cells.maxOf { it.first }
        val rot = cells.map { (r, c) -> c to (maxR - r) }
        val minR = rot.minOf { it.first }; val minC = rot.minOf { it.second }
        val norm = rot.map { (r, c) -> (r - minR) to (c - minC) }
        if (valid(norm, pr, pc, board)) cells = norm
        else if (valid(norm, pr, pc - 1, board)) { pc--; cells = norm }
        else if (valid(norm, pr, pc + 1, board)) { pc++; cells = norm }
    }

    LaunchedEffect(runtime.isPaused, alive) {
        while (alive) {
            val dropMs = (540L - runtime.difficulty * 110L - lines * 12L).coerceAtLeast(130L)
            delay(dropMs)
            if (runtime.isPaused) continue
            if (valid(cells, pr + 1, pc, board)) pr++ else lockAndSpawn()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .aspectRatio(cols.toFloat() / rows.toFloat())
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0A0F20))
                .border(1.5.dp, CatArcadeCoral.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                .padding(4.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cw = size.width / cols
                val ch = size.height / rows
                for (r in 0 until rows) for (c in 0 until cols) {
                    val v = board[r * cols + c]
                    val col = if (v >= 0) TETROMINOES[v].second else Color.White.copy(alpha = 0.04f)
                    drawRoundRect(col, Offset(c * cw + 2f, r * ch + 2f), Size(cw - 4f, ch - 4f), CornerRadius(5f, 5f))
                }
                val activeCol = TETROMINOES[pieceType].second
                cells.forEach { (dr, dc) ->
                    val r = pr + dr; val c = pc + dc
                    drawRoundRect(activeCol, Offset(c * cw + 2f, r * ch + 2f), Size(cw - 4f, ch - 4f), CornerRadius(5f, 5f))
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { if (valid(cells, pr, pc - 1, board)) pc-- }, modifier = Modifier.weight(1f).height(50.dp)) { Text("◀") }
            FilledTonalButton(onClick = { rotatePiece() }, modifier = Modifier.weight(1f).height(50.dp)) { Text("↻") }
            FilledTonalButton(onClick = { if (valid(cells, pr, pc + 1, board)) pc++ }, modifier = Modifier.weight(1f).height(50.dp)) { Text("▶") }
            Button(
                onClick = {
                    if (!runtime.isPaused && alive) {
                        while (valid(cells, pr + 1, pc, board)) pr++
                        lockAndSpawn()
                    }
                },
                modifier = Modifier.weight(1.2f).height(50.dp)
            ) { Text("DROP") }
        }
    }
}

// =========================================================================
// 30. WHACK-A-MOLE (Moles, Golden Moles & Bomb Decoys)
// =========================================================================
@Composable
fun WhackAMoleGame(runtime: GameRuntime) {
    // 0=empty, 1=mole, 2=golden mole, 3=bomb
    var holes by remember { mutableStateOf(List(9) { 0 }) }
    var timeLeft by remember { mutableIntStateOf(35) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }

    LaunchedEffect(runtime.isPaused) {
        val spawnMs = (750L - runtime.difficulty * 140L).coerceAtLeast(320L)
        var elapsed = 0L
        while (timeLeft > 0) {
            delay(spawnMs)
            if (runtime.isPaused) continue
            elapsed += spawnMs
            if (elapsed >= 1000L) {
                val secs = (elapsed / 1000L).toInt()
                timeLeft = (timeLeft - secs).coerceAtLeast(0)
                elapsed %= 1000L
            }
            val next = MutableList(9) { 0 }
            val activeCount = 1 + Random.nextInt(1 + runtime.difficulty)
            (0..8).shuffled().take(activeCount).forEach { idx ->
                val roll = Random.nextFloat()
                next[idx] = when {
                    roll < 0.16f -> 3 // bomb
                    roll < 0.34f -> 2 // golden
                    else -> 1 // mole
                }
            }
            holes = next
            runtime.onStatusText("Time: ${timeLeft}s • Streak: ${combo}x • Avoid Red Bombs!")
            if (timeLeft <= 0) {
                if (score >= 160) runtime.onVictory(score, "Whack frenzy complete!")
                else runtime.onGameOver(score, "Time's up! Final score: $score")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 350.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0 until 3) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until 3) {
                        val idx = r * 3 + c
                        val state = holes[idx]
                        val bg = when (state) {
                            1 -> CatBrainMint
                            2 -> CatStrategyGold
                            3 -> DangerRed
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(bg)
                                .border(2.dp, if (state > 0) Color.White else MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                .clickable(enabled = !runtime.isPaused && timeLeft > 0) {
                                    when (state) {
                                        1 -> { combo++; score += 15 + combo * 2 }
                                        2 -> { combo++; score += 45 + combo * 3 }
                                        3 -> { combo = 0; score = (score - 35).coerceAtLeast(0) }
                                    }
                                    if (state > 0) {
                                        val next = holes.toMutableList()
                                        next[idx] = 0
                                        holes = next
                                        runtime.onScoreChange(score)
                                    }
                                }
                        ) {
                            Text(
                                text = when (state) {
                                    1 -> "MOLE"
                                    2 -> "GOLD!"
                                    3 -> "BOMB"
                                    else -> ""
                                },
                                fontFamily = MonoFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = if (state == 3) Color.White else Color.Black
                            )
                        }
                    }
                }
            }
        }
    }
}
