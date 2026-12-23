package com.mtgswiss.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Colors from the approved v3 mockups. */
object C {
    val deep = Color(0xFF0E1015)
    val page = Color(0xFF12141A)
    val card = Color(0xFF1C1F27)
    val raised = Color(0xFF2A2E38)
    val t1 = Color(0xFFEEF0F4)
    val t2 = Color(0xFF9AA1AD)
    val t3 = Color(0xFF7D8490)
    val line = Color(0x14EEF0F4)
    val accent = Color(0xFFF2B84B)
    val onAccent = Color(0xFF1A1408)
    val chip = Color(0xFF3D3216)
    val onChip = Color(0xFFF2D28F)
    val pos = Color(0xFF6FD69A)
    val neg = Color(0xFFE86A6A)
    val felt = Color(0xFF1F4A35)
    val feltEdge = Color(0xFF2B6448)
    val feltText = Color(0xFFBFE6CF)
    val alarm = Color(0xFF3A1F1F)
    val alarmText = Color(0xFFFFB3B3)
    val alarmBody = Color(0xFFF0CACA)
    val alarmTrack = Color(0xFF5A3434)
    val paper = Color(0xFFF7F4EE)
    val ink = Color(0xFF1F1B16)
    val inkMuted = Color(0xFF7B7266)

    /** Seat colors, one per seat, repeating past eight. */
    val seats = listOf(
        Color(0xFFF2B84B), Color(0xFF8FB8F2), Color(0xFFC79BF2), Color(0xFF7FD6B8),
        Color(0xFFF29B8F), Color(0xFFF2E08F), Color(0xFF9FE08A), Color(0xFFE08AC0),
    )

    fun seat(seat: Int) = seats[(seat - 1) % seats.size]
}

object T {
    private val sans = FontFamily.SansSerif
    val mono = FontFamily.Monospace
    val title = TextStyle(fontFamily = sans, fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold, color = C.t1)
    val body = TextStyle(fontFamily = sans, fontSize = 15.sp, lineHeight = 20.sp, color = C.t1)
    val small = TextStyle(fontFamily = sans, fontSize = 13.sp, lineHeight = 20.sp, color = C.t2)
    val meta = TextStyle(fontFamily = sans, fontSize = 12.sp, lineHeight = 16.sp, color = C.t3)
    val num = TextStyle(fontFamily = mono, fontSize = 15.sp, lineHeight = 20.sp, color = C.t1)
    val button = TextStyle(fontFamily = sans, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
}
