package com.example.games.arcade

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.ConfettiBurstOverlay
import com.example.ui.theme.*
import com.example.util.ArcadeSoundEngine

@Composable
fun SoccerCupsTab(
    career: SoccerCareerState,
    stage: Int,
    difficulty: Int,
    onSelectTournamentAndPlay: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Club Trophy Cabinet Header with Stadium Hero Art + Career Record
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF0E162B),
            border = BorderStroke(1.dp, CatStrategyGold.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.img_soccer_stadium_hero_1797199755215),
                    contentDescription = "Trophy Room Stadium",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xB8091021), Color(0xEC091021))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.EmojiEvents,
                                contentDescription = "Trophy Cabinet",
                                tint = CatStrategyGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "TROPHY ROOM",
                                style = MaterialTheme.typography.titleSmall,
                                color = CatStrategyGold,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CatStrategyGold.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, CatStrategyGold.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "${career.totalTrophies} CUPS • ${career.winRatePct}% WIN",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                                color = CatStrategyGold,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Career Match Record Strip (W - D - L - Goals)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TrophyStatPill("WINS", "${career.matchesWon}", SuccessGreen, Modifier.weight(1f))
                        TrophyStatPill("DRAWS", "${career.matchesDrawn}", CatPuzzleCyan, Modifier.weight(1f))
                        TrophyStatPill("LOSSES", "${career.matchesLost}", CatArcadeCoral, Modifier.weight(1f))
                        TrophyStatPill("GOALS", "${career.totalGoals}", CatStrategyGold, Modifier.weight(1f))
                    }

                    // 4 Trophy Pedestals
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DreamSoccerTournaments.allTournaments.forEach { tour ->
                            val count = career.wonCups[tour.id] ?: 0
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0x990B1222),
                                border = BorderStroke(
                                    1.dp,
                                    if (count > 0) tour.accentColor.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = if (tour.isKnockout) Icons.Rounded.EmojiEvents else Icons.Rounded.Shield,
                                        contentDescription = tour.trophyName,
                                        tint = if (count > 0) tour.accentColor else Color.White.copy(alpha = 0.32f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "x$count",
                                        fontFamily = MonoFont,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (count > 0) Color.White else Color.White.copy(alpha = 0.45f)
                                    )
                                    Text(
                                        text = when (tour.id) {
                                            DreamSoccerTournaments.ID_LEAGUE -> "League"
                                            DreamSoccerTournaments.ID_FA_CUP -> "FA Cup"
                                            DreamSoccerTournaments.ID_CHAMPIONS_CUP -> "Champs"
                                            else -> "World"
                                        },
                                        fontSize = 9.sp,
                                        color = if (count > 0) tour.accentColor else Color.White.copy(alpha = 0.55f),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Playable Tournaments & Golden Boot Top Scorers List
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            if (career.topScorers.isNotEmpty()) {
                item(key = "golden_boot_card") {
                    GoldenBootScorersCard(career.topScorers)
                }
            }
            items(DreamSoccerTournaments.allTournaments, key = { it.id }) { tour ->
                val isActive = career.activeTournamentId == tour.id
                val wonCount = career.wonCups[tour.id] ?: 0
                val previewState = if (isActive) career else career.copy(
                    activeTournamentId = tour.id,
                    tournamentRound = 0
                )
                val nextFixture = DreamSoccerTournaments.currentFixture(previewState, stage, difficulty)

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        width = if (isActive) 2.dp else 1.dp,
                        color = if (isActive) tour.accentColor else tour.accentColor.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(tour.accentColor.copy(alpha = 0.18f))
                                        .border(1.5.dp, tour.accentColor, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = if (tour.isKnockout) Icons.Rounded.EmojiEvents else Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = tour.accentColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = tour.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (wonCount > 0) {
                                            Text(
                                                text = "🏆$wonCount",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = CatStrategyGold
                                            )
                                        }
                                    }
                                    Text(
                                        text = tour.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CatStrategyGold.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "+${tour.prizeCoins} c",
                                    fontFamily = MonoFont,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = CatStrategyGold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // Knockout Bracket Progress Strip
                        if (tour.isKnockout) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                tour.rounds.forEachIndexed { idx, opp ->
                                    val cleared = isActive && idx < career.tournamentRound
                                    val current = isActive && idx == career.tournamentRound
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = when {
                                            cleared -> SuccessGreen.copy(alpha = 0.2f)
                                            current -> tour.accentColor.copy(alpha = 0.24f)
                                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            when {
                                                cleared -> SuccessGreen
                                                current -> tour.accentColor
                                                else -> Color.Transparent
                                            }
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 3.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = if (idx == tour.rounds.lastIndex) "FINAL"
                                                else if (tour.rounds.size == 4 && idx == 0) "R16"
                                                else if (idx == tour.rounds.lastIndex - 1) "SEMI"
                                                else "QF",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = when {
                                                    cleared -> SuccessGreen
                                                    current -> tour.accentColor
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                            Text(
                                                text = if (cleared) "WON ✓" else "${opp.club.shortCode} ${opp.ovr}",
                                                fontSize = 9.sp,
                                                fontFamily = MonoFont,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Next Matchup + Play CTA
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "NEXT: ${nextFixture.roundLabel}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tour.accentColor
                                )
                                Text(
                                    text = "vs ${nextFixture.opponentClub.name} (${nextFixture.opponentOvr} OVR)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Button(
                                onClick = {
                                    ArcadeSoundEngine.playTap()
                                    onSelectTournamentAndPlay(tour.id)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tour.accentColor,
                                    contentColor = Color.Black
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("soccer_enter_${tour.id.lowercase()}")
                            ) {
                                Text(
                                    text = if (isActive) "PLAY NOW" else "ENTER CUP",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrophyStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0x880B1222),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontFamily = MonoFont,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = label,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun GoldenBootScorersCard(topScorers: Map<String, Int>) {
    val leaders = topScorers.entries.sortedByDescending { it.value }.take(5)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, CatStrategyGold.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("soccer_golden_boot_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Rounded.WorkspacePremium,
                    contentDescription = "Golden Boot",
                    tint = CatStrategyGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "GOLDEN BOOT TOP SCORERS",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = CatStrategyGold
                )
            }
            leaders.forEachIndexed { idx, (playerName, goals) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "#${idx + 1}",
                            fontFamily = MonoFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (idx == 0) CatStrategyGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = playerName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (idx == 0) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = (if (idx == 0) CatStrategyGold else CatPuzzleCyan).copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "$goals G",
                            fontFamily = MonoFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (idx == 0) CatStrategyGold else CatPuzzleCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-stadium Trophy Lift Celebration Modal triggered when winning a Cup Final or League Title.
 */
@Composable
fun TrophyLiftCelebrationOverlay(
    event: TrophyCelebrationEvent,
    confettiKey: Int,
    onDismiss: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "trophy_lift")
    val trophyScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "trophy_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(
                        event.accentColor.copy(alpha = 0.35f),
                        Color(0xEE070C1B),
                        Color(0xF6040712)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        ConfettiBurstOverlay(triggerKey = confettiKey)

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xF20C1429),
            border = BorderStroke(2.5.dp, event.accentColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .testTag("soccer_trophy_ceremony")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = event.accentColor.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, event.accentColor)
                ) {
                    Text(
                        text = "★ CUP CHAMPIONS ★",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = event.accentColor,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(92.dp)
                        .scale(trophyScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(event.accentColor.copy(alpha = 0.45f), Color.Transparent)
                            )
                        )
                        .border(2.5.dp, event.accentColor, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = event.trophyName,
                        tint = event.accentColor,
                        modifier = Modifier.size(54.dp)
                    )
                }

                Text(
                    text = event.trophyName.uppercase(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${event.tournamentTitle} • ${event.finalScoreText}",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CatStrategyGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, CatStrategyGold)
                    ) {
                        Text(
                            text = "+${event.bonusCoins} BONUS COINS",
                            fontFamily = MonoFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CatStrategyGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SuccessGreen.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, SuccessGreen)
                    ) {
                        Text(
                            text = "TROPHY #${event.totalCupsOfType}",
                            fontFamily = MonoFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SuccessGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Text(
                    text = "Final MVP: ${event.mvpName} lifts the cup for the roaring crowd!",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = {
                        ArcadeSoundEngine.playTap()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = event.accentColor,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("soccer_trophy_continue")
                ) {
                    Icon(Icons.Rounded.Celebration, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("LIFT TROPHY & CONTINUE", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
