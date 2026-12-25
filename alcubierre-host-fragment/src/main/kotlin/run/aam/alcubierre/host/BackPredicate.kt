package run.aam.alcubierre.host

import run.aam.alcubierre.state.FragmentRootNavState

/**
 * Predicate that tells whether the system back is available for [AlcubierreNavDriveFragment].
 *
 * The semantics of the Back action are defined by the reducer chain that the application passes
 * to [AlcubierreNavDriveFragment.initialize], so the host cannot figure them out on its own.
 * When the predicate returns false, the system back is not intercepted and is handled in the standard way (e.g. closes the Activity).
 *
 * Passed via extras during initialization:
 * ```
 * navDriveFragment.initialize(
 *     reducer = reducer,
 *     initialState = state,
 *     extras = mapOf(BackPredicate::class to BackPredicate { ... })
 * )
 * ```
 */
public fun interface BackPredicate {

    public fun canGoBack(state: FragmentRootNavState): Boolean

    public companion object {

        /**
         * Default implementation that corresponds to the standard set of reducers:
         * Back closes the visible dialog ([DialogRootNavReducer][run.aam.alcubierre.reduce.DialogRootNavReducer])
         * or pops the top screen of the current stack ([ScreenStackNavReducer][run.aam.alcubierre.reduce.ScreenStackNavReducer]) and does nothing at the root of the stack.
         */
        public val DEFAULT: BackPredicate = BackPredicate { state ->
            state.dialogs.isNotEmpty() || state.currentStack.size > 1
        }
    }
}
