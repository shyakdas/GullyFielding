package com.shyakdas.gully.core

/** The gully is 5 spots wide and 7 long. (0, 0) is the far left; the batter stands at the near end. */
const val COLUMNS = 5
const val ROWS = 7

data class Spot(val x: Int, val y: Int)

val BATTER = Spot(2, 6)

enum class Kid(val displayName: String, val skill: String) {
    BUNTY("Bunty", "Bunty stops the ball on his own spot."),
    RAJU("Raju", "Raju stops the ball on his own spot."),
    PINKY("Pinky", "Pinky also covers the spots on her left and right."),
    CHHOTU("Chhotu", "Chhotu can stand on the drain."),
}

sealed interface Ball {
    /** -1 goes left, 0 straight, 1 right, for each spot up the gully. */
    val dx: Int

    data class Ground(override val dx: Int) : Ball

    /** Flies over everyone and first touches the ground at [land]. */
    data class Air(val land: Spot, override val dx: Int) : Ball
}

enum class Side { LEFT, RIGHT }

data class SideWindow(val side: Side, val row: Int)

data class Placement(val kid: Kid, val spot: Spot)

data class Level(
    val id: String,
    val number: Int,
    val title: String,
    val tip: String,
    val hint: String,
    val balls: List<Ball>,
    val kids: List<Kid>,
    val scooters: Set<Spot> = emptySet(),
    val drains: Set<Spot> = emptySet(),
    /** Columns at the top edge that hold a window. */
    val topWindows: Set<Int> = emptySet(),
    val sideWindows: Set<SideWindow> = emptySet(),
    /** The most catches possible while stopping every ball. */
    val catches: Int,
    /** One perfect setup, used by the hint. */
    val answer: List<Placement>,
) {
    val airBalls: Int get() = balls.count { it is Ball.Air }
}
