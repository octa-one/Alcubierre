package run.aam.alcubierre.lifecycle

import android.os.Bundle
import androidx.compose.runtime.Stable
import androidx.compose.ui.util.fastForEach
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import run.aam.alcubierre.state.ComposeRootNavState
import java.util.WeakHashMap

/**
 * Store of lifecycle holders of screens and dialogs, scoped to the [ViewModelStore] of the host.
 */
@Stable
internal class LifecycleHolderStore : ViewModel() {

    private val screens = mutableMapOf<String, DefaultScreenLifecycleManager>()
    private val dialogs = mutableMapOf<String, DefaultDialogLifecycleManager>()

    // The last state whose diff was processed by the render (disposeUnusedScreens/disposeDialog).
    // Kept in this ViewModel to survive host recreation.
    // NavDrive is the key, so that several renders under one host do not break each other's diffs.
    private val lastRenderedStates = WeakHashMap<Any, ComposeRootNavState>()

    /** Returns the last processed state for the given [navDrive]. */
    fun lastRenderedState(navDrive: Any): ComposeRootNavState? =
        lastRenderedStates[navDrive]

    /** Remembers the processed state for the given [navDrive]. */
    fun rememberRenderedState(navDrive: Any, state: ComposeRootNavState) {
        lastRenderedStates[navDrive] = state
    }

    /** Returns an existing screen holder or creates a new one. */
    fun screen(key: String, name: String, defaultArguments: Bundle?): DefaultScreenLifecycleManager =
        screens.getOrPut(key) {
            DefaultScreenLifecycleManager(key, defaultArguments, name)
                .removeFromMapWhenDestroyed { screens.remove(key) }
        }

    /** Returns an existing dialog holder or creates a new one. */
    fun dialog(key: String, name: String, defaultArguments: Bundle?): DefaultDialogLifecycleManager =
        dialogs.getOrPut(key) {
            DefaultDialogLifecycleManager(key, defaultArguments, name)
                .removeFromMapWhenDestroyed { dialogs.remove(key) }
        }

    /**
     * The composition that created the screen holder was abandoned without being applied.
     * The holder is removed only if it has never been launched: a holder that survived recreation
     * (CREATED) could also end up in an abandoned composition, and it must not be touched.
     */
    fun abandonScreen(key: String) {
        val manager = screens[key] ?: return
        if (manager.neverLaunched) {
            screens.remove(key)
            manager.forceDestroy()
        }
    }

    /** Same as [abandonScreen], but for a dialog. */
    fun abandonDialog(key: String) {
        val manager = dialogs[key] ?: return
        if (manager.neverLaunched) {
            dialogs.remove(key)
            manager.forceDestroy()
        }
    }

    /** Returns an existing screen holder without creating a new one (for sending lifecycle events). */
    fun peekScreen(key: String): DefaultScreenLifecycleManager? = screens[key]

    /** Returns an existing dialog holder without creating a new one. */
    fun peekDialog(key: String): DefaultDialogLifecycleManager? = dialogs[key]

    /**
     * The host (Activity or parent screen) is finishing, so all holders are destroyed.
     * Not called on configuration changes, so holders survive recreation.
     */
    override fun onCleared() {
        // A copy, because remove is called during forceDestroy, see removeFromMapWhenDestroyed.
        screens.values.toList().fastForEach { it.forceDestroy() }
        dialogs.values.toList().fastForEach { it.forceDestroy() }
        screens.clear()
        dialogs.clear()
    }

    /**
     * The holder removes itself from the map as soon as it reaches DESTROYED, no matter whether
     * it was caused by leaving the backstack or by [onCleared]. The store observes the lifecycle
     * of the holder, so the holder does not need a reference back to the store.
     */
    private inline fun <T : LifecycleOwner> T.removeFromMapWhenDestroyed(crossinline remove: () -> Unit): T = apply {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                remove()
            }
        })
    }
}
