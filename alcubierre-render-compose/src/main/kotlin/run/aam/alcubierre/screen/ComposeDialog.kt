@file:Suppress("LeakingThis")

package run.aam.alcubierre.screen

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.Stable
import run.aam.alcubierre.annotation.AlcubierreInternalApi
import run.aam.alcubierre.screen.extra.ExtrasContainer
import run.aam.alcubierre.screen.extra.LazyExtrasContainer

/**
 * [Dialog] implementation for Compose.
 * The library does not force a specific dialog UI,
 * so you must provide it with hiding behavior, see [HideRequest].
 *
 * The dialog does not own its lifecycle: the corresponding manager
 * ([run.aam.alcubierre.lifecycle.DefaultDialogLifecycleManager]) is created and kept by the render
 * in [run.aam.alcubierre.lifecycle.LifecycleHolderStore], which is scoped to the host,
 * and is identified by [dialogId].
 *
 * Example:
 * ```
 * class SomeDialog : ComposeDialog() {
 *
 *     @Composable
 *     override fun Content(hideRequest: HideRequest, onDismissRequest: () -> Unit) {
 *         val state = rememberModalBottomSheetState()
 *         hideRequest.HideEffect { state.hide() } // This step is important!
 *     }
 * }
 * ```
 */
@Stable
public abstract class ComposeDialog : Dialog(), ExtrasContainer by LazyExtrasContainer() {

    internal val hideRequest = HideRequest(this.javaClass.name)

    /**
     * Priority of the dialog in the queue.
     * Priority handling depends on the implementation of the reducer.
     * The default implementation assumes that the visible dialog has the highest priority.
     */
    override val priority: Int = 5

    /**
     * Default arguments that should be passed to SavedStateHandle.
     * For example, you can return arguments of a screen constructor for later use in a ViewModel.
     */
    public open fun getSavedStateDefaultArguments(): Bundle? = null

    /**
     * Composable content of this dialog. Called by the render when this dialog is visible.
     *
     * @param hideRequest Used to register a hiding animation effect. See [HideRequest.HideEffect].
     * @param onDismissRequest Callback to update the navigation state after the dialog is dismissed by the user
     *   (e.g. by tapping outside). Call this after the dialog has fully closed.
     */
    @Composable
    public abstract fun Content(hideRequest: HideRequest, onDismissRequest: () -> Unit)

    /**
     * Internal API for creating base dialogs with some additional logic / decorations.
     */
    @Composable
    @NonRestartableComposable
    @AlcubierreInternalApi
    public open fun DecoratedContent(hideRequest: HideRequest, onDismissRequest: () -> Unit) {
        Content(hideRequest, onDismissRequest)
    }
}
