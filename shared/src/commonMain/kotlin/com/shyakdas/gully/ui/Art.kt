package com.shyakdas.gully.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import com.shyakdas.gully.core.Kid

private val parsed = mutableMapOf<String, Path>()

/** Turns SVG path text into a Path once, then reuses it. Drawing happens on one thread. */
private fun path(svg: String): Path = parsed.getOrPut(svg) { PathParser().parsePathString(svg).toPath() }

fun DrawScope.fill(svg: String, color: Color) = drawPath(path(svg), color)

fun DrawScope.line(svg: String, color: Color, width: Float) =
    drawPath(path(svg), color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

/** Draws [block] in a square of [units] by [units], placed at [x], [y] and [size] wide. */
fun DrawScope.at(x: Float, y: Float, size: Float, units: Float, block: DrawScope.() -> Unit) = withTransform({
    translate(x, y)
    scale(size / units, size / units, Offset.Zero)
}) { block() }

enum class Who { BUNTY, RAJU, PINKY, CHHOTU, BATTER, SHARMA }

enum class Mood { OK, HAPPY, SAD }

val Kid.who: Who
    get() = when (this) {
        Kid.BUNTY -> Who.BUNTY
        Kid.RAJU -> Who.RAJU
        Kid.PINKY -> Who.PINKY
        Kid.CHHOTU -> Who.CHHOTU
    }

private class Look(skin: Long, shade: Long, cloth: Long) {
    val skin = Color(skin)
    val shade = Color(shade)
    val cloth = Color(cloth)
}

private val looks = mapOf(
    Who.BUNTY to Look(0xFFC98A5E, 0xFFAF7148, 0xFFF7F7F5),
    Who.RAJU to Look(0xFFB9794F, 0xFF9D623C, 0xFF5FA8A0),
    Who.PINKY to Look(0xFFDBA077, 0xFFC0835A, 0xFFE5705A),
    Who.CHHOTU to Look(0xFFDBA077, 0xFFC0835A, 0xFFD9973F),
    Who.BATTER to Look(0xFFD3966B, 0xFFB97B51, 0xFF6C9FD0),
    Who.SHARMA to Look(0xFFE3AE86, 0xFFCB9069, 0xFF5C5C58),
)

private val DarkHair = Color(0xFF3B3430)
private val BrownHair = Color(0xFF4A2A20)
private val GreyHair = Color(0xFFC9C9C4)

/** Everyone in the gully is drawn in a 64 by 64 square. */
fun DrawScope.drawPerson(who: Who, mood: Mood) {
    val look = looks.getValue(who)
    if (who == Who.PINKY) {
        fill("M12 28 C2 34 2 48 7 56 C12 52 14 42 16 36 Z M52 28 C62 34 62 48 57 56 C52 52 50 42 48 36 Z", BrownHair)
        drawCircle(Colors.Coral, 4f, Offset(6f, 54f))
        drawCircle(Colors.Coral, 4f, Offset(58f, 54f))
    }
    fill("M8 64 C8 53 20 51 32 51 C44 51 56 53 56 64 Z", look.cloth)
    drawRoundRect(look.shade, Offset(26f, 44f), Size(12f, 12f), CornerRadius(5f))
    drawCircle(look.shade, 4f, Offset(14f, 34f))
    drawCircle(look.shade, 4f, Offset(50f, 34f))
    fill("M15 28 C15 17 22 12 32 12 C42 12 49 17 49 28 L49 34 C49 45 41 51 32 51 C23 51 15 45 15 34 Z", look.skin)
    when (who) {
        Who.BUNTY -> {
            fill("M13 28 C10 12 22 6 32 6 C42 6 54 12 51 28 Z", Color(0xFF3D74AB))
            fill("M30 24 H60 C60 30 52 31 46 29 H30 Z", Colors.Wall)
        }
        Who.RAJU -> {
            fill("M12 32 C8 14 20 5 32 5 C44 5 56 14 52 32 C50 24 46 20 32 20 C18 20 14 24 12 32 Z", DarkHair)
            fill("M13 25 C24 19 40 19 51 25 L51 30 C40 24 24 24 13 30 Z", Colors.Coral)
        }
        Who.PINKY -> fill("M13 32 C9 12 22 6 32 6 C42 6 55 12 51 32 C50 22 42 20 32 12 C22 20 14 22 13 32 Z", BrownHair)
        Who.CHHOTU -> fill(
            "M13 28 L12 16 L20 17 L21 7 L30 13 L36 5 L41 13 L50 9 L48 18 L53 20 L51 28 C46 21 40 20 32 20 C24 20 18 21 13 28 Z",
            DarkHair,
        )
        Who.BATTER -> fill("M12 31 C8 12 20 5 34 6 C48 6 56 16 52 31 C50 23 44 22 36 16 C28 22 16 20 12 31 Z", BrownHair)
        Who.SHARMA -> fill("M13 36 C10 30 11 25 14 22 L17 34 Z M51 36 C54 30 53 25 50 22 L47 34 Z", GreyHair)
    }
    drawCircle(Colors.Night, 2.6f, Offset(25f, 34f))
    drawCircle(Colors.Night, 2.6f, Offset(39f, 34f))
    val brows = when (mood) {
        Mood.OK -> "M22 28 h6 M36 28 h6"
        Mood.HAPPY -> "M22 28 q3 -2 6 0 M36 28 q3 -2 6 0"
        Mood.SAD -> if (who == Who.SHARMA) "M20 25 l9 4 M44 25 l-9 4" else "M22 29 l6 -3 M36 26 l6 3"
    }
    line(brows, Colors.Night, 2.2f)
    if (who == Who.SHARMA) {
        drawCircle(Colors.Night, 6f, Offset(25f, 34f), style = Stroke(1.8f))
        drawCircle(Colors.Night, 6f, Offset(39f, 34f), style = Stroke(1.8f))
        line("M31 34h2", Colors.Night, 1.8f)
        fill("M20 43 C25 38 30 39 32 41 C34 39 39 38 44 43 C38 45 35 44 32 43 C29 44 26 45 20 43 Z", GreyHair)
    }
    val mouth = when (mood) {
        Mood.OK -> "M27 46 h10"
        Mood.HAPPY -> "M25 44 q7 6 14 0"
        Mood.SAD -> "M26 48 q6 -5 12 0"
    }
    line(mouth, Colors.Night, 2.4f)
}

/** The tennis ball, in a 24 by 24 square. */
fun DrawScope.drawTennisBall(color: Color = Colors.Lime, seam: Color = Colors.Chalk) {
    drawCircle(color, 10.5f, Offset(12f, 12f), style = Fill)
    line("M4.8 5.9c4.6 2.8 4.6 9.4 0 12.2M19.2 5.9c-4.6 2.8-4.6 9.4 0 12.2", seam, 2f)
    drawCircle(Colors.Night, 10.5f, Offset(12f, 12f), style = Stroke(1.5f))
}

@Composable
fun Person(who: Who, mood: Mood, size: Dp, modifier: Modifier = Modifier) =
    Canvas(modifier.size(size)) { at(0f, 0f, this.size.width, 64f) { drawPerson(who, mood) } }

@Composable
fun TennisBall(size: Dp, modifier: Modifier = Modifier, color: Color = Colors.Lime, seam: Color = Colors.Chalk) =
    Canvas(modifier.size(size)) { at(0f, 0f, this.size.width, 24f) { drawTennisBall(color, seam) } }

@Composable
fun Heart(size: Dp, modifier: Modifier = Modifier, color: Color = Colors.Coral, filled: Boolean = true) =
    Canvas(modifier.size(size)) {
        at(0f, 0f, this.size.width, 24f) {
            val heart = "M12 21s-8.5-5.2-9.8-10.5C1.2 6.5 4 4 7 4c2 0 3.8 1 5 2.8C13.2 5 15 4 17 4c3 0 5.8 2.5 4.8 6.5C20.5 15.8 12 21 12 21z"
            if (filled) fill(heart, color)
            line(heart, color, 2f)
        }
    }

@Composable
fun BackArrow(size: Dp) = Canvas(Modifier.size(size)) {
    at(0f, 0f, this.size.width, 256f) { line("M160 48L80 128L160 208", Colors.Chalk, 24f) }
}

@Composable
fun SpeakerIcon(muted: Boolean, size: Dp) = Canvas(Modifier.size(size)) {
    at(0f, 0f, this.size.width, 24f) {
        fill("M3 9h4l6-5v16l-6-5H3z", Colors.Chalk)
        line(if (muted) "M16 9l5 6M21 9l-5 6" else "M16 9q3 3 0 6M19 6q6 6 0 12", Colors.Lime, 2.5f)
    }
}

@Composable
fun BatIcon(size: Dp) = Canvas(Modifier.size(size)) {
    at(0f, 0f, this.size.width, 64f) {
        line("M41 27 L56 12", Color(0xFF8A8A85), 7f)
        fill("M8 50 L36 22 L46 32 L18 60 C12 64 4 56 8 50 Z", Colors.Bat)
    }
}
