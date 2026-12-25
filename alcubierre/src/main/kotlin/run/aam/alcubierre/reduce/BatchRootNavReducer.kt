package run.aam.alcubierre.reduce

import run.aam.alcubierre.action.AnyNavAction
import run.aam.alcubierre.action.Batch
import run.aam.alcubierre.state.AnyRootNavState

/**
 * [NavReducer] for [Batch] action.
 * Reduces every recorded action from the head of the chain, so Batch actions can be nested.
 */
public class BatchRootNavReducer : LinkedNavReducer<AnyRootNavState>() {

    override fun reduce(state: AnyRootNavState, action: AnyNavAction): AnyRootNavState =
        when (action) {
            is Batch -> {
                action.actions.fold(state) { foldState, foldAction -> head.reduce(foldState, foldAction) }
            }
            else -> {
                next.reduce(state, action)
            }
        }
}
