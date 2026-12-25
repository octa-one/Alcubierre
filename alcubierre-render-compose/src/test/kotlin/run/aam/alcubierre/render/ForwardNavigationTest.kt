package run.aam.alcubierre.render

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import run.aam.alcubierre.action.forward
import run.aam.alcubierre.state.singleStackRootState
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class ForwardNavigationTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `forward multiple screens at once - only top is RESUMED`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b, c)
        composeTestRule.waitForIdle()

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `forward deep stack - only top screen is RESUMED`() {
        val a = TestScreen("A")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        val b = TestScreen("B")
        val c = TestScreen("C")
        val d = TestScreen("D")
        owner.forward(b)
        composeTestRule.waitForIdle()
        owner.forward(c)
        composeTestRule.waitForIdle()
        owner.forward(d)
        composeTestRule.waitForIdle()

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
        assertThat(d.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `forward same screen class - each has unique identity`() {
        val a = TestScreen("X")
        val b = TestScreen("X")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()

        assertThat(a.screenId).isNotEqualTo(b.screenId)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `forward preserves previous screen for back navigation`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)

        // A is preserved, its lifecycle is CREATED, not DESTROYED
        assertThat(a.lifecycleState).isNotEqualTo(Lifecycle.State.DESTROYED)
    }
}
