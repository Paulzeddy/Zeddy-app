package com.example.games.casual

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameRuntime
import com.example.ui.components.ArcadeDPad
import com.example.ui.theme.*
import kotlin.random.Random

// =========================================================================
// 81. WATER SORT (Multi-Flask Layered Liquid Sorter)
// =========================================================================
internal val SORT_COLORS = listOf(CatPuzzleCyan, CatArcadeCoral, CatStrategyGold, CatBrainMint, CatCasualViolet, Color(0xFF3B82F6))

@Composable
fun WaterSortGame(runtime: GameRuntime) {
    val colorCount = 3 + runtime.difficulty // 4, 5, 6 colors
    val tubeCount = colorCount + 2
    var tubes by remember(runtime.resetSignal, colorCount) {
        val pool = (0 until colorCount).flatMap { c -> List(4) { c } }.shuffled()
        val init = (0 until colorCount).map { i -> pool.subList(i * 4, i * 4 + 4) } + listOf(emptyList(), emptyList())
        mutableStateOf(init)
    }
    var selected by remember { mutableIntStateOf(-1) }
    var moves by remember { mutableIntStateOf(0) }

    fun isSolved(t: List<List<Int>>): Boolean =
        t.all { it.isEmpty() || (it.size == 4 && it.distinct().size == 1) }

    LaunchedEffect(tubes, moves) {
        val completed = tubes.count { it.size == 4 && it.distinct().size == 1 }
        val score = completed * 50 + (40 - moves).coerceAtLeast(0) * 3
        runtime.onScoreChange(score)
        runtime.onStatusText("Sorted flasks: $completed/$colorCount • Moves: $moves")
        if (isSolved(tubes)) {
            runtime.onVictory(score + 120, "All $colorCount liquid colors sorted in $moves pours!")
        }
    }

    fun tapTube(idx: Int) {
        if (runtime.isPaused) return
        if (selected < 0) {
            if (tubes[idx].isNotEmpty()) selected = idx
            return
        }
        if (selected == idx) {
            selected = -1; return
        }
        val from = tubes[selected].toMutableList()
        val to = tubes[idx].toMutableList()
        if (from.isNotEmpty() && to.size < 4) {
            val topColor = from.last()
            if (to.isEmpty() || to.last() == topColor) {
                while (from.isNotEmpty() && from.last() == topColor && to.size < 4) {
                    to.add(from.removeAt(from.lastIndex))
                }
                val next = tubes.toMutableList()
                next[selected] = from
                next[idx] = to
                tubes = next
                moves++
            }
        }
        selected = -1
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tubes.forEachIndexed { idx, layers ->
            val isSel = selected == idx
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom),
                modifier = Modifier
                    .width(46.dp)
                    .height(190.dp)
                    .offset(y = if (isSel) (-14).dp else 0.dp)
                    .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp, topStart = 6.dp, topEnd = 6.dp))
                    .background(Color(0xFF12182D))
                    .border(2.dp, if (isSel) Color.White else CatCasualViolet.copy(alpha = 0.55f), RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp, topStart = 6.dp, topEnd = 6.dp))
                    .clickable { tapTube(idx) }
                    .padding(4.dp)
            ) {
                layers.reversed().forEach { c ->
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(SORT_COLORS[c % SORT_COLORS.size])
                    )
                }
            }
        }
    }
}

// =========================================================================
// 82. BALL SORT (Single-Orb Tube Organizer with Undo)
// =========================================================================
@Composable
fun BallSortGame(runtime: GameRuntime) {
    val colorCount = 3 + runtime.difficulty
    var tubes by remember(runtime.resetSignal, colorCount) {
        val pool = (0 until colorCount).flatMap { c -> List(4) { c } }.shuffled()
        mutableStateOf((0 until colorCount).map { i -> pool.subList(i * 4, i * 4 + 4) } + listOf(emptyList(), emptyList()))
    }
    var history by remember(runtime.resetSignal, colorCount) { mutableStateOf<List<List<List<Int>>>>(emptyList()) }
    var selected by remember { mutableIntStateOf(-1) }
    var moves by remember { mutableIntStateOf(0) }

    LaunchedEffect(tubes, moves) {
        val pure = tubes.count { it.size == 4 && it.distinct().size == 1 }
        val score = pure * 50 + (45 - moves).coerceAtLeast(0) * 2
        runtime.onScoreChange(score)
        runtime.onStatusText("Sorted tubes: $pure/$colorCount • Tap tube to move top orb")
        if (pure == colorCount) {
            runtime.onVictory(score + 120, "All glowing orbs neatly sorted in $moves moves!")
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            tubes.forEachIndexed { idx, stack ->
                val isSel = selected == idx
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(46.dp)
                        .height(194.dp)
                        .offset(y = if (isSel) (-12).dp else 0.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF11172B))
                        .border(2.dp, if (isSel) Color.White else CatPuzzleCyan.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                        .clickable(enabled = !runtime.isPaused) {
                            if (selected < 0) {
                                if (stack.isNotEmpty()) selected = idx
                            } else if (selected == idx) {
                                selected = -1
                            } else {
                                val from = tubes[selected]
                                val to = tubes[idx]
                                if (from.isNotEmpty() && to.size < 4 && (to.isEmpty() || to.last() == from.last())) {
                                    history = history + listOf(tubes)
                                    val next = tubes.map { it.toMutableList() }
                                    val ball = next[selected].removeAt(next[selected].lastIndex)
                                    next[idx].add(ball)
                                    tubes = next
                                    moves++
                                }
                                selected = -1
                            }
                        }
                        .padding(vertical = 8.dp)
                ) {
                    stack.reversed().forEach { c ->
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(SORT_COLORS[c % SORT_COLORS.size])
                                .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = {
                if (history.isNotEmpty()) {
                    tubes = history.last()
                    history = history.dropLast(1)
                    selected = -1
                }
            },
            enabled = history.isNotEmpty()
        ) { Text("Undo Last Move") }
    }
}

// =========================================================================
// 83. PARKING JAM (6x6 Rush-Hour Sliding Car Puzzle)
// =========================================================================
private data class ParkCar(val id: Int, val r: Int, val c: Int, val len: Int, val horizontal: Boolean, val color: Color, val isTarget: Boolean = false)

private fun parkingLevel(idx: Int): List<ParkCar> = when (idx % 3) {
    0 -> listOf(
        ParkCar(0, 2, 0, 2, true, DangerRed, true),
        ParkCar(1, 0, 2, 3, false, CatPuzzleCyan),
        ParkCar(2, 1, 4, 3, false, CatStrategyGold),
        ParkCar(3, 4, 2, 2, true, CatBrainMint),
        ParkCar(4, 0, 0, 2, false, CatCasualViolet),
        ParkCar(5, 5, 0, 3, true, Color(0xFF38BDF8))
    )
    1 -> listOf(
        ParkCar(0, 2, 1, 2, true, DangerRed, true),
        ParkCar(1, 0, 3, 3, false, CatPuzzleCyan),
        ParkCar(2, 1, 5, 3, false, CatStrategyGold),
        ParkCar(3, 3, 2, 3, true, CatBrainMint),
        ParkCar(4, 0, 0, 3, false, CatCasualViolet),
        ParkCar(5, 4, 1, 2, false, Color(0xFF38BDF8))
    )
    else -> listOf(
        ParkCar(0, 2, 0, 2, true, DangerRed, true),
        ParkCar(1, 1, 2, 3, false, CatPuzzleCyan),
        ParkCar(2, 0, 4, 3, false, CatStrategyGold),
        ParkCar(3, 4, 1, 3, true, CatBrainMint),
        ParkCar(4, 3, 4, 2, true, CatCasualViolet),
        ParkCar(5, 0, 0, 2, true, Color(0xFF38BDF8))
    )
}

@Composable
fun ParkingJamGame(runtime: GameRuntime) {
    var cars by remember(runtime.resetSignal, runtime.difficulty, runtime.stage) {
        mutableStateOf(parkingLevel(runtime.stage - 1 + runtime.resetSignal + runtime.difficulty - 1))
    }
    var selectedId by remember { mutableIntStateOf(0) }
    var moves by remember { mutableIntStateOf(0) }

    fun occupiedByOther(ignoreId: Int): Set<Pair<Int, Int>> = buildSet {
        cars.filter { it.id != ignoreId }.forEach { car ->
            for (k in 0 until car.len) {
                add(if (car.horizontal) car.r to (car.c + k) else (car.r + k) to car.c)
            }
        }
    }

    fun slideSelected(delta: Int) {
        if (runtime.isPaused) return
        val car = cars.firstOrNull { it.id == selectedId } ?: return
        val occ = occupiedByOther(car.id)
        val nr = if (car.horizontal) car.r else car.r + delta
        val nc = if (car.horizontal) car.c + delta else car.c
        val cells = (0 until car.len).map { k -> if (car.horizontal) nr to (nc + k) else (nr + k) to nc }
        if (cells.all { (r, c) -> r in 0..5 && c in 0..5 && (r to c) !in occ }) {
            cars = cars.map { if (it.id == car.id) it.copy(r = nr, c = nc) else it }
            moves++
            runtime.onScoreChange((180 - moves * 4).coerceAtLeast(20))
            if (car.isTarget && nc + car.len == 6) {
                runtime.onVictory((260 - moves * 4).coerceAtLeast(100), "Red Racer escaped in $moves slides!")
            }
        }
    }

    LaunchedEffect(moves) { runtime.onStatusText("Moves: $moves • Slide cars to free the RED car out the right EXIT →") }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 330.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF111629))
                .border(2.dp, CatCasualViolet.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                .padding(6.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxSize()) {
                for (r in 0 until 6) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until 6) {
                            val carHere = cars.firstOrNull { car ->
                                (0 until car.len).any { k ->
                                    (if (car.horizontal) car.r to (car.c + k) else (car.r + k) to car.c) == (r to c)
                                }
                            }
                            val isExit = r == 2 && c == 5 && carHere == null
                            val isSel = carHere != null && carHere.id == selectedId
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(carHere?.color ?: if (isExit) SuccessGreen.copy(alpha = 0.25f) else Color(0xFF19213A))
                                    .border(if (isSel) 2.5.dp else 0.dp, if (isSel) Color.White else Color.Transparent, RoundedCornerShape(8.dp))
                                    .clickable(enabled = carHere != null) { if (carHere != null) selectedId = carHere.id }
                            ) {
                                if (isExit) Text("→", color = SuccessGreen, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }

        val selCar = cars.firstOrNull { it.id == selectedId }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { slideSelected(-1) },
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text(if (selCar?.horizontal == true) "◀ SLIDE LEFT" else "▲ SLIDE UP") }
            Button(
                onClick = { slideSelected(1) },
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text(if (selCar?.horizontal == true) "SLIDE RIGHT ▶" else "SLIDE DOWN ▼") }
        }
    }
}

// =========================================================================
// 84. COLOR FILL ROLLER (Amaze-Style Wall-to-Wall Paint Maze)
// =========================================================================
private val ROLLER_MAPS = listOf(
    listOf("#######", "#.....#", "#.##..#", "#.....#", "#..##.#", "#.....#", "#######"),
    listOf("#######", "#...#.#", "#.#...#", "#...#.#", "#.#...#", "#.....#", "#######"),
    listOf("#######", "#..#..#", "#.....#", "##...##", "#.....#", "#..#..#", "#######")
)

@Composable
fun ColorFillRollerGame(runtime: GameRuntime) {
    val map = remember(runtime.resetSignal, runtime.difficulty, runtime.stage) {
        val raw = ROLLER_MAPS[(runtime.stage - 1 + runtime.resetSignal + runtime.difficulty - 1) % ROLLER_MAPS.size]
        val flipH = ((runtime.stage / ROLLER_MAPS.size) % 2) == 1
        val flipV = ((runtime.stage / (ROLLER_MAPS.size * 2)) % 2) == 1
        val horiz = if (flipH) raw.map { it.reversed() } else raw
        if (flipV) horiz.reversed() else horiz
    }
    val h = map.size; val w = map[0].length
    val floors = remember(map) { (0 until h).flatMap { r -> (0 until w).filter { c -> map[r][c] == '.' }.map { r to it } }.toSet() }
    val startCell = remember(floors) { floors.first() }
    var roller by remember(map) { mutableStateOf(startCell) }
    var painted by remember(map) { mutableStateOf(setOf(startCell)) }
    var moves by remember(map) { mutableIntStateOf(0) }

    fun slide(dr: Int, dc: Int) {
        if (runtime.isPaused) return
        var r = roller.first; var c = roller.second
        val trail = painted.toMutableSet()
        var moved = false
        while (true) {
            val nr = r + dr; val nc = c + dc
            if ((nr to nc) in floors) {
                r = nr; c = nc; trail.add(r to c); moved = true
            } else break
        }
        if (moved) {
            roller = r to c
            painted = trail
            moves++
            val sc = painted.size * 8
            runtime.onScoreChange(sc)
            runtime.onStatusText("Painted ${painted.size}/${floors.size} tiles • Slides: $moves")
            if (painted.size >= floors.size) {
                runtime.onVictory(sc + (40 - moves).coerceAtLeast(10) * 5, "Entire floor painted in $moves sweeps!")
            }
        }
    }

    LaunchedEffect(Unit) { runtime.onStatusText("Slide wall-to-wall to paint every single tile!") }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 320.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0E1326))
                .padding(6.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxSize()) {
                for (r in 0 until h) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until w) {
                            val pos = r to c
                            val isFloor = pos in floors
                            val isPainted = pos in painted
                            val isRoller = pos == roller
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when {
                                            !isFloor -> Color(0xFF283250)
                                            isPainted -> CatCasualViolet
                                            else -> Color(0xFF141B30)
                                        }
                                    )
                            ) {
                                if (isRoller) Box(Modifier.size(20.dp).clip(CircleShape).background(Color.White))
                            }
                        }
                    }
                }
            }
        }

        ArcadeDPad(
            onUp = { slide(-1, 0) },
            onDown = { slide(1, 0) },
            onLeft = { slide(0, -1) },
            onRight = { slide(0, 1) },
            accent = CatCasualViolet
        )
    }
}

// =========================================================================
// 85. DRAW ONE LINE (Eulerian Single-Stroke Graph Puzzle)
// =========================================================================
private data class EulerGraph(val name: String, val verts: List<Pair<Float, Float>>, val edges: List<Pair<Int, Int>>)

private val EULER_GRAPHS = listOf(
    EulerGraph(
        "Neon Envelope",
        listOf(0.5f to 0.14f, 0.2f to 0.42f, 0.8f to 0.42f, 0.2f to 0.84f, 0.8f to 0.84f),
        listOf(0 to 1, 0 to 2, 1 to 2, 1 to 3, 2 to 4, 3 to 4, 1 to 4, 2 to 3)
    ),
    EulerGraph(
        "Twin Diamonds",
        listOf(0.5f to 0.12f, 0.2f to 0.35f, 0.8f to 0.35f, 0.5f to 0.55f, 0.2f to 0.78f, 0.8f to 0.78f, 0.5f to 0.92f),
        listOf(0 to 1, 0 to 2, 1 to 3, 2 to 3, 3 to 4, 3 to 5, 4 to 6, 5 to 6, 1 to 4, 2 to 5)
    ),
    EulerGraph(
        "Prism Bowtie",
        listOf(0.18f to 0.22f, 0.82f to 0.22f, 0.5f to 0.5f, 0.18f to 0.78f, 0.82f to 0.78f),
        listOf(0 to 1, 0 to 2, 1 to 2, 2 to 3, 2 to 4, 3 to 4, 0 to 3, 1 to 4)
    )
)

@Composable
fun DrawOneLineGame(runtime: GameRuntime) {
    val graph = remember(runtime.resetSignal, runtime.difficulty, runtime.stage) {
        val base = EULER_GRAPHS[(runtime.stage - 1 + runtime.resetSignal + runtime.difficulty - 1) % EULER_GRAPHS.size]
        val flipY = ((runtime.stage / EULER_GRAPHS.size) % 2) == 1
        val flipX = ((runtime.stage / (EULER_GRAPHS.size * 2)) % 2) == 1
        if (!flipX && !flipY) base else base.copy(
            verts = base.verts.map { (x, y) ->
                (if (flipX) 1f - x else x) to (if (flipY) 1f - y else y)
            }
        )
    }
    var currentNode by remember(graph) { mutableIntStateOf(-1) }
    var tracedEdges by remember(graph) { mutableStateOf<Set<Pair<Int, Int>>>(emptySet()) }

    fun normEdge(a: Int, b: Int) = if (a < b) a to b else b to a
    val allNormEdges = remember(graph) { graph.edges.map { normEdge(it.first, it.second) }.toSet() }

    LaunchedEffect(tracedEdges) {
        val score = tracedEdges.size * 25
        runtime.onScoreChange(score)
        runtime.onStatusText("Edges traced: ${tracedEdges.size}/${allNormEdges.size} • Tap connected nodes in one stroke!")
        if (tracedEdges.size == allNormEdges.size) {
            runtime.onVictory(score + 120, "\"${graph.name}\" traced in one continuous stroke!")
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 350.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0A0F22))
                .border(1.5.dp, CatCasualViolet.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
        ) {
            val w = maxWidth; val h = maxHeight
            Canvas(modifier = Modifier.fillMaxSize()) {
                allNormEdges.forEach { e ->
                    val done = e in tracedEdges
                    drawLine(
                        color = if (done) CatCasualViolet else Color.White.copy(alpha = 0.22f),
                        start = Offset(graph.verts[e.first].first * size.width, graph.verts[e.first].second * size.height),
                        end = Offset(graph.verts[e.second].first * size.width, graph.verts[e.second].second * size.height),
                        strokeWidth = if (done) 12f else 6f,
                        cap = StrokeCap.Round
                    )
                }
            }

            graph.verts.forEachIndexed { idx, (fx, fy) ->
                val isCur = currentNode == idx
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset(w * fx - 24.dp, h * fy - 24.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isCur) CatPuzzleCyan else Color(0xFF212B4A))
                        .border(2.5.dp, if (isCur) Color.White else CatCasualViolet, CircleShape)
                        .clickable(enabled = !runtime.isPaused) {
                            if (currentNode < 0) {
                                currentNode = idx
                            } else if (currentNode != idx) {
                                val edge = normEdge(currentNode, idx)
                                if (edge in allNormEdges && edge !in tracedEdges) {
                                    tracedEdges = tracedEdges + edge
                                    currentNode = idx
                                }
                            }
                        }
                ) {
                    Text("${idx + 1}", fontWeight = FontWeight.Bold, color = if (isCur) Color.Black else Color.White)
                }
            }
        }

        OutlinedButton(onClick = { currentNode = -1; tracedEdges = emptySet() }) { Text("Clear Stroke") }
    }
}
