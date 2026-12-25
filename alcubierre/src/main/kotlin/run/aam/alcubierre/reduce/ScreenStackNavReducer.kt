package run.aam.alcubierre.reduce

import run.aam.alcubierre.action.AnyNavAction
import run.aam.alcubierre.action.Back
import run.aam.alcubierre.action.BackTo
import run.aam.alcubierre.action.BackToRoot
import run.aam.alcubierre.action.Forward
import run.aam.alcubierre.action.Replace
import run.aam.alcubierre.action.ReplaceRoot
import run.aam.alcubierre.screen.Screen
import run.aam.alcubierre.state.AnyScreenStack

/**
 * [NavReducer] for screen actions within a single stack. Responsible for [AnyScreenStack].
 *
 * Handles [Forward], [Back], [Replace], [BackTo], [BackToRoot] and [ReplaceRoot] actions
 * by changing the list of screens inside a single stack.
 *
 * @see ScreenRootNavReducer - the root NavReducer that delegates work to this one.
 */
public class ScreenStackNavReducer : NavReducer<AnyScreenStack> {

    override fun reduce(
        state: AnyScreenStack,
        action: AnyNavAction
    ): AnyScreenStack =
        when (action) {
            is Forward -> {
                state.modifyStack { addAll(action.screens) }
            }
            is Replace -> {
                state.modifyStack {
                    if (isNotEmpty()) removeAt(lastIndex)
                    addAll(action.screens)
                }
            }
            is Back -> {
                if (state.size > 1) {
                    state.modifyStack { removeAt(lastIndex) }
                } else {
                    state
                }
            }
            is BackTo -> {
                val i = state.indexOfLast { it.screenId == action.screen.screenId }
                if (i != -1) {
                    state.modifyStack {
                        repeat(lastIndex - i) { removeAt(lastIndex) }
                        if (action.inclusive) removeAt(lastIndex)
                    }
                } else {
                    state
                }
            }
            is BackToRoot -> {
                state.modifyStack {
                    val root = getOrNull(0)
                    clear()
                    if (root != null) add(root)
                }
            }
            is ReplaceRoot -> {
                action.screens
            }
            else -> {
                state
            }
    }

    private inline fun AnyScreenStack.modifyStack(update: MutableList<Screen>.() -> Unit): AnyScreenStack =
        toMutableList().apply(update)
}
