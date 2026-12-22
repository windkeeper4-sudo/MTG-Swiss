package com.mtgswiss.engine

/** Everything one player has done so far, counting only reported matches. */
data class PlayerRecord(
    val player: Player,
    val wins: Int,
    val losses: Int,
    val draws: Int,
    val byes: Int,
    val gamePoints: Int,
    val gamesPlayed: Int,
    val opponentIds: List<String>,
) {
    val matchesPlayed: Int get() = wins + losses + draws
    val matchPoints: Int get() = 3 * wins + draws

    /** Match win rate with the 33% floor. Byes count as match wins. */
    val matchWinRate: Fraction
        get() = if (matchesPlayed == 0) Fraction.ONE_THIRD
        else Fraction.maxOf(Fraction.ONE_THIRD, Fraction.of(matchPoints, 3 * matchesPlayed))

    /** Game win rate with the 33% floor. A drawn game is worth 1 of 3 points. */
    val gameWinRate: Fraction
        get() = if (gamesPlayed == 0) Fraction.ONE_THIRD
        else Fraction.maxOf(Fraction.ONE_THIRD, Fraction.of(gamePoints, 3 * gamesPlayed))
}

data class Standing(
    val rank: Int,
    val record: PlayerRecord,
    val opponentsMatchWinRate: Fraction,
    val gameWinRate: Fraction,
    val opponentsGameWinRate: Fraction,
) {
    val player: Player get() = record.player
    val matchPoints: Int get() = record.matchPoints
}

object StandingsCalculator {

    fun records(players: List<Player>, rounds: List<Round>, format: MatchFormat): Map<String, PlayerRecord> {
        val acc = players.associate { it.id to Acc() }
        for (round in rounds) {
            for (pairing in round.pairings) {
                val one = acc.getValue(pairing.playerOneId)
                val twoId = pairing.playerTwoId
                if (twoId == null) {
                    // A bye is a match win, scored as the games needed to win (2-0 in best of 3).
                    one.wins++; one.byes++
                    one.gamePoints += 3 * format.gamesToWin
                    one.gamesPlayed += format.gamesToWin
                    continue
                }
                val result = pairing.result ?: continue
                val two = acc.getValue(twoId)
                one.add(result, twoId)
                two.add(result.swapped(), pairing.playerOneId)
            }
        }
        return players.associate { p ->
            val a = acc.getValue(p.id)
            p.id to PlayerRecord(p, a.wins, a.losses, a.draws, a.byes, a.gamePoints, a.gamesPlayed, a.opponents.toList())
        }
    }

    /**
     * Standings in the official order: match points, then opponents' match win rate,
     * then game win rate, then opponents' game win rate. All rates are floored at 33%
     * before they are compared or averaged. Players still tied share a rank (1, 2, 2, 4)
     * and are listed by seat.
     */
    fun standings(players: List<Player>, rounds: List<Round>, format: MatchFormat): List<Standing> {
        val records = records(players, rounds, format)
        val rows = records.values.map { r ->
            val opponents = r.opponentIds.map { records.getValue(it) }
            Standing(
                rank = 0,
                record = r,
                opponentsMatchWinRate = if (opponents.isEmpty()) Fraction.ONE_THIRD
                else Fraction.average(opponents.map { it.matchWinRate }),
                gameWinRate = r.gameWinRate,
                opponentsGameWinRate = if (opponents.isEmpty()) Fraction.ONE_THIRD
                else Fraction.average(opponents.map { it.gameWinRate }),
            )
        }
        val sorted = rows.sortedWith(rankOrder.thenBy { it.player.seat })
        var rank = 0
        return sorted.mapIndexed { i, s ->
            if (i == 0 || rankOrder.compare(sorted[i - 1], s) != 0) rank = i + 1
            s.copy(rank = rank)
        }
    }

    private val rankOrder: Comparator<Standing> =
        compareByDescending<Standing> { it.matchPoints }
            .thenByDescending { it.opponentsMatchWinRate }
            .thenByDescending { it.gameWinRate }
            .thenByDescending { it.opponentsGameWinRate }

    private class Acc {
        var wins = 0; var losses = 0; var draws = 0; var byes = 0
        var gamePoints = 0; var gamesPlayed = 0
        val opponents = mutableListOf<String>()

        fun add(r: MatchResult, opponentId: String) {
            opponents += opponentId
            when {
                r.playerOneWins > r.playerTwoWins -> wins++
                r.playerOneWins < r.playerTwoWins -> losses++
                else -> draws++
            }
            gamePoints += 3 * r.playerOneWins + r.draws
            gamesPlayed += r.gamesPlayed
        }
    }
}
