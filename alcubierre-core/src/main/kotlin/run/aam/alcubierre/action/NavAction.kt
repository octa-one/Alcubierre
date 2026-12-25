package run.aam.alcubierre.action

import run.aam.alcubierre.screen.Dialog
import run.aam.alcubierre.screen.Screen
import run.aam.alcubierre.state.RootNavState

/**
 * Base interface for navigation actions.
 * Action can describe any transformation for [RootNavState].
 */
public interface NavAction<out S : Screen, out D : Dialog>

/** [NavAction] with erased type parameters, primarily for use in [NavReducer][run.aam.alcubierre.reduce.NavReducer] signatures. */
public typealias AnyNavAction = NavAction<Screen, Dialog>
