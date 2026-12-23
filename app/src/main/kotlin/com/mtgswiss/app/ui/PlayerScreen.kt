package com.mtgswiss.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mtgswiss.app.AppState
import com.mtgswiss.app.EventViewModel
import com.mtgswiss.engine.Fraction
import com.mtgswiss.engine.Standing

private fun ordinal(n: Int) = n.toString() + when {
    n % 100 in 11..13 -> "th"
    n % 10 == 1 -> "st"
    n % 10 == 2 -> "nd"
    n % 10 == 3 -> "rd"
    else -> "th"
}

private data class Tiebreak(val name: String, val phrase: String, val value: (Standing) -> Fraction)

private val tiebreaks = listOf(
    Tiebreak("Opp match", "how strong their opponents were") { it.opponentsMatchWinRate },
    Tiebreak("Game", "their game win rate") { it.gameWinRate },
    Tiebreak("Opp game", "their opponents' game win rate") { it.opponentsGameWinRate },
)

@Composable
fun PlayerScreen(s: AppState, playerId: String, vm: EventViewModel) {
    val t = s.tournament ?: return
    val rows = t.standings()
    val me = rows.firstOrNull { it.player.id == playerId } ?: return
    val rec = me.record
    val dropped = t.isDropped(playerId)
    var confirmDrop by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    ScreenFrame(
        title = me.player.name,
        onBack = vm::back,
        footer = if (t.isFinished) null else {
            {
                error?.let { Text(it, style = T.small.copy(color = C.neg)) }
                if (dropped) Button("Bring ${me.player.name} back", { vm.undrop(playerId) }, ButtonKind.Secondary)
                else Button("Drop from event", { confirmDrop = true }, ButtonKind.Secondary)
            }
        },
    ) {
        if (dropped) {
            Text(
                "Dropped. Their results still count, but they won't be paired in later rounds",
                style = T.small.copy(color = C.accent),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(ordinal(me.rank), style = T.body.copy(fontSize = 40.sp, lineHeight = 48.sp, fontWeight = FontWeight.Medium))
                    Spacer(Modifier.width(12.dp))
                    Text("of ${rows.size}", style = T.body.copy(color = C.t2), modifier = Modifier.padding(bottom = 8.dp))
                }
                Text(
                    "${me.matchPoints} points · ${rec.wins}–${rec.losses}–${rec.draws} in matches · ${pct(me.gameWinRate)} of games",
                    style = T.small, modifier = Modifier.padding(top = 4.dp),
                )
            }
            Panel(padding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp)) {
                Text("Matches", style = T.small, modifier = Modifier.padding(bottom = 4.dp))
                for (round in t.rounds) {
                    val p = round.pairings.firstOrNull { it.playerOneId == playerId || it.playerTwoId == playerId } ?: continue
                    Divider()
                    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("R${round.number}", style = T.num.copy(fontSize = 13.sp, color = C.t3), modifier = Modifier.width(32.dp))
                        val oppId = if (p.playerOneId == playerId) p.playerTwoId else p.playerOneId
                        Text(oppId?.let { t.player(it).name } ?: "Bye", style = T.body, modifier = Modifier.weight(1f))
                        val r = p.result?.let { if (p.playerOneId == playerId) it else it.swapped() }
                        val (word, color) = when {
                            p.isBye -> "Won" to C.pos
                            r == null -> "Playing" to C.t3
                            r.playerOneWins > r.playerTwoWins -> "Won" to C.pos
                            r.playerOneWins < r.playerTwoWins -> "Lost" to C.neg
                            else -> "Drew" to C.t2
                        }
                        Text(word, style = T.small.copy(color = color))
                        val score = when {
                            p.isBye -> "bye"
                            r == null -> ""
                            r.isIntentionalDraw -> "ID"
                            r.draws > 0 -> "${r.playerOneWins}–${r.playerTwoWins}–${r.draws}"
                            else -> "${r.playerOneWins}–${r.playerTwoWins}"
                        }
                        Text(score, style = T.num, modifier = Modifier.width(64.dp), textAlign = TextAlign.End)
                    }
                }
            }
            WhyRank(me, rows)
            Text(
                "Game win rate: ${rec.gamePoints} game points ÷ (3 × ${rec.gamesPlayed} games) = ${pct(me.gameWinRate)}" +
                    if (me.gameWinRate == Fraction.ONE_THIRD && rec.gamesPlayed > 0 && Fraction.of(rec.gamePoints, 3 * rec.gamesPlayed) < Fraction.ONE_THIRD) ", raised to the 33% minimum" else "",
                style = T.small.copy(color = C.t3),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
    if (confirmDrop) {
        val inMatch = t.currentRound?.pairings?.any { !it.isReported && (it.playerOneId == playerId || it.playerTwoId == playerId) } == true
        DropDialog(me.player.name, inMatch, onConfirm = { confirmDrop = false; error = vm.drop(playerId) }, onDismiss = { confirmDrop = false })
    }
}

@Composable
private fun DropDialog(name: String, inMatch: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Drop $name?") },
        text = {
            Text(
                "$name won't be paired in later rounds. Their results so far still count." +
                    if (inMatch) " Their match this round still needs a result." else ""
            )
        },
        confirmButton = { TextButton(onConfirm) { Text("Drop") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
        containerColor = C.card, titleContentColor = C.t1, textContentColor = C.t2,
    )
}

@Composable
private fun WhyRank(me: Standing, rows: List<Standing>) {
    val group = rows.filter { it.matchPoints == me.matchPoints }
    Panel {
        Text("Why ${ordinal(me.rank)}", style = T.small, modifier = Modifier.padding(bottom = 8.dp))
        if (group.size == 1) {
            Text("${me.player.name} is the only player with ${me.matchPoints} points, so no tiebreaker was needed.", style = T.body)
            return@Panel
        }
        val names = group.map { it.player.name }
        val listed = if (names.size == 2) names.joinToString(" and ") else names.dropLast(1).joinToString(", ") + " and " + names.last()
        val decider = tiebreaks.firstOrNull { tb -> group.map(tb.value).toSet().size > 1 }
        if (decider == null) {
            Text("$listed have ${me.matchPoints} points and are level on every tiebreaker, so they share the rank.", style = T.body)
            return@Panel
        }
        Text("$listed all have ${me.matchPoints} points. The tiebreaker that separates them is ${decider.phrase}.", style = T.body, modifier = Modifier.padding(bottom = 16.dp))
        for (g in group) {
            val mine = g.player.id == me.player.id
            val v = decider.value(g)
            Row(Modifier.fillMaxWidth().height(28.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(g.player.name, style = T.small.copy(color = if (mine) C.t1 else C.t2), modifier = Modifier.width(72.dp), maxLines = 1)
                Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(C.raised)) {
                    Box(Modifier.fillMaxWidth(v.toDouble().toFloat().coerceIn(0f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(if (mine) C.accent else C.t3))
                }
                Text(pct(v), style = T.num.copy(fontSize = 13.sp, color = if (mine) C.t1 else C.t2), modifier = Modifier.width(48.dp), textAlign = TextAlign.End)
            }
        }
    }
}

