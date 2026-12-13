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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameRuntime
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.random.Random

// =========================================================================
// 61. MEMORY MATCH (Icon Pair Flipping)
// =========================================================================
private val MEMORY_ICONS = listOf("★", "◆", "▲", "●", "✦", "♛", "⚡", "❄", "☀", "☾")

@Composable
fun MemoryMatchGame(runtime: GameRuntime) {
    val pairCount = when (runtime.difficulty) { 1 -> 6; 2 -> 8; else -> 10 }
    val cols = 4
    val rows = (pairCount * 2) / cols
    val deck = remember(runtime.resetSignal, pairCount) {
        (0 until pairCount).flatMap { listOf(it, it) }.shuffled()
    }
    var matched by remember(deck) { mutableStateOf<Set<Int>>(emptySet()) }
    var flipped by remember(deck) { mutableStateOf<List<Int>>(emptyList()) }
    var moves by remember(deck) { mutableIntStateOf(0) }
    var score by remember(deck) { mutableIntStateOf(0) }

    LaunchedEffect(flipped) {
        if (flipped.size == 2) {
            moves++
            val a = flipped[0]; val b = flipped[1]
            if (deck[a] == deck[b]) {
                matched = matched + a + b
                score += 35
                runtime.onScoreChange(score)
                flipped = emptyList()
                if (matched.size == deck.size) {
                    runtime.onVictory(score + (40 - moves).coerceAtLeast(10) * 5, "Matched all $pairCount pairs in $moves flips!")
                }
            } else {
                delay(550L)
                flipped = emptyList()
            }
        }
    }

    LaunchedEffect(matched, moves) {
        runtime.onStatusText("Pairs: ${matched.size / 2}/$pairCount • Flips: $moves")
    }

    Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 350.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (r in 0 until rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                for (c in 0 until cols) {
                    val idx = r * cols + c
                    val faceUp = idx in matched || idx in flipped
                    val sym = MEMORY_ICONS[deck[idx] % MEMORY_ICONS.size]
                    val col = listOf(CatPuzzleCyan, CatArcadeCoral, CatStrategyGold, CatBrainMint, CatCasualViolet)[deck[idx] % 5]
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    idx in matched -> SuccessGreen.copy(alpha = 0.28f)
                                    faceUp -> col.copy(alpha = 0.35f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            )
                            .border(1.5.dp, if (faceUp) col else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                            .clickable(enabled = !faceUp && flipped.size < 2 && !runtime.isPaused) {
                                flipped = flipped + idx
                            }
                    ) {
                        Text(
                            text = if (faceUp) sym else "?",
                            fontSize = if (faceUp) 28.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (faceUp) col else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// 62. NUMBER MEMORY (Expanding Digit Sequence Recall)
// =========================================================================
@Composable
fun NumberMemoryGame(runtime: GameRuntime) {
    var level by remember { mutableIntStateOf(2 + runtime.difficulty) }
    var target by remember(level, runtime.resetSignal) {
        mutableStateOf((1..level).map { Random.nextInt(10) }.joinToString(""))
    }
    var showing by remember(target) { mutableStateOf(true) }
    var input by remember(target) { mutableStateOf("") }
    var score by remember { mutableIntStateOf(0) }

    LaunchedEffect(target, runtime.isPaused) {
        showing = true
        runtime.onStatusText("Memorize this $level-digit number!")
        delay((1100L + level * 260L - runtime.difficulty * 150L).coerceAtLeast(900L))
        showing = false
        runtime.onStatusText("Now type the $level digits from memory!")
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.5.dp, CatBrainMint.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().height(130.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = if (showing) target else input.ifEmpty { "• ".repeat(level).trim() },
                    fontFamily = MonoFont,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (showing) CatBrainMint else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Numeric Keypad
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().widthIn(max = 310.dp)) {
            listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("⌫", "0", "OK")).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { key ->
                        Button(
                            onClick = {
                                if (showing || runtime.isPaused) return@Button
                                when (key) {
                                    "⌫" -> if (input.isNotEmpty()) input = input.dropLast(1)
                                    "OK" -> {
                                        if (input == target) {
                                            score += level * 25
                                            runtime.onScoreChange(score)
                                            level++
                                        } else {
                                            runtime.onGameOver(score, "Reached $level digits! Expected $target")
                                        }
                                    }
                                    else -> if (input.length < level) input += key
                                }
                            },
                            enabled = !showing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(54.dp)
                        ) { Text(key, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 63. COLOR MEMORY (Swatch Sequence Reconstruction)
// =========================================================================
private val CM_SWATCHES = listOf(
    "Cyan" to CatPuzzleCyan,
    "Coral" to CatArcadeCoral,
    "Gold" to CatStrategyGold,
    "Mint" to CatBrainMint,
    "Violet" to CatCasualViolet
)

@Composable
fun ColorMemoryGame(runtime: GameRuntime) {
    var length by remember { mutableIntStateOf(2 + runtime.difficulty) }
    var sequence by remember(length, runtime.resetSignal) { mutableStateOf(List(length) { Random.nextInt(CM_SWATCHES.size) }) }
    var flashIdx by remember(sequence) { mutableIntStateOf(0) }
    var showing by remember(sequence) { mutableStateOf(true) }
    var entered by remember(sequence) { mutableStateOf<List<Int>>(emptyList()) }
    var score by remember { mutableIntStateOf(0) }

    LaunchedEffect(sequence, runtime.isPaused) {
        showing = true
        for (i in sequence.indices) {
            flashIdx = i
            runtime.onStatusText("Watch color ${i + 1}/$length...")
            delay((720L - runtime.difficulty * 100L).coerceAtLeast(360L))
        }
        showing = false
        runtime.onStatusText("Tap the $length colors in exact order!")
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        // Flash display
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(150.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(if (showing) CM_SWATCHES[sequence[flashIdx]].second else MaterialTheme.colorScheme.surfaceContainer)
                .border(2.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
        ) {
            Text(
                text = if (showing) CM_SWATCHES[sequence[flashIdx]].first else "${entered.size}/$length",
                style = MaterialTheme.typography.headlineSmall,
                color = if (showing) Color.Black else MaterialTheme.colorScheme.onSurface
            )
        }

        // Entered dots preview
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(length) { i ->
                val c = entered.getOrNull(i)
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (c != null) CM_SWATCHES[c].second else MaterialTheme.colorScheme.surfaceContainerHigh)
                )
            }
        }

        // Swatch buttons
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CM_SWATCHES.forEachIndexed { idx, (_, col) ->
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(col)
                        .border(2.dp, Color.White, CircleShape)
                        .clickable(enabled = !showing && !runtime.isPaused) {
                            val next = entered + idx
                            if (sequence[next.lastIndex] != idx) {
                                runtime.onGameOver(score, "Wrong color at position ${next.size}!")
                            } else {
                                entered = next
                                if (next.size == sequence.size) {
                                    score += length * 25
                                    runtime.onScoreChange(score)
                                    length++
                                }
                            }
                        }
                )
            }
        }
    }
}

// =========================================================================
// 64. PATTERN IQ (Mathematical & Rule Sequences)
// =========================================================================
private data class PatternQ(val seq: List<String>, val answer: String, val options: List<String>)

private fun makePatternQ(diff: Int): PatternQ {
    return when (Random.nextInt(5)) {
        0 -> { // Arithmetic
            val s = Random.nextInt(2, 12); val step = Random.nextInt(2, 5 + diff * 3)
            val ans = s + step * 4
            PatternQ((0..3).map { "${s + step * it}" }, "$ans", listOf(ans, ans + step, ans - 2, ans + 3).map { "$it" }.distinct().shuffled())
        }
        1 -> { // Geometric / Doubling
            val s = Random.nextInt(1, 4); val mul = if (diff == 1) 2 else Random.nextInt(2, 4)
            val vals = (0..4).map { k -> var v = s; repeat(k) { v *= mul }; v }
            val ans = vals[4]
            PatternQ(vals.take(4).map { "$it" }, "$ans", listOf(ans, ans + mul, ans - s, ans * 2).map { "$it" }.distinct().shuffled())
        }
        2 -> { // Fibonacci-like
            val a = Random.nextInt(1, 5); val b = Random.nextInt(2, 7)
            val c = a + b; val d = b + c; val ans = c + d
            PatternQ(listOf("$a", "$b", "$c", "$d"), "$ans", listOf(ans, ans + 2, ans - 1, d + b).map { "$it" }.distinct().shuffled())
        }
        3 -> { // Increasing differences
            val s = Random.nextInt(1, 8)
            val vals = listOf(s, s + 2, s + 5, s + 9)
            val ans = s + 14
            PatternQ(vals.map { "$it" }, "$ans", listOf(ans, ans - 1, ans + 2, ans - 2).map { "$it" }.distinct().shuffled())
        }
        else -> { // Squares
            val off = Random.nextInt(1, 5)
            val vals = (0..3).map { (it + off) * (it + off) }
            val ans = (4 + off) * (4 + off)
            PatternQ(vals.map { "$it" }, "$ans", listOf(ans, ans + 4, ans - 3, ans + 7).map { "$it" }.distinct().shuffled())
        }
    }
}

@Composable
fun PatternIQGame(runtime: GameRuntime) {
    var round by remember { mutableIntStateOf(1) }
    var q by remember(round, runtime.resetSignal) { mutableStateOf(makePatternQ(runtime.difficulty)) }
    var score by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }

    LaunchedEffect(round, lives) {
        runtime.onStatusText("Question $round/10 • Lives: $lives • Find the next value")
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            q.seq.forEach { item ->
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.size(58.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(item, fontFamily = MonoFont, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CatBrainMint.copy(alpha = 0.25f),
                border = BorderStroke(2.dp, CatBrainMint),
                modifier = Modifier.size(58.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("?", fontFamily = MonoFont, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = CatBrainMint)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().widthIn(max = 320.dp)) {
            q.options.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { opt ->
                        Button(
                            onClick = {
                                if (runtime.isPaused) return@Button
                                if (opt == q.answer) {
                                    score += 25 + runtime.difficulty * 5
                                    runtime.onScoreChange(score)
                                    if (round >= 10) runtime.onVictory(score + lives * 30, "All 10 IQ sequences cracked!")
                                    else round++
                                } else {
                                    lives--
                                    if (lives <= 0) runtime.onGameOver(score, "Out of lives on Q$round (Answer: ${q.answer})")
                                    else round++
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(56.dp)
                        ) { Text(opt, fontFamily = MonoFont, fontSize = 18.sp) }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 65. REACTION REFLEX TEST (5-Round Millisecond Precision)
// =========================================================================
@Composable
fun ReactionTestGame(runtime: GameRuntime) {
    // 0=waiting red, 1=GO green, 2=result
    var phase by remember { mutableIntStateOf(0) }
    var round by remember { mutableIntStateOf(1) }
    var goTime by remember { mutableLongStateOf(0L) }
    var times by remember { mutableStateOf<List<Long>>(emptyList()) }
    var msg by remember { mutableStateOf("Wait for GREEN...") }

    LaunchedEffect(round, phase, runtime.isPaused) {
        if (phase == 0 && !runtime.isPaused) {
            msg = "Round $round/5 • WAIT FOR GREEN..."
            runtime.onStatusText("Do not tap on Red — wait for Emerald Green!")
            delay(Random.nextLong(1400L, 3400L))
            if (phase == 0) {
                goTime = System.currentTimeMillis()
                phase = 1
                msg = "TAP NOW!"
            }
        }
    }

    val bg = when (phase) {
        0 -> DangerRed
        1 -> SuccessGreen
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(bg)
            .clickable(enabled = !runtime.isPaused) {
                when (phase) {
                    0 -> {
                        msg = "Too early! Restarting round..."
                        round = round // keeps waiting
                    }
                    1 -> {
                        val ms = (System.currentTimeMillis() - goTime).coerceAtLeast(60L)
                        val nextTimes = times + ms
                        times = nextTimes
                        val avg = nextTimes.average().toInt()
                        val score = ((600 - avg).coerceAtLeast(40))
                        runtime.onScoreChange(score)
                        msg = "${ms} ms! (Avg ${avg} ms)\nTap for next round"
                        if (nextTimes.size >= 5) {
                            runtime.onVictory(score, "5-round average reflex: $avg ms!")
                        } else {
                            phase = 2
                        }
                    }
                    2 -> {
                        round++
                        phase = 0
                    }
                }
            }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = msg,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                color = if (phase == 1) Color.Black else Color.White,
                modifier = Modifier.padding(24.dp)
            )
            if (times.isNotEmpty()) {
                Text(
                    text = times.joinToString(" • ") { "${it}ms" },
                    fontFamily = MonoFont,
                    color = if (phase == 1) Color.Black else Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }
}
