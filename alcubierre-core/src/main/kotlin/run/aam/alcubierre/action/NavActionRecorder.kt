package run.aam.alcubierre.action

import run.aam.alcubierre.NavDrive
import run.aam.alcubierre.screen.Dialog
import run.aam.alcubierre.screen.Screen
import run.aam.alcubierre.state.RootNavState

/**
 * Utility class for recording multiple [NavAction]s for simultaneous dispatching.
 * Implements [NavDrive] so that action extension functions (e.g. [forward][run.aam.alcubierre.action.forward])
 * can be used inside the recording block.
 *
 * Used internally by [Batch][run.aam.alcubierre.action.Batch] and
 * [ConditionReducer][run.aam.alcubierre.condition.reducer.ConditionReducer].
 *
 * @param state The current state snapshot available during recording.
 */
public class NavActionRecorder<S : Screen, D : Dialog> (
    override val state: RootNavState<S, D>
) : NavDrive<S, D> {

    private val _actions = mutableListOf<NavAction<S, D>>()

    /** The recorded actions in the order they were dispatched. */
    public val actions: List<NavAction<S, D>> get() = _actions.toList()

    override fun dispatch(action: NavAction<S, D>) {
        _actions.add(action)
    }
}
