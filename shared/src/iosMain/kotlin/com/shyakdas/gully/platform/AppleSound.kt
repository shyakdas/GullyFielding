package com.shyakdas.gully.platform

import com.shyakdas.gully.core.Effect
import com.shyakdas.gully.core.Sound
import com.shyakdas.gully.core.Voice
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSData
import platform.Foundation.create

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class AppleSound(scope: CoroutineScope) : Sound {

    private val effects = mutableMapOf<Effect, AVAudioPlayer>()

    init {
        scope.launch {
            for (effect in Effect.entries) effects[effect] = player(effect.bytes())
        }
    }

    override fun play(effect: Effect) {
        val player = effects[effect] ?: return
        player.currentTime = 0.0
        player.play()
    }

    override suspend fun speak(voice: Voice): Boolean {
        val player = player(voice.bytes())
        if (!player.play()) return false
        try {
            delay((player.duration * 1000).toLong())
        } finally {
            player.stop()
        }
        return true
    }

    private fun player(bytes: ByteArray): AVAudioPlayer {
        val data = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
        return AVAudioPlayer(data = data, error = null).apply { prepareToPlay() }
    }
}
