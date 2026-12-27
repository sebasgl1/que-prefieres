package io.github.sebasgl1.queprefieres

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import java.io.File
import kotlin.math.abs

private const val W = 1080
private const val CREAM = 0xFFFFF3DC.toInt()
private const val WHITE = 0xFFFFFFFF.toInt()
private const val SOFT = 0xFF5A5178.toInt()
private val INK = DeepInk.toArgb()

/** Dibuja las imágenes para compartir, siempre con los colores de día. */
private class Pen(ctx: Context) {
    val display: Typeface = ctx.resources.getFont(R.font.lilita_one)
    fun text(size: Float, color: Int = INK, title: Boolean = true) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size; this.color = color; typeface = if (title) display else Typeface.DEFAULT
    }
    fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    fun block(t: String, p: TextPaint, width: Int, lines: Int, center: Boolean = false): StaticLayout =
        StaticLayout.Builder.obtain(t, 0, t.length, p, width).setAlignment(if (center) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(lines).setEllipsize(TextUtils.TruncateAt.END).build()
}

private fun Canvas.place(l: StaticLayout, x: Float, y: Float) { save(); translate(x, y); l.draw(this); restore() }

/** Duda, la "o" del medio, igual que en la app. */
private fun Canvas.duda(cx: Float, cy: Float, d: Float, pen: Pen) {
    drawCircle(cx, cy, d / 2, pen.fill(INK))
    listOf(-1f, 1f).forEach { s ->
        drawCircle(cx + s * d * 0.19f, cy, d * 0.16f, pen.fill(WHITE))
        drawCircle(cx + s * d * 0.19f, cy + s * d * 0.08f, d * 0.074f, pen.fill(INK))
    }
}

/** La pregunta actual del modo rápido, y el resultado si ya se votó. */
fun questionImage(ctx: Context, game: Game): Bitmap {
    val h = 1350
    val pen = Pen(ctx)
    val bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    c.drawColor(CREAM)
    c.drawText("¿Qué prefieres?", 70f, 150f, pen.text(92f))
    val total = game.countA() + game.countB()
    val pct = game.revealed && total > 0
    fun half(top: Float, text: String, color: Int, votes: Int) {
        val r = RectF(50f, top, W - 50f, top + 530f)
        c.drawRoundRect(r, 60f, 60f, pen.fill(color))
        val l = pen.block(text, pen.text(if (text.length > 60) 62f else 78f), W - 240, 4, center = true)
        val extra = if (pct) 130f else 0f
        val y = r.centerY() - (l.height + extra) / 2
        c.place(l, 120f, y)
        if (pct) c.drawText("${Math.round(votes * 100f / total)} %", W / 2f, y + l.height + 110f, pen.text(110f).apply { textAlign = Paint.Align.CENTER })
    }
    half(200f, game.optionA(), ColorA.toArgb(), game.countA())
    half(740f, game.optionB(), ColorB.toArgb(), game.countB())
    c.duda(W / 2f, 735f, 130f, pen)
    if (pct) c.drawText("$total ${if (total == 1) "voto" else "votos"}", 70f, 1325f, pen.text(38f, SOFT, false))
    return bmp
}

/** La ficha de una persona. */
fun cardImage(ctx: Context, m: Member): Bitmap {
    val h = 1500
    val pen = Pen(ctx)
    val t = m.tally
    val bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    c.drawColor(CREAM)
    c.drawCircle(130f, 150f, 70f, pen.fill(PlayerColors[m.color.mod(PlayerColors.size)].toArgb()))
    c.drawText(m.name.take(1).uppercase(), 130f, 178f, pen.text(80f, WHITE).apply { textAlign = Paint.Align.CENTER })
    c.drawText(m.name, 230f, 180f, pen.text(88f))
    val title = pen.block(Types.title(t.type), pen.text(76f), W - 120, 2)
    c.place(title, 60f, 250f)
    var y = 270f + title.height
    val text = pen.block(Types.text(t.type), pen.text(42f, SOFT, false), W - 120, 3)
    c.place(text, 60f, y)
    y += text.height + 40f
    fun tile(x: Float, w: Float, color: Int, small: String, big: String) {
        c.drawRoundRect(RectF(x, y, x + w, y + 220f), 44f, 44f, pen.fill(color))
        c.drawText(small, x + 40f, y + 70f, pen.text(36f, INK, false))
        c.drawText(big, x + 40f, y + 170f, pen.text(if (big.length > 9) 70f else 88f))
    }
    tile(60f, 400f, ColorA.toArgb(), "Tipo", t.type)
    tile(490f, 530f, ColorB.toArgb(), "Responde como", t.sign.title)
    y += 260f
    c.drawRoundRect(RectF(60f, y, W - 60f, y + 450f), 44f, 44f, pen.fill(WHITE))
    Trait.entries.forEachIndexed { i, r ->
        val cy = y + 75f + i * 76f
        val v = t.level(r).toFloat()
        c.drawText(r.lo, 95f, cy + 12f, pen.text(34f, if (v < 0) INK else SOFT, v < 0))
        c.drawText(r.hi, W - 95f, cy + 12f, pen.text(34f, if (v > 0) INK else SOFT, v > 0).apply { textAlign = Paint.Align.RIGHT })
        val a = 360f; val b = W - 300f; val mid = (a + b) / 2; val px = mid + v * (b - a) / 2
        fun line(x1: Float, x2: Float, color: Int) = c.drawLine(x1, cy, x2, cy, pen.fill(color).apply { strokeWidth = 22f; strokeCap = Paint.Cap.ROUND })
        line(a, b, 0xFFF3DFB5.toInt())
        if (abs(v) > 0.02f) line(mid, px, if (v > 0) ColorA.toArgb() else ColorB.toArgb())
        c.drawCircle(px, cy, 24f, pen.fill(INK))
    }
    y += 530f
    c.duda(100f, y, 70f, pen)
    c.drawText("¿Qué prefieres?", 155f, y + 15f, pen.text(46f))
    // El alto depende de cuántas líneas ocupen el título y el texto
    return Bitmap.createBitmap(bmp, 0, 0, W, minOf(h, (y + 85f).toInt()))
}

private fun send(ctx: Context, bmp: Bitmap, name: String, text: String?) {
    val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
    val file = File(dir, name)
    file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    bmp.recycle()
    val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        if (text != null) putExtra(Intent.EXTRA_TEXT, text)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    ctx.startActivity(Intent.createChooser(send, "Compartir").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

fun shareQuestion(ctx: Context, game: Game) {
    if (game.current == null) return
    send(ctx, questionImage(ctx, game), "pregunta.png", "¿Qué prefieres? ${game.optionA()} o ${game.optionB()}")
}

fun shareCard(ctx: Context, m: Member) = send(ctx, cardImage(ctx, m), "ficha.png", null)
