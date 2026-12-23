package com.mtgswiss.app

import android.content.Context
import com.mtgswiss.engine.EventConfig
import com.mtgswiss.engine.MatchFormat
import com.mtgswiss.engine.MatchResult
import com.mtgswiss.engine.Pairing
import com.mtgswiss.engine.Player
import com.mtgswiss.engine.Round
import com.mtgswiss.engine.Tournament
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Saves the current event to a JSON file on the phone so nothing is lost if the app closes. */
class Storage(context: Context) {
    private val file = File(context.filesDir, "current_event.json")

    fun load(): AppState? = runCatching {
        if (!file.exists()) return null
        decode(JSONObject(file.readText()))
    }.getOrNull()

    fun save(state: AppState) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(encode(state).toString())
        tmp.renameTo(file)
    }

    private fun encode(s: AppState) = JSONObject().apply {
        put("version", 1)
        put("screen", when (s.screen) {
            Screen.Setup -> "setup"; Screen.Seating -> "seating"; else -> if (s.tournament != null) "event" else "setup"
        })
        put("knownNames", JSONArray(s.knownNames))
        put("selectedNames", JSONArray(s.selectedNames))
        put("rounds", s.rounds)
        put("format", s.format.name)
        put("seating", JSONArray(s.seating))
        put("eventTitle", s.eventTitle)
        put("createdAtMs", s.createdAtMs)
        put("clock", JSONObject().apply {
            put("durationSeconds", s.clock.durationSeconds)
            put("accumulatedMs", s.clock.accumulatedMs)
            put("runningSinceMs", s.clock.runningSinceMs ?: JSONObject.NULL)
            put("turn", s.clock.turn)
        })
        s.tournament?.let { t ->
            put("tournament", JSONObject().apply {
                put("playerCount", t.config.playerCount)
                put("rounds", t.config.rounds)
                put("format", t.config.format.name)
                put("dropped", JSONArray(t.droppedIds.toList()))
                put("players", JSONArray(t.players.map { p -> JSONObject().put("id", p.id).put("name", p.name).put("seat", p.seat) }))
                put("roundList", JSONArray(t.rounds.map { r ->
                    JSONObject().put("number", r.number).put("pairings", JSONArray(r.pairings.map { p ->
                        JSONObject().apply {
                            put("table", p.table)
                            put("one", p.playerOneId)
                            put("two", p.playerTwoId ?: JSONObject.NULL)
                            p.result?.let { res ->
                                put("result", JSONObject().put("w1", res.playerOneWins).put("w2", res.playerTwoWins).put("d", res.draws).put("id", res.isIntentionalDraw))
                            }
                        }
                    }))
                }))
            })
        }
    }

    private fun decode(o: JSONObject): AppState {
        val tournament = o.optJSONObject("tournament")?.let { t ->
            val players = t.getJSONArray("players").objects().map { Player(it.getString("id"), it.getString("name"), it.getInt("seat")) }
            val rounds = t.getJSONArray("roundList").objects().map { r ->
                Round(r.getInt("number"), r.getJSONArray("pairings").objects().map { p ->
                    Pairing(
                        table = p.getInt("table"),
                        playerOneId = p.getString("one"),
                        playerTwoId = if (p.isNull("two")) null else p.getString("two"),
                        result = p.optJSONObject("result")?.let { res ->
                            MatchResult(res.getInt("w1"), res.getInt("w2"), res.getInt("d"), res.getBoolean("id"))
                        },
                    )
                })
            }
            val dropped = t.optJSONArray("dropped")?.strings()?.toSet() ?: emptySet()
            Tournament(EventConfig(t.getInt("playerCount"), t.getInt("rounds"), MatchFormat.valueOf(t.getString("format"))), players, rounds, dropped)
        }
        val c = o.getJSONObject("clock")
        return AppState(
            screen = when (o.getString("screen")) {
                "seating" -> Screen.Seating
                "event" -> if (tournament != null) Screen.Event else Screen.Setup
                else -> Screen.Setup
            },
            knownNames = o.getJSONArray("knownNames").strings(),
            selectedNames = o.getJSONArray("selectedNames").strings(),
            rounds = o.getInt("rounds"),
            format = MatchFormat.valueOf(o.getString("format")),
            seating = o.getJSONArray("seating").strings(),
            tournament = tournament,
            clock = ClockState(
                durationSeconds = c.getInt("durationSeconds"),
                accumulatedMs = c.getLong("accumulatedMs"),
                runningSinceMs = if (c.isNull("runningSinceMs")) null else c.getLong("runningSinceMs"),
                turn = c.getInt("turn"),
            ),
            eventTitle = o.optString("eventTitle"),
            createdAtMs = o.optLong("createdAtMs"),
        )
    }

    private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
    private fun JSONArray.strings() = (0 until length()).map { getString(it) }
}
