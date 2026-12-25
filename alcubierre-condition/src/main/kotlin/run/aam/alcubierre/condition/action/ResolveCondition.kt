package run.aam.alcubierre.condition.action

import run.aam.alcubierre.NavDrive
import run.aam.alcubierre.action.NavAction
import run.aam.alcubierre.condition.ConditionalTarget
import run.aam.alcubierre.condition.reducer.ConditionReducer
import run.aam.alcubierre.screen.Dialog
import run.aam.alcubierre.screen.Screen

/**
 * Action to resolve a conditional target.
 * @see ConditionalTarget
 * @see ConditionReducer
 */
public data class ResolveCondition<S : Screen, D : Dialog>(val conditionalTarget: ConditionalTarget): NavAction<S, D>

/**
 * Extension to dispatch action [ResolveCondition].
 */
public fun <S : Screen, D : Dialog> NavDrive<S, D>.resolveCondition(conditionalTarget: ConditionalTarget): Unit =
    dispatch(ResolveCondition(conditionalTarget))
