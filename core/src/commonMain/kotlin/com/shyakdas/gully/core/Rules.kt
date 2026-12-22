package com.shyakdas.gully.core

import kotlin.math.abs

enum class Exit { FOUR, WINDOW }

/** The full path of a ball if nobody stops it. */
data class Roll(
    /** Spots where it can be fielded, in order. For an air ball the first one is where it lands. */
    val spots: List<Spot>,
    val exit: Exit,
    /** Where it leaves the gully, in spot units, for drawing. */
    val exitX: Float,
    val exitY: Float,
)

enum class Result { STOPPED, OUT, FOUR, WINDOW }

/** What happened to one ball. [stoppedAt] is an index into [roll].spots, or null if it got away. */
data class Delivery(val roll: Roll, val stoppedAt: Int?, val result: Result)

enum class Blocked { TOO_CLOSE, SCOOTER, DRAIN }

object Rules {

    fun roll(level: Level, ball: Ball): Roll {
        var dx = ball.dx
        var at = when (ball) {
            is Ball.Ground -> Spot(BATTER.x + dx, BATTER.y - 1)
            is Ball.Air -> ball.land
        }
        val spots = mutableListOf<Spot>()
        while (true) {
            spots += at
            var nextX = at.x + dx
            if (nextX !in 0 until COLUMNS) {
                val side = if (nextX < 0) Side.LEFT else Side.RIGHT
                if (SideWindow(side, at.y) in level.sideWindows) {
                    val wallX = if (side == Side.LEFT) -0.6f else COLUMNS - 0.4f
                    return Roll(spots, Exit.WINDOW, wallX, at.y - 0.3f)
                }
                dx = -dx
                nextX = at.x + dx
            }
            val nextY = at.y - 1
            if (nextY < 0) {
                val exit = if (at.x in level.topWindows) Exit.WINDOW else Exit.FOUR
                return Roll(spots, exit, at.x + dx * 0.3f, -0.7f)
            }
            at = Spot(nextX, nextY)
        }
    }

    fun covers(placement: Placement, spot: Spot): Boolean {
        val reach = if (placement.kid == Kid.PINKY) 1 else 0
        return placement.spot.y == spot.y && abs(placement.spot.x - spot.x) <= reach
    }

    /** Null when [kid] may stand on [spot]. */
    fun blocked(level: Level, kid: Kid, spot: Spot): Blocked? = when {
        spot.y >= ROWS - 2 && spot.x in 1..3 -> Blocked.TOO_CLOSE
        spot in level.scooters -> Blocked.SCOOTER
        spot in level.drains && kid != Kid.CHHOTU -> Blocked.DRAIN
        else -> null
    }

    fun deliver(level: Level, ball: Ball, placed: Collection<Placement>): Delivery {
        val roll = roll(level, ball)
        val index = roll.spots.indexOfFirst { spot -> placed.any { covers(it, spot) } }
        val result = when {
            index < 0 && roll.exit == Exit.WINDOW -> Result.WINDOW
            index < 0 -> Result.FOUR
            index == 0 && ball is Ball.Air -> Result.OUT
            else -> Result.STOPPED
        }
        return Delivery(roll, index.takeIf { it >= 0 }, result)
    }

    /** One four is forgiven, but only in overs with 3 or more balls. */
    fun foursAllowed(level: Level): Int = if (level.balls.size > 2) 1 else 0

    fun verdict(level: Level, results: List<Result>): Verdict {
        val broken = results.indexOf(Result.WINDOW)
        if (broken >= 0) return Verdict.WindowBroken(ball = broken + 1)
        val fours = results.count { it == Result.FOUR }
        if (fours > foursAllowed(level)) return Verdict.TooManyFours(fours)
        val catches = results.count { it == Result.OUT }
        val rating = when {
            fours > 0 -> 1
            catches >= level.catches -> 3
            else -> 2
        }
        return Verdict.Won(rating, catches)
    }
}

sealed interface Verdict {
    data class Won(val rating: Int, val catches: Int) : Verdict
    data class WindowBroken(val ball: Int) : Verdict
    data class TooManyFours(val count: Int) : Verdict
}
