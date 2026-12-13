package com.example.games.casual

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
// 96. YAHTZEE SOLO (5-Dice Strategic Scorecard)
// =========================================================================
@Composable
fun YahtzeeSoloGame(runtime: GameRuntime) {
    val categories = listOf("Three of a Kind", "Four of a Kind", "Full House", "Small Straight", "High Chance", "Yahtzee (5-Kind)")
    var dice by remember { mutableStateOf(List(5) { Random.nextInt(1, 7) }) }
    var held by remember { mutableStateOf(List(5) { false }) }
    var rollsLeft by remember { mutableIntStateOf(2) }
    var scorecard by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    fun scoreFor(cat: String, d: List<Int>): Int {
        val counts = d.groupingBy { it }.eachCount().values.sortedDescending()
        val uniq = d.sorted().distinct()
        return when (cat) {
            "Three of a Kind" -> if ((counts.firstOrNull() ?: 0) >= 3) d.sum() else 0
            "Four of a Kind" -> if ((counts.firstOrNull() ?: 0) >= 4) d.sum() else 0
            "Full House" -> if (counts == listOf(3, 2)) 35 else 0
            "Small Straight" -> if (listOf(listOf(1, 2, 3, 4), listOf(2, 3, 4, 5), listOf(3, 4, 5, 6)).any { uniq.containsAll(it) }) 35 else 0
            "Yahtzee (5-Kind)" -> if ((counts.firstOrNull() ?: 0) == 5) 60 else 0
            else -> d.sum()
        }
    }

    LaunchedEffect(scorecard) {
        val total = scorecard.values.sum()
        runtime.onScoreChange(total)
        runtime.onStatusText("Rolls left: $rollsLeft • Tap dice to HOLD, then bank a category below!")
        if (scorecard.size == categories.size) {
            if (total >= 110) runtime.onVictory(total + 50, "Completed Yahtzee scorecard with $total pts!")
            else runtime.onGameOver(total, "Scorecard finished with $total points!")
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        // Dice Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            dice.forEachIndexed { i, v ->
                val isHeld = held[i]
                Surface(
                    onClick = { held = held.toMutableList().apply { this[i] = !this[i] } },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isHeld) CatCasualViolet else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(2.dp, if (isHeld) Color.White else CatCasualViolet.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f).aspectRatio(1f)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text("$v", fontFamily = MonoFont, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = if (isHeld) Color.White else CatCasualViolet)
                        if (isHeld) Text("LOCK", fontSize = 9.sp, color = Color.White)
                    }
                }
            }
        }

        Button(
            onClick = {
                if (rollsLeft > 0 && !runtime.isPaused) {
                    dice = dice.mapIndexed { i, old -> if (held[i]) old else Random.nextInt(1, 7) }
                    rollsLeft--
                }
            },
            enabled = rollsLeft > 0,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) { Text("ROLL UNLOCKED DICE ($rollsLeft left)") }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.forEach { cat ->
                val lockedScore = scorecard[cat]
                val preview = scoreFor(cat, dice)
                Surface(
                    onClick = {
                        if (lockedScore == null && !runtime.isPaused) {
                            scorecard = scorecard + (cat to preview)
                            dice = List(5) { Random.nextInt(1, 7) }
                            held = List(5) { false }
                            rollsLeft = 2
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (lockedScore != null) SuccessGreen.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(cat, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (lockedScore != null) "$lockedScore ✓" else "+$preview",
                            fontFamily = MonoFont,
                            fontWeight = FontWeight.Bold,
                            color = if (lockedScore != null) SuccessGreen else CatStrategyGold
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// 97. BLACKJACK 21
// =========================================================================
private fun bjValue(hand: List<Int>): Int {
    var total = hand.sumOf { if (it > 10) 10 else if (it == 1) 11 else it }
    var aces = hand.count { it == 1 }
    while (total > 21 && aces > 0) { total -= 10; aces-- }
    return total
}

private fun cardLabel(v: Int): String = when (v) { 1 -> "A"; 11 -> "J"; 12 -> "Q"; 13 -> "K"; else -> "$v" }

@Composable
fun Blackjack21Game(runtime: GameRuntime) {
    var chips by remember { mutableIntStateOf(100) }
    var player by remember { mutableStateOf(listOf(Random.nextInt(1, 14), Random.nextInt(1, 14))) }
    var dealer by remember { mutableStateOf(listOf(Random.nextInt(1, 14), Random.nextInt(1, 14))) }
    var revealDealer by remember { mutableStateOf(false) }
    var roundMsg by remember { mutableStateOf("Tap HIT or STAND!") }

    fun nextHand() {
        player = listOf(Random.nextInt(1, 14), Random.nextInt(1, 14))
        dealer = listOf(Random.nextInt(1, 14), Random.nextInt(1, 14))
        revealDealer = false
        roundMsg = "New hand! Tap HIT or STAND"
    }

    LaunchedEffect(chips, roundMsg) {
        runtime.onScoreChange(chips)
        runtime.onStatusText("Chips: $chips (Endless Table) • $roundMsg")
        if (chips <= 0) runtime.onGameOver(0, "Out of chips! Ready for a fresh buy-in?")
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("DEALER (${if (revealDealer) bjValue(dealer) else "?"})", style = MaterialTheme.typography.labelLarge, color = CatArcadeCoral)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                dealer.forEachIndexed { i, c ->
                    CardBadge(if (i == 0 || revealDealer) cardLabel(c) else "?", CatArcadeCoral)
                }
            }
        }

        Text(roundMsg, style = MaterialTheme.typography.titleMedium, color = CatStrategyGold, textAlign = TextAlign.Center)

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("YOUR HAND (${bjValue(player)})", style = MaterialTheme.typography.labelLarge, color = CatPuzzleCyan)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                player.forEach { c -> CardBadge(cardLabel(c), CatPuzzleCyan) }
            }
        }

        if (!revealDealer) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val next = player + Random.nextInt(1, 14)
                        player = next
                        if (bjValue(next) > 21) {
                            revealDealer = true
                            chips = (chips - 30).coerceAtLeast(0)
                            roundMsg = "Bust (${bjValue(next)})! -30 chips"
                        }
                    },
                    modifier = Modifier.weight(1f).height(54.dp)
                ) { Text("HIT") }
                FilledTonalButton(
                    onClick = {
                        val dHand = dealer.toMutableList()
                        while (bjValue(dHand) < 17) dHand.add(Random.nextInt(1, 14))
                        dealer = dHand
                        revealDealer = true
                        val pv = bjValue(player); val dv = bjValue(dHand)
                        when {
                            dv > 21 || pv > dv -> { chips += 40; roundMsg = "You Win! +40 chips ($pv vs $dv)" }
                            pv == dv -> { roundMsg = "Push! Tie at $pv" }
                            else -> { chips = (chips - 30).coerceAtLeast(0); roundMsg = "Dealer Wins ($dv vs $pv)! -30 chips" }
                        }
                    },
                    modifier = Modifier.weight(1f).height(54.dp)
                ) { Text("STAND") }
            }
        } else {
            Button(onClick = { nextHand() }, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                Text("DEAL NEXT HAND")
            }
        }
    }
}

@Composable
private fun CardBadge(label: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(2.dp, accent),
        modifier = Modifier.width(60.dp).height(84.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, fontFamily = MonoFont, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = accent)
        }
    }
}

// =========================================================================
// 98. ROCK PAPER SCISSORS BATTLE ARENA
// =========================================================================
@Composable
fun RpsArenaGame(runtime: GameRuntime) {
    val moves = listOf("ROCK" to "✊", "PAPER" to "✋", "SCISSORS" to "✌")
    var playerWins by remember { mutableIntStateOf(0) }
    var aiWins by remember { mutableIntStateOf(0) }
    var lastBattle by remember { mutableStateOf("First to 5 wins takes the Arena!") }
    var score by remember { mutableIntStateOf(0) }
    var lastPlayerMove by remember { mutableIntStateOf(-1) }

    fun play(choice: Int) {
        if (runtime.isPaused) return
        val ai = if (runtime.difficulty >= 2 && lastPlayerMove >= 0 && Random.nextFloat() < 0.35f) {
            (lastPlayerMove + 1) % 3
        } else Random.nextInt(3)
        lastPlayerMove = choice
        val outcome = (choice - ai + 3) % 3 // 0=tie, 1=win, 2=loss
        when (outcome) {
            1 -> {
                playerWins++
                score += 40
                lastBattle = "You ${moves[choice].second} beat AI ${moves[ai].second}! (+40)"
            }
            2 -> {
                aiWins++
                lastBattle = "AI ${moves[ai].second} beat your ${moves[choice].second}!"
            }
            else -> {
                score += 10
                lastBattle = "Clash! Both picked ${moves[choice].first} (+10)"
            }
        }
        runtime.onScoreChange(score)
        runtime.onStatusText("Arena Score: You $playerWins — $aiWins Rival (First to 5)")
        if (playerWins >= 5) runtime.onVictory(score + 100, "Arena Champion! Won $playerWins–$aiWins!")
        else if (aiWins >= 5) runtime.onGameOver(score, "Rival took the arena $aiWins–$playerWins!")
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.5.dp, CatCasualViolet.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("YOU $playerWins  —  $aiWins RIVAL", fontFamily = MonoFont, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = CatCasualViolet)
                Text(lastBattle, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            moves.forEachIndexed { idx, (name, glyph) ->
                Surface(
                    onClick = { play(idx) },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.5.dp, CatCasualViolet.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).height(110.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(glyph, fontSize = 34.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(name, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

// =========================================================================
// 99. OFFLINE TRIVIA BLITZ (Curated General Knowledge Quiz)
// =========================================================================
private data class TriviaQ(val q: String, val options: List<String>, val answerIdx: Int)

private val TRIVIA_BANK = listOf(
    TriviaQ("Which planet is known as the Red Planet?", listOf("Venus", "Mars", "Jupiter", "Mercury"), 1),
    TriviaQ("How many squares are on a standard Chessboard?", listOf("49", "56", "64", "72"), 2),
    TriviaQ("What is the chemical symbol for Gold?", listOf("Gd", "Ag", "Au", "Go"), 2),
    TriviaQ("Which ocean is the largest on Earth?", listOf("Atlantic", "Indian", "Arctic", "Pacific"), 3),
    TriviaQ("How many bits make up one Byte?", listOf("4", "8", "16", "32"), 1),
    TriviaQ("Which country is home to Mount Fuji?", listOf("Japan", "South Korea", "China", "Nepal"), 0),
    TriviaQ("What gas do plants primarily absorb for photosynthesis?", listOf("Oxygen", "Nitrogen", "Carbon Dioxide", "Helium"), 2),
    TriviaQ("Who painted the Mona Lisa?", listOf("Michelangelo", "Leonardo da Vinci", "Raphael", "Van Gogh"), 1),
    TriviaQ("What is the hardest naturally occurring mineral?", listOf("Quartz", "Titanium", "Diamond", "Obsidian"), 2),
    TriviaQ("How many continents exist on Earth?", listOf("5", "6", "7", "8"), 2),
    TriviaQ("Which metal is liquid at room temperature?", listOf("Lead", "Mercury", "Zinc", "Cobalt"), 1),
    TriviaQ("What is the speed of light approximately?", listOf("300,000 km/s", "30,000 km/s", "150,000 km/s", "1,000,000 km/s"), 0),
    TriviaQ("Which planet has the most prominent ring system?", listOf("Neptune", "Saturn", "Mars", "Venus"), 1),
    TriviaQ("In binary, what decimal number is 1010?", listOf("8", "10", "12", "14"), 1),
    TriviaQ("Which mammal is capable of true sustained flight?", listOf("Flying Squirrel", "Bat", "Sugar Glider", "Penguin"), 1)
)

@Composable
fun TriviaBlitzGame(runtime: GameRuntime) {
    val deck = remember(runtime.resetSignal) { TRIVIA_BANK.shuffled().take(10) }
    var qIdx by remember(deck) { mutableIntStateOf(0) }
    var score by remember(deck) { mutableIntStateOf(0) }
    var streak by remember(deck) { mutableIntStateOf(0) }
    var correctCount by remember(deck) { mutableIntStateOf(0) }

    val current = deck[qIdx.coerceAtMost(deck.lastIndex)]

    LaunchedEffect(qIdx) {
        runtime.onStatusText("Question ${qIdx + 1}/10 • Streak: ${streak}x")
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.5.dp, CatCasualViolet.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().height(150.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(18.dp)) {
                Text(current.q, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            current.options.forEachIndexed { idx, opt ->
                Button(
                    onClick = {
                        if (runtime.isPaused) return@Button
                        if (idx == current.answerIdx) {
                            streak++
                            correctCount++
                            score += 20 + streak * 5
                            runtime.onScoreChange(score)
                        } else {
                            streak = 0
                        }
                        if (qIdx + 1 >= deck.size) {
                            if (correctCount >= 6) runtime.onVictory(score + 50, "Answered $correctCount/10 trivia questions right!")
                            else runtime.onGameOver(score, "Quiz complete: $correctCount/10 right!")
                        } else {
                            qIdx++
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) { Text(opt, style = MaterialTheme.typography.titleSmall) }
            }
        }
    }
}

// =========================================================================
// 100. STAR FORGE CLICKER (Incremental Cosmic Core Upgrade Game)
// =========================================================================
@Composable
fun StarClickerGame(runtime: GameRuntime) {
    var milestone by remember { mutableIntStateOf(250 * runtime.difficulty) }
    var tier by remember { mutableIntStateOf(1) }
    var energy by remember { mutableIntStateOf(0) }
    var totalForged by remember { mutableIntStateOf(0) }
    var tapPower by remember { mutableIntStateOf(1) }
    var drones by remember { mutableIntStateOf(0) }

    val tapUpgradeCost = 20 * tapPower
    val droneCost = 35 + drones * 25

    fun checkMilestone() {
        while (totalForged >= milestone) {
            tier++
            energy += milestone / 5
            milestone = (milestone * 2.2f).toInt()
        }
    }

    LaunchedEffect(runtime.isPaused, drones) {
        while (true) {
            delay(500L)
            if (!runtime.isPaused && drones > 0) {
                val gain = drones * (2 + tier)
                energy += gain
                totalForged += gain
                checkMilestone()
                runtime.onScoreChange(totalForged)
            }
        }
    }

    LaunchedEffect(totalForged, tapPower, drones, tier) {
        runtime.onStatusText("Cosmic Tier #$tier (Endless) • Next Milestone: $milestone • Drones: $drones")
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$energy", fontFamily = MonoFont, fontSize = 46.sp, fontWeight = FontWeight.ExtraBold, color = CatStrategyGold)
            Text("COSMIC ENERGY • TIER #$tier ($totalForged / $milestone)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // Cosmic Core Tap Orb
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(168.dp)
                .clip(CircleShape)
                .background(CatCasualViolet.copy(alpha = 0.85f))
                .border(4.dp, CatStrategyGold, CircleShape)
                .clickable(enabled = !runtime.isPaused) {
                    energy += tapPower
                    totalForged += tapPower
                    checkMilestone()
                    runtime.onScoreChange(totalForged)
                }
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("✦", fontSize = 48.sp, color = CatStrategyGold)
                Text("+$tapPower TAP", fontFamily = MonoFont, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        // Upgrade Shop
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    if (energy >= tapUpgradeCost) {
                        energy -= tapUpgradeCost
                        tapPower += 2
                    }
                },
                enabled = energy >= tapUpgradeCost,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(58.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Tap +2", fontWeight = FontWeight.Bold)
                    Text("$tapUpgradeCost E", fontSize = 11.sp)
                }
            }
            Button(
                onClick = {
                    if (energy >= droneCost) {
                        energy -= droneCost
                        drones++
                    }
                },
                enabled = energy >= droneCost,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(58.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Auto Drone", fontWeight = FontWeight.Bold)
                    Text("$droneCost E", fontSize = 11.sp)
                }
            }
        }
    }
}
