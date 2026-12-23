package com.mtgswiss.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h1600dp")
class RoundScreenTest {
    @get:Rule val compose = createComposeRule()

    private lateinit var vm: EventViewModel

    private fun start(names: List<String>) {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        File(app.filesDir, "current_event.json").delete()
        vm = EventViewModel(app)
        names.forEach(vm::addName)
        vm.goToSeating()
        vm.startEvent()
        compose.setContent { App(vm) }
    }

    @Before fun clean() {}

    @Test
    fun savingOneResultKeepsWhatIsTypedIntoTheOthers() {
        start(listOf("Ann", "Bo", "Cy", "Di", "Ed", "Flo", "Gus", "Hal"))
        // Table 1 is Ann vs Ed, table 2 is Bo vs Flo. Each card has three "More" buttons.
        val more = compose.onAllNodesWithContentDescription("More")
        more[3].performClick(); more[3].performClick() // Bo 2
        more[0].performClick(); more[0].performClick() // Ann 2
        compose.onNodeWithText("Save · Bo wins 2–0").assertIsDisplayed()
        compose.onNodeWithText("Save · Ann wins 2–0").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Save · Bo wins 2–0").assertIsDisplayed()
        val r1 = vm.state.value.tournament!!.rounds[0]
        assertEquals(1, r1.pairings.count { it.result != null })
    }

    @Test
    fun oddCountShowsTheBye() {
        start(listOf("Ann", "Bo", "Cy", "Di", "Ed", "Flo", "Gus"))
        compose.onNodeWithText("Gus").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Bye").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun droppedPlayerIsLeftOutOfTheNextRound() {
        start(listOf("Ann", "Bo", "Cy", "Di", "Ed", "Flo", "Gus", "Hal"))
        assertEquals(null, vm.drop("s5"))
        val t0 = vm.state.value.tournament!!
        t0.rounds[0].pairings.forEach { vm.report(1, it.playerOneId, com.mtgswiss.engine.MatchResult(2, 0)) }
        vm.pairNextRound()
        val r2 = vm.state.value.tournament!!.rounds[1]
        assertTrue(r2.pairings.none { it.playerOneId == "s5" || it.playerTwoId == "s5" })
        assertTrue(r2.pairings.any { it.isBye })
    }
}
