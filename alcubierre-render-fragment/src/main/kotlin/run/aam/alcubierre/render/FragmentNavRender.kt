package run.aam.alcubierre.render

import android.os.Bundle

/**
 * Base interface for renders based on FragmentManager.
 *
 * Renders have their own state, because the host state cannot always be rendered immediately.
 * For example, the states will be different when the application is in the background.
 */
public interface FragmentNavRender<T> {

    /**
     * Issues commands to FragmentManager to represent [state].
     */
    public fun render(state: T)

    /**
     * Saves the current state of the render.
     */
    public fun saveState(outState: Bundle)

    /**
     * Restores the last state of the render from the `savedInstanceState` bundle.
     */
    public fun restoreState(savedState: Bundle?)
}
