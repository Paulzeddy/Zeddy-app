package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LocalLeaderboardEntity
import com.example.data.PlayerProfileEntity
import com.example.model.GameRegistry
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.PlayerAvatars
import com.example.ui.theme.MonoFont
import com.example.ui.theme.SuccessGreen
import com.example.util.ArcadeSoundEngine

data class BoardThemeDef(
    val index: Int,
    val name: String,
    val subtitle: String,
    val price: Int,
    val accent: Color,
    val secondary: Color
)

data class PlayerTitleDef(
    val title: String,
    val subtitle: String,
    val price: Int
)

object ArcadeShopCatalog {
    val boardThemes: List<BoardThemeDef> = listOf(
        BoardThemeDef(0, "Neon Cyber", "Classic electric cyan arcade glow", 0, Color(0xFF00D4FF), Color(0xFF1D4ED8)),
        BoardThemeDef(1, "Royal Gold", "Championship golden arena trim", 300, Color(0xFFFFB020), Color(0xFFD97706)),
        BoardThemeDef(2, "Emerald Stadium", "Floodlit turf green sports theme", 450, Color(0xFF00E096), Color(0xFF059669)),
        BoardThemeDef(3, "Crimson Pro", "High-voltage coral esports trim", 600, Color(0xFFFF4D6D), Color(0xFFE11D48)),
        BoardThemeDef(4, "Solar Violet", "Ultra-violet plasma cabinet glow", 800, Color(0xFFA855F7), Color(0xFF7C3AED))
    )

    val playerTitles: List<PlayerTitleDef> = listOf(
        PlayerTitleDef("Arcade Rookie", "Starter badge for every newcomer", 0),
        PlayerTitleDef("Pitch Maestro", "Master of Dream Pitch Soccer & Sports", 250),
        PlayerTitleDef("Grand Champion", "Feared across all 105 offline games", 450),
        PlayerTitleDef("Table Shark", "Pool, Air Hockey & 2P Duel specialist", 600),
        PlayerTitleDef("Zeddy Legend", "Ultimate hall-of-fame prestige title", 1000)
    )

    fun themeFor(index: Int): BoardThemeDef =
        boardThemes.firstOrNull { it.index == index } ?: boardThemes.first()
}

@Composable
fun ArcadeShopContent(
    profile: PlayerProfileEntity,
    onBuyTheme: (themeIndex: Int, price: Int) -> Unit,
    onBuyTitle: (title: String, price: Int) -> Unit
) {
    val ownedThemes = remember(profile.ownedBoardThemes) {
        profile.ownedBoardThemes.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet() + 0
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
        // Wallet Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, Color(0xFFFFB020).copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = Color(0xFFFFB020), modifier = Modifier.size(30.dp))
                    Column {
                        Text("Arcade Coin Wallet", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Earn coins from every match, win & daily challenge!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "${profile.arcadeCoins}",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFont),
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFB020)
                )
            }
        }

        // Arena Board Themes
        Text("Arena Board Themes", style = MaterialTheme.typography.titleMedium)
        ArcadeShopCatalog.boardThemes.forEach { theme ->
            val owned = theme.index in ownedThemes
            val equipped = profile.selectedBoardTheme == theme.index
            val canAfford = profile.arcadeCoins >= theme.price
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = if (equipped) 1.5.dp else 1.dp,
                    color = if (equipped) theme.accent else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(theme.accent, theme.secondary))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (equipped) Icons.Rounded.Check else Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(theme.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(theme.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = {
                            ArcadeSoundEngine.playScore()
                            onBuyTheme(theme.index, theme.price)
                        },
                        enabled = !equipped && (owned || canAfford),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("shop_theme_${theme.index}")
                    ) {
                        Text(
                            text = when {
                                equipped -> "Active"
                                owned -> "Equip"
                                else -> "${theme.price} 🪙"
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        // Unlockable Player Titles
        Text("Prestige Player Titles", style = MaterialTheme.typography.titleMedium)
        ArcadeShopCatalog.playerTitles.forEach { def ->
            val equipped = profile.activePlayerTitle == def.title
            val canAfford = profile.arcadeCoins >= def.price
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (equipped) SuccessGreen.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = if (equipped) SuccessGreen else MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(30.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(def.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(def.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    FilledTonalButton(
                        onClick = {
                            ArcadeSoundEngine.playScore()
                            onBuyTitle(def.title, def.price)
                        },
                        enabled = !equipped && (def.price == 0 || canAfford),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("shop_title_${def.title.lowercase().replace(" ", "_")}")
                    ) {
                        Text(
                            text = if (equipped) "Equipped" else if (def.price == 0) "Equip" else "${def.price} 🪙",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FamilyLeaderboardContent(
    entries: List<LocalLeaderboardEntity>,
    profile: PlayerProfileEntity,
    onSwitchPlayer: (name: String, avatarIndex: Int) -> Unit
) {
    var selectedGameFilter by remember { mutableStateOf<String?>(null) }
    var showSwitchDialog by remember { mutableStateOf(false) }

    val availableGameIds = remember(entries) {
        entries.map { it.gameId }.distinct()
    }
    val filteredEntries = remember(entries, selectedGameFilter) {
        val base = if (selectedGameFilter == null) entries else entries.filter { it.gameId == selectedGameFilter }
        base.sortedByDescending { it.score }.take(30)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        // Active Player Switcher Banner
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PlayerAvatarBadge(avatarIndex = profile.avatarIndex, size = 46.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Playing Now: ${profile.playerName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Switch player before handing your phone to family or friends!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = {
                        ArcadeSoundEngine.playTap()
                        showSwitchDialog = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("leaderboard_switch_player_btn")
                ) {
                    Text("Switch", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Game Filter Chips
        if (availableGameIds.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedGameFilter == null,
                    onClick = { selectedGameFilter = null },
                    label = { Text("All Games") }
                )
                availableGameIds.forEach { gid ->
                    val title = GameRegistry.byId[gid]?.title ?: gid
                    FilterChip(
                        selected = selectedGameFilter == gid,
                        onClick = { selectedGameFilter = gid },
                        label = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }

        if (filteredEntries.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Leaderboard, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                    Text("No Scores Recorded Yet", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Play any of the 105 offline games to post your score on the Family & Friends Leaderboard!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            filteredEntries.forEachIndexed { idx, entry ->
                val rank = idx + 1
                val medalColor = when (rank) {
                    1 -> Color(0xFFFFD54F)
                    2 -> Color(0xFFB0BEC5)
                    3 -> Color(0xFFFF8A65)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val gameTitle = GameRegistry.byId[entry.gameId]?.title ?: entry.gameId
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (rank <= 3) medalColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(medalColor.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "#$rank",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFont),
                                fontWeight = FontWeight.Bold,
                                color = medalColor
                            )
                        }
                        PlayerAvatarBadge(avatarIndex = entry.avatarIndex, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.playerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(gameTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(
                            text = "${entry.score}",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFont),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    if (showSwitchDialog) {
        var newName by remember { mutableStateOf(profile.playerName) }
        var newAvatar by remember { mutableIntStateOf(profile.avatarIndex) }
        AlertDialog(
            onDismissRequest = { showSwitchDialog = false },
            title = { Text("Switch Local Player") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it.take(24) },
                        label = { Text("Player Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Pick Avatar", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        PlayerAvatars.options.take(4).forEach { opt ->
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { newAvatar = opt.index }
                                    .padding(2.dp)
                            ) {
                                PlayerAvatarBadge(
                                    avatarIndex = opt.index,
                                    size = 44.dp,
                                    borderColor = if (newAvatar == opt.index) MaterialTheme.colorScheme.primary else null
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    ArcadeSoundEngine.playTap()
                    onSwitchPlayer(newName.trim().ifEmpty { "Player One" }, newAvatar)
                    showSwitchDialog = false
                }) {
                    Text("Switch Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSwitchDialog = false }) { Text("Cancel") }
            }
        )
    }
}
