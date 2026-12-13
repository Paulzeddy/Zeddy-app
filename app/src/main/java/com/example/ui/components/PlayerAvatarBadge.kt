package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.*

data class PlayerAvatarOption(
    val index: Int,
    val title: String,
    val unlockLevel: Int,
    val icon: ImageVector?,
    val gradientStart: Color,
    val gradientEnd: Color
)

object PlayerAvatars {
    val options: List<PlayerAvatarOption> = listOf(
        PlayerAvatarOption(0, "Neon Ace", 1, null, CatPuzzleCyan, CatCasualViolet),
        PlayerAvatarOption(1, "Cyber Rocket", 1, Icons.Rounded.RocketLaunch, Color(0xFF00D4FF), Color(0xFF0284C7)),
        PlayerAvatarOption(2, "Blaze Knight", 1, Icons.Rounded.LocalFireDepartment, Color(0xFFFF3D71), Color(0xFFF59E0B)),
        PlayerAvatarOption(3, "Brain Pulse", 2, Icons.Rounded.Psychology, Color(0xFF00E096), Color(0xFF0891B2)),
        PlayerAvatarOption(4, "Star Crown", 3, Icons.Rounded.WorkspacePremium, Color(0xFFFFB020), Color(0xFFEA580C)),
        PlayerAvatarOption(5, "Cosmic Bolt", 5, Icons.Rounded.Bolt, Color(0xFFA855F7), Color(0xFFEC4899)),
        PlayerAvatarOption(6, "Diamond Pro", 8, Icons.Rounded.Diamond, Color(0xFF38BDF8), Color(0xFF6366F1)),
        PlayerAvatarOption(7, "Arcade Legend", 12, Icons.Rounded.EmojiEvents, Color(0xFFFDE047), Color(0xFFFF3D71))
    )

    fun byIndex(index: Int): PlayerAvatarOption =
        options.getOrElse(index) { options.first() }
}

@Composable
fun PlayerAvatarBadge(
    avatarIndex: Int,
    size: Dp = 46.dp,
    borderColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val option = PlayerAvatars.byIndex(avatarIndex)
    val ringModifier = if (borderColor != null) {
        Modifier.border(BorderStroke(2.dp, borderColor), CircleShape)
    } else {
        Modifier.border(BorderStroke(1.5.dp, option.gradientStart.copy(alpha = 0.65f)), CircleShape)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(option.gradientStart, option.gradientEnd))
            )
            .then(ringModifier),
        contentAlignment = Alignment.Center
    ) {
        if (option.icon == null) {
            Image(
                painter = painterResource(id = R.drawable.img_player_avatar_1797179923707),
                contentDescription = option.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = option.icon,
                contentDescription = option.title,
                tint = Color.White,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}
