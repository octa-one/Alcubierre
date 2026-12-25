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
 * [Screen] implementation for Compose.
 *
 * The screen does not own its lifecycle: the corresponding manager
 * ([run.aam.alcubierre.lifecycle.DefaultScreenLifecycleManager]) is created and kept by the render
 * in [run.aam.alcubierre.lifecycle.LifecycleHolderStore], which is scoped to the host, and is identified
 * by [screenId]. This allows the screen to live outside of the presentation (e.g. in a DI singleton)
 * without binding a one-time LifecycleRegistry to it.
 *
 * Example:
 * ```
 * class SomeScreen : ComposeScreen() {
 *
 *     @Composable
 *     override fun Content() { }
 * }
 * ```
 */
@Stable
public abstract class ComposeScreen : Screen(), ExtrasContainer by LazyExtrasContainer() {

    /**
     * Default arguments that should be passed to SavedStateHandle.
     * For example, you can return arguments of a screen constructor for later use in a ViewModel.
     */
    public open fun getSavedStateDefaultArguments(): Bundle? = null

    /**
     * Composable content of this screen. Called by the render when this screen is visible.
     */
    @Composable
    public abstract fun Content()

    /**
     * Internal API for creating base screens with some additional logic / decorations.
     */
    @Composable
    @NonRestartableComposable
    @AlcubierreInternalApi
    public open fun DecoratedContent() {
        Content()
    }
}
