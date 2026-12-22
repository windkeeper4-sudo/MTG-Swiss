package com.mtgswiss.engine

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Results from a real Thursday draft, reconstructed from the old app's standings
 * screenshots. The final standings must match what that app showed.
 */
class RealEventTest {

    private val names = listOf("Chester", "Doug", "Jeff", "Tommy", "Brad", "Alex", "Ethan", "Will")
    private val players = names.mapIndexed { i, n -> Player(n, n, i + 1) }

    private fun m(table: Int, a: String, b: String, aw: Int, bw: Int, d: Int = 0) =
        Pairing(table, a, b, MatchResult(aw, bw, d))

    private val rounds = listOf(
        Round(1, listOf(m(1, "Alex", "Tommy", 2, 0), m(2, "Chester", "Jeff", 2, 1), m(3, "Ethan", "Doug", 2, 1), m(4, "Brad", "Will", 1, 1, 1))),
        Round(2, listOf(m(1, "Alex", "Chester", 2, 1), m(2, "Brad", "Ethan", 2, 0), m(3, "Will", "Doug", 2, 0), m(4, "Tommy", "Jeff", 0, 0, 1))),
        Round(3, listOf(m(1, "Alex", "Brad", 2, 0), m(2, "Will", "Chester", 2, 0), m(3, "Tommy", "Ethan", 2, 0, 1), m(4, "Jeff", "Doug", 2, 0, 1))),
    )

    private fun f(x: Fraction) = "%.2f".format(x.toDouble())

    @Test
    fun finalStandingsMatchTheOldApp() {
        val rows = StandingsCalculator.standings(players, rounds, MatchFormat.BEST_OF_3)
        val actual = rows.map { listOf(it.rank.toString(), it.player.name, it.matchPoints.toString(), f(it.opponentsMatchWinRate), f(it.gameWinRate), f(it.opponentsGameWinRate)) }
        val expected = listOf(
            listOf("1", "Alex", "9", "0.41", "0.86", "0.43"),
            listOf("2", "Will", "7", "0.37", "0.76", "0.39"),
            listOf("3", "Brad", "4", "0.70", "0.48", "0.65"),
            listOf("4", "Tommy", "4", "0.59", "0.44", "0.57"),
            listOf("5", "Jeff", "4", "0.37", "0.52", "0.38"),
            listOf("6", "Chester", "3", "0.74", "0.38", "0.71"),
            listOf("7", "Ethan", "3", "0.41", "0.33", "0.42"),
            listOf("8", "Doug", "0", "0.52", "0.33", "0.54"),
        )
        assertEquals(expected, actual)
    }

    @Test
    fun tommysGameWinRateIsEightOfEighteen() {
        val tommy = StandingsCalculator.records(players, rounds, MatchFormat.BEST_OF_3).getValue("Tommy")
        assertEquals(8, tommy.gamePoints)
        assertEquals(6, tommy.gamesPlayed)
        assertEquals(Fraction.of(8, 18), tommy.gameWinRate)
    }

    @Test
    fun afterRoundOneTheFloorTiesTheZeroGamePlayersOnGameRate() {
        // The old app sorted on raw values here. Officially, 0% and 33% both count as 33%.
        val rows = StandingsCalculator.standings(players, rounds.take(1), MatchFormat.BEST_OF_3).associateBy { it.player.name }
        assertEquals(Fraction.ONE_THIRD, rows.getValue("Tommy").gameWinRate)
        assertEquals(Fraction.ONE_THIRD, rows.getValue("Doug").gameWinRate)
        assertEquals(Fraction.ONE_THIRD, rows.getValue("Jeff").gameWinRate)
    }
}
