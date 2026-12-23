package com.mtgswiss.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mtgswiss.app.AppState
import com.mtgswiss.app.EventViewModel
import com.mtgswiss.engine.EventConfig
import com.mtgswiss.engine.MatchFormat
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(s: AppState, vm: EventViewModel) {
    var draft by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<String?>(null) }
    val count = s.selectedNames.size
    ScreenFrame(
        title = "Event setup",
        kicker = "New draft · step 1 of 2",
        footer = {
            Button(
                if (s.playerCountOk) "Assign seats" else "Pick ${EventConfig.MIN_PLAYERS} to ${EventConfig.MAX_PLAYERS} players",
                vm::goToSeating,
                if (s.playerCountOk) ButtonKind.Primary else ButtonKind.Disabled,
            )
        },
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Panel {
                Text("Rounds", style = T.small, modifier = Modifier.padding(bottom = 12.dp))
                Segmented((EventConfig.MIN_ROUNDS..EventConfig.MAX_ROUNDS).toList(), s.rounds, { "$it" }, vm::setRounds)
                Text("Match format", style = T.small, modifier = Modifier.padding(top = 20.dp, bottom = 12.dp))
                Segmented(MatchFormat.entries, s.format, { "Best of ${it.bestOf}" }, vm::setFormat)
                SpacedRow(Modifier.padding(top = 20.dp)) {
                    Text("Round clock", style = T.body)
                    Text("50:00", style = T.num.copy(color = C.t2))
                }
            }
            Panel {
                SpacedRow(Modifier.padding(bottom = 12.dp)) {
                    Text("Who's playing", style = T.body)
                    Text("$count/${EventConfig.MAX_PLAYERS}", style = T.num.copy(fontSize = T.small.fontSize, color = if (s.playerCountOk) C.t3 else C.accent))
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(C.deep)
                        .border(1.dp, C.line, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (draft.isEmpty()) Text("Add a player", style = T.body.copy(color = C.t3))
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        singleLine = true,
                        textStyle = T.body,
                        cursorBrush = SolidColor(C.accent),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { vm.addName(draft); draft = "" }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (s.selectedNames.isNotEmpty()) {
                    Text("Playing", style = T.small.copy(color = C.t3), modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (name in s.selectedNames) PlayerChip(name, selected = true, onClick = { vm.removeFromEvent(name) })
                    }
                }
                val bench = s.knownNames.filter { it !in s.selectedNames }
                if (bench.isNotEmpty()) {
                    Text("Regulars", style = T.small.copy(color = C.t3), modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (name in bench) PlayerChip(name, selected = false, onClick = { vm.toggleName(name) }, onLongClick = { deleting = name })
                    }
                }
                Text(
                    when {
                        s.knownNames.isEmpty() -> "Type a name and press done. Names you add are kept for next time"
                        else -> "Tap a name to move it in or out. Press and hold a regular to delete it"
                    },
                    style = T.small.copy(color = C.t3),
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
    }
    deleting?.let { name ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete $name?") },
            text = { Text("$name will be removed from your regulars. You can add them again any time.") },
            confirmButton = { TextButton({ vm.deleteRegular(name); deleting = null }) { Text("Delete") } },
            dismissButton = { TextButton({ deleting = null }) { Text("Cancel") } },
            containerColor = C.card, titleContentColor = C.t1, textContentColor = C.t2,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlayerChip(name: String, selected: Boolean, onClick: () -> Unit, onLongClick: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        Modifier
            .height(32.dp)
            .clip(shape)
            .background(if (selected) C.chip else Color.Transparent)
            .then(if (selected) Modifier else Modifier.border(1.dp, C.line, shape))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(name, style = T.small.copy(fontSize = T.body.fontSize, color = if (selected) C.onChip else C.t2))
        Icon(if (selected) Ic.close else Ic.plus, if (selected) "Remove $name" else "Add $name", tint = if (selected) C.onChip else C.t3, modifier = Modifier.size(14.dp))
    }
}

@Composable
fun SeatingScreen(s: AppState, vm: EventViewModel) {
    var pack by remember { mutableIntStateOf(1) }
    var picked by remember { mutableStateOf<Int?>(null) }
    val n = s.seating.size
    ScreenFrame(
        title = "Seat the table",
        kicker = "New draft · step 2 of 2",
        onBack = vm::back,
        action = { IconBtn(Ic.shuffle, "Shuffle seats", { vm.shuffleSeats(); picked = null }) },
        footer = { Button("Start the draft", vm::startEvent) },
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                if (picked == null) "Tap two seats to swap them. Round 1 pairs each seat with the one across"
                else "Now tap the seat to swap with ${s.seating[picked!!]}",
                style = T.small.copy(color = if (picked == null) C.t2 else C.accent),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            TableDiagram(s.seating, pack, highlighted = picked) { seat ->
                val p = picked
                picked = when {
                    p == null -> seat
                    p == seat -> null
                    else -> { vm.swapSeats(p, seat); null }
                }
            }
            Segmented(listOf(1, 2, 3), pack, { "Pack $it · ${if (it == 2) "right" else "left"}" }) { pack = it }
            Panel(padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 16.dp)) {
                Text("Round 1 pairings", style = T.small, modifier = Modifier.padding(bottom = 4.dp))
                val bye = if (n % 2 == 1) n else null
                val seated = if (bye != null) n - 1 else n
                val half = seated / 2
                for (i in 0 until half) {
                    SpacedRow(Modifier.height(28.dp)) {
                        Row { Text("${i + 1}", style = T.num.copy(fontSize = T.small.fontSize, color = C.t3)); Spacer(Modifier.width(8.dp)); Text(s.seating[i], style = T.small.copy(color = C.t1)) }
                        Row { Text(s.seating[i + half], style = T.small.copy(color = C.t1)); Spacer(Modifier.width(8.dp)); Text("${i + half + 1}", style = T.num.copy(fontSize = T.small.fontSize, color = C.t3)) }
                    }
                }
                if (bye != null) SpacedRow(Modifier.height(28.dp)) {
                    Row { Text("$bye", style = T.num.copy(fontSize = T.small.fontSize, color = C.t3)); Spacer(Modifier.width(8.dp)); Text(s.seating[bye - 1], style = T.small.copy(color = C.t1)) }
                    Text("Bye", style = T.small.copy(color = C.t3))
                }
            }
        }
    }
}

/**
 * The draft table: seats around a felt table, seat 1 at the top left, numbered
 * clockwise so that seat i faces seat i + n/2.
 */
@Composable
fun TableDiagram(names: List<String>, pack: Int, highlighted: Int? = null, onSeat: ((Int) -> Unit)? = null) {
    val n = names.size
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(380.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(C.card),
    ) {
        val w = maxWidth
        val h = maxHeight
        val feltW = w * 0.46f
        val feltH = h * 0.58f
        Box(
            Modifier
                .offset((w - feltW) / 2, (h - feltH) / 2)
                .size(feltW, feltH)
                .clip(RoundedCornerShape(32.dp))
                .background(C.felt)
                .border(2.dp, C.feltEdge, RoundedCornerShape(32.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(if (pack == 2) Ic.passRight else Ic.passLeft, null, tint = C.feltText, modifier = Modifier.size(32.dp))
                Spacer(Modifier.height(8.dp))
                Text("Pack $pack", style = T.body.copy(fontWeight = FontWeight.Medium, color = Color(0xFFEEF6F1)))
                Text(if (pack == 2) "Pass right" else "Pass left", style = T.small.copy(color = C.feltText))
            }
        }
        val seatSize = if (n > 10) 32.dp else 40.dp
        val labelW = 72.dp
        val rx = w / 2 - labelW / 2 - 4.dp
        val ry = h / 2 - seatSize / 2 - 22.dp
        for (i in 0 until n) {
            val angle = Math.toRadians(-90.0 + (i - 0.5) * 360.0 / n)
            val cx = w / 2 + rx * cos(angle).toFloat()
            val cy = h / 2 + ry * sin(angle).toFloat()
            val selected = highlighted == i
            Column(
                Modifier
                    .offset(cx - labelW / 2, cy - seatSize / 2)
                    .width(labelW)
                    .then(if (onSeat != null) Modifier.clickable { onSeat(i) } else Modifier),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(seatSize)
                        .clip(CircleShape)
                        .background(C.seat(i + 1))
                        .then(if (selected) Modifier.border(3.dp, C.t1, CircleShape) else Modifier),
                    contentAlignment = Alignment.Center,
                ) { Text("${i + 1}", style = T.num.copy(fontSize = T.small.fontSize, color = C.page), textAlign = TextAlign.Center) }
                Text(names[i], style = T.small.copy(color = C.t1), maxLines = 1, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}
