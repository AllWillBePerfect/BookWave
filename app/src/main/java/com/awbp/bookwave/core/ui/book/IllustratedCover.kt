package com.awbp.bookwave.core.ui.book

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.awbp.bookwave.core.model.FileType
import kotlin.math.cos
import kotlin.math.sin

internal data class CoverPalette(val paper: Color, val ink: Color, val line: Color)

internal val CoverMotif.palette: CoverPalette
    get() = when (this) {
        CoverMotif.NIGHT -> CoverPalette(Color(0xFF25254C), Color(0xFFE0D6FF), Color(0xFF8784BE))
        CoverMotif.CARDS -> CoverPalette(Color(0xFF502837), Color(0xFFFFD1D1), Color(0xFFC17F94))
        CoverMotif.BLOSSOM -> CoverPalette(Color(0xFF203F35), Color(0xFFF0EEC7), Color(0xFFA6BD89))
        CoverMotif.HEART -> CoverPalette(Color(0xFF543327), Color(0xFFFFD9A9), Color(0xFFCE976A))
        CoverMotif.SEA -> CoverPalette(Color(0xFF103C4B), Color(0xFFC8F5EC), Color(0xFF73B7BD))
        CoverMotif.SPACE -> CoverPalette(Color(0xFF382451), Color(0xFFF6D6FF), Color(0xFFA489C8))
        CoverMotif.DESERT -> CoverPalette(Color(0xFF63391F), Color(0xFFFFE0AB), Color(0xFFD59051))
        CoverMotif.MOUNTAINS -> CoverPalette(Color(0xFF233850), Color(0xFFD4EEFF), Color(0xFF829FBE))
        CoverMotif.COMPASS -> CoverPalette(Color(0xFF364334), Color(0xFFF9E9B9), Color(0xFFBCAA76))
        CoverMotif.SUN -> CoverPalette(Color(0xFF622E32), Color(0xFFFFDEB8), Color(0xFFD68966))
    }

@Composable
internal fun IllustratedCover(
    title: String,
    author: String?,
    fileType: FileType,
    modifier: Modifier,
) {
    val motif = CoverMotif.forTitle(title)
    val colors = motif.palette
    Spacer(modifier.drawWithCache {
        val ink = colors.ink.toArgb()
        val byline = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            typeface = Typeface.DEFAULT_BOLD
            textSize = 12f
            letterSpacing = 0.09f
            textAlign = Paint.Align.CENTER
        }
        val name = author?.trim()?.takeIf { it.isNotEmpty() } ?: fileType.name
        val label = TextUtils.ellipsize(name.uppercase(), byline, 156f, TextUtils.TruncateAt.END).toString()
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            typeface = Typeface.SERIF
            textSize = when {
                title.length <= 16 -> 26f
                title.length <= 26 -> 22f
                else -> 18f
            }
        }
        val text = StaticLayout.Builder.obtain(title, 0, title.length, titlePaint, 164)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .setLineSpacing(0f, 0.93f)
            .setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED)
            .setEllipsize(TextUtils.TruncateAt.END)
            .setMaxLines(if (title.length <= 16) 2 else 3)
            .build()
        val art = JacketArt(colors)
        onDrawBehind {
            drawIntoCanvas {
                val canvas = it.nativeCanvas
                val token = canvas.save()
                canvas.scale(size.width / 200f, size.height / 300f)
                canvas.save()
                art.draw(canvas, motif)
                canvas.restore()
                canvas.drawText(label, 103f, 43f, byline)
                canvas.translate(21f, 85f - text.height / 2f)
                text.draw(canvas)
                canvas.restoreToCount(token)
            }
        }
    })
}

// All motifs share the same 200 × 300 jacket and a separate area below the title.
private class JacketArt(colors: CoverPalette) {
    private val paper = colors.paper.toArgb()
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.ink.toArgb(); strokeWidth = 2f }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.line.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = 2f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fill = Paint(ink).apply { color = paper }
    private val accent = Paint(ink).apply { color = colors.line.toArgb() }
    private val spine = Paint(ink).apply { color = 0x33000000 }
    private val path = Path()

    fun draw(c: Canvas, motif: CoverMotif) = with(c) {
        drawRect(0f, 0f, 200f, 300f, fill)
        drawRect(0f, 0f, 8f, 300f, spine)
        line.strokeWidth = 1f
        drawRoundRect(14f, 12f, 188f, 288f, 2f, 2f, line)
        line.strokeWidth = 2f
        when (motif) {
            CoverMotif.NIGHT -> {
                drawCircle(128f, 159f, 37f, ink)
                star(48f, 157f, 7f)
                star(79f, 134f, 4f)
                star(165f, 129f, 5f)
                path.rewind()
                path.moveTo(24f, 228f)
                path.quadTo(102f, 148f, 180f, 228f)
                drawPath(path, fill)
                drawPath(path, line)
                for (i in -3..3) drawLine(102f + i * 19, 189f + i * i * 2.4f, 102f + i * 19, 229f, line)
                drawLine(20f, 234f, 182f, 234f, line)
                drawLine(20f, 250f, 182f, 250f, line)
                wave(268f, 8f)
            }
            CoverMotif.CARDS -> {
                for (angle in listOf(14f, -13f)) {
                    save()
                    rotate(angle, 102f, 202f)
                    drawRoundRect(61f, 145f, 143f, 259f, 7f, 7f, fill)
                    drawRoundRect(61f, 145f, 143f, 259f, 7f, 7f, line)
                    restore()
                }
                save()
                rotate(180f, 102f, 200f)
                heart(102f, 200f)
                restore()
                path.rewind()
                path.moveTo(102f, 202f)
                path.lineTo(95f, 231f)
                path.lineTo(109f, 231f)
                path.close()
                drawPath(path, ink)
                diamond(34f, 159f)
                diamond(171f, 260f)
            }
            CoverMotif.BLOSSOM -> {
                branch(53f, 273f, 97f, 232f, 109f, 145f)
                branch(75f, 248f, 69f, 193f, 41f, 176f)
                branch(84f, 240f, 105f, 194f, 159f, 190f)
                branch(99f, 191f, 137f, 180f, 139f, 156f)
                branch(91f, 213f, 73f, 198f, 70f, 159f)
                for ((x, y) in flowers) {
                    for (i in 0..4) {
                        val a = i * Math.PI * 0.4
                        drawCircle(x + 6f * cos(a).toFloat(), y + 6f * sin(a).toFloat(), 5.5f, ink)
                    }
                    drawCircle(x, y, 2f, accent)
                }
            }
            CoverMotif.HEART -> {
                drawCircle(102f, 204f, 63f, line)
                drawCircle(102f, 204f, 56f, line)
                drawLine(102f, 190f, 102f, 246f, line)
                for (d in listOf(-1f, 1f)) {
                    val y = if (d < 0) 233f else 218f
                    branch(102f, y, 110f + 6f * d, y - 22f, 102f + d * 26, y - 20f)
                    branch(102f, y, 102f + 18f * d, y, 102f + d * 26, y - 20f)
                }
                save()
                scale(0.78f, 0.78f, 102f, 175f)
                heart(102f, 175f)
                restore()
            }
            CoverMotif.SPACE -> {
                star(41f, 157f, 6f)
                star(164f, 238f, 6f)
                star(55f, 252f, 4f)
                rotate(-27f, 102f, 202f)
                drawCircle(102f, 202f, 42f, ink)
                drawOval(19f, 188f, 185f, 216f, line)
                drawCircle(164f, 170f, 8f, accent)
            }
            CoverMotif.COMPASS -> {
                drawCircle(102f, 202f, 57f, line)
                drawCircle(102f, 202f, 49f, line)
                repeat(8) {
                    drawLine(102f, 142f, 102f, 159f, line)
                    rotate(45f, 102f, 202f)
                }
                rotate(25f, 102f, 202f)
                repeat(2) {
                    path.rewind()
                    path.moveTo(102f, 143f)
                    path.lineTo(116f, 202f)
                    path.lineTo(88f, 202f)
                    path.close()
                    drawPath(path, if (it == 0) ink else accent)
                    rotate(180f, 102f, 202f)
                }
                drawCircle(102f, 202f, 5f, fill)
            }
            CoverMotif.MOUNTAINS -> {
                drawCircle(132f, 165f, 25f, ink)
                path.rewind()
                path.moveTo(23f, 240f)
                path.lineTo(83f, 148f)
                path.lineTo(145f, 240f)
                path.close()
                drawPath(path, line)
                drawLine(115f, 196f, 127f, 179f, line)
                drawLine(127f, 179f, 179f, 240f, line)
                drawLine(179f, 240f, 145f, 240f, line)
                wave(257f, 5f)
            }
            CoverMotif.SEA, CoverMotif.DESERT, CoverMotif.SUN -> {
                val desert = motif == CoverMotif.DESERT
                drawCircle(if (desert) 133f else 102f, 169f, 32f, ink)
                if (motif == CoverMotif.SUN) {
                    repeat(12) {
                        drawLine(102f, 125f, 102f, 132f, line)
                        rotate(30f, 102f, 169f)
                    }
                }
                repeat(5) { i ->
                    wave(210f + i * 13f, when (motif) {
                        CoverMotif.DESERT -> 21f - i * 9f
                        CoverMotif.SEA -> if (i % 2 == 0) 15f else -15f
                        else -> 0f
                    })
                }
            }
        }
    }

    private fun Canvas.wave(y: Float, bend: Float) {
        path.rewind()
        path.moveTo(24f, y)
        path.cubicTo(95f, y - bend * 2, 114f, y + bend, 179f, y)
        drawPath(path, line)
    }

    private fun Canvas.branch(x: Float, y: Float, cx: Float, cy: Float, endX: Float, endY: Float) {
        path.rewind()
        path.moveTo(x, y)
        path.quadTo(cx, cy, endX, endY)
        drawPath(path, line)
    }

    private fun Canvas.diamond(x: Float, y: Float) {
        path.rewind()
        path.moveTo(x, y - 11)
        path.lineTo(x + 8, y)
        path.lineTo(x, y + 11)
        path.lineTo(x - 8, y)
        path.close()
        drawPath(path, accent)
    }

    private fun Canvas.star(x: Float, y: Float, r: Float) {
        drawLine(x - r, y, x + r, y, ink)
        drawLine(x, y - r, x, y + r, ink)
    }

    private fun Canvas.heart(x: Float, y: Float) {
        path.rewind()
        path.moveTo(x, y + 21)
        path.cubicTo(x - 53, y - 10, x - 13, y - 35, x, y - 15)
        path.cubicTo(x + 13, y - 35, x + 53, y - 10, x, y + 21)
        drawPath(path, ink)
    }

    private val flowers = listOf(41f to 176f, 70f to 159f, 109f to 145f, 139f to 156f,
        159f to 190f, 130f to 200f, 106f to 213f, 62f to 211f)
}
