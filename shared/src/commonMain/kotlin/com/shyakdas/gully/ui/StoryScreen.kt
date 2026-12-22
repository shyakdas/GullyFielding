package com.shyakdas.gully.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shyakdas.gully.core.Ball
import com.shyakdas.gully.core.Flight
import com.shyakdas.gully.core.Game
import com.shyakdas.gully.core.GameState
import com.shyakdas.gully.core.Kid
import com.shyakdas.gully.core.Level
import com.shyakdas.gully.core.Placement
import com.shyakdas.gully.core.Rules
import com.shyakdas.gully.core.Spot
import com.shyakdas.gully.core.Words

@Composable
fun StoryScreen(state: GameState, game: Game) {
    val page = state.storyPage
    Column(Modifier.fillMaxSize().padding(bottom = 20.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (step in Words.story.indices) {
                Box(Modifier.weight(1f).height(6.dp).background(if (step <= page) Colors.Lime else Colors.Stone, RoundedCornerShape(6.dp)))
            }
            PlainButton("Skip", game::finishStory, Modifier.width(56.dp), Colors.Chalk)
        }
        Box(Modifier.fillMaxWidth().height(456.dp), contentAlignment = Alignment.Center) { Picture(page) }
        Label(
            if (page < 0) Words.STORY_INTRO else Words.story[page],
            24,
            32,
            Modifier.weight(1f).padding(start = 24.dp, end = 24.dp, top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
            FontWeight.SemiBold,
        )
        Row(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            TextButton(if (state.progress.muted) "Voice off" else "Voice on", game::toggleSound, Modifier.width(112.dp), Looks.Quiet, size = 16)
            TextButton(
                if (page < 0) "Start the story" else if (page == Words.story.lastIndex) "Let’s play" else "Next",
                game::storyNext,
                Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun Picture(page: Int) {
    val card = RoundedCornerShape(24.dp)
    when (page) {
        -1, 0 -> Box(Modifier.size(342.dp, 400.dp).clip(card).background(Colors.Wall)) {
            Row(Modifier.align(Alignment.BottomCenter).offset(y = (-72).dp)) {
                Person(Who.BATTER, Mood.HAPPY, 156.dp)
                Person(Who.RAJU, Mood.HAPPY, 156.dp)
            }
            Row(Modifier.align(Alignment.BottomCenter), verticalAlignment = Alignment.Bottom) {
                Person(Who.BUNTY, Mood.HAPPY, 116.dp)
                Person(Who.CHHOTU, Mood.HAPPY, 92.dp)
                Person(Who.PINKY, Mood.HAPPY, 116.dp)
            }
        }
        1 -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(40.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                BatIcon(150.dp)
                TennisBall(96.dp, Modifier.hop(1200))
            }
            Row(
                Modifier.width(342.dp).clip(card).background(Colors.Wall).padding(top = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Bottom,
            ) {
                Person(Who.BUNTY, Mood.OK, 108.dp)
                Person(Who.RAJU, Mood.OK, 108.dp)
                Person(Who.CHHOTU, Mood.OK, 92.dp)
            }
        }
        2 -> Demo(Ball.Ground(dx = 1), Placement(Kid.BUNTY, Spot(2, 2)))
        3 -> Demo(Ball.Air(land = Spot(1, 2), dx = 1), Placement(Kid.RAJU, Spot(1, 2)))
        4 -> Box(
            Modifier.size(300.dp, 340.dp).clip(card).background(Colors.Window).border(20.dp, Colors.Wall, card).padding(horizontal = 20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Person(Who.SHARMA, Mood.SAD, 240.dp, Modifier.offset(y = (-16).dp))
            Box(Modifier.width(8.dp).fillMaxHeight().background(Colors.Wall.copy(alpha = 0.5f)))
        }
        else -> Row(
            Modifier.size(342.dp, 300.dp).clip(card).background(Colors.Lime),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.Bottom,
        ) {
            listOf(Who.RAJU, Who.PINKY, Who.CHHOTU, Who.BUNTY).forEachIndexed { i, who ->
                Person(who, Mood.HAPPY, if (who == Who.CHHOTU) 70.dp else 88.dp, Modifier.hop(1200, i * 140L))
            }
        }
    }
}

/** One ball, played again and again. */
@Composable
private fun Demo(ball: Ball, fielder: Placement) {
    val level = remember(ball) {
        Level("demo", 0, "", "", "", listOf(ball), listOf(fielder.kid), topWindows = setOf(2), catches = 0, answer = listOf(fielder))
    }
    val flight = remember(level) { Flight.of(0, ball, Rules.deliver(level, ball, level.answer)) }
    GullyField(level, level.answer, scale = 0.88f, lit = 0, flight = flight, loop = true)
}
