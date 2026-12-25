package run.aam.alcubierre.screen

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.Stable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * A class to register the effect of closing a dialog.
 *
 * A dialog can be closed in two ways:
 * 1) By user interaction, for example, by clicking outside the dialog.
 * The dialog hides itself in this case.
 * You only have to update the state in the onDismissRequest callback after the dialog is completely closed.
 * 2) By a navigation action, which changes the state without any interaction.
 * To hide the dialog with an animation, the library needs access to the dialog state.
 * [ComposeDialog] can be any kind of dialog,
 * so you need to register an action that hides it and waits until it is hidden.
 *
 * Consider writing your own extensions or
 * base implementations of [ComposeDialog] for your specific dialogs (e.g. ModalBottomSheet, AlertDialog, etc.).
 */
@Stable
public class HideRequest(
    private val ownerName: String
) {

    private var action: (suspend () -> Unit)? = null

    internal suspend fun hide() {
        val action = action
        if (action == null) {
            Log.w(
                TAG,
                "HideRequest.HideEffect has not been registered " +
                        "for ${ownerName.substringAfterLast('.')}. " +
                        "The dialog was immediately dismissed without a hiding animation."
            )
            return
        }

        try {
            action()
        } catch (_: CancellationException) {
            // If the render itself is cancelled, the cancellation is propagated.
            // Otherwise only the animation was interrupted (e.g. SheetState.hide() throws when the user drags the sheet).
            // The dialog is already removed from the state, so it is closed without waiting for the animation.
            currentCoroutineContext().ensureActive()
        }
    }

    /**
     * Registers a suspend [action] to be called when the dialog needs to hide with animation.
     * The action should animate the dialog to its hidden state and return once complete.
     * Must be called inside [ComposeDialog.Content] to properly register and unregister with the lifecycle.
     */
    @Composable
    @NonRestartableComposable
    public fun HideEffect(action: suspend () -> Unit) {
        DisposableEffect(this) {
            this@HideRequest.action = action
            onDispose { this@HideRequest.action = null }
        }
    }

    /**
     * Convenience method that registers an immediate (no-animation) hide effect.
     * Use this when the dialog does not need a closing animation.
     */
    @Composable
    @NonRestartableComposable
    public fun ImmediateHideEffect() {
        HideEffect(ImmediateAction)
    }
}

private val ImmediateAction: suspend () -> Unit = { }
private const val TAG = "Alcubierre"
