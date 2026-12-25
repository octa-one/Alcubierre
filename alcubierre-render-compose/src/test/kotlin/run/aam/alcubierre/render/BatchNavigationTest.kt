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
import run.aam.alcubierre.action.forward
import run.aam.alcubierre.action.replace
import run.aam.alcubierre.action.showDialog
import run.aam.alcubierre.state.singleStackRootState
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class BatchNavigationTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `batch forward and showDialog`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val dialog = TestDialog("D1")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.batch {
            forward(b)
            showDialog(dialog)
        }
        composeTestRule.waitForIdle()

        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(dialog.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
    }

    @Test
    fun `batch multiple forwards`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.batch {
            forward(b)
            forward(c)
        }
        composeTestRule.waitForIdle()

        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        // b was never composed (batch is atomic), so it stays INITIALIZED
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.INITIALIZED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
    }

    @Test
    fun `batch forward then back - net zero`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.batch {
            forward(b)
            back()
        }
        composeTestRule.waitForIdle()

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        // b was added and removed atomically, so it was never composed and stays INITIALIZED
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.INITIALIZED)
    }

    @Test
    fun `batch replace and forward`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.batch {
            replace(b)
            forward(c)
        }
        composeTestRule.waitForIdle()

        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        // b was added by replace and covered by forward atomically, so it was never composed
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.INITIALIZED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
    }
}
