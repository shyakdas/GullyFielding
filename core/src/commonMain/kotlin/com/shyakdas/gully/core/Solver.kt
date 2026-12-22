package com.shyakdas.gully.core

/** Finds every setup that stops all the balls. Used by the tests, and useful when making new levels. */
object Solver {

    data class Answer(val placed: Set<Placement>, val catches: Int)

    fun solve(level: Level): List<Answer> {
        val rolls = level.balls.map { Rules.roll(level, it) }
        val field = buildList { for (y in 0 until ROWS) for (x in 0 until COLUMNS) add(Spot(x, y)) }
        // Bunty and Raju play the same, so swapping them is not a new answer.
        val roles = level.kids.map { if (it == Kid.RAJU) Kid.BUNTY else it }
        val options = roles.map { kid ->
            field.filter { spot ->
                Rules.blocked(level, kid, spot) == null &&
                    rolls.any { roll -> roll.spots.any { Rules.covers(Placement(kid, spot), it) } }
            }
        }
        val found = linkedMapOf<Set<Placement>, Answer>()
        fun place(index: Int, placed: List<Placement>) {
            if (index == roles.size) {
                val results = level.balls.map { Rules.deliver(level, it, placed).result }
                if (results.all { it == Result.STOPPED || it == Result.OUT }) {
                    val key = placed.toSet()
                    found[key] = Answer(key, results.count { it == Result.OUT })
                }
                return
            }
            for (spot in options[index]) {
                if (placed.none { it.spot == spot }) place(index + 1, placed + Placement(roles[index], spot))
            }
        }
        place(0, emptyList())
        return found.values.toList()
    }
}
