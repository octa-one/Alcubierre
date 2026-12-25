package run.aam.alcubierre.condition.reducer

import run.aam.alcubierre.action.AnyNavAction
import run.aam.alcubierre.action.NavActionRecorder
import run.aam.alcubierre.condition.NavCondition
import run.aam.alcubierre.condition.NavConditionFactory
import run.aam.alcubierre.condition.action.ResolveCondition
import run.aam.alcubierre.reduce.LinkedNavReducer
import run.aam.alcubierre.screen.Dialog
import run.aam.alcubierre.screen.Screen
import run.aam.alcubierre.state.AnyRootNavState

/**
 * Reducer for handling [ResolveCondition] actions.
 * Uses [NavConditionFactory] to create a [NavCondition]
 * and calls [NavCondition.resolve] to get the final action to be performed.
 *
 * The resolved action is reduced from the head of the reducer chain,
 * so [ConditionReducer] can be anywhere in it.
 * Placing it at the beginning avoids unnecessary reduce calls.
 */
public class ConditionReducer(
    private val conditionFactory: NavConditionFactory
) : LinkedNavReducer<AnyRootNavState>() {

    override fun reduce(state: AnyRootNavState, action: AnyNavAction): AnyRootNavState = when (action) {
        is ResolveCondition -> {
            val recorder = NavActionRecorder<Screen, Dialog>(state)
            val factory = conditionFactory.create(action.conditionalTarget)
            with(factory) {
                recorder.resolve(action.conditionalTarget)
            }
            when (recorder.actions.size) {
                0 -> state
                1 -> head.reduce(state, recorder.actions[0])
                else -> recorder.actions.fold(state) { foldState, foldAction -> head.reduce(foldState, foldAction) }
            }
        }
        else -> {
            next.reduce(state, action)
        }
    }
}
