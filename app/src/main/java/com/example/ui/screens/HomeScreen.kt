package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.GameCategory
import com.example.model.GameRegistry
import com.example.ui.components.CategoryShowcaseTile
import com.example.ui.components.GameCarouselCard
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.theme.MonoFont
import com.example.ui.theme.SuccessGreen
import com.example.util.ArcadeMusicPlaylist
import com.example.viewmodel.ArcadeUiState

@Composable
fun HomeScreen(
    uiState: ArcadeUiState,
    onPlayGame: (String) -> Unit,
    onOpenCategory: (GameCategory?) -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenDaily: () -> Unit,
    modifier: Modifier = Modifier
) {
    val recentlyPlayed = remember(uiState.records) {
        uiState.records.values
            .filter { it.lastPlayedAt > 0L }
            .sortedByDescending { it.lastPlayedAt }
            .mapNotNull { GameRegistry.byId[it.gameId] }
            .take(10)
    }

    val favorites = remember(uiState.records) {
        uiState.records.values
            .filter { it.isFavorite }
            .mapNotNull { GameRegistry.byId[it.gameId] }
    }

    val featuredGames = remember {
        GameRegistry.featuredIds.mapNotNull { GameRegistry.byId[it] }
    }

    val uniquePlayed = remember(uiState.records) {
        uiState.records.values.count { it.timesPlayed > 0 }
    }
    val completedDailies = uiState.dailyChallenges.count { it.completed }
    val playerLevel = (uiState.profile.totalXp / 250) + 1
    val nowPlaying by ArcadeMusicPlaylist.nowPlayingTitle.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Greeting & Quick Streak Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PlayerAvatarBadge(
                        avatarIndex = uiState.profile.avatarIndex,
                        size = 46.dp
                    )
                    Column {
                        Text(
                            text = "JEAN PAUL ZEDDY'S GAME",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = uiState.profile.playerName,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${uiState.profile.currentStreak}d",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "LVL $playerLevel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Live Auto-DJ Music Bar (when background music is active)
        if (uiState.profile.musicEnabled) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Auto-DJ • $nowPlaying",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = { ArcadeMusicPlaylist.skipToNextTrack() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("home_music_skip")
                        ) {
                            Text("Next ⏭", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_arcade_1797179921633),
                    contentDescription = "Jean Paul Zeddy's Game hero banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xE60B0E1A),
                                    Color(0x990B0E1A),
                                    Color(0x330B0E1A)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "${GameRegistry.allGames.size} OFFLINE PLAYABLE GAMES",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Play Anything.\nZero Internet Needed.",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "$uniquePlayed / ${GameRegistry.allGames.size} games explored",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val randomGame = GameRegistry.allGames.random()
                                onPlayGame(randomGame.id)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("home_surprise_button")
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Surprise Me")
                        }
                        FilledTonalButton(
                            onClick = { onOpenCategory(null) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("home_browse_all_button")
                        ) {
                            Text("Browse All")
                        }
                    }
                }
            }
        }

        // Daily Challenge Spotlight Card
        item {
            Surface(
                onClick = onOpenDaily,
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_daily_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(30.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily Arcade Quests", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "$completedDailies of 3 completed today • +150 XP each",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (completedDailies >= 3) Icons.Rounded.CheckCircle else Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = if (completedDailies >= 3) SuccessGreen else MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        // Dream Pitch Soccer 11v11 Stadium Spotlight Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_soccer_stadium_hero_1797199755215),
                    contentDescription = "Dream Pitch Soccer Stadium",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xE8061410), Color(0x99061410), Color(0x22061410))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "FLAGSHIP 11v11 FOOTBALL",
                            style = MaterialTheme.typography.labelSmall,
                            color = SuccessGreen,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Dream Pitch Soccer",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Referee • Live Commentator • 76 Stars • Free Kicks & Subs • Portrait or Landscape",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { onPlayGame("dream_soccer") },
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.Black),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("home_soccer_spotlight_play")
                    ) {
                        Icon(Icons.Rounded.SportsSoccer, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("PLAY", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Recently Played Shelf
        if (recentlyPlayed.isNotEmpty()) {
            item {
                SectionHeader(title = "Continue Playing", actionText = "All ${GameRegistry.allGames.size}", onAction = { onOpenCategory(null) })
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentlyPlayed, key = { it.id }) { game ->
                        GameCarouselCard(
                            game = game,
                            record = uiState.records[game.id],
                            onPlay = { onPlayGame(game.id) }
                        )
                    }
                }
            }
        }

        // Featured Picks Shelf
        item {
            SectionHeader(title = "Featured Classics", actionText = "Explore", onAction = { onOpenCategory(null) })
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(featuredGames, key = { it.id }) { game ->
                    GameCarouselCard(
                        game = game,
                        record = uiState.records[game.id],
                        onPlay = { onPlayGame(game.id) }
                    )
                }
            }
        }

        // Favorites Quick Shelf
        if (favorites.isNotEmpty()) {
            item {
                SectionHeader(title = "Your Favorites", actionText = "See All", onAction = onOpenFavorites)
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(favorites.take(8), key = { it.id }) { game ->
                        GameCarouselCard(
                            game = game,
                            record = uiState.records[game.id],
                            onPlay = { onPlayGame(game.id) }
                        )
                    }
                }
            }
        }

        // 5 Categories Showcase
        item {
            SectionHeader(title = "5 Arcade Worlds", actionText = "All ${GameRegistry.allGames.size}", onAction = { onOpenCategory(null) })
        }
        items(GameCategory.entries) { cat ->
            val catGames = remember(cat) { GameRegistry.getByCategory(cat) }
            val playedInCat = remember(uiState.records, cat) {
                catGames.count { (uiState.records[it.id]?.timesPlayed ?: 0) > 0 }
            }
            CategoryShowcaseTile(
                category = cat,
                gameCount = catGames.size,
                playedCount = playedInCat,
                onClick = { onOpenCategory(cat) }
            )
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SectionHeader(title: String, actionText: String, onAction: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        TextButton(onClick = onAction) {
            Text(actionText, style = MaterialTheme.typography.labelLarge)
        }
    }
}
