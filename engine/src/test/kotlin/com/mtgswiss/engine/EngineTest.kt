package com.mtgswiss.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EngineTest {

    private fun players(n: Int) = (1..n).map { Player("p$it", "Player $it", it) }

    private fun seats(round: Round, t: Tournament) =
        round.pairings.map { p -> listOf(t.player(p.playerOneId).seat, p.playerTwoId?.let { t.player(it).seat }) }

    @Test
    fun roundOnePairsAcrossTheTable() {
        val t = Tournament(EventConfig(), players(8)).pairNextRound()
        assertEquals(listOf(listOf(1, 5), listOf(2, 6), listOf(3, 7), listOf(4, 8)), seats(t.rounds[0], t))
    }

    @Test
    fun oddCountGivesTheLastSeatTheRoundOneBye() {
        val t = Tournament(EventConfig(playerCount = 7), players(7)).pairNextRound()
        assertEquals(listOf(listOf(1, 4), listOf(2, 5), listOf(3, 6), listOf(7, null)), seats(t.rounds[0], t))
    }

    @Test
    fun cannotPairUntilEveryMatchIsReported() {
        var t = Tournament(EventConfig(), players(8)).pairNextRound()
        assertFalse(t.canPairNextRound)
        t.rounds[0].pairings.dropLast(1).forEach { t = t.report(1, it.playerOneId, MatchResult(2, 0)) }
        assertFalse(t.canPairNextRound)
        assertFailsWith<IllegalStateException> { t.pairNextRound() }
        t = t.report(1, t.rounds[0].pairings.last().playerOneId, MatchResult(2, 1))
        assertTrue(t.canPairNextRound)
    }

    @Test
    fun blankResultIsRejectedButAnIntentionalDrawIsAllowed() {
        assertFailsWith<IllegalArgumentException> { MatchResult(0, 0, 0) }
        val draw = MatchResult.intentionalDraw()
        val t = Tournament(EventConfig(), players(8)).pairNextRound().report(1, "p1", draw)
        val p1 = t.standings().first { it.player.id == "p1" }
        assertEquals(1, p1.matchPoints)
        assertEquals(0, p1.record.gamesPlayed)
    }

    @Test
    fun resultsAreCheckedAgainstTheFormat() {
        assertFailsWith<IllegalArgumentException> { MatchResult(2, 0).validateFor(MatchFormat.BEST_OF_1) }
        assertFailsWith<IllegalArgumentException> { MatchResult(3, 0).validateFor(MatchFormat.BEST_OF_3) }
        assertFailsWith<IllegalArgumentException> { MatchResult(2, 2).validateFor(MatchFormat.BEST_OF_3) }
        MatchResult(3, 2).validateFor(MatchFormat.BEST_OF_5)
        MatchResult(1, 0).validateFor(MatchFormat.BEST_OF_1)
        MatchResult(0, 0, 1).validateFor(MatchFormat.BEST_OF_1)
    }

    @Test
    fun reportingFromEitherSideGivesTheSameResult() {
        val t = Tournament(EventConfig(), players(8)).pairNextRound()
        val a = t.report(1, "p1", MatchResult(2, 1))
        val b = t.report(1, "p5", MatchResult(1, 2))
        assertEquals(a.rounds, b.rounds)
    }

    @Test
    fun byeCountsAsATwoZeroWin() {
        var t = Tournament(EventConfig(playerCount = 7), players(7)).pairNextRound()
        val rec = StandingsCalculator.records(t.players, t.rounds, MatchFormat.BEST_OF_3).getValue("p7")
        assertEquals(3, rec.matchPoints)
        assertEquals(6, rec.gamePoints)
        assertEquals(2, rec.gamesPlayed)
        assertTrue(rec.opponentIds.isEmpty())
    }

    @Test
    fun tiedPlayersShareARank() {
        // Two separate pods of identical results produce exact ties.
        val t = Tournament(EventConfig(playerCount = 4, rounds = 1), players(4)).pairNextRound()
            .report(1, "p1", MatchResult(2, 0)).report(1, "p2", MatchResult(2, 0))
        assertEquals(listOf(1, 1, 3, 3), t.standings().map { it.rank })
        assertEquals(listOf("p1", "p2", "p3", "p4"), t.standings().map { it.player.id })
    }

    @Test
    fun laterRoundsPairByStandingsWithoutRematches() {
        var t = Tournament(EventConfig(), players(8)).pairNextRound()
        // Seats 1-4 win round 1.
        t.rounds[0].pairings.forEach { t = t.report(1, it.playerOneId, MatchResult(2, 0)) }
        t = t.pairNextRound()
        val r2 = t.rounds[1].pairings.map { setOf(it.playerOneId, it.playerTwoId) }
        // Winners play winners, losers play losers.
        r2.forEach { pair -> assertTrue(pair.all { it in setOf("p1", "p2", "p3", "p4") } || pair.all { it in setOf("p5", "p6", "p7", "p8") }) }
        assertTrue(r2.none { it in Pairings.playedPairs(t.rounds.take(1)) })
    }

    @Test
    fun oddCountByeGoesToLowestRankedPlayerWithoutOne() {
        var t = Tournament(EventConfig(playerCount = 7), players(7)).pairNextRound()
        t.rounds[0].pairings.filter { !it.isBye }.forEach { t = t.report(1, it.playerOneId, MatchResult(2, 0)) }
        val lastWithoutBye = t.standings().map { it.player.id }.last { it != "p7" }
        t = t.pairNextRound()
        val bye = t.rounds[1].pairings.single { it.isBye }.playerOneId
        assertEquals(lastWithoutBye, bye)
    }

    @Test
    fun randomEventsNeverRematchOrRepeatByes() {
        val rng = Random(42)
        repeat(1000) {
            val n = rng.nextInt(EventConfig.MIN_PLAYERS, EventConfig.MAX_PLAYERS + 1)
            val rounds = rng.nextInt(1, minOf(EventConfig.MAX_ROUNDS, n - 1) + 1)
            val format = MatchFormat.entries.random(rng)
            var t = Tournament(EventConfig(n, rounds, format), players(n))
            while (!t.isFinished) {
                t = t.pairNextRound()
                val r = t.currentRound!!
                r.pairings.filter { !it.isBye }.forEach { p ->
                    val need = format.gamesToWin
                    val result = when (rng.nextInt(3)) {
                        0 -> MatchResult(need, rng.nextInt(need))
                        1 -> MatchResult(rng.nextInt(need), need)
                        else -> MatchResult(0, 0, 1)
                    }
                    t = t.report(r.number, p.playerOneId, result)
                }
            }
            val pairs = t.rounds.flatMap { r -> r.pairings.mapNotNull { p -> p.playerTwoId?.let { setOf(p.playerOneId, it) } } }
            // Very small pods playing many rounds (say 5 players, 4 rounds) can run out of
            // new opponents, so only check events with at least two players per round.
            if (rounds <= n / 2) assertEquals(pairs.size, pairs.toSet().size, "rematch with $n players, $rounds rounds")
            val byes = t.rounds.flatMap { r -> r.pairings.filter { it.isBye }.map { it.playerOneId } }
            assertEquals(byes.size, byes.toSet().size, "repeat bye with $n players")
            assertEquals(t.players.size, t.standings().size)
        }
    }

    @Test
    fun clockCountsDownThenCountsFiveExtraTurns() {
        var c = RoundClock()
        assertEquals(RoundClock.State.Running(3000), c.state)
        c = c.tick(2999)
        assertEquals(RoundClock.State.Running(1), c.state)
        assertFailsWith<IllegalStateException> { c.nextTurn() }
        c = c.tick(5)
        assertEquals(RoundClock.State.ExtraTurns(0, 5), c.state)
        repeat(5) { c = c.nextTurn() }
        assertEquals(RoundClock.State.ExtraTurns(5, 5), c.state)
        c = c.nextTurn()
        assertEquals(RoundClock.State.Over, c.state)
    }

    @Test
    fun addingTimeExtendsTheRound() {
        val c = RoundClock().tick(3000).addTime(60)
        assertEquals(RoundClock.State.Running(60), c.state)
    }

    @Test
    fun droppedPlayerKeepsResultsButIsNotPairedAgain() {
        var t = Tournament(EventConfig(), players(8)).pairNextRound()
        t.rounds[0].pairings.forEach { t = t.report(1, it.playerOneId, MatchResult(2, 0)) }
        t = t.drop("p5")
        assertTrue(t.isDropped("p5"))
        t = t.pairNextRound()
        val r2 = t.rounds[1].pairings
        assertTrue(r2.none { it.playerOneId == "p5" || it.playerTwoId == "p5" })
        // Seven players left, so someone gets a bye, and the dropped player stays in the standings.
        assertEquals(1, r2.count { it.isBye })
        assertEquals(8, t.standings().size)
        // p1 beat p5 in round 1, so p5 still counts toward p1's opponents.
        val p1 = t.standings().first { it.player.id == "p1" }
        assertTrue("p5" in p1.record.opponentIds)
    }

    @Test
    fun droppedPlayerCanComeBackBeforeTheNextRound() {
        var t = Tournament(EventConfig(), players(8)).pairNextRound()
        t.rounds[0].pairings.forEach { t = t.report(1, it.playerOneId, MatchResult(2, 0)) }
        t = t.drop("p5").undrop("p5").pairNextRound()
        assertTrue(t.rounds[1].pairings.none { it.isBye })
    }

    @Test
    fun cannotDropBelowTwoPlayers() {
        val t = Tournament(EventConfig(playerCount = 4, rounds = 2), players(4)).drop("p1").drop("p2")
        assertFailsWith<IllegalStateException> { t.drop("p3") }
    }
}
