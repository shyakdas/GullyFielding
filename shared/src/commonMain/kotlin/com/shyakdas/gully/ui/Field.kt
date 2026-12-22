package com.shyakdas.gully.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shyakdas.gully.core.Ball
import com.shyakdas.gully.core.COLUMNS
import com.shyakdas.gully.core.Flight
import com.shyakdas.gully.core.Kid
import com.shyakdas.gully.core.Level
import com.shyakdas.gully.core.Placement
import com.shyakdas.gully.core.ROWS
import com.shyakdas.gully.core.Rules
import com.shyakdas.gully.core.Side
import com.shyakdas.gully.core.Spot

/** The field is designed at this size, and everything on it uses the same units. */
const val FIELD_WIDTH = 358f
const val FIELD_HEIGHT = 492f
private const val CELL = 66f
private const val LEFT = 14f
private const val TOP = 30f

private fun midX(x: Float) = LEFT + CELL / 2 + CELL * x
private fun midY(y: Float) = TOP + CELL / 2 + CELL * y

/** Which spot is under this point of the field, or null for the walls. */
fun spotAt(x: Float, y: Float): Spot? {
    if (x < LEFT || y < TOP) return null
    return Spot(((x - LEFT) / CELL).toInt(), ((y - TOP) / CELL).toInt()).takeIf { it.x < COLUMNS && it.y < ROWS }
}

/** The path of one ball, ready to draw. */
private class Shot(val roll: Path, val fly: Path?, val landing: Offset, val tag: Offset)

private fun shots(level: Level): List<Shot> {
    val tagsAtSpot = mutableMapOf<Spot, Int>()
    return level.balls.mapIndexed { i, ball ->
        val way = Rules.roll(level, ball)
        // Paths that share spots sit side by side instead of hiding each other.
        val shift = (i - (level.balls.size - 1) / 2f) * 5
        fun point(spot: Spot) = Offset(midX(spot.x.toFloat()) + shift, midY(spot.y.toFloat()))
        val first = point(way.spots.first())
        val last = point(way.spots.last())
        val end = Offset((midX(way.exitX) + shift).coerceIn(12f, 346f), midY(way.exitY).coerceAtLeast(24f))
        val air = ball is Ball.Air
        val bat = Offset(midX(Flight.START_X), midY(Flight.START_Y))
        val rolling = Path().apply {
            if (air) moveTo(first.x, first.y) else moveTo(bat.x + shift, bat.y)
            way.spots.map(::point).drop(if (air) 1 else 0).forEach { lineTo(it.x, it.y) }
            lineTo(end.x, end.y)
        }
        val flying = if (air) {
            Path().apply {
                moveTo(bat.x, bat.y)
                quadraticTo((bat.x + first.x) / 2, first.y - Flight.ARC * CELL, first.x, first.y)
            }
        } else {
            null
        }
        val before = tagsAtSpot[way.spots.last()] ?: 0
        tagsAtSpot[way.spots.last()] = before + 1
        val aside = before * 24f * (if (way.spots.last().x > 2) -1 else 1)
        Shot(rolling, flying, first, last + (end - last) * 0.35f + Offset(aside, 0f))
    }
}

@Composable
fun GullyField(
    level: Level,
    placed: List<Placement>,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
    lit: Int? = null,
    flight: Flight? = null,
    /** Plays the flight again and again, for the story. */
    loop: Boolean = false,
    /** Someone being dragged is drawn faint on their old spot. */
    lifted: Kid? = null,
    /** The spot a dragged friend would land on. */
    aim: Spot? = null,
    onSpot: ((Spot) -> Unit)? = null,
) {
    val shots = remember(level) { shots(level) }
    val clock = if (flight != null) rememberClock(flight, always = true) else null
    fun time(): Long {
        val ms = clock?.longValue ?: return 0
        return if (loop && flight != null) ms % (Flight.BAT_MS + flight.travelMs + 900) else ms
    }

    Box(modifier.size((FIELD_WIDTH * scale).dp, (FIELD_HEIGHT * scale).dp)) {
        Canvas(Modifier.fillMaxSize()) { at(0f, 0f, size.width, FIELD_WIDTH) { drawGround(level, placed, aim, shots, lit) } }
        Canvas(Modifier.fillMaxSize()) {
            at(0f, 0f, size.width, FIELD_WIDTH) {
                val swing = if (flight == null) 0f else keyframes(time() / 420f, 0f to 0f, 0.3f to 40f, 0.65f to -120f, 1f to 0f)
                rotate(swing, Offset(156f, 450f)) {
                    at(116f, 440f, 44f, 44f) {
                        line("M40 8 L30 16", Color(0xFFD4D4D0), 5f)
                        fill("M31 11 L36 18 L13 38 C8 41 3 35 7 30 Z", Colors.Bat)
                    }
                }
                at(152f, 434f, 54f, 64f) { drawPerson(Who.BATTER, Mood.OK) }
            }
        }
        for (p in placed) key(p.kid, p.spot) {
            Person(
                p.kid.who,
                Mood.HAPPY,
                (56 * scale).dp,
                Modifier
                    .offset(((LEFT + 5 + CELL * p.spot.x) * scale).dp, ((TOP + 5 + CELL * p.spot.y) * scale).dp)
                    .alpha(if (p.kid == lifted) 0.3f else 1f)
                    .pop(),
            )
        }
        shots.forEachIndexed { i, shot ->
            Box(
                Modifier
                    .offset(((shot.tag.x - 11) * scale).dp, ((shot.tag.y - 11) * scale).dp)
                    .size((22 * scale).dp)
                    .background(if (lit == i) Colors.Lime else Colors.Chalk, CircleShape)
                    .clearAndSetSemantics { },
                contentAlignment = Alignment.Center,
            ) {
                Label("${i + 1}", (14 * scale).toInt(), (16 * scale).toInt(), weight = FontWeight.Bold, color = Colors.Night)
            }
        }
        if (flight != null) {
            Canvas(Modifier.fillMaxSize()) {
                at(0f, 0f, size.width, FIELD_WIDTH) {
                    val ball = flight.at(time())
                    val middle = Offset(midX(ball.x), midY(ball.y))
                    val width = 24f * ball.scale
                    drawCircle(Colors.Lime.copy(alpha = 0.3f), width / 2 + 7f, middle)
                    at(middle.x - width / 2, middle.y - width / 2, width, 24f) { drawTennisBall() }
                }
            }
        }
        if (onSpot != null) {
            for (y in 0 until ROWS) for (x in 0 until COLUMNS) {
                val spot = Spot(x, y)
                val name = describe(level, placed, spot)
                Box(
                    Modifier
                        .offset(((LEFT + CELL * x) * scale).dp, ((TOP + CELL * y) * scale).dp)
                        .size((CELL * scale).dp)
                        .clickable(interactionSource = null, indication = null) { onSpot(spot) }
                        .semantics { contentDescription = name },
                )
            }
        }
    }
}

/** For players who use a screen reader. */
private fun describe(level: Level, placed: List<Placement>, spot: Spot): String {
    val here = placed.firstOrNull { it.spot == spot }?.kid?.displayName
        ?: when (spot) {
            in level.scooters -> "scooter"
            in level.drains -> "drain"
            else -> null
        }
    val balls = level.balls.indices.filter { spot in Rules.roll(level, level.balls[it]).spots }.joinToString { "ball ${it + 1}" }
    return listOfNotNull("Spot ${spot.x + 1} across, ${spot.y + 1} down", here, balls.ifEmpty { null }).joinToString(", ")
}

private fun DrawScope.drawGround(level: Level, placed: List<Placement>, aim: Spot?, shots: List<Shot>, lit: Int?) {
    val ink = Colors.Night
    drawRoundRect(Colors.Wall, Offset.Zero, Size(FIELD_WIDTH, FIELD_HEIGHT), CornerRadius(12f))
    drawRect(Colors.Ground, Offset(LEFT, TOP), Size(CELL * COLUMNS, CELL * ROWS))
    drawCircle(Color(0xFF3B3B39), 165f, Offset(179f, 245f))
    line("M80 30V492M146 30V492M212 30V492M278 30V492M14 96H344M14 162H344M14 228H344M14 294H344M14 360H344M14 426H344", Color(0xFF4C4C49), 1.5f)
    drawRect(Colors.Dust, Offset(80f, 360f), Size(198f, 132f))
    line("M92 426H266", Colors.Chalk, 4f)

    for (x in 0 until COLUMNS) {
        val left = LEFT + CELL * x
        if (x in level.topWindows) {
            drawRoundRect(Colors.Window, Offset(left + 10, 4f), Size(46f, 22f), CornerRadius(3f))
            drawRoundRect(ink, Offset(left + 10, 4f), Size(46f, 22f), CornerRadius(3f), style = Stroke(3f))
            drawLine(ink, Offset(left + 33, 4f), Offset(left + 33, 26f), 2.5f)
            drawLine(ink, Offset(left + 10, 15f), Offset(left + 56, 15f), 2.5f)
        } else {
            drawRect(Colors.Ground, Offset(left, 0f), Size(CELL, TOP))
        }
    }
    for (window in level.sideWindows) {
        val left = if (window.side == Side.LEFT) 1f else 345f
        val top = TOP + 10 + CELL * window.row
        drawRoundRect(Colors.Window, Offset(left, top), Size(12f, 46f), CornerRadius(2f))
        drawRoundRect(ink, Offset(left, top), Size(12f, 46f), CornerRadius(2f), style = Stroke(3f))
        drawLine(ink, Offset(left, top + 23), Offset(left + 12, top + 23), 2.5f)
    }
    for (drain in level.drains) {
        val corner = Offset(LEFT + CELL * drain.x, TOP + CELL * drain.y)
        drawRect(Color(0xFF131209), corner, Size(CELL, CELL))
        for (bar in listOf(12f, 26f, 40f, 54f)) {
            drawLine(Colors.Dust, corner + Offset(bar, 12f), corner + Offset(bar, 54f), 5f, StrokeCap.Round)
        }
    }

    fun tint(spot: Spot, strength: Float) {
        if (spot.x !in 0 until COLUMNS) return
        drawRoundRect(
            Colors.Lime.copy(alpha = strength),
            Offset(LEFT + 4 + CELL * spot.x, TOP + 4 + CELL * spot.y),
            Size(58f, 58f),
            CornerRadius(12f),
        )
    }
    for (p in placed) {
        if (p.kid == Kid.PINKY) {
            tint(p.spot.copy(x = p.spot.x - 1), 0.45f)
            tint(p.spot.copy(x = p.spot.x + 1), 0.45f)
        }
        tint(p.spot, 0.9f)
    }
    if (aim != null) tint(aim, 0.45f)

    for (scooter in level.scooters) {
        at(LEFT + 5 + CELL * scooter.x, TOP + 6 + CELL * scooter.y, 56f, 56f) { drawScooter() }
    }

    shots.forEachIndexed { i, shot ->
        val on = lit == i
        val alpha = if (lit == null || on) 1f else 0.25f
        val color = if (on) Colors.LimeDark else Colors.Chalk
        val width = if (on) 8f else 3f
        val round = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)
        if (shot.fly != null) {
            val dashes = PathEffect.dashPathEffect(if (on) floatArrayOf(3f, 14f) else floatArrayOf(3f, 8f))
            drawPath(shot.fly, color, alpha, Stroke(width, cap = StrokeCap.Round, pathEffect = dashes))
            drawCircle(if (on) Colors.Lime else Colors.Chalk, 17f, shot.landing, alpha, Stroke(3f))
        }
        drawPath(shot.roll, color, alpha, round)
        if (on) drawPath(shot.roll, Colors.Lime, 1f, Stroke(4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    line("M232 482v-26M241 482v-26M250 482v-26", Colors.Coral, 4f)
}

private fun DrawScope.drawScooter() {
    val metal = Color(0xFFD4D4D0)
    line("M6 40 H40 L48 14 H40", metal, 4f)
    fill("M4 38 C4 24 12 22 24 22 L30 38 Z", Colors.Coral)
    drawRoundRect(Colors.Night, Offset(8f, 16f), Size(20f, 7f), CornerRadius(3f))
    fill("M40 18 L50 20 L46 40 L38 40 Z", Colors.Coral)
    for (x in listOf(13f, 46f)) {
        drawCircle(Colors.Night, 7f, Offset(x, 42f))
        drawCircle(metal, 2.5f, Offset(x, 42f))
    }
}
