package com.shyakdas.gully.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RulesTest {

    private fun level(
        balls: List<Ball>,
        kids: List<Kid> = listOf(Kid.BUNTY),
        drains: Set<Spot> = emptySet(),
        scooters: Set<Spot> = emptySet(),
        topWindows: Set<Int> = emptySet(),
        sideWindows: Set<SideWindow> = emptySet(),
        catches: Int = 0,
    ) = Level("t", 1, "t", "", "", balls, kids, scooters, drains, topWindows, sideWindows, catches, emptyList())

    @Test
    fun groundBallBouncesOffTheSideWall() {
        val l = level(listOf(Ball.Ground(1)))
        val roll = Rules.roll(l, l.balls[0])
        assertEquals(listOf(Spot(3, 5), Spot(4, 4), Spot(3, 3), Spot(2, 2), Spot(1, 1), Spot(0, 0)), roll.spots)
        assertEquals(Exit.FOUR, roll.exit)
    }

    @Test
    fun sideWindowBreaksInsteadOfBouncing() {
        val l = level(listOf(Ball.Ground(1)), sideWindows = setOf(SideWindow(Side.RIGHT, 4)))
        val roll = Rules.roll(l, l.balls[0])
        assertEquals(Spot(4, 4), roll.spots.last())
        assertEquals(Exit.WINDOW, roll.exit)
    }

    @Test
    fun topWindowBreaks() {
        val l = level(listOf(Ball.Ground(0)), topWindows = setOf(2))
        assertEquals(Result.WINDOW, Rules.deliver(l, l.balls[0], emptyList()).result)
    }

    @Test
    fun airBallIsOutOnlyWhereItLands() {
        val l = level(listOf(Ball.Air(Spot(2, 3), 0)))
        fun at(s: Spot) = Rules.deliver(l, l.balls[0], listOf(Placement(Kid.BUNTY, s))).result
        assertEquals(Result.OUT, at(Spot(2, 3)))
        assertEquals(Result.STOPPED, at(Spot(2, 1)))
        assertEquals(Result.FOUR, at(Spot(2, 4)), "it flies over a kid standing before the landing spot")
    }

    @Test
    fun pinkyReachesOneSpotEachSide() {
        val p = Placement(Kid.PINKY, Spot(2, 2))
        assertEquals(listOf(1, 2, 3), (0 until COLUMNS).filter { Rules.covers(p, Spot(it, 2)) })
        assertEquals(false, Rules.covers(p, Spot(2, 3)))
    }

    @Test
    fun blockedSpots() {
        val l = level(listOf(Ball.Ground(0)), drains = setOf(Spot(1, 1)), scooters = setOf(Spot(0, 0)))
        assertEquals(Blocked.TOO_CLOSE, Rules.blocked(l, Kid.BUNTY, Spot(2, 5)))
        assertEquals(Blocked.SCOOTER, Rules.blocked(l, Kid.CHHOTU, Spot(0, 0)))
        assertEquals(Blocked.DRAIN, Rules.blocked(l, Kid.PINKY, Spot(1, 1)))
        assertNull(Rules.blocked(l, Kid.CHHOTU, Spot(1, 1)))
        assertNull(Rules.blocked(l, Kid.BUNTY, Spot(0, 6)))
    }

    @Test
    fun verdicts() {
        val three = level(List(3) { Ball.Ground(0) }, catches = 1)
        val two = level(List(2) { Ball.Ground(0) })
        assertEquals(Verdict.Won(3, 1), Rules.verdict(three, listOf(Result.OUT, Result.STOPPED, Result.STOPPED)))
        assertEquals(Verdict.Won(2, 0), Rules.verdict(three, List(3) { Result.STOPPED }))
        assertEquals(Verdict.Won(1, 1), Rules.verdict(three, listOf(Result.OUT, Result.FOUR, Result.STOPPED)))
        assertEquals(Verdict.TooManyFours(2), Rules.verdict(three, listOf(Result.FOUR, Result.FOUR, Result.STOPPED)))
        assertEquals(Verdict.TooManyFours(1), Rules.verdict(two, listOf(Result.FOUR, Result.STOPPED)))
        assertEquals(Verdict.WindowBroken(2), Rules.verdict(three, listOf(Result.FOUR, Result.WINDOW)))
    }
}
