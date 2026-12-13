package com.example.games.arcade

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.*
import com.example.util.ArcadeSoundEngine
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

/**
 * Interactive Direct Free Kick Overlay (22 yards out, 3-man wall, curl/bend selector, animated flight!).
 */
@Composable
fun DirectFreeKickOverlay(
    takerName: String,
    takerShooting: Int,
    homeColor: Color,
    awayColor: Color,
    onCommentary: (String) -> Unit,
    onFreeKickComplete: (scored: Boolean) -> Unit
) {
    // Target: 0 = Top-Left, 1 = Top-Right, 2 = Low-Left, 3 = Low-Right
    var selectedTarget by remember { mutableIntStateOf(0) }
    // Curl: -1 = Left Bend, 0 = Driven Power, 1 = Right Bend
    var curlDirection by remember { mutableIntStateOf(-1) }
    var animating by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var keeperDiveSide by remember { mutableIntStateOf(0) } // -1 left, 1 right
    var shotResult by remember { mutableStateOf<Boolean?>(null) }
    var resultBanner by remember { mutableStateOf("Pick your corner & curl over the wall!") }

    LaunchedEffect(Unit) {
        onCommentary("Direct free kick from 22 yards! $takerName steps up over the ball!")
    }

    LaunchedEffect(animating) {
        if (!animating) return@LaunchedEffect
        ArcadeSoundEngine.playPowerShot()
        val targetLeft = selectedTarget == 0 || selectedTarget == 2
        val targetTop = selectedTarget == 0 || selectedTarget == 1
        // 3-man wall stands slightly on the right-center, so bending around it boosts odds!
        val goodCurlBonus = when {
            targetLeft && curlDirection == -1 -> 0.14f
            !targetLeft && curlDirection == 1 -> 0.14f
            curlDirection == 0 && !targetTop -> 0.08f
            else -> 0f
        }
        val skillBase = 0.44f + ((takerShooting - 65).coerceIn(0, 34) / 100f) * 0.65f
        val scoreProb = (skillBase + goodCurlBonus).coerceIn(0.45f, 0.88f)
        val scored = Random.nextFloat() < scoreProb
        keeperDiveSide = if (scored) {
            if (targetLeft) 1 else -1
        } else {
            if (targetLeft) -1 else 1
        }

        progress = 0f
        for (i in 1..28) {
            progress = i / 28f
            delay(22L)
        }
        shotResult = scored
        if (scored) {
            resultBanner = "TOP BINS SCREAMER! $takerName curls it in!"
            ArcadeSoundEngine.playGoalCelebration()
            onCommentary("OH WHAT A FREE KICK! $takerName bends it straight into the corner!")
        } else {
            resultBanner = "FINGERTIP SAVE! The keeper denies $takerName!"
            ArcadeSoundEngine.playCrowdOoh()
            onCommentary("Brilliant acrobatic save to tip the free kick away!")
        }
        delay(1050L)
        onFreeKickComplete(scored)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE8060B18)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0E162B),
            border = BorderStroke(2.dp, CatStrategyGold),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .widthIn(max = 500.dp)
                .testTag("soccer_free_kick_overlay")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.SportsSoccer, contentDescription = null, tint = CatStrategyGold, modifier = Modifier.size(20.dp))
                        Text("DIRECT FREE KICK", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = CatStrategyGold)
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = homeColor.copy(alpha = 0.2f)) {
                        Text(
                            text = "$takerName • SHO $takerShooting",
                            fontFamily = MonoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = homeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Visual Goal + 3-Man Wall + Animated Curving Shot Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF0A1426), Color(0xFF145B2E))))
                        .border(1.5.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        // Goal frame & net
                        val gLeft = w * 0.14f
                        val gRight = w * 0.86f
                        val gTop = h * 0.12f
                        val gBot = h * 0.54f
                        drawRect(Color.White.copy(alpha = 0.10f), Offset(gLeft, gTop), Size(gRight - gLeft, gBot - gTop))
                        drawRect(Color.White, Offset(gLeft, gTop), Size(gRight - gLeft, gBot - gTop), style = Stroke(4.5f))
                        for (i in 1..7) {
                            val nx = gLeft + (gRight - gLeft) * i / 8f
                            drawLine(Color.White.copy(alpha = 0.22f), Offset(nx, gTop), Offset(nx, gBot), 1.5f)
                        }

                        // Target crosshair markers
                        val targets = listOf(
                            Offset(gLeft + (gRight - gLeft) * 0.14f, gTop + (gBot - gTop) * 0.24f),
                            Offset(gRight - (gRight - gLeft) * 0.14f, gTop + (gBot - gTop) * 0.24f),
                            Offset(gLeft + (gRight - gLeft) * 0.16f, gBot - (gBot - gTop) * 0.22f),
                            Offset(gRight - (gRight - gLeft) * 0.16f, gBot - (gBot - gTop) * 0.22f)
                        )
                        val activeTarget = targets[selectedTarget]
                        if (!animating) {
                            drawCircle(CatStrategyGold.copy(alpha = 0.35f), 18f, activeTarget)
                            drawCircle(CatStrategyGold, 11f, activeTarget, style = Stroke(3f))
                        }

                        // Goalkeeper
                        val gkX = w * 0.50f + keeperDiveSide * progress * (w * 0.26f)
                        val gkY = gBot - 14f - (if (selectedTarget < 2) progress * 16f else 0f)
                        drawCircle(Color(0xFFFACC15), 13f, Offset(gkX, gkY))
                        drawCircle(Color.Black, 13f, Offset(gkX, gkY), style = Stroke(2.5f))

                        // 3-Man Defensive Wall
                        for (i in -1..1) {
                            val wx = w * 0.55f + i * 24f
                            val wy = h * 0.66f - (if (animating && progress in 0.22f..0.55f) 9f else 0f)
                            drawCircle(awayColor, 11f, Offset(wx, wy))
                            drawCircle(Color.White, 11f, Offset(wx, wy), style = Stroke(2f))
                        }

                        // Ball with realistic lateral bend (curl) + loft arc
                        val start = Offset(w * 0.50f, h * 0.90f)
                        val t = progress
                        val bendOffset = curlDirection * sin(t * Math.PI).toFloat() * (w * 0.16f)
                        val loftOffset = sin(t * Math.PI).toFloat() * 32f
                        val bx = start.x + (activeTarget.x - start.x) * t + bendOffset
                        val by = start.y + (activeTarget.y - start.y) * t - loftOffset
                        val br = (11f - t * 3.5f).coerceAtLeast(6.5f)
                        drawCircle(Color.Black.copy(alpha = 0.35f), br, Offset(bx + 2f, by + 6f))
                        drawCircle(Color.White, br, Offset(bx, by))
                        drawCircle(Color(0xFF111827), br * 0.42f, Offset(bx, by))
                    }
                }

                Text(
                    text = resultBanner,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = when (shotResult) {
                        true -> SuccessGreen
                        false -> CatArcadeCoral
                        null -> Color.White.copy(alpha = 0.9f)
                    }
                )

                // Corner Target Selector
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val labels = listOf("TOP L", "TOP R", "LOW L", "LOW R")
                    labels.forEachIndexed { idx, label ->
                        val active = selectedTarget == idx
                        Surface(
                            onClick = { if (!animating) { ArcadeSoundEngine.playTap(); selectedTarget = idx } },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) CatStrategyGold else Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, if (active) CatStrategyGold else Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier.weight(1f).height(38.dp).testTag("fk_target_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(label, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = if (active) Color.Black else Color.White)
                            }
                        }
                    }
                }

                // Curl / Bend Selector
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val curls = listOf(-1 to "↶ LEFT CURL", 0 to "↑ DRIVEN", 1 to "RIGHT CURL ↷")
                    curls.forEach { (dir, label) ->
                        val active = curlDirection == dir
                        Surface(
                            onClick = { if (!animating) { ArcadeSoundEngine.playTap(); curlDirection = dir } },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) CatPuzzleCyan else Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, if (active) CatPuzzleCyan else Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier.weight(1f).height(38.dp).testTag("fk_curl_${dir + 1}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(label, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = if (active) Color.Black else Color.White)
                            }
                        }
                    }
                }

                Button(
                    onClick = { if (!animating) animating = true },
                    enabled = !animating,
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.Black),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("fk_strike_button")
                ) {
                    Icon(Icons.Rounded.SportsSoccer, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (animating) "STRIKING..." else "STRIKE FREE KICK", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

/**
 * In-Match Tactical Substitution Modal: swap fatigued on-pitch players with fresh 100% energy bench stars.
 */
@Composable
fun SoccerSubstitutionDialog(
    match: SoccerMatchState,
    bench: List<SquadMember>,
    usedBenchIds: Set<String>,
    onSubstitute: (outSlotIndex: Int, incoming: SquadMember) -> Unit,
    onDismiss: () -> Unit
) {
    val onPitchHome = remember(match.subsUsed, match.elapsedSec) {
        match.players.filter { it.isHome }
    }
    var selectedOutId by remember {
        mutableStateOf(onPitchHome.filter { it.position != SoccerPosition.GK }.minByOrNull { it.energy }?.id ?: 9)
    }
    var selectedInId by remember(usedBenchIds) {
        mutableStateOf(bench.firstOrNull { it.playerId !in usedBenchIds }?.playerId)
    }
    val subsRemaining = (5 - match.subsUsed).coerceAtLeast(0)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0E162B),
            border = BorderStroke(1.5.dp, CatPuzzleCyan.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .widthIn(max = 540.dp)
                .heightIn(max = 580.dp)
                .testTag("soccer_sub_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("TACTICAL SUBSTITUTIONS", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = CatPuzzleCyan)
                        Text("$subsRemaining of 5 subs remaining • Fresh subs enter at 100% energy", fontSize = 10.sp, color = Color.White.copy(alpha = 0.75f))
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Left column: On-Pitch XI with Energy Bars
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("1. TAKE OFF (PITCH)", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = CatArcadeCoral)
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            items(onPitchHome, key = { it.id }) { p ->
                                val active = selectedOutId == p.id
                                val energyPct = (p.energy * 100).toInt().coerceIn(0, 100)
                                val energyColor = when {
                                    energyPct >= 70 -> SuccessGreen
                                    energyPct >= 45 -> CatStrategyGold
                                    else -> CatArcadeCoral
                                }
                                Surface(
                                    onClick = { ArcadeSoundEngine.playTap(); selectedOutId = p.id },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) CatArcadeCoral.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                                    border = BorderStroke(1.dp, if (active) CatArcadeCoral else Color.White.copy(alpha = 0.14f)),
                                    modifier = Modifier.fillMaxWidth().testTag("sub_out_${p.id}")
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("#${p.number} ${p.name}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Text("${p.ovr}", fontFamily = MonoFont, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = DreamSoccerCareer.tierColor(p.ovr))
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(99.dp)).background(Color.White.copy(alpha = 0.15f))) {
                                                Box(Modifier.fillMaxHeight().fillMaxWidth(p.energy.coerceIn(0f, 1f)).background(energyColor))
                                            }
                                            Text("$energyPct%", fontFamily = MonoFont, fontSize = 9.sp, color = energyColor, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Right column: Fresh 5-Player Bench
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("2. BRING ON (BENCH)", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = SuccessGreen)
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            items(bench, key = { it.playerId }) { sub ->
                                val alreadyUsed = sub.playerId in usedBenchIds
                                val active = selectedInId == sub.playerId && !alreadyUsed
                                Surface(
                                    onClick = { if (!alreadyUsed) { ArcadeSoundEngine.playTap(); selectedInId = sub.playerId } },
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        alreadyUsed -> Color.White.copy(alpha = 0.02f)
                                        active -> SuccessGreen.copy(alpha = 0.22f)
                                        else -> Color.White.copy(alpha = 0.06f)
                                    },
                                    border = BorderStroke(1.dp, if (active) SuccessGreen else Color.White.copy(alpha = 0.14f)),
                                    modifier = Modifier.fillMaxWidth().testTag("sub_in_${sub.playerId}")
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("#${sub.number} ${sub.name}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (alreadyUsed) Color.White.copy(alpha = 0.35f) else Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Text("${sub.ovr}", fontFamily = MonoFont, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = if (alreadyUsed) Color.Gray else DreamSoccerCareer.tierColor(sub.ovr))
                                        }
                                        Text(
                                            text = if (alreadyUsed) "ALREADY ON PITCH" else "${sub.position.label} • 100% FRESH",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (alreadyUsed) Color.Gray else SuccessGreen
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val incoming = bench.firstOrNull { it.playerId == selectedInId && it.playerId !in usedBenchIds }
                Button(
                    onClick = {
                        if (incoming != null && subsRemaining > 0) {
                            onSubstitute(selectedOutId, incoming)
                            onDismiss()
                        }
                    },
                    enabled = incoming != null && subsRemaining > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.Black),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("soccer_confirm_sub")
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (subsRemaining <= 0) "NO SUBS LEFT" else "MAKE SUBSTITUTION",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
