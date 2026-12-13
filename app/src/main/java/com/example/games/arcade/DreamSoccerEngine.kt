package com.example.games.arcade

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

data class ClubKit(
    val name: String,
    val shortCode: String,
    val primary: Color,
    val trim: Color
)

data class SoccerPlayer(
    val id: Int,
    val isHome: Boolean,
    var number: Int,
    var name: String,
    val position: SoccerPosition,
    var ovr: Int,
    var pace: Int,
    var shooting: Int,
    var passing: Int,
    var defending: Int,
    val homeX: Float,
    val homeY: Float,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var dirX: Float = 0f,
    var dirY: Float = -1f,
    var tackleCooldown: Float = 0f,
    var energy: Float = 1f
)

data class SoccerBall(
    var x: Float = 0.5f,
    var y: Float = 1.05f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var ownerId: Int? = null,
    var lastTouchHome: Boolean = true,
    var trail: List<Pair<Float, Float>> = emptyList()
)

data class SoccerMatchState(
    val players: List<SoccerPlayer>,
    val ball: SoccerBall,
    var controlledId: Int = 9, // Home Striker #9 starts at kickoff
    var cameraY: Float = 0.525f, // Top edge of visible window (viewport height = 1.05f out of 2.10f)
    var homeGoals: Int = 0,
    var awayGoals: Int = 0,
    var awayOvr: Int = 68,
    var elapsedSec: Float = 0f,
    val matchDurationSec: Float = 90f,
    var isGoldenGoal: Boolean = false,
    var goalBannerTimer: Float = 0f,
    var goalBannerText: String = "",
    var goalBannerSub: String = "",
    var goalBannerIsHome: Boolean = true,
    var celebrationScorerId: Int? = null,
    var celebrationStyleTitle: String = "",
    var celebrationStyleDesc: String = "",
    var lastScorerName: String = "",
    var stamina: Float = 1f,
    var scorePoints: Int = 0,
    var passesCompleted: Int = 0,
    var shotsOnTarget: Int = 0,
    var steals: Int = 0,
    var coinsEarned: Int = 0,
    var tackleFlashTimer: Float = 0f,
    var matchEnded: Boolean = false,
    var homeWon: Boolean = false,
    var aiDecisionTimer: Float = 0f,
    var refX: Float = 0.28f,
    var refY: Float = 1.05f,
    var cardBannerTimer: Float = 0f,
    var cardIsRed: Boolean = false,
    var cardMessage: String = "",
    var homeYellowCards: Int = 0,
    var awayYellowCards: Int = 0,
    var isKnockoutCup: Boolean = false,
    var penaltyShootoutTriggered: Boolean = false,
    val matchScorers: MutableList<String> = mutableListOf(),
    var subsUsed: Int = 0,
    var freeKickPending: Boolean = false,
    var freeKickTakerName: String = "",
    var freeKickTakerShooting: Int = 78,
    var freeKickCooldown: Float = 0f
)

object DreamSoccerKits {
    val homeKits = listOf(
        ClubKit("Zeddy FC", "ZFC", Color(0xFF00D4FF), Color(0xFF0A1931)),
        ClubKit("Royal Gold", "RYL", Color(0xFFFFB020), Color(0xFF18181B)),
        ClubKit("Emerald XI", "EMD", Color(0xFF00E096), Color(0xFF064E3B)),
        ClubKit("Violet Stars", "VLT", Color(0xFFA855F7), Color(0xFF1E1B4B))
    )

    val awayClubs = listOf(
        ClubKit("Metro Utd", "MTR", Color(0xFFFF3D71), Color(0xFFFFFFFF)),
        ClubKit("Solaris FC", "SOL", Color(0xFFF97316), Color(0xFF111827)),
        ClubKit("Titan Ath", "TTN", Color(0xFFE11D48), Color(0xFFFDE047)),
        ClubKit("Vortex City", "VTX", Color(0xFFEC4899), Color(0xFFFFFFFF)),
        ClubKit("Apex Legends", "APX", Color(0xFFEF4444), Color(0xFF111827)),
        ClubKit("Real Galaxy", "RGX", Color(0xFFFFFFFF), Color(0xFF1D4ED8))
    )

    fun divisionName(stage: Int): String = when (stage) {
        1 -> "Academy Division"
        2 -> "Division 3"
        3 -> "Division 2"
        4 -> "Division 1"
        5 -> "Elite Division"
        6 -> "Champions Cup"
        else -> "World Legends S$stage"
    }

    fun awayClubForStage(stage: Int): ClubKit = awayClubs[(stage - 1) % awayClubs.size]

    fun awayTeamOvr(stage: Int, difficulty: Int): Int =
        (63 + (stage - 1) * 5 + (difficulty - 1) * 4).coerceIn(64, 95)
}

object DreamSoccerEngine {

    const val WORLD_LENGTH = DreamSoccerCareer.WORLD_LENGTH // 2.10f
    const val VIEW_HEIGHT = 1.08f
    const val GOAL_LEFT = 0.35f
    const val GOAL_RIGHT = 0.65f
    const val PITCH_PAD_X = 0.04f
    const val PITCH_PAD_Y = 0.04f

    private val awayNames = listOf(
        "A. Novak", "R. Costa", "M. Kone", "L. Weber", "D. Park",
        "H. Rossi", "K. Sato", "T. Vance", "F. Torres", "V. Drago", "N. Sterling"
    )

    fun createMatch(
        homeSquad: List<SquadMember>,
        stage: Int,
        difficulty: Int,
        awayOvrOverride: Int? = null,
        formationId: String = "4-3-3",
        isKnockoutCup: Boolean = false
    ): SoccerMatchState {
        val awayOvr = awayOvrOverride ?: DreamSoccerKits.awayTeamOvr(stage, difficulty)
        val players = build22Players(homeSquad, awayOvr, formationId)
        val ball = SoccerBall(x = 0.5f, y = WORLD_LENGTH * 0.5f + 0.02f, ownerId = 9, lastTouchHome = true)
        return SoccerMatchState(
            players = players,
            ball = ball,
            controlledId = 9,
            cameraY = (WORLD_LENGTH - VIEW_HEIGHT) * 0.5f,
            awayOvr = awayOvr,
            isKnockoutCup = isKnockoutCup
        )
    }

    private fun build22Players(
        homeSquad: List<SquadMember>,
        awayOvr: Int,
        formationId: String
    ): List<SoccerPlayer> {
        val homeSlots = DreamSoccerCareer.formationForId(formationId)
        val awaySlots = DreamSoccerCareer.formation433
        val squadBySlot = homeSquad.associateBy { it.slotIndex }

        val homePlayers = homeSlots.map { slot ->
            val m = squadBySlot[slot.slotIndex] ?: DreamSoccerCareer.defaultStartingXi()[slot.slotIndex]
            SoccerPlayer(
                id = slot.slotIndex,
                isHome = true,
                number = m.number,
                name = m.name,
                position = slot.position,
                ovr = m.ovr,
                pace = m.pace,
                shooting = m.shooting,
                passing = m.passing,
                defending = m.defending,
                homeX = slot.homeX,
                homeY = slot.homeY,
                x = slot.homeX,
                y = slot.homeY,
                dirX = 0f,
                dirY = -1f
            )
        }

        val awayPlayers = awaySlots.mapIndexed { idx, slot ->
            val mirrorX = 1f - slot.homeX
            val mirrorY = WORLD_LENGTH - slot.homeY
            val jitter = ((idx * 7) % 5) - 2
            val pOvr = (awayOvr + jitter).coerceIn(60, 96)
            SoccerPlayer(
                id = 11 + idx,
                isHome = false,
                number = slot.defaultNumber,
                name = awayNames[idx % awayNames.size],
                position = slot.position,
                ovr = pOvr,
                pace = pOvr,
                shooting = pOvr,
                passing = pOvr,
                defending = pOvr,
                homeX = mirrorX,
                homeY = mirrorY,
                x = mirrorX,
                y = mirrorY,
                dirX = 0f,
                dirY = 1f
            )
        }

        return homePlayers + awayPlayers
    }

    fun resetKickoff(state: SoccerMatchState, homeKickoff: Boolean) {
        for (p in state.players) {
            p.x = p.homeX
            p.y = p.homeY
            p.vx = 0f
            p.vy = 0f
            p.dirX = 0f
            p.dirY = if (p.isHome) -1f else 1f
            p.tackleCooldown = 0.25f
        }
        state.ball.x = 0.5f
        state.ball.y = if (homeKickoff) WORLD_LENGTH * 0.5f + 0.03f else WORLD_LENGTH * 0.5f - 0.03f
        state.ball.vx = 0f
        state.ball.vy = 0f
        state.ball.ownerId = if (homeKickoff) 9 else 20 // Home ST (#9) or Away ST
        state.ball.lastTouchHome = homeKickoff
        state.ball.trail = emptyList()
        state.controlledId = 9
    }

    /**
     * Live in-match substitution: swaps an on-pitch Home player with a fresh 100% energy bench star (max 5/match).
     */
    fun substitutePlayer(state: SoccerMatchState, outSlotIndex: Int, incoming: SquadMember): Boolean {
        if (state.subsUsed >= 5) return false
        val target = state.players.firstOrNull { it.isHome && it.id == outSlotIndex } ?: return false
        target.name = incoming.name
        target.number = incoming.number
        target.ovr = incoming.ovr
        target.pace = incoming.pace
        target.shooting = incoming.shooting
        target.passing = incoming.passing
        target.defending = incoming.defending
        target.energy = 1f
        target.tackleCooldown = 0f
        state.subsUsed++
        return true
    }

    /**
     * Resolves an interactive Direct Free Kick awarded in the attacking third.
     */
    fun applyDirectFreeKickOutcome(state: SoccerMatchState, scored: Boolean) {
        state.freeKickPending = false
        state.freeKickCooldown = 14f
        if (scored) {
            state.homeGoals++
            state.scorePoints += 160
            val scorer = state.players.firstOrNull { it.isHome && it.name == state.freeKickTakerName }
                ?: state.players.firstOrNull { it.id == state.controlledId }
                ?: state.players[9]
            state.celebrationScorerId = scorer.id
            state.lastScorerName = scorer.name
            state.matchScorers.add(scorer.name)
            state.celebrationStyleTitle = "TOP BINS FREE KICK!"
            state.celebrationStyleDesc = "Unstoppable curled set piece over the wall!"
            state.goalBannerIsHome = true
            state.goalBannerText = "FREE KICK GOAL!!!"
            state.goalBannerSub = "#${scorer.number} ${scorer.name} (${scorer.ovr} OVR) • ${state.homeGoals} - ${state.awayGoals}"
            state.goalBannerTimer = 2.4f
        } else {
            val awayGk = state.players.firstOrNull { !it.isHome && it.position == SoccerPosition.GK }
            state.ball.ownerId = awayGk?.id
            state.ball.lastTouchHome = false
            state.ball.vx = 0f
            state.ball.vy = 0f
            state.ball.x = 0.5f
            state.ball.y = 0.14f
        }
    }

    /**
     * Button A: Power Shot toward Away Goal (scaled by player's Shooting rating!) or Slide Tackle when defending.
     */
    fun triggerShootOrTackle(state: SoccerMatchState, joyX: Float, joyY: Float): Boolean {
        if (state.goalBannerTimer > 0f || state.matchEnded) return false
        val controlled = state.players.firstOrNull { it.id == state.controlledId } ?: return false

        if (state.ball.ownerId == controlled.id) {
            val aimX = (0.5f + joyX * 0.145f).coerceIn(GOAL_LEFT + 0.015f, GOAL_RIGHT - 0.015f)
            val targetY = PITCH_PAD_Y - 0.02f
            val dx = aimX - state.ball.x
            val dy = targetY - state.ball.y
            val dist = hypot(dx, dy).coerceAtLeast(0.001f)
            val shootFactor = 0.85f + (controlled.shooting / 100f) * 0.42f
            val shotSpeed = 1.05f * shootFactor + (if (state.stamina > 0.25f) 0.12f else 0f)

            state.ball.ownerId = null
            state.ball.vx = (dx / dist) * shotSpeed
            state.ball.vy = (dy / dist) * shotSpeed
            state.ball.lastTouchHome = true
            controlled.tackleCooldown = 0.35f
            if (controlled.y < WORLD_LENGTH * 0.55f) {
                state.shotsOnTarget++
                state.scorePoints += 25
            }
            return true
        } else {
            val dx = state.ball.x - controlled.x
            val dy = state.ball.y - controlled.y
            val dist = hypot(dx, dy).coerceAtLeast(0.001f)
            val defFactor = 0.85f + (controlled.defending / 100f) * 0.35f
            val lunge = 0.06f * defFactor
            controlled.x = (controlled.x + (dx / dist) * lunge).coerceIn(PITCH_PAD_X, 1f - PITCH_PAD_X)
            controlled.y = (controlled.y + (dy / dist) * lunge).coerceIn(PITCH_PAD_Y, WORLD_LENGTH - PITCH_PAD_Y)
            state.tackleFlashTimer = 0.22f

            val stealReach = 0.095f * defFactor
            if (dist < stealReach) {
                val prevOwner = state.ball.ownerId?.let { id -> state.players.firstOrNull { it.id == id } }
                if (prevOwner != null && !prevOwner.isHome) {
                    prevOwner.tackleCooldown = 0.90f
                    state.steals++
                    state.scorePoints += 20
                }
                state.ball.ownerId = controlled.id
                state.ball.lastTouchHome = true
                state.ball.vx = 0f
                state.ball.vy = 0f
                return true
            } else {
                // Late reckless slide tackle clips opponent -> Referee blows whistle & shows Yellow/Red Card!
                val clippedOpp = state.players.firstOrNull {
                    !it.isHome && it.position != SoccerPosition.GK &&
                        hypot(it.x - controlled.x, it.y - controlled.y) < 0.072f
                }
                if (clippedOpp != null && state.cardBannerTimer <= 0f && Random.nextFloat() < 0.34f) {
                    state.homeYellowCards++
                    state.cardIsRed = state.homeYellowCards >= 3 && state.homeYellowCards % 3 == 0
                    state.cardMessage = if (state.cardIsRed) {
                        "RED CARD! #${controlled.number} ${controlled.name} — Reckless Tackle!"
                    } else {
                        "YELLOW CARD! #${controlled.number} ${controlled.name} — Free Kick!"
                    }
                    state.cardBannerTimer = 1.9f
                    controlled.tackleCooldown = 1.25f
                    state.ball.ownerId = clippedOpp.id
                    state.ball.lastTouchHome = false
                    return false
                }
            }
        }
        return false
    }

    /**
     * Button B: Smart Pass to open teammate (driven by Passing rating) or Switch to nearest defender.
     */
    fun triggerPassOrSwitch(state: SoccerMatchState, joyX: Float, joyY: Float): Boolean {
        if (state.goalBannerTimer > 0f || state.matchEnded) return false
        val controlled = state.players.firstOrNull { it.id == state.controlledId } ?: return false

        if (state.ball.ownerId == controlled.id) {
            val teammates = state.players.filter { it.isHome && it.id != controlled.id && it.position != SoccerPosition.GK }
            val hasJoy = hypot(joyX, joyY) > 0.18f
            val aimDirX = if (hasJoy) joyX else controlled.dirX
            val aimDirY = if (hasJoy) joyY else controlled.dirY
            val aimLen = hypot(aimDirX, aimDirY).coerceAtLeast(0.001f)
            val ux = aimDirX / aimLen
            val uy = aimDirY / aimLen

            val target = teammates.maxByOrNull { tm ->
                val dx = tm.x - controlled.x
                val dy = tm.y - controlled.y
                val d = hypot(dx, dy).coerceAtLeast(0.01f)
                val align = (dx / d) * ux + (dy / d) * uy
                val forwardBonus = if (tm.y < controlled.y) 0.35f else 0f
                val rangePenalty = if (d > 0.85f) 0.55f else d * 0.32f
                align * 2.2f + forwardBonus - rangePenalty
            } ?: return false

            val leadX = (target.x + target.vx * 0.22f).coerceIn(0.07f, 0.93f)
            val leadY = (target.y + target.vy * 0.22f - 0.03f).coerceIn(0.10f, WORLD_LENGTH - 0.10f)
            val dx = leadX - state.ball.x
            val dy = leadY - state.ball.y
            val dist = hypot(dx, dy).coerceAtLeast(0.001f)
            val passBoost = 0.88f + (controlled.passing / 100f) * 0.26f
            val passSpeed = ((0.76f + dist * 0.36f) * passBoost).coerceIn(0.68f, 1.12f)

            state.ball.ownerId = null
            state.ball.vx = (dx / dist) * passSpeed
            state.ball.vy = (dy / dist) * passSpeed
            state.ball.lastTouchHome = true
            controlled.tackleCooldown = 0.32f
            state.controlledId = target.id
            state.passesCompleted++
            state.scorePoints += 10
            return true
        } else {
            val nearest = state.players
                .filter { it.isHome && it.position != SoccerPosition.GK }
                .minByOrNull { hypot(it.x - state.ball.x, it.y - state.ball.y) }
            if (nearest != null) {
                state.controlledId = nearest.id
                return true
            }
        }
        return false
    }

    /**
     * Button C (tap with ball): Attacking Through-Ball ahead of your furthest forward!
     */
    fun triggerThroughBall(state: SoccerMatchState, joyX: Float, joyY: Float): Boolean {
        if (state.goalBannerTimer > 0f || state.matchEnded) return false
        val controlled = state.players.firstOrNull { it.id == state.controlledId } ?: return false
        if (state.ball.ownerId != controlled.id) return false

        val forwardTarget = state.players
            .filter { it.isHome && it.id != controlled.id && it.position != SoccerPosition.GK }
            .minByOrNull { it.y + abs(it.x - (controlled.x + joyX * 0.35f)) * 0.4f } ?: return false

        val targetX = (forwardTarget.x + joyX * 0.14f).coerceIn(0.10f, 0.90f)
        val targetY = (forwardTarget.y - 0.22f).coerceIn(0.14f, WORLD_LENGTH - 0.20f)
        val dx = targetX - state.ball.x
        val dy = targetY - state.ball.y
        val dist = hypot(dx, dy).coerceAtLeast(0.001f)
        val speed = (0.94f + (controlled.passing / 100f) * 0.20f).coerceIn(0.90f, 1.22f)

        state.ball.ownerId = null
        state.ball.vx = (dx / dist) * speed
        state.ball.vy = (dy / dist) * speed
        state.ball.lastTouchHome = true
        controlled.tackleCooldown = 0.35f
        state.controlledId = forwardTarget.id
        state.passesCompleted++
        state.scorePoints += 15
        return true
    }

    fun calculateMatchCoins(state: SoccerMatchState): Int {
        val winBonus = if (state.homeWon) 250 else 85
        val cleanSheet = if (state.homeWon && state.awayGoals == 0) 100 else 0
        return winBonus + cleanSheet + state.homeGoals * 65 + state.steals * 15 + state.passesCompleted * 5
    }

    /**
     * Advances 11v11 simulation by dt seconds.
     * Returns: 0 = none, 1 = home goal, 2 = away goal, 3 = full-time match ended, 4 = diving GK save, 6 = Cup Penalty Shootout, 7 = Direct Free Kick!
     */
    fun step(
        state: SoccerMatchState,
        dt: Float,
        joyX: Float,
        joyY: Float,
        sprinting: Boolean,
        difficulty: Int,
        stage: Int
    ): Int {
        if (state.matchEnded || state.penaltyShootoutTriggered || state.freeKickPending) return 0

        if (state.tackleFlashTimer > 0f) {
            state.tackleFlashTimer = (state.tackleFlashTimer - dt).coerceAtLeast(0f)
        }
        if (state.cardBannerTimer > 0f) {
            state.cardBannerTimer = (state.cardBannerTimer - dt).coerceAtLeast(0f)
        }
        if (state.freeKickCooldown > 0f) {
            state.freeKickCooldown = (state.freeKickCooldown - dt).coerceAtLeast(0f)
        }

        // Live On-Pitch Referee movement: keeps realistic diagonal officiating line near the ball
        val refTargetX = if (state.ball.x > 0.5f) (state.ball.x - 0.19f).coerceAtLeast(0.09f)
        else (state.ball.x + 0.19f).coerceAtMost(0.91f)
        val refTargetY = (state.ball.y + 0.06f).coerceIn(0.18f, WORLD_LENGTH - 0.18f)
        val rdx = refTargetX - state.refX
        val rdy = refTargetY - state.refY
        val rd = hypot(rdx, rdy)
        if (rd > 0.01f) {
            val rStep = minOf(0.29f * dt, rd)
            state.refX += (rdx / rd) * rStep
            state.refY += (rdy / rd) * rStep
        }

        if (state.goalBannerTimer > 0f) {
            state.goalBannerTimer = (state.goalBannerTimer - dt).coerceAtLeast(0f)
            // Real-game on-pitch celebration choreography!
            val scorer = state.celebrationScorerId?.let { id -> state.players.firstOrNull { it.id == id } }
            if (scorer != null) {
                val cornerX = if (scorer.x < 0.5f) 0.14f else 0.86f
                val cornerY = if (scorer.isHome) 0.24f else WORLD_LENGTH - 0.24f
                moveToward(scorer, cornerX, cornerY, 0.34f, dt)
                scorer.x = (scorer.x + scorer.vx * dt).coerceIn(PITCH_PAD_X, 1f - PITCH_PAD_X)
                scorer.y = (scorer.y + scorer.vy * dt).coerceIn(PITCH_PAD_Y, WORLD_LENGTH - PITCH_PAD_Y)

                val celebrators = state.players
                    .filter { it.isHome == scorer.isHome && it.id != scorer.id && it.position != SoccerPosition.GK }
                    .sortedBy { hypot(it.x - scorer.x, it.y - scorer.y) }
                    .take(4)
                celebrators.forEachIndexed { idx, mate ->
                    val angle = idx * 1.55f + state.goalBannerTimer * 2.2f
                    val tx = (scorer.x + cos(angle) * 0.09f).coerceIn(0.08f, 0.92f)
                    val ty = (scorer.y + sin(angle) * 0.09f).coerceIn(0.10f, WORLD_LENGTH - 0.10f)
                    moveToward(mate, tx, ty, 0.30f, dt)
                    mate.x = (mate.x + mate.vx * dt).coerceIn(PITCH_PAD_X, 1f - PITCH_PAD_X)
                    mate.y = (mate.y + mate.vy * dt).coerceIn(PITCH_PAD_Y, WORLD_LENGTH - PITCH_PAD_Y)
                }

                val celebCamY = (scorer.y - VIEW_HEIGHT * 0.48f).coerceIn(0f, WORLD_LENGTH - VIEW_HEIGHT)
                state.cameraY += (celebCamY - state.cameraY) * (dt * 5.5f).coerceAtMost(1f)
            }

            if (state.goalBannerTimer <= 0f) {
                state.celebrationScorerId = null
                if (state.isGoldenGoal) {
                    finalizeMatch(state)
                    return 3
                }
                resetKickoff(state, homeKickoff = !state.goalBannerIsHome)
            }
            return 0
        }

        state.elapsedSec += dt
        if (!state.isGoldenGoal && state.elapsedSec >= state.matchDurationSec) {
            if (state.homeGoals == state.awayGoals) {
                if (state.isKnockoutCup) {
                    state.penaltyShootoutTriggered = true
                    return 6
                }
                state.isGoldenGoal = true
            } else {
                finalizeMatch(state)
                return 3
            }
        }

        for (p in state.players) {
            if (p.tackleCooldown > 0f) p.tackleCooldown = (p.tackleCooldown - dt).coerceAtLeast(0f)
        }

        val joyMag = hypot(joyX, joyY)
        val isActiveSprint = sprinting && joyMag > 0.15f && state.stamina > 0.05f
        state.stamina = if (isActiveSprint) {
            (state.stamina - dt * 0.32f).coerceAtLeast(0f)
        } else {
            (state.stamina + dt * 0.22f).coerceAtMost(1f)
        }

        val aiDifficultyMult = (0.84f + (difficulty - 1) * 0.09f).coerceIn(0.82f, 1.08f)

        // Auto-switch to Home outfield player if they gain possession
        val currentOwner = state.ball.ownerId?.let { id -> state.players.firstOrNull { it.id == id } }
        if (currentOwner != null && currentOwner.isHome && currentOwner.position != SoccerPosition.GK) {
            state.controlledId = currentOwner.id
        }

        // Only the 2 closest Away outfielders press the ball — the other 8 hold 4-3-3 tactical shape!
        val awayPressIds = state.players
            .filter { !it.isHome && it.position != SoccerPosition.GK }
            .sortedBy { hypot(it.x - state.ball.x, it.y - state.ball.y) }
            .take(2)
            .map { it.id }
            .toSet()

        val homeHasBall = currentOwner?.isHome == true || (currentOwner == null && state.ball.lastTouchHome)
        val ballProgressY = state.ball.y - (WORLD_LENGTH * 0.5f) // negative = Home attacking, positive = Away attacking

        for (p in state.players) {
            if (p.position != SoccerPosition.GK) {
                val drainRate = if (p.id == state.controlledId && isActiveSprint) 0.0095f else 0.0040f
                p.energy = (p.energy - drainRate * dt).coerceAtLeast(0.25f)
            }
            val energyFactor = 0.78f + p.energy * 0.22f
            val paceSpeed = (0.21f + (p.pace / 100f) * 0.15f) * energyFactor // Scales realistically with fatigue!

            if (p.id == state.controlledId && p.isHome) {
                val speed = paceSpeed * (if (isActiveSprint) 1.38f else 1.0f) *
                    (if (state.ball.ownerId == p.id) 0.94f else 1.0f)
                if (joyMag > 0.08f) {
                    val nx = joyX / joyMag
                    val ny = joyY / joyMag
                    val scale = joyMag.coerceAtMost(1f)
                    p.vx = nx * speed * scale
                    p.vy = ny * speed * scale
                    p.dirX = nx
                    p.dirY = ny
                } else {
                    p.vx = 0f
                    p.vy = 0f
                }
            } else if (p.position == SoccerPosition.GK) {
                val targetX = state.ball.x.coerceIn(GOAL_LEFT + 0.02f, GOAL_RIGHT - 0.02f)
                val baseY = if (p.isHome) WORLD_LENGTH - 0.11f else 0.11f
                val stepOut = if (p.isHome) {
                    if (state.ball.y > WORLD_LENGTH - 0.45f) -0.06f else 0f
                } else {
                    if (state.ball.y < 0.45f) 0.06f else 0f
                }
                val gkSpeed = (0.24f + (p.defending / 100f) * 0.14f) * (if (p.isHome) 1f else aiDifficultyMult)
                moveToward(p, targetX, baseY + stepOut, gkSpeed, dt)
            } else if (p.isHome) {
                // Tactical 4-3-3 Home Teammate AI
                val attackPush = when (p.position) {
                    SoccerPosition.FWD -> if (homeHasBall) -0.52f else -0.14f
                    SoccerPosition.MID -> if (homeHasBall) -0.36f else 0.06f
                    SoccerPosition.DEF -> if (homeHasBall) -0.22f else 0.12f
                    SoccerPosition.GK -> 0f
                }
                val targetX = (p.homeX + (state.ball.x - 0.5f) * 0.22f).coerceIn(0.08f, 0.92f)
                val targetY = (p.homeY + attackPush + ballProgressY * 0.42f).coerceIn(0.18f, WORLD_LENGTH - 0.20f)
                moveToward(p, targetX, targetY, paceSpeed * 0.88f, dt)
            } else {
                // Tactical 4-3-3 Away Opponent AI
                val aiSpeed = paceSpeed * 0.84f * aiDifficultyMult
                if (state.ball.ownerId == p.id) {
                    val goalTargetX = if (p.x < 0.5f) 0.42f else 0.58f
                    moveToward(p, goalTargetX, WORLD_LENGTH - 0.18f, aiSpeed * 0.94f, dt)
                } else if (p.id in awayPressIds) {
                    moveToward(p, state.ball.x, state.ball.y, aiSpeed * 1.02f, dt)
                } else {
                    val awayHasBall = currentOwner?.isHome == false
                    val push = when (p.position) {
                        SoccerPosition.FWD -> if (awayHasBall) 0.48f else 0.12f
                        SoccerPosition.MID -> if (awayHasBall) 0.34f else -0.06f
                        SoccerPosition.DEF -> if (awayHasBall) 0.20f else -0.12f
                        SoccerPosition.GK -> 0f
                    }
                    val targetX = (p.homeX + (state.ball.x - 0.5f) * 0.20f).coerceIn(0.08f, 0.92f)
                    val targetY = (p.homeY + push + ballProgressY * 0.40f).coerceIn(0.20f, WORLD_LENGTH - 0.20f)
                    moveToward(p, targetX, targetY, aiSpeed * 0.85f, dt)
                }
            }

            p.x = (p.x + p.vx * dt).coerceIn(PITCH_PAD_X, 1f - PITCH_PAD_X)
            p.y = (p.y + p.vy * dt).coerceIn(PITCH_PAD_Y, WORLD_LENGTH - PITCH_PAD_Y)
        }

        // Soft separation so 22 players stay readable on the pitch
        for (i in state.players.indices) {
            for (j in i + 1 until state.players.size) {
                val a = state.players[i]
                val b = state.players[j]
                val dx = b.x - a.x
                val dy = b.y - a.y
                val d = hypot(dx, dy)
                val minDist = 0.052f
                if (d in 0.0001f..minDist) {
                    val push = (minDist - d) * 0.45f
                    val nx = dx / d
                    val ny = dy / d
                    a.x = (a.x - nx * push).coerceIn(PITCH_PAD_X, 1f - PITCH_PAD_X)
                    a.y = (a.y - ny * push).coerceIn(PITCH_PAD_Y, WORLD_LENGTH - PITCH_PAD_Y)
                    b.x = (b.x + nx * push).coerceIn(PITCH_PAD_X, 1f - PITCH_PAD_X)
                    b.y = (b.y + ny * push).coerceIn(PITCH_PAD_Y, WORLD_LENGTH - PITCH_PAD_Y)
                }
            }
        }

        // Goalkeeper quick distribution upfield
        val ownerNow = state.ball.ownerId?.let { id -> state.players.firstOrNull { it.id == id } }
        if (ownerNow != null && ownerNow.position == SoccerPosition.GK) {
            val teammate = state.players
                .filter { it.isHome == ownerNow.isHome && it.position == SoccerPosition.MID }
                .randomOrNull()
            if (teammate != null) {
                val dx = teammate.x - ownerNow.x
                val dy = teammate.y - ownerNow.y
                val d = hypot(dx, dy).coerceAtLeast(0.001f)
                state.ball.ownerId = null
                state.ball.vx = (dx / d) * 0.92f
                state.ball.vy = (dy / d) * 0.92f
                ownerNow.tackleCooldown = 0.55f
                if (ownerNow.isHome) state.controlledId = teammate.id
            }
        }

        // Away AI Shooting & Passing decisions
        state.aiDecisionTimer += dt
        if (ownerNow != null && !ownerNow.isHome && ownerNow.position != SoccerPosition.GK && state.aiDecisionTimer >= 0.46f) {
            state.aiDecisionTimer = 0f
            if (ownerNow.y > WORLD_LENGTH - 0.55f) {
                val aimX = Random.nextFloat() * (GOAL_RIGHT - GOAL_LEFT - 0.04f) + GOAL_LEFT + 0.02f
                val dx = aimX - ownerNow.x
                val dy = (WORLD_LENGTH - 0.02f) - ownerNow.y
                val d = hypot(dx, dy).coerceAtLeast(0.001f)
                val speed = (0.88f + (ownerNow.shooting / 100f) * 0.25f) * aiDifficultyMult
                state.ball.ownerId = null
                state.ball.vx = (dx / d) * speed
                state.ball.vy = (dy / d) * speed
                state.ball.lastTouchHome = false
                ownerNow.tackleCooldown = 0.45f
            } else if (Random.nextFloat() < 0.36f) {
                val forwardMate = state.players
                    .filter { !it.isHome && it.id != ownerNow.id && it.position != SoccerPosition.GK && it.y > ownerNow.y + 0.05f }
                    .minByOrNull { hypot(it.x - ownerNow.x, it.y - ownerNow.y) }
                if (forwardMate != null) {
                    val dx = forwardMate.x - ownerNow.x
                    val dy = forwardMate.y - ownerNow.y
                    val d = hypot(dx, dy).coerceAtLeast(0.001f)
                    state.ball.ownerId = null
                    state.ball.vx = (dx / d) * 0.80f
                    state.ball.vy = (dy / d) * 0.80f
                    state.ball.lastTouchHome = false
                    ownerNow.tackleCooldown = 0.42f
                }
            }
        }

        // Update ball dribbling or free flight
        val activeOwner = state.ball.ownerId?.let { id -> state.players.firstOrNull { it.id == id } }
        if (activeOwner != null) {
            val lead = 0.030f
            state.ball.x = (activeOwner.x + activeOwner.dirX * lead).coerceIn(PITCH_PAD_X, 1f - PITCH_PAD_X)
            state.ball.y = (activeOwner.y + activeOwner.dirY * lead).coerceIn(PITCH_PAD_Y, WORLD_LENGTH - PITCH_PAD_Y)
            state.ball.vx = activeOwner.vx
            state.ball.vy = activeOwner.vy
            state.ball.trail = emptyList()

            for (other in state.players) {
                if (other.isHome != activeOwner.isHome && other.tackleCooldown <= 0f) {
                    val dist = hypot(other.x - state.ball.x, other.y - state.ball.y)
                    val stealRadius = if (other.position == SoccerPosition.GK) 0.055f else 0.038f
                    if (dist < stealRadius) {
                        // Opponent clips Home attacker in the attacking third -> Referee awards Direct Free Kick!
                        if (activeOwner.isHome && !other.isHome && other.position != SoccerPosition.GK &&
                            activeOwner.y in 0.22f..0.78f && state.freeKickCooldown <= 0f && Random.nextFloat() < 0.26f
                        ) {
                            state.awayYellowCards++
                            state.cardIsRed = false
                            state.cardMessage = "FOUL ON ${activeOwner.name}! DIRECT FREE KICK!"
                            state.cardBannerTimer = 1.8f
                            state.freeKickPending = true
                            val bestTaker = state.players
                                .filter { it.isHome && it.position != SoccerPosition.GK }
                                .maxByOrNull { it.shooting } ?: activeOwner
                            state.freeKickTakerName = bestTaker.name
                            state.freeKickTakerShooting = bestTaker.shooting
                            other.tackleCooldown = 1.2f
                            return 7
                        }
                        activeOwner.tackleCooldown = 0.72f
                        state.ball.ownerId = other.id
                        state.ball.lastTouchHome = other.isHome
                        if (other.isHome && other.position != SoccerPosition.GK) {
                            state.controlledId = other.id
                            state.steals++
                            state.scorePoints += 20
                        }
                        break
                    }
                }
            }
        } else {
            state.ball.trail = (state.ball.trail + (state.ball.x to state.ball.y)).takeLast(10)
            state.ball.x += state.ball.vx * dt
            state.ball.y += state.ball.vy * dt

            val drag = (1f - 1.35f * dt).coerceIn(0.86f, 1f)
            state.ball.vx *= drag
            state.ball.vy *= drag

            // Check GOALS!
            if (state.ball.y <= PITCH_PAD_Y && state.ball.x in GOAL_LEFT..GOAL_RIGHT) {
                state.homeGoals++
                state.scorePoints += 150
                val scorer = state.players.firstOrNull { it.id == state.controlledId } ?: state.players[9]
                val style = DreamSoccerTournaments.goalCelebrationStyles[
                    (state.homeGoals + scorer.number) % DreamSoccerTournaments.goalCelebrationStyles.size
                ]
                state.celebrationScorerId = scorer.id
                state.lastScorerName = scorer.name
                state.matchScorers.add(scorer.name)
                state.celebrationStyleTitle = style.first
                state.celebrationStyleDesc = style.second
                state.goalBannerIsHome = true
                state.goalBannerText = "GOAL!!!"
                state.goalBannerSub = "#${scorer.number} ${scorer.name} (${scorer.ovr} OVR) • ${state.homeGoals} - ${state.awayGoals}"
                state.goalBannerTimer = 2.4f
                return 1
            }
            if (state.ball.y >= WORLD_LENGTH - PITCH_PAD_Y && state.ball.x in GOAL_LEFT..GOAL_RIGHT) {
                state.awayGoals++
                val scorer = state.players.filter { !it.isHome && it.position != SoccerPosition.GK }
                    .minByOrNull { hypot(it.x - state.ball.x, it.y - state.ball.y) } ?: state.players[20]
                state.celebrationScorerId = scorer.id
                state.celebrationStyleTitle = ""
                state.celebrationStyleDesc = ""
                state.goalBannerIsHome = false
                state.goalBannerText = "CONCEDED!"
                state.goalBannerSub = "#${scorer.number} ${scorer.name} • ${state.homeGoals} - ${state.awayGoals}"
                state.goalBannerTimer = 1.9f
                return 2
            }

            // Touchline & endline cushions
            if (state.ball.x < PITCH_PAD_X) {
                state.ball.x = PITCH_PAD_X
                state.ball.vx = abs(state.ball.vx) * 0.72f
            } else if (state.ball.x > 1f - PITCH_PAD_X) {
                state.ball.x = 1f - PITCH_PAD_X
                state.ball.vx = -abs(state.ball.vx) * 0.72f
            }
            if (state.ball.y < PITCH_PAD_Y) {
                state.ball.y = PITCH_PAD_Y
                state.ball.vy = abs(state.ball.vy) * 0.68f
            } else if (state.ball.y > WORLD_LENGTH - PITCH_PAD_Y) {
                state.ball.y = WORLD_LENGTH - PITCH_PAD_Y
                state.ball.vy = -abs(state.ball.vy) * 0.68f
            }

            // Loose ball control / goalkeeper save
            val ballSpeed = hypot(state.ball.vx, state.ball.vy)
            for (p in state.players) {
                if (p.tackleCooldown > 0f) continue
                val dist = hypot(p.x - state.ball.x, p.y - state.ball.y)
                val reach = if (p.position == SoccerPosition.GK) 0.056f else 0.044f
                if (dist < reach) {
                    if (p.position == SoccerPosition.GK && ballSpeed > 0.82f && Random.nextFloat() < 0.38f) {
                        val angle = atan2(state.ball.y - p.y, state.ball.x - p.x) + (Random.nextFloat() - 0.5f) * 0.85f
                        state.ball.vx = cos(angle) * 0.52f
                        state.ball.vy = sin(angle) * 0.52f
                        p.tackleCooldown = 0.28f
                        return 4
                    } else {
                        state.ball.ownerId = p.id
                        state.ball.lastTouchHome = p.isHome
                        if (p.isHome && p.position != SoccerPosition.GK) {
                            state.controlledId = p.id
                        }
                    }
                    break
                }
            }
        }

        // Smooth Broadcast Camera tracking the ball along the 11v11 stadium pitch!
        val desiredCamY = (state.ball.y - VIEW_HEIGHT * 0.5f).coerceIn(0f, WORLD_LENGTH - VIEW_HEIGHT)
        state.cameraY += (desiredCamY - state.cameraY) * (dt * 6.5f).coerceAtMost(1f)

        return 0
    }

    private fun finalizeMatch(state: SoccerMatchState) {
        state.matchEnded = true
        state.homeWon = state.homeGoals > state.awayGoals
        if (state.homeWon) {
            val cleanSheetBonus = if (state.awayGoals == 0) 100 else 0
            state.scorePoints += 250 + cleanSheetBonus
        }
        state.coinsEarned = calculateMatchCoins(state)
    }

    private fun moveToward(p: SoccerPlayer, tx: Float, ty: Float, speed: Float, dt: Float) {
        val dx = tx - p.x
        val dy = ty - p.y
        val d = hypot(dx, dy)
        if (d > 0.012f) {
            val nx = dx / d
            val ny = dy / d
            val stepSpeed = minOf(speed, d / dt.coerceAtLeast(0.016f))
            p.vx = nx * stepSpeed
            p.vy = ny * stepSpeed
            p.dirX = nx
            p.dirY = ny
        } else {
            p.vx = 0f
            p.vy = 0f
        }
    }
}
