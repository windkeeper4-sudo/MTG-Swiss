package com.mtgswiss.app.ui

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mtgswiss.app.AppState
import com.mtgswiss.app.EventViewModel
import com.mtgswiss.app.ShareImage

@Composable
fun ShareScreen(s: AppState, vm: EventViewModel) {
    val t = s.tournament ?: return
    val context = LocalContext.current
    var detailed by remember { mutableStateOf(false) }
    val bmp = remember(t, detailed) { ShareImage.render(t, s.eventTitle, detailed) }
    ScreenFrame(
        title = "Share standings",
        onBack = vm::back,
        footer = {
            Button("Share image", { ShareImage.share(context, bmp) })
            Button("Save to photos", {
                val ok = ShareImage.saveToPhotos(context, bmp, s.eventTitle.replace(" · ", " ").replace(" ", "-"))
                Toast.makeText(context, if (ok) "Saved to Pictures/Swiss Draft" else "Couldn't save on this phone. Use Share instead", Toast.LENGTH_SHORT).show()
            }, ButtonKind.Secondary, icon = Ic.download)
        },
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Image(
                bmp.asImageBitmap(), "Standings image",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)),
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { detailed = !detailed }
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Show tiebreak columns", style = T.body)
                    Text("Swaps record for the three tiebreak rates", style = T.small.copy(color = C.t3))
                }
                Toggle(detailed)
            }
        }
    }
}

@Composable
private fun Toggle(on: Boolean) {
    Box(
        Modifier
            .width(44.dp)
            .height(24.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (on) C.accent else C.raised),
    ) {
        Box(
            Modifier
                .offset(x = if (on) 23.dp else 3.dp, y = 3.dp)
                .size(18.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (on) C.onAccent else C.t3),
        )
    }
}
