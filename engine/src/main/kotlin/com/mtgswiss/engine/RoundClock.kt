package com.mtgswiss.engine

/**
 * The round clock. It counts down from [durationSeconds] (50 minutes by default). When
 * time runs out it becomes a turn counter, following the end-of-round procedure in the
 * Magic Tournament Rules: the active player finishes their turn (turn 0), then
 * [extraTurns] more turns are played. Games still going after that are draws.
 */
data class RoundClock(
    val durationSeconds: Int = DEFAULT_DURATION_SECONDS,
    val extraTurns: Int = DEFAULT_EXTRA_TURNS,
    val elapsedSeconds: Int = 0,
    val turn: Int = 0,
) {
    sealed interface State {
        data class Running(val remainingSeconds: Int) : State
        data class ExtraTurns(val turn: Int, val of: Int) : State
        data object Over : State
    }

    val state: State
        get() = when {
            elapsedSeconds < durationSeconds -> State.Running(durationSeconds - elapsedSeconds)
            turn <= extraTurns -> State.ExtraTurns(turn, extraTurns)
            else -> State.Over
        }

    fun tick(seconds: Int = 1): RoundClock = copy(elapsedSeconds = minOf(durationSeconds, elapsedSeconds + seconds))

    /** Gives the round more time, e.g. the +1 minute button. */
    fun addTime(seconds: Int): RoundClock = copy(durationSeconds = durationSeconds + seconds)

    /** Moves to the next extra turn once time is up. After the last turn the round is over. */
    fun nextTurn(): RoundClock {
        check(state is State.ExtraTurns) { "Turns only count after time runs out" }
        return copy(turn = turn + 1)
    }

    companion object {
        const val DEFAULT_DURATION_SECONDS = 50 * 60
        const val DEFAULT_EXTRA_TURNS = 5
    }
}
