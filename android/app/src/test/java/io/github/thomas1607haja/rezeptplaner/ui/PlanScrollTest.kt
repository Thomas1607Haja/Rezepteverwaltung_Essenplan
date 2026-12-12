package io.github.thomas1607haja.rezeptplaner.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.thomas1607haja.rezeptplaner.RezeptplanerApplication
import io.github.thomas1607haja.rezeptplaner.api.MealPlanEntry
import io.github.thomas1607haja.rezeptplaner.data.Snapshot
import io.github.thomas1607haja.rezeptplaner.ui.plan.MealPlanScreen
import io.github.thomas1607haja.rezeptplaner.ui.theme.RezeptplanerTheme
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Scrollposition des Essensplans: Beim ersten Anzeigen steht heute oben.
 * Kommt man aus der Rezeptauswahl oder der Kochansicht zurück, bleibt die
 * Liste, wo sie war – sonst müsste man beim Einplanen weit im Voraus nach
 * jedem Gericht wieder hinunterscrollen.
 *
 * Die Rückkehr wird mit [StateRestorationTester] nachgestellt: Der Bildschirm
 * wird abgebaut und aus dem gesicherten Zustand neu aufgebaut, so wie es die
 * Navigation beim Zurückgehen macht.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "de-w411dp-h891dp-xxhdpi")
class PlanScrollTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    // Plan vom 10.10. bis 20.11. (heute + 4 Wochen): heute hat Index 14,
    // der 9.11. Index 30 und liegt damit weit unterhalb des ersten Bildschirms.
    private val snapshot = Snapshot(
        serverTime = "2026-10-24T12:00:00Z",
        today = "2026-10-24",
        planFrom = "2026-10-10",
        entries = listOf(MealPlanEntry(1, "2026-10-24", servings = 4, note = "Grillen")),
    )
    private val todayLabel get() = dayLabel("2026-10-24")
    private val laterLabel get() = dayLabel("2026-11-09")

    private fun save(s: Snapshot) {
        val app = compose.activity.application as RezeptplanerApplication
        runBlocking { app.localStore.save(s) }
    }

    @Before
    fun seed() = save(snapshot)

    private fun showPlan(): StateRestorationTester {
        val tester = StateRestorationTester(compose)
        tester.setContent { RezeptplanerTheme { MealPlanScreen(onOpenRecipe = { _, _ -> }, onAdd = {}, onReplace = {}) } }
        return tester
    }

    private fun scrollToLaterDay() {
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(30)
        compose.onNodeWithText(laterLabel).assertIsDisplayed()
        compose.onNodeWithText(todayLabel).assertDoesNotExist()
    }

    @Test
    fun startsAtToday() {
        showPlan()
        compose.onNodeWithText(todayLabel).assertIsDisplayed()
        // Die Tage davor liegen oberhalb des sichtbaren Bereichs.
        compose.onNodeWithText(dayLabel("2026-10-10")).assertDoesNotExist()
    }

    @Test
    fun keepsPositionWhenComingBack() {
        val tester = showPlan()
        scrollToLaterDay()
        tester.emulateSavedInstanceStateRestore()
        compose.onNodeWithText(laterLabel).assertIsDisplayed()
        compose.onNodeWithText(todayLabel).assertDoesNotExist()
    }

    @Test
    fun startsAtTodayAgainOnNewDay() {
        val tester = showPlan()
        scrollToLaterDay()
        // Am nächsten Tag (z. B. App über Nacht im Hintergrund beendet und
        // wiederhergestellt) beginnt der Plan wieder bei heute.
        save(snapshot.copy(today = "2026-10-25"))
        tester.emulateSavedInstanceStateRestore()
        compose.onNodeWithText(dayLabel("2026-10-25")).assertIsDisplayed()
        compose.onNodeWithText(laterLabel).assertDoesNotExist()
    }
}
