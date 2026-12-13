package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GameRegistry
import com.example.ui.theme.MonoFont
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.ArcadeUiState

@Composable
fun DailyScreen(
    uiState: ArcadeUiState,
    onPlayGame: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tierLabels = listOf("Warm-Up Quest", "Pro Quest", "Master Quest")

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_daily_trophy_1797179922640),
                    contentDescription = "Daily challenge trophy",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x330B0E1A), Color(0xE60B0E1A))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                        Text(
                            text = "CURRENT STREAK: ${uiState.profile.currentStreak} DAYS  •  BEST: ${uiState.profile.bestStreak}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Daily Challenges", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(
                        "Beat today's rotating targets across 3 curated arcade games to earn +150 bonus XP each.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        items(uiState.dailyChallenges, key = { it.challengeKey }) { challenge ->
            val game = GameRegistry.byId[challenge.gameId] ?: return@items
            val progress = (challenge.bestScore.toFloat() / challenge.targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
            val tier = tierLabels.getOrElse(challenge.slotIndex) { "Daily Quest" }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (challenge.completed) SuccessGreen.copy(alpha = 0.6f)
                    else game.accentColor.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_card_${challenge.slotIndex}")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(game.accentColor.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(game.icon, contentDescription = null, tint = game.accentColor, modifier = Modifier.size(28.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tier.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (challenge.completed) SuccessGreen else game.accentColor
                            )
                            Text(game.title, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Goal: Score ${challenge.targetScore}+ or Win",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (challenge.completed) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Completed", tint = SuccessGreen, modifier = Modifier.size(30.dp))
                        } else {
                            Button(
                                onClick = { onPlayGame(game.id) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Play")
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { if (challenge.completed) 1f else progress },
                            color = if (challenge.completed) SuccessGreen else game.accentColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (challenge.completed) "COMPLETED • +150 XP EARNED" else "Today's Best: ${challenge.bestScore} / ${challenge.targetScore}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                                color = if (challenge.completed) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = game.category.shortName,
                                style = MaterialTheme.typography.labelSmall,
                                color = game.accentColor
                            )
                        }
                    }
                }
            }
        }
    }
}
