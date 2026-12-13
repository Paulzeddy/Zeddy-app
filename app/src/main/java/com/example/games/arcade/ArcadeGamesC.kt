package com.example.games.arcade

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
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
// 31. FRUIT SLICER (Arcing Fruits, Blade Trail & Bombs)
// =========================================================================
private data class FlyingFruit(val x: Float, val y: Float, val vx: Float, val vy: Float, val color: Color, val isBomb: Boolean)

@Composable
fun FruitSliceGame(runtime: GameRuntime) {
    var items by remember { mutableStateOf<List<FlyingFruit>>(emptyList()) }
    var trail by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var score by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }
    var running by remember { mutableStateOf(true) }
    val colors = listOf(CatArcadeCoral, CatStrategyGold, CatBrainMint, CatCasualViolet, CatPuzzleCyan)

    LaunchedEffect(runtime.isPaused, running) {
        var tick = 0
        while (running) {
            delay(20L)
            if (runtime.isPaused) continue
            tick++
            val spawnEvery = (36 - runtime.difficulty * 6).coerceAtLeast(16)
            if (tick % spawnEvery == 0) {
                items = items + FlyingFruit(
                    x = Random.nextFloat() * 0.7f + 0.15f,
                    y = 1.02f,
                    vx = (Random.nextFloat() - 0.5f) * 0.012f,
                    vy = -(0.036f + Random.nextFloat() * 0.011f),
                    color = colors.random(),
                    isBomb = Random.nextFloat() < 0.18f
                )
            }
            val kept = mutableListOf<FlyingFruit>()
            for (f in items) {
                val nf = f.copy(x = f.x + f.vx, y = f.y + f.vy, vy = f.vy + 0.0011f)
                if (nf.y > 1.12f && nf.vy > 0f) {
                    if (!nf.isBomb) lives--
                } else {
                    kept.add(nf)
                }
            }
            items = kept
            if (trail.size > 10) trail = trail.drop(2)
            runtime.onStatusText("Lives: $lives • Swipe across fruits! Avoid dark bombs!")
            if (lives <= 0) {
                running = false
                runtime.onGameOver(score, "Sliced ${score / 15} juicy fruits!")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0A0E1F))
            .border(1.5.dp, CatArcadeCoral.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { trail = emptyList() }
                ) { change, _ ->
                    if (runtime.isPaused || !running) return@detectDragGestures
                    val nx = change.position.x / size.width
                    val ny = change.position.y / size.height
                    trail = (trail + Offset(nx, ny)).takeLast(12)
                    val remaining = mutableListOf<FlyingFruit>()
                    for (f in items) {
                        if (hypot(f.x - nx, f.y - ny) < 0.095f) {
                            if (f.isBomb) {
                                lives = 0
                                running = false
                                runtime.onGameOver(score, "You sliced a bomb!")
                            } else {
                                score += 15
                                runtime.onScoreChange(score)
                            }
                        } else {
                            remaining.add(f)
                        }
                    }
                    items = remaining
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            items.forEach { f ->
                val c = Offset(f.x * size.width, f.y * size.height)
                if (f.isBomb) {
                    drawCircle(Color(0xFF1F2937), 30f, c)
                    drawCircle(DangerRed, 30f, c, style = Stroke(5f))
                } else {
                    drawCircle(f.color, 30f, c)
                    drawCircle(Color.White.copy(alpha = 0.35f), 10f, c + Offset(-8f, -8f))
                }
            }
            for (i in 0 until trail.lastIndex) {
                drawLine(
                    CatPuzzleCyan,
                    Offset(trail[i].x * size.width, trail[i].y * size.height),
                    Offset(trail[i + 1].x * size.width, trail[i + 1].y * size.height),
                    strokeWidth = 9f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

// =========================================================================
// 32. BALLOON POP
// =========================================================================
private data class Balloon(val id: Int, val x: Float, val y: Float, val speed: Float, val type: Int) // 0=normal, 1=star, 2=spike

@Composable
fun BalloonPopGame(runtime: GameRuntime) {
    var balloons by remember { mutableStateOf<List<Balloon>>(emptyList()) }
    var score by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(5) }
    var timeLeft by remember { mutableIntStateOf(35) }
    var running by remember { mutableStateOf(true) }

    LaunchedEffect(runtime.isPaused, running) {
        var tick = 0
        var nextId = 1
        while (running) {
            delay(25L)
            if (runtime.isPaused) continue
            tick++
            if (tick % 40 == 0) {
                timeLeft--
                if (timeLeft <= 0) {
                    running = false
                    runtime.onVictory(score + lives * 20, "Popped all waves in 35s!")
                    break
                }
            }
            val spawnEvery = (26 - runtime.difficulty * 5).coerceAtLeast(10)
            if (tick % spawnEvery == 0) {
                val r = Random.nextFloat()
                balloons = balloons + Balloon(
                    id = nextId++,
                    x = Random.nextFloat() * 0.78f + 0.11f,
                    y = 1.05f,
                    speed = 0.008f + runtime.difficulty * 0.0025f + Random.nextFloat() * 0.005f,
                    type = when {
                        r < 0.16f -> 2
                        r < 0.34f -> 1
                        else -> 0
                    }
                )
            }
            val next = mutableListOf<Balloon>()
            for (b in balloons) {
                val ny = b.y - b.speed
                if (ny < -0.05f) {
                    if (b.type != 2) lives--
                } else {
                    next.add(b.copy(y = ny, x = (b.x + sin(tick * 0.08f + b.id) * 0.003f).coerceIn(0.08f, 0.92f)))
                }
            }
            balloons = next
            runtime.onStatusText("Time: ${timeLeft}s • Lives: $lives • Avoid Dark Spiked Balloons")
            if (lives <= 0) {
                running = false
                runtime.onGameOver(score, "Too many balloons escaped!")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0A1228))
            .border(1.5.dp, CatArcadeCoral.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (runtime.isPaused || !running) return@detectTapGestures
                    val tx = offset.x / size.width
                    val ty = offset.y / size.height
                    val hit = balloons.firstOrNull { hypot(it.x - tx, it.y - ty) < 0.10f }
                    if (hit != null) {
                        balloons = balloons.filterNot { it.id == hit.id }
                        when (hit.type) {
                            0 -> score += 15
                            1 -> score += 35
                            2 -> lives--
                        }
                        runtime.onScoreChange(score)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            balloons.forEach { b ->
                val c = Offset(b.x * size.width, b.y * size.height)
                val col = when (b.type) {
                    1 -> CatStrategyGold
                    2 -> Color(0xFF1F2937)
                    else -> listOf(CatArcadeCoral, CatPuzzleCyan, CatBrainMint, CatCasualViolet)[b.id % 4]
                }
                drawLine(Color.White.copy(alpha = 0.4f), c + Offset(0f, 32f), c + Offset(0f, 64f), 3f)
                drawCircle(col, 32f, c)
                if (b.type == 2) drawCircle(DangerRed, 32f, c, style = Stroke(5f))
            }
        }
    }
}

// =========================================================================
// 33. BULLSEYE TARGET SHOOTING
// =========================================================================
private data class RangeTarget(val id: Int, val x: Float, val y: Float, val vx: Float, val radius: Float)

@Composable
fun TargetShootGame(runtime: GameRuntime) {
    var targets by remember {
        mutableStateOf(
            List(3) { i ->
                RangeTarget(i, 0.25f + i * 0.25f, 0.25f + i * 0.22f, (if (i % 2 == 0) 1 else -1) * (0.008f + runtime.difficulty * 0.003f), 0.095f)
            }
        )
    }
    var score by remember { mutableIntStateOf(0) }
    var shots by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(30) }
    var running by remember { mutableStateOf(true) }

    LaunchedEffect(runtime.isPaused, running) {
        var tick = 0
        while (running) {
            delay(20L)
            if (runtime.isPaused) continue
            tick++
            if (tick % 50 == 0) {
                timeLeft--
                if (timeLeft <= 0) {
                    running = false
                    if (score >= 200) runtime.onVictory(score, "Sharpshooter! $score pts in 30s")
                    else runtime.onGameOver(score, "Time up! Score: $score ($shots shots)")
                    break
                }
            }
            targets = targets.map { t ->
                var nx = t.x + t.vx
                var nvx = t.vx
                if (nx < 0.12f) { nx = 0.12f; nvx = abs(nvx) }
                if (nx > 0.88f) { nx = 0.88f; nvx = -abs(nvx) }
                t.copy(x = nx, vx = nvx)
            }
            runtime.onStatusText("Time: ${timeLeft}s • Tap bullseye centers for 50pt bonus!")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0A0F1E))
            .border(1.5.dp, CatArcadeCoral.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (runtime.isPaused || !running) return@detectTapGestures
                    shots++
                    val tx = offset.x / size.width
                    val ty = offset.y / size.height
                    val hit = targets.firstOrNull { hypot(it.x - tx, it.y - ty) < it.radius }
                    if (hit != null) {
                        val d = hypot(hit.x - tx, hit.y - ty)
                        val pts = when {
                            d < hit.radius * 0.35f -> 50
                            d < hit.radius * 0.7f -> 25
                            else -> 10
                        }
                        score += pts
                        runtime.onScoreChange(score)
                        targets = targets.map {
                            if (it.id == hit.id) it.copy(
                                x = Random.nextFloat() * 0.7f + 0.15f,
                                y = Random.nextFloat() * 0.7f + 0.15f,
                                vx = (if (Random.nextBoolean()) 1 else -1) * (0.008f + runtime.difficulty * 0.004f)
                            ) else it
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            targets.forEach { t ->
                val c = Offset(t.x * size.width, t.y * size.height)
                val r = t.radius * size.width
                drawCircle(CatArcadeCoral, r, c)
                drawCircle(Color.White, r * 0.66f, c)
                drawCircle(CatStrategyGold, r * 0.33f, c)
            }
        }
    }
}

// =========================================================================
// 34. TURBO HIGHWAY RACING (3-Lane Dodger)
// =========================================================================
private data class RoadItem(val lane: Int, val y: Float, val isCoin: Boolean)

@Composable
fun RacingGame(runtime: GameRuntime) {
    var lane by remember { mutableIntStateOf(1) }
    var items by remember { mutableStateOf<List<RoadItem>>(emptyList()) }
    var stripeOffset by remember { mutableFloatStateOf(0f) }
    var score by remember { mutableIntStateOf(0) }
    var alive by remember { mutableStateOf(true) }

    LaunchedEffect(runtime.isPaused, alive) {
        var tick = 0
        while (alive) {
            delay(22L)
            if (runtime.isPaused) continue
            tick++
            val speed = 0.017f + runtime.difficulty * 0.004f + (score / 2500f).coerceAtMost(0.012f)
            stripeOffset = (stripeOffset + speed) % 0.15f
            val spawnEvery = (28 - runtime.difficulty * 5).coerceAtLeast(13)
            if (tick % spawnEvery == 0) {
                items = items + RoadItem(Random.nextInt(3), -0.08f, Random.nextFloat() < 0.32f)
            }
            val kept = mutableListOf<RoadItem>()
            for (it in items) {
                val ny = it.y + speed
                val collide = it.lane == lane && ny in 0.72f..0.90f
                if (collide) {
                    if (it.isCoin) {
                        score += 35
                        runtime.onScoreChange(score)
                    } else {
                        alive = false
                        runtime.onGameOver(score, "Crashed on Turbo Highway! Score: $score")
                    }
                } else if (ny < 1.08f) {
                    kept.add(it.copy(y = ny))
                }
            }
            items = kept
            if (tick % 5 == 0 && alive) {
                score += 2
                runtime.onScoreChange(score)
                runtime.onStatusText("Tap Left/Right to weave lanes • Grab gold boosts!")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF141928))
                .border(1.5.dp, CatArcadeCoral.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val third = size.width / 3f
                        lane = (offset.x / third).toInt().coerceIn(0, 2)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val lw = size.width / 3f
                // Lane lines
                for (l in 1..2) {
                    var y = stripeOffset * size.height - 60f
                    while (y < size.height) {
                        drawLine(Color.White.copy(alpha = 0.25f), Offset(l * lw, y), Offset(l * lw, y + 40f), 6f)
                        y += size.height * 0.15f
                    }
                }
                // Traffic & coins
                items.forEach { it ->
                    val cx = (it.lane + 0.5f) * lw
                    val cy = it.y * size.height
                    if (it.isCoin) {
                        drawCircle(CatStrategyGold, 22f, Offset(cx, cy))
                    } else {
                        drawRoundRect(CatArcadeCoral, Offset(cx - 28f, cy - 42f), Size(56f, 84f), CornerRadius(14f, 14f))
                    }
                }
                // Player car
                val px = (lane + 0.5f) * lw
                val py = size.height * 0.82f
                drawRoundRect(CatPuzzleCyan, Offset(px - 28f, py - 44f), Size(56f, 88f), CornerRadius(14f, 14f))
                drawRoundRect(Color.White.copy(alpha = 0.6f), Offset(px - 18f, py - 24f), Size(36f, 22f), CornerRadius(6f, 6f))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { if (lane > 0) lane-- }, modifier = Modifier.weight(1f).height(52.dp)) { Text("◀ LEFT") }
            Button(onClick = { if (lane < 2) lane++ }, modifier = Modifier.weight(1f).height(52.dp)) { Text("RIGHT ▶") }
        }
    }
}

// =========================================================================
// 35. CLOUD JUMPER (Vertical Platform Climber)
// =========================================================================
private data class JumpPlatform(val x: Float, val y: Float, val spring: Boolean)

@Composable
fun PlatformJumperGame(runtime: GameRuntime) {
    var px by remember { mutableFloatStateOf(0.5f) }
    var py by remember { mutableFloatStateOf(0.75f) }
    var vy by remember { mutableFloatStateOf(-0.032f) }
    var platforms by remember {
        mutableStateOf(
            List(8) { i -> JumpPlatform(if (i == 0) 0.5f else Random.nextFloat() * 0.72f + 0.14f, 0.88f - i * 0.12f, i % 4 == 3) }
        )
    }
    var score by remember { mutableIntStateOf(0) }
    var alive by remember { mutableStateOf(true) }

    LaunchedEffect(runtime.isPaused, alive) {
        while (alive) {
            delay(18L)
            if (runtime.isPaused) continue
            vy += 0.0014f
            py += vy
            if (vy > 0f) {
                val landed = platforms.firstOrNull { p ->
                    abs(px - p.x) < 0.14f && py in (p.y - 0.045f)..(p.y + 0.025f)
                }
                if (landed != null) {
                    vy = if (landed.spring) -0.052f else -0.034f
                }
            }
            if (py < 0.42f) {
                val shift = 0.42f - py
                py = 0.42f
                score += (shift * 240).toInt()
                runtime.onScoreChange(score)
                val moved = platforms.map { it.copy(y = it.y + shift) }.filter { it.y < 1.02f }.toMutableList()
                while (moved.size < 8) {
                    val topY = moved.minOfOrNull { it.y } ?: 0.2f
                    moved.add(JumpPlatform(Random.nextFloat() * 0.72f + 0.14f, topY - (0.11f + runtime.difficulty * 0.012f), Random.nextFloat() < 0.22f))
                }
                platforms = moved
            }
            runtime.onStatusText("Drag left/right to bounce higher! Altitude: ${score}m")
            if (py > 1.05f) {
                alive = false
                runtime.onGameOver(score, "Climbed $score meters skyward!")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0A1024))
            .border(1.5.dp, CatArcadeCoral.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    px = (change.position.x / size.width.toFloat()).coerceIn(0.06f, 0.94f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            platforms.forEach { p ->
                val pw = size.width * 0.22f
                drawRoundRect(
                    color = if (p.spring) CatBrainMint else CatPuzzleCyan,
                    topLeft = Offset(p.x * size.width - pw / 2f, p.y * size.height),
                    size = Size(pw, 16f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
            drawCircle(CatArcadeCoral, 20f, Offset(px * size.width, py * size.height - 20f))
        }
    }
}
