package com.mtgswiss.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mtgswiss.app.AppState
import com.mtgswiss.app.EventViewModel
import com.mtgswiss.app.Screen
import com.mtgswiss.engine.MatchResult
import com.mtgswiss.engine.Pairing
import com.mtgswiss.engine.RoundClock
import com.mtgswiss.engine.Tournament
import kotlinx.coroutines.delay

@Composable
fun EventScreen(s: AppState, vm: EventViewModel) {
    val t = s.tournament ?: return
    var tab by rememberSaveable { mutableStateOf(if (t.isFinished) Tab.Standings else Tab.Round) }
    val nav: @Composable () -> Unit = { BottomNav(tab) { tab = it } }
    when (tab) {
        Tab.Round -> RoundTab(s, t, vm, nav) { tab = Tab.Standings }
        Tab.Standings -> StandingsTab(s, t, vm, nav)
        Tab.Seats -> SeatsTab(t, nav)
    }
}

@Composable
private fun RoundTab(s: AppState, t: Tournament, vm: EventViewModel, nav: @Composable () -> Unit, showStandings: () -> Unit) {
    val round = t.currentRound ?: return
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { now = System.currentTimeMillis(); delay(250) }
    }
    val clock = s.clock.toEngine(now)
    var editing by remember(round.number) { mutableStateOf<Int?>(null) }
    val open = round.pairings.filter { !it.isReported }
    val done = round.pairings.filter { it.isReported }
    ScreenFrame(
        title = "Round ${round.number} of ${t.config.rounds}",
        footer = {
            when {
                round.isComplete && t.isFinished -> Button("See final standings", showStandings)
                round.isComplete -> Button("Pair round ${round.number + 1}", vm::pairNextRound)
                round.number == t.config.rounds -> Button("Final standings after ${open.size} more result${if (open.size == 1) "" else "s"}", {}, ButtonKind.Disabled)
                else -> Button("Pair round ${round.number + 1} after ${open.size} more result${if (open.size == 1) "" else "s"}", {}, ButtonKind.Disabled)
            }
        },
        bottomBar = nav,
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!round.isComplete) ClockCard(clock, s.clock.isRunning, t.config.format.bestOf, vm)
            SpacedRow(Modifier.padding(horizontal = 4.dp)) {
                Text(if (clock.state is RoundClock.State.Running) "Matches" else "Still playing", style = T.small)
                Text("${done.size}/${round.pairings.size} reported", style = T.small.copy(color = C.t3))
            }
            // Keyed by table so that saving one result doesn't reset what's typed into the others.
            for (p in open) key(round.number, p.table) { ResultCard(t, round.number, p, vm, null) }
            editing?.let { table ->
                round.pairings.firstOrNull { it.table == table && it.isReported && !it.isBye }?.let { p ->
                    key(round.number, p.table, "edit") { ResultCard(t, round.number, p, vm) { editing = null } }
                }
            }
            for (bye in round.pairings.filter { it.isBye }) {
                Panel(padding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)) {
                    SpacedRow {
                        Text(t.player(bye.playerOneId).name, style = T.body)
                        Text("Bye", style = T.body.copy(color = C.accent, fontWeight = FontWeight.Medium))
                    }
                    Text(
                        "Sits out this round and gets a match win, scored ${t.config.format.gamesToWin}–0",
                        style = T.small.copy(color = C.t3),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            val played = done.filter { !it.isBye }
            if (played.isNotEmpty()) {
                Panel(padding = PaddingValues(horizontal = 20.dp, vertical = 4.dp)) {
                    played.forEachIndexed { i, p ->
                        if (i > 0) Divider()
                        ReportedRow(t, p) { editing = p.table }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClockCard(clock: RoundClock, running: Boolean, bestOf: Int, vm: EventViewModel) {
    when (val st = clock.state) {
        is RoundClock.State.Running -> Panel(padding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp)) {
            SpacedRow {
                Text("Time left", style = T.small)
                Text("Best of $bestOf", style = T.small.copy(color = C.t3))
            }
            SpacedRow(Modifier.padding(top = 8.dp, bottom = 16.dp)) {
                val m = st.remainingSeconds / 60
                val sec = st.remainingSeconds % 60
                Text("%d:%02d".format(m, sec), style = T.num.copy(fontSize = 64.sp, lineHeight = 72.sp, fontWeight = FontWeight.Medium))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconBtn(if (running) Ic.pause else Ic.play, if (running) "Pause" else "Resume", if (running) vm::pauseClock else vm::resumeClock, bordered = true)
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = vm::addMinute)
                            .then(Modifier.background(C.card)),
                        contentAlignment = Alignment.Center,
                    ) { Text("+1", style = T.num.copy(fontSize = 13.sp, color = C.t2)) }
                }
            }
            val total = clock.durationSeconds.toFloat()
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(C.raised)) {
                Box(Modifier.fillMaxWidth(1f - st.remainingSeconds / total).height(4.dp).clip(RoundedCornerShape(2.dp)).background(C.accent))
            }
        }
        is RoundClock.State.ExtraTurns -> Panel(color = C.alarm, border = BorderStroke(1.dp, C.neg), padding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp)) {
            SpacedRow {
                Text("Time is up · extra turns", style = T.small.copy(color = C.alarmText))
                Text("0:00", style = T.num.copy(fontSize = 13.sp, color = Color2.alarmMuted))
            }
            Row(Modifier.padding(top = 8.dp, bottom = 16.dp), verticalAlignment = Alignment.Bottom) {
                Text("Turn ${st.turn}", style = T.body.copy(fontSize = 56.sp, lineHeight = 64.sp, fontWeight = FontWeight.Medium))
                Spacer(Modifier.width(12.dp))
                Text("of ${st.of}", style = T.body.copy(fontSize = 20.sp, color = C.t2), modifier = Modifier.padding(bottom = 10.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 1..st.of) Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(if (i <= st.turn) C.neg else C.alarmTrack))
            }
            Text(
                if (st.turn == 0) "The active player finishes this turn. Then 5 more turns are played, and any game still going is a draw"
                else "After turn ${st.of}, any game still going is a draw",
                style = T.small.copy(color = C.alarmBody),
                modifier = Modifier.padding(top = 16.dp, bottom = 20.dp),
            )
            Button(if (st.turn == st.of) "End of turns" else "Next turn", vm::nextTurn, ButtonKind.Alarm)
        }
        RoundClock.State.Over -> Panel(color = C.alarm, border = BorderStroke(1.dp, C.neg)) {
            Text("Turns are over", style = T.body.copy(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Medium))
            Text("Enter the games as they stand. Unfinished games count as drawn games", style = T.small.copy(color = C.alarmBody), modifier = Modifier.padding(top = 8.dp))
        }
    }
}

private object Color2 {
    val alarmMuted = androidx.compose.ui.graphics.Color(0xFFD49A9A)
}

@Composable
private fun ResultCard(t: Tournament, roundNumber: Int, p: Pairing, vm: EventViewModel, onDone: (() -> Unit)?) {
    val two = p.playerTwoId ?: return
    val existing = p.result
    var w1 by remember(p) { mutableIntStateOf(existing?.playerOneWins ?: 0) }
    var w2 by remember(p) { mutableIntStateOf(existing?.playerTwoWins ?: 0) }
    var d by remember(p) { mutableIntStateOf(existing?.draws ?: 0) }
    var error by remember(p) { mutableStateOf<String?>(null) }
    var confirmId by remember { mutableStateOf(false) }
    val need = t.config.format.gamesToWin
    val n1 = t.player(p.playerOneId).name
    val n2 = t.player(two).name
    val summary = when {
        w1 + w2 + d == 0 -> null
        w1 == need -> "$n1 wins $w1–$w2${if (d > 0) "–$d" else ""}"
        w2 == need -> "$n2 wins $w2–$w1${if (d > 0) "–$d" else ""}"
        w1 > w2 -> "$n1 wins $w1–$w2${if (d > 0) "–$d" else ""}"
        w2 > w1 -> "$n2 wins $w2–$w1${if (d > 0) "–$d" else ""}"
        else -> "drawn $w1–$w2–$d"
    }
    Panel(border = BorderStroke(1.dp, C.accent), padding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)) {
        SpacedRow {
            Text("Table ${p.table}", style = T.small)
            Text(if (onDone != null) "Editing result" else "Needs a result", style = T.small.copy(color = C.t3))
        }
        SpacedRow(Modifier.padding(top = 12.dp)) { Text(n1, style = T.body); Stepper(w1, { if (w1 > 0) w1-- }, { if (w1 < need) w1++ }) }
        SpacedRow(Modifier.padding(top = 8.dp)) { Text(n2, style = T.body); Stepper(w2, { if (w2 > 0) w2-- }, { if (w2 < need) w2++ }) }
        SpacedRow(Modifier.padding(top = 8.dp)) { Text("Drawn games", style = T.body.copy(color = C.t2)); Stepper(d, { if (d > 0) d-- }, { if (d < t.config.format.bestOf) d++ }, muted = d == 0) }
        error?.let { Text(it, style = T.small.copy(color = C.neg), modifier = Modifier.padding(top = 8.dp)) }
        Spacer(Modifier.height(16.dp))
        if (summary != null) {
            Button("Save · $summary", {
                error = vm.report(roundNumber, p.playerOneId, MatchResult(w1, w2, d))
                if (error == null) onDone?.invoke()
            }, height = 44.dp)
        } else {
            Button("Enter the games first", {}, ButtonKind.Disabled, height = 44.dp)
        }
        Text(
            "Intentional draw",
            style = T.small.copy(color = C.t3),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { confirmId = true }
                .padding(top = 12.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
    if (confirmId) {
        AlertDialog(
            onDismissRequest = { confirmId = false },
            title = { Text("Record an intentional draw?") },
            text = { Text("$n1 and $n2 agreed to draw without playing. Each gets 1 point.") },
            confirmButton = {
                TextButton({ confirmId = false; error = vm.report(roundNumber, p.playerOneId, MatchResult.intentionalDraw()); if (error == null) onDone?.invoke() }) { Text("Record draw") }
            },
            dismissButton = { TextButton({ confirmId = false }) { Text("Cancel") } },
            containerColor = C.card, titleContentColor = C.t1, textContentColor = C.t2,
        )
    }
}

@Composable
private fun ReportedRow(t: Tournament, p: Pairing, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(C.pos))
        Text("Table ${p.table}", style = T.small.copy(color = C.t3), modifier = Modifier.width(56.dp))
        Text(t.player(p.playerOneId).name, style = T.body, modifier = Modifier.weight(1f))
        val r = p.result
        val two = p.playerTwoId
        when {
            two == null -> Text("Bye", style = T.small.copy(color = C.t3))
            r != null && r.isIntentionalDraw -> Text("ID", style = T.num)
            r != null -> Text(if (r.draws > 0) "${r.playerOneWins}–${r.playerTwoWins}–${r.draws}" else "${r.playerOneWins}–${r.playerTwoWins}", style = T.num)
        }
        Text(two?.let { t.player(it).name } ?: "", style = T.body.copy(color = C.t2), modifier = Modifier.width(80.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End, maxLines = 1)
    }
}

@Composable
private fun SeatsTab(t: Tournament, nav: @Composable () -> Unit) {
    var pack by remember { mutableIntStateOf(1) }
    ScreenFrame(title = "Seats", bottomBar = nav) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TableDiagram(t.players.sortedBy { it.seat }.map { it.name }, pack)
            Segmented(listOf(1, 2, 3), pack, { "Pack $it · ${if (it == 2) "right" else "left"}" }) { pack = it }
            Text("If packs back up, the lower seat number picks first", style = T.small.copy(color = C.t3), modifier = Modifier.padding(horizontal = 4.dp))
        }
    }
}

@Composable
private fun StandingsTab(s: AppState, t: Tournament, vm: EventViewModel, nav: @Composable () -> Unit) {
    var confirmNew by remember { mutableStateOf(false) }
    val rows = t.standings()
    val reportedRounds = t.rounds.count { it.isComplete }
    ScreenFrame(
        title = "Standings",
        action = { IconBtn(Ic.share, "Share standings", { vm.open(Screen.Share) }) },
        footer = {
            Button("Share standings", { vm.open(Screen.Share) })
            if (t.isFinished) Button("Start a new draft", { confirmNew = true }, ButtonKind.Secondary)
        },
        bottomBar = nav,
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "${s.eventTitle} · " + (if (t.isFinished) "final after ${t.config.rounds} rounds" else "after $reportedRounds of ${t.config.rounds} rounds") + ". Tap a name to see how it ranked or to drop a player",
                style = T.small,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Panel(padding = PaddingValues(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 4.dp)) {
                StandingsHeader()
                for (r in rows) {
                    Divider()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clickable { vm.open(Screen.PlayerDetail(r.player.id)) }
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${r.rank}", style = T.num.copy(fontSize = 14.sp, color = C.t3), modifier = Modifier.width(24.dp))
                        val dropped = t.isDropped(r.player.id)
                        Text(
                            r.player.name + if (dropped) " · dropped" else "",
                            style = T.body.copy(fontSize = 14.sp, color = if (dropped) C.t3 else C.t1),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                        )
                        Num("${r.matchPoints}", 36, C.t1)
                        Num(pct(r.opponentsMatchWinRate), 56)
                        Num(pct(r.gameWinRate), 52)
                        Num(pct(r.opponentsGameWinRate), 56)
                    }
                }
            }
            Text(
                "Ties go to points, then each column left to right. Percentages are win rates with a 33% minimum. Opp match is how strong your opponents were",
                style = T.small.copy(color = C.t3),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
    if (confirmNew) {
        AlertDialog(
            onDismissRequest = { confirmNew = false },
            title = { Text("Start a new draft?") },
            text = { Text("This clears the current event from the phone. Share the standings first if you want to keep them.") },
            confirmButton = { TextButton({ confirmNew = false; vm.newDraft() }) { Text("Start new draft") } },
            dismissButton = { TextButton({ confirmNew = false }) { Text("Cancel") } },
            containerColor = C.card, titleContentColor = C.t1, textContentColor = C.t2,
        )
    }
}

@Composable
private fun StandingsHeader() {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
        Text("#", style = T.meta, modifier = Modifier.width(24.dp))
        Text("Player", style = T.meta, modifier = Modifier.weight(1f))
        Head("Pts", 36); Head("Opp\nmatch", 56); Head("Game", 52); Head("Opp\ngame", 56)
    }
}

@Composable
private fun Head(text: String, width: Int) =
    Text(text, style = T.meta, modifier = Modifier.width(width.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)

@Composable
private fun Num(text: String, width: Int, color: androidx.compose.ui.graphics.Color = C.t2) =
    Text(text, style = T.num.copy(fontSize = 14.sp, color = color), modifier = Modifier.width(width.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
