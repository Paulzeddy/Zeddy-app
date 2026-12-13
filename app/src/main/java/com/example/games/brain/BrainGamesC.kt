package com.example.games.brain

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
// 71. STROOP COLOR TRAP (Tap INK color, ignore text word!)
// =========================================================================
private val STROOP_PAIRS = listOf(
    "RED" to DangerRed,
    "CYAN" to CatPuzzleCyan,
    "GOLD" to CatStrategyGold,
    "GREEN" to CatBrainMint
)

@Composable
fun StroopTestGame(runtime: GameRuntime) {
    var wordIdx by remember { mutableIntStateOf(Random.nextInt(4)) }
    var inkIdx by remember { mutableIntStateOf((wordIdx + Random.nextInt(1, 4)) % 4) }
    var timeLeft by remember { mutableIntStateOf(30) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }

    LaunchedEffect(runtime.isPaused) {
        while (timeLeft > 0) {
            delay(1000L)
            if (!runtime.isPaused) {
                timeLeft--
                runtime.onStatusText("Tap the INK COLOR (not the word!) • ${timeLeft}s left • Streak ${streak}x")
                if (timeLeft <= 0) {
                    if (score >= 160) runtime.onVictory(score, "Stroop reflex master! Score: $score")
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
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().height(140.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = STROOP_PAIRS[wordIdx].first,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = STROOP_PAIRS[inkIdx].second
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().widthIn(max = 320.dp)) {
            STROOP_PAIRS.chunked(2).forEachIndexed { rowIdx, pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEachIndexed { colIdx, (name, _) ->
                        val idx = rowIdx * 2 + colIdx
                        Button(
                            onClick = {
                                if (runtime.isPaused || timeLeft <= 0) return@Button
                                if (idx == inkIdx) {
                                    streak++
                                    score += 15 + streak * 2
                                    runtime.onScoreChange(score)
                                } else {
                                    streak = 0
                                    score = (score - 10).coerceAtLeast(0)
                                    runtime.onScoreChange(score)
                                }
                                wordIdx = Random.nextInt(4)
                                inkIdx = if (Random.nextFloat() < 0.78f) (wordIdx + Random.nextInt(1, 4)) % 4 else wordIdx
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(56.dp)
                        ) { Text(name, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 72. CHIMP NUMBER TEST (Hide-after-1 Ascending Recall)
// =========================================================================
@Composable
fun ChimpTestGame(runtime: GameRuntime) {
    var round by remember { mutableIntStateOf(1) }
    val count = (2 + runtime.difficulty + round).coerceAtMost(20)
    val positions = remember(round, runtime.resetSignal) {
        (0 until 25).shuffled().take(count)
    }
    var nextExpected by remember(positions) { mutableIntStateOf(1) }
    var hidden by remember(positions) { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }

    LaunchedEffect(nextExpected, count, round) {
        runtime.onStatusText("Round $round (Endless) • Tap 1 to $count in order!")
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 350.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0..4) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0..4) {
                        val idx = r * 5 + c
                        val num = positions.indexOf(idx) + 1 // 0 if absent, 1..count
                        val active = num >= nextExpected && num > 0
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        !active -> Color.Transparent
                                        hidden -> CatBrainMint.copy(alpha = 0.85f)
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                )
                                .border(1.5.dp, if (active) CatBrainMint else Color.Transparent, RoundedCornerShape(10.dp))
                                .clickable(enabled = active && !runtime.isPaused) {
                                    if (num == nextExpected) {
                                        if (num == 1) hidden = true
                                        if (num == count) {
                                            score += count * 25
                                            runtime.onScoreChange(score)
                                            round++
                                        } else {
                                            nextExpected++
                                        }
                                    } else {
                                        runtime.onGameOver(score, "Reached Round $round ($count numbers) — tapped #$num!")
                                    }
                                }
                        ) {
                            if (active && !hidden) {
                                Text("$num", fontFamily = MonoFont, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = CatBrainMint)
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 73. DUAL N-BACK (2-Back Working Memory)
// =========================================================================
@Composable
fun DualNBackGame(runtime: GameRuntime) {
    val nBack = 2
    val totalSteps = 16
    var history by remember { mutableStateOf<List<Int>>(emptyList()) }
    var activeCell by remember { mutableIntStateOf(-1) }
    var answeredThisStep by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }

    LaunchedEffect(runtime.isPaused, runtime.resetSignal) {
        val list = mutableListOf<Int>()
        for (step in 1..totalSteps) {
            while (runtime.isPaused) delay(100L)
            val next = if (list.size >= nBack && Random.nextFloat() < 0.38f) {
                list[list.size - nBack]
            } else Random.nextInt(9)
            list.add(next)
            history = list.toList()
            activeCell = next
            answeredThisStep = false
            runtime.onStatusText("Step $step/$totalSteps • Tap MATCH if square matches 2 steps ago!")
            delay((1550L - runtime.difficulty * 220L).coerceAtLeast(850L))
            activeCell = -1
            delay(320L)
        }
        if (score >= 100) runtime.onVictory(score + 60, "2-Back session complete! $hits accurate matches!")
        else runtime.onGameOver(score, "2-Back session complete! Score: $score")
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 310.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                for (r in 0..2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0..2) {
                            val idx = r * 3 + c
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (activeCell == idx) CatBrainMint else MaterialTheme.colorScheme.surfaceContainerHigh)
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                if (answeredThisStep || history.size <= nBack || runtime.isPaused) return@Button
                answeredThisStep = true
                val isMatch = history.last() == history[history.size - 1 - nBack]
                if (isMatch) {
                    hits++
                    score += 35
                } else {
                    score = (score - 15).coerceAtLeast(0)
                }
                runtime.onScoreChange(score)
            },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(58.dp)
        ) { Text("POSITION MATCH (2-BACK)", fontWeight = FontWeight.Bold) }
    }
}

// =========================================================================
// 74. ODD SHADE OUT (Subtle Color Discrimination)
// =========================================================================
@Composable
fun OddOneOutGame(runtime: GameRuntime) {
    var level by remember { mutableIntStateOf(1) }
    var timeLeft by remember { mutableIntStateOf(30) }
    var score by remember { mutableIntStateOf(0) }
    val gridN = (2 + (level / 2)).coerceIn(3, 6)

    val roundColors = remember(level, runtime.resetSignal) {
        val r = Random.nextFloat() * 0.55f + 0.2f
        val g = Random.nextFloat() * 0.55f + 0.2f
        val b = Random.nextFloat() * 0.55f + 0.2f
        val delta = (0.22f - level * 0.015f - runtime.difficulty * 0.02f).coerceAtLeast(0.055f)
        val base = Color(r, g, b)
        val odd = Color((r + delta).coerceAtMost(1f), (g + delta * 0.7f).coerceAtMost(1f), (b - delta * 0.5f).coerceAtLeast(0f))
        Triple(base, odd, Random.nextInt(gridN * gridN))
    }

    LaunchedEffect(runtime.isPaused) {
        while (timeLeft > 0) {
            delay(1000L)
            if (!runtime.isPaused) {
                timeLeft--
                runtime.onStatusText("Level $level • Time: ${timeLeft}s • Tap the slightly different shade!")
                if (timeLeft <= 0) {
                    if (score >= 150) runtime.onVictory(score, "Eagle eyes! Reached Level $level!")
                    else runtime.onGameOver(score, "Time up at Level $level!")
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 350.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0 until gridN) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until gridN) {
                        val idx = r * gridN + c
                        val isOdd = idx == roundColors.third
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isOdd) roundColors.second else roundColors.first)
                                .clickable(enabled = !runtime.isPaused && timeLeft > 0) {
                                    if (isOdd) {
                                        score += 20 + level * 2
                                        timeLeft = (timeLeft + 1).coerceAtMost(35)
                                        runtime.onScoreChange(score)
                                        level++
                                    } else {
                                        timeLeft = (timeLeft - 2).coerceAtLeast(1)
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
// 75. OPERATOR QUEST (Equation Balance)
// =========================================================================
private data class OpEq(val a: Int, val b: Int, val result: Int, val op: String)

private fun genOpEq(diff: Int): OpEq {
    return when (Random.nextInt(4)) {
        0 -> { val a = Random.nextInt(3, 15 * diff); val b = Random.nextInt(2, 15 * diff); OpEq(a, b, a + b, "+") }
        1 -> { val a = Random.nextInt(8, 20 * diff); val b = Random.nextInt(2, a - 1); OpEq(a, b, a - b, "−") }
        2 -> { val a = Random.nextInt(2, 10); val b = Random.nextInt(2, 10); OpEq(a, b, a * b, "×") }
        else -> { val b = Random.nextInt(2, 9); val res = Random.nextInt(2, 10); OpEq(b * res, b, res, "÷") }
    }
}

@Composable
fun EquationBalanceGame(runtime: GameRuntime) {
    var eq by remember { mutableStateOf(genOpEq(runtime.difficulty)) }
    var timeLeft by remember { mutableIntStateOf(30) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }

    LaunchedEffect(runtime.isPaused) {
        while (timeLeft > 0) {
            delay(1000L)
            if (!runtime.isPaused) {
                timeLeft--
                runtime.onStatusText("Time: ${timeLeft}s • Streak: ${streak}x • Pick the missing operator")
                if (timeLeft <= 0) {
                    if (score >= 160) runtime.onVictory(score, "Balanced equations with $score pts!")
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
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.5.dp, CatBrainMint.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().height(130.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "${eq.a}  ?  ${eq.b}  =  ${eq.result}",
                    fontFamily = MonoFont,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CatBrainMint
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("+", "−", "×", "÷").forEach { op ->
                Button(
                    onClick = {
                        if (runtime.isPaused || timeLeft <= 0) return@Button
                        val actual = when (op) {
                            "+" -> eq.a + eq.b
                            "−" -> eq.a - eq.b
                            "×" -> eq.a * eq.b
                            else -> if (eq.b != 0 && eq.a % eq.b == 0) eq.a / eq.b else -9999
                        }
                        if (actual == eq.result) {
                            streak++
                            score += 18 + streak * 2
                            runtime.onScoreChange(score)
                        } else {
                            streak = 0
                            timeLeft = (timeLeft - 2).coerceAtLeast(1)
                        }
                        eq = genOpEq(runtime.difficulty)
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(64.dp)
                ) { Text(op, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold) }
            }
        }
    }
}
