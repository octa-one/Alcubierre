package run.aam.alcubierre.render

import android.os.Parcel
import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import run.aam.alcubierre.action.back
import run.aam.alcubierre.action.forward
import run.aam.alcubierre.screen.ComposeScreen
import run.aam.alcubierre.state.singleStackRootState
import kotlin.test.Test

class StatefulTestScreen(val label: String) : ComposeScreen() {

    private val owners = CapturedOwners()

    val lifecycleState: Lifecycle.State
        get() = owners.lifecycleState

    var currentValue: String? = null
        private set
    var updateValue: ((String) -> Unit)? = null
        private set

    override fun writeToParcel(dest: Parcel, flags: Int) = Unit
    override fun describeContents(): Int = 0

    @Composable
    override fun Content() {
        owners.Capture()
        var state by rememberSaveable { mutableStateOf("initial") }
        currentValue = state
        updateValue = { state = it }
        BasicText(text = state)
    }
}

@RunWith(RobolectricTestRunner::class)
class StateRestorationTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `rememberSaveable preserved across stack and unstack`() {
        val a = StatefulTestScreen("A")
        val b = TestScreen("B")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        assertThat(a.currentValue).isEqualTo("initial")

        // Modify state while screen is active
        composeTestRule.runOnIdle { a.updateValue!!("modified") }
        composeTestRule.waitForIdle()
        assertThat(a.currentValue).isEqualTo("modified")

        // Stack A: composition removed, SaveableStateHolder saves state
        owner.forward(b)
        composeTestRule.waitForIdle()
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)

        // Unstack A: composition re-created, rememberSaveable restores state
        owner.back()
        composeTestRule.waitForIdle()

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(a.currentValue).isEqualTo("modified")
    }

    @Test
    fun `rememberSaveable preserved across multiple stack cycles`() {
        val a = StatefulTestScreen("A")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        composeTestRule.runOnIdle { a.updateValue!!("cycle-test") }
        composeTestRule.waitForIdle()

        repeat(3) {
            val temp = TestScreen("Temp-$it")
            owner.forward(temp)
            composeTestRule.waitForIdle()
            owner.back()
            composeTestRule.waitForIdle()
        }

        assertThat(a.currentValue).isEqualTo("cycle-test")
    }

    @Test
    fun `rememberSaveable state independent per screen`() {
        val a = StatefulTestScreen("A")
        val b = StatefulTestScreen("B")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        composeTestRule.runOnIdle { a.updateValue!!("value-A") }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()

        // B should have its own independent state
        assertThat(b.currentValue).isEqualTo("initial")
        composeTestRule.runOnIdle { b.updateValue!!("value-B") }
        composeTestRule.waitForIdle()

        // Back to A: should have A's state, not B's
        owner.back()
        composeTestRule.waitForIdle()

        assertThat(a.currentValue).isEqualTo("value-A")
    }

    @Test
    fun `saveable state cleaned up when screen destroyed`() {
        val a = TestScreen("A")
        val b = StatefulTestScreen("B")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()

        composeTestRule.runOnIdle { b.updateValue!!("about-to-die") }
        composeTestRule.waitForIdle()

        // B is destroyed via back, so its state should be cleaned up
        owner.back()
        composeTestRule.waitForIdle()

        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)

        // Push a new screen of the same class but a different instance: it should get fresh state
        val b2 = StatefulTestScreen("B2")
        owner.forward(b2)
        composeTestRule.waitForIdle()

        assertThat(b2.currentValue).isEqualTo("initial")
    }

    @Test
    fun `activity recreation preserves screen state`() {
        val a = StatefulTestScreen("A")
        val b = TestScreen("B")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        composeTestRule.runOnIdle { a.updateValue!!("survive-recreation") }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()

        // Simulate activity going to background and returning
        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeTestRule.waitForIdle()

        owner.back()
        composeTestRule.waitForIdle()

        assertThat(a.currentValue).isEqualTo("survive-recreation")
    }
}
