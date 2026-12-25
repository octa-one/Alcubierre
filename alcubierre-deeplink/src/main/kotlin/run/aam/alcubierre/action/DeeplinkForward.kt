package run.aam.alcubierre.action

import android.net.Uri
import run.aam.alcubierre.NavDrive
import run.aam.alcubierre.deeplink.DeeplinkResolver
import run.aam.alcubierre.reducer.DeeplinkReducer
import run.aam.alcubierre.screen.Dialog
import run.aam.alcubierre.screen.Screen

/**
 * Action to navigate to the deeplink Uri.
 * @see DeeplinkResolver
 * @see DeeplinkReducer
 */
public class DeeplinkForward<S : Screen, D : Dialog>(public val deeplink: Uri) : NavAction<S, D>

/**
 * Extension to dispatch action [DeeplinkForward].
 */
public fun <S : Screen, D : Dialog> NavDrive<S, D>.forward(deeplink: String): Unit = forward(Uri.parse(deeplink))

/**
 * Extension to dispatch action [DeeplinkForward].
 */
public fun <S : Screen, D : Dialog> NavDrive<S, D>.forward(deeplink: Uri): Unit = dispatch(DeeplinkForward(deeplink))
