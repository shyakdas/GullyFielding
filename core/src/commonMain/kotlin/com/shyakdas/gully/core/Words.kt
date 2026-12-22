package com.shyakdas.gully.core

/** All the words the game says. Keep them here so another language is one file away. */
object Words {

    val story = listOf(
        "Night has come. The street lights are on, and the whole gully is out to play.",
        "There is one bat, one tennis ball, and never enough fielders.",
        "Every ball shows you where it will go. Put a friend in its way.",
        "If the ball is in the air, stand where it lands. That is a catch!",
        "But be careful. That window belongs to Sharma uncle.",
        "Stop every ball, save the window, and win the over. Let’s play!",
    )

    const val STORY_INTRO = "Hear how one over is played in our gully."
    const val PLACE_FIRST = "Place every friend first."
    const val MOVE_THEM = "Tap a friend on the field to move them."

    fun note(note: Note, level: Level): String = when (note) {
        Note.Tip -> level.tip
        Note.Ready -> "Everyone is ready. Bowl!"
        Note.PickFirst -> "Tap a friend below first."
        is Note.Skill -> note.kid.skill
        is Note.PickedUp -> "${note.kid.displayName} is ready to move."
        is Note.Taken -> "${note.kid.displayName} is already standing there."
        is Note.No -> when (note.why) {
            Blocked.TOO_CLOSE -> "Too close to the bat."
            Blocked.SCOOTER -> "A scooter is parked there."
            Blocked.DRAIN -> "Only Chhotu can stand on the drain."
        }
    }

    fun result(result: Result): String = when (result) {
        Result.OUT -> "Out! What a catch."
        Result.STOPPED -> "Stopped."
        Result.FOUR -> "Four! It got away."
        Result.WINDOW -> "Crash! The window!"
    }
}
