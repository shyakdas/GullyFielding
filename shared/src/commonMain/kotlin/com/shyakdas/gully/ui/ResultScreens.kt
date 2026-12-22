package com.shyakdas.gully.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shyakdas.gully.core.Game
import com.shyakdas.gully.core.GameState
import com.shyakdas.gully.core.Verdict

@Composable
fun WinScreen(state: GameState, game: Game) {
    val won = state.verdict as? Verdict.Won ?: return
    val could = state.level.airBalls
    val clock = rememberClock()
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Colors.Lime, 230.dp.toPx(), Offset(size.width / 2, size.height - 284.dp.toPx()))
            val ms = clock.longValue
            if (ms < SETTLED) {
                val colors = listOf(Colors.Lime, Colors.Sky, Colors.Coral, Colors.Chalk)
                for (i in 0 until 14) {
                    val wait = i * 90 % 600
                    if (ms < wait) continue
                    val length = 1500 + i * 311 % 900
                    val p = (ms - wait) % length / length.toFloat()
                    val fall = p * p
                    val x = (14 + i * 27).dp.toPx()
                    val y = (i * 67 % 210 - 20 + 620 * fall).dp.toPx()
                    val piece = Size(10.dp.toPx(), 16.dp.toPx())
                    rotate(540 * fall, Offset(x + piece.width / 2, y + piece.height / 2)) { drawRect(colors[i % 4], Offset(x, y), piece) }
                }
            }
            // Wider and taller than this screen, so the panel reaches every edge of any phone.
            val panel = 264.dp.toPx()
            drawRect(Colors.Card, Offset(-size.width * 2, size.height - panel), Size(size.width * 5, panel * 2))
        }
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 32.dp).rise(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Label(if (won.catches > 0) "Howzat!" else "Stopped!", 72, 72, weight = FontWeight.Bold, color = Colors.Lime)
                Label(
                    if (won.rating == 1) "One ball got away, but you won the over" else "Not a single ball got past you",
                    20,
                    28,
                    align = TextAlign.Center,
                )
            }
            Row(Modifier.fillMaxWidth().weight(1f), Arrangement.Center, Alignment.Bottom) {
                listOf(Who.RAJU, Who.PINKY, Who.CHHOTU, Who.BUNTY).forEachIndexed { i, who ->
                    Person(who, Mood.HAPPY, if (who == Who.CHHOTU) 84.dp else 100.dp, Modifier.hop(1200, i * 140L))
                }
            }
            Column(
                Modifier.fillMaxWidth().height(264.dp).padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Row(
                        Modifier.semantics(mergeDescendants = true) { contentDescription = "${won.rating} of 3 balls" },
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (ball in 1..3) {
                            if (ball <= won.rating) {
                                TennisBall(48.dp, Modifier.pop(delay = 400L + ball * 180, length = 500f))
                            } else {
                                TennisBall(48.dp, color = Colors.Stone, seam = Colors.Dust)
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Label(if (could > 0) "${won.catches} of $could" else "All safe", 24, 32, weight = FontWeight.Bold)
                        Label(if (could > 0) "Catches" else "Balls stopped", 16, 24)
                    }
                }
                Label(
                    when (won.rating) {
                        3 -> "Perfect fielding. Nobody could do it better."
                        2 -> "Take every catch to earn the third ball."
                        else -> "Stop every ball to earn the second one."
                    },
                    16,
                    24,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                    TextButton("Play again", game::playAgain, Modifier.weight(1f), Looks.Quiet)
                    TextButton(if (state.isLastLevel) "What comes next" else "Next level", game::nextLevel, Modifier.weight(1.4f))
                }
            }
        }
    }
}

@Composable
fun LoseScreen(state: GameState, game: Game) {
    val verdict = state.verdict ?: return
    val clock = rememberClock()
    Column(
        Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 48.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        val shake = Modifier.graphicsLayer {
            translationX = density * keyframes(clock.longValue / 600f, 0f to 0f, 0.2f to -7f, 0.4f to 7f, 0.6f to -7f, 0.8f to 7f, 1f to 0f)
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (verdict is Verdict.WindowBroken) BrokenWindow(shake) else SadTeam(shake)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (verdict) {
                is Verdict.WindowBroken -> {
                    Label("Sharma uncle is coming!", 48, 48, weight = FontWeight.Bold, color = Colors.CoralText)
                    Label("Ball ${verdict.ball} broke the window. Match over, run!", 20, 28)
                }
                is Verdict.TooManyFours -> {
                    Label("Too many fours", 48, 48, weight = FontWeight.Bold, color = Colors.CoralText)
                    Label(if (verdict.count == 1) "1 ball got past your friends." else "${verdict.count} balls got past your friends.", 20, 28)
                }
                is Verdict.Won -> Unit
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton("Move the fielders", game::moveFielders, Modifier.fillMaxWidth())
            TextButton("Ask for a hint", game::openHint, Modifier.fillMaxWidth(), Looks.Quiet)
            PlainButton("Back to levels", game::openMap, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun BrokenWindow(modifier: Modifier) {
    val shape = RoundedCornerShape(24.dp)
    Box(modifier.size(300.dp).clip(shape).background(Colors.Window).border(16.dp, Colors.Wall, shape).padding(16.dp)) {
        Person(Who.SHARMA, Mood.SAD, 220.dp, Modifier.align(Alignment.BottomStart).offset(x = 24.dp, y = 4.dp))
        Canvas(Modifier.fillMaxSize()) {
            at(0f, 0f, size.width, 268f) {
                line(
                    "M206 62 L150 20 M206 62 L268 30 M206 62 L262 120 M206 62 L170 118 M206 62 L214 0 M178 42 L196 26 M232 50 L240 88",
                    Colors.Night,
                    3f,
                )
                drawCircle(Colors.Lime, 15f, Offset(206f, 62f))
                drawCircle(Colors.Night, 15f, Offset(206f, 62f), style = Stroke(2f))
            }
        }
    }
}

@Composable
private fun SadTeam(modifier: Modifier) {
    Row(
        modifier.size(342.dp, 300.dp).clip(RoundedCornerShape(24.dp)).background(Colors.Wall),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Bottom,
    ) {
        Person(Who.RAJU, Mood.SAD, 120.dp)
        Person(Who.CHHOTU, Mood.SAD, 100.dp)
        Person(Who.BUNTY, Mood.SAD, 120.dp)
    }
}

@Composable
fun HintScreen(state: GameState, game: Game) {
    val spot = state.level.answer.last()
    val shown = state.hintSpotShown
    Column(
        Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            BackButton(game::closeSheet)
            Label("Pinky’s tip", 30, 36, weight = FontWeight.Bold)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Person(Who.PINKY, Mood.HAPPY, 88.dp)
            Label(if (shown) "Stand ${spot.kid.displayName} here. Work out the rest." else state.level.hint, 20, 28, Modifier.weight(1f))
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            GullyField(state.level, if (shown) listOf(spot) else emptyList(), scale = 0.86f)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!shown) {
                val word = if (state.busy) "Opening the ad" else if (state.hasAds) "Watch an ad, show one spot" else "Show one spot"
                TextButton(word, game::showHintSpot, Modifier.fillMaxWidth(), Looks.Quiet, enabled = !state.busy)
            }
            TextButton("Got it, keep playing", game::closeSheet, Modifier.fillMaxWidth(), enabled = !state.busy)
        }
    }
}
