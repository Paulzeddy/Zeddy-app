package com.example.games.arcade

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
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*
import com.example.util.ArcadeSoundEngine

@Composable
fun SoccerSquadTab(
    career: SoccerCareerState,
    onUpgradePlayer: (Int) -> Unit,
    onChangeFormation: (String) -> Unit,
    onChangeClubName: (String) -> Unit,
    onUpdateKit: (primaryIdx: Int, trimIdx: Int, pattern: Int, crestIdx: Int) -> Unit,
    onUpgradeStadium: () -> Unit,
    onPlayMatch: () -> Unit
) {
    var showClubNameDialog by remember { mutableStateOf(false) }
    var showKitDesigner by remember { mutableStateOf(false) }
    var clubNameDraft by remember(career.clubName) { mutableStateOf(career.clubName) }
    val activeSlots = remember(career.formationId) { DreamSoccerCareer.formationForId(career.formationId) }
    val customKit = remember(career.kitPrimaryIndex, career.kitTrimIndex, career.clubName) {
        DreamSoccerCareer.customHomeKit(career)
    }

    if (showKitDesigner) {
        SoccerKitDesignerDialog(
            career = career,
            onSaveKit = onUpdateKit,
            onDismiss = { showKitDesigner = false }
        )
    }

    if (showClubNameDialog) {
        AlertDialog(
            onDismissRequest = { showClubNameDialog = false },
            title = { Text("Rename Your Football Club", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = clubNameDraft,
                    onValueChange = { if (it.length <= 18) clubNameDraft = it },
                    label = { Text("Club Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("soccer_club_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onChangeClubName(clubNameDraft.trim().ifEmpty { "Zeddy FC" })
                        showClubNameDialog = false
                    },
                    modifier = Modifier.testTag("soccer_club_name_save")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showClubNameDialog = false }) { Text("Cancel") }
            }
        )
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Club Overview + Rename + Play CTA Banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF0E162B),
            border = BorderStroke(1.dp, CatPuzzleCyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF0E1B38), Color(0xFF132A2E))
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        ClubCrestIcon(
                            crestIndex = career.crestIconIndex,
                            primary = customKit.primary,
                            trim = customKit.trim,
                            sizeDp = 42
                        )
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${career.clubName.uppercase()} • ${career.formationId}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(
                                    onClick = { showClubNameDialog = true },
                                    modifier = Modifier.size(28.dp).testTag("soccer_edit_club_name")
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Rename club",
                                        tint = CatPuzzleCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${DreamSoccerKits.divisionName(career.division)} • ${career.matchesWon}W • ${career.totalGoals}G",
                                style = MaterialTheme.typography.labelSmall,
                                color = CatPuzzleCyan
                            )
                        }
                    }
                    Button(
                        onClick = {
                            ArcadeSoundEngine.playTap()
                            onPlayMatch()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SuccessGreen,
                            contentColor = Color.Black
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("soccer_play_from_squad")
                    ) {
                        Icon(Icons.Rounded.SportsSoccer, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PLAY", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                    }
                    Surface(
                        onClick = {
                            ArcadeSoundEngine.playTap()
                            showKitDesigner = true
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = customKit.primary.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, customKit.primary),
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("soccer_open_kit_designer")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Checkroom,
                                contentDescription = "Customize Kit",
                                tint = customKit.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "KIT",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Formation Picker Row (4-3-3 | 4-4-2 | 3-5-2)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("TACTIC:", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color.White.copy(alpha = 0.7f))
                    DreamSoccerCareer.availableFormations.forEach { form ->
                        val active = career.formationId == form
                        Surface(
                            onClick = {
                                ArcadeSoundEngine.playTap()
                                onChangeFormation(form)
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) CatPuzzleCyan else Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, if (active) CatPuzzleCyan else Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .testTag("soccer_form_${form.replace("-", "")}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = form,
                                    fontSize = 11.sp,
                                    fontFamily = MonoFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (active) Color.Black else Color.White
                                )
                            }
                        }
                    }
                }

                // Stadium Upgrade Row (Multiplies Match Coins up to 2.2x!)
                val stCost = DreamSoccerCareer.stadiumUpgradeCost(career.stadiumLevel)
                val stMax = career.stadiumLevel >= 5
                val stCanAfford = !stMax && career.coins >= stCost
                val stMult = DreamSoccerCareer.stadiumCoinMultiplier(career.stadiumLevel)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "STADIUM LV.${career.stadiumLevel}: ${DreamSoccerCareer.stadiumName(career.stadiumLevel)}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CatStrategyGold
                        )
                        Text(
                            text = "${DreamSoccerCareer.stadiumCapacity(career.stadiumLevel)} seats • ${stMult}x Match Coins",
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                    FilledTonalButton(
                        onClick = onUpgradeStadium,
                        enabled = stCanAfford,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = CatStrategyGold,
                            contentColor = Color.Black,
                            disabledContainerColor = Color.White.copy(alpha = 0.1f),
                            disabledContentColor = Color.White.copy(alpha = 0.45f)
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .testTag("soccer_upgrade_stadium")
                    ) {
                        Text(
                            text = if (stMax) "MAX STADIUM" else "UPGRADE $stCost c",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // 11 Starters List with Rating Upgrades
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(career.startingXi, key = { it.slotIndex }) { member ->
                val slotCode = activeSlots
                    .getOrNull(member.slotIndex)?.code ?: member.position.label
                val cost = DreamSoccerCareer.upgradeCost(member.ovr)
                val isMax = member.ovr >= 99
                val canAfford = !isMax && career.coins >= cost

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        DreamSoccerCareer.tierColor(member.ovr).copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OvrCrestBadge(ovr = member.ovr, sizeDp = 40)

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PositionPill(code = slotCode, color = member.position.color)
                                Text(
                                    text = "#${member.number} ${member.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MiniStat("PAC", member.pace)
                                MiniStat("SHO", member.shooting)
                                MiniStat("PAS", member.passing)
                                MiniStat("DEF", member.defending)
                            }
                        }

                        FilledTonalButton(
                            onClick = {
                                onUpgradePlayer(member.slotIndex)
                            },
                            enabled = canAfford,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (canAfford) CatStrategyGold else MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = Color.Black,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("soccer_upgrade_${member.slotIndex}")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (isMax) "MAX" else "+1 OVR",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 13.sp
                                )
                                if (!isMax) {
                                    Text(
                                        text = "$cost c",
                                        fontSize = 10.sp,
                                        fontFamily = MonoFont,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SoccerTransferMarketTab(
    career: SoccerCareerState,
    onBuyPlayer: (TransferTarget) -> Unit,
    onPlayMatch: () -> Unit
) {
    var selectedPos by remember { mutableStateOf<SoccerPosition?>(null) }
    // 0 = All, 1 = Rising (<85), 2 = Superstars (85-93), 3 = Icons (94+)
    var selectedTier by remember { mutableIntStateOf(0) }

    val filteredTargets = remember(selectedPos, selectedTier) {
        DreamSoccerCareer.transferMarket.filter { target ->
            val posOk = selectedPos == null || target.position == selectedPos
            val tierOk = when (selectedTier) {
                1 -> target.ovr < 85
                2 -> target.ovr in 85..93
                3 -> target.ovr >= 94
                else -> true
            }
            posOk && tierOk
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Position Filter Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MarketFilterChip(
                label = "ALL",
                selected = selectedPos == null,
                accent = CatStrategyGold,
                testTag = "soccer_filter_all",
                modifier = Modifier.weight(1f),
                onClick = { selectedPos = null }
            )
            SoccerPosition.entries.forEach { pos ->
                MarketFilterChip(
                    label = pos.label,
                    selected = selectedPos == pos,
                    accent = pos.color,
                    testTag = "soccer_filter_${pos.name.lowercase()}",
                    modifier = Modifier.weight(1f),
                    onClick = { selectedPos = pos }
                )
            }
        }

        // OVR Tier Filter Row (All | Rising | Superstars | Legends 94+)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            MarketFilterChip("All (${DreamSoccerCareer.transferMarket.size})", selectedTier == 0, CatPuzzleCyan, "soccer_tier_all", Modifier.weight(1f)) {
                selectedTier = 0
            }
            MarketFilterChip("Rising", selectedTier == 1, SuccessGreen, "soccer_tier_rising", Modifier.weight(1f)) {
                selectedTier = 1
            }
            MarketFilterChip("Stars 85+", selectedTier == 2, CatStrategyGold, "soccer_tier_stars", Modifier.weight(1f)) {
                selectedTier = 2
            }
            MarketFilterChip("Icons 94+", selectedTier == 3, CatCasualViolet, "soccer_tier_icons", Modifier.weight(1f)) {
                selectedTier = 3
            }
        }

        // Superstar Showcase Banner + Play button
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF0E162B),
            border = BorderStroke(1.dp, CatStrategyGold.copy(alpha = 0.48f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.img_soccer_star_card_1797199756250),
                    contentDescription = "Superstar Transfer Scouting",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xE80A1224), Color(0xAA0A1224), Color(0x660A1224))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "WORLD TRANSFER SCOUTING",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CatStrategyGold
                        )
                        Text(
                            text = "${career.ownedMarketIds.size}/${DreamSoccerCareer.transferMarket.size} Stars & Icons Signed • Club OVR ${career.teamOvr}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            ArcadeSoundEngine.playTap()
                            onPlayMatch()
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = SuccessGreen,
                            contentColor = Color.Black
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("soccer_play_from_market")
                    ) {
                        Text("MATCH", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Transfer Market Listings
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(filteredTargets, key = { it.id }) { target ->
                val isOwned = target.id in career.ownedMarketIds
                val canAfford = !isOwned && career.coins >= target.price
                val tier = DreamSoccerCareer.tierColor(target.ovr)
                val replaced = remember(career.startingXi, target.position) {
                    DreamSoccerCareer.playerReplacedBy(career, target)
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, tier.copy(alpha = if (isOwned) 0.7f else 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OvrCrestBadge(ovr = target.ovr, sizeDp = 42)

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PositionPill(code = target.position.label, color = target.position.color)
                                Text(
                                    text = target.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = target.nationality,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 10.sp
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MiniStat("PAC", target.pace)
                                MiniStat("SHO", target.shooting)
                                MiniStat("PAS", target.passing)
                                MiniStat("DEF", target.defending)
                            }
                            if (!isOwned && replaced != null) {
                                Text(
                                    text = "Upgrades ${replaced.name} (${replaced.ovr} → ${target.ovr} OVR)",
                                    fontSize = 9.sp,
                                    color = if (target.ovr > replaced.ovr) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (isOwned) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SuccessGreen.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, SuccessGreen)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "Signed",
                                        tint = SuccessGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "SIGNED",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SuccessGreen
                                    )
                                }
                            }
                        } else {
                            Button(
                                onClick = { onBuyPlayer(target) },
                                enabled = canAfford,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CatStrategyGold,
                                    contentColor = Color.Black,
                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("soccer_buy_${target.id}")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "SIGN",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        lineHeight = 12.sp
                                    )
                                    Text(
                                        text = "${target.price} c",
                                        fontSize = 11.sp,
                                        fontFamily = MonoFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        lineHeight = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = {
            ArcadeSoundEngine.playTap()
            onClick()
        },
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .height(38.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OvrCrestBadge(ovr: Int, sizeDp: Int) {
    val tier = DreamSoccerCareer.tierColor(ovr)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(tier.copy(alpha = 0.2f))
            .border(2.dp, tier, CircleShape)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = ovr.toString(),
                fontFamily = MonoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (sizeDp * 0.34f).sp,
                color = tier,
                lineHeight = (sizeDp * 0.36f).sp
            )
            Text(
                text = "OVR",
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.85f),
                lineHeight = 8.sp
            )
        }
    }
}

@Composable
private fun PositionPill(code: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.22f))
            .border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(
            text = code,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
    }
}

@Composable
private fun MiniStat(label: String, value: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = value.toString(),
            fontSize = 10.sp,
            fontFamily = MonoFont,
            fontWeight = FontWeight.ExtraBold,
            color = when {
                value >= 88 -> CatCasualViolet
                value >= 80 -> SuccessGreen
                value >= 72 -> CatPuzzleCyan
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
    }
}
