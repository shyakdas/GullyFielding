package com.shyakdas.gully.core

/** Setting the field for one over. Immutable: every action returns the next state. */
data class Match(
    val level: Level,
    /** Same order as [Level.kids]. Null means still waiting. */
    val spots: List<Spot?> = List(level.kids.size) { null },
    val selected: Int? = 0,
    val note: Note = Note.Tip,
) {
    val placed: List<Placement>
        get() = spots.mapIndexedNotNull { i, spot -> spot?.let { Placement(level.kids[i], it) } }

    val ready: Boolean get() = spots.none { it == null }

    fun kidAt(spot: Spot): Int? = spots.indexOf(spot).takeIf { it >= 0 }

    /** Picks a kid from the tray, taking them off the field if needed. */
    fun select(index: Int): Match =
        copy(spots = spots.with(index, null), selected = index, note = Note.Skill(level.kids[index]))

    /** Tapping a kid picks them up. Tapping a free spot puts the selected kid there. */
    fun tap(spot: Spot): Match {
        kidAt(spot)?.let { return copy(spots = spots.with(it, null), selected = it, note = Note.PickedUp(level.kids[it])) }
        val index = selected ?: return copy(note = Note.PickFirst)
        return place(index, spot)
    }

    /** Used by tap and by drag and drop. A blocked or busy spot leaves the field unchanged. */
    fun place(index: Int, spot: Spot): Match {
        if (spot.x !in 0 until COLUMNS || spot.y !in 0 until ROWS) return this
        Rules.blocked(level, level.kids[index], spot)?.let { return copy(selected = index, note = Note.No(it)) }
        val holder = kidAt(spot)
        if (holder != null && holder != index) return copy(selected = index, note = Note.Taken(level.kids[holder]))
        val next = spots.with(index, spot)
        val waiting = next.indexOfFirst { it == null }
        return copy(
            spots = next,
            selected = waiting.takeIf { it >= 0 },
            note = if (waiting < 0) Note.Ready else Note.Skill(level.kids[waiting]),
        )
    }

    fun deliveries(): List<Delivery> = level.balls.map { Rules.deliver(level, it, placed) }

    private fun List<Spot?>.with(index: Int, value: Spot?) = mapIndexed { i, old -> if (i == index) value else old }
}

sealed interface Note {
    val isWarning: Boolean get() = false

    data object Tip : Note
    data object Ready : Note
    data object PickFirst : Note { override val isWarning get() = true }
    data class Skill(val kid: Kid) : Note
    data class PickedUp(val kid: Kid) : Note
    data class Taken(val kid: Kid) : Note { override val isWarning get() = true }
    data class No(val why: Blocked) : Note { override val isWarning get() = true }
}
