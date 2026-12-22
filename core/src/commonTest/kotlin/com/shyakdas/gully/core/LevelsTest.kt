package com.shyakdas.gully.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LevelsTest {

    /** Same numbers as the design's rules board. */
    private val waysToWin = listOf(5, 1, 4, 7, 3, 2, 5, 3, 2, 4)

    @Test
    fun everyLevelHasTheDesignedNumberOfAnswers() {
        assertEquals(waysToWin, Levels.all.map { Solver.solve(it).size })
    }

    @Test
    fun threeBallRatingIsAlwaysPossible() {
        for (level in Levels.all) assertEquals(level.catches, Solver.solve(level).maxOf { it.catches }, level.title)
    }

    @Test
    fun hintAnswerIsLegalAndPerfect() {
        for (level in Levels.all) {
            assertEquals(level.kids.sorted(), level.answer.map { it.kid }.sorted(), level.title)
            for (p in level.answer) assertNull(Rules.blocked(level, p.kid, p.spot), "${level.title}: $p")
            val results = level.balls.map { Rules.deliver(level, it, level.answer).result }
            assertEquals(Verdict.Won(3, level.catches), Rules.verdict(level, results), level.title)
        }
    }

    @Test
    fun levelNineNeedsChhotuOnTheDrain() {
        val level = Levels.number(9)
        assertTrue(Solver.solve(level).all { a -> a.placed.any { it.kid == Kid.CHHOTU && it.spot in level.drains } })
    }

    @Test
    fun levelNumbersAndIdsAreInOrder() {
        assertEquals((1..10).toList(), Levels.all.map { it.number })
        assertEquals(Levels.count, Levels.all.map { it.id }.toSet().size)
    }
}
