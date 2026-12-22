package com.shyakdas.gully.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Screen { HOME, STORY, MAP, PLAY }

/** Opens on top of a screen and goes back to it. */
enum class Sheet { HINT, SAVE, SOON }

data class Burst(val id: Int, val result: Result)

data class GameState(
    val progress: Progress = Progress(),
    val screen: Screen = Screen.HOME,
    val sheet: Sheet? = null,
    val match: Match = Match(Levels.number(1)),
    val message: String = "",
    val warning: Boolean = false,
    /** The ball whose path is lit up. */
    val lit: Int? = null,
    val bowling: Boolean = false,
    val flight: Flight? = null,
    val results: List<Result> = emptyList(),
    val burst: Burst? = null,
    val verdict: Verdict? = null,
    /** -1 is the page before the story starts. */
    val storyPage: Int = -1,
    val hintSpotShown: Boolean = false,
    val busy: Boolean = false,
    val signInFailed: Boolean = false,
    val canSignIn: Boolean = false,
    val hasAds: Boolean = false,
) {
    val level: Level get() = match.level
    val isLastLevel: Boolean get() = level.number == Levels.count
}

/** The whole game without any drawing. Call it from the main thread. */
class Game(
    private val scope: CoroutineScope,
    private val store: ProgressStore,
    private val sound: Sound,
    private val cloud: Cloud = OfflineCloud,
    private val ads: HintAds = NoAds,
    private val pause: suspend (Long) -> Unit = { delay(it) },
) {
    private val _state = MutableStateFlow(
        GameState(progress = store.load(), canSignIn = cloud.canSignIn, hasAds = ads.available),
    )
    val state: StateFlow<GameState> = _state.asStateFlow()
    private val now: GameState get() = _state.value

    private var over: Job? = null
    private var voice: Job? = null
    private var nextId = 0

    init {
        if (now.progress.signedIn) scope.launch { cloud.load()?.let { mergeFromCloud(it) } }
        if (now.progress.loveSent && !now.progress.loveDelivered) deliverLove()
    }

    // Getting around

    fun openPlay() {
        if (now.progress.best.isEmpty()) openStory() else openMap()
    }

    fun openStory() {
        halt()
        _state.update { it.copy(screen = Screen.STORY, sheet = null, storyPage = -1) }
    }

    fun openMap() = leaveTo(Screen.MAP)

    fun openHome() = leaveTo(Screen.HOME)

    fun openSave() = _state.update { it.copy(sheet = Sheet.SAVE, signInFailed = false) }

    fun openSoon() = _state.update { it.copy(sheet = Sheet.SOON) }

    fun closeSheet() = _state.update { it.copy(sheet = null) }

    fun back() {
        when {
            now.busy -> Unit
            now.sheet != null -> closeSheet()
            now.screen == Screen.PLAY -> openMap()
            else -> openHome()
        }
    }

    /** The app went to the background. */
    fun quiet() {
        voice?.cancel()
    }

    private fun leaveTo(screen: Screen) {
        halt()
        _state.update { it.fresh(it.level.number).copy(screen = screen, sheet = null) }
    }

    private fun halt() {
        over?.cancel()
        voice?.cancel()
    }

    // Story

    fun storyNext() {
        if (now.storyPage >= Words.story.lastIndex) finishStory() else tellFrom(now.storyPage + 1)
    }

    fun finishStory() = start(1)

    private fun tellFrom(first: Int) {
        voice?.cancel()
        _state.update { it.copy(storyPage = first) }
        voice = scope.launch {
            for (page in first..Words.story.lastIndex) {
                _state.update { it.copy(storyPage = page) }
                val spoken = !now.progress.muted && sound.speak(Voice.entries[page])
                // With no voice, leave enough time to read the line.
                pause(if (spoken) 700 else 1500 + Words.story[page].length * 45L)
            }
        }
    }

    // Setting the field

    fun start(number: Int) {
        if (!now.progress.isOpen(number)) return
        halt()
        _state.update { it.fresh(number).copy(screen = Screen.PLAY, sheet = null) }
        if (number == 1) say(Voice.LESSON_1)
    }

    fun selectKid(index: Int) = edit { it.select(index) }

    fun tapSpot(spot: Spot) = edit { it.tap(spot) }

    fun dropKid(index: Int, spot: Spot) = edit { it.place(index, spot) }

    private fun edit(change: (Match) -> Match) {
        if (now.bowling || now.verdict != null) return
        val before = now.match
        val after = change(before)
        _state.update {
            it.copy(match = after, message = Words.note(after.note, after.level), warning = after.note.isWarning, results = emptyList())
        }
        when {
            after.note.isWarning -> play(Effect.NO)
            after.placed.size > before.placed.size || (after.placed != before.placed && after.placed.size == before.placed.size) -> {
                play(Effect.PLACE)
                if (after.ready && !before.ready && after.level.number == 1) say(Voice.LESSON_2)
            }
        }
    }

    /** Lights up one ball's path, or all of them again. */
    fun lightBall(index: Int) {
        if (!now.bowling) _state.update { it.copy(lit = if (it.lit == index) null else index) }
    }

    // Bowling the over

    fun bowl() {
        if (now.bowling || now.verdict != null) return
        if (!now.match.ready) {
            play(Effect.NO)
            _state.update { it.copy(message = Words.PLACE_FIRST, warning = true) }
            return
        }
        val match = now.match
        _state.update { it.copy(bowling = true, results = emptyList(), warning = false) }
        over = scope.launch {
            val results = mutableListOf<Result>()
            for ((index, delivery) in match.deliveries().withIndex()) {
                val flight = Flight.of(nextId++, match.level.balls[index], delivery)
                _state.update { it.copy(lit = index, burst = null, flight = flight, message = "Ball ${index + 1}", warning = false) }
                pause(Flight.BAT_MS)
                play(Effect.BAT)
                pause(flight.travelMs)
                val result = delivery.result
                results += result
                play(result.effect)
                val lost = result == Result.FOUR || result == Result.WINDOW
                _state.update {
                    it.copy(
                        burst = Burst(nextId++, result),
                        results = results.toList(),
                        message = Words.result(result),
                        warning = lost,
                    )
                }
                pause(if (result == Result.STOPPED) 620 else 880)
                if (result == Result.WINDOW) break
            }
            finish(match.level, results)
        }
    }

    private fun finish(level: Level, results: List<Result>) {
        val verdict = Rules.verdict(level, results)
        _state.update { it.copy(bowling = false, burst = null, flight = null, lit = null, verdict = verdict) }
        if (verdict !is Verdict.Won) return
        play(Effect.WIN)
        remember { it.won(level.number, verdict.rating) }
        if (now.progress.signedIn) scope.launch { cloud.save(now.progress.best) }
        if (level.number == 1) say(Voice.LESSON_3)
    }

    fun moveFielders() =
        _state.update { it.copy(verdict = null, results = emptyList(), lit = null, message = Words.MOVE_THEM, warning = false) }

    fun playAgain() = start(now.level.number)

    fun nextLevel() {
        if (now.isLastLevel) {
            openMap()
            openSoon()
            return
        }
        val askToSave = now.level.number >= ASK_AFTER_LEVEL && now.canSignIn && !now.progress.signedIn && !now.progress.askedToSave
        start(now.level.number + 1)
        if (askToSave) {
            remember { it.copy(askedToSave = true) }
            openSave()
        }
    }

    // Hint

    fun openHint() {
        if (now.bowling) return
        _state.update { it.copy(sheet = Sheet.HINT, verdict = null, results = emptyList(), lit = null, hintSpotShown = false) }
    }

    fun showHintSpot() {
        if (now.busy) return
        _state.update { it.copy(busy = true) }
        voice?.cancel()
        scope.launch {
            // If there is no ad to show, the hint is free. Never punish the player for our problem.
            val result = if (now.hasAds) ads.show() else AdResult.NO_AD
            _state.update { it.copy(busy = false, hintSpotShown = result != AdResult.CLOSED_EARLY) }
        }
    }

    // Saving online and love

    fun signIn() {
        if (now.busy) return
        _state.update { it.copy(busy = true, signInFailed = false) }
        scope.launch {
            val result = cloud.signIn()
            if (result is SignIn.Done) {
                remember { it.withBest(result.best).copy(signedIn = true) }
                cloud.save(now.progress.best)
            }
            _state.update { it.copy(busy = false, signInFailed = result is SignIn.Failed) }
        }
    }

    fun sendLove() {
        if (now.progress.loveSent) return
        remember { it.copy(loveSent = true) }
        deliverLove()
    }

    private fun deliverLove() {
        scope.launch { if (cloud.sendLove()) remember { it.copy(loveDelivered = true) } }
    }

    private suspend fun mergeFromCloud(best: Map<Int, Int>) {
        remember { it.withBest(best) }
        if (now.progress.best != best) cloud.save(now.progress.best)
    }

    private fun remember(change: (Progress) -> Progress) {
        _state.update { it.copy(progress = change(it.progress)) }
        store.save(now.progress)
    }

    // Sound

    fun toggleSound() {
        remember { it.copy(muted = !it.muted) }
        when {
            now.screen == Screen.STORY && now.storyPage >= 0 -> tellFrom(now.storyPage)
            now.progress.muted -> voice?.cancel()
        }
    }

    private fun play(effect: Effect) {
        if (!now.progress.muted) sound.play(effect)
    }

    private fun say(line: Voice) {
        voice?.cancel()
        if (!now.progress.muted) voice = scope.launch { sound.speak(line) }
    }

    private fun GameState.fresh(number: Int): GameState {
        val level = Levels.number(number)
        return copy(
            match = Match(level), message = level.tip, warning = false, lit = null, bowling = false, flight = null,
            results = emptyList(), burst = null, verdict = null, hintSpotShown = false,
        )
    }

    private val Result.effect: Effect
        get() = when (this) {
            Result.STOPPED -> Effect.STOP
            Result.OUT -> Effect.OUT
            Result.FOUR -> Effect.FOUR
            Result.WINDOW -> Effect.WINDOW
        }

    companion object {
        const val ASK_AFTER_LEVEL = 3
    }
}
