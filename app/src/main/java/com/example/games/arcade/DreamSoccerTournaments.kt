package com.example.games.arcade

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*
import org.json.JSONObject

data class CupOpponent(
    val roundLabel: String,
    val club: ClubKit,
    val ovr: Int
)

data class SoccerTournamentDef(
    val id: String,
    val title: String,
    val trophyName: String,
    val subtitle: String,
    val accentColor: Color,
    val prizeCoins: Int,
    val isKnockout: Boolean,
    val rounds: List<CupOpponent>
)

data class TournamentFixture(
    val tournament: SoccerTournamentDef,
    val roundIndex: Int,
    val roundLabel: String,
    val opponentClub: ClubKit,
    val opponentOvr: Int,
    val isFinal: Boolean
)

data class TrophyCelebrationEvent(
    val tournamentTitle: String,
    val trophyName: String,
    val accentColor: Color,
    val finalScoreText: String,
    val bonusCoins: Int,
    val totalCupsOfType: Int,
    val mvpName: String
)

object DreamSoccerTournaments {

    const val ID_LEAGUE = "LEAGUE"
    const val ID_FA_CUP = "FA_CUP"
    const val ID_CHAMPIONS_CUP = "CHAMPIONS_CUP"
    const val ID_WORLD_CUP = "WORLD_CUP"

    val allTournaments: List<SoccerTournamentDef> = listOf(
        SoccerTournamentDef(
            id = ID_LEAGUE,
            title = "Dream League",
            trophyName = "League Shield",
            subtitle = "Endless divisions • Climb to World Legends",
            accentColor = SuccessGreen,
            prizeCoins = 300,
            isKnockout = false,
            rounds = emptyList()
        ),
        SoccerTournamentDef(
            id = ID_FA_CUP,
            title = "National FA Cup",
            trophyName = "Golden FA Cup",
            subtitle = "3-Round Knockout • QF → SF → Final",
            accentColor = CatStrategyGold,
            prizeCoins = 500,
            isKnockout = true,
            rounds = listOf(
                CupOpponent("Quarter-Final", ClubKit("Metro Utd", "MTR", Color(0xFFFF3D71), Color(0xFFFFFFFF)), 71),
                CupOpponent("Semi-Final", ClubKit("Titan Ath", "TTN", Color(0xFFE11D48), Color(0xFFFDE047)), 76),
                CupOpponent("FA Cup Final", ClubKit("Royal Albion", "ALB", Color(0xFF2563EB), Color(0xFFFDE047)), 80)
            )
        ),
        SoccerTournamentDef(
            id = ID_CHAMPIONS_CUP,
            title = "Champions Cup",
            trophyName = "Champions Trophy",
            subtitle = "Elite 3-Round Cup • Continental Glory",
            accentColor = CatPuzzleCyan,
            prizeCoins = 900,
            isKnockout = true,
            rounds = listOf(
                CupOpponent("Quarter-Final", ClubKit("Solaris FC", "SOL", Color(0xFFF97316), Color(0xFF111827)), 79),
                CupOpponent("Semi-Final", ClubKit("Vortex City", "VTX", Color(0xFFEC4899), Color(0xFFFFFFFF)), 84),
                CupOpponent("Champions Final", ClubKit("Real Galaxy", "RGX", Color(0xFFFFFFFF), Color(0xFF1D4ED8)), 88)
            )
        ),
        SoccerTournamentDef(
            id = ID_WORLD_CUP,
            title = "World Nations Cup",
            trophyName = "World Gold Trophy",
            subtitle = "4-Round World Finals • Ultimate Crown",
            accentColor = CatCasualViolet,
            prizeCoins = 1600,
            isKnockout = true,
            rounds = listOf(
                CupOpponent("Round of 16", ClubKit("Nordic XI", "NRD", Color(0xFF0EA5E9), Color(0xFFFACC15)), 82),
                CupOpponent("Quarter-Final", ClubKit("Samba Stars", "SMB", Color(0xFFFACC15), Color(0xFF16A34A)), 86),
                CupOpponent("Semi-Final", ClubKit("Les Bleus XI", "BLU", Color(0xFF1D4ED8), Color(0xFFEF4444)), 90),
                CupOpponent("World Cup Final", ClubKit("World Icons XI", "ICN", Color(0xFF111827), Color(0xFFFFB020)), 93)
            )
        )
    )

    fun byId(id: String): SoccerTournamentDef =
        allTournaments.firstOrNull { it.id == id } ?: allTournaments.first()

    fun currentFixture(
        career: SoccerCareerState,
        stage: Int,
        difficulty: Int
    ): TournamentFixture {
        val tour = byId(career.activeTournamentId)
        if (!tour.isKnockout || tour.rounds.isEmpty()) {
            val effectiveStage = maxOf(stage, career.division)
            return TournamentFixture(
                tournament = tour,
                roundIndex = 0,
                roundLabel = DreamSoccerKits.divisionName(effectiveStage),
                opponentClub = DreamSoccerKits.awayClubForStage(effectiveStage),
                opponentOvr = DreamSoccerKits.awayTeamOvr(effectiveStage, difficulty),
                isFinal = false
            )
        }
        val safeIdx = career.tournamentRound.coerceIn(0, tour.rounds.lastIndex)
        val opp = tour.rounds[safeIdx]
        val diffBump = (difficulty - 2) * 3
        return TournamentFixture(
            tournament = tour,
            roundIndex = safeIdx,
            roundLabel = opp.roundLabel,
            opponentClub = opp.club,
            opponentOvr = (opp.ovr + diffBump).coerceIn(66, 96),
            isFinal = safeIdx == tour.rounds.lastIndex
        )
    }

    fun parseWonCups(json: String): Map<String, Int> {
        if (json.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            val result = mutableMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val count = obj.optInt(k, 0)
                if (count > 0) result[k] = count
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun serializeWonCups(cups: Map<String, Int>): String {
        val obj = JSONObject()
        cups.forEach { (k, v) -> if (v > 0) obj.put(k, v) }
        return obj.toString()
    }

    val goalCelebrationStyles: List<Pair<String, String>> = listOf(
        "KNEE SLIDE!" to "Slides across the wet turf to the corner flag!",
        "SIUUU LEAP!" to "Soars sky-high with the iconic stadium roar!",
        "ACROBATIC BACKFLIP!" to "Sticks a double somersault in front of the fans!",
        "ARMS WIDE!" to "Runs to the roaring crowd as teammates swarm in!"
    )
}
