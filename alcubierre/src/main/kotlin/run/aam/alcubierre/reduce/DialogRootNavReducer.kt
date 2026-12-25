package run.aam.alcubierre.reduce

import run.aam.alcubierre.action.AnyNavAction
import run.aam.alcubierre.action.Back
import run.aam.alcubierre.action.DismissDialog
import run.aam.alcubierre.action.ShowDialog
import run.aam.alcubierre.state.AnyDialogQueue
import run.aam.alcubierre.state.AnyRootNavState
import run.aam.alcubierre.state.RootNavState

/**
 * [NavReducer] for dialog specific actions. Responsible for [RootNavState].
 * Forwards actions to [dialogReducer] and updates [RootNavState]
 * with the updated [AnyDialogQueue] from [dialogReducer].
 *
 * [Back] action closes the current dialog, the same as [DismissDialog].
 *
 * @param dialogReducer [NavReducer] that can reduce [AnyDialogQueue].
 * @param closeDialogsOnActions Whether dialogs should be closed on navigation actions.
 * If false, it will be possible to update screens under dialogs.
 */
public class DialogRootNavReducer(
    private val dialogReducer: NavReducer<AnyDialogQueue> = DialogNavReducer(),
    private val closeDialogsOnActions: Boolean = true
) : LinkedNavReducer<AnyRootNavState>() {

    override fun reduce(state: AnyRootNavState, action: AnyNavAction): AnyRootNavState = when (action) {
        is ShowDialog, DismissDialog -> {
            state.copy(dialogs = dialogReducer.reduce(state.dialogs, action))
        }
        is Back -> { // Back first closes the dialog if it is displayed.
            if (state.dialogs.isEmpty()) {
                next.reduce(state, action)
            } else {
                state.copy(dialogs = dialogReducer.reduce(state.dialogs, DismissDialog))
            }
        }
        else -> {
            if (!closeDialogsOnActions || state.dialogs.isEmpty()) {
                next.reduce(state, action)
            } else {
                // The remaining actions are processed by reducers chain, but the dialog will be closed.
                next.reduce(state.copy(dialogs = emptyList()), action)
            }
        }
    }
}
