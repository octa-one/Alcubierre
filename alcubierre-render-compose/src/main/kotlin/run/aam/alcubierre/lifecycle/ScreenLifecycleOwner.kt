package run.aam.alcubierre.lifecycle

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * [LifecycleOwner] that tells whether the screen is being destroyed.
 *
 * `LifecycleEventEffect` cannot listen for Lifecycle.Event.ON_DESTROY,
 * because the composition ends before this event is sent (see the documentation on Lifecycle in Compose).
 * Check [isFinishing] at ON_STOP instead.
 *
 * @property isFinishing true if the screen is being destroyed, similar to `Activity.isFinishing`.
 */
public interface ScreenLifecycleOwner : LifecycleOwner {

    /**
     * Whether the screen is in the process of finishing and will be destroyed after ON_STOP.
     */
    public val isFinishing: Boolean
}

/**
 * Wrapper for [LocalLifecycleOwner] to get [ScreenLifecycleOwner] instead of a regular LifecycleOwner.
 */
public object LocalScreenLifecycleOwner {

    public val current: ScreenLifecycleOwner
        @ReadOnlyComposable
        @Composable
        get() = requireNotNull(LocalLifecycleOwner.current as? ScreenLifecycleOwner) { "No ScreenLifecycleOwner provided" }
}
