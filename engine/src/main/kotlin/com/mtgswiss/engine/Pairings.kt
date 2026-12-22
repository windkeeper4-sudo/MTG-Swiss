package com.mtgswiss.engine

object Pairings {

    /**
     * Round 1 pairs across the table: with 8 seats, 1-5, 2-6, 3-7 and 4-8. With an odd
     * count the last seat gets the bye and the others pair across as if it were empty.
     */
    fun firstRound(players: List<Player>): Round {
        val bySeat = players.sortedBy { it.seat }
        val byePlayer = if (bySeat.size % 2 == 1) bySeat.last() else null
        val seated = if (byePlayer != null) bySeat.dropLast(1) else bySeat
        val half = seated.size / 2
        val pairings = (0 until half).map { i ->
            Pairing(table = i + 1, playerOneId = seated[i].id, playerTwoId = seated[i + half].id)
        }.toMutableList()
        if (byePlayer != null) pairings += Pairing(table = pairings.size + 1, playerOneId = byePlayer.id, playerTwoId = null)
        return Round(1, pairings)
    }

    /**
     * Later rounds go down the standings and pair each player with the highest-ranked
     * player left that they haven't played. Players are paired down into the next record
     * group when needed. If a player has nobody left, it backs up and tries the next
     * choice, so rematches only happen when no rematch-free pairing exists. With an odd
     * count, the lowest-ranked player who hasn't had a bye gets it, unless that would
     * force a rematch, in which case the next player up gets it. Nobody gets a second
     * bye while someone else hasn't had one.
     */
    fun nextRound(number: Int, standings: List<Standing>, previousRounds: List<Round>): Round {
        val order = standings.map { it.player.id }
        val played = playedPairs(previousRounds)
        val hadBye = previousRounds.flatMap { r -> r.pairings.filter { it.isBye }.map { it.playerOneId } }.toSet()

        // Bye candidates from the bottom of the standings up. A second bye is avoided first,
        // then rematches.
        val odd = order.size % 2 == 1
        val fresh: List<String?> = if (odd) order.reversed().filter { it !in hadBye } else listOf(null)
        val repeat: List<String?> = if (odd) order.reversed().filter { it in hadBye } else emptyList()

        fun attempt(candidates: List<String?>, allowRematch: Boolean) = candidates.firstNotNullOfOrNull { bye ->
            pair(order.filter { it != bye }, played, allowRematch)?.let { bye to it }
        }

        val (byeId, matches) = attempt(fresh, allowRematch = false)
            ?: attempt(fresh, allowRematch = true)
            ?: attempt(repeat, allowRematch = false)
            ?: attempt(repeat, allowRematch = true)
            ?: error("Could not pair round $number")

        val pairings = matches.mapIndexed { i, (a, b) -> Pairing(i + 1, a, b) }.toMutableList()
        if (byeId != null) pairings += Pairing(pairings.size + 1, byeId, null)
        return Round(number, pairings)
    }

    fun playedPairs(rounds: List<Round>): Set<Set<String>> =
        rounds.flatMap { r -> r.pairings.mapNotNull { p -> p.playerTwoId?.let { setOf(p.playerOneId, it) } } }.toSet()

    private fun pair(
        remaining: List<String>,
        played: Set<Set<String>>,
        allowRematch: Boolean,
    ): List<Pair<String, String>>? {
        if (remaining.isEmpty()) return emptyList()
        val first = remaining.first()
        val rest = remaining.drop(1)
        for (candidate in rest) {
            if (!allowRematch && setOf(first, candidate) in played) continue
            val tail = pair(rest - candidate, played, allowRematch) ?: continue
            return listOf(first to candidate) + tail
        }
        return null
    }
}
