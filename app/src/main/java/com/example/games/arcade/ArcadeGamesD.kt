package com.example.games.arcade

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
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
// 36. ASTEROID BLASTER (360-degree Space Shooter)
// =========================================================================
private data class Rock(val x: Float, val y: Float, val vx: Float, val vy: Float, val r: Float)
private data class Bolt(val x: Float, val y: Float, val vx: Float, val vy: Float, val ttl: Int)

@Composable
fun AsteroidsGame(runtime: GameRuntime) {
    var sx by remember { mutableFloatStateOf(0.5f) }
    var sy by remember { mutableFloatStateOf(0.5f) }
    var angle by remember { mutableFloatStateOf(-PI.toFloat() / 2f) }
    var svx by remember { mutableFloatStateOf(0f) }
    var svy by remember { mutableFloatStateOf(0f) }
    var rocks by remember {
        mutableStateOf(
            List(3 + runtime.difficulty) {
                Rock(if (Random.nextBoolean()) 0.1f else 0.9f, Random.nextFloat(), (Random.nextFloat() - 0.5f) * 0.01f, (Random.nextFloat() - 0.5f) * 0.01f, 0.06f)
            }
        )
    }
    var bolts by remember { mutableStateOf<List<Bolt>>(emptyList()) }
    var score by remember { mutableIntStateOf(0) }
    var alive by remember { mutableStateOf(true) }

    LaunchedEffect(runtime.isPaused, alive) {
        while (alive) {
            delay(20L)
            if (runtime.isPaused) continue
            sx = (sx + svx + 1f) % 1f
            sy = (sy + svy + 1f) % 1f
            svx *= 0.985f; svy *= 0.985f

            val nextBolts = bolts.map { it.copy(x = (it.x + it.vx + 1f) % 1f, y = (it.y + it.vy + 1f) % 1f, ttl = it.ttl - 1) }.filter { it.ttl > 0 }.toMutableList()
            val nextRocks = mutableListOf<Rock>()
            for (rk in rocks) {
                val moved = rk.copy(x = (rk.x + rk.vx + 1f) % 1f, y = (rk.y + rk.vy + 1f) % 1f)
                val hitB = nextBolts.indexOfFirst { hypot(it.x - moved.x, it.y - moved.y) < moved.r + 0.02f }
                if (hitB >= 0) {
                    nextBolts.removeAt(hitB)
                    score += 25
                    runtime.onScoreChange(score)
                    if (moved.r > 0.036f) {
                        nextRocks.add(Rock(moved.x, moved.y, -moved.vy, moved.vx, moved.r * 0.62f))
                        nextRocks.add(Rock(moved.x, moved.y, moved.vy, -moved.vx, moved.r * 0.62f))
                    }
                } else {
                    nextRocks.add(moved)
                }
            }
            if (nextRocks.isEmpty()) {
                repeat(4 + runtime.difficulty) {
                    nextRocks.add(Rock(0.05f, Random.nextFloat(), (Random.nextFloat() - 0.5f) * 0.012f, (Random.nextFloat() - 0.5f) * 0.012f, 0.06f))
                }
                score += 80
                runtime.onScoreChange(score)
            }
            bolts = nextBolts
            rocks = nextRocks
            runtime.onStatusText("Asteroids remaining: ${nextRocks.size} • Rotate, Thrust & Fire!")
            if (nextRocks.any { hypot(it.x - sx, it.y - sy) < it.r + 0.025f }) {
                alive = false
                runtime.onGameOver(score, "Ship destroyed by asteroid impact!")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF060915))
                .border(1.5.dp, CatArcadeCoral.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                rocks.forEach { r ->
                    drawCircle(CatStrategyGold, r.r * size.minDimension, Offset(r.x * size.width, r.y * size.height), style = Stroke(5f))
                }
                bolts.forEach { b ->
                    drawCircle(CatPuzzleCyan, 6f, Offset(b.x * size.width, b.y * size.height))
                }
                val cx = sx * size.width; val cy = sy * size.height
                val nose = Offset(cx + cos(angle) * 26f, cy + sin(angle) * 26f)
                val left = Offset(cx + cos(angle + 2.4f) * 22f, cy + sin(angle + 2.4f) * 22f)
                val right = Offset(cx + cos(angle - 2.4f) * 22f, cy + sin(angle - 2.4f) * 22f)
                val path = Path().apply { moveTo(nose.x, nose.y); lineTo(left.x, left.y); lineTo(right.x, right.y); close() }
                drawPath(path, CatArcadeCoral)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { angle -= 0.35f }, modifier = Modifier.weight(1f).height(52.dp)) { Text("↺") }
            FilledTonalButton(onClick = { angle += 0.35f }, modifier = Modifier.weight(1f).height(52.dp)) { Text("↻") }
            FilledTonalButton(onClick = { svx += cos(angle) * 0.006f; svy += sin(angle) * 0.006f }, modifier = Modifier.weight(1.2f).height(52.dp)) { Text("THRUST") }
            Button(onClick = { bolts = bolts + Bolt(sx, sy, cos(angle) * 0.028f, sin(angle) * 0.028f, 36) }, modifier = Modifier.weight(1.2f).height(52.dp)) { Text("FIRE") }
        }
    }
}

// =========================================================================
// 37. MISSILE SHIELD DEFENSE
// =========================================================================
private data class Meteor(val x: Float, val y: Float, val vx: Float, val vy: Float)
private data class Blast(val x: Float, val y: Float, val r: Float)

@Composable
fun MissileDefenseGame(runtime: GameRuntime) {
    var meteors by remember { mutableStateOf<List<Meteor>>(emptyList()) }
    var blasts by remember { mutableStateOf<List<Blast>>(emptyList()) }
    var domes by remember { mutableStateOf(listOf(true, true, true)) }
    var score by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(true) }

    LaunchedEffect(runtime.isPaused, running) {
        var tick = 0
        while (running) {
            delay(24L)
            if (runtime.isPaused) continue
            tick++
            val spawnEvery = (38 - runtime.difficulty * 7).coerceAtLeast(16)
            if (tick % spawnEvery == 0) {
                val sx = Random.nextFloat() * 0.8f + 0.1f
                val targetX = listOf(0.2f, 0.5f, 0.8f).random()
                val speed = 0.0055f + runtime.difficulty * 0.0018f
                val dx = targetX - sx
                val len = hypot(dx, 0.9f)
                meteors = meteors + Meteor(sx, 0f, dx / len * speed, 0.9f / len * speed)
            }
            blasts = blasts.map { it.copy(r = it.r + 0.009f) }.filter { it.r < 0.14f }
            val kept = mutableListOf<Meteor>()
            val nextDomes = domes.toMutableList()
            for (m in meteors) {
                val nm = m.copy(x = m.x + m.vx, y = m.y + m.vy)
                if (blasts.any { hypot(it.x - nm.x, it.y - nm.y) < it.r }) {
                    score += 20
                    runtime.onScoreChange(score)
                } else if (nm.y >= 0.88f) {
                    val domeIdx = when {
                        nm.x < 0.35f -> 0
                        nm.x < 0.65f -> 1
                        else -> 2
                    }
                    nextDomes[domeIdx] = false
                } else {
                    kept.add(nm)
                }
            }
            meteors = kept
            domes = nextDomes
            val aliveDomes = nextDomes.count { it }
            runtime.onStatusText("Shield Domes: $aliveDomes/3 • Tap sky to detonate shockwaves!")
            if (aliveDomes == 0) {
                running = false
                runtime.onGameOver(score, "All 3 city domes overwhelmed! Score: $score")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF070B19))
            .border(1.5.dp, CatArcadeCoral.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (!runtime.isPaused && running) {
                        blasts = blasts + Blast(offset.x / size.width, offset.y / size.height, 0.02f)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val domeXs = listOf(0.2f, 0.5f, 0.8f)
            domes.forEachIndexed { idx, ok ->
                drawCircle(
                    color = if (ok) CatPuzzleCyan else Color(0xFF334155),
                    radius = 36f,
                    center = Offset(domeXs[idx] * size.width, size.height * 0.92f)
                )
            }
            meteors.forEach { m ->
                val p = Offset(m.x * size.width, m.y * size.height)
                drawLine(CatArcadeCoral, p - Offset(m.vx * 600f, m.vy * 600f), p, 6f, StrokeCap.Round)
                drawCircle(WarningAmber, 10f, p)
            }
            blasts.forEach { b ->
                drawCircle(CatBrainMint.copy(alpha = 0.4f), b.r * size.width, Offset(b.x * size.width, b.y * size.height))
                drawCircle(CatBrainMint, b.r * size.width, Offset(b.x * size.width, b.y * size.height), style = Stroke(4f))
            }
        }
    }
}

// =========================================================================
// 38. TUNNEL DODGER (High-Speed Neon Gate Runner)
// =========================================================================
private data class GateBar(val y: Float, val gapCenter: Float, val passed: Boolean = false)

@Composable
fun TunnelDodgeGame(runtime: GameRuntime) {
    var shipX by remember { mutableFloatStateOf(0.5f) }
    var gates by remember { mutableStateOf(listOf(GateBar(0.1f, 0.5f))) }
    var score by remember { mutableIntStateOf(0) }
    var alive by remember { mutableStateOf(true) }
    val gapHalf = 0.16f - runtime.difficulty * 0.02f

    LaunchedEffect(runtime.isPaused, alive) {
        while (alive) {
            delay(18L)
            if (runtime.isPaused) continue
            val speed = 0.014f + runtime.difficulty * 0.003f + (score / 2500f).coerceAtMost(0.01f)
            var next = gates.map { it.copy(y = it.y + speed) }.filter { it.y < 1.05f }
            if (next.isEmpty() || next.last().y > 0.34f) {
                next = next + GateBar(-0.05f, Random.nextFloat() * 0.6f + 0.2f)
            }
            next = next.map { g ->
                if (!g.passed && g.y > 0.84f) {
                    score += 20
                    runtime.onScoreChange(score)
                    g.copy(passed = true)
                } else g
            }
            gates = next
            runtime.onStatusText("Drag craft through rushing neon corridor gates!")
            val hit = next.any { g ->
                abs(g.y - 0.82f) < 0.035f && abs(shipX - g.gapCenter) > gapHalf
            }
            if (hit) {
                alive = false
                runtime.onGameOver(score, "Clipped a neon barrier wall!")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0A0D1D))
            .border(1.5.dp, CatArcadeCoral.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    shipX = (change.position.x / size.width.toFloat()).coerceIn(0.06f, 0.94f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            gates.forEach { g ->
                val gy = g.y * size.height
                val leftEnd = (g.gapCenter - gapHalf).coerceAtLeast(0f) * size.width
                val rightStart = (g.gapCenter + gapHalf).coerceAtMost(1f) * size.width
                drawRoundRect(CatArcadeCoral, Offset(0f, gy - 12f), Size(leftEnd, 24f), CornerRadius(8f, 8f))
                drawRoundRect(CatArcadeCoral, Offset(rightStart, gy - 12f), Size(size.width - rightStart, 24f), CornerRadius(8f, 8f))
            }
            val cx = shipX * size.width; val cy = size.height * 0.82f
            drawCircle(CatPuzzleCyan, 18f, Offset(cx, cy))
        }
    }
}

// =========================================================================
// 39. LASER DEFLECTOR (4-Directional Mirror Shield)
// =========================================================================
private data class IncomingLaser(val dir: Int, val dist: Float) // 0=N, 1=E, 2=S, 3=W

@Composable
fun LaserDeflectorGame(runtime: GameRuntime) {
    var shieldDir by remember { mutableIntStateOf(0) }
    var lasers by remember { mutableStateOf<List<IncomingLaser>>(emptyList()) }
    var score by remember { mutableIntStateOf(0) }
    var hp by remember { mutableIntStateOf(3) }
    var alive by remember { mutableStateOf(true) }

    LaunchedEffect(runtime.isPaused, alive) {
        var tick = 0
        while (alive) {
            delay(22L)
            if (runtime.isPaused) continue
            tick++
            val spawnEvery = (42 - runtime.difficulty * 8).coerceAtLeast(18)
            if (tick % spawnEvery == 0) {
                lasers = lasers + IncomingLaser(Random.nextInt(4), 1.0f)
            }
            val speed = 0.016f + runtime.difficulty * 0.004f
            val kept = mutableListOf<IncomingLaser>()
            for (l in lasers) {
                val nd = l.dist - speed
                if (nd <= 0.16f) {
                    if (l.dir == shieldDir) {
                        score += 20
                        runtime.onScoreChange(score)
                    } else {
                        hp--
                    }
                } else {
                    kept.add(l.copy(dist = nd))
                }
            }
            lasers = kept
            runtime.onStatusText("Core HP: $hp/3 • Point shield toward incoming lasers!")
            if (hp <= 0) {
                alive = false
                runtime.onGameOver(score, "Deflected ${score / 20} laser pulses!")
            }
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
                .widthIn(max = 320.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0A0F20))
                .border(1.5.dp, CatArcadeCoral.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f; val cy = size.height / 2f
                val maxR = size.minDimension * 0.46f
                drawCircle(CatPuzzleCyan.copy(alpha = 0.25f), 40f, Offset(cx, cy))
                drawCircle(CatPuzzleCyan, 20f, Offset(cx, cy))

                // Shield Arc
                val startAng = when (shieldDir) {
                    0 -> 225f; 1 -> 315f; 2 -> 45f; else -> 135f
                }
                drawArc(
                    color = CatBrainMint,
                    startAngle = startAng,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(cx - 56f, cy - 56f),
                    size = Size(112f, 112f),
                    style = Stroke(12f, cap = StrokeCap.Round)
                )

                // Lasers
                lasers.forEach { l ->
                    val r = l.dist * maxR
                    val pos = when (l.dir) {
                        0 -> Offset(cx, cy - r)
                        1 -> Offset(cx + r, cy)
                        2 -> Offset(cx, cy + r)
                        else -> Offset(cx - r, cy)
                    }
                    drawCircle(CatArcadeCoral, 13f, pos)
                }
            }
        }
        ArcadeDPad(
            onUp = { shieldDir = 0 },
            onRight = { shieldDir = 1 },
            onDown = { shieldDir = 2 },
            onLeft = { shieldDir = 3 },
            accent = CatBrainMint
        )
    }
}

// =========================================================================
// 40. COIN CATCHER
// =========================================================================
private data class FallingLoot(val x: Float, val y: Float, val speed: Float, val kind: Int) // 0=coin, 1=gem, 2=anvil

@Composable
fun CoinCatcherGame(runtime: GameRuntime) {
    var basketX by remember { mutableFloatStateOf(0.5f) }
    var loot by remember { mutableStateOf<List<FallingLoot>>(emptyList()) }
    var score by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }
    var alive by remember { mutableStateOf(true) }

    LaunchedEffect(runtime.isPaused, alive) {
        var tick = 0
        while (alive) {
            delay(20L)
            if (runtime.isPaused) continue
            tick++
            val spawnEvery = (24 - runtime.difficulty * 4).coerceAtLeast(10)
            if (tick % spawnEvery == 0) {
                val roll = Random.nextFloat()
                loot = loot + FallingLoot(
                    x = Random.nextFloat() * 0.84f + 0.08f,
                    y = -0.04f,
                    speed = 0.012f + runtime.difficulty * 0.003f + Random.nextFloat() * 0.005f,
                    kind = when {
                        roll < 0.25f -> 2
                        roll < 0.45f -> 1
                        else -> 0
                    }
                )
            }
            val kept = mutableListOf<FallingLoot>()
            for (item in loot) {
                val ny = item.y + item.speed
                if (ny in 0.82f..0.92f && abs(item.x - basketX) < 0.13f) {
                    when (item.kind) {
                        0 -> { score += 15; runtime.onScoreChange(score) }
                        1 -> { score += 40; runtime.onScoreChange(score) }
                        2 -> lives--
                    }
                } else if (ny < 1.05f) {
                    kept.add(item.copy(y = ny))
                }
            }
            loot = kept
            runtime.onStatusText("Lives: $lives • Drag tray to catch Gold & Gems, dodge Red Anvils!")
            if (lives <= 0) {
                alive = false
                runtime.onGameOver(score, "Caught $score points of arcade treasure!")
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
                detectDragGestures { change, _ ->
                    basketX = (change.position.x / size.width.toFloat()).coerceIn(0.12f, 0.88f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            loot.forEach { it ->
                val c = Offset(it.x * size.width, it.y * size.height)
                when (it.kind) {
                    0 -> drawCircle(CatStrategyGold, 18f, c)
                    1 -> drawCircle(CatPuzzleCyan, 16f, c)
                    else -> drawRoundRect(DangerRed, c - Offset(20f, 16f), Size(40f, 32f), CornerRadius(6f, 6f))
                }
            }
            val bw = size.width * 0.24f
            drawRoundRect(
                color = CatBrainMint,
                topLeft = Offset(basketX * size.width - bw / 2f, size.height * 0.86f),
                size = Size(bw, 26f),
                cornerRadius = CornerRadius(12f, 12f)
            )
        }
    }
}
