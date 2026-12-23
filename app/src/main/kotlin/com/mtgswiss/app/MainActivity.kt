package com.mtgswiss.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mtgswiss.app.ui.EventScreen
import com.mtgswiss.app.ui.PlayerScreen
import com.mtgswiss.app.ui.SeatingScreen
import com.mtgswiss.app.ui.SetupScreen
import com.mtgswiss.app.ui.ShareScreen

class MainActivity : ComponentActivity() {
    private val vm: EventViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { App(vm) }
    }
}

@Composable
internal fun App(vm: EventViewModel) {
    val s by vm.state.collectAsStateWithLifecycle()
    val canGoBack = s.screen is Screen.Seating || s.screen is Screen.PlayerDetail || s.screen is Screen.Share
    BackHandler(enabled = canGoBack) { vm.back() }
    when (val screen = s.screen) {
        Screen.Setup -> SetupScreen(s, vm)
        Screen.Seating -> SeatingScreen(s, vm)
        Screen.Event -> EventScreen(s, vm)
        is Screen.PlayerDetail -> PlayerScreen(s, screen.playerId, vm)
        Screen.Share -> ShareScreen(s, vm)
    }
}
