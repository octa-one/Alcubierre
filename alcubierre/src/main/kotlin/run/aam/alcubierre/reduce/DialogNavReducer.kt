package run.aam.alcubierre.reduce

import run.aam.alcubierre.action.AnyNavAction
import run.aam.alcubierre.action.DismissDialog
import run.aam.alcubierre.action.ShowDialog
import run.aam.alcubierre.screen.Dialog
import run.aam.alcubierre.state.AnyDialogQueue

/**
 * [NavReducer] for dialog specific actions. Responsible for [AnyDialogQueue].
 *
 * [ShowDialog] action inserts a new dialog into the queue based on [Dialog.priority],
 * but the current visible dialog will not be closed even if it has a lower priority than the new one.
 * Visible dialog has the highest priority value.
 *
 * [DismissDialog] action removes the current (first) dialog from the queue.
 */
public class DialogNavReducer : NavReducer<AnyDialogQueue> {

    override fun reduce(state: AnyDialogQueue, action: AnyNavAction): AnyDialogQueue = when (action) {
        is ShowDialog -> {
            if (state.isEmpty()) {
                listOf(action.dialog)
            } else {
                val fromIndex = if (state.first().isShowing) 1 else 0
                var insertIndex = state.size
                for (i in fromIndex until state.size) {
                    if (state[i].priority < action.dialog.priority) {
                        insertIndex = i
                        break
                    }
                }
                state.modifyQueue { add(insertIndex, action.dialog) }
            }
        }
        is DismissDialog -> {
            if (state.size <= 1) {
                emptyList()
            } else {
                state.modifyQueue { removeAt(0) }
            }
        }
        else -> state
    }

    private inline fun AnyDialogQueue.modifyQueue(update: MutableList<Dialog>.() -> Unit): AnyDialogQueue =
        toMutableList().apply(update)
}
