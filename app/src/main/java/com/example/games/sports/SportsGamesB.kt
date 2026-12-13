package com.example.games.sports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.GameRuntime
import com.example.ui.theme.MonoFont
import com.example.util.ArcadeSoundEngine
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// ============================================================================
// 104. 8-BALL POOL (Top-Down Billiards with Cue Aim, Elastic Physics & 1P/2P)
// ============================================================================

private data class PoolBall(
    val id: Int, // 0 = cue ball, 8 = eight ball, 1..6 = colored balls
    val color: Color,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var pocketed: Boolean = false
)

@Composable
fun Pool8BallGame(runtime: GameRuntime) {
    val is2P = runtime.isTwoPlayer

    fun createRack(): MutableList<PoolBall> = mutableListOf(
        PoolBall(0, Color.White, 0.50f, 0.78f),
        PoolBall(1, Color(0xFFFFD54F), 0.50f, 0.34f),
        PoolBall(2, Color(0xFF2979FF), 0.45f, 0.28f),
        PoolBall(3, Color(0xFFFF1744), 0.55f, 0.28f),
        PoolBall(8, Color(0xFF15171F), 0.50f, 0.22f),
        PoolBall(4, Color(0xFFAB47BC), 0.40f, 0.22f),
        PoolBall(5, Color(0xFFFF6D00), 0.60f, 0.22f),
        PoolBall(6, Color(0xFF00E676), 0.45f, 0.16f),
        PoolBall(7, Color(0xFF00B8D4), 0.55f, 0.16f)
    )

    val balls = remember { createRack() }
    var tick by remember { mutableIntStateOf(0) }
    var p1Turn by remember { mutableStateOf(true) }
    var p1Potted by remember { mutableIntStateOf(0) }
    var p2Potted by remember { mutableIntStateOf(0) }
    var shotsTaken by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var ballsMoving by remember { mutableStateOf(false) }
    var pottedThisShot by remember { mutableStateOf(false) }
    var ended by remember { mutableStateOf(false) }

    var dragAnchor by remember { mutableStateOf<Offset?>(null) }
    var dragPos by remember { mutableStateOf<Offset?>(null) }

    val pockets = remember {
        listOf(
            Offset(0.06f, 0.05f), Offset(0.94f, 0.05f),
            Offset(0.05f, 0.50f), Offset(0.95f, 0.50f),
            Offset(0.06f, 0.95f), Offset(0.94f, 0.95f)
        )
    }

    LaunchedEffect(Unit) {
        runtime.onStatusText(
            if (is2P) "P1's Break! Drag back to aim & release"
            else "Drag back anywhere to aim cue & sink all balls!"
        )
    }

    // Physics loop
    LaunchedEffect(runtime.isPaused, ended) {
        val radius = 0.032f
        while (!runtime.isPaused && !ended) {
            delay(16L)
            if (!ballsMoving) continue
            val dt = 0.016f
            var anyMoving = false

            // Integrate & rail bounces
            for (b in balls) {
                if (b.pocketed) continue
                b.x += b.vx * dt
                b.y += b.vy * dt
                b.vx *= 0.978f
                b.vy *= 0.978f
                if (hypot(b.vx, b.vy) < 0.018f) {
                    b.vx = 0f; b.vy = 0f
                } else {
                    anyMoving = true
                }

                // Rail rebounds
                if (b.x < 0.075f) {
                    b.x = 0.075f; b.vx = abs(b.vx) * 0.85f
                } else if (b.x > 0.925f) {
                    b.x = 0.925f; b.vx = -abs(b.vx) * 0.85f
                }
                if (b.y < 0.065f) {
                    b.y = 0.065f; b.vy = abs(b.vy) * 0.85f
                } else if (b.y > 0.935f) {
                    b.y = 0.935f; b.vy = -abs(b.vy) * 0.85f
                }
            }

            // Elastic ball-ball collisions
            for (i in balls.indices) {
                val a = balls[i]
                if (a.pocketed) continue
                for (j in i + 1 until balls.size) {
                    val b = balls[j]
                    if (b.pocketed) continue
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val dist = hypot(dx, dy)
                    val minDist = radius * 2f
                    if (dist > 0.0001f && dist < minDist) {
                        val nx = dx / dist
                        val ny = dy / dist
                        val overlap = (minDist - dist) * 0.52f
                        a.x -= nx * overlap; a.y -= ny * overlap
                        b.x += nx * overlap; b.y += ny * overlap
                        val rvx = b.vx - a.vx
                        val rvy = b.vy - a.vy
                        val velAlongNormal = rvx * nx + rvy * ny
                        if (velAlongNormal < 0f) {
                            val impulse = -velAlongNormal * 0.95f
                            a.vx -= impulse * nx; a.vy -= impulse * ny
                            b.vx += impulse * nx; b.vy += impulse * ny
                            ArcadeSoundEngine.playTap()
                        }
                    }
                }
            }

            // Pocket detection
            for (b in balls) {
                if (b.pocketed) continue
                val inPocket = pockets.any { p -> hypot(b.x - p.x, b.y - p.y) < 0.062f }
                if (inPocket) {
                    if (b.id == 0) {
                        // Scratch! Reset cue ball
                        b.x = 0.50f; b.y = 0.78f; b.vx = 0f; b.vy = 0f
                        pottedThisShot = false
                        ArcadeSoundEngine.playGameOver()
                        runtime.onStatusText("Cue ball scratch! Ball replaced.")
                    } else {
                        b.pocketed = true
                        b.vx = 0f; b.vy = 0f
                        pottedThisShot = true
                        ArcadeSoundEngine.playScore()
                        if (p1Turn) p1Potted++ else p2Potted++
                        score += if (b.id == 8) 90 else 45
                        runtime.onScoreChange(score)

                        val remainingColors = balls.count { it.id != 0 && it.id != 8 && !it.pocketed }
                        if (b.id == 8) {
                            ended = true
                            if (remainingColors == 0) {
                                score += 120
                                runtime.onScoreChange(score)
                                val winMsg = if (is2P) {
                                    if (p1Turn) "Player 1 sinks the 8-Ball to WIN!" else "Player 2 sinks the 8-Ball to WIN!"
                                } else {
                                    "Table Cleared! 8-Ball pocketed in $shotsTaken shots!"
                                }
                                runtime.onVictory(score, winMsg)
                            } else {
                                val foulMsg = if (is2P) {
                                    if (p1Turn) "P1 fouled the 8-Ball early! Player 2 Wins!" else "P2 fouled the 8-Ball early! Player 1 Wins!"
                                } else {
                                    "8-Ball pocketed too early! Clear color balls first."
                                }
                                if (is2P) runtime.onVictory(score, foulMsg) else runtime.onGameOver(score, foulMsg)
                            }
                            break
                        }
                    }
                }
            }

            if (!anyMoving && !ended) {
                ballsMoving = false
                if (is2P && !pottedThisShot) {
                    p1Turn = !p1Turn
                }
                pottedThisShot = false
                val rem = balls.count { it.id != 0 && !it.pocketed }
                runtime.onStatusText(
                    if (is2P) "${if (p1Turn) "Player 1" else "Player 2"}'s Turn • $rem balls left"
                    else "$rem balls left • Drag back to strike cue"
                )
            }
            tick++
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Turn & pocket count header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (p1Turn) Color(0xFF00D4FF).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, if (p1Turn) Color(0xFF00D4FF) else Color.Transparent)
            ) {
                Text(
                    text = if (is2P) "P1 POTTED: $p1Potted" else "POTTED: $p1Potted / 8",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFont),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Text(
                text = if (is2P) (if (p1Turn) "P1 TURN" else "P2 TURN") else "SHOTS: $shotsTaken",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFont),
                color = Color(0xFFFFD54F),
                fontWeight = FontWeight.Bold
            )
            if (is2P) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (!p1Turn) Color(0xFFFF4D6D).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, if (!p1Turn) Color(0xFFFF4D6D) else Color.Transparent)
                ) {
                    Text(
                        text = "P2 POTTED: $p2Potted",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFont),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Pool Table Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF4E2A14))
                .pointerInput(ballsMoving, ended, runtime.isPaused) {
                    detectDragGestures(
                        onDragStart = { off ->
                            if (!ballsMoving && !ended && !runtime.isPaused) {
                                dragAnchor = off
                                dragPos = off
                            }
                        },
                        onDrag = { change, _ ->
                            if (dragAnchor != null) dragPos = change.position
                        },
                        onDragEnd = {
                            val a = dragAnchor
                            val b = dragPos
                            dragAnchor = null
                            dragPos = null
                            if (a != null && b != null && !ballsMoving && !ended) {
                                val dx = (a.x - b.x) / size.width.coerceAtLeast(1)
                                val dy = (a.y - b.y) / size.height.coerceAtLeast(1)
                                val power = hypot(dx, dy)
                                if (power > 0.03f) {
                                    val cue = balls[0]
                                    val clamped = power.coerceAtMost(0.45f)
                                    val angle = atan2(dy, dx)
                                    cue.vx = cos(angle) * clamped * 4.4f
                                    cue.vy = sin(angle) * clamped * 4.4f
                                    shotsTaken++
                                    pottedThisShot = false
                                    ballsMoving = true
                                    ArcadeSoundEngine.playKickPass()
                                }
                            }
                        },
                        onDragCancel = {
                            dragAnchor = null; dragPos = null
                        }
                    )
                }
                .testTag("pool_table_canvas")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val _t = tick
                val w = size.width
                val h = size.height

                // Felt surface
                drawRoundRect(
                    brush = Brush.radialGradient(listOf(Color(0xFF147A4B), Color(0xFF0A4D2E))),
                    topLeft = Offset(w * 0.045f, h * 0.035f),
                    size = Size(w * 0.91f, h * 0.93f),
                    cornerRadius = CornerRadius(20f, 20f)
                )
                // Break line
                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(w * 0.06f, h * 0.78f),
                    end = Offset(w * 0.94f, h * 0.78f),
                    strokeWidth = 2f
                )

                // Pockets
                pockets.forEach { p ->
                    drawCircle(Color(0xFF090D12), w * 0.048f, Offset(p.x * w, p.y * h))
                    drawCircle(Color(0xFFD4AF37), w * 0.048f, Offset(p.x * w, p.y * h), style = Stroke(3f))
                }

                // Aim guide & cue stick
                val a = dragAnchor
                val b = dragPos
                val cue = balls[0]
                if (a != null && b != null && !ballsMoving) {
                    val dx = (a.x - b.x) / w
                    val dy = (a.y - b.y) / h
                    val pull = hypot(dx, dy).coerceAtMost(0.45f)
                    if (pull > 0.025f) {
                        val angle = atan2(dy, dx)
                        val cx = cue.x * w
                        val cy = cue.y * h
                        // Laser aim line forward
                        drawLine(
                            color = Color.White.copy(alpha = 0.75f),
                            start = Offset(cx, cy),
                            end = Offset(cx + cos(angle) * w * 0.55f, cy + sin(angle) * w * 0.55f),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                        )
                        // Cue stick pulled back behind ball
                        val backDist = w * (0.07f + pull * 0.35f)
                        val stickLen = w * 0.36f
                        drawLine(
                            color = Color(0xFFE0A96D),
                            start = Offset(cx - cos(angle) * backDist, cy - sin(angle) * backDist),
                            end = Offset(cx - cos(angle) * (backDist + stickLen), cy - sin(angle) * (backDist + stickLen)),
                            strokeWidth = 9f
                        )
                    }
                }

                // Draw balls
                val ballPx = w * 0.032f
                for (ball in balls) {
                    if (ball.pocketed) continue
                    val cx = ball.x * w
                    val cy = ball.y * h
                    drawCircle(Color.Black.copy(alpha = 0.3f), ballPx, Offset(cx + 3f, cy + 4f))
                    drawCircle(ball.color, ballPx, Offset(cx, cy))
                    if (ball.id == 8) {
                        drawCircle(Color.White, ballPx * 0.42f, Offset(cx, cy))
                    } else if (ball.id > 0) {
                        drawCircle(Color.White.copy(alpha = 0.35f), ballPx * 0.28f, Offset(cx - ballPx * 0.25f, cy - ballPx * 0.25f))
                    }
                    drawCircle(Color.Black.copy(alpha = 0.45f), ballPx, Offset(cx, cy), style = Stroke(1.8f))
                }
            }
        }
    }
}

// ============================================================================
// 105. NEON AIR HOCKEY (True Same-Screen 2-Player Multi-Touch & 1P vs AI)
// ============================================================================

@Composable
fun AirHockeyGame(runtime: GameRuntime) {
    val is2P = runtime.isTwoPlayer
    val winGoals = 7
    val aiSpeed = 0.52f + (runtime.difficulty - 1) * 0.16f + (runtime.stage - 1) * 0.05f

    var p1Goals by remember { mutableIntStateOf(0) }
    var p2Goals by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var ended by remember { mutableStateOf(false) }

    // Normalized 0..1 coordinates
    var p1X by remember { mutableFloatStateOf(0.50f) }
    var p1Y by remember { mutableFloatStateOf(0.84f) }
    var prevP1X by remember { mutableFloatStateOf(0.50f) }
    var prevP1Y by remember { mutableFloatStateOf(0.84f) }

    var p2X by remember { mutableFloatStateOf(0.50f) }
    var p2Y by remember { mutableFloatStateOf(0.16f) }
    var prevP2X by remember { mutableFloatStateOf(0.50f) }
    var prevP2Y by remember { mutableFloatStateOf(0.16f) }

    var puckX by remember { mutableFloatStateOf(0.50f) }
    var puckY by remember { mutableFloatStateOf(0.50f) }
    var puckVx by remember { mutableFloatStateOf(0.28f) }
    var puckVy by remember { mutableFloatStateOf(0.45f) }
    var goalFlash by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        runtime.onStatusText(
            if (is2P) "2P Same-Screen! Bottom = P1 • Top = P2 • First to $winGoals"
            else "Slide your striker to smash the puck • First to $winGoals wins!"
        )
    }

    LaunchedEffect(runtime.isPaused, ended) {
        val strikerR = 0.072f
        val puckR = 0.040f
        while (!runtime.isPaused && !ended) {
            delay(16L)
            val dt = 0.016f
            if (goalFlash > 0) goalFlash--

            // AI controls top striker when in 1P mode
            if (!is2P) {
                val targetX = if (puckY < 0.56f) puckX else 0.50f
                val targetY = if (puckY < 0.46f) (puckY - 0.04f).coerceIn(0.10f, 0.42f) else 0.14f
                val dx = targetX - p2X
                val dy = targetY - p2Y
                val dist = hypot(dx, dy)
                if (dist > 0.005f) {
                    val step = (aiSpeed * dt).coerceAtMost(dist)
                    p2X = (p2X + (dx / dist) * step).coerceIn(0.10f, 0.90f)
                    p2Y = (p2Y + (dy / dist) * step).coerceIn(0.08f, 0.44f)
                }
            }

            // Compute striker velocities for crisp smash impact
            val p1Vx = ((p1X - prevP1X) / dt).coerceIn(-2.2f, 2.2f)
            val p1Vy = ((p1Y - prevP1Y) / dt).coerceIn(-2.2f, 2.2f)
            val p2Vx = ((p2X - prevP2X) / dt).coerceIn(-2.2f, 2.2f)
            val p2Vy = ((p2Y - prevP2Y) / dt).coerceIn(-2.2f, 2.2f)
            prevP1X = p1X; prevP1Y = p1Y
            prevP2X = p2X; prevP2Y = p2Y

            // Puck motion + mild ice drag
            puckX += puckVx * dt
            puckY += puckVy * dt
            puckVx *= 0.996f
            puckVy *= 0.996f

            // Side wall ricochets
            if (puckX < puckR + 0.02f) {
                puckX = puckR + 0.02f; puckVx = abs(puckVx) * 0.94f; ArcadeSoundEngine.playTap()
            } else if (puckX > 0.98f - puckR) {
                puckX = 0.98f - puckR; puckVx = -abs(puckVx) * 0.94f; ArcadeSoundEngine.playTap()
            }

            // Goal mouth check (center 36% of top & bottom rails)
            val inGoalMouth = puckX in 0.32f..0.68f
            if (puckY < puckR + 0.02f) {
                if (inGoalMouth) {
                    p1Goals++
                    score += 65
                    runtime.onScoreChange(score)
                    ArcadeSoundEngine.playGoalCelebration()
                    goalFlash = 18
                    if (p1Goals >= winGoals) {
                        ended = true
                        runtime.onVictory(score, if (is2P) "Player 1 Wins $p1Goals–$p2Goals!" else "Air Hockey Champion $p1Goals–$p2Goals!")
                    } else {
                        puckX = 0.50f; puckY = 0.42f; puckVx = 0.18f; puckVy = 0.34f
                    }
                } else {
                    puckY = puckR + 0.02f; puckVy = abs(puckVy) * 0.94f; ArcadeSoundEngine.playTap()
                }
            } else if (puckY > 0.98f - puckR) {
                if (inGoalMouth) {
                    p2Goals++
                    ArcadeSoundEngine.playGoalCelebration()
                    goalFlash = 18
                    if (p2Goals >= winGoals) {
                        ended = true
                        if (is2P) {
                            runtime.onVictory(score, "Player 2 Wins $p2Goals–$p1Goals!")
                        } else {
                            runtime.onGameOver(score, "AI Wins $p2Goals–$p1Goals. Try a faster flick!")
                        }
                    } else {
                        puckX = 0.50f; puckY = 0.58f; puckVx = -0.18f; puckVy = -0.34f
                    }
                } else {
                    puckY = 0.98f - puckR; puckVy = -abs(puckVy) * 0.94f; ArcadeSoundEngine.playTap()
                }
            }

            // Collisions with both strikers
            val strikers = listOf(
                Triple(p1X, p1Y, Pair(p1Vx, p1Vy)),
                Triple(p2X, p2Y, Pair(p2Vx, p2Vy))
            )
            for ((sx, sy, sVel) in strikers) {
                val dx = puckX - sx
                val dy = puckY - sy
                val dist = hypot(dx, dy)
                val minDist = strikerR + puckR
                if (dist > 0.0001f && dist < minDist) {
                    val nx = dx / dist
                    val ny = dy / dist
                    puckX = sx + nx * (minDist + 0.004f)
                    puckY = sy + ny * (minDist + 0.004f)
                    val baseSpeed = hypot(puckVx, puckVy).coerceAtLeast(0.65f)
                    puckVx = (nx * baseSpeed + sVel.first * 0.55f).coerceIn(-1.9f, 1.9f)
                    puckVy = (ny * baseSpeed + sVel.second * 0.55f).coerceIn(-2.1f, 2.1f)
                    ArcadeSoundEngine.playKickPass()
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Score header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${if (is2P) "P2 (TOP)" else "AI"}: $p2Goals",
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFont),
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFF4D6D)
            )
            Text(
                text = "FIRST TO $winGoals",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${if (is2P) "P1 (BOT)" else "YOU"}: $p1Goals",
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFont),
                fontWeight = FontWeight.Bold,
                color = Color(0xFF00D4FF)
            )
        }

        // Neon Air Hockey Rink with simultaneous multi-touch support for 2P
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(if (goalFlash > 0) Color(0xFF1E3A5F) else Color(0xFF0B1224))
                .pointerInput(is2P, ended, runtime.isPaused) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (ended || runtime.isPaused) continue
                            for (change in event.changes) {
                                if (!change.pressed) continue
                                val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.09f, 0.91f)
                                val ny = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0.06f, 0.94f)
                                if (ny >= 0.50f) {
                                    p1X = nx
                                    p1Y = ny.coerceIn(0.55f, 0.92f)
                                    change.consume()
                                } else if (is2P) {
                                    p2X = nx
                                    p2Y = ny.coerceIn(0.08f, 0.45f)
                                    change.consume()
                                }
                            }
                        }
                    }
                }
                .testTag("air_hockey_rink_canvas")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Outer neon rink border
                drawRoundRect(
                    color = Color(0xFF38BDF8).copy(alpha = 0.55f),
                    topLeft = Offset(8f, 8f),
                    size = Size(w - 16f, h - 16f),
                    cornerRadius = CornerRadius(32f, 32f),
                    style = Stroke(width = 6f)
                )

                // Center ice line & circle
                drawLine(Color(0xFFFF4D6D).copy(alpha = 0.45f), Offset(10f, h * 0.5f), Offset(w - 10f, h * 0.5f), 4f)
                drawCircle(Color(0xFF38BDF8).copy(alpha = 0.4f), w * 0.16f, Offset(w * 0.5f, h * 0.5f), style = Stroke(4f))

                // Goal slots (top & bottom)
                drawLine(Color(0xFFFF4D6D), Offset(w * 0.32f, 10f), Offset(w * 0.68f, 10f), 12f)
                drawLine(Color(0xFF00D4FF), Offset(w * 0.32f, h - 10f), Offset(w * 0.68f, h - 10f), 12f)

                // Top Striker (P2 / AI)
                val sRadius = w * 0.072f
                drawCircle(Color(0xFFFF4D6D).copy(alpha = 0.25f), sRadius * 1.25f, Offset(p2X * w, p2Y * h))
                drawCircle(Color(0xFFFF4D6D), sRadius, Offset(p2X * w, p2Y * h))
                drawCircle(Color.White, sRadius * 0.42f, Offset(p2X * w, p2Y * h), style = Stroke(4f))

                // Bottom Striker (P1 / You)
                drawCircle(Color(0xFF00D4FF).copy(alpha = 0.25f), sRadius * 1.25f, Offset(p1X * w, p1Y * h))
                drawCircle(Color(0xFF00D4FF), sRadius, Offset(p1X * w, p1Y * h))
                drawCircle(Color.White, sRadius * 0.42f, Offset(p1X * w, p1Y * h), style = Stroke(4f))

                // Glowing Puck
                val puckPx = w * 0.040f
                drawCircle(Color(0xFF00E096).copy(alpha = 0.3f), puckPx * 1.45f, Offset(puckX * w, puckY * h))
                drawCircle(Color(0xFF00E096), puckPx, Offset(puckX * w, puckY * h))
                drawCircle(Color.White, puckPx * 0.48f, Offset(puckX * w, puckY * h))
            }
        }
    }
}
