package run.aam.alcubierre

import android.os.Bundle
import kotlinx.coroutines.flow.StateFlow
import run.aam.alcubierre.action.NavAction
import run.aam.alcubierre.reduce.NavReducer
import run.aam.alcubierre.screen.Dialog
import run.aam.alcubierre.screen.Screen
import run.aam.alcubierre.state.AnyRootNavState
import run.aam.alcubierre.state.RootNavState
import kotlin.reflect.KClass

/**
 * Base interface of navigation entrypoint.
 *
 * Library consists of 3 base components:
 *  - [NavReducer]: transforms [RootNavState] according to [NavAction].
 *  - Render: translate commands to android framework (e.g. FragmentManager) for rendering specific [RootNavState].
 *    Does not have a base class, as implementation is highly dependent on the UI framework (e.g. Compose or FragmentManager).
 *  - [NavDriveOwner]: class that stores the current state. It is an entry point for dispatching navigation commands.
 *
 * [state] - current navigation state
 * [dispatch] - method for [NavAction] application
 */
public interface NavDrive<S : Screen, D : Dialog> {

    /**
     * Current navigation state.
     */
    public val state: RootNavState<S, D>

    /**
     * Dispatch new navigation action.
     *
     * Behavior of the default implementation:
     * * [dispatch] should be called on the main thread.
     * * [dispatch] can be called any time regardless of the application lifecycle.
     * If actions are dispatched after onSaveInstanceState,
     * they will not be saved in case of process death (similar to the behavior of commitAllowingStateLoss).
     * This is usually not a problem if the navigation events come from the UI.
     * But you can alter this behavior by implementing custom lifecycle-aware NavDriveOwner
     * or NavDrive extensions, eg 'forwardDisallowStateLoss'.
     */
    public fun dispatch(action: NavAction<S, D>)
}

/**
 * Base interface of navigation owner.
 */
public interface NavDriveOwner<S : Screen, D : Dialog> : NavDrive<S, D> {

    /**
     * Observable navigation state.
     */
    public val stateFlow: StateFlow<RootNavState<S, D>>

    /**
     * NavDriveOwner initialization. Should be called before any [dispatch] methods.
     * @param reducer Head of the reducers linked list. All actions will be passed to this reducer.
     * @param initialState Initial state of navigation. Will be shown if there is no restored state.
     * @param extras Map with additional parameters. Supported parameters depend on specific implementation.
     */
    public fun initialize(
        reducer: NavReducer<AnyRootNavState>,
        initialState: RootNavState<S, D>,
        extras: Map<KClass<*>, Any> = emptyMap()
    )

    /**
     * Should not be called directly by user's code.
     * This method will be invoked when the dialog is dismissed by user interaction and not by changing NavDrive state.
     * Implementations should update their state without any interceptions.
     */
    public fun requestDismissDialog()

    /**
     * Saving current NavDrive state.
     */
    public fun saveState(outState: Bundle)

    /**
     * Restore saved state of NavDrive.
     *
     * When NavDriveOwner is managed manually (created in DI/Activity, without `rememberNavDriveOwner`):
     * * Call [restoreState] before the first composition of the render (e.g. in `Activity.onCreate` before `setContent`).
     * * Restore the state with [restoreState] instead of building the initial stack again.
     *   [restoreState] keeps the original `screenId` values, which are used to bind the per-screen saved state
     *   (`SavedStateHandle` of a screen) back to its screen. If the stack is built from new instances,
     *   they get new `screenId` values and the saved ViewModel state is silently lost,
     *   even though the stack itself looks restored.
     */
    public fun restoreState(savedState: Bundle?)
}
