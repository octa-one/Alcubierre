package run.aam.alcubierre.render

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import run.aam.alcubierre.action.applyState
import run.aam.alcubierre.action.forward
import run.aam.alcubierre.state.singleStackRootState
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class MoveScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `screens are not recreated when they are reordered in the stack`() {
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
        val screens = listOf(a, b, c)
        val viewModelStoreOwners = screens.map { it.owners.viewModelStoreOwner }

        val state = owner.stateFlow.value
        owner.applyState(state.copy(stacks = mapOf(state.currentStackId to listOf(c, a, b))))
        composeTestRule.waitForIdle()

        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)

        // Bring every screen back to the top to check that its owner is still the same.
        owner.applyState(state.copy(stacks = mapOf(state.currentStackId to listOf(b, c, a))))
        composeTestRule.waitForIdle()
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)

        owner.applyState(state)
        composeTestRule.waitForIdle()
        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)

        assertThat(screens.map { it.owners.viewModelStoreOwner })
            .containsExactlyElementsIn(viewModelStoreOwners)
            .inOrder()
    }

    @Test
    fun `visible screen stays RESUMED when it moves to another stack`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()
        val viewModelStoreOwner = b.owners.viewModelStoreOwner

        val state = owner.stateFlow.value
        val otherStackId = state.currentStackId + 1
        owner.applyState(
            state.copy(
                stacks = mapOf(state.currentStackId to listOf(a), otherStackId to listOf(b)),
                currentStackId = otherStackId
            )
        )
        composeTestRule.waitForIdle()

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(b.owners.viewModelStoreOwner).isSameInstanceAs(viewModelStoreOwner)
    }
}
