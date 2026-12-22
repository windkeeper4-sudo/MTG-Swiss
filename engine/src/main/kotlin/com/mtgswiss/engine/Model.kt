package com.mtgswiss.engine

/** A player in one event. [seat] is the draft seat the organizer assigned, starting at 1. */
data class Player(val id: String, val name: String, val seat: Int)

enum class MatchFormat(val bestOf: Int) {
    BEST_OF_1(1),
    BEST_OF_3(3),
    BEST_OF_5(5);

    /** Games a player needs to win the match. */
    val gamesToWin: Int get() = (bestOf + 1) / 2
}

data class EventConfig(
    val playerCount: Int = 8,
    val rounds: Int = 3,
    val format: MatchFormat = MatchFormat.BEST_OF_3,
) {
    init {
        require(playerCount in MIN_PLAYERS..MAX_PLAYERS) { "Player count must be $MIN_PLAYERS to $MAX_PLAYERS" }
        require(rounds in MIN_ROUNDS..MAX_ROUNDS) { "Rounds must be $MIN_ROUNDS to $MAX_ROUNDS" }
    }

    companion object {
        const val MIN_PLAYERS = 4
        const val MAX_PLAYERS = 16
        const val MIN_ROUNDS = 1
        const val MAX_ROUNDS = 4
    }
}

/**
 * The games of one match, from the first player's side. A drawn match must be entered
 * on purpose: 0-0-0 is only allowed through [intentionalDraw], so an untouched result
 * can never be recorded as a draw by accident.
 */
data class MatchResult(
    val playerOneWins: Int,
    val playerTwoWins: Int,
    val draws: Int = 0,
    val isIntentionalDraw: Boolean = false,
) {
    init {
        require(playerOneWins >= 0 && playerTwoWins >= 0 && draws >= 0) { "Game counts can't be negative" }
        if (isIntentionalDraw) {
            require(playerOneWins == 0 && playerTwoWins == 0 && draws == 0) { "An intentional draw has no games" }
        } else {
            require(playerOneWins + playerTwoWins + draws > 0) {
                "A result needs at least one game. Use an intentional draw for 0-0-0"
            }
        }
    }

    val gamesPlayed: Int get() = playerOneWins + playerTwoWins + draws

    fun validateFor(format: MatchFormat) {
        if (isIntentionalDraw) return
        val need = format.gamesToWin
        require(playerOneWins <= need && playerTwoWins <= need) { "No one can win more than $need games in ${format.name}" }
        require(!(playerOneWins == need && playerTwoWins == need)) { "Both players can't win the match" }
        require(playerOneWins + playerTwoWins <= format.bestOf) { "Too many decided games for ${format.name}" }
    }

    fun swapped(): MatchResult = copy(playerOneWins = playerTwoWins, playerTwoWins = playerOneWins)

    companion object {
        fun intentionalDraw() = MatchResult(0, 0, 0, isIntentionalDraw = true)
    }
}

/** One table in a round. [playerTwoId] is null for a bye. [result] is null until reported. */
data class Pairing(
    val table: Int,
    val playerOneId: String,
    val playerTwoId: String?,
    val result: MatchResult? = null,
) {
    val isBye: Boolean get() = playerTwoId == null
    val isReported: Boolean get() = isBye || result != null
}

data class Round(val number: Int, val pairings: List<Pairing>) {
    val isComplete: Boolean get() = pairings.all { it.isReported }
    val unreportedCount: Int get() = pairings.count { !it.isReported }
}
