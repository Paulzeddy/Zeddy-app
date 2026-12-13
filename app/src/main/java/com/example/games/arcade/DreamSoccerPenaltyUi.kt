package com.example.games.arcade

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.util.ArcadeSoundEngine
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Interactive 5-Kick + Sudden Death Penalty Shootout overlay for tied Knockout Cup matches!
 */
@Composable
fun CupPenaltyShootoutOverlay(
    homeClubName: String,
    awayClubName: String,
    homeShort: String,
    awayShort: String,
    homeColor: Color,
    awayColor: Color,
    onCommentary: (String) -> Unit,
    onShootoutComplete: (homeWon: Boolean, homePenGoals: Int, awayPenGoals: Int) -> Unit
) {
    var homeKicks by remember { mutableStateOf<List<Boolean>>(emptyList()) }
    var awayKicks by remember { mutableStateOf<List<Boolean>>(emptyList()) }
    var isHomeTurn by remember { mutableStateOf(true) }
    var ballTargetZone by remember { mutableIntStateOf(1) } // 0=Left, 1=Center, 2=Right
    var keeperDiveZone by remember { mutableIntStateOf(1) }
    var animatingKick by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf("PENALTY SHOOTOUT! Pick a corner to shoot!") }
    var finished by remember { mutableStateOf(false) }

    val homeScore = homeKicks.count { it }
    val awayScore = awayKicks.count { it }

    LaunchedEffect(Unit) {
        ArcadeSoundEngine.playWhistleKickoff()
        onCommentary("Penalty shootout! Everything comes down to nerves of steel from 12 yards!")
    }

    fun checkWinner(hList: List<Boolean>, aList: List<Boolean>): Boolean? {
        val h = hList.count { it }
        val a = aList.count { it }
        val hRem = (5 - hList.size).coerceAtLeast(0)
        val aRem = (5 - aList.size).coerceAtLeast(0)
        if (hList.size <= 5 && aList.size <= 5) {
            if (h > a + aRem) return true
            if (a > h + hRem) return false
            if (hList.size == 5 && aList.size == 5 && h != a) return h > a
        } else if (hList.size == aList.size && h != a) {
            return h > a
        }
        return null
    }

    LaunchedEffect(animatingKick) {
        if (!animatingKick) return@LaunchedEffect
        delay(850L)
        animatingKick = false
        val winner = checkWinner(homeKicks, awayKicks)
        if (winner != null && !finished) {
            finished = true
            ArcadeSoundEngine.playWhistleFullTime()
            onShootoutComplete(winner, homeKicks.count { it }, awayKicks.count { it })
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEE060C1B)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0E172E),
            border = BorderStroke(2.dp, CatStrategyGold),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .testTag("soccer_penalty_overlay")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "CUP PENALTY SHOOTOUT",
                    style = MaterialTheme.typography.titleMedium,
                    color = CatStrategyGold,
                    fontWeight = FontWeight.ExtraBold
                )

                // Shootout Scoreboard & Kick Dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text("$homeShort: $homeScore", fontFamily = MonoFont, fontWeight = FontWeight.ExtraBold, color = homeColor)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (i in 0 until maxOf(5, homeKicks.size)) {
                                val res = homeKicks.getOrNull(i)
                                Box(
                                    Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when (res) {
                                                true -> SuccessGreen
                                                false -> CatArcadeCoral
                                                null -> Color.White.copy(alpha = 0.2f)
                                            }
                                        )
                                )
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("$awayShort: $awayScore", fontFamily = MonoFont, fontWeight = FontWeight.ExtraBold, color = awayColor)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (i in 0 until maxOf(5, awayKicks.size)) {
                                val res = awayKicks.getOrNull(i)
                                Box(
                                    Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when (res) {
                                                true -> SuccessGreen
                                                false -> CatArcadeCoral
                                                null -> Color.White.copy(alpha = 0.2f)
                                            }
                                        )
                                )
                            }
                        }
                    }
                }

                // Live Goal + Keeper Animation Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF145B2E))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val gLeft = w * 0.14f
                        val gRight = w * 0.86f
                        val gTop = h * 0.14f
                        val gBot = h * 0.72f
                        drawRect(Color.White.copy(alpha = 0.16f), Offset(gLeft, gTop), Size(gRight - gLeft, gBot - gTop))
                        drawRect(Color.White, Offset(gLeft, gTop), Size(gRight - gLeft, gBot - gTop), style = Stroke(5f))

                        val kx = when (keeperDiveZone) {
                            0 -> w * 0.28f
                            2 -> w * 0.72f
                            else -> w * 0.50f
                        }
                        drawCircle(Color(0xFFFACC15), radius = 18f, center = Offset(kx, h * 0.50f))
                        drawCircle(Color.Black, radius = 18f, center = Offset(kx, h * 0.50f), style = Stroke(3f))

                        val bx = if (animatingKick) {
                            when (ballTargetZone) {
                                0 -> w * 0.25f
                                2 -> w * 0.75f
                                else -> w * 0.50f
                            }
                        } else w * 0.50f
                        val by = if (animatingKick) h * 0.34f else h * 0.86f
                        drawCircle(Color.White, radius = 11f, center = Offset(bx, by))
                        drawCircle(Color(0xFF111827), radius = 11f, center = Offset(bx, by), style = Stroke(2.5f))
                    }
                }

                Text(
                    text = statusBanner,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                )

                // Interactive Controls: Shoot or Dive!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val labels = if (isHomeTurn) listOf("SHOOT LEFT", "CENTER", "SHOOT RIGHT")
                    else listOf("DIVE LEFT", "STAY MID", "DIVE RIGHT")

                    labels.forEachIndexed { zone, lbl ->
                        Button(
                            onClick = {
                                if (animatingKick || finished) return@Button
                                if (isHomeTurn) {
                                    val aiDive = Random.nextInt(3)
                                    ballTargetZone = zone
                                    keeperDiveZone = aiDive
                                    val scored = zone != aiDive || Random.nextFloat() < 0.28f
                                    homeKicks = homeKicks + scored
                                    if (scored) {
                                        ArcadeSoundEngine.playGoalCelebration()
                                        statusBanner = "GOAL! $homeClubName converts!"
                                        onCommentary("Goal! Cool as ice from $homeClubName!")
                                    } else {
                                        ArcadeSoundEngine.playCrowdOoh()
                                        statusBanner = "SAVED! $awayClubName keeper guessed right!"
                                        onCommentary("Oh! What a dramatic penalty save!")
                                    }
                                    isHomeTurn = false
                                } else {
                                    val aiShot = Random.nextInt(3)
                                    ballTargetZone = aiShot
                                    keeperDiveZone = zone
                                    val saved = zone == aiShot && Random.nextFloat() < 0.82f
                                    awayKicks = awayKicks + !saved
                                    if (saved) {
                                        ArcadeSoundEngine.playCrowdOoh()
                                        statusBanner = "BRILLIANT SAVE by your goalkeeper!"
                                        onCommentary("Magnificent dive! Your goalkeeper denies $awayClubName!")
                                    } else {
                                        ArcadeSoundEngine.playPowerShot()
                                        statusBanner = "$awayClubName scores their penalty!"
                                        onCommentary("$awayClubName slots it past the keeper.")
                                    }
                                    isHomeTurn = true
                                }
                                animatingKick = true
                            },
                            enabled = !animatingKick && !finished,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isHomeTurn) SuccessGreen else CatPuzzleCyan,
                                contentColor = Color.Black
                            ),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("soccer_pen_zone_$zone")
                        ) {
                            Icon(Icons.Rounded.SportsSoccer, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(lbl, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
