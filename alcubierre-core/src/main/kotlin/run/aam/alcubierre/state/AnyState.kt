package run.aam.alcubierre.state

import run.aam.alcubierre.screen.Dialog
import run.aam.alcubierre.screen.Screen

/**
 * RootNavState for Screen/Dialog type agnostic components, primarily for NavReducers.
 */
public typealias AnyRootNavState = RootNavState<Screen, Dialog>

/**
 * ScreenStack for Screen type agnostic components, primarily for NavReducers.
 */
public typealias AnyScreenStack = ScreenStack<Screen>

/**
 * DialogQueue for Dialog type agnostic components, primarily for NavReducers.
 */
public typealias AnyDialogQueue = DialogQueue<Dialog>
