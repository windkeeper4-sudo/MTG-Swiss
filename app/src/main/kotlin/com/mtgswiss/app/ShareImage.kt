package com.mtgswiss.app

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.mtgswiss.engine.Tournament
import java.io.File

/** Draws the standings as a cream score sheet, the look approved in the mockups. */
object ShareImage {
    private const val W = 1080
    private const val PAD = 64f
    private val paper = 0xFFF7F4EE.toInt()
    private val ink = 0xFF1F1B16.toInt()
    private val inkSecondary = 0xFF5E554A.toInt()
    private val inkMuted = 0xFF7B7266.toInt()
    private val rule = 0xFFE6DFD2.toInt()

    fun headline(t: Tournament): String {
        val rows = t.standings()
        val top = rows.firstOrNull() ?: return "Standings"
        return if (t.isFinished) {
            if (rows.count { it.rank == 1 } > 1) "Tied for first"
            else "${top.player.name} wins, ${top.record.wins}–${top.record.losses}" + if (top.record.draws > 0) "–${top.record.draws}" else ""
        } else "Standings after round ${t.rounds.count { it.isComplete }}"
    }

    fun render(t: Tournament, title: String, detailed: Boolean): Bitmap {
        val rows = t.standings()
        val rowH = 88f
        val h = (PAD * 2 + 40 + 80 + 40 + 56 + rows.size * rowH + 100).toInt()
        val bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(paper)

        val sans = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL) }
        val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
        val mono = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.MONOSPACE }

        var y = PAD + 32
        sans.textSize = 32f; sans.color = inkMuted
        c.drawText("$title · ${t.config.rounds} rounds · best of ${t.config.format.bestOf}", PAD, y, sans)
        y += 88
        bold.textSize = 64f; bold.color = ink
        c.drawText(headline(t), PAD, y, bold)
        y += 80

        // Columns: right edges.
        val right = W - PAD
        val cols: List<Pair<String, Float>> = if (detailed) {
            listOf("Pts" to right - 560, "Opp match" to right - 380, "Game" to right - 200, "Opp game" to right)
        } else {
            listOf("Pts" to right - 360, "Record" to right - 160, "Games" to right)
        }
        sans.textSize = 28f; sans.color = inkMuted
        c.drawText("#", PAD, y, sans)
        c.drawText("Player", PAD + 64, y, sans)
        sans.textAlign = Paint.Align.RIGHT
        for ((label, x) in cols) c.drawText(label, x, y, sans)
        sans.textAlign = Paint.Align.LEFT
        y += 28

        val line = Paint().apply { color = rule; strokeWidth = 2f }
        for (r in rows) {
            c.drawLine(PAD, y, right, y, line)
            val base = y + rowH / 2 + 12
            mono.textSize = 34f; mono.color = inkMuted; mono.textAlign = Paint.Align.LEFT
            c.drawText("${r.rank}", PAD, base, mono)
            sans.textSize = 36f; sans.color = ink
            c.drawText(r.player.name, PAD + 64, base, sans)
            mono.textAlign = Paint.Align.RIGHT
            val values = if (detailed) {
                listOf("${r.matchPoints}", "${r.opponentsMatchWinRate.toPercent()}%", "${r.gameWinRate.toPercent()}%", "${r.opponentsGameWinRate.toPercent()}%")
            } else {
                listOf("${r.matchPoints}", "${r.record.wins}–${r.record.losses}–${r.record.draws}", "${r.gameWinRate.toPercent()}%")
            }
            values.forEachIndexed { i, v ->
                mono.color = if (i == 0) ink else inkSecondary
                c.drawText(v, cols[i].second, base, mono)
            }
            y += rowH
        }
        y += 56
        sans.textSize = 26f; sans.color = inkMuted
        c.drawText("Ties broken by opponents' match rate, game rate, then opponents' game rate. 33% minimum.", PAD, y, sans)
        return bmp
    }

    fun share(context: Context, bmp: Bitmap) {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "standings.png")
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share standings"))
    }

    /** Saves to the photo gallery. Returns false on Android 9 and older, where this needs a storage permission. */
    fun saveToPhotos(context: Context, bmp: Bitmap, name: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$name.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Swiss Draft")
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        context.contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: return false
        return true
    }
}
