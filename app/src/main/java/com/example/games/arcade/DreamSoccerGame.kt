package com.example.games.arcade

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ArcadeDatabase
import com.example.model.GameRuntime
import com.example.ui.components.ConfettiBurstOverlay
import com.example.ui.theme.*
import com.example.util.ArcadeSoundEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// =========================================================================
// 101. DREAM PITCH SOCCER (11v11, Cups, Referee, Live Commentator, Penalties)
// =========================================================================
@Composable
fun DreamSoccerGame(runtime: GameRuntime) {
    val context = LocalContext.current
    val dao = remember(context) { ArcadeDatabase.getInstance(context).arcadeDao() }
    val scope = rememberCoroutineScope()

    val careerEntity by dao.observeSoccerCareer().collectAsState(initial = null)
    val career = remember(careerEntity) { DreamSoccerCareer.fromEntity(careerEntity) }
    val fixture = remember(career.activeTournamentId, career.tournamentRound, career.division, runtime.stage, runtime.difficulty) {
        DreamSoccerTournaments.currentFixture(career, runtime.stage, runtime.difficulty)
    }

    // Live Offline Stadium Commentator (Built-in Android TextToSpeech + Broadcast Ticker)
    val commentator = remember(context) { DreamSoccerCommentator(context) }
    DisposableEffect(commentator) {
        onDispose { commentator.release() }
    }
    LaunchedEffect(career.commentaryVoiceEnabled) {
        commentator.voiceEnabled = career.commentaryVoiceEnabled
    }

    var commentaryLine by remember {
        mutableStateOf("Welcome to ${DreamSoccerCareer.stadiumName(career.stadiumLevel)}! Kickoff is moments away!")
    }
    val speakCommentary: (String, Boolean) -> Unit = { line, urgent ->
        commentaryLine = line
        commentator.announce(line, urgent = urgent)
    }

    // 0 = 11v11 Match, 1 = Cups & Trophies, 2 = Squad (11), 3 = Transfer Market
    var selectedTab by remember { mutableIntStateOf(0) }
    var matchVersion by remember { mutableIntStateOf(0) }
    var match by remember(runtime.resetSignal, runtime.stage, matchVersion) {
        mutableStateOf(
            DreamSoccerEngine.createMatch(
                homeSquad = career.startingXi,
                stage = runtime.stage,
                difficulty = runtime.difficulty,
                awayOvrOverride = fixture.opponentOvr,
                formationId = career.formationId,
                isKnockoutCup = fixture.tournament.isKnockout
            )
        )
    }
    var rewardGranted by remember(runtime.resetSignal, runtime.stage, matchVersion) {
        mutableStateOf(false)
    }
    var goalConfettiKey by remember { mutableIntStateOf(0) }
    var trophyEvent by remember { mutableStateOf<TrophyCelebrationEvent?>(null) }
    var trophyConfettiKey by remember { mutableIntStateOf(0) }
    var pendingVictorySummary by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var inPenaltyShootout by remember(runtime.resetSignal, runtime.stage, matchVersion) { mutableStateOf(false) }
    var inFreeKick by remember(runtime.resetSignal, runtime.stage, matchVersion) { mutableStateOf(false) }
    var showSubDialog by remember(runtime.resetSignal, runtime.stage, matchVersion) { mutableStateOf(false) }
    var usedBenchIds by remember(runtime.resetSignal, runtime.stage, matchVersion) { mutableStateOf<Set<String>>(emptySet()) }
    val matchBench = remember(career.startingXi, career.ownedMarketIds) {
        DreamSoccerCareer.benchForCareer(career)
    }

    LaunchedEffect(career.startingXi, career.formationId, fixture.opponentOvr, fixture.tournament.id, fixture.roundIndex) {
        val currentHome = match.players.take(11)
        val squadChanged = currentHome.size != 11 || currentHome.zip(career.startingXi).any { (p, m) ->
            p.name != m.name || p.ovr != m.ovr || p.number != m.number
        }
        val opponentChanged = match.awayOvr != fixture.opponentOvr || match.isKnockoutCup != fixture.tournament.isKnockout
        if ((squadChanged || opponentChanged) && (match.elapsedSec < 1.5f || match.matchEnded)) {
            match = DreamSoccerEngine.createMatch(
                homeSquad = career.startingXi,
                stage = runtime.stage,
                difficulty = runtime.difficulty,
                awayOvrOverride = fixture.opponentOvr,
                formationId = career.formationId,
                isKnockoutCup = fixture.tournament.isKnockout
            )
            rewardGranted = false
            inPenaltyShootout = false
            inFreeKick = false
            showSubDialog = false
            usedBenchIds = emptySet()
        }
    }

    var frameTick by remember { mutableIntStateOf(0) }
    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var isSprinting by remember { mutableStateOf(false) }

    val homeKit = DreamSoccerCareer.customHomeKit(career)
    val awayKit = fixture.opponentClub

    val labelPaint = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
    }
    val namePaint = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
            color = android.graphics.Color.WHITE
            setShadowLayer(4f, 0f, 1f, android.graphics.Color.BLACK)
        }
    }

    val saveCareer: (SoccerCareerState) -> Unit = { updated ->
        scope.launch(Dispatchers.IO) {
            dao.upsertSoccerCareer(DreamSoccerCareer.toEntity(updated))
        }
    }

    val finishMatchAndReward: (String?) -> Unit = { penSuffix ->
        var awardedTrophy: TrophyCelebrationEvent? = null
        if (!rewardGranted) {
            rewardGranted = true
            val (updatedCareer, trophy) = DreamSoccerCareer.applyMatchOutcome(
                state = career,
                match = match,
                stage = runtime.stage,
                homeClubName = career.clubName,
                awayClubName = awayKit.name
            )
            awardedTrophy = trophy
            saveCareer(updatedCareer)
        }
        val mult = DreamSoccerCareer.stadiumCoinMultiplier(career.stadiumLevel)
        val totalCoins = (match.coinsEarned * mult).toInt() + (awardedTrophy?.bonusCoins ?: 0)
        val penText = if (penSuffix != null) " ($penSuffix)" else ""
        val scoreLine = "${career.clubName} ${match.homeGoals}-${match.awayGoals}$penText ${awayKit.name} • +$totalCoins Coins!"
        if (awardedTrophy != null) {
            trophyEvent = awardedTrophy
            trophyConfettiKey++
            ArcadeSoundEngine.playTrophyLift()
            speakCommentary("Champions! ${career.clubName} lift the ${awardedTrophy.trophyName}!", true)
            pendingVictorySummary = match.scorePoints to "${awardedTrophy.trophyName} WON! $scoreLine"
        } else if (match.homeWon) {
            speakCommentary("Full time! Brilliant victory for ${career.clubName}!", true)
            val roundMsg = if (fixture.tournament.isKnockout) "Advanced in ${fixture.tournament.title}!" else "11v11 Win in ${fixture.roundLabel}!"
            runtime.onVictory(match.scorePoints, "$roundMsg $scoreLine")
        } else {
            speakCommentary("Full time! ${awayKit.name} edge it today. Time to strengthen the squad!", true)
            val loseMsg = if (fixture.tournament.isKnockout) "Knocked out in ${fixture.roundLabel}." else "Full Time in ${fixture.roundLabel}."
            runtime.onGameOver(match.scorePoints, "$loseMsg $scoreLine")
        }
    }

    LaunchedEffect(fixture.tournament.id, fixture.roundLabel, matchVersion, runtime.resetSignal) {
        runtime.onStatusText("${fixture.tournament.title} • ${fixture.roundLabel} vs ${awayKit.name}")
        if (selectedTab == 0) {
            ArcadeSoundEngine.playWhistleKickoff()
            speakCommentary(
                "Kickoff in ${fixture.roundLabel}! ${career.clubName} lining up ${career.formationId} against ${awayKit.name}!",
                true
            )
        }
    }

    // 11v11 Real-Time Match Loop
    LaunchedEffect(match, runtime.isPaused, runtime.difficulty, runtime.stage, selectedTab, trophyEvent, inPenaltyShootout, inFreeKick, showSubDialog) {
        while (!match.matchEnded && !inPenaltyShootout) {
            if (!runtime.isPaused && selectedTab == 0 && trophyEvent == null && !inFreeKick && !showSubDialog) {
                val event = DreamSoccerEngine.step(
                    state = match,
                    dt = 0.018f,
                    joyX = joyX,
                    joyY = joyY,
                    sprinting = isSprinting,
                    difficulty = runtime.difficulty,
                    stage = runtime.stage
                )
                runtime.onScoreChange(match.scorePoints)
                when (event) {
                    1 -> {
                        goalConfettiKey++
                        ArcadeSoundEngine.playGoalCelebration()
                        val line = "GOAL! ${match.lastScorerName} fires it home for ${career.clubName}! ${match.celebrationStyleTitle}"
                        speakCommentary(line, true)
                        runtime.onStatusText(line)
                    }
                    2 -> {
                        ArcadeSoundEngine.playGameOver()
                        val line = "Oh! ${awayKit.name} find the net! It is ${match.homeGoals} to ${match.awayGoals}!"
                        speakCommentary(line, true)
                        runtime.onStatusText(line)
                    }
                    4 -> {
                        ArcadeSoundEngine.playCrowdOoh()
                        val line = "UNBELIEVABLE SAVE! The goalkeeper flies across the goal line!"
                        speakCommentary(line, false)
                        runtime.onStatusText(line)
                    }
                    6 -> {
                        ArcadeSoundEngine.playWhistleFullTime()
                        inPenaltyShootout = true
                    }
                    7 -> {
                        ArcadeSoundEngine.playRefereeFoulWhistle()
                        inFreeKick = true
                    }
                    3 -> {
                        ArcadeSoundEngine.playWhistleFullTime()
                        finishMatchAndReward(null)
                    }
                }
                frameTick++
            }
            delay(18L)
        }
    }

    val footballMinute = if (match.isGoldenGoal) "OT" else {
        val mins = ((match.elapsedSec / match.matchDurationSec) * 90f).toInt().coerceIn(0, 90)
        "${mins}'"
    }
    val homeHasBall = match.ball.ownerId == match.controlledId
    val controlledPlayer = match.players.firstOrNull { it.id == match.controlledId }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Career Top Bar: Coins + 4 Tabs (11v11 | Cups | Squad | Market)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1E1909),
                    border = BorderStroke(1.dp, CatStrategyGold.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("soccer_coins_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = "Club Coins", tint = CatStrategyGold, modifier = Modifier.size(14.dp))
                        Text(
                            text = "${career.coins}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                            color = CatStrategyGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    SoccerModeTab("11v11", selectedTab == 0, SuccessGreen, "soccer_tab_match", Modifier.weight(1f)) { selectedTab = 0 }
                    SoccerModeTab("Cups", selectedTab == 1, CatCasualViolet, "soccer_tab_cups", Modifier.weight(1f)) { selectedTab = 1 }
                    SoccerModeTab("Squad", selectedTab == 2, CatPuzzleCyan, "soccer_tab_squad", Modifier.weight(1f)) { selectedTab = 2 }
                    SoccerModeTab("Market", selectedTab == 3, CatStrategyGold, "soccer_tab_market", Modifier.weight(1f)) { selectedTab = 3 }
                }
            }

            when (selectedTab) {
                1 -> SoccerCupsTab(
                    career = career,
                    stage = runtime.stage,
                    difficulty = runtime.difficulty,
                    onSelectTournamentAndPlay = { tourId ->
                        saveCareer(DreamSoccerCareer.selectTournament(career, tourId))
                        matchVersion++
                        selectedTab = 0
                    }
                )

                2 -> SoccerSquadTab(
                    career = career,
                    onUpgradePlayer = { slotIdx ->
                        val upgraded = DreamSoccerCareer.upgradePlayer(career, slotIdx)
                        if (upgraded != null) {
                            ArcadeSoundEngine.playCashRegister()
                            saveCareer(upgraded)
                            val player = upgraded.startingXi.firstOrNull { it.slotIndex == slotIdx }
                            if (player != null) {
                                runtime.onStatusText("Trained ${player.name} to ${player.ovr} OVR!")
                            }
                            matchVersion++
                        }
                    },
                    onChangeFormation = { form ->
                        saveCareer(career.copy(formationId = form))
                        matchVersion++
                    },
                    onChangeClubName = { newName ->
                        saveCareer(career.copy(clubName = newName))
                    },
                    onUpdateKit = { primaryIdx, trimIdx, pattern, crestIdx ->
                        saveCareer(
                            career.copy(
                                kitPrimaryIndex = primaryIdx,
                                kitTrimIndex = trimIdx,
                                kitPattern = pattern,
                                crestIconIndex = crestIdx
                            )
                        )
                        runtime.onStatusText("New ${career.clubName} custom kit & crest equipped!")
                    },
                    onUpgradeStadium = {
                        val up = DreamSoccerCareer.upgradeStadium(career)
                        if (up != null) {
                            ArcadeSoundEngine.playCashRegister()
                            saveCareer(up)
                            runtime.onStatusText("Stadium upgraded to ${DreamSoccerCareer.stadiumName(up.stadiumLevel)}!")
                        }
                    },
                    onPlayMatch = { selectedTab = 0 }
                )

                3 -> SoccerTransferMarketTab(
                    career = career,
                    onBuyPlayer = { target ->
                        val bought = DreamSoccerCareer.buyPlayer(career, target)
                        if (bought != null) {
                            ArcadeSoundEngine.playCashRegister()
                            saveCareer(bought)
                            runtime.onStatusText("SIGNED ${target.name} (${target.ovr} OVR)! Team OVR ${bought.teamOvr}")
                            matchVersion++
                        }
                    },
                    onPlayMatch = { selectedTab = 0 }
                )

                else -> {
                    // Broadcast Scoreboard + Live Commentator Ticker
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0E162B),
                        border = BorderStroke(1.dp, fixture.tournament.accentColor.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val nextPrimary = (career.kitPrimaryIndex + 1) % DreamSoccerCareer.kitPrimaryColors.size
                                            saveCareer(career.copy(kitPrimaryIndex = nextPrimary))
                                            ArcadeSoundEngine.playTap()
                                        }
                                        .padding(horizontal = 3.dp, vertical = 1.dp)
                                        .testTag("soccer_kit_switcher")
                                ) {
                                    ClubCrestIcon(
                                        crestIndex = career.crestIconIndex,
                                        primary = homeKit.primary,
                                        trim = homeKit.trim,
                                        sizeDp = 18
                                    )
                                    Text("${career.clubShortCode} ${career.teamOvr}", style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.ExtraBold)
                                }

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Text("${match.homeGoals}", style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFont), color = homeKit.primary, fontWeight = FontWeight.ExtraBold)
                                    Surface(shape = RoundedCornerShape(8.dp), color = if (match.isGoldenGoal) CatStrategyGold else Color(0xFF1E293B)) {
                                        Text(
                                            text = if (match.isGoldenGoal) "GOLDEN GOAL" else footballMinute,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                                            color = if (match.isGoldenGoal) Color.Black else SuccessGreen,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text("${match.awayGoals}", style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFont), color = awayKit.primary, fontWeight = FontWeight.ExtraBold)
                                }

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("${match.awayOvr} ${awayKit.shortCode}", style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.ExtraBold)
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(awayKit.primary).border(1.5.dp, awayKit.trim, CircleShape))
                                }
                            }

                            // Live Broadcast Commentator Ticker + Voice Mute Toggle
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (career.commentaryVoiceEnabled) Icons.Rounded.RecordVoiceOver else Icons.Rounded.VoiceOverOff,
                                    contentDescription = "Toggle commentator voice",
                                    tint = if (career.commentaryVoiceEnabled) CatStrategyGold else Color.White.copy(alpha = 0.4f),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(16.dp)
                                        .clickable {
                                            saveCareer(career.copy(commentaryVoiceEnabled = !career.commentaryVoiceEnabled))
                                            ArcadeSoundEngine.playTap()
                                        }
                                        .testTag("soccer_commentary_toggle")
                                )
                                Text(
                                    text = commentaryLine,
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Adaptive Portrait / Landscape Widescreen 11v11 Match Arena
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        val isLandscapeArena = maxWidth > maxHeight
                        val subsRemaining = (5 - match.subsUsed).coerceAtLeast(0)

                        val pitchComposable: @Composable (Modifier) -> Unit = { pitchModifier ->
                            Box(
                                modifier = pitchModifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(2.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                            ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val tick = frameTick
                            val w = size.width
                            val h = size.height
                            val worldLen = DreamSoccerEngine.WORLD_LENGTH
                            val viewH = DreamSoccerEngine.VIEW_HEIGHT
                            val camY = match.cameraY

                            fun sx(wx: Float): Float = wx * w
                            fun sy(wy: Float): Float = ((wy - camY) / viewH) * h
                            fun sh(worldDeltaY: Float): Float = (worldDeltaY / viewH) * h

                            clipRect {
                                val stripeCount = 18
                                val stripeWorldH = worldLen / stripeCount
                                for (i in 0 until stripeCount) {
                                    val topY = sy(i * stripeWorldH)
                                    val stripPx = sh(stripeWorldH) + 1.5f
                                    if (topY + stripPx >= 0f && topY <= h) {
                                        drawRect(
                                            color = if (i % 2 == 0) Color(0xFF1A6B38) else Color(0xFF145B2E),
                                            topLeft = Offset(0f, topY),
                                            size = Size(w, stripPx)
                                        )
                                    }
                                }

                                val lineColor = Color.White.copy(alpha = 0.74f)
                                val lineStroke = Stroke(width = 3f)
                                val leftX = sx(DreamSoccerEngine.PITCH_PAD_X)
                                val rightX = sx(1f - DreamSoccerEngine.PITCH_PAD_X)
                                val pitchW = rightX - leftX
                                val topPitchY = sy(DreamSoccerEngine.PITCH_PAD_Y)
                                val botPitchY = sy(worldLen - DreamSoccerEngine.PITCH_PAD_Y)
                                val pitchH = botPitchY - topPitchY

                                drawRect(lineColor, Offset(leftX, topPitchY), Size(pitchW, pitchH), style = lineStroke)
                                val midY = sy(worldLen * 0.5f)
                                drawLine(lineColor, Offset(leftX, midY), Offset(rightX, midY), strokeWidth = 3f)
                                drawCircle(lineColor, radius = pitchW * 0.16f, center = Offset(w * 0.5f, midY), style = lineStroke)
                                drawCircle(lineColor, radius = 5f, center = Offset(w * 0.5f, midY))

                                val penW = pitchW * 0.58f
                                val penH = sh(0.28f)
                                drawRect(lineColor, Offset((w - penW) / 2f, topPitchY), Size(penW, penH), style = lineStroke)
                                drawRect(lineColor, Offset((w - penW) / 2f, botPitchY - penH), Size(penW, penH), style = lineStroke)

                                val sixW = pitchW * 0.30f
                                val sixH = sh(0.10f)
                                drawRect(lineColor, Offset((w - sixW) / 2f, topPitchY), Size(sixW, sixH), style = lineStroke)
                                drawRect(lineColor, Offset((w - sixW) / 2f, botPitchY - sixH), Size(sixW, sixH), style = lineStroke)

                                drawCircle(lineColor, 4f, Offset(w * 0.5f, sy(DreamSoccerEngine.PITCH_PAD_Y + 0.19f)))
                                drawCircle(lineColor, 4f, Offset(w * 0.5f, sy(worldLen - DreamSoccerEngine.PITCH_PAD_Y - 0.19f)))

                                val gLeft = sx(DreamSoccerEngine.GOAL_LEFT)
                                val gRight = sx(DreamSoccerEngine.GOAL_RIGHT)
                                val gW = gRight - gLeft
                                val goalDepth = sh(DreamSoccerEngine.PITCH_PAD_Y)
                                drawRect(Color.White.copy(alpha = 0.22f), Offset(gLeft, topPitchY - goalDepth), Size(gW, goalDepth))
                                drawRect(Color.White, Offset(gLeft, topPitchY - goalDepth), Size(gW, goalDepth), style = Stroke(4f))
                                drawRect(Color.White.copy(alpha = 0.22f), Offset(gLeft, botPitchY), Size(gW, goalDepth))
                                drawRect(Color.White, Offset(gLeft, botPitchY), Size(gW, goalDepth), style = Stroke(4f))

                                for (i in 1 until 8) {
                                    val nx = gLeft + (gW * i / 8)
                                    drawLine(Color.White.copy(alpha = 0.35f), Offset(nx, topPitchY - goalDepth), Offset(nx, topPitchY), 1.5f)
                                    drawLine(Color.White.copy(alpha = 0.35f), Offset(nx, botPitchY), Offset(nx, botPitchY + goalDepth), 1.5f)
                                }

                                match.ball.trail.forEachIndexed { idx, (tx, ty) ->
                                    val alpha = (idx + 1).toFloat() / (match.ball.trail.size + 1) * 0.38f
                                    drawCircle(Color.White.copy(alpha = alpha), radius = 5f + idx * 0.5f, center = Offset(sx(tx), sy(ty)))
                                }

                                val playerRadius = (w * 0.032f).coerceIn(12f, 19f)
                                labelPaint.textSize = playerRadius * 1.0f
                                namePaint.textSize = (playerRadius * 0.72f).coerceIn(10f, 14f)

                                // Draw Live On-Pitch Referee!
                                val refCx = sx(match.refX)
                                val refCy = sy(match.refY)
                                if (refCy in -playerRadius * 2f..(h + playerRadius * 2f)) {
                                    val refR = playerRadius * 0.90f
                                    drawCircle(Color.Black.copy(alpha = 0.34f), refR, Offset(refCx + 2f, refCy + 3f))
                                    drawCircle(Color(0xFF111827), refR, Offset(refCx, refCy))
                                    drawCircle(Color(0xFFFDE047), refR, Offset(refCx, refCy), style = Stroke(3.2f))
                                    // Referee card raised during foul!
                                    if (match.cardBannerTimer > 0f) {
                                        drawRect(
                                            color = if (match.cardIsRed) Color(0xFFEF4444) else Color(0xFFFACC15),
                                            topLeft = Offset(refCx + refR * 0.7f, refCy - refR * 1.4f),
                                            size = Size(refR * 0.7f, refR * 1.0f)
                                        )
                                    }
                                    labelPaint.color = android.graphics.Color.YELLOW
                                    labelPaint.textSize = refR * 0.78f
                                    drawContext.canvas.nativeCanvas.drawText("REF", refCx, refCy + labelPaint.textSize * 0.35f, labelPaint)
                                    labelPaint.textSize = playerRadius * 1.0f
                                }

                                // Draw 22 Players
                                for (p in match.players) {
                                    val cx = sx(p.x)
                                    val cy = sy(p.y)
                                    if (cy < -playerRadius * 3f || cy > h + playerRadius * 3f) continue

                                    val isControlled = p.id == match.controlledId
                                    val isCelebratingScorer = match.goalBannerTimer > 0f && p.id == match.celebrationScorerId
                                    val kit = if (p.isHome) homeKit else awayKit

                                    if (isCelebratingScorer) {
                                        val pulse = 1.6f + sin(match.goalBannerTimer * 14f) * 0.35f
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                listOf(CatStrategyGold.copy(alpha = 0.65f), Color.Transparent),
                                                center = Offset(cx, cy),
                                                radius = playerRadius * 3.6f * pulse
                                            ),
                                            radius = playerRadius * 3.6f * pulse,
                                            center = Offset(cx, cy)
                                        )
                                    }

                                    drawCircle(Color.Black.copy(alpha = 0.34f), playerRadius * 1.02f, Offset(cx + 2f, cy + 3f))

                                    if (isControlled && match.goalBannerTimer <= 0f) {
                                        val ringColor = if (match.tackleFlashTimer > 0f) CatArcadeCoral else CatStrategyGold
                                        drawCircle(ringColor.copy(alpha = 0.92f), playerRadius * 1.42f, Offset(cx, cy), style = Stroke(3.5f))

                                        val aimAngle = atan2(p.dirY.toDouble(), p.dirX.toDouble()).toFloat()
                                        val tip = Offset(cx + cos(aimAngle) * playerRadius * 1.95f, cy + sin(aimAngle) * playerRadius * 1.95f)
                                        val left = Offset(cx + cos(aimAngle - 0.34f) * playerRadius * 1.48f, cy + sin(aimAngle - 0.34f) * playerRadius * 1.48f)
                                        val right = Offset(cx + cos(aimAngle + 0.34f) * playerRadius * 1.48f, cy + sin(aimAngle + 0.34f) * playerRadius * 1.48f)
                                        val tri = Path().apply {
                                            moveTo(tip.x, tip.y)
                                            lineTo(left.x, left.y)
                                            lineTo(right.x, right.y)
                                            close()
                                        }
                                        drawPath(tri, color = ringColor)
                                    }

                                    val fillColor = if (p.position == SoccerPosition.GK) {
                                        if (p.isHome) Color(0xFFFACC15) else Color(0xFF94A3B8)
                                    } else kit.primary
                                    drawCircle(fillColor, playerRadius, Offset(cx, cy))
                                    // Render custom Home Kit pattern (Stripes / Sash / Hoops) live on pitch!
                                    if (p.isHome && p.position != SoccerPosition.GK && career.kitPattern > 0) {
                                        when (career.kitPattern) {
                                            1 -> {
                                                drawLine(kit.trim.copy(alpha = 0.65f), Offset(cx - playerRadius * 0.35f, cy - playerRadius * 0.72f), Offset(cx - playerRadius * 0.35f, cy + playerRadius * 0.72f), 2.5f)
                                                drawLine(kit.trim.copy(alpha = 0.65f), Offset(cx + playerRadius * 0.35f, cy - playerRadius * 0.72f), Offset(cx + playerRadius * 0.35f, cy + playerRadius * 0.72f), 2.5f)
                                            }
                                            2 -> {
                                                drawLine(kit.trim.copy(alpha = 0.72f), Offset(cx - playerRadius * 0.62f, cy - playerRadius * 0.62f), Offset(cx + playerRadius * 0.62f, cy + playerRadius * 0.62f), 4f)
                                            }
                                            3 -> {
                                                drawLine(kit.trim.copy(alpha = 0.65f), Offset(cx - playerRadius * 0.72f, cy - playerRadius * 0.28f), Offset(cx + playerRadius * 0.72f, cy - playerRadius * 0.28f), 2.5f)
                                                drawLine(kit.trim.copy(alpha = 0.65f), Offset(cx - playerRadius * 0.72f, cy + playerRadius * 0.28f), Offset(cx + playerRadius * 0.72f, cy + playerRadius * 0.28f), 2.5f)
                                            }
                                        }
                                    }
                                    drawCircle(kit.trim, playerRadius, Offset(cx, cy), style = Stroke(2.8f))

                                    labelPaint.color = if (
                                        p.position == SoccerPosition.GK ||
                                        fillColor == Color(0xFFFFB020) ||
                                        fillColor == Color(0xFF00D4FF) ||
                                        fillColor == Color(0xFFF8FAFC) ||
                                        fillColor == Color.White
                                    ) android.graphics.Color.BLACK else android.graphics.Color.WHITE

                                    drawContext.canvas.nativeCanvas.drawText(
                                        p.number.toString(),
                                        cx,
                                        cy + labelPaint.textSize * 0.36f,
                                        labelPaint
                                    )

                                    if (isControlled || isCelebratingScorer) {
                                        drawContext.canvas.nativeCanvas.drawText(
                                            "${p.name} (${p.ovr})",
                                            cx,
                                            cy + playerRadius * 2.25f,
                                            namePaint
                                        )
                                    }
                                }

                                val bx = sx(match.ball.x)
                                val by = sy(match.ball.y)
                                val ballR = (w * 0.020f).coerceIn(7f, 12f)
                                drawCircle(Color.Black.copy(alpha = 0.38f), ballR, Offset(bx + 2f, by + 3f))
                                drawCircle(Color.White, ballR, Offset(bx, by))
                                drawCircle(Color(0xFF111827), ballR * 0.42f, Offset(bx, by))
                                drawCircle(Color(0xFF111827), ballR, Offset(bx, by), style = Stroke(2f))
                            }
                            if (tick < 0) Unit
                        }

                        // Live 11v11 Full-Pitch Mini-Radar (includes yellow Referee dot!)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .width(50.dp)
                                .height(94.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xAA07111F))
                                .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .testTag("soccer_mini_radar")
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                                val tick = frameTick
                                val rw = size.width
                                val rh = size.height
                                val worldLen = DreamSoccerEngine.WORLD_LENGTH

                                drawLine(Color.White.copy(alpha = 0.35f), Offset(0f, rh * 0.5f), Offset(rw, rh * 0.5f), 1f)
                                val camTop = (match.cameraY / worldLen) * rh
                                val camH = (DreamSoccerEngine.VIEW_HEIGHT / worldLen) * rh
                                drawRect(Color.White.copy(alpha = 0.14f), Offset(0f, camTop), Size(rw, camH))

                                for (p in match.players) {
                                    val dotColor = when {
                                        p.id == match.controlledId -> CatStrategyGold
                                        p.isHome -> homeKit.primary
                                        else -> awayKit.primary
                                    }
                                    drawCircle(
                                        dotColor,
                                        radius = if (p.id == match.controlledId) 3.2f else 2.2f,
                                        center = Offset(p.x * rw, (p.y / worldLen) * rh)
                                    )
                                }
                                // Referee dot on radar
                                drawCircle(Color(0xFFFDE047), radius = 2.0f, center = Offset(match.refX * rw, (match.refY / worldLen) * rh))
                                drawCircle(Color.White, radius = 2.6f, center = Offset(match.ball.x * rw, (match.ball.y / worldLen) * rh))
                                if (tick < 0) Unit
                            }
                        }

                        ConfettiBurstOverlay(triggerKey = goalConfettiKey)

                        // Referee Yellow / Red Card Overlay Banner
                        if (match.cardBannerTimer > 0f) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (match.cardIsRed) Color(0xEE7F1D1D) else Color(0xEE713F12),
                                border = BorderStroke(2.dp, if (match.cardIsRed) Color(0xFFEF4444) else Color(0xFFFACC15)),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        Modifier
                                            .width(10.dp)
                                            .height(14.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(if (match.cardIsRed) Color(0xFFEF4444) else Color(0xFFFACC15))
                                    )
                                    Text(
                                        text = match.cardMessage,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        // Goal Celebration Banner
                        if (match.goalBannerTimer > 0f) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (match.goalBannerIsHome) Color(0xEA0B1228) else Color(0xEA2B0B16),
                                    border = BorderStroke(2.dp, if (match.goalBannerIsHome) CatStrategyGold else CatArcadeCoral)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(
                                                if (match.goalBannerIsHome) Icons.Rounded.Celebration else Icons.Rounded.SportsSoccer,
                                                contentDescription = null,
                                                tint = if (match.goalBannerIsHome) CatStrategyGold else CatArcadeCoral,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = match.goalBannerText,
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = if (match.goalBannerIsHome) CatStrategyGold else CatArcadeCoral,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        Text(
                                            text = match.goalBannerSub,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                        if (match.goalBannerIsHome && match.celebrationStyleTitle.isNotBlank()) {
                                            Text(
                                                text = "${match.celebrationStyleTitle} — ${match.celebrationStyleDesc}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SuccessGreen,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        }
                        }

                        val triggerPassAction: () -> Unit = {
                            val hadBall = match.ball.ownerId == match.controlledId
                            val passerName = controlledPlayer?.name ?: "Midfielder"
                            if (DreamSoccerEngine.triggerPassOrSwitch(match, joyX, joyY)) {
                                if (hadBall) {
                                    ArcadeSoundEngine.playKickPass()
                                    speakCommentary("Crisp pass from $passerName!", false)
                                } else {
                                    ArcadeSoundEngine.playTap()
                                }
                            }
                        }

                        val triggerShootAction: () -> Unit = {
                            val hadBall = match.ball.ownerId == match.controlledId
                            val actorName = controlledPlayer?.name ?: "Player"
                            val prevCards = match.homeYellowCards
                            val ok = DreamSoccerEngine.triggerShootOrTackle(match, joyX, joyY)
                            if (hadBall && ok) {
                                ArcadeSoundEngine.playPowerShot()
                                speakCommentary("$actorName strikes with power!", false)
                            } else if (!hadBall) {
                                if (match.homeYellowCards > prevCards) {
                                    ArcadeSoundEngine.playRefereeFoulWhistle()
                                    speakCommentary("Whistle blown! The referee books $actorName!", true)
                                } else {
                                    ArcadeSoundEngine.playSlideTackle()
                                    if (ok) speakCommentary("Clean sliding tackle by $actorName!", false)
                                }
                            }
                        }

                        val playerEnergy = (controlledPlayer?.energy ?: 1f).coerceIn(0f, 1f)
                        val energyPct = (playerEnergy * 100).toInt()

                        if (isLandscapeArena) {
                            // WIDESCREEN CONSOLE HANDHELD LAYOUT: Left Joystick | Full-Height Pitch | Right Action Deck
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .width(114.dp)
                                        .fillMaxHeight(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    VirtualSoccerJoystick(joyX = joyX, joyY = joyY, accent = homeKit.primary) { nx, ny ->
                                        joyX = nx; joyY = ny
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        if (controlledPlayer != null) {
                                            Text(controlledPlayer.name, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${controlledPlayer.ovr} OVR • $energyPct%", fontSize = 9.sp, fontFamily = MonoFont, fontWeight = FontWeight.ExtraBold, color = if (energyPct > 45) SuccessGreen else CatArcadeCoral)
                                        }
                                        Surface(
                                            onClick = { ArcadeSoundEngine.playTap(); showSubDialog = true },
                                            shape = RoundedCornerShape(8.dp),
                                            color = CatPuzzleCyan.copy(alpha = 0.2f),
                                            border = BorderStroke(1.dp, CatPuzzleCyan),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("soccer_btn_sub")
                                        ) {
                                            Text("SUB ($subsRemaining)", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = CatPuzzleCyan, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                        }
                                    }
                                }

                                pitchComposable(Modifier.weight(1f).fillMaxHeight())

                                Column(
                                    modifier = Modifier
                                        .width(126.dp)
                                        .fillMaxHeight(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        DlsActionButton("B", if (homeHasBall) "PASS" else "SWITCH", CatPuzzleCyan, "soccer_btn_pass", triggerPassAction)
                                        DlsActionButton("A", if (homeHasBall) "SHOOT" else "TACKLE", CatArcadeCoral, "soccer_btn_shoot", triggerShootAction)
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (isSprinting) CatStrategyGold else CatStrategyGold.copy(alpha = 0.22f))
                                            .border(1.5.dp, CatStrategyGold, RoundedCornerShape(14.dp))
                                            .pointerInput(homeHasBall, match) {
                                                awaitPointerEventScope {
                                                    while (true) {
                                                        awaitFirstDown(requireUnconsumed = false)
                                                        val downTime = System.currentTimeMillis()
                                                        isSprinting = true
                                                        waitForUpOrCancellation()
                                                        isSprinting = false
                                                        val heldMs = System.currentTimeMillis() - downTime
                                                        if (heldMs < 200L && match.ball.ownerId == match.controlledId) {
                                                            if (DreamSoccerEngine.triggerThroughBall(match, joyX, joyY)) {
                                                                ArcadeSoundEngine.playKickPass()
                                                                speakCommentary("Clever through ball slicing the defense!", false)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            .testTag("soccer_btn_sprint")
                                    ) {
                                        Text(
                                            text = if (homeHasBall) "C • SPRINT / LOB" else "C • SPRINT",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isSprinting) Color.Black else CatStrategyGold
                                        )
                                    }
                                }
                            }
                        } else {
                            // PORTRAIT LAYOUT: Top Full Pitch + Bottom Dual-Thumb Control Deck
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                pitchComposable(Modifier.fillMaxWidth().weight(1f))

                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        VirtualSoccerJoystick(joyX = joyX, joyY = joyY, accent = homeKit.primary) { nx, ny ->
                                            joyX = nx; joyY = ny
                                        }

                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.width(78.dp)
                                        ) {
                                            if (controlledPlayer != null) {
                                                Text(controlledPlayer.name, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${controlledPlayer.ovr} • $energyPct%", fontSize = 9.sp, fontFamily = MonoFont, fontWeight = FontWeight.ExtraBold, color = DreamSoccerCareer.tierColor(controlledPlayer.ovr))
                                            }
                                            Box(Modifier.width(58.dp).height(5.dp).clip(RoundedCornerShape(99.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                                                Box(Modifier.fillMaxHeight().fillMaxWidth(match.stamina.coerceIn(0f, 1f)).clip(RoundedCornerShape(99.dp)).background(if (match.stamina > 0.3f) SuccessGreen else CatArcadeCoral))
                                            }
                                            Surface(
                                                onClick = { ArcadeSoundEngine.playTap(); showSubDialog = true },
                                                shape = RoundedCornerShape(8.dp),
                                                color = CatPuzzleCyan.copy(alpha = 0.2f),
                                                border = BorderStroke(1.dp, CatPuzzleCyan),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("soccer_btn_sub")
                                            ) {
                                                Text("SUB ($subsRemaining)", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = CatPuzzleCyan, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                                            }
                                        }

                                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                DlsActionButton("B", if (homeHasBall) "PASS" else "SWITCH", CatPuzzleCyan, "soccer_btn_pass", triggerPassAction)
                                                DlsActionButton("A", if (homeHasBall) "SHOOT" else "TACKLE", CatArcadeCoral, "soccer_btn_shoot", triggerShootAction)
                                            }

                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .width(124.dp)
                                                    .height(40.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(if (isSprinting) CatStrategyGold else CatStrategyGold.copy(alpha = 0.22f))
                                                    .border(1.5.dp, CatStrategyGold, RoundedCornerShape(14.dp))
                                                    .pointerInput(homeHasBall, match) {
                                                        awaitPointerEventScope {
                                                            while (true) {
                                                                awaitFirstDown(requireUnconsumed = false)
                                                                val downTime = System.currentTimeMillis()
                                                                isSprinting = true
                                                                waitForUpOrCancellation()
                                                                isSprinting = false
                                                                val heldMs = System.currentTimeMillis() - downTime
                                                                if (heldMs < 200L && match.ball.ownerId == match.controlledId) {
                                                                    if (DreamSoccerEngine.triggerThroughBall(match, joyX, joyY)) {
                                                                        ArcadeSoundEngine.playKickPass()
                                                                        speakCommentary("Clever through ball slicing the defense!", false)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                    .testTag("soccer_btn_sprint")
                                            ) {
                                                Text(
                                                    text = if (homeHasBall) "C • SPRINT / LOB" else "C • HOLD SPRINT",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (isSprinting) Color.Black else CatStrategyGold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Interactive Direct Free Kick Overlay (Set Piece!)
        if (inFreeKick) {
            DirectFreeKickOverlay(
                takerName = match.freeKickTakerName.ifBlank { controlledPlayer?.name ?: "Zeddy" },
                takerShooting = match.freeKickTakerShooting,
                homeColor = homeKit.primary,
                awayColor = awayKit.primary,
                onCommentary = { line -> speakCommentary(line, true) },
                onFreeKickComplete = { scored ->
                    inFreeKick = false
                    DreamSoccerEngine.applyDirectFreeKickOutcome(match, scored)
                    if (scored) {
                        goalConfettiKey++
                        runtime.onScoreChange(match.scorePoints)
                    }
                    frameTick++
                }
            )
        }

        // Tactical Substitutions Modal
        if (showSubDialog) {
            SoccerSubstitutionDialog(
                match = match,
                bench = matchBench,
                usedBenchIds = usedBenchIds,
                onSubstitute = { outSlotIndex, incoming ->
                    val outName = match.players.firstOrNull { it.isHome && it.id == outSlotIndex }?.name ?: "Player"
                    if (DreamSoccerEngine.substitutePlayer(match, outSlotIndex, incoming)) {
                        usedBenchIds = usedBenchIds + incoming.playerId
                        ArcadeSoundEngine.playWhistleKickoff()
                        speakCommentary("Tactical substitution! Fresh legs as ${incoming.name} replaces $outName!", true)
                        frameTick++
                    }
                },
                onDismiss = { showSubDialog = false }
            )
        }

        // Interactive Cup Penalty Shootout Overlay when tied after 90' in a Knockout Cup!
        if (inPenaltyShootout) {
            CupPenaltyShootoutOverlay(
                homeClubName = career.clubName,
                awayClubName = awayKit.name,
                homeShort = career.clubShortCode,
                awayShort = awayKit.shortCode,
                homeColor = homeKit.primary,
                awayColor = awayKit.primary,
                onCommentary = { line -> speakCommentary(line, true) },
                onShootoutComplete = { homeWon, hPen, aPen ->
                    inPenaltyShootout = false
                    match.matchEnded = true
                    match.homeWon = homeWon
                    if (homeWon) match.scorePoints += 300
                    match.coinsEarned = DreamSoccerEngine.calculateMatchCoins(match) + 120
                    finishMatchAndReward("PEN $hPen-$aPen")
                }
            )
        }

        // Full-Screen Cup Final Trophy Lift Celebration Ceremony!
        val activeTrophy = trophyEvent
        if (activeTrophy != null) {
            TrophyLiftCelebrationOverlay(
                event = activeTrophy,
                confettiKey = trophyConfettiKey,
                onDismiss = {
                    trophyEvent = null
                    val pending = pendingVictorySummary
                    pendingVictorySummary = null
                    if (pending != null) {
                        runtime.onVictory(pending.first, pending.second)
                    }
                }
            )
        }
    }
}

@Composable
private fun SoccerModeTab(label: String, selected: Boolean, accent: Color, testTag: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = { ArcadeSoundEngine.playTap(); onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.height(34.dp).testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun VirtualSoccerJoystick(joyX: Float, joyY: Float, accent: Color, onVectorChange: (Float, Float) -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
            .background(Color(0xFF0E162B))
            .border(2.dp, accent.copy(alpha = 0.45f), CircleShape)
            .pointerInput(Unit) {
                val maxRadius = size.width * 0.36f
                val center = Offset(size.width / 2f, size.height / 2f)
                detectDragGestures(
                    onDragStart = { offset ->
                        val dx = offset.x - center.x; val dy = offset.y - center.y
                        val dist = hypot(dx, dy).coerceAtLeast(1f)
                        val clamped = dist.coerceAtMost(maxRadius)
                        onVectorChange((dx / dist) * (clamped / maxRadius), (dy / dist) * (clamped / maxRadius))
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val dx = change.position.x - center.x; val dy = change.position.y - center.y
                        val dist = hypot(dx, dy).coerceAtLeast(1f)
                        val clamped = dist.coerceAtMost(maxRadius)
                        onVectorChange((dx / dist) * (clamped / maxRadius), (dy / dist) * (clamped / maxRadius))
                    },
                    onDragEnd = { onVectorChange(0f, 0f) },
                    onDragCancel = { onVectorChange(0f, 0f) }
                )
            }
            .testTag("soccer_joystick")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.width * 0.34f
            drawCircle(accent.copy(alpha = 0.14f), radius = maxR * 0.72f, center = c)
            val knobPos = Offset(c.x + joyX * maxR, c.y + joyY * maxR)
            drawCircle(accent, radius = size.width * 0.21f, center = knobPos)
            drawCircle(Color.White.copy(alpha = 0.85f), radius = size.width * 0.21f, center = knobPos, style = Stroke(3f))
        }
    }
}

@Composable
private fun DlsActionButton(letter: String, label: String, color: Color, testTag: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = color.copy(alpha = 0.22f),
        border = BorderStroke(2.dp, color),
        modifier = Modifier.size(56.dp).testTag(testTag)
    ) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(letter, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White, lineHeight = 16.sp)
            Text(label, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = color, lineHeight = 10.sp)
        }
    }
}
