package com.example.games.arcade

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.model.GameRuntime
import com.example.ui.components.ArcadeDPad
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.*
import kotlin.random.Random

// =========================================================================
// 21. NEON SNAKE
// =========================================================================
@Composable
fun SnakeGame(runtime: GameRuntime) {
    val gridN = 16
    var snake by remember { mutableStateOf(listOf(8 to 8, 8 to 7, 8 to 6)) }
    var dir by remember { mutableStateOf(0 to 1) } // dr, dc
    var nextDir by remember { mutableStateOf(0 to 1) }
    var apple by remember { mutableStateOf(4 to 11) }
    var score by remember { mutableIntStateOf(0) }
    var alive by remember { mutableStateOf(true) }

    fun setDir(dr: Int, dc: Int) {
        if (dr != -dir.first || dc != -dir.second) nextDir = dr to dc
    }

    LaunchedEffect(runtime.isPaused, alive) {
        val baseMs = (165L - runtime.difficulty * 25L).coerceAtLeast(80L)
        while (alive) {
            val tickMs = (baseMs - score / 15).coerceAtLeast(65L)
            delay(tickMs)
            if (runtime.isPaused) continue
            dir = nextDir
            val head = snake.first()
            val nr = head.first + dir.first
            val nc = head.second + dir.second
            val newHead = nr to nc
            if (nr !in 0 until gridN || nc !in 0 until gridN || newHead in snake.dropLast(1)) {
                alive = false
                runtime.onGameOver(score, "Snake length reached ${snake.size}!")
                break
            }
            if (newHead == apple) {
                val grown = listOf(newHead) + snake
                snake = grown
                score += 15
                runtime.onScoreChange(score)
                runtime.onStatusText("Length: ${grown.size} • Swipe or use D-Pad")
                val free = (0 until gridN * gridN).map { it / gridN to it % gridN }.filter { it !in grown }
                if (free.isEmpty()) {
                    alive = false
                    runtime.onVictory(score + 300, "Perfect full-board Snake!")
                } else {
                    apple = free.random()
                }
            } else {
                snake = listOf(newHead) + snake.dropLast(1)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        var dxAcc by remember { mutableFloatStateOf(0f) }
        var dyAcc by remember { mutableFloatStateOf(0f) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 340.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF0A0F1F))
                .border(1.5.dp, CatArcadeCoral.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { dxAcc = 0f; dyAcc = 0f },
                        onDragEnd = {
                            if (abs(dxAcc) > 20f || abs(dyAcc) > 20f) {
                                if (abs(dxAcc) > abs(dyAcc)) setDir(0, if (dxAcc > 0) 1 else -1)
                                else setDir(if (dyAcc > 0) 1 else -1, 0)
                            }
                        }
                    ) { _, d -> dxAcc += d.x; dyAcc += d.y }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                val cellW = size.width / gridN
                val cellH = size.height / gridN
                // Subtle grid dots
                for (r in 0 until gridN) for (c in 0 until gridN) {
                    drawCircle(Color.White.copy(alpha = 0.05f), 2f, Offset((c + 0.5f) * cellW, (r + 0.5f) * cellH))
                }
                // Apple
                drawCircle(
                    color = CatArcadeCoral,
                    radius = cellW * 0.38f,
                    center = Offset((apple.second + 0.5f) * cellW, (apple.first + 0.5f) * cellH)
                )
                // Snake segments
                snake.forEachIndexed { idx, (r, c) ->
                    val col = if (idx == 0) CatPuzzleCyan else SuccessGreen.copy(alpha = (1f - idx * 0.025f).coerceAtLeast(0.45f))
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(c * cellW + 2f, r * cellH + 2f),
                        size = Size(cellW - 4f, cellH - 4f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
            }
        }

        ArcadeDPad(
            onUp = { setDir(-1, 0) },
            onDown = { setDir(1, 0) },
            onLeft = { setDir(0, -1) },
            onRight = { setDir(0, 1) },
            accent = CatArcadeCoral
        )
    }
}

// =========================================================================
// 22. BRICK BREAKER
// =========================================================================
private data class Brick(val r: Int, val c: Int, val hp: Int, val color: Color)

@Composable
fun BrickBreakerGame(runtime: GameRuntime) {
    val cols = 7
    val rows = 4 + runtime.difficulty
    val palette = listOf(CatArcadeCoral, CatStrategyGold, CatPuzzleCyan, CatBrainMint, CatCasualViolet)

    var paddleX by remember { mutableFloatStateOf(0.5f) }
    var ballX by remember { mutableFloatStateOf(0.5f) }
    var ballY by remember { mutableFloatStateOf(0.75f) }
    var vx by remember { mutableFloatStateOf(0.011f) }
    var vy by remember { mutableFloatStateOf(-0.014f) }
    var lives by remember { mutableIntStateOf(3) }
    var wave by remember { mutableIntStateOf(1) }
    var score by remember { mutableIntStateOf(0) }
    fun buildWaveBricks(w: Int): List<Brick> =
        (0 until rows).flatMap { r ->
            (0 until cols).map { c ->
                val hp = if (r < (w - 1).coerceAtMost(rows - 1) || (r == 0 && runtime.difficulty >= 2)) 2 else 1
                Brick(r, c, hp, palette[(r + w - 1) % palette.size])
            }
        }
    var bricks by remember { mutableStateOf(buildWaveBricks(1)) }
    var active by remember { mutableStateOf(true) }

    LaunchedEffect(runtime.isPaused, active) {
        while (active) {
            val speedMul = (0.85f + runtime.difficulty * 0.16f + (wave - 1) * 0.08f).coerceAtMost(1.85f)
            delay(16L)
            if (runtime.isPaused) continue
            var nx = ballX + vx * speedMul
            var ny = ballY + vy * speedMul
            if (nx < 0.03f) { nx = 0.03f; vx = abs(vx) }
            if (nx > 0.97f) { nx = 0.97f; vx = -abs(vx) }
            if (ny < 0.03f) { ny = 0.03f; vy = abs(vy) }

            // Paddle collision
            val paddleW = 0.24f - runtime.difficulty * 0.02f
            if (ny >= 0.87f && ny <= 0.91f && vy > 0f && abs(nx - paddleX) <= paddleW / 2f + 0.025f) {
                val hitOffset = ((nx - paddleX) / (paddleW / 2f)).coerceIn(-1f, 1f)
                vx = hitOffset * 0.015f
                vy = -abs(vy)
                ny = 0.865f
            }

            // Brick collision
            val bw = 1f / cols
            val bh = 0.055f
            var hitIdx = -1
            for (i in bricks.indices) {
                val b = bricks[i]
                val left = b.c * bw + 0.008f
                val right = (b.c + 1) * bw - 0.008f
                val top = 0.06f + b.r * (bh + 0.01f)
                val bottom = top + bh
                if (nx in left..right && ny in top..bottom) {
                    hitIdx = i
                    break
                }
            }
            if (hitIdx >= 0) {
                val b = bricks[hitIdx]
                vy = -vy
                val nextBricks = bricks.toMutableList()
                if (b.hp > 1) nextBricks[hitIdx] = b.copy(hp = b.hp - 1)
                else nextBricks.removeAt(hitIdx)
                score += 20
                if (nextBricks.isEmpty()) {
                    wave++
                    lives = (lives + 1).coerceAtMost(5)
                    score += 120 * wave
                    bricks = buildWaveBricks(wave)
                    nx = paddleX
                    ny = 0.78f
                    vy = -abs(vy)
                } else {
                    bricks = nextBricks
                }
                runtime.onScoreChange(score)
                runtime.onStatusText("Wave $wave (Endless) • Lives: $lives • Bricks: ${bricks.size}")
            }

            // Fell below bottom
            if (ny > 1.02f) {
                lives--
                runtime.onStatusText("Lives: $lives • Drag horizontally to catch ball")
                if (lives <= 0) {
                    active = false
                    runtime.onGameOver(score, "Out of balls! Bricks left: ${bricks.size}")
                    break
                }
                nx = paddleX
                ny = 0.78f
                vy = -abs(vy)
            }
            ballX = nx; ballY = ny
        }
    }

    LaunchedEffect(Unit) { runtime.onStatusText("Drag anywhere to slide the neon paddle") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0A0F20))
            .border(1.5.dp, CatArcadeCoral.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    paddleX = (change.position.x / size.width.toFloat()).coerceIn(0.12f, 0.88f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bw = size.width / cols
            val bh = size.height * 0.055f
            bricks.forEach { b ->
                val x = b.c * bw + 6f
                val y = size.height * (0.06f + b.r * 0.065f)
                drawRoundRect(
                    color = if (b.hp > 1) Color.White else b.color,
                    topLeft = Offset(x, y),
                    size = Size(bw - 12f, bh),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }
            val pw = size.width * (0.24f - runtime.difficulty * 0.02f)
            drawRoundRect(
                color = CatPuzzleCyan,
                topLeft = Offset(paddleX * size.width - pw / 2f, size.height * 0.88f),
                size = Size(pw, 22f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawCircle(
                color = Color.White,
                radius = 14f,
                center = Offset(ballX * size.width, ballY * size.height)
            )
        }
    }
}

// =========================================================================
// 23. GALAXY BLASTER (Space Shooter)
// =========================================================================
private data class SpaceObj(val x: Float, val y: Float, val vx: Float = 0f, val vy: Float = 0f, val hp: Int = 1)

@Composable
fun SpaceShooterGame(runtime: GameRuntime) {
    var shipX by remember { mutableFloatStateOf(0.5f) }
    var bullets by remember { mutableStateOf<List<SpaceObj>>(emptyList()) }
    var enemies by remember { mutableStateOf<List<SpaceObj>>(emptyList()) }
    var score by remember { mutableIntStateOf(0) }
    var shields by remember { mutableIntStateOf(3) }
    var wave by remember { mutableIntStateOf(1) }
    var running by remember { mutableStateOf(true) }

    LaunchedEffect(runtime.isPaused, running) {
        var tick = 0
        while (running) {
            delay(24L)
            if (runtime.isPaused) continue
            tick++
            if (tick % 10 == 0) {
                bullets = bullets + SpaceObj(shipX, 0.82f, 0f, -0.032f)
            }
            val spawnRate = (38 - runtime.difficulty * 6 - wave * 2).coerceAtLeast(14)
            if (tick % spawnRate == 0) {
                enemies = enemies + SpaceObj(
                    x = Random.nextFloat() * 0.82f + 0.09f,
                    y = 0.04f,
                    vx = (Random.nextFloat() - 0.5f) * 0.008f,
                    vy = 0.006f + runtime.difficulty * 0.0018f + wave * 0.0005f,
                    hp = if (wave >= 3 && Random.nextFloat() < 0.25f) 2 else 1
                )
            }

            val nextBullets = bullets.map { it.copy(y = it.y + it.vy) }.filter { it.y > 0f }.toMutableList()
            val nextEnemies = mutableListOf<SpaceObj>()
            var hitScore = 0
            for (e in enemies) {
                val moved = e.copy(
                    x = (e.x + e.vx).coerceIn(0.06f, 0.94f),
                    y = e.y + e.vy
                )
                val hitB = nextBullets.indexOfFirst { abs(it.x - moved.x) < 0.07f && abs(it.y - moved.y) < 0.05f }
                if (hitB >= 0) {
                    nextBullets.removeAt(hitB)
                    if (moved.hp > 1) nextEnemies.add(moved.copy(hp = moved.hp - 1))
                    else hitScore += 20
                } else if (moved.y > 0.84f && abs(moved.x - shipX) < 0.09f) {
                    shields--
                } else if (moved.y > 0.96f) {
                    shields--
                } else {
                    nextEnemies.add(moved)
                }
            }
            bullets = nextBullets
            enemies = nextEnemies
            if (hitScore > 0) {
                score += hitScore
                wave = 1 + score / 160
                runtime.onScoreChange(score)
            }
            runtime.onStatusText("Wave $wave • Shields: $shields • Drag to steer starfighter")
            if (shields <= 0) {
                running = false
                runtime.onGameOver(score, "Your starfighter reached Wave $wave!")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF070B18))
            .border(1.5.dp, CatArcadeCoral.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    shipX = (change.position.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Stars
            for (i in 0..24) {
                drawCircle(Color.White.copy(alpha = 0.18f), 2.5f, Offset(((i * 97) % 100) / 100f * size.width, ((i * 53) % 100) / 100f * size.height))
            }
            // Bullets
            bullets.forEach { b ->
                drawLine(
                    CatPuzzleCyan,
                    Offset(b.x * size.width, b.y * size.height),
                    Offset(b.x * size.width, b.y * size.height + 22f),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
            }
            // Enemies
            enemies.forEach { e ->
                val cx = e.x * size.width; val cy = e.y * size.height
                drawCircle(if (e.hp > 1) WarningAmber else CatArcadeCoral, 22f, Offset(cx, cy))
                drawCircle(Color.Black.copy(alpha = 0.4f), 8f, Offset(cx, cy))
            }
            // Player Ship
            val sx = shipX * size.width; val sy = size.height * 0.88f
            val path = Path().apply {
                moveTo(sx, sy - 34f)
                lineTo(sx - 28f, sy + 20f)
                lineTo(sx, sy + 8f)
                lineTo(sx + 28f, sy + 20f)
                close()
            }
            drawPath(path, CatPuzzleCyan)
        }
    }
}

// =========================================================================
// 24. CYBER RUNNER (Endless Runner with Double-Jump)
// =========================================================================
private data class Obstacle(val x: Float, val aerial: Boolean)

@Composable
fun EndlessRunnerGame(runtime: GameRuntime) {
    var playerY by remember { mutableFloatStateOf(0f) } // height above ground (0..1)
    var velY by remember { mutableFloatStateOf(0f) }
    var jumpsLeft by remember { mutableIntStateOf(2) }
    var obstacles by remember { mutableStateOf<List<Obstacle>>(emptyList()) }
    var score by remember { mutableIntStateOf(0) }
    var alive by remember { mutableStateOf(true) }

    fun jump() {
        if (!runtime.isPaused && alive && jumpsLeft > 0) {
            velY = 0.048f
            jumpsLeft--
        }
    }

    LaunchedEffect(runtime.isPaused, alive) {
        var tick = 0
        while (alive) {
            delay(20L)
            if (runtime.isPaused) continue
            tick++
            // Gravity
            playerY += velY
            velY -= 0.0034f
            if (playerY <= 0f) {
                playerY = 0f
                velY = 0f
                jumpsLeft = 2
            }
            val speed = 0.015f + runtime.difficulty * 0.003f + (score / 1500f).coerceAtMost(0.012f)
            val spawnInterval = (58 - runtime.difficulty * 8).coerceAtLeast(30)
            if (tick % spawnInterval == 0) {
                obstacles = obstacles + Obstacle(1.08f, Random.nextFloat() < 0.35f)
            }
            obstacles = obstacles.map { it.copy(x = it.x - speed) }.filter { it.x > -0.1f }

            // Collision
            val hit = obstacles.any { ob ->
                val xClose = abs(ob.x - 0.2f) < 0.055f
                val yClash = if (ob.aerial) playerY in 0.16f..0.40f else playerY < 0.15f
                xClose && yClash
            }
            if (hit) {
                alive = false
                runtime.onGameOver(score, "Crashed at distance $score m!")
                break
            }
            if (tick % 4 == 0) {
                score += 2
                runtime.onScoreChange(score)
                runtime.onStatusText("Tap to Jump / Double-Jump • Distance: ${score}m")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0B1024))
            .border(1.5.dp, CatArcadeCoral.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) { detectTapGestures { jump() } }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val groundY = size.height * 0.78f
            drawLine(CatPuzzleCyan, Offset(0f, groundY), Offset(size.width, groundY), strokeWidth = 6f)
            // Obstacles
            obstacles.forEach { ob ->
                val ox = ob.x * size.width
                val oy = if (ob.aerial) groundY - size.height * 0.26f else groundY - 46f
                drawRoundRect(
                    color = if (ob.aerial) WarningAmber else CatArcadeCoral,
                    topLeft = Offset(ox - 20f, oy),
                    size = Size(40f, 46f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }
            // Runner
            val px = size.width * 0.2f
            val py = groundY - 52f - playerY * size.height * 0.52f
            drawRoundRect(
                color = CatBrainMint,
                topLeft = Offset(px - 22f, py),
                size = Size(44f, 52f),
                cornerRadius = CornerRadius(12f, 12f)
            )
        }
    }
}

// =========================================================================
// 25. BUBBLE SHOOTER
// =========================================================================
private val BUBBLE_PALETTE = listOf(CatArcadeCoral, CatPuzzleCyan, CatStrategyGold, CatBrainMint, CatCasualViolet)

@Composable
fun BubbleShooterGame(runtime: GameRuntime) {
    val cols = 8
    val rows = 10
    var grid by remember {
        mutableStateOf(
            List(rows * cols) { idx ->
                if (idx / cols < 3 + runtime.difficulty) Random.nextInt(4) else -1
            }
        )
    }
    var currentColor by remember { mutableIntStateOf(Random.nextInt(4)) }
    var nextColor by remember { mutableIntStateOf(Random.nextInt(4)) }
    var shotPos by remember { mutableStateOf<Offset?>(null) }
    var shotVel by remember { mutableStateOf(Offset.Zero) }
    var score by remember { mutableIntStateOf(0) }
    var active by remember { mutableStateOf(true) }

    fun popCluster(board: MutableList<Int>, startIdx: Int, color: Int): Int {
        val visited = mutableSetOf<Int>()
        val q = ArrayDeque<Int>()
        q.add(startIdx); visited.add(startIdx)
        while (q.isNotEmpty()) {
            val u = q.removeFirst()
            val r = u / cols; val c = u % cols
            listOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1).forEach { (nr, nc) ->
                if (nr in 0 until rows && nc in 0 until cols) {
                    val ni = nr * cols + nc
                    if (board[ni] == color && visited.add(ni)) q.add(ni)
                }
            }
        }
        return if (visited.size >= 3) {
            visited.forEach { board[it] = -1 }
            visited.size
        } else 0
    }

    LaunchedEffect(runtime.isPaused, active) {
        while (active) {
            delay(16L)
            if (runtime.isPaused) continue
            val pos = shotPos ?: continue
            var nx = pos.x + shotVel.x
            var ny = pos.y + shotVel.y
            var vx = shotVel.x
            if (nx < 0.05f) { nx = 0.05f; vx = abs(vx) }
            if (nx > 0.95f) { nx = 0.95f; vx = -abs(vx) }
            shotVel = Offset(vx, shotVel.y)

            val cellW = 1f / cols
            val cellH = 0.072f
            val r = ((ny - 0.04f) / cellH).toInt().coerceIn(0, rows - 1)
            val c = (nx / cellW).toInt().coerceIn(0, cols - 1)

            val hitCeiling = ny <= 0.07f
            val hitExisting = (0 until rows * cols).any { idx ->
                if (grid[idx] < 0) false
                else {
                    val br = idx / cols; val bc = idx % cols
                    val bx = (bc + 0.5f) * cellW
                    val by = 0.05f + br * cellH
                    hypot(nx - bx, ny - by) < cellW * 0.85f
                }
            }

            if (hitCeiling || hitExisting) {
                val targetIdx = if (grid[r * cols + c] < 0) r * cols + c
                else ((r + 1).coerceAtMost(rows - 1) * cols + c)
                val nextBoard = grid.toMutableList()
                nextBoard[targetIdx] = currentColor
                val popped = popCluster(nextBoard, targetIdx, currentColor)
                if (popped > 0) {
                    score += popped * 25
                    runtime.onScoreChange(score)
                }
                grid = nextBoard
                shotPos = null
                currentColor = nextColor
                nextColor = Random.nextInt(4)
                val remaining = nextBoard.count { it >= 0 }
                if (remaining == 0) {
                    score += 200
                    runtime.onScoreChange(score)
                    val filledRows = (3 + runtime.difficulty).coerceAtMost(6)
                    grid = List(rows * cols) { idx -> if (idx / cols < filledRows) Random.nextInt(4) else -1 }
                    runtime.onStatusText("Wave cleared! +200 bonus • Fresh endless ceiling!")
                } else if ((0 until cols).any { nextBoard[(rows - 1) * cols + it] >= 0 }) {
                    active = false
                    runtime.onGameOver(score, "Bubbles reached the launch floor!")
                } else {
                    runtime.onStatusText("Bubbles left: $remaining • Tap arena to aim & fire")
                }
            } else {
                shotPos = Offset(nx, ny)
            }
        }
    }

    LaunchedEffect(Unit) { runtime.onStatusText("Tap anywhere above the cannon to shoot bubbles!") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0A0F20))
            .border(1.5.dp, CatArcadeCoral.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (shotPos == null && !runtime.isPaused && active) {
                        val tx = offset.x / size.width
                        val ty = offset.y / size.height
                        val dx = tx - 0.5f
                        val dy = (ty - 0.90f).coerceAtMost(-0.15f)
                        val len = hypot(dx, dy).coerceAtLeast(0.01f)
                        shotPos = Offset(0.5f, 0.90f)
                        shotVel = Offset(dx / len * 0.028f, dy / len * 0.028f)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellW = size.width / cols
            val cellH = size.height * 0.072f
            val radius = cellW * 0.44f
            for (r in 0 until rows) for (c in 0 until cols) {
                val colIdx = grid[r * cols + c]
                if (colIdx >= 0) {
                    drawCircle(
                        color = BUBBLE_PALETTE[colIdx],
                        radius = radius,
                        center = Offset((c + 0.5f) * cellW, size.height * 0.05f + r * cellH)
                    )
                }
            }
            shotPos?.let { p ->
                drawCircle(BUBBLE_PALETTE[currentColor], radius, Offset(p.x * size.width, p.y * size.height))
            }
            // Launcher bubble
            drawCircle(BUBBLE_PALETTE[currentColor], radius * 1.1f, Offset(size.width * 0.5f, size.height * 0.90f))
            drawCircle(Color.White, radius * 1.1f, Offset(size.width * 0.5f, size.height * 0.90f), style = Stroke(3f))
            // Next preview
            drawCircle(BUBBLE_PALETTE[nextColor], radius * 0.65f, Offset(size.width * 0.85f, size.height * 0.90f))
        }
    }
}
