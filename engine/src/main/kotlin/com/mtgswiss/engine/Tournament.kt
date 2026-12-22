package com.mtgswiss.engine

/** One draft event: its players, settings and rounds so far. Immutable; every change returns a new copy. */
data class Tournament(
    val config: EventConfig,
    val players: List<Player>,
    val rounds: List<Round> = emptyList(),
) {
    init {
        require(players.size == config.playerCount) { "Expected ${config.playerCount} players, got ${players.size}" }
        require(players.map { it.id }.toSet().size == players.size) { "Player ids must be unique" }
        require(players.map { it.seat }.sorted() == (1..players.size).toList()) { "Seats must be 1 to ${players.size}, each used once" }
    }

    val currentRound: Round? get() = rounds.lastOrNull()

    val isFinished: Boolean get() = rounds.size == config.rounds && currentRound?.isComplete == true

    /** A new round can start once every match in the current one is reported. */
    val canPairNextRound: Boolean
        get() = rounds.size < config.rounds && (currentRound?.isComplete ?: true)

    fun pairNextRound(): Tournament {
        check(canPairNextRound) {
            val open = currentRound?.unreportedCount ?: 0
            if (open > 0) "$open match(es) still need a result" else "All ${config.rounds} rounds are done"
        }
        val next = if (rounds.isEmpty()) Pairings.firstRound(players)
        else Pairings.nextRound(rounds.size + 1, standings(), rounds)
        return copy(rounds = rounds + next)
    }

    /** Record or correct a result. [result] is from the side of [playerId]. */
    fun report(roundNumber: Int, playerId: String, result: MatchResult): Tournament {
        result.validateFor(config.format)
        val round = rounds.firstOrNull { it.number == roundNumber } ?: error("No round $roundNumber")
        check(roundNumber == rounds.size) { "Only the current round can be changed" }
        val pairing = round.pairings.firstOrNull { it.playerOneId == playerId || it.playerTwoId == playerId }
            ?: error("Player $playerId isn't in round $roundNumber")
        check(!pairing.isBye) { "A bye has no result to report" }
        val normalized = if (pairing.playerOneId == playerId) result else result.swapped()
        val updated = round.copy(pairings = round.pairings.map { if (it == pairing) it.copy(result = normalized) else it })
        return copy(rounds = rounds.map { if (it.number == roundNumber) updated else it })
    }

    fun standings(): List<Standing> = StandingsCalculator.standings(players, rounds, config.format)

    fun player(id: String): Player = players.first { it.id == id }
}
