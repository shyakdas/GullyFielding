package com.shyakdas.gully.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MatchTest {

    private val level = Levels.number(9) // Bunty, Raju, Chhotu, and a drain

    @Test
    fun placingMovesOnToTheNextKidUntilReady() {
        var m = Match(level)
        for (kid in level.kids) {
            assertFalse(m.ready)
            assertEquals(level.kids.indexOf(kid), m.selected)
            m = m.tap(level.answer.first { it.kid == kid }.spot)
        }
        assertTrue(m.ready)
        assertEquals(Note.Ready, m.note)
        assertEquals(Verdict.Won(3, level.catches), Rules.verdict(level, m.deliveries().map { it.result }))
    }

    @Test
    fun tappingAKidPicksThemUp() {
        val spot = level.answer.first { it.kid == Kid.BUNTY }.spot
        val m = Match(level).tap(spot).tap(spot)
        assertEquals(0, m.selected)
        assertTrue(m.placed.isEmpty())
    }

    @Test
    fun drainRefusesBuntyButTakesChhotu() {
        val drain = level.drains.first()
        val refused = Match(level).place(0, drain)
        assertEquals(Note.No(Blocked.DRAIN), refused.note)
        assertTrue(refused.placed.isEmpty())
        assertEquals(1, Match(level).place(2, drain).placed.size)
    }

    @Test
    fun twoKidsCannotShareASpot() {
        val m = Match(level).place(0, Spot(0, 1)).place(1, Spot(0, 1))
        assertEquals(1, m.placed.size)
        assertEquals(Note.Taken(Kid.BUNTY), m.note)
    }

    @Test
    fun aRefusedMoveKeepsTheKidWhereTheyWere() {
        val m = Match(level).place(0, Spot(0, 1)).place(0, level.drains.first())
        assertEquals(listOf(Placement(Kid.BUNTY, Spot(0, 1))), m.placed)
    }
}
