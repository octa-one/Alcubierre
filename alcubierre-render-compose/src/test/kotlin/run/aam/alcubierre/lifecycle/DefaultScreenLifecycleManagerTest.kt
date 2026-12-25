package run.aam.alcubierre.lifecycle

import android.os.Bundle
import androidx.lifecycle.Lifecycle.Event
import androidx.lifecycle.Lifecycle.State
import com.google.common.truth.Truth.assertThat
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DefaultScreenLifecycleManagerTest {

    // region Helpers

    private fun manager(key: String = "screen-key"): DefaultScreenLifecycleManager =
        DefaultScreenLifecycleManager(key, null, "TestScreen")

    private fun DefaultScreenLifecycleManager.initialized(savedState: Bundle = Bundle()) = apply {
        initialize(RuntimeEnvironment.getApplication(), savedState)
    }

    private fun DefaultScreenLifecycleManager.resumed() = apply {
        onLaunched(State.RESUMED)
        onEnterTransitionFinished()
    }

    // endregion

    // region Launch

    @Test
    fun `screen reaches RESUMED only after enter transition`() {
        val manager = manager().initialized()

        manager.onLaunched(State.RESUMED)
        assertThat(manager.lifecycle.currentState).isEqualTo(State.STARTED)

        manager.onEnterTransitionFinished()
        assertThat(manager.lifecycle.currentState).isEqualTo(State.RESUMED)
    }

    @Test
    fun `screen launched with parent CREATED follows parent up`() {
        val manager = manager().initialized()

        manager.onLaunched(State.CREATED)
        assertThat(manager.lifecycle.currentState).isEqualTo(State.CREATED)

        manager.onParentLifecycleStateChanged(State.RESUMED)
        assertThat(manager.lifecycle.currentState).isEqualTo(State.RESUMED)
    }

    // endregion

    // region Backstack

    @Test
    fun `stacked screen demotes to CREATED and keeps ViewModels`() {
        val manager = manager().initialized().resumed()
        val viewModel = manager.testViewModel()

        manager.onStacked()

        assertThat(manager.lifecycle.currentState).isEqualTo(State.CREATED)
        assertThat(viewModel.cleared).isFalse()
        assertThat(manager.testViewModel()).isSameInstanceAs(viewModel)
    }

    @Test
    fun `removed screen is destroyed only after exit transition`() {
        val manager = manager().initialized().resumed()
        val viewModel = manager.testViewModel()

        manager.onRemoved()
        assertThat(manager.isFinishing).isTrue()
        assertThat(manager.lifecycle.currentState).isEqualTo(State.CREATED)
        assertThat(viewModel.cleared).isFalse()

        manager.onExitTransitionFinished()
        assertThat(manager.lifecycle.currentState).isEqualTo(State.DESTROYED)
        assertThat(viewModel.cleared).isTrue()
    }

    @Test
    fun `screen removed from backstack is destroyed immediately`() {
        val manager = manager().initialized().resumed()
        val viewModel = manager.testViewModel()
        manager.onStacked()

        manager.onRemoved()

        assertThat(manager.lifecycle.currentState).isEqualTo(State.DESTROYED)
        assertThat(viewModel.cleared).isTrue()
    }

    // endregion

    // region Animation window
    // Events that arrive between the start of a transition and on{Enter,Exit}TransitionFinished.

    @Test
    fun `screen removed during enter transition is destroyed after exit transition`() {
        val manager = manager().initialized()
        manager.onLaunched(State.RESUMED) // enter animation is still running
        val viewModel = manager.testViewModel()

        manager.onRemoved()
        assertThat(manager.isFinishing).isTrue()
        assertThat(manager.lifecycle.currentState).isEqualTo(State.CREATED)

        // An outdated enter animation callback does not "resurrect" the screen.
        manager.onEnterTransitionFinished()
        assertThat(manager.lifecycle.currentState).isEqualTo(State.CREATED)

        manager.onExitTransitionFinished()
        assertThat(manager.lifecycle.currentState).isEqualTo(State.DESTROYED)
        assertThat(viewModel.cleared).isTrue()
    }

    @Test
    fun `exit transition interrupted by disposal still destroys screen`() {
        // onExitTransitionFinished is called even if the animation was interrupted by a new screen.
        val manager = manager().initialized().resumed()
        val viewModel = manager.testViewModel()

        manager.onRemoved()
        manager.onDisposed() // composition is disposed before the exit animation ends
        manager.onExitTransitionFinished() // comes from onDispose of AnimationEffects

        assertThat(manager.lifecycle.currentState).isEqualTo(State.DESTROYED)
        assertThat(viewModel.cleared).isTrue()
    }

    @Test
    fun `parent stops during enter transition`() {
        val manager = manager().initialized()
        manager.onLaunched(State.RESUMED) // enter animation is still running

        manager.onParentLifecycleStateChanged(State.CREATED)
        assertThat(manager.lifecycle.currentState).isEqualTo(State.CREATED)

        manager.onParentLifecycleStateChanged(State.RESUMED)
        assertThat(manager.lifecycle.currentState).isEqualTo(State.STARTED)

        manager.onEnterTransitionFinished()
        assertThat(manager.lifecycle.currentState).isEqualTo(State.RESUMED)
    }

    @Test
    fun `screen stacked during enter transition resumes on pop back`() {
        // Forward to B during the enter animation of A, then back: A receives
        // EnterTransitionFinished while being in the STACKED phase.
        val manager = manager().initialized()
        manager.onLaunched(State.RESUMED)
        manager.onStacked()
        assertThat(manager.lifecycle.currentState).isEqualTo(State.CREATED)

        manager.onEnterTransitionFinished()

        assertThat(manager.lifecycle.currentState).isEqualTo(State.RESUMED)
    }

    @Test
    fun `stale exit transition callback on active screen is no-op`() {
        val manager = manager().initialized().resumed()

        manager.onExitTransitionFinished()

        assertThat(manager.lifecycle.currentState).isEqualTo(State.RESUMED)
        assertThat(manager.isFinishing).isFalse()
    }

    // endregion

    // region Configuration change

    @Test
    fun `host recreation keeps lifecycle registry and ViewModels`() {
        val manager = manager().initialized().resumed()
        val viewModel = manager.testViewModel()

        // Activity is recreated: the parent goes down to DESTROYED, the composition is disposed.
        manager.onParentLifecycleStateChanged(State.STARTED)
        manager.onParentLifecycleStateChanged(State.CREATED)
        manager.onParentLifecycleStateChanged(State.DESTROYED)
        manager.onDisposed()

        // The screen is only "detached": it is not destroyed, ViewModelStore is not cleared.
        assertThat(manager.lifecycle.currentState).isEqualTo(State.CREATED)
        assertThat(viewModel.cleared).isFalse()

        // New Activity: the screen enters the composition again, the registry is reused.
        manager.initialized()
        manager.onLaunched(State.RESUMED)
        assertThat(manager.lifecycle.currentState).isEqualTo(State.STARTED)
        manager.onEnterTransitionFinished()

        assertThat(manager.lifecycle.currentState).isEqualTo(State.RESUMED)
        assertThat(manager.testViewModel()).isSameInstanceAs(viewModel)
    }

    // endregion

    // region Lifecycle events
    // Verifies the sequence of events delivered by a real LifecycleRegistry.

    @Test
    fun `forward flow dispatches events in order`() {
        val manager = manager().initialized()
        val observer = manager.recordEvents()

        manager.onLaunched(State.RESUMED)
        assertThat(observer.events).containsExactly(Event.ON_CREATE, Event.ON_START).inOrder()

        manager.onEnterTransitionFinished()
        assertThat(observer.events)
            .containsExactly(Event.ON_CREATE, Event.ON_START, Event.ON_RESUME)
            .inOrder()
    }

    @Test
    fun `stacking and removal dispatch DESTROY exactly once`() {
        val manager = manager().initialized().resumed()
        val observer = manager.recordEvents().apply { events.clear() }

        manager.onStacked()
        assertThat(observer.events).containsExactly(Event.ON_PAUSE, Event.ON_STOP).inOrder()

        manager.onRemoved()
        manager.onExitTransitionFinished()
        assertThat(observer.events)
            .containsExactly(Event.ON_PAUSE, Event.ON_STOP, Event.ON_DESTROY)
            .inOrder()
    }

    @Test
    fun `destroyed and recreated parent does not dispatch ON_DESTROY`() {
        val manager = manager().initialized().resumed()
        val observer = manager.recordEvents().apply { events.clear() }

        // The old Activity is destroyed.
        manager.onParentLifecycleStateChanged(State.STARTED)
        manager.onParentLifecycleStateChanged(State.CREATED)
        manager.onParentLifecycleStateChanged(State.DESTROYED)
        manager.onDisposed()
        assertThat(observer.events).containsExactly(Event.ON_PAUSE, Event.ON_STOP).inOrder()

        // The new Activity brings the screen up gradually, like a real host:
        // composition in CREATED, then events of the new parent lifecycle.
        manager.initialized()
        manager.onLaunched(State.CREATED)
        manager.onParentLifecycleStateChanged(State.STARTED)
        manager.onParentLifecycleStateChanged(State.RESUMED)
        manager.onEnterTransitionFinished()

        assertThat(observer.events)
            .containsExactly(Event.ON_PAUSE, Event.ON_STOP, Event.ON_START, Event.ON_RESUME)
            .inOrder()
        assertThat(manager.lifecycle.currentState).isEqualTo(State.RESUMED)
    }

    // endregion

    // region SavedState

    @Test
    fun `saved state survives process recreation`() {
        val savedState = Bundle()
        val manager = manager().initialized(savedState).resumed()
        manager.savedStateRegistry.registerSavedStateProvider("test") {
            Bundle().apply { putInt("value", 42) }
        }

        // ON_STOP executes performSave into the Bundle of the host.
        manager.onParentLifecycleStateChanged(State.CREATED)

        // Process death: a new manager is restored from the same Bundle.
        val recreated = manager().initialized(savedState)

        val restored = recreated.savedStateRegistry.consumeRestoredStateForKey("test")
        assertThat(restored).isNotNull()
        assertThat(restored!!.getInt("value")).isEqualTo(42)
    }

    @Test
    fun `re-initializing the same holder does not re-restore the registry`() {
        // The holder survives a configuration change in LifecycleHolderStore, so initialize
        // is called again when a new host is attached.
        val savedState = Bundle()
        val manager = manager().initialized(savedState)
        assertThat(manager.savedStateRegistry.isRestored).isTrue()

        // Without the isRestored check the second performRestore would fail with
        // "SavedStateRegistry was already restored".
        manager.initialized(savedState)

        assertThat(manager.savedStateRegistry.isRestored).isTrue()
        // The holder remains functional.
        manager.resumed()
        assertThat(manager.lifecycle.currentState).isEqualTo(State.RESUMED)
    }

    // endregion

    // region forceDestroy

    @Test
    fun `forceDestroy clears ViewModels of never-launched holder`() {
        val manager = manager().initialized()
        val viewModel = manager.testViewModel()

        manager.forceDestroy()

        assertThat(viewModel.cleared).isTrue()
        assertThat(manager.lifecycle.currentState).isEqualTo(State.INITIALIZED)
    }

    @Test
    fun `forceDestroy destroys launched holder`() {
        val manager = manager().initialized().resumed()
        val viewModel = manager.testViewModel()

        manager.forceDestroy()

        assertThat(manager.lifecycle.currentState).isEqualTo(State.DESTROYED)
        assertThat(viewModel.cleared).isTrue()
    }

    // endregion
}
