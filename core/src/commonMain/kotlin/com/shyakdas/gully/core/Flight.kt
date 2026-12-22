package com.shyakdas.gully.core

import kotlin.math.PI
import kotlin.math.sin

data class BallAt(val x: Float, val y: Float, /** 1 on the ground, up to 1.7 high in the air. */ val scale: Float)

/** The moving ball. The screen asks [at] for every frame, so it is always smooth. */
data class Flight(val id: Int, private val points: List<Pair<Float, Float>>, private val air: Boolean) {

    private val firstMs = if (air) AIR_MS else STEP_MS

    /** From the bat to the end, not counting the wait before the bat. */
    val travelMs: Long = firstMs + STEP_MS * (points.size - 1)

    fun at(ms: Long): BallAt {
        val t = ms - BAT_MS
        if (t <= 0) return BallAt(START_X, START_Y, 1f)
        if (t < firstMs) {
            val p = t.toFloat() / firstMs
            val (endX, endY) = points[0]
            if (!air) return BallAt(mix(START_X, endX, p), mix(START_Y, endY, p), 1f)
            val peakX = (START_X + endX) / 2
            val peakY = endY - ARC
            return BallAt(
                x = mix(mix(START_X, peakX, p), mix(peakX, endX, p), p),
                y = mix(mix(START_Y, peakY, p), mix(peakY, endY, p), p),
                scale = 1f + 0.7f * sin(p * PI.toFloat()),
            )
        }
        val steps = (t - firstMs).toFloat() / STEP_MS
        val i = steps.toInt()
        if (i >= points.lastIndex) return points.last().let { BallAt(it.first, it.second, 1f) }
        val (x0, y0) = points[i]
        val (x1, y1) = points[i + 1]
        return BallAt(mix(x0, x1, steps - i), mix(y0, y1, steps - i), 1f)
    }

    companion object {
        const val BAT_MS = 260L
        const val STEP_MS = 130L
        const val AIR_MS = 520L

        /** Where the bat meets the ball, in spot units. */
        const val START_X = 2f
        const val START_Y = 5.71f

        /** How far above the landing spot the curve is pulled. Same curve as the dashed line. */
        const val ARC = 0.606f

        fun of(id: Int, ball: Ball, delivery: Delivery): Flight {
            val roll = delivery.roll
            val spots = roll.spots.take((delivery.stoppedAt ?: roll.spots.lastIndex) + 1).map { it.x.toFloat() to it.y.toFloat() }
            return Flight(id, if (delivery.stoppedAt == null) spots + (roll.exitX to roll.exitY) else spots, ball is Ball.Air)
        }

        private fun mix(a: Float, b: Float, p: Float) = a + (b - a) * p
    }
}
