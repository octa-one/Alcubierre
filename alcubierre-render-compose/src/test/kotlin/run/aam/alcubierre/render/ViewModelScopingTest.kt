package run.aam.alcubierre.render

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import run.aam.alcubierre.action.back
import run.aam.alcubierre.action.forward
import run.aam.alcubierre.action.replace
import run.aam.alcubierre.state.singleStackRootState
import kotlin.test.Test

class TrackingViewModel : ViewModel() {
    var cleared = false
    override fun onCleared() {
        cleared = true
    }
}

@RunWith(RobolectricTestRunner::class)
class ViewModelScopingTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun viewModelOf(screen: TestScreen): TrackingViewModel {
        val vmOwner = requireNotNull(screen.owners.viewModelStoreOwner)
        return ViewModelProvider(
            vmOwner.viewModelStore,
            ViewModelProvider.NewInstanceFactory()
        )[TrackingViewModel::class.java]
    }

    @Test
    fun `ViewModel survives while screen is stacked`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        val vm = viewModelOf(a)
        assertThat(vm.cleared).isFalse()

        // Stack A by pushing B
        owner.forward(b)
        composeTestRule.waitForIdle()

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
        assertThat(vm.cleared).isFalse()
    }

    @Test
    fun `ViewModel survives stack and unstack cycle`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        val vm = viewModelOf(a)

        owner.forward(b)
        composeTestRule.waitForIdle()

        owner.back()
        composeTestRule.waitForIdle()

        // Same ViewModel instance, not cleared
        assertThat(vm.cleared).isFalse()
        val vmAfter = viewModelOf(a)
        assertThat(vmAfter).isSameInstanceAs(vm)
    }

    @Test
    fun `ViewModel cleared when screen is destroyed via back`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()

        val vm = viewModelOf(b)
        assertThat(vm.cleared).isFalse()

        owner.back()
        composeTestRule.waitForIdle()

        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        assertThat(vm.cleared).isTrue()
    }

    @Test
    fun `ViewModel cleared when screen is destroyed via replace`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        val vm = viewModelOf(a)

        owner.replace(b)
        composeTestRule.waitForIdle()

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        assertThat(vm.cleared).isTrue()
    }

    @Test
    fun `each screen has isolated ViewModel scope`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        val vmA = viewModelOf(a)

        owner.forward(b)
        composeTestRule.waitForIdle()

        val vmB = viewModelOf(b)

        assertThat(vmA).isNotSameInstanceAs(vmB)

        // Destroying B should not affect A's ViewModel
        owner.back()
        composeTestRule.waitForIdle()

        assertThat(vmB.cleared).isTrue()
        assertThat(vmA.cleared).isFalse()
    }
}
