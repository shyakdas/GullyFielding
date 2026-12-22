package com.shyakdas.gully.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shyakdas.gully.core.Game
import com.shyakdas.gully.core.GameState
import com.shyakdas.gully.core.Levels

@Composable
fun HomeScreen(state: GameState, game: Game) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Label("Gully\nFielding", 60, 56, weight = FontWeight.Bold)
            TennisBall(64.dp, Modifier.hop(1800))
        }
        Label("You know where the ball will go.\nPut your friends in the way.", 18, 28)
        Box(Modifier.fillMaxWidth().clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
            val showcase = Levels.number(Levels.count)
            GullyField(showcase, showcase.answer, scale = 0.74f)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton("Play", game::openPlay, Modifier.fillMaxWidth(), height = 64.dp, size = 24)
            Row(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                if (state.canSignIn) {
                    TextButton("Save progress", game::openSave, Modifier.weight(1f), Looks.Quiet, 48.dp, 16)
                } else {
                    TextButton("Hear the story", game::openStory, Modifier.weight(1f), Looks.Quiet, 48.dp, 16)
                }
                TextButton("Send love", game::openSoon, Modifier.weight(1f), Looks.Quiet, 48.dp, 16)
            }
        }
    }
}

/** The level map is a hopscotch court, played from the bottom up. */
private val hopscotch = listOf(listOf(10), listOf(8, 9), listOf(7), listOf(5, 6), listOf(4), listOf(2, 3), listOf(1))

@Composable
fun MapScreen(state: GameState, game: Game) {
    val progress = state.progress
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            BackButton(game::openHome)
            Column(Modifier.weight(1f)) {
                Label("Your gully", 24, 28, weight = FontWeight.Bold)
                if (progress.signedIn) {
                    Label("Progress saved", 16, 24, weight = FontWeight.SemiBold, color = Colors.Lime)
                } else if (state.canSignIn) {
                    Box(Modifier.clickable(role = Role.Button, onClick = game::openSave)) {
                        Label("Save my progress", 16, 24, weight = FontWeight.SemiBold, color = Colors.Lime)
                    }
                }
            }
            TennisBall(24.dp)
            Label("${progress.total} of ${Levels.count * 3}", 18, 28, weight = FontWeight.SemiBold)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Colors.Ground)
                .clickable(role = Role.Button, onClick = game::openSoon)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Label("Level ${Levels.count + 1} and up", 20, 24, weight = FontWeight.Bold)
                Label(if (progress.loveSent) "Coming soon. Love sent" else "Coming soon. Send love", 16, 24)
            }
            Heart(32.dp, filled = progress.loveSent)
        }
        Column(
            Modifier.fillMaxWidth().background(Colors.Card, RoundedCornerShape(24.dp)).padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy((-3).dp),
        ) {
            for (row in hopscotch) {
                Row(horizontalArrangement = Arrangement.spacedBy((-3).dp)) {
                    for (level in row) LevelBox(level, state, game)
                }
            }
        }
        if (progress.next > Levels.count) {
            TextButton("What comes next", game::openSoon, Modifier.fillMaxWidth())
        } else {
            TextButton("Play level ${progress.next}", { game.start(progress.next) }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun LevelBox(level: Int, state: GameState, game: Game) {
    val rating = state.progress.best[level]
    val next = level == state.progress.next
    val open = state.progress.isOpen(level)
    val spoken = "Level $level" + when {
        rating != null -> ", $rating of 3 balls"
        next -> ", next"
        else -> ", locked"
    }
    Column(
        Modifier
            .size(104.dp, 66.dp)
            .background(if (next) Colors.Lime else Color.Transparent)
            .border(3.dp, Colors.Chalk)
            .clickable(enabled = open, role = Role.Button) { game.start(level) }
            .semantics(mergeDescendants = true) { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val color = if (next) Colors.Night else if (open) Colors.Chalk else Color(0xFF9B9B96)
        Label("$level", 24, 28, Modifier.clearAndSetSemantics { }, FontWeight.Bold, color)
        if (rating != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (ball in 1..3) {
                    Box(
                        Modifier.size(12.dp).border(2.dp, Colors.Lime, CircleShape)
                            .background(if (ball <= rating) Colors.Lime else Color.Transparent, CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
fun SaveScreen(state: GameState, game: Game) {
    val saved = state.progress.signedIn
    Column(
        Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 64.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            repeat(3) { TennisBall(104.dp, Modifier.pop(delay = 150L * it, length = 500f)) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Label(if (saved) "Your levels are safe" else "Don’t lose the match", 48, 48, weight = FontWeight.Bold)
            Label(
                if (saved) {
                    "New phone? Sign in with Play Games there, and every level comes back."
                } else {
                    "Sign in with Google Play Games. Your levels come back even if you change your phone."
                },
                20,
                28,
            )
            if (state.signInFailed) {
                Label("That did not work. Check your internet and try again.", 16, 24, weight = FontWeight.SemiBold, color = Colors.CoralText)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (saved) {
                TextButton("Keep playing", game::closeSheet, Modifier.fillMaxWidth())
            } else {
                Label("You can always play without signing in.", 16, 24, Modifier.padding(bottom = 8.dp))
                TextButton(
                    if (state.busy) "Signing in" else "Sign in with Play Games",
                    game::signIn,
                    Modifier.fillMaxWidth(),
                    if (state.busy) Looks.Waiting else Looks.Main,
                    enabled = !state.busy,
                )
                TextButton("Not now", game::closeSheet, Modifier.fillMaxWidth(), Looks.Quiet, enabled = !state.busy)
            }
        }
    }
}

@Composable
fun SoonScreen(state: GameState, game: Game) {
    val sent = state.progress.loveSent
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 48.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(24.dp)).background(Colors.Wall),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Bottom,
            ) {
                Person(Who.SHARMA, Mood.HAPPY, 180.dp)
                Person(Who.CHHOTU, Mood.HAPPY, 116.dp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Label("More levels are\ncoming soon", 36, 40, weight = FontWeight.Bold)
                Label(
                    when {
                        state.progress.loveDelivered -> "Thank you! Your love reached us, and it helps us make the next match."
                        sent -> "Thank you! We will get your love as soon as your phone is online."
                        else -> "Next, Sharma uncle joins your team. Yes, really. Do you like the game?"
                    },
                    18,
                    28,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val look = if (sent) Looks.Quiet else Looks.Love
                ChunkyButton(game::sendLove, Modifier.fillMaxWidth(), look, 72.dp, enabled = !sent) {
                    Heart(32.dp, color = if (sent) Colors.Coral else Colors.Night, filled = sent)
                    Spacer(Modifier.width(12.dp))
                    Label(if (sent) "Love sent" else "Send love", 24, 32, weight = FontWeight.Bold, color = look.text)
                }
                TextButton("Back", game::closeSheet, Modifier.fillMaxWidth(), Looks.Quiet)
            }
        }
        if (sent) {
            listOf(30, 88, 150, 206, 262, 320).forEachIndexed { i, x ->
                val clock = rememberClock()
                Heart(
                    32.dp,
                    Modifier.align(Alignment.BottomStart).offset(x.dp, (-150).dp).graphicsLayer {
                        val p = ((clock.longValue - i * 130 % 500) / 1800f).coerceIn(0f, 1f)
                        alpha = keyframes(p, 0f to 0f, 0.2f to 1f, 1f to 0f)
                        translationY = -320f * density * p
                        scaleX = 0.6f + 0.6f * p
                        scaleY = scaleX
                    },
                )
            }
        }
    }
}
