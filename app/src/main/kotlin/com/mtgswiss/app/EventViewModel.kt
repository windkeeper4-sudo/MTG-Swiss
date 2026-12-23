package com.mtgswiss.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mtgswiss.engine.EventConfig
import com.mtgswiss.engine.MatchFormat
import com.mtgswiss.engine.MatchResult
import com.mtgswiss.engine.Player
import com.mtgswiss.engine.Tournament
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EventViewModel(app: Application) : AndroidViewModel(app) {
    private val storage = Storage(app)
    private val _state = MutableStateFlow(storage.load() ?: AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private fun update(f: (AppState) -> AppState) {
        val next = f(_state.value)
        _state.value = next
        runCatching { storage.save(next) }
    }

    private fun now() = System.currentTimeMillis()

    // Setup

    fun toggleName(name: String) = update { s ->
        val selected = if (name in s.selectedNames) s.selectedNames - name
        else if (s.selectedNames.size < EventConfig.MAX_PLAYERS) s.selectedNames + name else s.selectedNames
        s.copy(selectedNames = selected)
    }

    fun addName(raw: String) {
        val name = raw.trim()
        if (name.isEmpty()) return
        update { s ->
            val existing = s.knownNames.firstOrNull { it.equals(name, ignoreCase = true) }
            val n = existing ?: name
            s.copy(
                knownNames = if (existing == null) s.knownNames + n else s.knownNames,
                selectedNames = if (n in s.selectedNames || s.selectedNames.size >= EventConfig.MAX_PLAYERS) s.selectedNames else s.selectedNames + n,
            )
        }
    }

    /** Takes a player out of this event. They stay in the regulars list. */
    fun removeFromEvent(name: String) = update { it.copy(selectedNames = it.selectedNames - name) }

    /** Deletes a name from the regulars list entirely. */
    fun deleteRegular(name: String) = update {
        it.copy(knownNames = it.knownNames - name, selectedNames = it.selectedNames - name, seating = it.seating - name)
    }

    fun setRounds(r: Int) = update { it.copy(rounds = r) }
    fun setFormat(f: MatchFormat) = update { it.copy(format = f) }

    fun goToSeating() = update { s ->
        if (!s.playerCountOk) return@update s
        val keep = s.seating.filter { it in s.selectedNames }
        val seating = keep + s.selectedNames.filter { it !in keep }
        s.copy(seating = seating, screen = Screen.Seating)
    }

    // Seating

    fun swapSeats(a: Int, b: Int) = update { s ->
        val l = s.seating.toMutableList()
        if (a !in l.indices || b !in l.indices) return@update s
        l[a] = l[b].also { l[b] = l[a] }
        s.copy(seating = l)
    }

    fun shuffleSeats() = update { it.copy(seating = it.seating.shuffled()) }

    fun startEvent() = update { s ->
        val players = s.seating.mapIndexed { i, name -> Player(id = "s${i + 1}", name = name, seat = i + 1) }
        val t = Tournament(EventConfig(players.size, s.rounds, s.format), players).pairNextRound()
        val created = now()
        s.copy(
            tournament = t,
            clock = ClockState.startedAt(created),
            createdAtMs = created,
            eventTitle = "Draft · " + SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(created)),
            screen = Screen.Event,
        )
    }

    // Rounds

    /** Returns an error message, or null when the result was saved. */
    fun report(round: Int, playerId: String, result: MatchResult): String? {
        val t = _state.value.tournament ?: return "No event running"
        return try {
            val next = t.report(round, playerId, result)
            update { it.copy(tournament = next) }
            null
        } catch (e: IllegalArgumentException) {
            e.message
        } catch (e: IllegalStateException) {
            e.message
        }
    }

    fun pairNextRound() = update { s ->
        val t = s.tournament ?: return@update s
        if (!t.canPairNextRound) return@update s
        s.copy(tournament = t.pairNextRound(), clock = ClockState.startedAt(now()))
    }

    /** Returns an error message, or null when the player was dropped. */
    fun drop(playerId: String): String? {
        val t = _state.value.tournament ?: return "No event running"
        return try {
            val next = t.drop(playerId)
            update { it.copy(tournament = next) }
            null
        } catch (e: IllegalStateException) {
            e.message
        }
    }

    fun undrop(playerId: String) = update { s -> s.copy(tournament = s.tournament?.undrop(playerId)) }

    fun pauseClock() = update { it.copy(clock = it.clock.pause(now())) }
    fun resumeClock() = update { it.copy(clock = it.clock.resume(now())) }
    fun addMinute() = update { it.copy(clock = it.clock.copy(durationSeconds = it.clock.durationSeconds + 60)) }
    fun nextTurn() = update { it.copy(clock = it.clock.copy(turn = it.clock.turn + 1)) }

    // Navigation

    fun open(screen: Screen) = update { it.copy(screen = screen) }

    fun back() = update { s ->
        s.copy(screen = when (s.screen) {
            Screen.Seating -> Screen.Setup
            is Screen.PlayerDetail, Screen.Share -> Screen.Event
            else -> s.screen
        })
    }

    fun newDraft() = update { s ->
        AppState(knownNames = s.knownNames, selectedNames = s.selectedNames, rounds = s.rounds, format = s.format, seating = s.seating)
    }
}
