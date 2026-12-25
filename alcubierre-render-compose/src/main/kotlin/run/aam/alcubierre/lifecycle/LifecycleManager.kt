package run.aam.alcubierre.lifecycle

import android.app.Application
import android.os.Bundle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidedValue
import androidx.lifecycle.Lifecycle

/**
 * A basic interface for managing the lifecycle of a screen or dialog.
 */
internal interface LifecycleManager {

    /**
     * Unique key of this destination.
     */
    val key: String

    /**
     * Array of composition locals to be provided with [CompositionLocalProvider].
     */
    val providedValues: Array<ProvidedValue<*>>

    /**
     * Initialization of LifecycleManager: saves references and restores SavedStateRegistry.
     * Called in composition before Content.
     * Idempotent: can be called multiple times due to recompositions.
     */
    fun initialize(application: Application, savedState: Bundle)

    /**
     * Called when this screen or dialog enters the composition (only after the composition is applied, see [LifecycleHandler]).
     * [parentLifecycleState] is the current lifecycle state of the parent (e.g. host Activity).
     */
    fun onLaunched(parentLifecycleState: Lifecycle.State)

    /**
     * Called when this screen or dialog leaves a composition.
     */
    fun onDisposed()

    /**
     * Called before this screen or dialog exits a composition.
     * For screens in the backstack, it will also be called if the screen no longer exists.
     */
    fun onRemoved()

    /**
     * Called when the parent's lifecycle state changes.
     */
    fun onParentLifecycleStateChanged(state: Lifecycle.State)
}

/**
 * An interface for managing the lifecycle of a screen.
 * Adds support for handling transition state and backstack push event.
 */
internal interface ScreenLifecycleManager : LifecycleManager {

    /**
     * Called when the screen is no longer visible, but can remain in the backstack.
     * The current implementation calls this method even if the screen has been removed.
     * In this case, [onStacked] is called after [onRemoved].
     */
    fun onStacked()

    /**
     * Called on the target screen when the transition is complete.
     * After this call, the target screen becomes fully visible.
     */
    fun onEnterTransitionFinished()

    /**
     * Called on the previous screen when the transition is complete.
     * After this call, the previous screen is no longer visible.
     */
    fun onExitTransitionFinished()
}

/**
 * An interface for managing the lifecycle of a dialog.
 */
internal typealias DialogLifecycleManager = LifecycleManager
