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
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

// ============================================================================
// 102. BASKETBALL SHOOTOUT (Swipe-to-Shoot Arc Physics, Swishes & Combos)
// ============================================================================

@Composable
fun BasketballShootoutGame(runtime: GameRuntime) {
    val targetScore = 140 + (runtime.stage - 1) * 40 + (runtime.difficulty - 1) * 30
    val moveSpeed = when {
        runtime.stage >= 2 || runtime.difficulty >= 2 -> 0.22f + runtime.stage * 0.04f + runtime.difficulty * 0.04f
        else -> 0f
    }

    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableFloatStateOf(45f) }
    var hoopX by remember { mutableFloatStateOf(0.5f) }
    var hoopPhase by remember { mutableFloatStateOf(0f) }

    // Ball state in normalized 0..1 coordinates
    var ballX by remember { mutableFloatStateOf(0.5f) }
    var ballY by remember { mutableFloatStateOf(0.84f) }
    var ballVx by remember { mutableFloatStateOf(0f) }
    var ballVy by remember { mutableFloatStateOf(0f) }
    var inFlight by remember { mutableStateOf(false) }
    var hitRim by remember { mutableStateOf(false) }
    var scoredThisShot by remember { mutableStateOf(false) }
    var feedbackBanner by remember { mutableStateOf("Swipe up from the ball to shoot!") }
    var ended by remember { mutableStateOf(false) }

    // Drag gesture state
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }

    LaunchedEffect(Unit) {
        runtime.onStatusText("Target: $targetScore pts in 45s • Swipe upward to shoot!")
    }

    LaunchedEffect(runtime.isPaused, ended) {
        while (!runtime.isPaused && !ended) {
            delay(16L)
            val dt = 0.016f
            timeLeft = (timeLeft - dt).coerceAtLeast(0f)
            if (timeLeft <= 0f) {
                ended = true
                if (score >= targetScore) {
                    runtime.onVictory(score, "Court Champion! Scored $score pts (Target $targetScore).")
                } else {
                    runtime.onGameOver(score, "Buzzer! Scored $score / $targetScore pts.")
                }
                break
            }

            if (moveSpeed > 0f) {
                hoopPhase += dt * moveSpeed * 4.2f
                hoopX = (0.5f + sin(hoopPhase) * 0.24f).coerceIn(0.24f, 0.76f)
            }

            if (inFlight) {
                val prevY = ballY
                ballX += ballVx * dt
                ballY += ballVy * dt
                ballVy += 2.15f * dt // gravity

                val rimY = 0.28f
                val rimHalf = 0.088f
                val leftRimX = hoopX - rimHalf
                val rightRimX = hoopX + rimHalf

                // Rim lip bounces
                for (lipX in listOf(leftRimX, rightRimX)) {
                    val d = hypot(ballX - lipX, ballY - rimY)
                    if (d < 0.048f) {
                        hitRim = true
                        val nx = (ballX - lipX) / d.coerceAtLeast(0.001f)
                        val ny = (ballY - rimY) / d.coerceAtLeast(0.001f)
                        val speed = hypot(ballVx, ballVy).coerceAtLeast(0.3f) * 0.68f
                        ballVx = nx * speed
                        ballVy = ny * speed
                        ballX = lipX + nx * 0.052f
                        ballY = rimY + ny * 0.052f
                        ArcadeSoundEngine.playTap()
                    }
                }

                // Side wall bounces
                if (ballX < 0.06f) {
                    ballX = 0.06f; ballVx = abs(ballVx) * 0.72f
                } else if (ballX > 0.94f) {
                    ballX = 0.94f; ballVx = -abs(ballVx) * 0.72f
                }

                // Scoring detection: ball crosses rimY downward between rim lips
                if (!scoredThisShot && ballVy > 0f && prevY <= rimY && ballY >= rimY &&
                    ballX in (leftRimX + 0.015f)..(rightRimX - 0.015f)
                ) {
                    scoredThisShot = true
                    streak++
                    val swishBonus = if (!hitRim) 15 else 0
                    val streakBonus = ((streak - 1) * 10).coerceAtMost(40)
                    val pts = 25 + swishBonus + streakBonus
                    score += pts
                    runtime.onScoreChange(score)
                    ArcadeSoundEngine.playGoalCelebration()
                    feedbackBanner = if (!hitRim) "SWISH! +$pts (Streak x$streak)" else "BUCKET! +$pts (Streak x$streak)"
                    runtime.onStatusText(feedbackBanner)
                    if (score >= targetScore && timeLeft < 5f) {
                        timeLeft += 2f
                    }
                }

                // Reset ball when it drops below floor or flies off top-sides
                if (ballY > 1.06f || ballY < -0.35f) {
                    if (!scoredThisShot) {
                        streak = 0
                        feedbackBanner = "Missed! Aim for the center of the rim"
                        runtime.onStatusText("Target: $targetScore pts • Streak reset")
                    }
                    inFlight = false
                    hitRim = false
                    scoredThisShot = false
                    ballX = Random.nextFloat() * 0.56f + 0.22f
                    ballY = 0.84f
                    ballVx = 0f
                    ballVy = 0f
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top mini HUD
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFFF6D00).copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Color(0xFFFF6D00).copy(alpha = 0.5f))
            ) {
                Text(
                    text = "TIME ${timeLeft.toInt()}s",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFont),
                    fontWeight = FontWeight.Bold,
                    color = if (timeLeft <= 8f) Color(0xFFFF4D6D) else Color(0xFFFF9100),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Text(
                text = feedbackBanner,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF00E096),
                maxLines = 1
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = "GOAL $targetScore",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFont),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        // Interactive Basketball Court Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF141B34), Color(0xFF231834), Color(0xFF3A2218))
                    )
                )
                .pointerInput(inFlight, ended, runtime.isPaused) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            if (!inFlight && !ended && !runtime.isPaused) {
                                dragStart = offset
                                dragCurrent = offset
                            }
                        },
                        onDrag = { change, _ ->
                            if (dragStart != null) {
                                dragCurrent = change.position
                            }
                        },
                        onDragEnd = {
                            val s = dragStart
                            val e = dragCurrent
                            dragStart = null
                            dragCurrent = null
                            if (s != null && e != null && !inFlight && !ended) {
                                val dx = (e.x - s.x) / size.width.coerceAtLeast(1)
                                val dy = (e.y - s.y) / size.height.coerceAtLeast(1)
                                if (dy < -0.05f) {
                                    // Swipe upward launches ball along swipe vector
                                    ballVx = (dx * 2.55f).coerceIn(-1.25f, 1.25f)
                                    ballVy = (dy * 3.85f).coerceIn(-2.25f, -1.10f)
                                    inFlight = true
                                    hitRim = false
                                    scoredThisShot = false
                                    ArcadeSoundEngine.playPowerShot()
                                }
                            }
                        },
                        onDragCancel = {
                            dragStart = null
                            dragCurrent = null
                        }
                    )
                }
                .testTag("basketball_court_canvas")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Court hardwood floor stripe
                drawRect(
                    color = Color(0xFF5D341C),
                    topLeft = Offset(0f, h * 0.78f),
                    size = Size(w, h * 0.22f)
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.25f),
                    start = Offset(0f, h * 0.78f),
                    end = Offset(w, h * 0.78f),
                    strokeWidth = 3f
                )

                // Backboard
                val hx = hoopX * w
                val hy = 0.28f * h
                val boardW = w * 0.30f
                val boardH = h * 0.14f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.14f),
                    topLeft = Offset(hx - boardW / 2f, hy - boardH * 0.85f),
                    size = Size(boardW, boardH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = Color(0xFF38BDF8),
                    topLeft = Offset(hx - boardW / 2f, hy - boardH * 0.85f),
                    size = Size(boardW, boardH),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(width = 4f)
                )
                // Inner shooter square
                drawRect(
                    color = Color(0xFFFF6D00),
                    topLeft = Offset(hx - boardW * 0.22f, hy - boardH * 0.42f),
                    size = Size(boardW * 0.44f, boardH * 0.42f),
                    style = Stroke(width = 3f)
                )

                // Net mesh lines
                val rimHalfPx = 0.088f * w
                val netBottomY = hy + h * 0.095f
                for (i in 0..4) {
                    val t = i / 4f
                    val topX = (hx - rimHalfPx) + rimHalfPx * 2f * t
                    val botX = (hx - rimHalfPx * 0.62f) + rimHalfPx * 1.24f * t
                    drawLine(
                        color = Color.White.copy(alpha = 0.75f),
                        start = Offset(topX, hy),
                        end = Offset(botX, netBottomY),
                        strokeWidth = 2.5f
                    )
                }

                // Aim preview dotted arc while dragging
                val ds = dragStart
                val dc = dragCurrent
                if (ds != null && dc != null && !inFlight) {
                    val dx = (dc.x - ds.x) / w
                    val dy = (dc.y - ds.y) / h
                    if (dy < -0.04f) {
                        val pvx = (dx * 2.55f).coerceIn(-1.25f, 1.25f)
                        val pvy = (dy * 3.85f).coerceIn(-2.25f, -1.10f)
                        for (step in 1..10) {
                            val t = step * 0.055f
                            val px = (ballX + pvx * t) * w
                            val py = (ballY + pvy * t + 0.5f * 2.15f * t * t) * h
                            drawCircle(
                                color = Color(0xFFFFD54F).copy(alpha = (1f - step * 0.08f).coerceAtLeast(0.15f)),
                                radius = 6f,
                                center = Offset(px, py)
                            )
                        }
                    }
                }

                // Basketball
                val bx = ballX * w
                val by = ballY * h
                val bRadius = w * 0.062f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFAB40), Color(0xFFE65100)),
                        center = Offset(bx - bRadius * 0.25f, by - bRadius * 0.25f),
                        radius = bRadius * 1.4f
                    ),
                    radius = bRadius,
                    center = Offset(bx, by)
                )
                drawCircle(
                    color = Color(0xFF3E2723),
                    radius = bRadius,
                    center = Offset(bx, by),
                    style = Stroke(width = 2.5f)
                )
                drawLine(
                    color = Color(0xFF3E2723),
                    start = Offset(bx - bRadius, by),
                    end = Offset(bx + bRadius, by),
                    strokeWidth = 2.2f
                )
                drawLine(
                    color = Color(0xFF3E2723),
                    start = Offset(bx, by - bRadius),
                    end = Offset(bx, by + bRadius),
                    strokeWidth = 2.2f
                )

                // Rim front bar drawn OVER ball for crisp depth
                drawLine(
                    color = Color(0xFFFF3D00),
                    start = Offset(hx - rimHalfPx, hy),
                    end = Offset(hx + rimHalfPx, hy),
                    strokeWidth = 8f
                )
                drawCircle(Color(0xFFFF6D00), 6f, Offset(hx - rimHalfPx, hy))
                drawCircle(Color(0xFFFF6D00), 6f, Offset(hx + rimHalfPx, hy))
            }
        }
    }
}

// ============================================================================
// 103. PENALTY KICK DUEL (1P vs AI & 2P Pass-and-Play Shootout)
// ============================================================================

@Composable
fun PenaltyDuelGame(runtime: GameRuntime) {
    val is2P = runtime.isTwoPlayer
    val zones = listOf("Top Left", "Top Center", "Top Right", "Low Left", "Low Right")
    val zoneCoords = listOf(
        Offset(0.24f, 0.28f),
        Offset(0.50f, 0.24f),
        Offset(0.76f, 0.28f),
        Offset(0.24f, 0.50f),
        Offset(0.76f, 0.50f)
    )

    var p1Goals by remember { mutableIntStateOf(0) }
    var p2Goals by remember { mutableIntStateOf(0) }
    var p1Kicks by remember { mutableIntStateOf(0) }
    var p2Kicks by remember { mutableIntStateOf(0) }
    var p1Kicking by remember { mutableStateOf(true) }

    // 2P pass-and-play phase: 0 = striker picks, 1 = handoff screen, 2 = keeper picks, 3 = reveal
    var phase by remember { mutableIntStateOf(0) }
    var secretShotZone by remember { mutableIntStateOf(-1) }
    var animBallZone by remember { mutableIntStateOf(-1) }
    var animKeeperZone by remember { mutableIntStateOf(-1) }
    var banner by remember { mutableStateOf(if (is2P) "P1 Striker: Pick your shot corner!" else "Your Kick! Pick a corner to shoot") }
    var score by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        ArcadeSoundEngine.playWhistleKickoff()
        runtime.onStatusText(if (is2P) "2P Penalty Shootout • Best of 5" else "Beat the AI Goalkeeper • Best of 5")
    }

    fun checkShootoutEnd() {
        val maxKicks = 5
        val remP1 = (maxKicks - p1Kicks).coerceAtLeast(0)
        val remP2 = (maxKicks - p2Kicks).coerceAtLeast(0)
        val settledIn5 = (p1Kicks <= maxKicks && p2Kicks <= maxKicks) &&
            (p1Goals > p2Goals + remP2 || p2Goals > p1Goals + remP1)
        val settledSuddenDeath = p1Kicks >= maxKicks && p1Kicks == p2Kicks && p1Goals != p2Goals

        if (settledIn5 || settledSuddenDeath) {
            finished = true
            val winnerLabel = when {
                p1Goals > p2Goals -> if (is2P) "Player 1 Wins $p1Goals–$p2Goals!" else "You Win the Shootout $p1Goals–$p2Goals!"
                else -> if (is2P) "Player 2 Wins $p2Goals–$p1Goals!" else "AI Wins the Shootout $p2Goals–$p1Goals"
            }
            if (p1Goals > p2Goals || is2P) {
                score += 120
                runtime.onScoreChange(score)
                runtime.onVictory(score, winnerLabel)
            } else {
                runtime.onGameOver(score, winnerLabel)
            }
        }
    }

    // Auto-advance after reveal animation
    LaunchedEffect(phase) {
        if (phase == 3 && !finished) {
            delay(1300L)
            checkShootoutEnd()
            if (!finished) {
                p1Kicking = !p1Kicking
                animBallZone = -1
                animKeeperZone = -1
                secretShotZone = -1
                phase = 0
                banner = when {
                    is2P && p1Kicking -> "P1 Striker: Secretly pick shot corner!"
                    is2P && !p1Kicking -> "P2 Striker: Secretly pick shot corner!"
                    p1Kicking -> "Your Kick! Pick where to shoot"
                    else -> "You're in Goal! Pick where to dive"
                }
            }
        }
    }

    fun resolveKick(shotIdx: Int, diveIdx: Int) {
        animBallZone = shotIdx
        animKeeperZone = diveIdx
        val saved = shotIdx == diveIdx
        if (p1Kicking) {
            p1Kicks++
            if (!saved) {
                p1Goals++
                score += 45
                runtime.onScoreChange(score)
                ArcadeSoundEngine.playGoalCelebration()
                banner = if (is2P) "GOAL FOR PLAYER 1!" else "GOAL!! Top bins finish!"
            } else {
                ArcadeSoundEngine.playCrowdOoh()
                banner = if (is2P) "SAVED BY PLAYER 2!" else "SAVED by the AI Keeper!"
            }
        } else {
            p2Kicks++
            if (!saved) {
                p2Goals++
                ArcadeSoundEngine.playGoalCelebration()
                banner = if (is2P) "GOAL FOR PLAYER 2!" else "AI SCORES! Unstoppable shot!"
            } else {
                score += 55
                runtime.onScoreChange(score)
                ArcadeSoundEngine.playCrowdOoh()
                banner = if (is2P) "SAVED BY PLAYER 1!" else "WHAT A SAVE!! You blocked it!"
            }
        }
        phase = 3
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Scoreboard
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, Color(0xFF00E096).copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(if (is2P) "PLAYER 1" else "YOU", style = MaterialTheme.typography.labelSmall, color = Color(0xFF00D4FF))
                    Text("$p1Goals ($p1Kicks/5)", style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFont), fontWeight = FontWeight.Bold)
                }
                Text("PENALTY DUEL", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFF00E096))
                Column(horizontalAlignment = Alignment.End) {
                    Text(if (is2P) "PLAYER 2" else "AI CLUB", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF4D6D))
                    Text("$p2Goals ($p2Kicks/5)", style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFont), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Stadium Goal Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0A1428), Color(0xFF143524), Color(0xFF1E5631))
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Goal frame
                val gL = w * 0.12f
                val gR = w * 0.88f
                val gT = h * 0.14f
                val gB = h * 0.62f
                drawRect(
                    color = Color.White.copy(alpha = 0.08f),
                    topLeft = Offset(gL, gT),
                    size = Size(gR - gL, gB - gT)
                )
                for (i in 1..7) {
                    val x = gL + (gR - gL) * (i / 8f)
                    drawLine(Color.White.copy(alpha = 0.18f), Offset(x, gT), Offset(x, gB), 1.5f)
                }
                for (j in 1..4) {
                    val y = gT + (gB - gT) * (j / 5f)
                    drawLine(Color.White.copy(alpha = 0.18f), Offset(gL, y), Offset(gR, y), 1.5f)
                }
                // Crossbar & posts
                drawLine(Color.White, Offset(gL, gB), Offset(gL, gT), 9f)
                drawLine(Color.White, Offset(gL, gT), Offset(gR, gT), 9f)
                drawLine(Color.White, Offset(gR, gT), Offset(gR, gB), 9f)

                // Penalty spot
                drawCircle(Color.White, 6f, Offset(w * 0.5f, h * 0.84f))

                // Keeper position
                val kPos = if (animKeeperZone in zoneCoords.indices) {
                    Offset(zoneCoords[animKeeperZone].x * w, zoneCoords[animKeeperZone].y * h + 14f)
                } else {
                    Offset(w * 0.5f, gB - 32f)
                }
                drawCircle(Color(0xFFFFD54F), 20f, kPos)
                drawCircle(Color(0xFF111827), 20f, kPos, style = Stroke(3f))

                // Ball position
                val bPos = if (animBallZone in zoneCoords.indices) {
                    Offset(zoneCoords[animBallZone].x * w, zoneCoords[animBallZone].y * h)
                } else {
                    Offset(w * 0.5f, h * 0.84f)
                }
                if (animBallZone in zoneCoords.indices) {
                    drawLine(
                        color = Color(0xFF00E096).copy(alpha = 0.65f),
                        start = Offset(w * 0.5f, h * 0.84f),
                        end = bPos,
                        strokeWidth = 4f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                    )
                }
                drawCircle(Color.White, 15f, bPos)
                drawCircle(Color.Black, 15f, bPos, style = Stroke(2.5f))
            }

            // Banner overlay
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(10.dp)
            ) {
                Text(
                    text = banner,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        // Controls
        if (phase == 1 && is2P) {
            Button(
                onClick = {
                    ArcadeSoundEngine.playTap()
                    phase = 2
                    banner = if (p1Kicking) "P2 Keeper: Pick your dive corner!" else "P1 Keeper: Pick your dive corner!"
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("penalty_handoff_button")
            ) {
                Text("Shot Locked! Pass Phone to Goalkeeper →", fontWeight = FontWeight.Bold)
            }
        } else {
            val enabled = (phase == 0 || phase == 2) && !finished
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(0, 1, 2).forEach { idx ->
                        FilledTonalButton(
                            onClick = {
                                ArcadeSoundEngine.playPowerShot()
                                if (is2P) {
                                    if (phase == 0) {
                                        secretShotZone = idx
                                        phase = 1
                                        banner = "Shot hidden! Hand phone to Keeper"
                                    } else if (phase == 2) {
                                        resolveKick(secretShotZone, idx)
                                    }
                                } else {
                                    val aiChoice = Random.nextInt(5)
                                    if (p1Kicking) resolveKick(idx, aiChoice) else resolveKick(aiChoice, idx)
                                }
                            },
                            enabled = enabled,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("penalty_zone_$idx")
                        ) {
                            Text(zones[idx], style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(3, 4).forEach { idx ->
                        FilledTonalButton(
                            onClick = {
                                ArcadeSoundEngine.playPowerShot()
                                if (is2P) {
                                    if (phase == 0) {
                                        secretShotZone = idx
                                        phase = 1
                                        banner = "Shot hidden! Hand phone to Keeper"
                                    } else if (phase == 2) {
                                        resolveKick(secretShotZone, idx)
                                    }
                                } else {
                                    val aiChoice = Random.nextInt(5)
                                    if (p1Kicking) resolveKick(idx, aiChoice) else resolveKick(aiChoice, idx)
                                }
                            },
                            enabled = enabled,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("penalty_zone_$idx")
                        ) {
                            Text(zones[idx], style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
