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
import run.aam.alcubierre.state.singleStackRootState
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class ScreenLifecycleTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `screen is RESUMED after launch`() {
        val screen = TestScreen("A")
        val owner = createTestNavDriveOwner(
            singleStackRootState { screen(screen) }
        )

        composeTestRule.setContent {
            AlcubierreRender(owner)
        }
        composeTestRule.waitForIdle()

        assertThat(screen.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `push second screen - first drops to CREATED`() {
        val screenA = TestScreen("A")
        val screenB = TestScreen("B")
        val owner = createTestNavDriveOwner(
            singleStackRootState { screen(screenA) }
        )

        composeTestRule.setContent {
            AlcubierreRender(owner)
        }
        composeTestRule.waitForIdle()

        owner.forward(screenB)
        composeTestRule.waitForIdle()

        assertThat(screenA.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
        assertThat(screenB.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `pop second screen - first returns to RESUMED`() {
        val screenA = TestScreen("A")
        val screenB = TestScreen("B")
        val owner = createTestNavDriveOwner(
            singleStackRootState { screen(screenA) }
        )

        composeTestRule.setContent {
            AlcubierreRender(owner)
        }
        composeTestRule.waitForIdle()

        owner.forward(screenB)
        composeTestRule.waitForIdle()

        owner.back()
        composeTestRule.waitForIdle()

        assertThat(screenA.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `activity goes to background - screen lifecycle follows to CREATED`() {
        val screen = TestScreen("A")
        val owner = createTestNavDriveOwner(
            singleStackRootState { screen(screen) }
        )

        composeTestRule.setContent {
            AlcubierreRender(owner)
        }
        composeTestRule.waitForIdle()
        assertThat(screen.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)

        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeTestRule.waitForIdle()

        assertThat(screen.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
    }

    @Test
    fun `activity returns to foreground - screen lifecycle returns to RESUMED`() {
        val screen = TestScreen("A")
        val owner = createTestNavDriveOwner(
            singleStackRootState { screen(screen) }
        )

        composeTestRule.setContent {
            AlcubierreRender(owner)
        }
        composeTestRule.waitForIdle()

        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeTestRule.waitForIdle()
        assertThat(screen.lifecycleState).isEqualTo(Lifecycle.State.CREATED)

        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeTestRule.waitForIdle()

        assertThat(screen.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }
}
