package com.mtgswiss.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ScreenFrame(
    title: String,
    kicker: String? = null,
    onBack: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(C.page)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        if (kicker != null) Text(kicker, style = T.small.copy(color = C.t3), modifier = Modifier.padding(start = 20.dp, top = 8.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) IconBtn(Ic.back, "Back", onBack) else Spacer(Modifier.width(8.dp))
            Text(title, style = T.title, modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp))
            action?.invoke()
        }
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
        if (footer != null) {
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = footer,
            )
        }
        bottomBar?.invoke()
    }
}

@Composable
fun IconBtn(icon: ImageVector, label: String, onClick: () -> Unit, tint: Color = C.t2, bordered: Boolean = false) {
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .then(if (bordered) Modifier.border(1.dp, C.line, RoundedCornerShape(10.dp)) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = tint, modifier = Modifier.size(18.dp)) }
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(20.dp),
    color: Color = C.card,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
fun <T> Segmented(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(C.deep)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (o in options) {
            val on = o == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (on) C.accent else Color.Transparent)
                    .clickable { onSelect(o) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label(o), style = T.small.copy(color = if (on) C.onAccent else C.t2, fontWeight = if (on) FontWeight.Medium else FontWeight.Normal))
            }
        }
    }
}

@Composable
fun Stepper(value: Int, onMinus: () -> Unit, onPlus: () -> Unit, muted: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconBtn(Ic.minus, "Less", onMinus, bordered = true)
        Text("$value", style = T.num.copy(fontSize = 20.sp, color = if (muted) C.t3 else C.t1), modifier = Modifier.widthIn(min = 24.dp), textAlign = TextAlign.Center)
        IconBtn(Ic.plus, "More", onPlus, bordered = true)
    }
}

enum class ButtonKind { Primary, Secondary, Disabled, Alarm, Light }

@Composable
fun Button(text: String, onClick: () -> Unit, kind: ButtonKind = ButtonKind.Primary, height: Dp = 52.dp, icon: ImageVector? = null) {
    val (bg, fg) = when (kind) {
        ButtonKind.Primary -> C.accent to C.onAccent
        ButtonKind.Secondary -> Color.Transparent to C.t1
        ButtonKind.Disabled -> C.raised to C.t3
        ButtonKind.Alarm -> C.neg to Color(0xFF1A0B0B)
        ButtonKind.Light -> C.t1 to C.page
    }
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(bg)
            .then(if (kind == ButtonKind.Secondary) Modifier.border(1.dp, C.line, shape) else Modifier)
            .clickable(enabled = kind != ButtonKind.Disabled, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = T.button.copy(color = fg, fontWeight = if (kind == ButtonKind.Primary || kind == ButtonKind.Alarm) FontWeight.SemiBold else FontWeight.Medium))
    }
}

@Composable
fun SpacedRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, content = content)
}

@Composable
fun Divider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(C.line),
    )
}

enum class Tab(val label: String, val icon: ImageVector) {
    Round("Round", Ic.timer), Standings("Standings", Ic.trophy), Seats("Seats", Ic.table)
}

@Composable
fun BottomNav(selected: Tab, onSelect: (Tab) -> Unit) {
    Column {
        Divider()
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            for (t in Tab.entries) {
                val on = t == selected
                Column(
                    Modifier
                        .width(96.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelect(t) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(t.icon, null, tint = if (on) C.accent else C.t3, modifier = Modifier.size(18.dp))
                    Text(t.label, style = T.meta.copy(color = if (on) C.t1 else C.t3))
                }
            }
        }
    }
}

fun pct(f: com.mtgswiss.engine.Fraction) = "${f.toPercent()}%"
