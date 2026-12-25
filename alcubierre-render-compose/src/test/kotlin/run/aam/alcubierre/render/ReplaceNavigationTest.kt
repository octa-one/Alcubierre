package run.aam.alcubierre.render

import androidx.activity.ComponentActivity
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import run.aam.alcubierre.action.back
import run.aam.alcubierre.action.forward
import run.aam.alcubierre.action.replace
import run.aam.alcubierre.action.replaceRoot
import run.aam.alcubierre.state.singleStackRootState
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class ReplaceNavigationTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `replace current screen`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()

        owner.replace(c)
        composeTestRule.waitForIdle()

        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        // A is still in backstack
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
    }

    @Test
    fun `replace with multiple screens`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val d = TestScreen("D")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()

        owner.replace(c, d)
        composeTestRule.waitForIdle()

        assertThat(d.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
    }

    @Test
    fun `replace then back - returns to screen below replaced`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()
        owner.replace(c)
        composeTestRule.waitForIdle()

        owner.back()
        composeTestRule.waitForIdle()

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
    }

    @Test
    fun `replace on single-screen stack`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.replace(b)
        composeTestRule.waitForIdle()

        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
    }

    @Test
    fun `replaceRoot entire stack`() {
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

        owner.replaceRoot(d)
        composeTestRule.waitForIdle()

        assertThat(d.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
    }

    @Test
    fun `replaceRoot with multiple screens`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val d = TestScreen("D")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()

        owner.replaceRoot(c, d)
        composeTestRule.waitForIdle()

        assertThat(d.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
    }

    @Test
    fun `replaceRoot then back stays on new root`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()

        owner.replaceRoot(c)
        composeTestRule.waitForIdle()

        // Back is no-op on single-screen stack
        owner.back()
        composeTestRule.waitForIdle()

        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `replaceRoot with the current screen keeps it RESUMED`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()
        val viewModelStoreOwner = b.owners.viewModelStoreOwner

        owner.replaceRoot(b)
        composeTestRule.waitForIdle()

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(b.owners.viewModelStoreOwner).isSameInstanceAs(viewModelStoreOwner)
    }

    @Test
    fun `replaceRoot with a stacked screen brings it to the top`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent {
            AlcubierreAnimatedRender(owner, transition = { fadeIn() togetherWith fadeOut() })
        }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()
        owner.forward(c)
        composeTestRule.waitForIdle()

        owner.replaceRoot(b)
        composeTestRule.waitForIdle()

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
    }
}
