package run.aam.alcubierre.lifecycle

import android.os.Bundle
import androidx.lifecycle.Lifecycle.State
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import com.google.common.truth.Truth.assertThat
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LifecycleHolderStoreTest {

    // region Helpers

    /** Store scoped to the ViewModelStore of the host, like viewModel() does in the render. */
    private class Host : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
        val holderStore: LifecycleHolderStore =
            ViewModelProvider(this, ViewModelProvider.NewInstanceFactory())[LifecycleHolderStore::class.java]

        /** Real finish of the host: ComponentActivity clears ViewModelStore in onDestroy when isFinishing. */
        fun finish() = viewModelStore.clear()
    }

    private fun LifecycleHolderStore.launchedScreen(key: String): DefaultScreenLifecycleManager =
        screen(key, "TestScreen", null).apply {
            initialize(RuntimeEnvironment.getApplication(), Bundle())
            onLaunched(State.RESUMED)
            onEnterTransitionFinished()
        }

    // endregion

    @Test
    fun `same key returns same holder`() {
        val host = Host()

        val first = host.holderStore.screen("key", "TestScreen", null)
        val second = host.holderStore.screen("key", "TestScreen", null)

        assertThat(second).isSameInstanceAs(first)
    }

    @Test
    fun `destroyed holder is evicted and replaced with fresh one`() {
        val host = Host()
        val manager = host.holderStore.launchedScreen("key")

        // The screen leaves the backstack: the holder is destroyed after the exit animation.
        manager.onRemoved()
        manager.onExitTransitionFinished()
        assertThat(manager.lifecycle.currentState).isEqualTo(State.DESTROYED)

        // Adding the same screen again gets a new functional holder.
        val recreated = host.holderStore.screen("key", "TestScreen", null)
        assertThat(recreated).isNotSameInstanceAs(manager)
        assertThat(recreated.lifecycle.currentState).isEqualTo(State.INITIALIZED)
    }

    @Test
    fun `abandonScreen removes never-launched holder and clears its ViewModels`() {
        val host = Host()
        val manager = host.holderStore.screen("key", "TestScreen", null)
        manager.initialize(RuntimeEnvironment.getApplication(), Bundle())
        val viewModel = manager.testViewModel()

        host.holderStore.abandonScreen("key")

        assertThat(viewModel.cleared).isTrue()
        assertThat(host.holderStore.screen("key", "TestScreen", null)).isNotSameInstanceAs(manager)
    }

    @Test
    fun `abandonScreen keeps holder that was launched`() {
        val host = Host()
        val manager = host.holderStore.launchedScreen("key")

        host.holderStore.abandonScreen("key")

        assertThat(host.holderStore.screen("key", "TestScreen", null)).isSameInstanceAs(manager)
        assertThat(manager.lifecycle.currentState).isEqualTo(State.RESUMED)
    }

    @Test
    fun `host finish destroys all holders`() {
        val host = Host()
        val screenManager = host.holderStore.launchedScreen("screen")
        val screenViewModel = screenManager.testViewModel()
        val dialogManager = host.holderStore.dialog("dialog", "TestDialog", null).apply {
            initialize(RuntimeEnvironment.getApplication(), Bundle())
            onLaunched(State.RESUMED)
        }

        host.finish()

        assertThat(screenManager.lifecycle.currentState).isEqualTo(State.DESTROYED)
        assertThat(screenViewModel.cleared).isTrue()
        assertThat(dialogManager.lifecycle.currentState).isEqualTo(State.DESTROYED)
    }

    @Test
    fun `nested render holders are destroyed with parent screen`() {
        val host = Host()
        val outerScreen = host.holderStore.launchedScreen("outer")
        // Nested render: its store is scoped to the ViewModelStore of the screen,
        // because viewModel() in the render is resolved via LocalViewModelStoreOwner.
        val nestedStore =
            ViewModelProvider(outerScreen, ViewModelProvider.NewInstanceFactory())[LifecycleHolderStore::class.java]
        val innerScreen = nestedStore.launchedScreen("inner")
        val innerViewModel = innerScreen.testViewModel()

        // The outer screen leaves the backstack: destruction cascades through clearing of ViewModelStore.
        outerScreen.onRemoved()
        outerScreen.onExitTransitionFinished()

        assertThat(innerScreen.lifecycle.currentState).isEqualTo(State.DESTROYED)
        assertThat(innerViewModel.cleared).isTrue()
    }

    @Test
    fun `nested render holders survive host recreation`() {
        val host = Host()
        val outerScreen = host.holderStore.launchedScreen("outer")
        val nestedStore =
            ViewModelProvider(outerScreen, ViewModelProvider.NewInstanceFactory())[LifecycleHolderStore::class.java]
        val innerScreen = nestedStore.launchedScreen("inner")
        val innerViewModel = innerScreen.testViewModel()

        // Activity is recreated: the outer screen goes down to CREATED,
        // the nested screen gets the same through its parent lifecycle (the outer screen).
        outerScreen.onParentLifecycleStateChanged(State.DESTROYED)
        innerScreen.onParentLifecycleStateChanged(outerScreen.lifecycle.currentState)
        innerScreen.onDisposed()
        outerScreen.onDisposed()

        assertThat(innerScreen.lifecycle.currentState).isEqualTo(State.CREATED)
        assertThat(innerViewModel.cleared).isFalse()

        // New Activity: the whole hierarchy is brought up again.
        outerScreen.onLaunched(State.RESUMED)
        outerScreen.onEnterTransitionFinished()
        innerScreen.onLaunched(outerScreen.lifecycle.currentState)
        innerScreen.onEnterTransitionFinished()

        assertThat(innerScreen.lifecycle.currentState).isEqualTo(State.RESUMED)
        assertThat(innerScreen.testViewModel()).isSameInstanceAs(innerViewModel)
    }

    @Test
    fun `screen living longer than host gets fresh holder in new host`() {
        // Regression of the original crash: Screen is stored in DI and outlives the Activity.
        // The old design reused a destroyed LifecycleRegistry → no event up from DESTROYED.
        val screenKey = "long-living-screen"

        val firstHost = Host()
        val firstManager = firstHost.holderStore.launchedScreen(screenKey)
        firstHost.finish()
        assertThat(firstManager.lifecycle.currentState).isEqualTo(State.DESTROYED)

        // A new host renders the same Screen (same key): the holder is created again and works.
        val secondHost = Host()
        val secondManager = secondHost.holderStore.launchedScreen(screenKey)

        assertThat(secondManager).isNotSameInstanceAs(firstManager)
        assertThat(secondManager.lifecycle.currentState).isEqualTo(State.RESUMED)
    }
}
