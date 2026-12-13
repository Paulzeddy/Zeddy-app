package com.example.games.casual

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.model.GameRuntime
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.*
import kotlin.random.Random

// =========================================================================
// 91. STACK TOWER (Precision Slicing Slab Drop)
// =========================================================================
private data class StackSlab(val left: Float, val width: Float, val color: Color)

@Composable
fun StackTowerGame(runtime: GameRuntime) {
    val colors = listOf(CatCasualViolet, CatPuzzleCyan, CatBrainMint, CatStrategyGold, CatArcadeCoral)
    var tower by remember { mutableStateOf(listOf(StackSlab(0.25f, 0.50f, colors[0]))) }
    var movingLeft by remember { mutableFloatStateOf(0.05f) }
    var movingDir by remember { mutableFloatStateOf(1f) }
    var score by remember { mutableIntStateOf(0) }
    var alive by remember { mutableStateOf(true) }

    val curWidth = tower.last().width

    LaunchedEffect(runtime.isPaused, alive) {
        while (alive) {
            delay(16L)
            if (runtime.isPaused) continue
            val spd = 0.011f + runtime.difficulty * 0.003f + (tower.size * 0.0005f).coerceAtMost(0.014f)
            var nl = movingLeft + movingDir * spd
            if (nl < 0.02f) { nl = 0.02f; movingDir = 1f }
            if (nl + curWidth > 0.98f) { nl = 0.98f - curWidth; movingDir = -1f }
            movingLeft = nl
        }
    }

    LaunchedEffect(tower.size) {
        runtime.onStatusText("Layers: ${tower.size - 1} • Tap anywhere to drop slab cleanly!")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0A0E20))
            .border(1.5.dp, CatCasualViolet.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectTapGestures {
                    if (runtime.isPaused || !alive) return@detectTapGestures
                    val prev = tower.last()
                    val overlapLeft = maxOf(prev.left, movingLeft)
                    val overlapRight = minOf(prev.left + prev.width, movingLeft + curWidth)
                    val newW = overlapRight - overlapLeft
                    if (newW < 0.03f) {
                        alive = false
                        runtime.onGameOver(score, "Tower reached ${tower.size - 1} layers!")
                    } else {
                        val perfect = abs(movingLeft - prev.left) < 0.025f
                        val finalLeft = if (perfect) prev.left else overlapLeft
                        val finalW = if (perfect) prev.width else newW
                        tower = tower + StackSlab(finalLeft, finalW, colors[tower.size % colors.size])
                        score += if (perfect) 30 else 15
                        runtime.onScoreChange(score)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val slabH = 34f
            val visible = tower.takeLast(14)
            visible.forEachIndexed { idx, s ->
                val y = size.height - (idx + 1) * (slabH + 4f) - 20f
                drawRoundRect(s.color, Offset(s.left * size.width, y), Size(s.width * size.width, slabH), CornerRadius(10f, 10f))
            }
            val topY = size.height - (visible.size + 1) * (slabH + 4f) - 20f
            drawRoundRect(
                colors[tower.size % colors.size],
                Offset(movingLeft * size.width, topY),
                Size(curWidth * size.width, slabH),
                CornerRadius(10f, 10f)
            )
        }
    }
}

// =========================================================================
// 92. COLOR SWITCH RING
// =========================================================================
@Composable
fun ColorSwitchGame(runtime: GameRuntime) {
    val ringColors = listOf(CatPuzzleCyan, CatArcadeCoral, CatStrategyGold, CatCasualViolet)
    var orbY by remember { mutableFloatStateOf(0.76f) }
    var velY by remember { mutableFloatStateOf(0f) }
    var orbColorIdx by remember { mutableIntStateOf(0) }
    var ringAngle by remember { mutableFloatStateOf(0f) }
    var passedBottom by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var alive by remember { mutableStateOf(true) }

    LaunchedEffect(runtime.isPaused, alive) {
        while (alive) {
            delay(18L)
            if (runtime.isPaused) continue
            ringAngle = (ringAngle + 2.2f + runtime.difficulty * 0.8f) % 360f
            velY += 0.0018f
            orbY += velY
            if (orbY > 0.88f) { orbY = 0.88f; velY = 0f }

            // Check ring crossing at bottom (0.62) and top (0.32)
            fun colorAtAngle(worldDeg: Float): Int {
                val rel = ((worldDeg - ringAngle) % 360f + 360f) % 360f
                return (rel / 90f).toInt().coerceIn(0, 3)
            }
            if (orbY in 0.59f..0.64f) {
                val arcIdx = colorAtAngle(90f) // bottom of ring = 90 deg
                if (arcIdx != orbColorIdx) {
                    alive = false
                    runtime.onGameOver(score, "Hit wrong ring color!")
                    break
                } else passedBottom = true
            }
            if (orbY in 0.30f..0.35f) {
                val arcIdx = colorAtAngle(270f) // top of ring = 270 deg
                if (arcIdx != orbColorIdx) {
                    alive = false
                    runtime.onGameOver(score, "Clipped mismatched top arc!")
                    break
                }
            }
            if (orbY < 0.22f && passedBottom) {
                score += 30
                runtime.onScoreChange(score)
                orbY = 0.80f; velY = 0f; passedBottom = false
                orbColorIdx = Random.nextInt(4)
            }
            runtime.onStatusText("Tap to hop through the ring segment matching your orb's color!")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0A0D1D))
            .border(1.5.dp, CatCasualViolet.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectTapGestures { if (!runtime.isPaused && alive) velY = -0.026f }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f; val cy = size.height * 0.47f
            val r = size.height * 0.15f
            for (i in 0..3) {
                drawArc(
                    color = ringColors[i],
                    startAngle = ringAngle + i * 90f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(24f, cap = StrokeCap.Butt)
                )
            }
            drawCircle(ringColors[orbColorIdx], 20f, Offset(cx, orbY * size.height))
            drawCircle(Color.White, 20f, Offset(cx, orbY * size.height), style = Stroke(3f))
        }
    }
}

// =========================================================================
// 93. KNIFE HIT WHEEL
// =========================================================================
@Composable
fun KnifeHitGame(runtime: GameRuntime) {
    var wheelAngle by remember { mutableFloatStateOf(0f) }
    var stuckAngles by remember { mutableStateOf(listOf(0f, 180f)) }
    var flyingY by remember { mutableFloatStateOf(-1f) }
    var stage by remember { mutableIntStateOf(1) }
    var knivesLeft by remember { mutableIntStateOf(6 + runtime.difficulty) }
    var score by remember { mutableIntStateOf(0) }
    var alive by remember { mutableStateOf(true) }

    LaunchedEffect(runtime.isPaused, alive) {
        while (alive) {
            delay(16L)
            if (runtime.isPaused) continue
            val dir = if (stage % 2 == 0) -1f else 1f
            wheelAngle = (wheelAngle + dir * (2.3f + runtime.difficulty * 0.7f + stage * 0.4f) + 360f) % 360f
            if (flyingY > 0f) {
                flyingY -= 0.055f
                if (flyingY <= 0.46f) {
                    val impactAngle = ((90f - wheelAngle) % 360f + 360f) % 360f
                    val collision = stuckAngles.any { a ->
                        val diff = abs(a - impactAngle)
                        minOf(diff, 360f - diff) < 18f
                    }
                    if (collision) {
                        alive = false
                        runtime.onGameOver(score, "Blade collided with an embedded knife!")
                    } else {
                        stuckAngles = stuckAngles + impactAngle
                        knivesLeft--
                        score += 20
                        runtime.onScoreChange(score)
                        flyingY = -1f
                        if (knivesLeft <= 0) {
                            stage++
                            score += 60
                            runtime.onScoreChange(score)
                            stuckAngles = listOf(0f, 120f, 240f).take(1 + stage % 3)
                            knivesLeft = 6 + runtime.difficulty
                        }
                    }
                }
            }
            runtime.onStatusText("Stage $stage • Knives left: $knivesLeft • Tap anywhere to throw!")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0A0F20))
            .border(1.5.dp, CatCasualViolet.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectTapGestures {
                    if (flyingY < 0f && !runtime.isPaused && alive) flyingY = 0.84f
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f; val cy = size.height * 0.34f; val rad = 92f
            // Stuck knives
            stuckAngles.forEach { a ->
                val worldRad = Math.toRadians((a + wheelAngle).toDouble())
                val p1 = Offset(cx + cos(worldRad).toFloat() * (rad - 10f), cy + sin(worldRad).toFloat() * (rad - 10f))
                val p2 = Offset(cx + cos(worldRad).toFloat() * (rad + 58f), cy + sin(worldRad).toFloat() * (rad + 58f))
                drawLine(CatPuzzleCyan, p1, p2, 10f, StrokeCap.Round)
            }
            // Spinning log
            drawCircle(CatStrategyGold, rad, Offset(cx, cy))
            drawCircle(Color(0xFF4A2E0A), rad * 0.72f, Offset(cx, cy))
            // Flying or ready knife
            val ky = if (flyingY > 0f) flyingY * size.height else size.height * 0.84f
            drawLine(Color.White, Offset(cx, ky), Offset(cx, ky + 62f), 12f, StrokeCap.Round)
        }
    }
}

// =========================================================================
// 94. PLINKO CASCADE (Peg Pyramid Drop Multipliers)
// =========================================================================
private data class PlinkoBall(val x: Float, val y: Float, val vx: Float, val vy: Float)

@Composable
fun PlinkoDropGame(runtime: GameRuntime) {
    val pegs = remember {
        buildList {
            for (r in 0..6) {
                val cols = 5 + (r % 2)
                for (c in 0 until cols) {
                    val fx = if (r % 2 == 0) 0.14f + c * 0.18f else 0.08f + c * 0.168f
                    add(Offset(fx, 0.18f + r * 0.095f))
                }
            }
        }
    }
    val slotScores = listOf(20, 40, 100, 40, 20)
    var balls by remember { mutableStateOf<List<PlinkoBall>>(emptyList()) }
    var tokensLeft by remember { mutableIntStateOf(10) }
    var score by remember { mutableIntStateOf(0) }
    var ended by remember { mutableStateOf(false) }

    LaunchedEffect(runtime.isPaused, ended) {
        while (!ended) {
            delay(18L)
            if (runtime.isPaused) continue
            val next = mutableListOf<PlinkoBall>()
            for (b in balls) {
                var vx = b.vx * 0.99f; var vy = b.vy + 0.0012f
                var nx = b.x + vx; var ny = b.y + vy
                if (nx < 0.05f) { nx = 0.05f; vx = abs(vx) * 0.7f }
                if (nx > 0.95f) { nx = 0.95f; vx = -abs(vx) * 0.7f }
                pegs.forEach { p ->
                    val dx = nx - p.x; val dy = ny - p.y
                    val d = hypot(dx, dy)
                    if (d < 0.042f && d > 0.001f) {
                        vx = (dx / d) * 0.011f + (Random.nextFloat() - 0.5f) * 0.004f
                        vy = (dy / d) * 0.011f
                    }
                }
                if (ny >= 0.88f) {
                    val slot = (nx * 5).toInt().coerceIn(0, 4)
                    score += slotScores[slot]
                    runtime.onScoreChange(score)
                } else {
                    next.add(PlinkoBall(nx, ny, vx, vy))
                }
            }
            balls = next
            runtime.onStatusText("Tokens left: $tokensLeft • Tap top zone to drop Plinko tokens!")
            if (tokensLeft == 0 && next.isEmpty()) {
                ended = true
                if (score >= 300) runtime.onVictory(score, "Jackpot Plinko cascade: $score pts!")
                else runtime.onGameOver(score, "All 10 tokens dropped! Score: $score")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0A0F22))
            .border(1.5.dp, CatCasualViolet.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (tokensLeft > 0 && !runtime.isPaused && !ended) {
                        tokensLeft--
                        balls = balls + PlinkoBall((offset.x / size.width).coerceIn(0.1f, 0.9f), 0.06f, (Random.nextFloat() - 0.5f) * 0.004f, 0.004f)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            pegs.forEach { p -> drawCircle(Color.White.copy(alpha = 0.75f), 8f, Offset(p.x * size.width, p.y * size.height)) }
            val slotColors = listOf(CatPuzzleCyan, CatBrainMint, CatStrategyGold, CatBrainMint, CatPuzzleCyan)
            val sw = size.width / 5f
            for (i in 0..4) {
                drawRoundRect(slotColors[i].copy(alpha = 0.35f), Offset(i * sw + 4f, size.height * 0.88f), Size(sw - 8f, size.height * 0.10f), CornerRadius(10f, 10f))
            }
            balls.forEach { b -> drawCircle(CatArcadeCoral, 14f, Offset(b.x * size.width, b.y * size.height)) }
        }
    }
}

// =========================================================================
// 95. BOUNCE PADS (Hop Across Safe Glowing Pads)
// =========================================================================
private data class BounceTile(val x: Float, val y: Float, val hazard: Boolean)

@Composable
fun BouncePadsGame(runtime: GameRuntime) {
    var bx by remember { mutableFloatStateOf(0.5f) }
    var by by remember { mutableFloatStateOf(0.3f) }
    var vy by remember { mutableFloatStateOf(0f) }
    var pads by remember {
        mutableStateOf(
            List(7) { i -> BounceTile(0.18f + (i % 3) * 0.32f, 0.16f + i * 0.13f, i % 4 == 3) }
        )
    }
    var score by remember { mutableIntStateOf(0) }
    var alive by remember { mutableStateOf(true) }

    LaunchedEffect(runtime.isPaused, alive) {
        while (alive) {
            delay(18L)
            if (runtime.isPaused) continue
            vy += 0.0014f
            by += vy
            val scroll = 0.0045f + runtime.difficulty * 0.0015f
            val moved = pads.map { it.copy(y = it.y - scroll) }.filter { it.y > 0.05f }.toMutableList()
            while (moved.size < 7) {
                moved.add(BounceTile(Random.nextFloat() * 0.74f + 0.13f, 0.98f, Random.nextFloat() < 0.25f))
            }
            pads = moved
            if (vy > 0f) {
                val hit = moved.firstOrNull { p -> abs(bx - p.x) < 0.13f && abs(by - p.y) < 0.032f }
                if (hit != null) {
                    if (hit.hazard) {
                        alive = false
                        runtime.onGameOver(score, "Landed on a red hazard pad!")
                        break
                    } else {
                        vy = -0.028f
                        score += 15
                        runtime.onScoreChange(score)
                    }
                }
            }
            if (by > 0.99f || by < 0.03f) {
                alive = false
                runtime.onGameOver(score, "Bounced out of bounds! Score: $score")
            }
            runtime.onStatusText("Drag left/right to bounce on Cyan pads • Avoid Red hazard pads!")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0A0F20))
            .border(1.5.dp, CatCasualViolet.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    bx = (change.position.x / size.width.toFloat()).coerceIn(0.06f, 0.94f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            pads.forEach { p ->
                val pw = size.width * 0.22f
                drawRoundRect(
                    color = if (p.hazard) DangerRed else CatPuzzleCyan,
                    topLeft = Offset(p.x * size.width - pw / 2f, p.y * size.height),
                    size = Size(pw, 18f),
                    cornerRadius = CornerRadius(9f, 9f)
                )
            }
            drawCircle(CatCasualViolet, 18f, Offset(bx * size.width, by * size.height - 16f))
        }
    }
}
