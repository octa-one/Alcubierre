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
import run.aam.alcubierre.action.replaceRoot
import run.aam.alcubierre.state.singleStackRootState
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class NestedRenderTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `inner screen reaches RESUMED`() {
        val innerScreen = TestScreen("Inner")
        val innerOwner = createTestNavDriveOwner(
            singleStackRootState { screen(innerScreen) }
        )
        val outerScreen = TestScreenWithInnerNav("Outer", innerOwner)
        val outerOwner = createTestNavDriveOwner(
            singleStackRootState { screen(outerScreen) }
        )

        composeTestRule.setContent {
            AlcubierreRender(outerOwner)
        }
        composeTestRule.waitForIdle()

        assertThat(outerScreen.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(innerScreen.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `outer screen stacked - inner lifecycle drops to CREATED`() {
        val innerScreen = TestScreen("Inner")
        val innerOwner = createTestNavDriveOwner(
            singleStackRootState { screen(innerScreen) }
        )
        val outerScreen = TestScreenWithInnerNav("Outer", innerOwner)
        val outerOwner = createTestNavDriveOwner(
            singleStackRootState { screen(outerScreen) }
        )

        composeTestRule.setContent {
            AlcubierreRender(outerOwner)
        }
        composeTestRule.waitForIdle()

        outerOwner.forward(TestScreen("Outer2"))
        composeTestRule.waitForIdle()

        assertThat(outerScreen.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
        assertThat(innerScreen.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
    }

    @Test
    fun `outer screen returns - inner screen recovers to RESUMED`() {
        val innerScreen = TestScreen("Inner")
        val innerOwner = createTestNavDriveOwner(
            singleStackRootState { screen(innerScreen) }
        )
        val outerScreen = TestScreenWithInnerNav("Outer", innerOwner)
        val outerOwner = createTestNavDriveOwner(
            singleStackRootState { screen(outerScreen) }
        )

        composeTestRule.setContent {
            AlcubierreRender(outerOwner)
        }
        composeTestRule.waitForIdle()

        outerOwner.forward(TestScreen("Outer2"))
        composeTestRule.waitForIdle()

        outerOwner.back()
        composeTestRule.waitForIdle()

        assertThat(outerScreen.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(innerScreen.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `outer screen destroyed - inner render does not crash`() {
        val innerScreen = TestScreen("Inner")
        val innerOwner = createTestNavDriveOwner(
            singleStackRootState { screen(innerScreen) }
        )
        val outerScreen = TestScreenWithInnerNav("Outer", innerOwner)
        val outerOwner = createTestNavDriveOwner(
            singleStackRootState { screen(outerScreen) }
        )

        composeTestRule.setContent {
            AlcubierreRender(outerOwner)
        }
        composeTestRule.waitForIdle()

        outerOwner.replaceRoot(TestScreen("New"))
        composeTestRule.waitForIdle()

        // No crash = pass
    }
}
