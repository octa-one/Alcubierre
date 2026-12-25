package run.aam.alcubierre.render

import android.os.Parcel
import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import run.aam.alcubierre.action.forward
import run.aam.alcubierre.screen.ComposeScreen
import run.aam.alcubierre.state.singleStackRootState
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class CompositionLocalTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `dispatch forward from within screen via LocalNavDrive`() {
        val target = TestScreen("Target")

        val screen = object : ComposeScreen() {
            private val owners = CapturedOwners()

            val lifecycleState: Lifecycle.State
                get() = owners.lifecycleState

            override fun writeToParcel(dest: Parcel, flags: Int) = Unit
            override fun describeContents(): Int = 0

            @Composable
            override fun Content() {
                owners.Capture()
                BasicText(text = "source")
            }
        }

        val owner = createTestNavDriveOwner(singleStackRootState { screen(screen) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        // Dispatch forward using the owner (which is what LocalNavDrive provides)
        owner.forward(target)
        composeTestRule.waitForIdle()

        assertThat(target.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(screen.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
    }
}
