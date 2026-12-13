package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GameCategory
import com.example.model.GameRegistry
import com.example.ui.theme.MonoFont
import com.example.ui.theme.SuccessGreen
import com.example.util.ArcadeSoundEngine
import com.example.viewmodel.ArcadeUiState

@Composable
fun AwardsScreen(
    uiState: ArcadeUiState,
    onBuyTheme: (themeIndex: Int, price: Int) -> Unit,
    onBuyTitle: (title: String, price: Int) -> Unit,
    onSwitchPlayer: (name: String, avatarIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Awards, 1 = Shop, 2 = Leaderboard
    val totalPlays = remember(uiState.records) { uiState.records.values.sumOf { it.timesPlayed } }
    val totalWins = remember(uiState.records) { uiState.records.values.sumOf { it.timesCompleted } }
    val uniquePlayed = remember(uiState.records) { uiState.records.values.count { it.timesPlayed > 0 } }
    val totalScore = remember(uiState.records) { uiState.records.values.sumOf { it.totalScore } }
    val unlockedCount = remember(uiState.achievements) { uiState.achievements.values.count { it.unlockedAt != null } }

    val xp = uiState.profile.totalXp
    val level = (xp / 250) + 1
    val xpIntoLevel = xp % 250
    val rankTitle = when {
        level >= 20 -> "Arcade Deity"
        level >= 12 -> "Grand Champion"
        level >= 7 -> "Neon Veteran"
        level >= 3 -> "Cabinet Pro"
        else -> "Arcade Challenger"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Player Profile & Level Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_player_avatar_1797179923707),
                            contentDescription = "Profile avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(uiState.profile.playerName, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "${uiState.profile.activePlayerTitle} • $rankTitle • Lv $level",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFFB020).copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "${uiState.profile.arcadeCoins} 🪙",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFont),
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFB020),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "$xp XP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { xpIntoLevel / 250f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp))
                        )
                        Text(
                            text = "${250 - xpIntoLevel} XP to Level ${level + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Section Switcher: Awards | Shop | Leaderboard
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(0, "Awards", Icons.Rounded.EmojiEvents),
                    Triple(1, "Shop", Icons.Rounded.Storefront),
                    Triple(2, "Ranks", Icons.Rounded.Leaderboard)
                ).forEach { (idx, label, icon) ->
                    FilterChip(
                        selected = selectedSection == idx,
                        onClick = {
                            ArcadeSoundEngine.playTap()
                            selectedSection = idx
                        },
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(label) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("awards_section_tab_$idx")
                    )
                }
            }
        }

        if (selectedSection == 1) {
            item {
                ArcadeShopContent(
                    profile = uiState.profile,
                    onBuyTheme = onBuyTheme,
                    onBuyTitle = onBuyTitle
                )
            }
        } else if (selectedSection == 2) {
            item {
                FamilyLeaderboardContent(
                    entries = uiState.leaderboard,
                    profile = uiState.profile,
                    onSwitchPlayer = onSwitchPlayer
                )
            }
        } else {

        // Core Statistics Grid (2x2)
        item {
            Text("Player Statistics", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox("Games Played", totalPlays.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    StatBox("Victories", totalWins.toString(), SuccessGreen, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox("Library Explored", "$uniquePlayed / ${GameRegistry.allGames.size}", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                    StatBox("Lifetime Score", totalScore.toString(), MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                }
            }
        }

        // Category Progress Breakdown
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Category Exploration", style = MaterialTheme.typography.titleMedium)
                    GameCategory.entries.forEach { cat ->
                        val catGames = GameRegistry.getByCategory(cat)
                        val tried = catGames.count { (uiState.records[it.id]?.timesPlayed ?: 0) > 0 }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cat.displayName, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "$tried / ${catGames.size}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFont),
                                    color = cat.accent
                                )
                            }
                            LinearProgressIndicator(
                                progress = { tried.toFloat() / catGames.size.coerceAtLeast(1) },
                                color = cat.accent,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(99.dp))
                            )
                        }
                    }
                }
            }
        }

        // Achievements List
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Achievements", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "$unlockedCount / ${GameRegistry.achievements.size} Unlocked",
                    style = MaterialTheme.typography.labelMedium,
                    color = SuccessGreen
                )
            }
        }

        items(GameRegistry.achievements, key = { it.id }) { def ->
            val entity = uiState.achievements[def.id]
            val unlocked = entity?.unlockedAt != null
            val progress = entity?.progress ?: 0
            val fraction = (progress.toFloat() / def.target.coerceAtLeast(1)).coerceIn(0f, 1f)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (unlocked) SuccessGreen.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (unlocked) SuccessGreen.copy(alpha = 0.2f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (unlocked) def.icon else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (unlocked) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(def.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "+${def.xpReward} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Text(
                            def.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LinearProgressIndicator(
                            progress = { if (unlocked) 1f else fraction },
                            color = if (unlocked) SuccessGreen else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp))
                        )
                    }
                    if (unlocked) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Unlocked", tint = SuccessGreen)
                    }
                }
            }
        }
        } // end Awards section branch
    }
}

@Composable
private fun StatBox(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFont),
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}
