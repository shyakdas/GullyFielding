package com.shyakdas.gully.android

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.shyakdas.gully.core.Game
import com.shyakdas.gully.core.ProgressStore
import com.shyakdas.gully.core.Screen
import com.shyakdas.gully.platform.AndroidDisk
import com.shyakdas.gully.platform.AndroidSound
import com.shyakdas.gully.ui.GullyApp
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel

class MainActivity : ComponentActivity() {

    private val scope = MainScope()
    private lateinit var sound: AndroidSound
    private lateinit var game: Game

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val clear = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(clear, clear)

        sound = AndroidSound(applicationContext, scope)
        game = Game(
            scope = scope,
            store = ProgressStore(AndroidDisk(applicationContext)),
            sound = sound,
            cloud = FirebaseCloud.create(this),
            ads = AdMobHintAds.create(this),
        )

        setContent {
            val state by game.state.collectAsState()
            BackHandler(enabled = state.screen != Screen.HOME || state.sheet != null) { game.back() }
            GullyApp(game)
        }
    }

    override fun onStop() {
        super.onStop()
        game.quiet()
    }

    override fun onDestroy() {
        scope.cancel()
        sound.release()
        super.onDestroy()
    }
}
