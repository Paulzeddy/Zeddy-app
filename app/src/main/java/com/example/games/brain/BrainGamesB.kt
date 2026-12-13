package com.example.games.brain

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameRuntime
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.random.Random

// =========================================================================
// 66. SIMON PULSE (4-Quadrant Sequence Repeater)
// =========================================================================
@Composable
fun SimonSaysGame(runtime: GameRuntime) {
    val pads = listOf(CatBrainMint, CatArcadeCoral, CatStrategyGold, CatPuzzleCyan)
    var chain by remember { mutableStateOf(listOf(Random.nextInt(4))) }
    var litPad by remember { mutableIntStateOf(-1) }
    var playingDemo by remember { mutableStateOf(true) }
    var userStep by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }

    LaunchedEffect(chain, runtime.isPaused) {
        playingDemo = true
        userStep = 0
        runtime.onStatusText("Watch Simon's ${chain.size}-step sequence...")
        delay(450L)
        val stepMs = (480L - runtime.difficulty * 80L - chain.size * 15L).coerceAtLeast(210L)
        for (p in chain) {
            litPad = p
            delay(stepMs)
            litPad = -1
            delay(140L)
        }
        playingDemo = false
        runtime.onStatusText("Your turn! Repeat ${chain.size} pads")
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 330.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0..1) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0..1) {
                        val idx = r * 2 + c
                        val isLit = litPad == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(24.dp))
                                .background(pads[idx].copy(alpha = if (isLit) 1f else 0.34f))
                                .border(2.dp, if (isLit) Color.White else pads[idx], RoundedCornerShape(24.dp))
                                .clickable(enabled = !playingDemo && !runtime.isPaused) {
                                    if (chain[userStep] == idx) {
                                        userStep++
                                        if (userStep == chain.size) {
                                            score += chain.size * 20
                                            runtime.onScoreChange(score)
                                            chain = chain + Random.nextInt(4)
                                        }
                                    } else {
                                        runtime.onGameOver(score, "Missed on step ${userStep + 1} of length ${chain.size}!")
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// 67. FAST TAP BURST (10-Second Hyper Speed Challenge)
// =========================================================================
@Composable
fun FastTapGame(runtime: GameRuntime) {
    var started by remember { mutableStateOf(false) }
    var timeMs by remember { mutableIntStateOf(10000) }
    var taps by remember { mutableIntStateOf(0) }
    var targetSlot by remember { mutableIntStateOf(0) }
    val targetGoal = 45 + runtime.difficulty * 12

    LaunchedEffect(started, runtime.isPaused) {
        if (started) {
            while (timeMs > 0) {
                delay(50L)
                if (!runtime.isPaused) {
                    timeMs = (timeMs - 50).coerceAtLeast(0)
                    val secElapsed = ((10000 - timeMs) / 1000f).coerceAtLeast(0.1f)
                    val tps = String.format("%.1f", taps / secElapsed)
                    runtime.onStatusText("Time: ${String.format("%.1f", timeMs / 1000f)}s • Speed: $tps TPS • Goal: $targetGoal")
                }
            }
            val finalScore = taps * 4
            if (taps >= targetGoal) runtime.onVictory(finalScore + 60, "Blazing speed! $taps taps (${taps / 10f} TPS)!")
            else runtime.onGameOver(finalScore, "$taps taps in 10s! Goal was $targetGoal.")
        }
    }

    LaunchedEffect(Unit) { runtime.onStatusText("Tap the glowing Emerald orb as fast as possible for 10s!") }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Text(
            text = "$taps",
            fontFamily = MonoFont,
            fontSize = 56.sp,
            fontWeight = FontWeight.ExtraBold,
            color = CatBrainMint
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(190.dp)
                .clip(CircleShape)
                .background(CatBrainMint.copy(alpha = if (targetSlot % 2 == 0) 0.9f else 0.72f))
                .border(4.dp, Color.White, CircleShape)
                .clickable(enabled = !runtime.isPaused && timeMs > 0) {
                    if (!started) started = true
                    taps++
                    targetSlot++
                    runtime.onScoreChange(taps * 4)
                }
        ) {
            Text(
                text = if (!started) "TAP TO\nSTART!" else "TAP!",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.Black,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

// =========================================================================
// 68. SPATIAL SEQUENCE MEMORY (3x3 Lit Path Repeater)
// =========================================================================
@Composable
fun SequenceMemoryGame(runtime: GameRuntime) {
    var seq by remember { mutableStateOf(listOf(Random.nextInt(9), Random.nextInt(9))) }
    var activeTile by remember { mutableIntStateOf(-1) }
    var showing by remember { mutableStateOf(true) }
    var step by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }

    LaunchedEffect(seq, runtime.isPaused) {
        showing = true
        step = 0
        runtime.onStatusText("Memorize the ${seq.size}-tile path...")
        delay(400L)
        for (idx in seq) {
            activeTile = idx
            delay((500L - runtime.difficulty * 80L).coerceAtLeast(240L))
            activeTile = -1
            delay(140L)
        }
        showing = false
        runtime.onStatusText("Replay the ${seq.size}-tile sequence!")
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 330.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0..2) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0..2) {
                        val idx = r * 3 + c
                        val lit = activeTile == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (lit) CatBrainMint else MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(1.5.dp, if (lit) Color.White else CatBrainMint.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                                .clickable(enabled = !showing && !runtime.isPaused) {
                                    if (seq[step] == idx) {
                                        step++
                                        if (step == seq.size) {
                                            score += seq.size * 20
                                            runtime.onScoreChange(score)
                                            seq = seq + Random.nextInt(9)
                                        }
                                    } else {
                                        runtime.onGameOver(score, "Sequence broken at length ${seq.size}!")
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// 69. MENTAL ARITHMETIC SPRINT
// =========================================================================
private data class MathPrompt(val text: String, val answer: Int, val choices: List<Int>)

private fun genMathPrompt(diff: Int): MathPrompt {
    val max = 10 + diff * 12
    val op = Random.nextInt(if (diff == 1) 3 else 4)
    val (txt, ans) = when (op) {
        0 -> { val a = Random.nextInt(2, max); val b = Random.nextInt(2, max); "$a + $b" to (a + b) }
        1 -> { val a = Random.nextInt(5, max); val b = Random.nextInt(1, a); "$a − $b" to (a - b) }
        2 -> { val a = Random.nextInt(2, 6 + diff * 3); val b = Random.nextInt(2, 9); "$a × $b" to (a * b) }
        else -> { val b = Random.nextInt(2, 10); val ans = Random.nextInt(2, 10); "${b * ans} ÷ $b" to ans }
    }
    val opts = mutableSetOf(ans)
    while (opts.size < 4) opts.add((ans + Random.nextInt(-8, 9)).coerceAtLeast(0))
    return MathPrompt(txt, ans, opts.shuffled())
}

@Composable
fun MentalMathGame(runtime: GameRuntime) {
    var prompt by remember { mutableStateOf(genMathPrompt(runtime.difficulty)) }
    var timeLeft by remember { mutableIntStateOf(35) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }

    LaunchedEffect(runtime.isPaused) {
        while (timeLeft > 0) {
            delay(1000L)
            if (!runtime.isPaused) {
                timeLeft--
                runtime.onStatusText("Time: ${timeLeft}s • Streak: ${streak}x")
                if (timeLeft <= 0) {
                    if (score >= 160) runtime.onVictory(score, "Mental math sprint mastered!")
                    else runtime.onGameOver(score, "Time up! Score: $score")
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.5.dp, CatBrainMint.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().height(130.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(prompt.text, fontFamily = MonoFont, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, color = CatBrainMint)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().widthIn(max = 320.dp)) {
            prompt.choices.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { ch ->
                        Button(
                            onClick = {
                                if (runtime.isPaused || timeLeft <= 0) return@Button
                                if (ch == prompt.answer) {
                                    streak++
                                    score += 15 + streak * 3
                                    runtime.onScoreChange(score)
                                } else {
                                    streak = 0
                                    timeLeft = (timeLeft - 2).coerceAtLeast(1)
                                }
                                prompt = genMathPrompt(runtime.difficulty)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(58.dp)
                        ) { Text("$ch", fontFamily = MonoFont, fontSize = 20.sp) }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 70. VISUAL GRID MEMORY (Simultaneous Cluster Recall)
// =========================================================================
@Composable
fun VisualMemoryGame(runtime: GameRuntime) {
    val gridN = if (runtime.difficulty == 3) 5 else 4
    var round by remember { mutableIntStateOf(1) }
    val tileCount = (2 + runtime.difficulty + round).coerceAtMost(gridN * gridN - 2)
    val targets = remember(round, runtime.resetSignal) {
        (0 until gridN * gridN).shuffled().take(tileCount).toSet()
    }
    var showing by remember(targets) { mutableStateOf(true) }
    var picked by remember(targets) { mutableStateOf<Set<Int>>(emptySet()) }
    var lives by remember { mutableIntStateOf(3) }
    var score by remember { mutableIntStateOf(0) }

    LaunchedEffect(targets, runtime.isPaused) {
        showing = true
        runtime.onStatusText("Round $round (Endless) • Memorize $tileCount glowing tiles!")
        delay((1200L - round * 20L).coerceAtLeast(650L))
        showing = false
        runtime.onStatusText("Round $round • Tap all $tileCount tiles • Lives: $lives")
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 340.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0 until gridN) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until gridN) {
                        val idx = r * gridN + c
                        val lit = (showing && idx in targets) || (idx in picked && idx in targets)
                        val wrong = idx in picked && idx !in targets
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        lit -> CatBrainMint
                                        wrong -> DangerRed
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                )
                                .clickable(enabled = !showing && idx !in picked && !runtime.isPaused) {
                                    picked = picked + idx
                                    if (idx !in targets) {
                                        lives--
                                        if (lives <= 0) runtime.onGameOver(score, "Reached Endless Round $round ($tileCount tiles)!")
                                    } else if (targets.all { it in picked }) {
                                        score += tileCount * 25
                                        runtime.onScoreChange(score)
                                        round++
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}
