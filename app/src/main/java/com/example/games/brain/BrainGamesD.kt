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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameRuntime
import com.example.ui.components.ArcadeDPad
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.random.Random

// =========================================================================
// 76. HIGHER OR LOWER BLITZ
// =========================================================================
@Composable
fun HigherLowerGame(runtime: GameRuntime) {
    var current by remember { mutableIntStateOf(Random.nextInt(15, 86)) }
    var streak by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }

    LaunchedEffect(streak, lives) {
        runtime.onStatusText("Streak: $streak • Lives: $lives • Will the next number (1–99) be Higher or Lower?")
    }

    fun guess(higher: Boolean) {
        if (runtime.isPaused) return
        var next = Random.nextInt(1, 100)
        while (next == current) next = Random.nextInt(1, 100)
        val ok = if (higher) next > current else next < current
        current = next
        if (ok) {
            streak++
            score += 20 + streak * 5
            runtime.onScoreChange(score)
        } else {
            streak = 0
            lives--
            if (lives <= 0) runtime.onGameOver(score, "Next number was $next! Final score: $score")
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(2.dp, CatBrainMint),
            modifier = Modifier.size(180.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("$current", fontFamily = MonoFont, fontSize = 64.sp, fontWeight = FontWeight.ExtraBold, color = CatBrainMint)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { guess(false) }, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f).height(60.dp)) {
                Text("▼ LOWER", fontWeight = FontWeight.Bold)
            }
            Button(onClick = { guess(true) }, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f).height(60.dp)) {
                Text("▲ HIGHER", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// =========================================================================
// 77. FLANKER ARROWS (Direction Reflex — Follow ONLY the Center Arrow)
// =========================================================================
private val ARROWS = listOf("▲", "▶", "▼", "◀")

@Composable
fun DirectionReflexGame(runtime: GameRuntime) {
    var centerDir by remember { mutableIntStateOf(Random.nextInt(4)) }
    var flankDir by remember { mutableIntStateOf((centerDir + 2) % 4) }
    var timeLeft by remember { mutableIntStateOf(30) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }

    LaunchedEffect(runtime.isPaused) {
        while (timeLeft > 0) {
            delay(1000L)
            if (!runtime.isPaused) {
                timeLeft--
                runtime.onStatusText("Follow ONLY the CENTER arrow! • ${timeLeft}s left • Streak ${streak}x")
                if (timeLeft <= 0) {
                    if (score >= 160) runtime.onVictory(score, "Laser focus! Score: $score")
                    else runtime.onGameOver(score, "Time up! Score: $score")
                }
            }
        }
    }

    fun answer(dir: Int) {
        if (runtime.isPaused || timeLeft <= 0) return
        if (dir == centerDir) {
            streak++
            score += 15 + streak * 2
            runtime.onScoreChange(score)
        } else {
            streak = 0
            score = (score - 10).coerceAtLeast(0)
            runtime.onScoreChange(score)
        }
        centerDir = Random.nextInt(4)
        flankDir = if (Random.nextFloat() < 0.75f) (centerDir + Random.nextInt(1, 4)) % 4 else centerDir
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
            modifier = Modifier.fillMaxWidth().height(120.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val f = ARROWS[flankDir]
                val c = ARROWS[centerDir]
                listOf(f, f, c, f, f).forEachIndexed { i, glyph ->
                    Text(
                        text = glyph,
                        fontSize = if (i == 2) 44.sp else 32.sp,
                        color = if (i == 2) CatBrainMint else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        ArcadeDPad(
            onUp = { answer(0) },
            onRight = { answer(1) },
            onDown = { answer(2) },
            onLeft = { answer(3) },
            accent = CatBrainMint
        )
    }
}

// =========================================================================
// 78. SCHULTE TABLE 1–25 (Peripheral Vision Focus Speed Table)
// =========================================================================
@Composable
fun SchulteTableGame(runtime: GameRuntime) {
    val gridN = if (runtime.difficulty == 1) 4 else 5
    val total = gridN * gridN
    val numbers = remember(runtime.resetSignal, total) { (1..total).shuffled() }
    var nextNum by remember(numbers) { mutableIntStateOf(1) }
    var elapsedMs by remember(numbers) { mutableLongStateOf(0L) }

    LaunchedEffect(runtime.isPaused, nextNum) {
        while (nextNum <= total) {
            delay(100L)
            if (!runtime.isPaused) {
                elapsedMs += 100L
                runtime.onStatusText("Find #$nextNum/$total • Time: ${String.format("%.1f", elapsedMs / 1000f)}s")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 350.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0 until gridN) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until gridN) {
                        val v = numbers[r * gridN + c]
                        val done = v < nextNum
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (done) SuccessGreen.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(1.dp, if (done) SuccessGreen else CatBrainMint.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable(enabled = !done && !runtime.isPaused) {
                                    if (v == nextNum) {
                                        nextNum++
                                        val sc = (nextNum - 1) * 10
                                        runtime.onScoreChange(sc)
                                        if (nextNum > total) {
                                            val secs = (elapsedMs / 1000f).coerceAtLeast(1f)
                                            val speedBonus = ((50f - secs) * 6f).toInt().coerceAtLeast(20)
                                            runtime.onVictory(sc + speedBonus, "Cleared 1–$total in ${String.format("%.1f", secs)}s!")
                                        }
                                    }
                                }
                        ) {
                            Text(
                                text = "$v",
                                fontFamily = MonoFont,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (done) SuccessGreen else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 79. MIRROR SYMMETRY (Reflect Left Half Across Axis)
// =========================================================================
@Composable
fun MirrorSymmetryGame(runtime: GameRuntime) {
    val rows = 6
    val halfCols = 3
    var stage by remember { mutableIntStateOf(1) }
    val leftPattern = remember(stage, runtime.resetSignal) {
        val count = (5 + stage + runtime.difficulty).coerceAtMost(rows * halfCols - 3)
        (0 until rows * halfCols).shuffled().take(count).toSet()
    }
    var rightSelected by remember(leftPattern) { mutableStateOf<Set<Int>>(emptySet()) }
    var score by remember { mutableIntStateOf(0) }

    val expectedRight = remember(leftPattern) {
        leftPattern.map { idx ->
            val r = idx / halfCols
            val c = idx % halfCols
            r * halfCols + (halfCols - 1 - c)
        }.toSet()
    }

    LaunchedEffect(rightSelected, stage) {
        runtime.onStatusText("Mural #$stage (Endless) • Mirror the glowing Left motif onto the Right half!")
        if (rightSelected == expectedRight) {
            score += 60 + stage * 10
            runtime.onScoreChange(score)
            stage++
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Left Reference Half
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f).fillMaxHeight()) {
            for (r in 0 until rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until halfCols) {
                        val on = (r * halfCols + c) in leftPattern
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (on) CatPuzzleCyan else Color(0xFF141B30))
                        )
                    }
                }
            }
        }
        // Mirror Axis
        Box(Modifier.width(4.dp).fillMaxHeight().clip(RoundedCornerShape(99.dp)).background(CatStrategyGold))
        // Right Interactive Half
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f).fillMaxHeight()) {
            for (r in 0 until rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until halfCols) {
                        val idx = r * halfCols + c
                        val on = idx in rightSelected
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (on) CatBrainMint else MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable(enabled = !runtime.isPaused) {
                                    rightSelected = if (on) rightSelected - idx else rightSelected + idx
                                }
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// 80. LOGIC SPRINT (Timed Deductive True/False)
// =========================================================================
private data class LogicStmt(val text: String, val isTrue: Boolean)

private fun genLogicStmt(diff: Int): LogicStmt {
    return when (Random.nextInt(5)) {
        0 -> {
            val a = Random.nextInt(4, 15 * diff); val b = Random.nextInt(4, 15 * diff)
            val truth = Random.nextBoolean()
            val shown = if (truth) a + b else a + b + listOf(-2, -1, 1, 2).random()
            LogicStmt("$a + $b = $shown", truth)
        }
        1 -> {
            val a = Random.nextInt(2, 12); val b = Random.nextInt(2, 12)
            val truth = Random.nextBoolean()
            val shown = if (truth) a * b else a * b + listOf(-3, -1, 2, 4).random()
            LogicStmt("$a × $b = $shown", truth)
        }
        2 -> {
            val a = Random.nextInt(10, 90); val b = Random.nextInt(10, 90)
            LogicStmt("$a > $b", a > b)
        }
        3 -> {
            val n = Random.nextInt(4, 40)
            val askEven = Random.nextBoolean()
            if (askEven) LogicStmt("$n is an EVEN number", n % 2 == 0)
            else LogicStmt("$n is divisible by 3", n % 3 == 0)
        }
        else -> {
            val facts = listOf(
                LogicStmt("A hexagon has 6 sides", true),
                LogicStmt("A triangle's angles sum to 180°", true),
                LogicStmt("9 is a prime number", false),
                LogicStmt("17 is a prime number", true),
                LogicStmt("2⁵ equals 64", false),
                LogicStmt("2⁵ equals 32", true),
                LogicStmt("Zero is greater than −5", true),
                LogicStmt("−12 is greater than −4", false)
            )
            facts.random()
        }
    }
}

@Composable
fun LogicTrueFalseGame(runtime: GameRuntime) {
    var stmt by remember { mutableStateOf(genLogicStmt(runtime.difficulty)) }
    var timeLeft by remember { mutableIntStateOf(30) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }

    LaunchedEffect(runtime.isPaused) {
        while (timeLeft > 0) {
            delay(1000L)
            if (!runtime.isPaused) {
                timeLeft--
                runtime.onStatusText("Time: ${timeLeft}s • Streak: ${streak}x • Judge TRUE or FALSE fast!")
                if (timeLeft <= 0) {
                    if (score >= 160) runtime.onVictory(score, "Rapid deduction complete! Score: $score")
                    else runtime.onGameOver(score, "Time up! Score: $score")
                }
            }
        }
    }

    fun pick(choice: Boolean) {
        if (runtime.isPaused || timeLeft <= 0) return
        if (choice == stmt.isTrue) {
            streak++
            score += 18 + streak * 3
            runtime.onScoreChange(score)
        } else {
            streak = 0
            timeLeft = (timeLeft - 2).coerceAtLeast(1)
        }
        stmt = genLogicStmt(runtime.difficulty)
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
            modifier = Modifier.fillMaxWidth().height(150.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stmt.text,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { pick(false) },
                colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).height(62.dp)
            ) { Text("FALSE", fontWeight = FontWeight.ExtraBold, color = Color.White) }

            Button(
                onClick = { pick(true) },
                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).height(62.dp)
            ) { Text("TRUE", fontWeight = FontWeight.ExtraBold, color = Color.Black) }
        }
    }
}
