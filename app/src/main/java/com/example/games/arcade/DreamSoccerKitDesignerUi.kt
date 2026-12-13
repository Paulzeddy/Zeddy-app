package com.example.games.arcade

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.CatPuzzleCyan
import com.example.ui.theme.CatStrategyGold
import com.example.ui.theme.MonoFont
import com.example.ui.theme.SuccessGreen
import com.example.util.ArcadeSoundEngine

fun crestVectorForIndex(index: Int): ImageVector = when (index.coerceIn(0, 5)) {
    0 -> Icons.Rounded.Shield
    1 -> Icons.Rounded.WorkspacePremium
    2 -> Icons.Rounded.Star
    3 -> Icons.Rounded.Bolt
    4 -> Icons.Rounded.EmojiEvents
    else -> Icons.Rounded.LocalFireDepartment
}

@Composable
fun ClubCrestIcon(
    crestIndex: Int,
    primary: Color,
    trim: Color,
    sizeDp: Int = 38
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(primary.copy(alpha = 0.92f), trim.copy(alpha = 0.85f))
                )
            )
            .border(2.dp, CatStrategyGold.copy(alpha = 0.85f), CircleShape)
    ) {
        Icon(
            imageVector = crestVectorForIndex(crestIndex),
            contentDescription = "Club Crest",
            tint = Color.White,
            modifier = Modifier.size((sizeDp * 0.54f).dp)
        )
    }
}

@Composable
fun SoccerKitDesignerDialog(
    career: SoccerCareerState,
    onSaveKit: (primaryIdx: Int, trimIdx: Int, pattern: Int, crestIdx: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var primaryIdx by remember(career) { mutableIntStateOf(career.kitPrimaryIndex) }
    var trimIdx by remember(career) { mutableIntStateOf(career.kitTrimIndex) }
    var pattern by remember(career) { mutableIntStateOf(career.kitPattern) }
    var crestIdx by remember(career) { mutableIntStateOf(career.crestIconIndex) }

    val primaryColor = DreamSoccerCareer.kitPrimaryColors[primaryIdx.coerceIn(0, DreamSoccerCareer.kitPrimaryColors.lastIndex)]
    val trimColor = DreamSoccerCareer.kitTrimColors[trimIdx.coerceIn(0, DreamSoccerCareer.kitTrimColors.lastIndex)]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0C1429),
            border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .widthIn(max = 520.dp)
                .testTag("soccer_kit_designer_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClubCrestIcon(crestIdx, primaryColor, trimColor, sizeDp = 36)
                        Column {
                            Text(
                                text = "KIT & CREST STUDIO",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "${career.clubName} Official Home Strip",
                                style = MaterialTheme.typography.labelSmall,
                                color = CatPuzzleCyan
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                // Live Football Jersey & Shorts Preview
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0A1D1B),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Canvas(modifier = Modifier.size(width = 160.dp, height = 136.dp)) {
                            val w = size.width
                            val h = size.height

                            // Jersey Torso Path
                            val torso = Path().apply {
                                moveTo(w * 0.28f, h * 0.10f)
                                lineTo(w * 0.10f, h * 0.28f)
                                lineTo(w * 0.22f, h * 0.42f)
                                lineTo(w * 0.28f, h * 0.34f)
                                lineTo(w * 0.28f, h * 0.86f)
                                lineTo(w * 0.72f, h * 0.86f)
                                lineTo(w * 0.72f, h * 0.34f)
                                lineTo(w * 0.78f, h * 0.42f)
                                lineTo(w * 0.90f, h * 0.28f)
                                lineTo(w * 0.72f, h * 0.10f)
                                lineTo(w * 0.58f, h * 0.16f)
                                lineTo(w * 0.42f, h * 0.16f)
                                close()
                            }
                            drawPath(torso, primaryColor)

                            // Kit Pattern overlay inside torso box
                            when (pattern) {
                                1 -> { // Vertical Stripes
                                    for (s in 0..3) {
                                        val sx = w * (0.31f + s * 0.11f)
                                        drawRect(
                                            color = trimColor.copy(alpha = 0.82f),
                                            topLeft = Offset(sx, h * 0.16f),
                                            size = Size(w * 0.055f, h * 0.70f)
                                        )
                                    }
                                }
                                2 -> { // Diagonal Sash
                                    val sash = Path().apply {
                                        moveTo(w * 0.28f, h * 0.20f)
                                        lineTo(w * 0.40f, h * 0.16f)
                                        lineTo(w * 0.72f, h * 0.72f)
                                        lineTo(w * 0.72f, h * 0.86f)
                                        lineTo(w * 0.60f, h * 0.86f)
                                        lineTo(w * 0.28f, h * 0.32f)
                                        close()
                                    }
                                    drawPath(sash, trimColor.copy(alpha = 0.88f))
                                }
                                3 -> { // Horizontal Hoops
                                    for (r in 0..2) {
                                        val ry = h * (0.26f + r * 0.20f)
                                        drawRect(
                                            color = trimColor.copy(alpha = 0.82f),
                                            topLeft = Offset(w * 0.28f, ry),
                                            size = Size(w * 0.44f, h * 0.09f)
                                        )
                                    }
                                }
                            }

                            // Collar & Sleeve Trim Outline
                            drawPath(torso, trimColor, style = Stroke(width = 4.5f))
                            drawArc(
                                color = trimColor,
                                startAngle = 0f,
                                sweepAngle = 180f,
                                useCenter = false,
                                topLeft = Offset(w * 0.41f, h * 0.08f),
                                size = Size(w * 0.18f, h * 0.12f),
                                style = Stroke(width = 5f)
                            )
                        }

                        // Jersey Badge + #10 Overlay
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            ClubCrestIcon(crestIdx, primaryColor, trimColor, sizeDp = 24)
                            Text(
                                text = "10",
                                fontFamily = MonoFont,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                color = if (primaryColor == Color(0xFFF8FAFC)) Color(0xFF0F172A) else Color.White
                            )
                        }
                    }
                }

                // 1. Primary Jersey Color
                Text("PRIMARY JERSEY COLOR", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = CatPuzzleCyan)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DreamSoccerCareer.kitPrimaryColors.forEachIndexed { idx, col ->
                        val active = idx == primaryIdx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(if (active) 3.dp else 1.dp, if (active) Color.White else Color.White.copy(alpha = 0.25f), CircleShape)
                                .clickable {
                                    ArcadeSoundEngine.playTap()
                                    primaryIdx = idx
                                }
                                .testTag("kit_primary_$idx")
                        ) {
                            if (active) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = if (col == Color(0xFFF8FAFC) || col == Color(0xFFFFB020)) Color.Black else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // 2. Trim & Pattern Color
                Text("TRIM & PATTERN COLOR", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = CatStrategyGold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DreamSoccerCareer.kitTrimColors.forEachIndexed { idx, col ->
                        val active = idx == trimIdx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(if (active) 3.dp else 1.dp, if (active) CatStrategyGold else Color.White.copy(alpha = 0.25f), CircleShape)
                                .clickable {
                                    ArcadeSoundEngine.playTap()
                                    trimIdx = idx
                                }
                                .testTag("kit_trim_$idx")
                        ) {
                            if (active) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = if (col == Color.White || col == Color(0xFFFFC83D)) Color.Black else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // 3. Jersey Pattern
                Text("JERSEY PATTERN", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color.White.copy(alpha = 0.8f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DreamSoccerCareer.kitPatternNames.forEachIndexed { idx, label ->
                        val active = idx == pattern
                        Surface(
                            onClick = {
                                ArcadeSoundEngine.playTap()
                                pattern = idx
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) primaryColor else Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, if (active) primaryColor else Color.White.copy(alpha = 0.18f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .testTag("kit_pattern_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (active) Color.Black else Color.White
                                )
                            }
                        }
                    }
                }

                // 4. Club Crest Emblem
                Text("CLUB CREST EMBLEM", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color.White.copy(alpha = 0.8f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DreamSoccerCareer.crestIconNames.forEachIndexed { idx, name ->
                        val active = idx == crestIdx
                        Surface(
                            onClick = {
                                ArcadeSoundEngine.playTap()
                                crestIdx = idx
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) CatStrategyGold.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(if (active) 2.dp else 1.dp, if (active) CatStrategyGold else Color.White.copy(alpha = 0.15f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("kit_crest_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = crestVectorForIndex(idx),
                                    contentDescription = name,
                                    tint = if (active) CatStrategyGold else Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        ArcadeSoundEngine.playCashRegister()
                        onSaveKit(primaryIdx, trimIdx, pattern, crestIdx)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SuccessGreen,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("kit_designer_save")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("SAVE CLUB KIT & CREST", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
