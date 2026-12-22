package com.shyakdas.gully.ui

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LongState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.shyakdas.gully.resources.Res
import com.shyakdas.gully.resources.baloo2_bold
import com.shyakdas.gully.resources.baloo2_medium
import com.shyakdas.gully.resources.baloo2_semibold
import kotlinx.coroutines.currentCoroutineContext
import org.jetbrains.compose.resources.Font

object Colors {
    val Night = Color(0xFF181818)
    val Card = Color(0xFF272727)
    val Ground = Color(0xFF313131)
    val Stone = Color(0xFF454542)
    val Dust = Color(0xFF5C5C58)
    val Chalk = Color(0xFFF7F7F5)
    val Lime = Color(0xFFC3D24B)
    val LimeDark = Color(0xFF87932A)
    val Coral = Color(0xFFE5705A)
    val CoralDark = Color(0xFF9A4535)
    val CoralText = Color(0xFFF09A88)
    val Wall = Color(0xFF2C557E)
    val Sky = Color(0xFF6C9FD0)
    val Window = Color(0xFFF3D98F)
    val Bat = Color(0xFFD9973F)
}

@Composable
private fun baloo() = FontFamily(
    Font(Res.font.baloo2_medium, FontWeight.Medium),
    Font(Res.font.baloo2_semibold, FontWeight.SemiBold),
    Font(Res.font.baloo2_bold, FontWeight.Bold),
)

@Composable
fun Label(
    text: String,
    size: Int,
    line: Int,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Medium,
    color: Color = Colors.Chalk,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(
            color = color,
            fontSize = size.sp,
            lineHeight = line.sp,
            fontWeight = weight,
            fontFamily = baloo(),
            textAlign = align,
        ),
        maxLines = maxLines,
    )
}

/** The clock value once motion is over, or when the player turned animations off on their phone. */
const val SETTLED = 3_600_000L

/**
 * Milliseconds since [key] last changed. Read it inside a draw or graphicsLayer block so only that part redraws.
 * [always] keeps running even with animations off, for motion that is part of the game itself.
 */
@Composable
fun rememberClock(key: Any? = Unit, always: Boolean = false): LongState {
    val clock = remember(key) { mutableLongStateOf(0L) }
    LaunchedEffect(key) {
        if (!always && currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f) {
            clock.longValue = SETTLED
            return@LaunchedEffect
        }
        val start = withFrameMillis { it }
        while (true) withFrameMillis { clock.longValue = it - start }
    }
    return clock
}

/** A straight mix between key frames of position and value. */
fun keyframes(position: Float, vararg frames: Pair<Float, Float>): Float {
    if (position <= frames.first().first) return frames.first().second
    for (i in 1 until frames.size) {
        val (end, to) = frames[i]
        if (position <= end) {
            val (begin, from) = frames[i - 1]
            return from + (to - from) * easeOut((position - begin) / (end - begin))
        }
    }
    return frames.last().second
}

private fun easeOut(t: Float) = 1f - (1f - t) * (1f - t)

/** A small hop that repeats. */
@Composable
fun Modifier.hop(period: Long, delay: Long = 0): Modifier {
    val clock = rememberClock()
    return graphicsLayer {
        val ms = clock.longValue - delay
        val hopping = ms > 0 && clock.longValue < SETTLED
        translationY = if (hopping) keyframes(ms % period / period.toFloat(), 0f to 0f, 0.3f to -22f, 0.6f to 0f) * density else 0f
    }
}

/** Jumps out a little when it appears, or when [key] changes. */
@Composable
fun Modifier.pop(key: Any? = Unit, delay: Long = 0, length: Float = 300f): Modifier {
    val clock = rememberClock(key)
    return graphicsLayer {
        val size = keyframes((clock.longValue - delay) / length, 0f to 0.8f, 0.55f to 1.14f, 1f to 1f)
        scaleX = size
        scaleY = size
    }
}

/** Slides up and fades in. */
@Composable
fun Modifier.rise(distance: Float = 24f, length: Float = 400f): Modifier {
    val clock = rememberClock()
    return graphicsLayer {
        val p = keyframes(clock.longValue / length, 0f to 0f, 1f to 1f)
        alpha = p
        translationY = (1 - p) * distance * density
    }
}
