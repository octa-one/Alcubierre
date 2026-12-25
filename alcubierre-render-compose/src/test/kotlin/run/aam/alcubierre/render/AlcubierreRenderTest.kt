package run.aam.alcubierre.render

import android.os.Parcel
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.Lifecycle.State
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import run.aam.alcubierre.ComposeNavDriveOwner
import run.aam.alcubierre.action.back
import run.aam.alcubierre.action.forward
import run.aam.alcubierre.action.showDialog
import run.aam.alcubierre.lifecycle.TestViewModel
import run.aam.alcubierre.lifecycle.testViewModel
import run.aam.alcubierre.owner.AlcubierreNavDriveOwner
import run.aam.alcubierre.owner.rememberNavDriveOwner
import run.aam.alcubierre.reduce.DialogRootNavReducer
import run.aam.alcubierre.reduce.ScreenRootNavReducer
import run.aam.alcubierre.reduce.builder.reducerLinkedListOf
import run.aam.alcubierre.screen.ComposeDialog
import run.aam.alcubierre.screen.ComposeScreen
import run.aam.alcubierre.screen.HideRequest
import run.aam.alcubierre.state.singleStackRootState
import kotlin.test.Test

/**
 * Integration tests of the render: verify that the composition delivers correct events
 * to lifecycle managers, including the animation window and nested renders.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AlcubierreRenderTest {

    @get:Rule
    val rule = createComposeRule()

    // region Helpers

    private class ScreenCapture {
        lateinit var lifecycleOwner: LifecycleOwner
        lateinit var viewModel: TestViewModel
    }

    private val captured = mutableMapOf<String, ScreenCapture>()

    /** Screen that captures its LifecycleOwner and ViewModel on every composition. */
    private inner class TestScreen(private val name: String) : ComposeScreen() {

        @Composable
        override fun Content() {
            val capture = captured.getOrPut(name) { ScreenCapture() }
            capture.lifecycleOwner = LocalLifecycleOwner.current
            capture.viewModel = requireNotNull(LocalViewModelStoreOwner.current).testViewModel()
        }

        override fun describeContents(): Int = 0
        override fun writeToParcel(dest: Parcel, flags: Int) = Unit
    }

    private fun state(name: String): State = captured.getValue(name).lifecycleOwner.lifecycle.currentState

    private fun owner(initial: ComposeScreen): ComposeNavDriveOwner =
        AlcubierreNavDriveOwner<ComposeScreen, ComposeDialog>().apply {
            initialize(
                reducerLinkedListOf(DialogRootNavReducer(), ScreenRootNavReducer()),
                singleStackRootState { screen(initial) }
            )
        }

    /** Dialog without UI that registers immediate hiding. */
    private inner class TestDialog(override val priority: Int) : ComposeDialog() {

        @Composable
        override fun Content(hideRequest: HideRequest, onDismissRequest: () -> Unit) {
            hideRequest.ImmediateHideEffect()
        }

        override fun describeContents(): Int = 0
        override fun writeToParcel(dest: Parcel, flags: Int) = Unit
    }

    /** Host with a controllable lifecycle and a replaceable ViewModelStore, simulates an Activity. */
    private class FakeHost(
        override val viewModelStore: ViewModelStore
    ) : LifecycleOwner, ViewModelStoreOwner {

        val registry = LifecycleRegistry(this)
        override val lifecycle get() = registry
    }

    // endregion

    // region Navigation without animation

    @Test
    fun `navigation drives screen lifecycles and ViewModels`() {
        val screenA = TestScreen("A")
        val screenB = TestScreen("B")
        val navOwner = owner(screenA)

        rule.setContent { AlcubierreRender(navOwner) }
        rule.waitForIdle()
        assertThat(state("A")).isEqualTo(State.RESUMED)
        val viewModelA = captured.getValue("A").viewModel

        rule.runOnIdle { navOwner.forward(screenB) }
        rule.waitForIdle()
        assertThat(state("A")).isEqualTo(State.CREATED)
        assertThat(state("B")).isEqualTo(State.RESUMED)
        val viewModelB = captured.getValue("B").viewModel

        rule.runOnIdle { navOwner.back() }
        rule.waitForIdle()
        assertThat(state("B")).isEqualTo(State.DESTROYED)
        assertThat(viewModelB.cleared).isTrue()
        assertThat(state("A")).isEqualTo(State.RESUMED)
        assertThat(captured.getValue("A").viewModel).isSameInstanceAs(viewModelA)
    }

    @Test
    fun `dialog shown to user is not displaced by higher priority dialog`() {
        val navOwner = owner(TestScreen("A"))
        val visible = TestDialog(priority = 5)
        val urgent = TestDialog(priority = 9)

        rule.setContent { AlcubierreRender(navOwner) }
        rule.runOnIdle { navOwner.showDialog(visible) }
        rule.waitForIdle()
        assertThat(visible.isShowing).isTrue()

        rule.runOnIdle { navOwner.showDialog(urgent) }
        rule.waitForIdle()

        // The visible dialog stays on the screen, the one with a higher priority is shown next.
        assertThat(navOwner.state.currentDialog).isSameInstanceAs(visible)
        assertThat(navOwner.state.dialogs).containsExactly(visible, urgent).inOrder()

        rule.runOnIdle { navOwner.requestDismissDialog() }
        rule.waitForIdle()
        assertThat(navOwner.state.currentDialog).isSameInstanceAs(urgent)
        assertThat(visible.isShowing).isFalse()
        assertThat(urgent.isShowing).isTrue()
    }

    // endregion

    // region Animation window

    @Test
    fun `screen is not RESUMED until enter animation finishes`() {
        val screenA = TestScreen("A")
        val screenB = TestScreen("B")
        val navOwner = owner(screenA)

        rule.setContent {
            AlcubierreAnimatedRender(navOwner) { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) }
        }
        rule.waitForIdle()
        assertThat(state("A")).isEqualTo(State.RESUMED)

        rule.mainClock.autoAdvance = false
        rule.runOnIdle { navOwner.forward(screenB) }
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeByFrame()

        // Animation window: the new screen is already in the composition, but not RESUMED yet,
        // the previous one has already gone down to CREATED.
        assertThat(state("B")).isEqualTo(State.STARTED)
        assertThat(state("A")).isEqualTo(State.CREATED)

        rule.mainClock.advanceTimeBy(500)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertThat(state("B")).isEqualTo(State.RESUMED)
    }

    @Test
    fun `exit animation interrupted by new screen still destroys removed screen`() {
        val screenA = TestScreen("A")
        val screenB = TestScreen("B")
        val screenC = TestScreen("C")
        val navOwner = owner(screenA)

        rule.setContent {
            AlcubierreAnimatedRender(navOwner) { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) }
        }
        rule.runOnIdle { navOwner.forward(screenB) }
        rule.waitForIdle()
        val viewModelB = captured.getValue("B").viewModel

        // B goes back, and C appears in the middle of the exit animation.
        rule.mainClock.autoAdvance = false
        rule.runOnIdle { navOwner.back() }
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeByFrame()
        rule.runOnIdle { navOwner.forward(screenC) }
        rule.mainClock.advanceTimeBy(500)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        assertThat(state("B")).isEqualTo(State.DESTROYED)
        assertThat(viewModelB.cleared).isTrue()
        assertThat(state("C")).isEqualTo(State.RESUMED)
        assertThat(state("A")).isEqualTo(State.CREATED)
    }

    // endregion

    // region Nested render

    /** Screen that contains its own nested render. */
    private inner class NestedHostScreen(private val inner: ComposeScreen) : ComposeScreen() {

        @Composable
        override fun Content() {
            val innerOwner = rememberNavDriveOwner(
                reducer = remember { ScreenRootNavReducer() },
                initialState = singleStackRootState { screen(inner) }
            )
            AlcubierreRender(innerOwner)
        }

        override fun describeContents(): Int = 0
        override fun writeToParcel(dest: Parcel, flags: Int) = Unit
    }

    @Test
    fun `nested render holders are destroyed with host screen`() {
        val home = TestScreen("home")
        val nestedHost = NestedHostScreen(TestScreen("inner"))
        val navOwner = owner(home)

        rule.setContent { AlcubierreRender(navOwner) }
        rule.runOnIdle { navOwner.forward(nestedHost) }
        rule.waitForIdle()
        assertThat(state("inner")).isEqualTo(State.RESUMED)
        val innerViewModel = captured.getValue("inner").viewModel

        // The host screen leaves the backstack: the nested render is destroyed in cascade.
        rule.runOnIdle { navOwner.back() }
        rule.waitForIdle()

        assertThat(state("inner")).isEqualTo(State.DESTROYED)
        assertThat(innerViewModel.cleared).isTrue()
    }

    // endregion

    // region Host lifecycle

    @Test
    fun `host recreation keeps screen lifecycle owner and ViewModels`() {
        val screenA = TestScreen("A")
        val navOwner = owner(screenA)
        val retainedStore = ViewModelStore()
        var host by mutableStateOf(FakeHost(retainedStore).apply { registry.currentState = State.RESUMED })
        var attached by mutableStateOf(true)

        rule.setContent {
            if (attached) {
                CompositionLocalProvider(
                    LocalLifecycleOwner provides host,
                    LocalViewModelStoreOwner provides host
                ) {
                    AlcubierreRender(navOwner)
                }
            }
        }
        rule.waitForIdle()
        val lifecycleOwnerBefore = captured.getValue("A").lifecycleOwner
        val viewModelBefore = captured.getValue("A").viewModel

        // Configuration change: the Activity is destroyed, ViewModelStore is kept.
        rule.runOnIdle {
            host.registry.currentState = State.CREATED
            attached = false
        }
        rule.waitForIdle()
        rule.runOnIdle {
            host.registry.currentState = State.DESTROYED
            host = FakeHost(retainedStore).apply { registry.currentState = State.RESUMED }
            attached = true
        }
        rule.waitForIdle()

        assertThat(state("A")).isEqualTo(State.RESUMED)
        assertThat(captured.getValue("A").lifecycleOwner).isSameInstanceAs(lifecycleOwnerBefore)
        assertThat(captured.getValue("A").viewModel).isSameInstanceAs(viewModelBefore)
        assertThat(viewModelBefore.cleared).isFalse()
    }

    @Test
    fun `screen outliving finished host gets fresh lifecycle in new host`() {
        // Regression of the original crash: Screen and NavDrive live in DI longer than the Activity.
        val screenA = TestScreen("A")
        val navOwner = owner(screenA)
        var host by mutableStateOf(FakeHost(ViewModelStore()).apply { registry.currentState = State.RESUMED })
        var attached by mutableStateOf(true)

        rule.setContent {
            if (attached) {
                CompositionLocalProvider(
                    LocalLifecycleOwner provides host,
                    LocalViewModelStoreOwner provides host
                ) {
                    AlcubierreRender(navOwner)
                }
            }
        }
        rule.waitForIdle()
        val lifecycleOwnerBefore = captured.getValue("A").lifecycleOwner
        val viewModelBefore = captured.getValue("A").viewModel

        // The host is finishing: ViewModelStore is cleared.
        rule.runOnIdle {
            host.registry.currentState = State.CREATED
            attached = false
        }
        rule.waitForIdle()
        rule.runOnIdle {
            host.registry.currentState = State.DESTROYED
            host.viewModelStore.clear()
            host = FakeHost(ViewModelStore()).apply { registry.currentState = State.RESUMED }
            attached = true
        }
        rule.waitForIdle()

        // The old design reused the destroyed LifecycleRegistry of the screen →
        // "no event up from DESTROYED" crash. Now the screen gets a new holder.
        assertThat(state("A")).isEqualTo(State.RESUMED)
        assertThat(captured.getValue("A").lifecycleOwner).isNotSameInstanceAs(lifecycleOwnerBefore)
        assertThat(viewModelBefore.cleared).isTrue()
        assertThat(captured.getValue("A").viewModel).isNotSameInstanceAs(viewModelBefore)
    }

    @Test
    fun `screen removed while render is detached is destroyed on next attach`() {
        val screenA = TestScreen("A")
        val screenB = TestScreen("B")
        val navOwner = owner(screenA)
        val retainedStore = ViewModelStore()
        var host by mutableStateOf(FakeHost(retainedStore).apply { registry.currentState = State.RESUMED })
        var attached by mutableStateOf(true)

        rule.setContent {
            if (attached) {
                CompositionLocalProvider(
                    LocalLifecycleOwner provides host,
                    LocalViewModelStoreOwner provides host
                ) {
                    AlcubierreRender(navOwner)
                }
            }
        }
        rule.runOnIdle { navOwner.forward(screenB) }
        rule.waitForIdle()
        val viewModelB = captured.getValue("B").viewModel

        // Activity is recreated, and the navigation goes back while the render is detached
        // (e.g. on a push notification via NavDrive in DI).
        rule.runOnIdle {
            host.registry.currentState = State.CREATED
            attached = false
        }
        rule.waitForIdle()
        rule.runOnIdle {
            host.registry.currentState = State.DESTROYED
            navOwner.back()
            host = FakeHost(retainedStore).apply { registry.currentState = State.RESUMED }
            attached = true
        }
        rule.waitForIdle()

        // The diff of the new render starts from the last processed state,
        // so the screen removed in background is destroyed and does not stay in the store.
        assertThat(state("B")).isEqualTo(State.DESTROYED)
        assertThat(viewModelB.cleared).isTrue()
        assertThat(state("A")).isEqualTo(State.RESUMED)
    }

    @Test
    fun `navigation in background is rendered only after host starts`() {
        val screenA = TestScreen("A")
        val screenB = TestScreen("B")
        val navOwner = owner(screenA)
        val host = FakeHost(ViewModelStore()).apply { registry.currentState = State.RESUMED }

        rule.setContent {
            CompositionLocalProvider(
                LocalLifecycleOwner provides host,
                LocalViewModelStoreOwner provides host
            ) {
                AlcubierreRender(navOwner)
            }
        }
        rule.waitForIdle()
        assertThat(state("A")).isEqualTo(State.RESUMED)

        // The host goes to background, the navigation happens in background.
        rule.runOnIdle { host.registry.currentState = State.CREATED }
        rule.runOnIdle { navOwner.forward(screenB) }
        rule.waitForIdle()

        // The render observes the state only in STARTED, so screen B is not created yet.
        assertThat(captured.containsKey("B")).isFalse()
        assertThat(state("A")).isEqualTo(State.CREATED)

        rule.runOnIdle { host.registry.currentState = State.RESUMED }
        rule.waitForIdle()

        assertThat(state("B")).isEqualTo(State.RESUMED)
        assertThat(state("A")).isEqualTo(State.CREATED)
    }

    // endregion
}
