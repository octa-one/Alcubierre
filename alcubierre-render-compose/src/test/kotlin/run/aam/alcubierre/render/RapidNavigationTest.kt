package run.aam.alcubierre.render

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import run.aam.alcubierre.action.back
import run.aam.alcubierre.action.forward
import run.aam.alcubierre.action.replace
import run.aam.alcubierre.state.singleStackRootState
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class RapidNavigationTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `rapid forward-back cycles`() {
        val a = TestScreen("A")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        repeat(10) {
            val temp = TestScreen("Temp-$it")
            owner.forward(temp)
            composeTestRule.waitForIdle()
            owner.back()
            composeTestRule.waitForIdle()
        }

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `forward many then back all`() {
        val a = TestScreen("A")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        val screens = (1..5).map { TestScreen("S$it") }
        screens.forEach { screen ->
            owner.forward(screen)
            composeTestRule.waitForIdle()
        }

        assertThat(screens.last().lifecycleState).isEqualTo(Lifecycle.State.RESUMED)

        screens.reversed().forEach { _ ->
            owner.back()
            composeTestRule.waitForIdle()
        }

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        screens.forEach { screen ->
            assertThat(screen.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        }
    }

    @Test
    fun `multiple rapid dispatches without waiting`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val d = TestScreen("D")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        // Dispatch multiple actions without waiting for idle between them
        // StateFlow may coalesce, so intermediate screens may never be composed
        owner.forward(b)
        owner.forward(c)
        owner.forward(d)
        composeTestRule.waitForIdle()

        assertThat(d.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
    }

    @Test
    fun `replace then forward then back - replace target is gone`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.replace(b)
        composeTestRule.waitForIdle()
        owner.forward(c)
        composeTestRule.waitForIdle()
        owner.back()
        composeTestRule.waitForIdle()

        // We're back to b (which replaced a)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
    }
}
