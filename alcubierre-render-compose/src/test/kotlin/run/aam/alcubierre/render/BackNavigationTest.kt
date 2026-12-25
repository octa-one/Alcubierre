package run.aam.alcubierre.render

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import run.aam.alcubierre.action.back
import run.aam.alcubierre.action.backTo
import run.aam.alcubierre.action.backToRoot
import run.aam.alcubierre.action.forward
import run.aam.alcubierre.state.singleStackRootState
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class BackNavigationTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `back on single screen stack - no-op`() {
        val a = TestScreen("A")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.back()
        composeTestRule.waitForIdle()

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `back destroys popped screen`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()

        owner.back()
        composeTestRule.waitForIdle()

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
    }

    @Test
    fun `back multiple times through deep stack`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()
        owner.forward(c)
        composeTestRule.waitForIdle()

        owner.back()
        composeTestRule.waitForIdle()
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)

        owner.back()
        composeTestRule.waitForIdle()
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
    }

    @Test
    fun `backTo non-inclusive - keeps target screen`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()
        owner.forward(c)
        composeTestRule.waitForIdle()

        owner.backTo(b)
        composeTestRule.waitForIdle()

        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
    }

    @Test
    fun `backTo inclusive - removes target too`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()
        owner.forward(c)
        composeTestRule.waitForIdle()

        owner.backTo(b, inclusive = true)
        composeTestRule.waitForIdle()

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
    }

    @Test
    fun `backTo screen not in stack - no-op`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val unknown = TestScreen("Unknown")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()

        owner.backTo(unknown)
        composeTestRule.waitForIdle()

        // Nothing changed
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
    }

    @Test
    fun `backToRoot from deep stack`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val d = TestScreen("D")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()
        owner.forward(c)
        composeTestRule.waitForIdle()
        owner.forward(d)
        composeTestRule.waitForIdle()

        owner.backToRoot()
        composeTestRule.waitForIdle()

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        assertThat(d.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
    }

    @Test
    fun `backToRoot when already at root - no-op`() {
        val a = TestScreen("A")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.backToRoot()
        composeTestRule.waitForIdle()

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }
}
