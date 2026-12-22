package com.shyakdas.gully.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.shyakdas.gully.core.Game
import com.shyakdas.gully.core.GameState
import com.shyakdas.gully.core.Screen
import com.shyakdas.gully.core.Sheet
import com.shyakdas.gully.core.Verdict

private val DesignWidth = 390.dp
private val DesignHeight = 760.dp

@Composable
fun GullyApp(game: Game) {
    val state by game.state.collectAsState()
    Box(Modifier.fillMaxSize().background(Colors.Night)) {
        BoxWithConstraints(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center,
        ) {
            // The game board has a fixed shape, so the whole design grows or shrinks to fit any screen.
            val fit = minOf(maxWidth / DesignWidth, maxHeight / DesignHeight)
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density * fit, fontScale = 1f)) {
                Box(Modifier.width(DesignWidth).fillMaxHeight()) { Showing(state, game) }
            }
        }
    }
}

private enum class Shown { HOME, STORY, MAP, PLAY, WIN, LOSE, HINT, SAVE, SOON }

private val GameState.shown: Shown
    get() = when {
        sheet == Sheet.HINT -> Shown.HINT
        sheet == Sheet.SAVE -> Shown.SAVE
        sheet == Sheet.SOON -> Shown.SOON
        screen == Screen.HOME -> Shown.HOME
        screen == Screen.STORY -> Shown.STORY
        screen == Screen.MAP -> Shown.MAP
        verdict is Verdict.Won -> Shown.WIN
        verdict != null -> Shown.LOSE
        else -> Shown.PLAY
    }

@Composable
private fun Showing(state: GameState, game: Game) {
    when (state.shown) {
        Shown.HOME -> HomeScreen(state, game)
        Shown.STORY -> StoryScreen(state, game)
        Shown.MAP -> MapScreen(state, game)
        Shown.PLAY -> PlayScreen(state, game)
        Shown.WIN -> WinScreen(state, game)
        Shown.LOSE -> LoseScreen(state, game)
        Shown.HINT -> HintScreen(state, game)
        Shown.SAVE -> SaveScreen(state, game)
        Shown.SOON -> SoonScreen(state, game)
    }
}
