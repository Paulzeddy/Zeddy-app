package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val startX: Float,
    val startY: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val spinSpeed: Float,
    val color: Color,
    val isCircle: Boolean
)

/**
 * Full-overlay neon confetti particle celebration triggered on stage clears and new personal records.
 */
@Composable
fun ConfettiBurstOverlay(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    if (triggerKey <= 0) return

    val progress = remember(triggerKey) { Animatable(0f) }
    val particles = remember(triggerKey) {
        val rng = Random(triggerKey * 9973 + 17)
        val palette = listOf(
            CatPuzzleCyan,
            CatArcadeCoral,
            CatStrategyGold,
            CatBrainMint,
            CatCasualViolet,
            Color.White
        )
        List(64) {
            val angle = rng.nextDouble(-PI * 0.92, -PI * 0.08)
            val speed = rng.nextFloat() * 0.85f + 0.35f
            ConfettiParticle(
                startX = 0.25f + rng.nextFloat() * 0.50f,
                startY = 0.28f + rng.nextFloat() * 0.14f,
                vx = (cos(angle) * speed).toFloat(),
                vy = (sin(angle) * speed).toFloat() - 0.15f,
                size = 8f + rng.nextFloat() * 10f,
                spinSpeed = (rng.nextFloat() - 0.5f) * 720f,
                color = palette[rng.nextInt(palette.size)],
                isCircle = rng.nextBoolean()
            )
        }
    }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1650, easing = LinearEasing)
        )
    }

    val t = progress.value
    if (t >= 1f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val alpha = ((1f - t) * 1.4f).coerceIn(0f, 1f)
        val gravity = 1.45f
        for (p in particles) {
            val x = (p.startX + p.vx * t) * size.width
            val y = (p.startY + p.vy * t + 0.5f * gravity * t * t) * size.height
            if (y < -40f || y > size.height + 40f) continue
            val col = p.color.copy(alpha = alpha)
            if (p.isCircle) {
                drawCircle(color = col, radius = p.size * 0.55f, center = Offset(x, y))
            } else {
                rotate(degrees = p.spinSpeed * t, pivot = Offset(x, y)) {
                    drawRect(
                        color = col,
                        topLeft = Offset(x - p.size * 0.6f, y - p.size * 0.35f),
                        size = Size(p.size * 1.2f, p.size * 0.7f)
                    )
                }
            }
        }
    }
}

/**
 * Pulsing gold pill shown when the player beats their all-time best score in the active game.
 */
@Composable
fun NewHighScoreBadge(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "best_pulse")
    val scale by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "best_scale"
    )
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = CatStrategyGold,
        modifier = modifier.scale(scale)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = ArcadeMidnight,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "NEW BEST!",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = ArcadeMidnight
            )
        }
    }
}

/**
 * Snappy, tap-to-skip animated brand intro shown once on cold app launch.
 */
@Composable
fun ArcadeSplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val logoScale = remember { Animatable(0.72f) }
    val overlayAlpha = remember { Animatable(1f) }
    var dismissed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        logoScale.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        delay(650)
        if (!dismissed) {
            overlayAlpha.animateTo(0f, animationSpec = tween(260))
            onFinished()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(overlayAlpha.value)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF090D1C), Color(0xFF101936), Color(0xFF090D1C))
                )
            )
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                dismissed = true
                onFinished()
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .padding(32.dp)
                .scale(logoScale.value)
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(CatPuzzleCyan.copy(alpha = 0.25f), CatCasualViolet.copy(alpha = 0.28f))
                        )
                    )
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_arcade_emblem),
                    contentDescription = "Jean Paul Zeddy's Game logo",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(22.dp))
                )
            }

            Text(
                text = "JEAN PAUL ZEDDY'S GAME",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = CatPuzzleCyan.copy(alpha = 0.18f)
            ) {
                Text(
                    text = "105 ENDLESS OFFLINE GAMES",
                    style = MaterialTheme.typography.labelSmall,
                    color = CatPuzzleCyan,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}
