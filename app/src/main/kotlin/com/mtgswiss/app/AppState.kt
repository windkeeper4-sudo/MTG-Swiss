package com.mtgswiss.app

import com.mtgswiss.engine.EventConfig
import com.mtgswiss.engine.MatchFormat
import com.mtgswiss.engine.RoundClock
import com.mtgswiss.engine.Tournament

/** Where the organizer is in the app. */
sealed interface Screen {
    data object Setup : Screen
    data object Seating : Screen
    data object Event : Screen
    data class PlayerDetail(val playerId: String) : Screen
    data object Share : Screen
}

/**
 * The round clock as wall-clock bookkeeping, so it keeps counting while the phone is
 * locked or the app is closed. Converted to the engine's [RoundClock] for display.
 */
data class ClockState(
    val durationSeconds: Int = RoundClock.DEFAULT_DURATION_SECONDS,
    val accumulatedMs: Long = 0,
    val runningSinceMs: Long? = null,
    val turn: Int = 0,
) {
    fun elapsedMs(now: Long): Long = accumulatedMs + (runningSinceMs?.let { now - it } ?: 0)

    fun toEngine(now: Long): RoundClock =
        RoundClock(durationSeconds = durationSeconds, elapsedSeconds = (elapsedMs(now) / 1000).toInt().coerceAtMost(durationSeconds), turn = turn)

    val isRunning: Boolean get() = runningSinceMs != null

    fun pause(now: Long) = if (runningSinceMs == null) this else copy(accumulatedMs = elapsedMs(now), runningSinceMs = null)
    fun resume(now: Long) = if (runningSinceMs != null) this else copy(runningSinceMs = now)

    companion object {
        fun startedAt(now: Long) = ClockState(runningSinceMs = now)
    }
}

data class AppState(
    val screen: Screen = Screen.Setup,
    val knownNames: List<String> = emptyList(),
    val selectedNames: List<String> = emptyList(),
    val rounds: Int = 3,
    val format: MatchFormat = MatchFormat.BEST_OF_3,
    /** Names in seat order: index 0 is seat 1. */
    val seating: List<String> = emptyList(),
    val tournament: Tournament? = null,
    val clock: ClockState = ClockState(),
    val eventTitle: String = "",
    val createdAtMs: Long = 0,
) {
    val playerCountOk: Boolean get() = selectedNames.size in EventConfig.MIN_PLAYERS..EventConfig.MAX_PLAYERS
}
