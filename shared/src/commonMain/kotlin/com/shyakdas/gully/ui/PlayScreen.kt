package com.shyakdas.gully.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.shyakdas.gully.core.Burst
import com.shyakdas.gully.core.Game
import com.shyakdas.gully.core.GameState
import com.shyakdas.gully.core.Result
import com.shyakdas.gully.core.Spot
import kotlin.math.roundToInt

private data class Drag(val kid: Int, val at: Offset)

/** Remembers where the field and the waiting friends are, to know what a finger is on. */
private class Places {
    var screen: LayoutCoordinates? = null
    var field: LayoutCoordinates? = null
    val tray = mutableMapOf<Int, LayoutCoordinates>()

    fun spotUnder(point: Offset): Spot? {
        val field = field?.takeIf { it.isAttached } ?: return null
        val inside = field.localPositionOf(screen ?: return null, point)
        val unit = field.size.width / FIELD_WIDTH
        return spotAt(inside.x / unit, inside.y / unit)
    }

    fun kidUnder(point: Offset, state: GameState): Int? {
        val screen = screen ?: return null
        val waiting = tray.entries.firstOrNull { (index, box) ->
            index < state.level.kids.size && box.isAttached && screen.localBoundingBoxOf(box).contains(point)
        }
        return waiting?.key ?: spotUnder(point)?.let { state.match.kidAt(it) }
    }
}

@Composable
fun PlayScreen(state: GameState, game: Game) {
    val places = remember { Places() }
    var drag by remember { mutableStateOf<Drag?>(null) }
    val level = state.level

    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { places.screen = it }
            .pointerInput(game) {
                detectDragGestures(
                    onDragStart = { at ->
                        val current = game.state.value
                        drag = if (current.bowling) null else places.kidUnder(at, current)?.let { Drag(it, at) }
                    },
                    onDrag = { change, _ -> drag = drag?.copy(at = change.position) },
                    onDragEnd = {
                        drag?.let { dropped ->
                            val spot = places.spotUnder(dropped.at)
                            if (spot != null) game.dropKid(dropped.kid, spot) else game.selectKid(dropped.kid)
                        }
                        drag = null
                    },
                    onDragCancel = { drag = null },
                )
            },
    ) {
        Column(
            Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            TopBar(state, game)
            BallChips(state, game)
            Box(Modifier.fillMaxWidth().shake(state.burst), contentAlignment = Alignment.Center) {
                GullyField(
                    level = level,
                    placed = state.match.placed,
                    modifier = Modifier.onGloballyPositioned { places.field = it },
                    lit = state.lit,
                    flight = state.flight,
                    lifted = drag?.let { level.kids[it.kid] },
                    aim = drag?.let { places.spotUnder(it.at) },
                    onSpot = game::tapSpot,
                )
                state.burst?.let { BurstWord(it) }
            }
            Label(
                state.message,
                16,
                20,
                Modifier.fillMaxWidth().height(40.dp).semantics { liveRegion = LiveRegionMode.Polite },
                FontWeight.SemiBold,
                if (state.warning) Colors.CoralText else Colors.Chalk,
                TextAlign.Center,
                maxLines = 2,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                level.kids.indices.forEach { index ->
                    TrayKid(index, state, game, Modifier.onGloballyPositioned { places.tray[index] = it })
                }
                val ready = state.match.ready && !state.bowling
                TextButton("Bowl", game::bowl, Modifier.weight(1f), if (ready) Looks.Main else Looks.Waiting, 72.dp, 24)
            }
        }
        drag?.let { held ->
            Person(
                level.kids[held.kid].who,
                Mood.HAPPY,
                72.dp,
                Modifier.offset {
                    val half = 36.dp.toPx()
                    IntOffset((held.at.x - half).roundToInt(), (held.at.y - half).roundToInt())
                },
            )
        }
    }
}

@Composable
private fun TopBar(state: GameState, game: Game) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BackButton(game::openMap)
        Column(Modifier.weight(1f)) {
            Label(state.level.title, 18, 20, weight = FontWeight.Bold, maxLines = 2)
            Label("Level ${state.level.number}", 14, 18)
        }
        ChunkyButton(game::openHint, Modifier.width(72.dp), Looks.Quiet, 48.dp, lip = 4.dp) {
            Label("Hint", 16, 24, weight = FontWeight.Bold)
        }
        val muted = state.progress.muted
        ChunkyButton(
            game::toggleSound,
            Modifier.width(48.dp),
            Looks.Quiet,
            48.dp,
            lip = 4.dp,
            description = if (muted) "Turn sound on" else "Turn sound off",
        ) { SpeakerIcon(muted, 24.dp) }
    }
}

@Composable
private fun BallChips(state: GameState, game: Game) {
    val balls = state.level.balls.size
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (index in 0 until balls) {
            val result = state.results.getOrNull(index)
            val lit = state.lit == index
            val lost = result == Result.FOUR || result == Result.WINDOW
            val word = when (result) {
                Result.OUT -> "Out"
                Result.STOPPED -> "Safe"
                Result.FOUR -> "Four"
                Result.WINDOW -> "Crash"
                null -> if (balls > 4) "${index + 1}" else "Ball ${index + 1}"
            }
            val edge = if (lost) Colors.Coral else if (result != null || lit) Colors.Lime else Colors.Dust
            val shape = RoundedCornerShape(12.dp)
            Box(
                (if (balls <= 3) Modifier.width(88.dp) else Modifier.weight(1f))
                    .height(44.dp)
                    .background(if (result == null) Color.Transparent else edge, shape)
                    .border(2.dp, edge, shape)
                    .clickable(role = Role.Button) { game.lightBall(index) }
                    .semantics { contentDescription = "Ball ${index + 1}, " + if (result == null) "show its path" else word },
                contentAlignment = Alignment.Center,
            ) {
                Label(
                    word,
                    16,
                    24,
                    Modifier.clearAndSetSemantics { },
                    FontWeight.Bold,
                    if (result != null) Colors.Night else if (lit) Colors.Lime else Colors.Chalk,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TrayKid(index: Int, state: GameState, game: Game, modifier: Modifier) {
    val kid = state.level.kids[index]
    val onField = state.match.spots[index] != null
    val selected = state.match.selected == index
    val shape = RoundedCornerShape(16.dp)
    val pulse = rememberClock()
    val teaching = selected && state.level.number == 1 && !state.bowling
    Column(
        modifier
            .size(68.dp, 77.dp)
            .graphicsLayer {
                val beat = if (teaching && pulse.longValue < SETTLED) keyframes(pulse.longValue % 1600 / 1600f, 0f to 1f, 0.5f to 1.08f, 1f to 1f) else 1f
                scaleX = beat
                scaleY = beat
            }
            .background(if (onField) Colors.Lime else Colors.Stone, shape)
            .border(3.dp, if (onField || selected) Colors.Lime else Colors.Stone, shape)
            .clickable(interactionSource = null, indication = null, role = Role.Button) { game.selectKid(index) }
            .semantics { contentDescription = kid.displayName + if (onField) ", on the field" else if (selected) ", chosen" else ", waiting" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Person(kid.who, Mood.OK, 44.dp)
        Label(kid.displayName, 14, 16, Modifier.clearAndSetSemantics { }, FontWeight.SemiBold, if (onField) Colors.Night else Colors.Chalk, maxLines = 1)
    }
}

/** OUT!, SAFE, FOUR! or CRASH! across the field. The message line below says the same for screen readers. */
@Composable
private fun BurstWord(burst: Burst) {
    val clock = rememberClock(burst.id)
    val length = if (burst.result == Result.STOPPED) 560f else 800f
    val (word, color) = when (burst.result) {
        Result.OUT -> "OUT!" to Colors.Lime
        Result.STOPPED -> "SAFE" to Colors.Lime
        Result.FOUR -> "FOUR!" to Colors.Coral
        Result.WINDOW -> "CRASH!" to Colors.Coral
    }
    Box(
        Modifier
            .graphicsLayer {
                val p = clock.longValue / length
                val still = clock.longValue >= SETTLED
                alpha = if (still) 1f else keyframes(p, 0f to 0f, 0.35f to 1f, 0.8f to 1f, 1f to 0f)
                val size = if (still) 1f else keyframes(p, 0f to 0.3f, 0.35f to 1.2f, 0.6f to 1f)
                scaleX = size
                scaleY = size
                translationY = if (still) 0f else keyframes(p, 0.8f to 0f, 1f to -40f) * density
                rotationZ = -8f
            }
            .background(color, RoundedCornerShape(16.dp))
            .padding(horizontal = 24.dp, vertical = 4.dp)
            .clearAndSetSemantics { },
    ) { Label(word, 60, 72, weight = FontWeight.Bold, color = Colors.Night, maxLines = 1) }
}

/** The whole field shakes when the window breaks. */
@Composable
private fun Modifier.shake(burst: Burst?): Modifier {
    if (burst?.result != Result.WINDOW) return this
    val clock = rememberClock(burst.id)
    return graphicsLayer {
        translationX = density * keyframes(clock.longValue / 500f, 0f to 0f, 0.2f to -7f, 0.4f to 7f, 0.6f to -7f, 0.8f to 7f, 1f to 0f)
    }
}
