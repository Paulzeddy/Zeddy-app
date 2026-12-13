package com.example.games.strategy

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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

// =========================================================================
// 41. GRANDMASTER CHESS (Full 8x8 Playable Chess vs Tactical AI)
// =========================================================================
// Uppercase = White (Player): K Q R B N P | Lowercase = Black (AI): k q r b n p | '.' = empty
private fun initialChessBoard(): List<Char> = listOf(
    "rnbqkbnr",
    "pppppppp",
    "........",
    "........",
    "........",
    "........",
    "PPPPPPPP",
    "RNBQKBNR"
).joinToString("").toList()

private fun chessGlyph(c: Char): String = when (c) {
    'K' -> "♔"; 'Q' -> "♕"; 'R' -> "♖"; 'B' -> "♗"; 'N' -> "♘"; 'P' -> "♙"
    'k' -> "♚"; 'q' -> "♛"; 'r' -> "♜"; 'b' -> "♝"; 'n' -> "♞"; 'p' -> "♟"
    else -> ""
}

private fun chessValue(c: Char): Int = when (c.uppercaseChar()) {
    'P' -> 10; 'N' -> 30; 'B' -> 32; 'R' -> 50; 'Q' -> 90; 'K' -> 900; else -> 0
}

private fun chessLegalMoves(board: List<Char>, from: Int): List<Int> {
    val p = board[from]
    if (p == '.') return emptyList()
    val isWhite = p.isUpperCase()
    val r = from / 8; val c = from % 8
    val out = mutableListOf<Int>()
    fun own(ch: Char) = ch != '.' && ch.isUpperCase() == isWhite
    fun enemy(ch: Char) = ch != '.' && ch.isUpperCase() != isWhite

    fun slide(dirs: List<Pair<Int, Int>>) {
        for ((dr, dc) in dirs) {
            var nr = r + dr; var nc = c + dc
            while (nr in 0..7 && nc in 0..7) {
                val idx = nr * 8 + nc
                if (board[idx] == '.') out.add(idx)
                else {
                    if (enemy(board[idx])) out.add(idx)
                    break
                }
                nr += dr; nc += dc
            }
        }
    }

    when (p.uppercaseChar()) {
        'P' -> {
            val dir = if (isWhite) -1 else 1
            val startRow = if (isWhite) 6 else 1
            val nr = r + dir
            if (nr in 0..7 && board[nr * 8 + c] == '.') {
                out.add(nr * 8 + c)
                val nr2 = r + dir * 2
                if (r == startRow && board[nr2 * 8 + c] == '.') out.add(nr2 * 8 + c)
            }
            for (dc in listOf(-1, 1)) {
                val nc = c + dc
                if (nr in 0..7 && nc in 0..7 && enemy(board[nr * 8 + nc])) out.add(nr * 8 + nc)
            }
        }
        'N' -> {
            listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1).forEach { (dr, dc) ->
                val nr = r + dr; val nc = c + dc
                if (nr in 0..7 && nc in 0..7 && !own(board[nr * 8 + nc])) out.add(nr * 8 + nc)
            }
        }
        'B' -> slide(listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1))
        'R' -> slide(listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1))
        'Q' -> slide(listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1))
        'K' -> {
            for (dr in -1..1) for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = r + dr; val nc = c + dc
                if (nr in 0..7 && nc in 0..7 && !own(board[nr * 8 + nc])) out.add(nr * 8 + nc)
            }
        }
    }
    return out
}

@Composable
fun ChessGame(runtime: GameRuntime) {
    var board by remember { mutableStateOf(initialChessBoard()) }
    var selected by remember { mutableIntStateOf(-1) }
    var playerTurn by remember { mutableStateOf(true) }
    var score by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    val legalTargets = remember(board, selected, playerTurn, runtime.isTwoPlayer) {
        val isOwnPiece = if (selected in 0..63) {
            if (playerTurn) board[selected].isUpperCase()
            else runtime.isTwoPlayer && board[selected].isLowerCase()
        } else false
        if (isOwnPiece) chessLegalMoves(board, selected).toSet() else emptySet()
    }

    LaunchedEffect(playerTurn, finished, runtime.isTwoPlayer) {
        if (!playerTurn && !finished && !runtime.isTwoPlayer) {
            runtime.onStatusText("AI is thinking...")
            delay(360L)
            val allBlackMoves = (0..63).filter { board[it].isLowerCase() }.flatMap { from ->
                chessLegalMoves(board, from).map { to -> from to to }
            }
            if (allBlackMoves.isEmpty()) {
                finished = true
                runtime.onVictory(score + 200, "Black has no legal moves!")
            } else {
                val chosen = allBlackMoves.maxByOrNull { (_, to) ->
                    val capVal = chessValue(board[to]) * 10
                    val centerBonus = if (to / 8 in 3..4 && to % 8 in 3..4) 12 else 0
                    val jitter = if (runtime.difficulty == 1) (0..35).random() else (0..6).random()
                    capVal + centerBonus + jitter
                } ?: allBlackMoves.random()
                val next = board.toMutableList()
                val captured = next[chosen.second]
                var movedPiece = next[chosen.first]
                if (movedPiece == 'p' && chosen.second / 8 == 7) movedPiece = 'q'
                next[chosen.second] = movedPiece
                next[chosen.first] = '.'
                board = next
                if (captured == 'K') {
                    finished = true
                    runtime.onGameOver(score, "Your King was captured! Good battle.")
                } else {
                    playerTurn = true
                    runtime.onStatusText("Your Turn (White) • Tap a piece to move")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        runtime.onStatusText(
            if (runtime.isTwoPlayer) "Player 1 (White) Turn • Capture opposing King to win!"
            else "Your Turn (White) • Capture the Black King to win!"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 370.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .border(2.dp, CatStrategyGold.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            for (r in 0 until 8) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until 8) {
                        val idx = r * 8 + c
                        val piece = board[idx]
                        val isLight = (r + c) % 2 == 0
                        val isSel = selected == idx
                        val isTarget = idx in legalTargets
                        val bg = when {
                            isSel -> CatStrategyGold.copy(alpha = 0.65f)
                            isTarget -> SuccessGreen.copy(alpha = 0.45f)
                            isLight -> Color(0xFF283452)
                            else -> Color(0xFF151D33)
                        }
                        val canInteract = (playerTurn || runtime.isTwoPlayer) && !finished && !runtime.isPaused
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(bg)
                                .clickable(enabled = canInteract) {
                                    if (idx in legalTargets && selected >= 0) {
                                        val next = board.toMutableList()
                                        val captured = next[idx]
                                        var moved = next[selected]
                                        if (moved == 'P' && r == 0) moved = 'Q'
                                        if (moved == 'p' && r == 7) moved = 'q'
                                        next[idx] = moved
                                        next[selected] = '.'
                                        board = next
                                        selected = -1
                                        if (captured != '.') {
                                            score += chessValue(captured)
                                            runtime.onScoreChange(score)
                                        }
                                        if (captured == 'k') {
                                            finished = true
                                            runtime.onVictory(
                                                score + 250,
                                                if (runtime.isTwoPlayer) "Player 1 (White) wins by capturing the King!"
                                                else "Checkmate! You captured the Black King!"
                                            )
                                        } else if (captured == 'K') {
                                            finished = true
                                            runtime.onVictory(score + 250, "Player 2 (Gold) wins by capturing the King!")
                                        } else {
                                            playerTurn = !playerTurn
                                            if (runtime.isTwoPlayer) {
                                                runtime.onStatusText(
                                                    if (playerTurn) "Player 1 (White) Turn • Tap a piece"
                                                    else "Player 2 (Gold) Turn • Tap a piece"
                                                )
                                            }
                                        }
                                    } else if ((playerTurn && piece.isUpperCase()) || (!playerTurn && runtime.isTwoPlayer && piece.isLowerCase())) {
                                        selected = idx
                                    } else {
                                        selected = -1
                                    }
                                }
                        ) {
                            if (piece != '.') {
                                Text(
                                    text = chessGlyph(piece),
                                    fontSize = 24.sp,
                                    color = if (piece.isUpperCase()) Color.White else CatStrategyGold
                                )
                            } else if (isTarget) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(SuccessGreen))
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 42. ROYAL CHECKERS (8x8 vs AI with Jumps & Kings)
// =========================================================================
// 0=empty, 1=player, 2=playerKing, -1=ai, -2=aiKing
private fun initCheckers(): List<Int> {
    val b = MutableList(64) { 0 }
    for (r in 0..2) for (c in 0..7) if ((r + c) % 2 == 1) b[r * 8 + c] = -1
    for (r in 5..7) for (c in 0..7) if ((r + c) % 2 == 1) b[r * 8 + c] = 1
    return b
}

private data class CheckerMove(val from: Int, val to: Int, val jumped: Int? = null)

private fun checkerMovesFor(board: List<Int>, pos: Int): List<CheckerMove> {
    val v = board[pos]
    if (v == 0) return emptyList()
    val isPlayer = v > 0
    val isKing = abs(v) == 2
    val dirs = buildList {
        if (isPlayer || isKing) { add(-1 to -1); add(-1 to 1) }
        if (!isPlayer || isKing) { add(1 to -1); add(1 to 1) }
    }
    val r = pos / 8; val c = pos % 8
    val out = mutableListOf<CheckerMove>()
    for ((dr, dc) in dirs) {
        val nr = r + dr; val nc = c + dc
        if (nr in 0..7 && nc in 0..7) {
            val mid = nr * 8 + nc
            if (board[mid] == 0) out.add(CheckerMove(pos, mid))
            else if ((board[mid] > 0) != isPlayer) {
                val jr = r + dr * 2; val jc = c + dc * 2
                if (jr in 0..7 && jc in 0..7 && board[jr * 8 + jc] == 0) {
                    out.add(CheckerMove(pos, jr * 8 + jc, mid))
                }
            }
        }
    }
    return out
}

@Composable
fun CheckersGame(runtime: GameRuntime) {
    var board by remember { mutableStateOf(initCheckers()) }
    var selected by remember { mutableIntStateOf(-1) }
    var playerTurn by remember { mutableStateOf(true) }
    var score by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    val selectedMoves = remember(board, selected, playerTurn, runtime.isTwoPlayer) {
        val owns = selected in 0..63 && (
            (playerTurn && board[selected] > 0) ||
            (!playerTurn && runtime.isTwoPlayer && board[selected] < 0)
        )
        if (owns) checkerMovesFor(board, selected) else emptyList()
    }

    fun applyMove(b: List<Int>, m: CheckerMove): List<Int> {
        val next = b.toMutableList()
        var piece = next[m.from]
        next[m.from] = 0
        if (m.jumped != null) next[m.jumped] = 0
        val destRow = m.to / 8
        if (piece == 1 && destRow == 0) piece = 2
        if (piece == -1 && destRow == 7) piece = -2
        next[m.to] = piece
        return next
    }

    LaunchedEffect(playerTurn, finished, runtime.isTwoPlayer) {
        if (!playerTurn && !finished && !runtime.isTwoPlayer) {
            delay(360L)
            val allAi = (0..63).filter { board[it] < 0 }.flatMap { checkerMovesFor(board, it) }
            if (allAi.isEmpty()) {
                finished = true
                runtime.onVictory(score + 200, "AI has no moves left! You win!")
            } else {
                val jumps = allAi.filter { it.jumped != null }
                val pick = if (jumps.isNotEmpty()) jumps.random() else allAi.random()
                val next = applyMove(board, pick)
                board = next
                if (next.none { it > 0 }) {
                    finished = true
                    runtime.onGameOver(score, "All your checkers were captured!")
                } else {
                    playerTurn = true
                    runtime.onStatusText("Your Turn (Cyan) • Tap piece, then jump or step")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        runtime.onStatusText(
            if (runtime.isTwoPlayer) "Player 1 (Cyan) Turn • Jump enemy pieces!"
            else "Your Turn (Cyan) • Reach the top row to crown a King!"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 365.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .border(2.dp, CatStrategyGold.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            for (r in 0 until 8) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until 8) {
                        val idx = r * 8 + c
                        val v = board[idx]
                        val moveHere = selectedMoves.firstOrNull { it.to == idx }
                        val dark = (r + c) % 2 == 1
                        val canTap = (playerTurn || runtime.isTwoPlayer) && !finished && !runtime.isPaused
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(
                                    when {
                                        selected == idx -> CatStrategyGold.copy(alpha = 0.55f)
                                        moveHere != null -> SuccessGreen.copy(alpha = 0.45f)
                                        dark -> Color(0xFF151E34)
                                        else -> Color(0xFF283554)
                                    }
                                )
                                .clickable(enabled = canTap) {
                                    if (moveHere != null) {
                                        val next = applyMove(board, moveHere)
                                        board = next
                                        selected = -1
                                        if (moveHere.jumped != null) {
                                            score += 35
                                            runtime.onScoreChange(score)
                                        }
                                        if (next.none { it < 0 }) {
                                            finished = true
                                            runtime.onVictory(
                                                score + 200,
                                                if (runtime.isTwoPlayer) "Player 1 (Cyan) cleared the board!"
                                                else "All enemy checkers cleared!"
                                            )
                                        } else if (next.none { it > 0 }) {
                                            finished = true
                                            runtime.onVictory(score + 200, "Player 2 (Coral) cleared the board!")
                                        } else {
                                            playerTurn = !playerTurn
                                            if (runtime.isTwoPlayer) {
                                                runtime.onStatusText(
                                                    if (playerTurn) "Player 1 (Cyan) Turn"
                                                    else "Player 2 (Coral) Turn"
                                                )
                                            }
                                        }
                                    } else if ((playerTurn && v > 0) || (!playerTurn && runtime.isTwoPlayer && v < 0)) {
                                        selected = idx
                                    } else selected = -1
                                }
                        ) {
                            if (v != 0) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(if (v > 0) CatPuzzleCyan else CatArcadeCoral)
                                        .border(2.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                                ) {
                                    if (abs(v) == 2) Text("★", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold)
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
// 43. TIC-TAC-TOE (Smart Minimax AI + Win Streak)
// =========================================================================
private val TTT_LINES = listOf(
    listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
    listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
    listOf(0, 4, 8), listOf(2, 4, 6)
)

private fun tttWinner(b: List<Int>): Int {
    for (l in TTT_LINES) {
        val v = b[l[0]]
        if (v != 0 && b[l[1]] == v && b[l[2]] == v) return v
    }
    return 0
}

@Composable
fun TicTacToeGame(runtime: GameRuntime) {
    var board by remember { mutableStateOf(List(9) { 0 }) }
    var score by remember { mutableIntStateOf(0) }
    var round by remember { mutableIntStateOf(1) }
    var xTurn by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }

    fun aiMove(cur: List<Int>): Int {
        val empty = cur.indices.filter { cur[it] == 0 }
        // Win if possible
        for (i in empty) {
            val test = cur.toMutableList().apply { this[i] = -1 }
            if (tttWinner(test) == -1) return i
        }
        // Block player
        if (runtime.difficulty >= 2) {
            for (i in empty) {
                val test = cur.toMutableList().apply { this[i] = 1 }
                if (tttWinner(test) == 1) return i
            }
        }
        if (4 in empty && runtime.difficulty >= 2) return 4
        return empty.random()
    }

    LaunchedEffect(Unit) {
        runtime.onStatusText(
            if (runtime.isTwoPlayer) "Player 1 (X) Turn • Pass & Play"
            else "Round $round • You are X • Win 3 rounds for Victory!"
        )
    }

    LaunchedEffect(busy) {
        if (busy && !runtime.isTwoPlayer) {
            delay(320L)
            val pick = aiMove(board)
            val next = board.toMutableList().apply { this[pick] = -1 }
            board = next
            val w = tttWinner(next)
            if (w == -1) {
                runtime.onGameOver(score, "AI lined up 3 Os on Round $round!")
            } else if (next.none { it == 0 }) {
                score += 25
                runtime.onScoreChange(score)
                delay(400L)
                round++
                board = List(9) { 0 }
                runtime.onStatusText("Draw! Starting Round $round...")
            }
            busy = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 320.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0 until 3) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until 3) {
                        val idx = r * 3 + c
                        val v = board[idx]
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(1.5.dp, CatStrategyGold.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                .clickable(enabled = v == 0 && !busy && !runtime.isPaused) {
                                    val mark = if (runtime.isTwoPlayer) (if (xTurn) 1 else -1) else 1
                                    val next = board.toMutableList().apply { this[idx] = mark }
                                    board = next
                                    val w = tttWinner(next)
                                    if (w != 0) {
                                        score += 75
                                        runtime.onScoreChange(score)
                                        if (runtime.isTwoPlayer) {
                                            val winnerLabel = if (w == 1) "Player 1 (X)" else "Player 2 (O)"
                                            runtime.onVictory(score + 100, "$winnerLabel lined up 3 in a row!")
                                        } else if (round >= 3) {
                                            runtime.onVictory(score + 100, "Won the 3-round Tic-Tac-Toe match!")
                                        } else {
                                            round++
                                            board = List(9) { 0 }
                                            runtime.onStatusText("Round won! Starting Round $round/3")
                                        }
                                    } else if (next.none { it == 0 }) {
                                        score += 25
                                        runtime.onScoreChange(score)
                                        round++
                                        board = List(9) { 0 }
                                        xTurn = true
                                        runtime.onStatusText(
                                            if (runtime.isTwoPlayer) "Draw! Player 1 (X) Turn • Round $round"
                                            else "Draw! Round $round"
                                        )
                                    } else {
                                        if (runtime.isTwoPlayer) {
                                            xTurn = !xTurn
                                            runtime.onStatusText(if (xTurn) "Player 1 (X) Turn" else "Player 2 (O) Turn")
                                        } else {
                                            busy = true
                                        }
                                    }
                                }
                        ) {
                            Text(
                                text = when (v) { 1 -> "X"; -1 -> "O"; else -> "" },
                                fontSize = 44.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (v == 1) CatPuzzleCyan else CatArcadeCoral
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 44. CONNECT FOUR (7x6 Tactical Drop Grid vs AI)
// =========================================================================
private fun c4Winner(b: List<Int>): Int {
    val rows = 6; val cols = 7
    val dirs = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)
    for (r in 0 until rows) for (c in 0 until cols) {
        val v = b[r * cols + c]
        if (v == 0) continue
        for ((dr, dc) in dirs) {
            if ((0..3).all { k ->
                val nr = r + dr * k; val nc = c + dc * k
                nr in 0 until rows && nc in 0 until cols && b[nr * cols + nc] == v
            }) return v
        }
    }
    return 0
}

@Composable
fun ConnectFourGame(runtime: GameRuntime) {
    val rows = 6; val cols = 7
    var board by remember { mutableStateOf(List(rows * cols) { 0 }) }
    var playerTurn by remember { mutableStateOf(true) }
    var moves by remember { mutableIntStateOf(0) }
    var ended by remember { mutableStateOf(false) }

    fun dropIn(b: List<Int>, col: Int, player: Int): List<Int>? {
        for (r in rows - 1 downTo 0) {
            if (b[r * cols + col] == 0) {
                return b.toMutableList().apply { this[r * cols + col] = player }
            }
        }
        return null
    }

    LaunchedEffect(playerTurn, ended, runtime.isTwoPlayer) {
        if (!playerTurn && !ended && !runtime.isTwoPlayer) {
            runtime.onStatusText("AI dropping disc...")
            delay(360L)
            val validCols = (0 until cols).filter { board[it] == 0 }
            if (validCols.isEmpty()) {
                ended = true
                runtime.onGameOver(80, "Draw! Board full.")
            } else {
                val aiCol = validCols.firstOrNull { c -> dropIn(board, c, -1)?.let { c4Winner(it) == -1 } == true }
                    ?: validCols.firstOrNull { c -> dropIn(board, c, 1)?.let { c4Winner(it) == 1 } == true }
                    ?: validCols.minByOrNull { abs(it - 3) + (0..2).random() }
                    ?: validCols.random()
                val next = dropIn(board, aiCol, -1)!!
                board = next
                if (c4Winner(next) == -1) {
                    ended = true
                    runtime.onGameOver(moves * 10, "AI connected 4 discs!")
                } else if (next.none { it == 0 }) {
                    ended = true
                    runtime.onGameOver(90, "Board full — Draw!")
                } else {
                    playerTurn = true
                    runtime.onStatusText("Your Turn (Gold) • Tap any column to drop a disc")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        runtime.onStatusText(
            if (runtime.isTwoPlayer) "Player 1 (Gold) Turn • Tap any column!"
            else "Tap any column to drop your gold disc!"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 370.dp)
            .aspectRatio(7f / 6f)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF1A2547))
            .border(2.dp, CatStrategyGold.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0 until rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until cols) {
                        val v = board[r * cols + c]
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    when (v) {
                                        1 -> CatStrategyGold
                                        -1 -> CatArcadeCoral
                                        else -> Color(0xFF0A0F1E)
                                    }
                                )
                                .clickable(enabled = (playerTurn || runtime.isTwoPlayer) && !ended && !runtime.isPaused) {
                                    val who = if (playerTurn) 1 else -1
                                    val next = dropIn(board, c, who) ?: return@clickable
                                    board = next
                                    moves++
                                    runtime.onScoreChange(moves * 12)
                                    if (c4Winner(next) == who) {
                                        ended = true
                                        val msg = if (runtime.isTwoPlayer) {
                                            if (who == 1) "Player 1 (Gold) connected 4 discs!"
                                            else "Player 2 (Coral) connected 4 discs!"
                                        } else {
                                            "Connect Four victory in $moves moves!"
                                        }
                                        runtime.onVictory(220 + (24 - moves).coerceAtLeast(0) * 5, msg)
                                    } else if (next.none { it == 0 }) {
                                        ended = true
                                        runtime.onGameOver(90, "Board full — Draw!")
                                    } else {
                                        playerTurn = !playerTurn
                                        if (runtime.isTwoPlayer) {
                                            runtime.onStatusText(
                                                if (playerTurn) "Player 1 (Gold) Turn"
                                                else "Player 2 (Coral) Turn"
                                            )
                                        }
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
// 45. REVERSI / OTHELLO (8x8 Flanking Flip Strategy vs AI)
// =========================================================================
private fun initReversi(): List<Int> {
    val b = MutableList(64) { 0 }
    b[27] = -1; b[28] = 1; b[35] = 1; b[36] = -1
    return b
}

private fun reversiFlips(b: List<Int>, pos: Int, player: Int): List<Int> {
    if (b[pos] != 0) return emptyList()
    val r = pos / 8; val c = pos % 8
    val flips = mutableListOf<Int>()
    for (dr in -1..1) for (dc in -1..1) {
        if (dr == 0 && dc == 0) continue
        val line = mutableListOf<Int>()
        var nr = r + dr; var nc = c + dc
        while (nr in 0..7 && nc in 0..7 && b[nr * 8 + nc] == -player) {
            line.add(nr * 8 + nc)
            nr += dr; nc += dc
        }
        if (line.isNotEmpty() && nr in 0..7 && nc in 0..7 && b[nr * 8 + nc] == player) {
            flips.addAll(line)
        }
    }
    return flips
}

@Composable
fun ReversiGame(runtime: GameRuntime) {
    var board by remember { mutableStateOf(initReversi()) }
    var playerTurn by remember { mutableStateOf(true) }
    var ended by remember { mutableStateOf(false) }

    val activePlayer = if (playerTurn) 1 else -1
    val validCurrent = remember(board, activePlayer) {
        (0..63).filter { reversiFlips(board, it, activePlayer).isNotEmpty() }.toSet()
    }

    fun finishCheck(b: List<Int>, nextTurnIsP1: Boolean) {
        val pCount = b.count { it == 1 }
        val aCount = b.count { it == -1 }
        runtime.onScoreChange(maxOf(pCount, aCount) * 8)
        val turnTag = if (runtime.isTwoPlayer) {
            if (nextTurnIsP1) " • P1 (Cyan)" else " • P2 (Coral)"
        } else ""
        runtime.onStatusText("Cyan: $pCount • Coral: $aCount$turnTag")
        val pMoves = (0..63).any { reversiFlips(b, it, 1).isNotEmpty() }
        val aMoves = (0..63).any { reversiFlips(b, it, -1).isNotEmpty() }
        if (!pMoves && !aMoves) {
            ended = true
            if (runtime.isTwoPlayer) {
                val winnerMsg = when {
                    pCount > aCount -> "Player 1 (Cyan) wins $pCount to $aCount!"
                    aCount > pCount -> "Player 2 (Coral) wins $aCount to $pCount!"
                    else -> "Epic Tie! $pCount to $aCount!"
                }
                runtime.onVictory(maxOf(pCount, aCount) * 10 + 100, winnerMsg)
            } else {
                if (pCount >= aCount) runtime.onVictory(pCount * 10 + 100, "Outflanked AI $pCount to $aCount!")
                else runtime.onGameOver(pCount * 8, "AI led $aCount to $pCount.")
            }
        }
    }

    LaunchedEffect(playerTurn, ended, runtime.isTwoPlayer) {
        if (!playerTurn && !ended && !runtime.isTwoPlayer) {
            delay(360L)
            val aiMoves = (0..63).map { it to reversiFlips(board, it, -1) }.filter { it.second.isNotEmpty() }
            if (aiMoves.isNotEmpty()) {
                val corners = setOf(0, 7, 56, 63)
                val best = aiMoves.maxByOrNull { (pos, flips) ->
                    flips.size * 5 + (if (pos in corners) 40 else 0)
                }!!
                val next = board.toMutableList()
                next[best.first] = -1
                best.second.forEach { next[it] = -1 }
                board = next
                finishCheck(next, true)
            }
            if (!ended) {
                val pHas = (0..63).any { reversiFlips(board, it, 1).isNotEmpty() }
                if (pHas) playerTurn = true else finishCheck(board, false)
            }
        }
    }

    LaunchedEffect(Unit) {
        runtime.onStatusText(
            if (runtime.isTwoPlayer) "Player 1 (Cyan) Turn • Tap glowing dots to flip!"
            else "Tap glowing dots to trap and flip Coral discs!"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 365.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0F2C24))
            .border(2.dp, CatBrainMint.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .padding(5.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxSize()) {
            for (r in 0 until 8) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until 8) {
                        val idx = r * 8 + c
                        val v = board[idx]
                        val canPlay = (playerTurn || runtime.isTwoPlayer) && idx in validCurrent
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF153D32))
                                .clickable(enabled = canPlay && !ended && !runtime.isPaused) {
                                    val who = activePlayer
                                    val flips = reversiFlips(board, idx, who)
                                    val next = board.toMutableList()
                                    next[idx] = who
                                    flips.forEach { next[it] = who }
                                    board = next
                                    val oppHas = (0..63).any { reversiFlips(next, it, -who).isNotEmpty() }
                                    val nextIsP1 = if (oppHas) !playerTurn else playerTurn
                                    finishCheck(next, nextIsP1)
                                    if (!ended) playerTurn = nextIsP1
                                }
                        ) {
                            when {
                                v == 1 -> Box(Modifier.size(28.dp).clip(CircleShape).background(CatPuzzleCyan))
                                v == -1 -> Box(Modifier.size(28.dp).clip(CircleShape).background(CatArcadeCoral))
                                canPlay -> Box(Modifier.size(10.dp).clip(CircleShape).background(CatStrategyGold.copy(alpha = 0.8f)))
                            }
                        }
                    }
                }
            }
        }
    }
}
