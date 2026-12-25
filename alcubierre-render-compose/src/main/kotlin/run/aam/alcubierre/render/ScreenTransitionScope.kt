package run.aam.alcubierre.render

import run.aam.alcubierre.screen.ComposeScreen

/**
 * Inputs for a transition.
 * Allows customizing the transition for specific screens.
 * @param initialScreen The current screen to be replaced, or null if there is no screen in the initial state.
 * @param targetScreen The screen to be shown, or null if there is no screen in the target state.
 */
public class ScreenTransitionScope(
    public val initialScreen: ComposeScreen?,
    public val targetScreen: ComposeScreen?
)
