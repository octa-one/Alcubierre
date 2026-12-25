package run.aam.alcubierre.lifecycle

import android.os.Bundle
import androidx.lifecycle.Lifecycle.State
import com.google.common.truth.Truth.assertThat
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DefaultDialogLifecycleManagerTest {

    // region Helpers

    private fun manager(key: String = "dialog-key"): DefaultDialogLifecycleManager =
        DefaultDialogLifecycleManager(key, null, "TestDialog")

    private fun DefaultDialogLifecycleManager.initialized(savedState: Bundle = Bundle()) = apply {
        initialize(RuntimeEnvironment.getApplication(), savedState)
    }

    // endregion

    @Test
    fun `dialog is resumed immediately on launch`() {
        val manager = manager().initialized()

        manager.onLaunched(State.RESUMED)

        assertThat(manager.lifecycle.currentState).isEqualTo(State.RESUMED)
    }

    @Test
    fun `removed dialog is destroyed immediately`() {
        val manager = manager().initialized()
        manager.onLaunched(State.RESUMED)
        val viewModel = manager.testViewModel()

        manager.onRemoved()

        assertThat(manager.lifecycle.currentState).isEqualTo(State.DESTROYED)
        assertThat(viewModel.cleared).isTrue()
    }

    @Test
    fun `host recreation keeps dialog ViewModels`() {
        val manager = manager().initialized()
        manager.onLaunched(State.RESUMED)
        val viewModel = manager.testViewModel()

        // Activity is recreated: the parent goes down to DESTROYED, the composition is disposed.
        manager.onParentLifecycleStateChanged(State.CREATED)
        manager.onParentLifecycleStateChanged(State.DESTROYED)
        manager.onDisposed()

        assertThat(manager.lifecycle.currentState).isEqualTo(State.CREATED)
        assertThat(viewModel.cleared).isFalse()

        // New Activity: the dialog enters the composition again.
        manager.initialized()
        manager.onLaunched(State.RESUMED)

        assertThat(manager.lifecycle.currentState).isEqualTo(State.RESUMED)
        assertThat(manager.testViewModel()).isSameInstanceAs(viewModel)
    }

    @Test
    fun `forceDestroy clears ViewModels of never-launched holder`() {
        val manager = manager().initialized()
        val viewModel = manager.testViewModel()

        manager.forceDestroy()

        assertThat(viewModel.cleared).isTrue()
        assertThat(manager.lifecycle.currentState).isEqualTo(State.INITIALIZED)
    }
}
