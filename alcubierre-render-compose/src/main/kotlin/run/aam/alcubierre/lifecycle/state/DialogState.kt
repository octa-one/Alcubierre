package run.aam.alcubierre.lifecycle.state

import androidx.lifecycle.Lifecycle.State

/**
 * Pure model of the dialog state.
 * Simplified version of [ScreenState] without flags: a dialog has no animations and no backstack.
 */
internal data class DialogState(
    val lifecycleTarget: State,
    val parentLifecycleState: State,
    val launched: Boolean
) {

    companion object {
        val INITIAL = DialogState(
            lifecycleTarget = State.INITIALIZED,
            parentLifecycleState = State.INITIALIZED,
            launched = false
        )
    }
}

/**
 * Events handled by the dialog state machine.
 */
internal sealed interface DialogEvent {
    /** The dialog entered the composition. */
    data class Launched(val parentLifecycleState: State) : DialogEvent
    /** The dialog was removed. */
    data object Removed : DialogEvent
    /** The dialog left the composition. */
    data object Disposed : DialogEvent
    /** The lifecycle state of the parent changed. */
    data class ParentLifecycleStateChanged(val state: State) : DialogEvent
}

/**
 * Pure transition function: (current state, event) → new state.
 */
internal fun DialogState.transition(
    event: DialogEvent
): DialogState = when (event) {
    is DialogEvent.Launched -> onLaunched(event.parentLifecycleState)
    is DialogEvent.Removed -> onRemoved()
    is DialogEvent.Disposed -> onDisposed()
    is DialogEvent.ParentLifecycleStateChanged -> onParentLifecycleStateChanged(event.state)
}

private fun DialogState.onLaunched(parentState: State): DialogState {
    if (launched) return this

    check(parentState.isAtLeast(State.CREATED))

    return copy(
        lifecycleTarget = parentState,
        parentLifecycleState = parentState,
        launched = true
    )
}

private fun DialogState.onRemoved(): DialogState {
    if (!lifecycleTarget.isAtLeast(State.CREATED)) return this

    return copy(lifecycleTarget = State.DESTROYED)
}

private fun DialogState.onDisposed(): DialogState {
    return copy(launched = false)
}

private fun DialogState.onParentLifecycleStateChanged(
    state: State
): DialogState {
    if (!lifecycleTarget.isAtLeast(State.CREATED)) return this
    if (parentLifecycleState == state) return this

    // Destroying the host only moves the state to CREATED.
    // DESTROYED is reached only via onRemoved or LifecycleHolderStore.onCleared.
    return copy(
        parentLifecycleState = state,
        lifecycleTarget = state.coerceAtLeast(State.CREATED)
    )
}
