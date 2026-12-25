package run.aam.alcubierre.render

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import run.aam.alcubierre.action.back
import run.aam.alcubierre.action.batch
import run.aam.alcubierre.action.clearStack
import run.aam.alcubierre.action.forward
import run.aam.alcubierre.action.newStack
import run.aam.alcubierre.action.selectStack
import run.aam.alcubierre.state.rootState
import run.aam.alcubierre.state.singleStackRootState
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class MultiStackNavigationTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `selectStack switches visible screen`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val owner = createTestNavDriveOwner(rootState {
            stack(1) { screen(a) }
            stack(2) { screen(b) }
        })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)

        owner.selectStack(2)
        composeTestRule.waitForIdle()

        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
    }

    @Test
    fun `selectStack preserves backstack of previous stack`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(rootState {
            stack(1) { screen(a) }
            stack(2) { screen(c) }
        })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)

        owner.selectStack(2)
        composeTestRule.waitForIdle()
        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)

        // Switch back - b should still be on top of stack 1
        owner.selectStack(1)
        composeTestRule.waitForIdle()
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
    }

    @Test
    fun `newStack adds stack then selectStack switches to it`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.newStack(2, b)
        composeTestRule.waitForIdle()

        // newStack does not auto-select, so a is still visible
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)

        owner.selectStack(2)
        composeTestRule.waitForIdle()

        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
    }

    @Test
    fun `newStack with multiple screens then select - only top is RESUMED`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.batch {
            newStack(2, b, c)
            selectStack(2)
        }
        composeTestRule.waitForIdle()

        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
    }

    @Test
    fun `clearStack removes non-current stack`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val owner = createTestNavDriveOwner(rootState {
            stack(1) { screen(a) }
            stack(2) { screen(b) }
        })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        // Select stack 2 to render b, then switch back and clear it
        owner.selectStack(2)
        composeTestRule.waitForIdle()
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)

        owner.selectStack(1)
        composeTestRule.waitForIdle()

        owner.clearStack(2)
        composeTestRule.waitForIdle()

        // Current stack unaffected, cleared stack's screen destroyed
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
    }

    @Test
    fun `batch clearStack and selectStack together`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(rootState {
            stack(1) { screen(a) }
            stack(2) { screen(b) }
            stack(3) { screen(c) }
        })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        // Switch to stack 2, then clear stack 1
        owner.batch {
            selectStack(2)
            clearStack(1)
        }
        composeTestRule.waitForIdle()

        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
    }

    @Test
    fun `forward on one stack does not affect other stacks`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val owner = createTestNavDriveOwner(rootState {
            stack(1) { screen(a) }
            stack(2) { screen(b) }
        })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        val c = TestScreen("C")
        owner.forward(c)
        composeTestRule.waitForIdle()

        // Switch to stack 2 - b should still be the only screen
        owner.selectStack(2)
        composeTestRule.waitForIdle()
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `back on one stack does not affect other stacks`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(rootState {
            stack(1) { screen(a) }
            stack(2) { screen(c) }
        })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()
        owner.back()
        composeTestRule.waitForIdle()

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)

        // Stack 2 still has its screen
        owner.selectStack(2)
        composeTestRule.waitForIdle()
        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }
}
