package run.aam.alcubierre.render

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import run.aam.alcubierre.action.dismissDialog
import run.aam.alcubierre.action.showDialog
import run.aam.alcubierre.state.singleStackRootState
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class DialogLifecycleTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `dialog shown - lifecycle is RESUMED`() {
        val screen = TestScreen("A")
        val dialog = TestDialog("D")
        val owner = createTestNavDriveOwner(
            singleStackRootState { screen(screen) }
        )

        composeTestRule.setContent {
            AlcubierreRender(owner)
        }
        composeTestRule.waitForIdle()

        owner.showDialog(dialog)
        composeTestRule.waitForIdle()

        assertThat(dialog.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `dialog dismissed - lifecycle reaches DESTROYED`() {
        val screen = TestScreen("A")
        val dialog = TestDialog("D")
        val owner = createTestNavDriveOwner(
            singleStackRootState { screen(screen) }
        )

        composeTestRule.setContent {
            AlcubierreRender(owner)
        }
        composeTestRule.waitForIdle()

        owner.showDialog(dialog)
        composeTestRule.waitForIdle()
        assertThat(dialog.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)

        owner.dismissDialog()
        composeTestRule.waitForIdle()

        assertThat(dialog.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
    }
}
