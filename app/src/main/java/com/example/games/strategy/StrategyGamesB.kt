package com.example.games.strategy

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
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

// =========================================================================
// 46. BASTION TOWER DEFENSE
// =========================================================================
private data class TdEnemy(val id: Int, val pathIndex: Float, val hp: Int, val maxHp: Int)
private data class TdTower(val r: Int, val c: Int, val kind: Int) // 1=Laser, 2=Frost

@Composable
fun TowerDefenseGame(runtime: GameRuntime) {
    val path = remember {
        listOf(
            0 to 0, 0 to 1, 0 to 2, 1 to 2, 2 to 2, 2 to 1, 2 to 0,
            3 to 0, 4 to 0, 4 to 1, 4 to 2, 4 to 3, 4 to 4, 3 to 4, 2 to 4, 1 to 4, 1 to 5, 2 to 5, 3 to 5, 4 to 5, 5 to 5
        )
    }
    val pathSet = remember(path) { path.toSet() }
    var towers by remember { mutableStateOf<List<TdTower>>(emptyList()) }
    var enemies by remember { mutableStateOf<List<TdEnemy>>(emptyList()) }
    var gold by remember { mutableIntStateOf(120) }
    var baseHp by remember { mutableIntStateOf(10) }
    var wave by remember { mutableIntStateOf(1) }
    var score by remember { mutableIntStateOf(0) }
    var buildKind by remember { mutableIntStateOf(1) } // 1=Laser(50g), 2=Frost(70g)
    var running by remember { mutableStateOf(true) }

    LaunchedEffect(runtime.isPaused, running) {
        var tick = 0
        var nextId = 1
        while (running) {
            delay(180L)
            if (runtime.isPaused) continue
            tick++
            if (tick % 8 == 0 && enemies.size < 4 + wave * 2) {
                val hp = 3 + wave * 2 + runtime.difficulty
                enemies = enemies + TdEnemy(nextId++, 0f, hp, hp)
            }
            // Towers fire at enemies in range
            val dmgMap = mutableMapOf<Int, Int>()
            val slowSet = mutableSetOf<Int>()
            towers.forEach { t ->
                val target = enemies.firstOrNull { e ->
                    val pos = path[e.pathIndex.toInt().coerceIn(0, path.lastIndex)]
                    hypot((pos.first - t.r).toDouble(), (pos.second - t.c).toDouble()) <= 2.3
                }
                if (target != null) {
                    dmgMap[target.id] = (dmgMap[target.id] ?: 0) + (if (t.kind == 1) 2 else 1)
                    if (t.kind == 2) slowSet.add(target.id)
                }
            }
            val survivors = mutableListOf<TdEnemy>()
            for (e in enemies) {
                val nhp = e.hp - (dmgMap[e.id] ?: 0)
                if (nhp <= 0) {
                    gold += 18
                    score += 25
                    runtime.onScoreChange(score)
                } else {
                    val step = if (e.id in slowSet) 0.18f else (0.34f + runtime.difficulty * 0.05f)
                    val nextIdx = e.pathIndex + step
                    if (nextIdx >= path.lastIndex) {
                        baseHp--
                    } else {
                        survivors.add(e.copy(pathIndex = nextIdx, hp = nhp))
                    }
                }
            }
            enemies = survivors
            wave = 1 + score / 150
            runtime.onStatusText("Gold: $gold • Base HP: $baseHp • Wave $wave (Endless) • Tap dark tiles to build")
            if (baseHp <= 0) {
                running = false
                runtime.onGameOver(score, "Bastion stood strong until Wave $wave!")
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = buildKind == 1, onClick = { buildKind = 1 }, label = { Text("Laser Turret (50g)") })
            FilterChip(selected = buildKind == 2, onClick = { buildKind = 2 }, label = { Text("Frost Tower (70g)") })
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 350.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0A0F20))
                .padding(6.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxSize()) {
                for (r in 0 until 6) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until 6) {
                            val isPath = (r to c) in pathSet
                            val tower = towers.firstOrNull { it.r == r && it.c == c }
                            val enemyHere = enemies.firstOrNull { path[it.pathIndex.toInt().coerceIn(0, path.lastIndex)] == (r to c) }
                            val isBase = r == 5 && c == 5
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isBase -> SuccessGreen.copy(alpha = 0.4f)
                                            isPath -> Color(0xFF28324F)
                                            tower != null -> if (tower.kind == 1) CatStrategyGold.copy(alpha = 0.35f) else CatPuzzleCyan.copy(alpha = 0.35f)
                                            else -> Color(0xFF141B30)
                                        }
                                    )
                                    .clickable(enabled = !isPath && tower == null && !runtime.isPaused) {
                                        val cost = if (buildKind == 1) 50 else 70
                                        if (gold >= cost) {
                                            gold -= cost
                                            towers = towers + TdTower(r, c, buildKind)
                                        }
                                    }
                            ) {
                                when {
                                    enemyHere != null -> Box(
                                        Modifier.size(22.dp).clip(CircleShape).background(CatArcadeCoral),
                                        contentAlignment = Alignment.Center
                                    ) { Text("${enemyHere.hp}", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold) }
                                    tower != null -> Text(if (tower.kind == 1) "▲" else "❄", fontSize = 20.sp, color = if (tower.kind == 1) CatStrategyGold else CatPuzzleCyan)
                                    isBase -> Text("★", color = SuccessGreen, fontSize = 20.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 47. MASTERMIND CODE BREAKER
// =========================================================================
private val MM_COLORS = listOf(CatArcadeCoral, CatPuzzleCyan, CatStrategyGold, CatBrainMint, CatCasualViolet, Color.White)

@Composable
fun MastermindGame(runtime: GameRuntime) {
    val secret = remember(runtime.resetSignal) { List(4) { Random.nextInt(MM_COLORS.size) } }
    var history by remember(secret) { mutableStateOf<List<Triple<List<Int>, Int, Int>>>(emptyList()) }
    var draft by remember(secret) { mutableStateOf(listOf(0, 1, 2, 3)) }
    var activeSlot by remember(secret) { mutableIntStateOf(0) }

    fun evaluate(guess: List<Int>): Pair<Int, Int> {
        var exact = 0
        val remS = mutableListOf<Int>()
        val remG = mutableListOf<Int>()
        for (i in 0..3) {
            if (guess[i] == secret[i]) exact++
            else { remS.add(secret[i]); remG.add(guess[i]) }
        }
        var misplaced = 0
        for (g in remG) {
            val idx = remS.indexOf(g)
            if (idx >= 0) { misplaced++; remS.removeAt(idx) }
        }
        return exact to misplaced
    }

    LaunchedEffect(Unit) { runtime.onStatusText("Crack the 4-color code in 8 guesses! Green=Exact, Gold=Misplaced") }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            history.takeLast(8).forEachIndexed { idx, (guess, exact, misplaced) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("#${idx + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        guess.forEach { c -> Box(Modifier.size(26.dp).clip(CircleShape).background(MM_COLORS[c])) }
                    }
                    Text("●$exact  ○$misplaced", style = MaterialTheme.typography.labelMedium, color = SuccessGreen)
                }
            }
            if (history.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Pick 4 colors below & tap SUBMIT", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Draft slots
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            draft.forEachIndexed { idx, c ->
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(MM_COLORS[c])
                        .border(if (activeSlot == idx) 3.dp else 1.dp, Color.White, CircleShape)
                        .clickable { activeSlot = idx }
                )
            }
            Button(onClick = {
                if (runtime.isPaused) return@Button
                val (ex, mis) = evaluate(draft)
                val nextHist = history + Triple(draft, ex, mis)
                history = nextHist
                val sc = ex * 35 + mis * 15
                runtime.onScoreChange(sc)
                runtime.onStatusText("Guess ${nextHist.size}/8 • Exact: $ex, Wrong spot: $mis")
                if (ex == 4) {
                    runtime.onVictory(160 + (9 - nextHist.size) * 30, "Code cracked in ${nextHist.size} guesses!")
                } else if (nextHist.size >= 8) {
                    runtime.onGameOver(sc, "Out of guesses! Better luck next run.")
                }
            }) { Text("SUBMIT") }
        }

        Spacer(Modifier.height(8.dp))

        // Palette
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MM_COLORS.forEachIndexed { idx, col ->
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(col)
                        .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                        .clickable {
                            val next = draft.toMutableList()
                            next[activeSlot] = idx
                            draft = next
                            activeSlot = (activeSlot + 1) % 4
                        }
                )
            }
        }
    }
}

// =========================================================================
// 48. LIGHTS OUT (Guaranteed Solvable 5x5 Toggle Matrix)
// =========================================================================
@Composable
fun LightsOutGame(runtime: GameRuntime) {
    fun toggle(b: List<Boolean>, idx: Int): List<Boolean> {
        val next = b.toMutableList()
        val r = idx / 5; val c = idx % 5
        listOf(r to c, r - 1 to c, r + 1 to c, r to c - 1, r to c + 1).forEach { (nr, nc) ->
            if (nr in 0..4 && nc in 0..4) next[nr * 5 + nc] = !next[nr * 5 + nc]
        }
        return next
    }

    var board by remember(runtime.resetSignal, runtime.difficulty) {
        var b = List(25) { false }
        repeat(4 + runtime.difficulty * 3) { b = toggle(b, Random.nextInt(25)) }
        if (b.none { it }) b = toggle(b, 12)
        mutableStateOf(b)
    }
    var moves by remember { mutableIntStateOf(0) }

    LaunchedEffect(board) {
        val lit = board.count { it }
        val score = ((25 - lit) * 10 - moves).coerceAtLeast(0)
        runtime.onScoreChange(score)
        runtime.onStatusText("Lights remaining: $lit • Moves: $moves")
        if (lit == 0) {
            runtime.onVictory(220 + (40 - moves).coerceAtLeast(0) * 4, "All lights extinguished in $moves moves!")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 350.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0 until 5) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until 5) {
                        val idx = r * 5 + c
                        val on = board[idx]
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (on) CatStrategyGold else Color(0xFF1A223A))
                                .border(1.5.dp, if (on) Color.White else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .clickable(enabled = !runtime.isPaused) {
                                    board = toggle(board, idx)
                                    moves++
                                }
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// 49. NIM STONES (Mathematical Pile Take-Away vs Nim-Sum AI)
// =========================================================================
@Composable
fun NimGame(runtime: GameRuntime) {
    var piles by remember { mutableStateOf(listOf(1, 3, 5, 7)) }
    var playerTurn by remember { mutableStateOf(true) }
    var score by remember { mutableIntStateOf(0) }

    LaunchedEffect(playerTurn) {
        if (!playerTurn && piles.sum() > 0) {
            runtime.onStatusText("AI thinking...")
            delay(450L)
            val xorSum = piles.reduce { acc, i -> acc xor i }
            val next = piles.toMutableList()
            if (xorSum != 0 && runtime.difficulty >= 2) {
                val idx = next.indexOfFirst { (it xor xorSum) < it }
                if (idx >= 0) next[idx] = next[idx] xor xorSum
            } else {
                val nonEmpty = next.indices.filter { next[it] > 0 }
                val idx = nonEmpty.random()
                next[idx] = (next[idx] - Random.nextInt(1, next[idx] + 1)).coerceAtLeast(0)
            }
            piles = next
            if (next.sum() == 0) {
                runtime.onGameOver(score, "AI took the final stone!")
            } else {
                playerTurn = true
                runtime.onStatusText("Your Turn • Take 1, 2, or 3 stones from any row (Last stone wins!)")
            }
        }
    }

    LaunchedEffect(Unit) { runtime.onStatusText("Last stone wins! Tap Take buttons beside any row") }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        piles.forEachIndexed { rowIdx, count ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, CatStrategyGold.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Row ${rowIdx + 1} ($count left)", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1, 2, 3, count).distinct().filter { it in 1..count }.forEach { take ->
                                FilledTonalButton(
                                    onClick = {
                                        if (!playerTurn || runtime.isPaused) return@FilledTonalButton
                                        val next = piles.toMutableList()
                                        next[rowIdx] = count - take
                                        piles = next
                                        score += take * 15
                                        runtime.onScoreChange(score)
                                        if (next.sum() == 0) {
                                            runtime.onVictory(score + 160, "You claimed the final stone!")
                                        } else {
                                            playerTurn = false
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("-$take") }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(count) {
                            Box(Modifier.size(22.dp).clip(CircleShape).background(CatStrategyGold))
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 50. PEG SOLITAIRE (Classic 7x7 Cross Board)
// =========================================================================
private fun validPegHole(r: Int, c: Int): Boolean =
    (r in 2..4) || (c in 2..4)

@Composable
fun PegSolitaireGame(runtime: GameRuntime) {
    var pegs by remember {
        mutableStateOf(
            (0..6).flatMap { r -> (0..6).filter { c -> validPegHole(r, c) && !(r == 3 && c == 3) }.map { r * 7 + it } }.toSet()
        )
    }
    var selected by remember { mutableIntStateOf(-1) }

    fun validJumps(from: Int): List<Pair<Int, Int>> { // to, over
        if (from !in pegs) return emptyList()
        val r = from / 7; val c = from % 7
        return listOf(-2 to 0, 2 to 0, 0 to -2, 0 to 2).mapNotNull { (dr, dc) ->
            val nr = r + dr; val nc = c + dc
            val mr = r + dr / 2; val mc = c + dc / 2
            val to = nr * 7 + nc; val mid = mr * 7 + mc
            if (nr in 0..6 && nc in 0..6 && validPegHole(nr, nc) && to !in pegs && mid in pegs) to to mid else null
        }
    }

    LaunchedEffect(pegs) {
        val removed = 32 - pegs.size
        val score = removed * 10
        runtime.onScoreChange(score)
        runtime.onStatusText("Pegs remaining: ${pegs.size} • Jump pegs orthogonally to remove")
        val anyJump = pegs.any { validJumps(it).isNotEmpty() }
        if (pegs.size == 1) {
            runtime.onVictory(score + 300, "Genius! Only 1 peg remains!")
        } else if (!anyJump) {
            if (pegs.size <= 4) runtime.onVictory(score + 100, "Strong finish with ${pegs.size} pegs left!")
            else runtime.onGameOver(score, "No jumps remaining (${pegs.size} pegs left).")
        }
    }

    val jumps = remember(pegs, selected) { validJumps(selected).associateBy { it.first } }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 350.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0 until 7) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until 7) {
                        val idx = r * 7 + c
                        val playable = validPegHole(r, c)
                        val hasPeg = idx in pegs
                        val isSel = selected == idx
                        val jumpOver = jumps[idx]?.second
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    when {
                                        !playable -> Color.Transparent
                                        jumpOver != null -> SuccessGreen.copy(alpha = 0.4f)
                                        else -> Color(0xFF141B30)
                                    }
                                )
                                .clickable(enabled = playable && !runtime.isPaused) {
                                    if (jumpOver != null && selected >= 0) {
                                        pegs = (pegs - selected - jumpOver) + idx
                                        selected = -1
                                    } else if (hasPeg) {
                                        selected = idx
                                    } else selected = -1
                                }
                        ) {
                            if (hasPeg) {
                                Box(
                                    Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (isSel) CatPuzzleCyan else CatStrategyGold)
                                        .border(2.dp, Color.White.copy(alpha = if (isSel) 1f else 0.4f), CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
