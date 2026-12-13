package com.example.games.arcade

import androidx.compose.ui.graphics.Color
import com.example.data.SoccerCareerEntity
import org.json.JSONArray
import org.json.JSONObject

enum class SoccerPosition(val label: String, val color: Color) {
    GK("GK", Color(0xFFFACC15)),
    DEF("DEF", Color(0xFF38BDF8)),
    MID("MID", Color(0xFF00E096)),
    FWD("FWD", Color(0xFFFF3D71))
}

data class FormationSlot(
    val slotIndex: Int,
    val code: String,
    val position: SoccerPosition,
    val defaultNumber: Int,
    val homeX: Float,
    val homeY: Float // In 0f..2.1f world length (Home attacks UP toward y=0.04)
)

data class SquadMember(
    val slotIndex: Int,
    val playerId: String,
    val name: String,
    val position: SoccerPosition,
    val number: Int,
    val ovr: Int,
    val pace: Int,
    val shooting: Int,
    val passing: Int,
    val defending: Int
)

data class TransferTarget(
    val id: String,
    val name: String,
    val position: SoccerPosition,
    val preferredNumber: Int,
    val ovr: Int,
    val pace: Int,
    val shooting: Int,
    val passing: Int,
    val defending: Int,
    val price: Int,
    val nationality: String
)

data class SoccerCareerState(
    val coins: Int = 500,
    val kitIndex: Int = 0,
    val division: Int = 1,
    val matchesWon: Int = 0,
    val matchesPlayed: Int = 0,
    val matchesDrawn: Int = 0,
    val totalGoals: Int = 0,
    val startingXi: List<SquadMember> = DreamSoccerCareer.defaultStartingXi(),
    val ownedMarketIds: Set<String> = emptySet(),
    val activeTournamentId: String = DreamSoccerTournaments.ID_LEAGUE,
    val tournamentRound: Int = 0,
    val wonCups: Map<String, Int> = emptyMap(),
    val clubName: String = "Zeddy FC",
    val formationId: String = "4-3-3",
    val stadiumLevel: Int = 1,
    val commentaryVoiceEnabled: Boolean = true,
    val kitPrimaryIndex: Int = 0,
    val kitTrimIndex: Int = 0,
    val kitPattern: Int = 0,
    val crestIconIndex: Int = 0,
    val topScorers: Map<String, Int> = emptyMap()
) {
    val teamOvr: Int
        get() = if (startingXi.isEmpty()) 68 else startingXi.sumOf { it.ovr } / startingXi.size

    val totalTrophies: Int
        get() = wonCups.values.sum()

    val matchesLost: Int
        get() = (matchesPlayed - matchesWon - matchesDrawn).coerceAtLeast(0)

    val winRatePct: Int
        get() = if (matchesPlayed <= 0) 0 else ((matchesWon * 100) / matchesPlayed).coerceIn(0, 100)

    val clubShortCode: String
        get() {
            val letters = clubName.uppercase().filter { it.isLetter() }
            return if (letters.length >= 3) letters.take(3) else "ZFC"
        }
}

object DreamSoccerCareer {

    const val WORLD_LENGTH = 2.10f

    val availableFormations = listOf("4-3-3", "4-4-2", "3-5-2")

    val kitPrimaryColors = listOf(
        Color(0xFF00D4FF), // Electric Cyan
        Color(0xFFFFB020), // Royal Gold
        Color(0xFF00E096), // Emerald Pitch
        Color(0xFFA855F7), // Royal Violet
        Color(0xFFEF4444), // Crimson Flame
        Color(0xFF2563EB), // Azure Blue
        Color(0xFFF97316), // Solar Orange
        Color(0xFFF8FAFC)  // Iconic White
    )

    val kitTrimColors = listOf(
        Color(0xFF0A1931), // Midnight Navy
        Color(0xFFFFFFFF), // Pure White
        Color(0xFF111827), // Obsidian Black
        Color(0xFFFFC83D), // Championship Gold
        Color(0xFF00E5FF), // Neon Cyan
        Color(0xFF064E3B), // Forest Green
        Color(0xFFDC2626), // Ruby Red
        Color(0xFF94A3B8)  // Chrome Silver
    )

    val kitPatternNames = listOf("Solid", "Stripes", "Sash", "Hoops")
    val crestIconNames = listOf("Shield", "Crown", "Star", "Bolt", "Trophy", "Flame")

    fun customHomeKit(state: SoccerCareerState): ClubKit = ClubKit(
        name = state.clubName,
        shortCode = state.clubShortCode,
        primary = kitPrimaryColors[state.kitPrimaryIndex.coerceIn(0, kitPrimaryColors.lastIndex)],
        trim = kitTrimColors[state.kitTrimIndex.coerceIn(0, kitTrimColors.lastIndex)]
    )

    // Authentic 11-player 4-3-3 Formation (Home attacks UP from y=2.06 toward y=0.04)
    val formation433: List<FormationSlot> = listOf(
        FormationSlot(0, "GK", SoccerPosition.GK, 1, 0.50f, 1.98f),
        FormationSlot(1, "LB", SoccerPosition.DEF, 3, 0.16f, 1.66f),
        FormationSlot(2, "LCB", SoccerPosition.DEF, 4, 0.39f, 1.72f),
        FormationSlot(3, "RCB", SoccerPosition.DEF, 5, 0.61f, 1.72f),
        FormationSlot(4, "RB", SoccerPosition.DEF, 2, 0.84f, 1.66f),
        FormationSlot(5, "LCM", SoccerPosition.MID, 8, 0.25f, 1.36f),
        FormationSlot(6, "CM", SoccerPosition.MID, 6, 0.50f, 1.42f),
        FormationSlot(7, "RCM", SoccerPosition.MID, 10, 0.75f, 1.36f),
        FormationSlot(8, "LW", SoccerPosition.FWD, 11, 0.20f, 1.13f),
        FormationSlot(9, "ST", SoccerPosition.FWD, 9, 0.50f, 1.09f),
        FormationSlot(10, "RW", SoccerPosition.FWD, 7, 0.80f, 1.13f)
    )

    val formation442: List<FormationSlot> = listOf(
        FormationSlot(0, "GK", SoccerPosition.GK, 1, 0.50f, 1.98f),
        FormationSlot(1, "LB", SoccerPosition.DEF, 3, 0.15f, 1.68f),
        FormationSlot(2, "LCB", SoccerPosition.DEF, 4, 0.38f, 1.73f),
        FormationSlot(3, "RCB", SoccerPosition.DEF, 5, 0.62f, 1.73f),
        FormationSlot(4, "RB", SoccerPosition.DEF, 2, 0.85f, 1.68f),
        FormationSlot(5, "LM", SoccerPosition.MID, 8, 0.16f, 1.35f),
        FormationSlot(6, "LCM", SoccerPosition.MID, 6, 0.39f, 1.41f),
        FormationSlot(7, "RCM", SoccerPosition.MID, 10, 0.61f, 1.41f),
        FormationSlot(8, "RM", SoccerPosition.FWD, 11, 0.84f, 1.35f),
        FormationSlot(9, "LST", SoccerPosition.FWD, 9, 0.37f, 1.10f),
        FormationSlot(10, "RST", SoccerPosition.FWD, 7, 0.63f, 1.10f)
    )

    val formation352: List<FormationSlot> = listOf(
        FormationSlot(0, "GK", SoccerPosition.GK, 1, 0.50f, 1.98f),
        FormationSlot(1, "LCB", SoccerPosition.DEF, 3, 0.24f, 1.72f),
        FormationSlot(2, "CB", SoccerPosition.DEF, 4, 0.50f, 1.76f),
        FormationSlot(3, "RCB", SoccerPosition.DEF, 5, 0.76f, 1.72f),
        FormationSlot(4, "LWB", SoccerPosition.DEF, 2, 0.13f, 1.42f),
        FormationSlot(5, "LCM", SoccerPosition.MID, 8, 0.34f, 1.45f),
        FormationSlot(6, "CAM", SoccerPosition.MID, 6, 0.50f, 1.29f),
        FormationSlot(7, "RCM", SoccerPosition.MID, 10, 0.66f, 1.45f),
        FormationSlot(8, "RWB", SoccerPosition.FWD, 11, 0.87f, 1.42f),
        FormationSlot(9, "LST", SoccerPosition.FWD, 9, 0.38f, 1.09f),
        FormationSlot(10, "RST", SoccerPosition.FWD, 7, 0.62f, 1.09f)
    )

    fun formationForId(id: String): List<FormationSlot> = when (id) {
        "4-4-2" -> formation442
        "3-5-2" -> formation352
        else -> formation433
    }

    fun stadiumName(level: Int): String = when (level.coerceIn(1, 5)) {
        1 -> "Academy Ground"
        2 -> "Town Park Arena"
        3 -> "Grand National Bowl"
        4 -> "Royal Mega Dome"
        else -> "World Colosseum"
    }

    fun stadiumCapacity(level: Int): Int = when (level.coerceIn(1, 5)) {
        1 -> 12000
        2 -> 28000
        3 -> 52000
        4 -> 76000
        else -> 98000
    }

    fun stadiumCoinMultiplier(level: Int): Float = when (level.coerceIn(1, 5)) {
        1 -> 1.0f
        2 -> 1.25f
        3 -> 1.55f
        4 -> 1.85f
        else -> 2.20f
    }

    fun stadiumUpgradeCost(currentLevel: Int): Int = when (currentLevel.coerceIn(1, 5)) {
        1 -> 450
        2 -> 850
        3 -> 1400
        4 -> 2200
        else -> 0
    }

    fun upgradeStadium(state: SoccerCareerState): SoccerCareerState? {
        if (state.stadiumLevel >= 5) return null
        val cost = stadiumUpgradeCost(state.stadiumLevel)
        if (state.coins < cost) return null
        return state.copy(
            coins = state.coins - cost,
            stadiumLevel = state.stadiumLevel + 1
        )
    }

    fun defaultStartingXi(): List<SquadMember> = listOf(
        SquadMember(0, "starter_0", "K. Moyo", SoccerPosition.GK, 1, 68, 56, 44, 62, 70),
        SquadMember(1, "starter_1", "E. Boateng", SoccerPosition.DEF, 3, 66, 71, 50, 62, 67),
        SquadMember(2, "starter_2", "D. Silva", SoccerPosition.DEF, 4, 68, 63, 48, 63, 71),
        SquadMember(3, "starter_3", "M. Diop", SoccerPosition.DEF, 5, 67, 62, 46, 61, 70),
        SquadMember(4, "starter_4", "R. Alves", SoccerPosition.DEF, 2, 66, 72, 52, 63, 66),
        SquadMember(5, "starter_5", "T. Ndiaye", SoccerPosition.MID, 8, 69, 70, 65, 72, 64),
        SquadMember(6, "starter_6", "C. Mendes", SoccerPosition.MID, 6, 68, 67, 61, 71, 68),
        SquadMember(7, "starter_7", "J. Paul", SoccerPosition.MID, 10, 73, 76, 74, 77, 58),
        SquadMember(8, "starter_8", "L. Cruz", SoccerPosition.FWD, 11, 70, 77, 71, 68, 45),
        SquadMember(9, "starter_9", "Zeddy", SoccerPosition.FWD, 9, 74, 78, 77, 70, 44),
        SquadMember(10, "starter_10", "S. Kamara", SoccerPosition.FWD, 7, 69, 76, 70, 66, 46)
    )

    val transferMarket: List<TransferTarget> = listOf(
        // === AFFORDABLE RISING STARS (75 - 82 OVR) ===
        TransferTarget("mkt_gk_0", "D. Costa", SoccerPosition.GK, 99, 76, 61, 48, 76, 78, 250, "POR"),
        TransferTarget("mkt_def_0", "N. Mendes", SoccerPosition.DEF, 25, 79, 91, 62, 76, 76, 310, "POR"),
        TransferTarget("mkt_mid_0", "E. Camavinga", SoccerPosition.MID, 6, 80, 84, 70, 81, 80, 340, "FRA"),
        TransferTarget("mkt_fwd_0", "K. Adeyemi", SoccerPosition.FWD, 27, 79, 95, 77, 72, 42, 330, "GER"),
        TransferTarget("mkt_gk_1", "B. Onana", SoccerPosition.GK, 24, 78, 62, 50, 77, 80, 320, "CMR"),
        TransferTarget("mkt_def_1b", "J. Frimpong", SoccerPosition.DEF, 30, 81, 94, 70, 77, 75, 440, "NED"),
        TransferTarget("mkt_mid_1b", "Gavi", SoccerPosition.MID, 6, 82, 81, 72, 83, 78, 480, "ESP"),
        TransferTarget("mkt_fwd_1b", "A. Garnacho", SoccerPosition.FWD, 17, 81, 90, 79, 75, 44, 460, "ARG"),
        TransferTarget("mkt_gk_1b", "D. Raya", SoccerPosition.GK, 22, 82, 64, 52, 82, 84, 490, "ESP"),
        TransferTarget("mkt_def_1", "A. Hakimi", SoccerPosition.DEF, 2, 83, 92, 75, 81, 79, 540, "MAR"),
        TransferTarget("mkt_mid_1c", "Pedri", SoccerPosition.MID, 8, 84, 80, 74, 88, 72, 610, "ESP"),
        TransferTarget("mkt_fwd_1c", "C. Palmer", SoccerPosition.FWD, 20, 84, 83, 85, 85, 50, 620, "ENG"),

        // === WORLD-CLASS ELITES (84 - 88 OVR) ===
        TransferTarget("mkt_def_2b", "T. Alexander-Arnold", SoccerPosition.DEF, 66, 85, 79, 76, 91, 78, 680, "ENG"),
        TransferTarget("mkt_fwd_2", "B. Saka", SoccerPosition.FWD, 7, 85, 87, 84, 85, 60, 690, "ENG"),
        TransferTarget("mkt_mid_1", "F. Valverde", SoccerPosition.MID, 15, 85, 87, 83, 85, 82, 720, "URU"),
        TransferTarget("mkt_def_2c", "R. Araujo", SoccerPosition.DEF, 4, 85, 86, 56, 72, 88, 730, "URU"),
        TransferTarget("mkt_def_2", "W. Saliba", SoccerPosition.DEF, 2, 86, 83, 55, 77, 89, 760, "FRA"),
        TransferTarget("mkt_gk_2b", "E. Martinez", SoccerPosition.GK, 23, 86, 65, 54, 79, 88, 770, "ARG"),
        TransferTarget("mkt_fwd_1", "V. Osimhen", SoccerPosition.FWD, 9, 86, 90, 88, 74, 48, 780, "NGA"),
        TransferTarget("mkt_fwd_2b", "L. Yamal", SoccerPosition.FWD, 19, 86, 90, 82, 86, 46, 810, "ESP"),
        TransferTarget("mkt_mid_2b", "D. Rice", SoccerPosition.MID, 41, 86, 78, 75, 84, 87, 820, "ENG"),
        TransferTarget("mkt_fwd_2c", "R. Leao", SoccerPosition.FWD, 10, 86, 94, 83, 80, 42, 830, "POR"),
        TransferTarget("mkt_def_2d", "J. Gvardiol", SoccerPosition.DEF, 24, 86, 83, 66, 80, 87, 840, "CRO"),
        TransferTarget("mkt_gk_2c", "M. Maignan", SoccerPosition.GK, 16, 87, 67, 56, 83, 89, 880, "FRA"),
        TransferTarget("mkt_mid_2c", "M. Odegaard", SoccerPosition.MID, 8, 87, 80, 82, 90, 67, 890, "NOR"),
        TransferTarget("mkt_mid_2d", "J. Musiala", SoccerPosition.MID, 42, 87, 87, 83, 86, 65, 910, "GER"),
        TransferTarget("mkt_def_4", "T. Hernandez", SoccerPosition.DEF, 19, 87, 94, 76, 81, 84, 920, "FRA"),
        TransferTarget("mkt_mid_2e", "F. Wirtz", SoccerPosition.MID, 10, 87, 85, 83, 89, 60, 930, "GER"),
        TransferTarget("mkt_fwd_2d", "P. Foden", SoccerPosition.FWD, 47, 88, 86, 86, 87, 54, 980, "ENG"),
        TransferTarget("mkt_def_4b", "A. Rudiger", SoccerPosition.DEF, 22, 88, 84, 58, 74, 90, 990, "GER"),
        TransferTarget("mkt_mid_2f", "B. Fernandes", SoccerPosition.MID, 8, 88, 77, 86, 90, 68, 1010, "POR"),
        TransferTarget("mkt_fwd_2e", "L. Martinez", SoccerPosition.FWD, 10, 88, 85, 89, 79, 52, 1020, "ARG"),
        TransferTarget("mkt_gk_2", "T. Courtois", SoccerPosition.GK, 1, 89, 66, 52, 78, 91, 1050, "BEL"),
        TransferTarget("mkt_def_4c", "R. Dias", SoccerPosition.DEF, 3, 89, 74, 54, 78, 91, 1090, "POR"),
        TransferTarget("mkt_gk_2d", "G. Donnarumma", SoccerPosition.GK, 99, 89, 66, 50, 76, 91, 1100, "ITA"),

        // === GLOBAL SUPERSTARS (89 - 93 OVR) ===
        TransferTarget("mkt_gk_2e", "J. Oblak", SoccerPosition.GK, 13, 90, 64, 50, 77, 92, 1160, "SVN"),
        TransferTarget("mkt_def_3", "V. van Dijk", SoccerPosition.DEF, 4, 90, 81, 64, 79, 93, 1180, "NED"),
        TransferTarget("mkt_mid_2", "J. Bellingham", SoccerPosition.MID, 5, 90, 85, 88, 88, 81, 1250, "ENG"),
        TransferTarget("mkt_mid_2g", "L. Modric", SoccerPosition.MID, 10, 90, 76, 82, 93, 74, 1260, "CRO"),
        TransferTarget("mkt_fwd_3", "M. Salah", SoccerPosition.FWD, 11, 90, 90, 90, 86, 50, 1320, "EGY"),
        TransferTarget("mkt_mid_4", "Rodri", SoccerPosition.MID, 16, 91, 75, 83, 91, 90, 1350, "ESP"),
        TransferTarget("mkt_mid_3", "K. De Bruyne", SoccerPosition.MID, 17, 91, 78, 89, 96, 65, 1380, "BEL"),
        TransferTarget("mkt_fwd_3b", "H. Kane", SoccerPosition.FWD, 9, 91, 76, 94, 88, 52, 1420, "ENG"),
        TransferTarget("mkt_fwd_3c", "Neymar Jr", SoccerPosition.FWD, 10, 91, 90, 88, 90, 42, 1480, "BRA"),
        TransferTarget("mkt_fwd_4", "E. Haaland", SoccerPosition.FWD, 9, 92, 90, 96, 75, 48, 1550, "NOR"),
        TransferTarget("mkt_fwd_4b", "Vinicius Jr", SoccerPosition.FWD, 7, 92, 96, 89, 85, 44, 1620, "BRA"),
        TransferTarget("mkt_gk_3", "A. Becker", SoccerPosition.GK, 1, 92, 68, 56, 86, 94, 1680, "BRA"),
        TransferTarget("mkt_gk_3b", "M. Neuer", SoccerPosition.GK, 1, 93, 70, 58, 90, 94, 1750, "GER"),
        TransferTarget("mkt_def_4d", "R. Carlos", SoccerPosition.DEF, 3, 93, 95, 88, 86, 89, 1790, "BRA"),

        // === ALL-TIME FOOTBALL LEGENDS & ICONS (94 - 98 OVR) ===
        TransferTarget("mkt_def_4e", "S. Ramos", SoccerPosition.DEF, 4, 94, 84, 76, 82, 95, 1880, "ESP"),
        TransferTarget("mkt_mid_4b", "A. Iniesta", SoccerPosition.MID, 8, 94, 83, 84, 96, 72, 1950, "ESP"),
        TransferTarget("mkt_fwd_5", "K. Mbappe", SoccerPosition.FWD, 9, 95, 98, 94, 86, 44, 2150, "FRA"),
        TransferTarget("mkt_mid_5", "Z. Zidane", SoccerPosition.MID, 10, 95, 85, 92, 96, 76, 2200, "FRA"),
        TransferTarget("mkt_def_5", "P. Maldini", SoccerPosition.DEF, 3, 96, 87, 66, 85, 97, 2350, "ITA"),
        TransferTarget("mkt_gk_4", "L. Yashin", SoccerPosition.GK, 1, 96, 72, 58, 84, 98, 2400, "RUS"),
        TransferTarget("mkt_fwd_5b", "R. Nazario", SoccerPosition.FWD, 9, 96, 97, 96, 85, 44, 2550, "BRA"),
        TransferTarget("mkt_def_6", "F. Beckenbauer", SoccerPosition.DEF, 5, 97, 86, 82, 92, 97, 2650, "GER"),
        TransferTarget("mkt_mid_6", "D. Maradona", SoccerPosition.MID, 10, 97, 93, 95, 97, 56, 2800, "ARG"),
        TransferTarget("mkt_fwd_6", "L. Messi", SoccerPosition.FWD, 10, 97, 90, 97, 98, 42, 2900, "ARG"),
        TransferTarget("mkt_fwd_7", "C. Ronaldo", SoccerPosition.FWD, 7, 97, 93, 98, 88, 46, 2900, "POR"),
        TransferTarget("mkt_fwd_8", "Pele", SoccerPosition.FWD, 10, 98, 96, 98, 95, 58, 3200, "BRA"),

        // === EXTRA MODERN STARS & CLASSIC HALL OF FAME ICONS (+15 -> 76 TOTAL) ===
        TransferTarget("mkt_fwd_x1", "Rodrygo", SoccerPosition.FWD, 11, 86, 91, 84, 83, 46, 790, "BRA"),
        TransferTarget("mkt_fwd_x2", "J. Alvarez", SoccerPosition.FWD, 19, 86, 87, 87, 82, 58, 800, "ARG"),
        TransferTarget("mkt_fwd_x3", "R. Mahrez", SoccerPosition.FWD, 26, 86, 85, 85, 88, 44, 810, "ALG"),
        TransferTarget("mkt_fwd_x4", "S. Mane", SoccerPosition.FWD, 10, 87, 92, 86, 82, 52, 900, "SEN"),
        TransferTarget("mkt_fwd_x5", "H. Son", SoccerPosition.FWD, 7, 88, 90, 91, 84, 48, 1030, "KOR"),
        TransferTarget("mkt_fwd_x6", "L. Suarez", SoccerPosition.FWD, 9, 90, 82, 94, 85, 50, 1290, "URU"),
        TransferTarget("mkt_fwd_x7", "D. Drogba", SoccerPosition.FWD, 11, 91, 88, 93, 81, 56, 1440, "CIV"),
        TransferTarget("mkt_fwd_x8", "S. Eto'o", SoccerPosition.FWD, 9, 91, 95, 92, 82, 48, 1460, "CMR"),
        TransferTarget("mkt_mid_x1", "Kaka", SoccerPosition.MID, 22, 92, 92, 90, 92, 58, 1640, "BRA"),
        TransferTarget("mkt_mid_x2", "A. Pirlo", SoccerPosition.MID, 21, 92, 74, 85, 97, 74, 1660, "ITA"),
        TransferTarget("mkt_mid_x3", "R. Baggio", SoccerPosition.MID, 10, 92, 87, 92, 94, 46, 1690, "ITA"),
        TransferTarget("mkt_gk_x1", "G. Buffon", SoccerPosition.GK, 1, 93, 66, 52, 80, 96, 1780, "ITA"),
        TransferTarget("mkt_fwd_x9", "T. Henry", SoccerPosition.FWD, 14, 94, 96, 94, 88, 50, 1980, "FRA"),
        TransferTarget("mkt_fwd_x10", "Ronaldinho", SoccerPosition.FWD, 10, 95, 93, 92, 95, 48, 2250, "BRA"),
        TransferTarget("mkt_fwd_x11", "J. Cruyff", SoccerPosition.FWD, 14, 96, 93, 94, 96, 56, 2500, "NED")
    )

    private val academyBenchDefaults: List<SquadMember> = listOf(
        SquadMember(11, "sub_fwd_1", "A. Traore", SoccerPosition.FWD, 18, 76, 90, 74, 71, 46),
        SquadMember(12, "sub_mid_1", "M. Mensah", SoccerPosition.MID, 14, 75, 79, 73, 78, 69),
        SquadMember(13, "sub_fwd_2", "R. Osei", SoccerPosition.FWD, 20, 74, 83, 77, 70, 44),
        SquadMember(14, "sub_def_1", "I. Koulibaly", SoccerPosition.DEF, 15, 75, 76, 56, 70, 80),
        SquadMember(15, "sub_gk_1", "F. Mendy", SoccerPosition.GK, 13, 74, 62, 48, 70, 77)
    )

    /**
     * Builds a 5-player Matchday Bench: prioritizes owned market stars currently not in the Starting XI,
     * topped up with fresh Academy impact substitutes.
     */
    fun benchForCareer(state: SoccerCareerState): List<SquadMember> {
        val activeIds = state.startingXi.map { it.playerId }.toSet()
        val ownedReserves = transferMarket
            .filter { it.id in state.ownedMarketIds && it.id !in activeIds }
            .sortedByDescending { it.ovr }
            .take(5)
            .mapIndexed { idx, target ->
                SquadMember(
                    slotIndex = 11 + idx,
                    playerId = target.id,
                    name = target.name,
                    position = target.position,
                    number = target.preferredNumber,
                    ovr = target.ovr,
                    pace = target.pace,
                    shooting = target.shooting,
                    passing = target.passing,
                    defending = target.defending
                )
            }
        val needed = (5 - ownedReserves.size).coerceAtLeast(0)
        return ownedReserves + academyBenchDefaults.take(needed)
    }

    fun upgradeCost(currentOvr: Int): Int = when {
        currentOvr < 72 -> 120
        currentOvr < 80 -> 200
        currentOvr < 88 -> 340
        currentOvr < 94 -> 520
        else -> 750
    }

    fun tierColor(ovr: Int): Color = when {
        ovr >= 92 -> Color(0xFFA855F7) // Icon Violet
        ovr >= 84 -> Color(0xFFFFB020) // Gold Star
        ovr >= 75 -> Color(0xFF00D4FF) // Cyan Elite
        else -> Color(0xFF94A3B8)      // Silver Starter
    }

    fun fromEntity(entity: SoccerCareerEntity?): SoccerCareerState {
        if (entity == null) return SoccerCareerState()
        val parsedSquad = deserializeSquad(entity.squadJson)
        val owned = entity.ownedMarketIds
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
        return SoccerCareerState(
            coins = entity.coins,
            kitIndex = entity.kitIndex.coerceIn(0, DreamSoccerKits.homeKits.lastIndex),
            division = entity.division.coerceAtLeast(1),
            matchesWon = entity.matchesWon.coerceAtLeast(0),
            matchesPlayed = maxOf(entity.matchesPlayed, entity.matchesWon),
            matchesDrawn = entity.matchesDrawn.coerceAtLeast(0),
            totalGoals = entity.totalGoals.coerceAtLeast(0),
            startingXi = if (parsedSquad.size == 11) parsedSquad else defaultStartingXi(),
            ownedMarketIds = owned,
            activeTournamentId = entity.activeTournamentId.ifBlank { DreamSoccerTournaments.ID_LEAGUE },
            tournamentRound = entity.tournamentRound.coerceAtLeast(0),
            wonCups = DreamSoccerTournaments.parseWonCups(entity.wonCupsJson),
            clubName = entity.clubName.trim().ifEmpty { "Zeddy FC" }.take(18),
            formationId = if (entity.formationId in availableFormations) entity.formationId else "4-3-3",
            stadiumLevel = entity.stadiumLevel.coerceIn(1, 5),
            commentaryVoiceEnabled = entity.commentaryVoiceEnabled,
            kitPrimaryIndex = entity.kitPrimaryIndex.coerceIn(0, kitPrimaryColors.lastIndex),
            kitTrimIndex = entity.kitTrimIndex.coerceIn(0, kitTrimColors.lastIndex),
            kitPattern = entity.kitPattern.coerceIn(0, kitPatternNames.lastIndex),
            crestIconIndex = entity.crestIconIndex.coerceIn(0, crestIconNames.lastIndex),
            topScorers = parseTopScorers(entity.topScorersJson)
        )
    }

    fun toEntity(state: SoccerCareerState): SoccerCareerEntity = SoccerCareerEntity(
        id = 1,
        coins = state.coins.coerceAtLeast(0),
        kitIndex = state.kitIndex.coerceIn(0, DreamSoccerKits.homeKits.lastIndex),
        division = state.division.coerceAtLeast(1),
        matchesWon = state.matchesWon.coerceAtLeast(0),
        matchesPlayed = maxOf(state.matchesPlayed, state.matchesWon),
        matchesDrawn = state.matchesDrawn.coerceAtLeast(0),
        totalGoals = state.totalGoals.coerceAtLeast(0),
        squadJson = serializeSquad(state.startingXi),
        ownedMarketIds = state.ownedMarketIds.joinToString(","),
        activeTournamentId = state.activeTournamentId,
        tournamentRound = state.tournamentRound.coerceAtLeast(0),
        wonCupsJson = DreamSoccerTournaments.serializeWonCups(state.wonCups),
        clubName = state.clubName.trim().ifEmpty { "Zeddy FC" }.take(18),
        formationId = if (state.formationId in availableFormations) state.formationId else "4-3-3",
        stadiumLevel = state.stadiumLevel.coerceIn(1, 5),
        commentaryVoiceEnabled = state.commentaryVoiceEnabled,
        kitPrimaryIndex = state.kitPrimaryIndex.coerceIn(0, kitPrimaryColors.lastIndex),
        kitTrimIndex = state.kitTrimIndex.coerceIn(0, kitTrimColors.lastIndex),
        kitPattern = state.kitPattern.coerceIn(0, kitPatternNames.lastIndex),
        crestIconIndex = state.crestIconIndex.coerceIn(0, crestIconNames.lastIndex),
        topScorersJson = serializeTopScorers(state.topScorers)
    )

    fun selectTournament(state: SoccerCareerState, tournamentId: String): SoccerCareerState {
        val tour = DreamSoccerTournaments.byId(tournamentId)
        val same = state.activeTournamentId == tour.id
        return state.copy(
            activeTournamentId = tour.id,
            tournamentRound = if (same) state.tournamentRound else 0
        )
    }

    fun applyMatchOutcome(
        state: SoccerCareerState,
        match: SoccerMatchState,
        stage: Int,
        homeClubName: String,
        awayClubName: String
    ): Pair<SoccerCareerState, TrophyCelebrationEvent?> {
        val tour = DreamSoccerTournaments.byId(state.activeTournamentId)
        var bonusCoins = 0
        var nextRound = state.tournamentRound
        var nextDivision = state.division
        val updatedCups = state.wonCups.toMutableMap()
        var trophyEvent: TrophyCelebrationEvent? = null

        if (match.homeWon) {
            if (!tour.isKnockout) {
                nextDivision = maxOf(state.division, stage) + 1
                // Every 3 divisions promoted awards a League Shield trophy!
                if ((nextDivision - 1) % 3 == 0) {
                    bonusCoins = tour.prizeCoins
                    val count = (updatedCups[tour.id] ?: 0) + 1
                    updatedCups[tour.id] = count
                    trophyEvent = TrophyCelebrationEvent(
                        tournamentTitle = DreamSoccerKits.divisionName(nextDivision - 1),
                        trophyName = tour.trophyName,
                        accentColor = tour.accentColor,
                        finalScoreText = "$homeClubName ${match.homeGoals} - ${match.awayGoals} $awayClubName",
                        bonusCoins = bonusCoins,
                        totalCupsOfType = count,
                        mvpName = match.lastScorerName.ifBlank { state.startingXi[9].name }
                    )
                }
            } else {
                val isFinal = state.tournamentRound >= tour.rounds.lastIndex
                if (isFinal) {
                    bonusCoins = tour.prizeCoins
                    val count = (updatedCups[tour.id] ?: 0) + 1
                    updatedCups[tour.id] = count
                    nextRound = 0
                    trophyEvent = TrophyCelebrationEvent(
                        tournamentTitle = tour.title,
                        trophyName = tour.trophyName,
                        accentColor = tour.accentColor,
                        finalScoreText = "$homeClubName ${match.homeGoals} - ${match.awayGoals} $awayClubName",
                        bonusCoins = bonusCoins,
                        totalCupsOfType = count,
                        mvpName = match.lastScorerName.ifBlank { state.startingXi[9].name }
                    )
                } else {
                    nextRound = state.tournamentRound + 1
                }
            }
        } else if (tour.isKnockout) {
            // Knocked out of the cup — restart from Round 1 on next attempt
            nextRound = 0
        }

        val stadiumMult = stadiumCoinMultiplier(state.stadiumLevel)
        val scaledMatchCoins = (match.coinsEarned * stadiumMult).toInt()
        val mergedScorers = state.topScorers.toMutableMap()
        if (match.matchScorers.isNotEmpty()) {
            match.matchScorers.forEach { name ->
                val clean = name.trim()
                if (clean.isNotEmpty()) {
                    mergedScorers[clean] = (mergedScorers[clean] ?: 0) + 1
                }
            }
        } else if (match.homeGoals > 0) {
            val fallback = match.lastScorerName.ifBlank { state.startingXi[9].name }
            mergedScorers[fallback] = (mergedScorers[fallback] ?: 0) + match.homeGoals
        }
        val top12Scorers = mergedScorers.entries
            .sortedByDescending { it.value }
            .take(12)
            .associate { it.key to it.value }
        val isDraw = !match.homeWon && match.homeGoals == match.awayGoals

        val updated = state.copy(
            coins = state.coins + scaledMatchCoins + bonusCoins,
            division = nextDivision,
            matchesWon = state.matchesWon + if (match.homeWon) 1 else 0,
            matchesPlayed = maxOf(state.matchesPlayed, state.matchesWon) + 1,
            matchesDrawn = state.matchesDrawn + if (isDraw) 1 else 0,
            totalGoals = state.totalGoals + match.homeGoals,
            tournamentRound = nextRound,
            wonCups = updatedCups,
            topScorers = top12Scorers
        )
        return updated to trophyEvent
    }

    fun playerReplacedBy(state: SoccerCareerState, target: TransferTarget): SquadMember? =
        state.startingXi
            .filter { it.position == target.position }
            .minByOrNull { it.ovr }

    fun buyPlayer(state: SoccerCareerState, target: TransferTarget): SoccerCareerState? {
        if (target.id in state.ownedMarketIds || state.coins < target.price) return null
        val replaceSlot = playerReplacedBy(state, target)?.slotIndex ?: return null

        val updatedXi = state.startingXi.map { member ->
            if (member.slotIndex == replaceSlot) {
                SquadMember(
                    slotIndex = replaceSlot,
                    playerId = target.id,
                    name = target.name,
                    position = target.position,
                    number = target.preferredNumber,
                    ovr = target.ovr,
                    pace = target.pace,
                    shooting = target.shooting,
                    passing = target.passing,
                    defending = target.defending
                )
            } else member
        }

        return state.copy(
            coins = state.coins - target.price,
            startingXi = updatedXi,
            ownedMarketIds = state.ownedMarketIds + target.id
        )
    }

    fun upgradePlayer(state: SoccerCareerState, slotIndex: Int): SoccerCareerState? {
        val current = state.startingXi.firstOrNull { it.slotIndex == slotIndex } ?: return null
        if (current.ovr >= 99) return null
        val cost = upgradeCost(current.ovr)
        if (state.coins < cost) return null

        val updatedXi = state.startingXi.map { m ->
            if (m.slotIndex == slotIndex) {
                m.copy(
                    ovr = (m.ovr + 1).coerceAtMost(99),
                    pace = (m.pace + 1).coerceAtMost(99),
                    shooting = (m.shooting + 1).coerceAtMost(99),
                    passing = (m.passing + 1).coerceAtMost(99),
                    defending = (m.defending + 1).coerceAtMost(99)
                )
            } else m
        }

        return state.copy(
            coins = state.coins - cost,
            startingXi = updatedXi
        )
    }

    private fun serializeSquad(squad: List<SquadMember>): String {
        val arr = JSONArray()
        squad.forEach { m ->
            arr.put(JSONObject().apply {
                put("slot", m.slotIndex)
                put("id", m.playerId)
                put("name", m.name)
                put("pos", m.position.name)
                put("num", m.number)
                put("ovr", m.ovr)
                put("pac", m.pace)
                put("sho", m.shooting)
                put("pas", m.passing)
                put("def", m.defending)
            })
        }
        return arr.toString()
    }

    private fun deserializeSquad(json: String): List<SquadMember> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val pos = runCatching { SoccerPosition.valueOf(o.optString("pos", "MID")) }
                    .getOrDefault(SoccerPosition.MID)
                SquadMember(
                    slotIndex = o.optInt("slot", i),
                    playerId = o.optString("id", "starter_$i"),
                    name = o.optString("name", "Player"),
                    position = pos,
                    number = o.optInt("num", i + 1),
                    ovr = o.optInt("ovr", 68).coerceIn(50, 99),
                    pace = o.optInt("pac", 68).coerceIn(40, 99),
                    shooting = o.optInt("sho", 65).coerceIn(40, 99),
                    passing = o.optInt("pas", 65).coerceIn(40, 99),
                    defending = o.optInt("def", 65).coerceIn(40, 99)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun parseTopScorers(json: String): Map<String, Int> {
        if (json.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            val result = linkedMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optInt(k, 0)
                if (k.isNotBlank() && v > 0) result[k] = v
            }
            result.entries.sortedByDescending { it.value }.associate { it.key to it.value }
        }.getOrDefault(emptyMap())
    }

    fun serializeTopScorers(scorers: Map<String, Int>): String {
        val obj = JSONObject()
        scorers.entries.sortedByDescending { it.value }.take(12).forEach { (name, goals) ->
            if (name.isNotBlank() && goals > 0) obj.put(name, goals)
        }
        return obj.toString()
    }
}
