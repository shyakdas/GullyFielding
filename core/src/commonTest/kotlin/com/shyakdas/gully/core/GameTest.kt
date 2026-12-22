package com.shyakdas.gully.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameTest {

    private class Memory : KeyValue {
        val map = mutableMapOf<String, String>()
        override fun read(key: String) = map[key]
        override fun write(key: String, value: String) { map[key] = value }
    }

    private class Recorder : Sound {
        val heard = mutableListOf<Any>()
        override fun play(effect: Effect) { heard += effect }
        override suspend fun speak(voice: Voice): Boolean { heard += voice; return true }
    }

    private class FakeCloud(var online: Map<Int, Int> = emptyMap(), var reachable: Boolean = true) : Cloud {
        override val canSignIn = true
        var loves = 0
        override suspend fun signIn(): SignIn = if (reachable) SignIn.Done(online) else SignIn.Failed
        override suspend fun load() = online.takeIf { reachable }
        override suspend fun save(best: Map<Int, Int>) { if (reachable) online = best }
        override suspend fun sendLove(): Boolean { if (reachable) loves++; return reachable }
    }

    private class FakeAds(val result: AdResult) : HintAds {
        override val available = true
        override suspend fun show() = result
    }

    private val disk = Memory()
    private val sound = Recorder()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private fun game(cloud: Cloud = OfflineCloud, ads: HintAds = NoAds) =
        Game(CoroutineScope(UnconfinedTestDispatcher()), ProgressStore(disk), sound, cloud, ads, pause = {})

    private fun Game.setAnswer() {
        val level = state.value.level
        for (p in level.answer) dropKid(level.kids.indexOf(p.kid), p.spot)
    }

    private fun Game.winLevel() {
        setAnswer()
        bowl()
    }

    @Test
    fun aNewPlayerCanFinishTheWholeGame() = runTest {
        val game = game(FakeCloud())
        game.openPlay()
        assertEquals(Screen.STORY, game.state.value.screen)
        game.storyNext()
        assertEquals(5, game.state.value.storyPage)
        game.storyNext()
        for (n in 1..Levels.count) {
            assertEquals(n, game.state.value.level.number)
            game.winLevel()
            val won = assertIs<Verdict.Won>(game.state.value.verdict)
            assertEquals(3, won.rating)
            game.nextLevel()
            assertEquals(if (n == 3) Sheet.SAVE else if (n == 10) Sheet.SOON else null, game.state.value.sheet, "after level $n")
            if (n == 3) game.closeSheet()
        }
        assertEquals(30, game.state.value.progress.total)
        assertEquals(30, game().state.value.progress.total, "it is still there after a restart")
        assertEquals(Voice.entries.toList(), sound.heard.filterIsInstance<Voice>())
    }

    @Test
    fun levelsOpenOneByOne() = runTest {
        val game = game()
        game.start(4)
        assertEquals(Screen.HOME, game.state.value.screen)
        game.start(1)
        game.winLevel()
        assertTrue(game.state.value.progress.isOpen(2))
        assertFalse(game.state.value.progress.isOpen(3))
    }

    @Test
    fun bowlingNeedsEveryone() = runTest {
        val game = game()
        game.start(1)
        game.bowl()
        assertEquals(Words.PLACE_FIRST, game.state.value.message)
        assertFalse(game.state.value.bowling)
    }

    @Test
    fun losingKeepsTheFieldSoItCanBeFixed() = runTest {
        val game = game()
        game.start(1)
        game.dropKid(0, Spot(0, 6))
        game.bowl()
        assertNotNull(game.state.value.verdict)
        assertFalse(game.state.value.verdict is Verdict.Won)
        game.moveFielders()
        assertNull(game.state.value.verdict)
        assertEquals(Spot(0, 6), game.state.value.match.spots[0])
        assertTrue(game.state.value.progress.best.isEmpty())
    }

    @Test
    fun aWorseScoreNeverReplacesABetterOne() {
        assertEquals(mapOf(1 to 3, 2 to 2), Progress(best = mapOf(1 to 3)).won(1, 1).won(2, 2).best)
    }

    @Test
    fun signingInMergesThePhoneAndTheCloud() = runTest {
        val cloud = FakeCloud(online = mapOf(1 to 1, 2 to 3))
        val game = game(cloud)
        game.start(1)
        game.winLevel()
        game.signIn()
        assertEquals(mapOf(1 to 3, 2 to 3), game.state.value.progress.best)
        assertEquals(mapOf(1 to 3, 2 to 3), cloud.online)
        assertTrue(game.state.value.progress.signedIn)
    }

    @Test
    fun aFailedSignInChangesNothing() = runTest {
        val game = game(FakeCloud(reachable = false))
        game.signIn()
        assertTrue(game.state.value.signInFailed)
        assertFalse(game.state.value.progress.signedIn)
        assertFalse(game.state.value.busy)
    }

    @Test
    fun loveIsSentOnceAndRetriedAfterBeingOffline() = runTest {
        val cloud = FakeCloud(reachable = false)
        val game = game(cloud)
        game.sendLove()
        assertTrue(game.state.value.progress.loveSent)
        assertFalse(game.state.value.progress.loveDelivered)
        cloud.reachable = true
        val later = game(cloud)
        assertTrue(later.state.value.progress.loveDelivered)
        later.sendLove()
        game(cloud)
        assertEquals(1, cloud.loves)
    }

    @Test
    fun hintSpotNeedsTheAdUnlessThereIsNone() = runTest {
        fun shown(ads: HintAds) = game(ads = ads).run { start(1); openHint(); showHintSpot(); state.value.hintSpotShown }
        assertTrue(shown(FakeAds(AdResult.REWARDED)))
        assertFalse(shown(FakeAds(AdResult.CLOSED_EARLY)))
        assertTrue(shown(FakeAds(AdResult.NO_AD)))
        assertTrue(shown(NoAds))
    }

    @Test
    fun mutedMeansSilent() = runTest {
        val game = game()
        game.toggleSound()
        game.openPlay()
        game.storyNext()
        assertEquals(5, game.state.value.storyPage, "the story still plays with captions")
        game.finishStory()
        game.winLevel()
        assertEquals(emptyList(), sound.heard)
        assertTrue(game().state.value.progress.muted)
    }

    @Test
    fun damagedSaveDoesNotCrash() {
        disk.map["best"] = "1:3,x,2:,99:3,3:9,4:2"
        assertEquals(mapOf(1 to 3, 4 to 2), ProgressStore(disk).load().best)
    }

    @Test
    fun theBallStartsAtTheBatAndEndsWhereItIsStopped() {
        for (level in Levels.all) for (ball in level.balls) {
            val delivery = Rules.deliver(level, ball, level.answer)
            val flight = Flight.of(0, ball, delivery)
            assertEquals(Flight.START_X, flight.at(0).x)
            val end = flight.at(Flight.BAT_MS + flight.travelMs)
            val spot = delivery.roll.spots[delivery.stoppedAt!!]
            assertEquals(spot, Spot(end.x.toInt(), end.y.toInt()))
            for (ms in 0..(Flight.BAT_MS + flight.travelMs)) flight.at(ms).let { assertTrue(it.x in -0.7f..4.7f && it.y in -0.8f..6f) }
        }
    }
}
