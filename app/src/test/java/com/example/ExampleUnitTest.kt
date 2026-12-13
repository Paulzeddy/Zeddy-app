package com.example

import com.example.games.arcade.DreamSoccerCareer
import com.example.games.arcade.DreamSoccerEngine
import com.example.games.arcade.SoccerCareerState
import com.example.model.GameCategory
import com.example.model.GameRegistry
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun registryHas105UniquePlayableGames() {
        val games = GameRegistry.allGames
        assertEquals(105, games.size)
        assertEquals(105, games.map { it.id }.distinct().size)
        assertEquals(105, games.map { it.title }.distinct().size)
        assertNotNull(GameRegistry.byId["dream_soccer"])
        assertNotNull(GameRegistry.byId["basketball_shootout"])
        assertNotNull(GameRegistry.byId["penalty_duel"])
        assertNotNull(GameRegistry.byId["pool_8ball"])
        assertNotNull(GameRegistry.byId["air_hockey"])
        assertTrue(GameRegistry.byId["air_hockey"]!!.supportsTwoPlayer)
        assertTrue(GameRegistry.byId["penalty_duel"]!!.supportsTwoPlayer)
        assertTrue(GameRegistry.byId["pool_8ball"]!!.supportsTwoPlayer)
        GameCategory.entries.forEach { cat ->
            assertTrue(GameRegistry.getByCategory(cat).size >= 20)
        }
        assertTrue(games.all { it.instructions.isNotBlank() && it.tagline.isNotBlank() })
    }

    @Test
    fun achievementsCatalogIsValid() {
        val achs = GameRegistry.achievements
        assertEquals(20, achs.size)
        assertEquals(20, achs.map { it.id }.distinct().size)
        assertTrue(achs.all { it.target > 0 && it.xpReward > 0 })
    }

    @Test
    fun dreamSoccerIsFull11v11WithRefereeFormationsStadiumAndStars() {
        val initial = SoccerCareerState(coins = 3000)
        assertEquals(11, initial.startingXi.size)

        // Full 11v11 match creates 22 players + on-pitch Referee across any formation
        DreamSoccerCareer.availableFormations.forEach { formId ->
            val match = DreamSoccerEngine.createMatch(
                homeSquad = initial.startingXi,
                stage = 1,
                difficulty = 2,
                formationId = formId,
                isKnockoutCup = true
            )
            assertEquals(22, match.players.size)
            assertEquals(11, match.players.count { it.isHome })
            assertEquals(11, match.players.count { !it.isHome })
            assertTrue(match.refX in 0.1f..0.9f && match.refY in 0.1f..2.0f)
            assertTrue(match.isKnockoutCup)
        }

        // Stadium upgrades multiply match coin income up to Lv 5
        val beforeMult = DreamSoccerCareer.stadiumCoinMultiplier(initial.stadiumLevel)
        val upgraded = DreamSoccerCareer.upgradeStadium(initial)
        assertNotNull(upgraded)
        assertEquals(2, upgraded!!.stadiumLevel)
        assertTrue(DreamSoccerCareer.stadiumCoinMultiplier(upgraded.stadiumLevel) > beforeMult)

        // Transfer Market contains 60+ unique world stars & legends across all 4 positions
        val market = DreamSoccerCareer.transferMarket
        assertTrue(market.size >= 60)
        assertEquals(market.size, market.map { it.id }.distinct().size)
        assertEquals(4, market.map { it.position }.distinct().size)

        // Buying a player from Transfer Market updates Starting XI & Team OVR
        val star = market.first { it.name == "K. Mbappe" }
        val afterBuy = DreamSoccerCareer.buyPlayer(initial, star)
        assertNotNull(afterBuy)
        assertTrue(afterBuy!!.startingXi.any { it.name == "K. Mbappe" && it.ovr == star.ovr })
        assertTrue(afterBuy.teamOvr > initial.teamOvr)
        assertEquals(initial.coins - star.price, afterBuy.coins)

        // Training upgrades player rating by +1 OVR
        val beforeOvr = afterBuy.startingXi[9].ovr
        val afterUpgrade = DreamSoccerCareer.upgradePlayer(afterBuy, 9)
        assertNotNull(afterUpgrade)
        assertEquals(beforeOvr + 1, afterUpgrade!!.startingXi[9].ovr)
    }

    @Test
    fun dreamSoccerCupKnockoutAndTrophyLiftWorks() {
        var career = DreamSoccerCareer.selectTournament(
            SoccerCareerState(coins = 500),
            com.example.games.arcade.DreamSoccerTournaments.ID_FA_CUP
        )
        assertEquals(0, career.tournamentRound)
        assertEquals(0, career.totalTrophies)

        // Win Quarter-Final -> Semi-Final -> Final (3 rounds in FA Cup)
        var lastTrophy: com.example.games.arcade.TrophyCelebrationEvent? = null
        repeat(3) { round ->
            val match = DreamSoccerEngine.createMatch(career.startingXi, stage = 1, difficulty = 2, isKnockoutCup = true)
            match.homeGoals = 2
            match.awayGoals = 0
            match.homeWon = true
            match.coinsEarned = 380
            match.lastScorerName = "Zeddy"
            val (nextCareer, trophy) = DreamSoccerCareer.applyMatchOutcome(
                state = career,
                match = match,
                stage = 1,
                homeClubName = "Zeddy FC",
                awayClubName = "Royal Albion"
            )
            career = nextCareer
            if (round < 2) {
                assertNull(trophy)
                assertEquals(round + 1, career.tournamentRound)
            } else {
                lastTrophy = trophy
                assertEquals(0, career.tournamentRound)
            }
        }
        assertNotNull(lastTrophy)
        assertEquals("Golden FA Cup", lastTrophy!!.trophyName)
        assertEquals(1, career.totalTrophies)
        assertEquals(1, career.wonCups[com.example.games.arcade.DreamSoccerTournaments.ID_FA_CUP])
        assertEquals(3, career.matchesPlayed)
        assertEquals(3, career.matchesWon)
        assertEquals(100, career.winRatePct)
        assertEquals(6, career.topScorers["Zeddy"])
    }

    @Test
    fun dreamSoccerConsoleUpgradesKitSubsFreeKickAnd76StarsWork() {
        val market = DreamSoccerCareer.transferMarket
        assertTrue("Expected at least 76 transfer stars", market.size >= 76)
        assertEquals(market.size, market.map { it.id }.distinct().size)
        assertEquals(market.size, market.map { it.name }.distinct().size)
        assertTrue(market.any { it.name == "Ronaldinho" })
        assertTrue(market.any { it.name == "T. Henry" })
        assertTrue(market.any { it.name == "J. Cruyff" })

        // Custom Kit & Crest colors
        val styledCareer = SoccerCareerState(
            clubName = "Zeddy Legends",
            kitPrimaryIndex = 4,
            kitTrimIndex = 3,
            kitPattern = 2,
            crestIconIndex = 1
        )
        val kit = DreamSoccerCareer.customHomeKit(styledCareer)
        assertEquals("Zeddy Legends", kit.name)
        assertEquals(DreamSoccerCareer.kitPrimaryColors[4], kit.primary)
        assertEquals(DreamSoccerCareer.kitTrimColors[3], kit.trim)

        // 5-player bench + Live substitution restores 100% energy
        val bench = DreamSoccerCareer.benchForCareer(styledCareer)
        assertEquals(5, bench.size)
        val match = DreamSoccerEngine.createMatch(styledCareer.startingXi, stage = 1, difficulty = 2)
        val tiredStriker = match.players.first { it.isHome && it.id == 9 }
        tiredStriker.energy = 0.35f
        val subSuccess = DreamSoccerEngine.substitutePlayer(match, outSlotIndex = 9, incoming = bench.first())
        assertTrue(subSuccess)
        assertEquals(1, match.subsUsed)
        assertEquals(bench.first().name, tiredStriker.name)
        assertEquals(1.0f, tiredStriker.energy, 0.001f)

        // Direct Free Kick goal updates score & Golden Boot scorer log
        match.freeKickPending = true
        match.freeKickTakerName = bench.first().name
        DreamSoccerEngine.applyDirectFreeKickOutcome(match, scored = true)
        assertFalse(match.freeKickPending)
        assertEquals(1, match.homeGoals)
        assertTrue(match.matchScorers.contains(bench.first().name))
    }

    @Test
    fun appThemesAndAutoSwitchingMusicPlaylistAreStocked() {
        assertEquals(6, com.example.ui.theme.AppThemeCatalog.presets.size)
        assertEquals(6, com.example.ui.theme.AppThemeCatalog.presets.map { it.id }.distinct().size)
        assertEquals(6, com.example.util.ArcadeMusicPlaylist.builtInTracks.size)
        assertTrue(com.example.util.ArcadeMusicPlaylist.onlineRadioStations.size >= 3)
    }
}

