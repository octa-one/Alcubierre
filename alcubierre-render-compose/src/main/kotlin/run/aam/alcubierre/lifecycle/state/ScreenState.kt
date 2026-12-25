package run.aam.alcubierre.lifecycle.state

import androidx.lifecycle.Lifecycle.State

/**
 * Pure model of the screen state.
 * Contains all the information needed to calculate the next state.
 */
internal data class ScreenState(
    val lifecycleTarget: State,
    val parentLifecycleState: State,
    val phase: Phase,
    val launched: Boolean
) {

    enum class Phase { ACTIVE, RESUMING, STACKED, FINISHING }

    companion object {
        val INITIAL = ScreenState(
            lifecycleTarget = State.INITIALIZED,
            parentLifecycleState = State.INITIALIZED,
            phase = Phase.ACTIVE,
            launched = false
        )
    }
}

/**
 * Events handled by the screen state machine.
 */
internal sealed interface ScreenEvent {
    /** The screen entered the composition. */
    data class Launched(val parentLifecycleState: State) : ScreenEvent
    /** The screen was covered by another screen (moved to the backstack). */
    data object Stacked : ScreenEvent
    /** The screen was removed from the stack. */
    data object Removed : ScreenEvent
    /** The screen left the composition. */
    data object Disposed : ScreenEvent
    /** The lifecycle state of the parent changed. */
    data class ParentLifecycleStateChanged(val state: State) : ScreenEvent
    /** The enter animation finished. */
    data object EnterTransitionFinished : ScreenEvent
    /** The exit animation finished. */
    data object ExitTransitionFinished : ScreenEvent
}

/**
 * Pure transition function: (current state, event) → new state.
 * Side effects (LifecycleRegistry, SavedState)
 * are applied by the caller based on the difference between the old and new states.
 */
internal fun ScreenState.transition(
    event: ScreenEvent
): ScreenState = when (event) {
    is ScreenEvent.Launched -> onLaunched(event.parentLifecycleState)
    is ScreenEvent.Stacked -> onStacked()
    is ScreenEvent.Removed -> onRemoved()
    is ScreenEvent.Disposed -> onDisposed()
    is ScreenEvent.ParentLifecycleStateChanged -> onParentLifecycleStateChanged(event.state)
    is ScreenEvent.EnterTransitionFinished -> onEnterTransitionFinished()
    is ScreenEvent.ExitTransitionFinished -> onExitTransitionFinished()
}

private fun ScreenState.onLaunched(parentState: State): ScreenState {
    if (launched) return this

    check(parentState.isAtLeast(State.CREATED))

    return if (parentState.isAtLeast(State.STARTED)) {
        copy(
            lifecycleTarget = parentState.coerceAtMost(State.STARTED),
            parentLifecycleState = parentState,
            phase = ScreenState.Phase.RESUMING,
            launched = true
        )
    } else {
        copy(
            lifecycleTarget = parentState,
            parentLifecycleState = parentState,
            phase = ScreenState.Phase.ACTIVE,
            launched = true
        )
    }
}

private fun ScreenState.onStacked(): ScreenState {
    if (!lifecycleTarget.isAtLeast(State.CREATED)) return this
    if (phase == ScreenState.Phase.FINISHING) return this

    return copy(
        lifecycleTarget = State.CREATED,
        phase = ScreenState.Phase.STACKED
    )
}

private fun ScreenState.onRemoved(): ScreenState {
    if (!lifecycleTarget.isAtLeast(State.CREATED)) return this

    return if (lifecycleTarget == State.CREATED) {
        copy(
            lifecycleTarget = State.DESTROYED,
            phase = ScreenState.Phase.ACTIVE
        )
    } else {
        copy(
            lifecycleTarget = State.CREATED,
            phase = ScreenState.Phase.FINISHING
        )
    }
}

private fun ScreenState.onDisposed(): ScreenState {
    return copy(launched = false)
}

private fun ScreenState.onParentLifecycleStateChanged(
    state: State
): ScreenState {
    if (!lifecycleTarget.isAtLeast(State.CREATED)) return this
    if (parentLifecycleState == state) return this

    val newTarget = when (phase) {
        ScreenState.Phase.ACTIVE -> state
        ScreenState.Phase.RESUMING -> state.coerceAtMost(State.STARTED)
        ScreenState.Phase.STACKED,
        ScreenState.Phase.FINISHING -> state.coerceAtMost(State.CREATED)
    }

    // Destroying the host only moves the state to CREATED.
    // DESTROYED is reached only via onRemoved or LifecycleHolderStore.onCleared.
    return copy(
        parentLifecycleState = state,
        lifecycleTarget = newTarget.coerceAtLeast(State.CREATED)
    )
}

private fun ScreenState.onEnterTransitionFinished(): ScreenState {
    return when (phase) {
        ScreenState.Phase.RESUMING,
        ScreenState.Phase.STACKED -> copy(
            lifecycleTarget = State.RESUMED.coerceAtMost(parentLifecycleState),
            phase = ScreenState.Phase.ACTIVE
        )
        else -> this
    }
}

private fun ScreenState.onExitTransitionFinished(): ScreenState {
    if (phase != ScreenState.Phase.FINISHING) return this

    return copy(
        lifecycleTarget = State.DESTROYED,
        phase = ScreenState.Phase.ACTIVE
    )
}
