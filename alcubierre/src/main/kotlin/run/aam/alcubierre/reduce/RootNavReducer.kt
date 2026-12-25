package run.aam.alcubierre.reduce

import run.aam.alcubierre.action.AnyNavAction
import run.aam.alcubierre.action.ApplyState
import run.aam.alcubierre.action.Back
import run.aam.alcubierre.action.BackTo
import run.aam.alcubierre.action.BackToRoot
import run.aam.alcubierre.action.ClearStack
import run.aam.alcubierre.action.Forward
import run.aam.alcubierre.action.NewStack
import run.aam.alcubierre.action.Replace
import run.aam.alcubierre.action.ReplaceRoot
import run.aam.alcubierre.action.SelectStack
import run.aam.alcubierre.state.AnyRootNavState
import run.aam.alcubierre.state.AnyScreenStack
import run.aam.alcubierre.state.RootNavState

/**
 * [NavReducer] for screen specific actions. Responsible for [RootNavState].
 * For actions associated with a particular stack, forwards them to [stackReducer],
 * then updates [RootNavState] with the updated [AnyScreenStack] from [stackReducer].
 *
 * [NewStack] action creates a new stack in [RootNavState.stacks].
 * [SelectStack] action changes value of [RootNavState.currentStackId].
 * Make sure that [SelectStack.stackId] exists in [RootNavState].
 * [ClearStack] action removes stack from [RootNavState].
 * Make sure you do not remove current [RootNavState.currentStackId] stack.
 * [ApplyState] action returns a completely new state from [ApplyState.state].
 *
 * @param stackReducer [NavReducer] that can reduce [AnyScreenStack].
 */
public class ScreenRootNavReducer(
    private val stackReducer: NavReducer<AnyScreenStack> = ScreenStackNavReducer()
) : LinkedNavReducer<AnyRootNavState>() {

    override fun reduce(state: AnyRootNavState, action: AnyNavAction): AnyRootNavState = when (action) {
        is Forward, is Back, is Replace, is BackToRoot, is ReplaceRoot, is BackTo -> {
            state.modifyStack(state.currentStackId) { stackReducer.reduce(this, action) }
        }
        is NewStack -> {
            state.modifyStacks { put(action.stackId, action.screens) }
        }
        is SelectStack -> {
            if (state.currentStackId == action.stackId) {
                state
            } else {
                check(state.stacks.containsKey(action.stackId))
                state.copy(currentStackId = action.stackId)
            }
        }
        is ClearStack -> {
            if (state.stacks.containsKey(action.stackId)) {
                check(state.currentStackId != action.stackId)
                state.modifyStacks { remove(action.stackId) }
            } else {
                state
            }
        }
        is ApplyState -> {
            action.state
        }
        else -> {
            state
        }
    }

    private inline fun AnyRootNavState.modifyStack(id: Int, update: AnyScreenStack.() -> AnyScreenStack): AnyRootNavState =
        modifyStacks { put(id, requireNotNull(stacks[id]).update()) }

    private inline fun AnyRootNavState.modifyStacks(update: MutableMap<Int, AnyScreenStack>.() -> Unit): AnyRootNavState =
        copy(stacks = HashMap(stacks).apply(update))
}
