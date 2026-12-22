package com.shyakdas.gully

import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.window.ComposeUIViewController
import com.shyakdas.gully.core.Game
import com.shyakdas.gully.core.ProgressStore
import com.shyakdas.gully.platform.AppleDisk
import com.shyakdas.gully.platform.AppleSound
import com.shyakdas.gully.ui.GullyApp

/** Called from Swift. Online saving and ads are Android only for now, so iOS uses the offline defaults. */
@Suppress("FunctionName", "unused")
fun MainViewController() = ComposeUIViewController {
    val scope = rememberCoroutineScope()
    val game = remember { Game(scope, ProgressStore(AppleDisk()), AppleSound(scope)) }
    GullyApp(game)
}
