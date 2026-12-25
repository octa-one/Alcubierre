package run.aam.alcubierre.reducer

import android.net.Uri
import run.aam.alcubierre.action.AnyNavAction
import run.aam.alcubierre.action.DeeplinkForward
import run.aam.alcubierre.action.Forward
import run.aam.alcubierre.action.ShowDialog
import run.aam.alcubierre.condition.ConditionalTarget
import run.aam.alcubierre.condition.action.ResolveCondition
import run.aam.alcubierre.deeplink.DeeplinkResolver
import run.aam.alcubierre.reduce.LinkedNavReducer
import run.aam.alcubierre.screen.Dialog
import run.aam.alcubierre.screen.Screen
import run.aam.alcubierre.state.AnyRootNavState

/**
 * Reducer for handling [DeeplinkForward] actions.
 * Uses [DeeplinkResolver] to create actual navigation targets.
 * Supports 3 targets:
 * Resolved [Screen] is converted to a [Forward] action.
 * Resolved [Dialog] is converted to a [ShowDialog] action.
 * Resolved [ConditionalTarget] is converted to a [ResolveCondition] action for further processing.
 *
 * The resolved action is reduced from the head of the reducer chain,
 * so [DeeplinkReducer] can be anywhere in it.
 * Placing it at the beginning avoids unnecessary reduce calls.
 *
 * @param resolver [DeeplinkResolver] with all known deeplinks, can be created with [DefaultDeeplinkResolver].
 * @param onResolveFailed Callback to handle unknown deeplinks that cannot be resolved by [resolver].
 */
public class DeeplinkReducer(
    private val resolver: DeeplinkResolver,
    private val onResolveFailed: (Uri) -> Unit
) : LinkedNavReducer<AnyRootNavState>() {

    override fun reduce(state: AnyRootNavState, action: AnyNavAction): AnyRootNavState =
        when (action) {
            is DeeplinkForward -> {
                val resolvedAction = resolver.resolve(action.deeplink)
                    .map { resolved ->
                        when (resolved) {
                            is Screen -> Forward(listOf(resolved))
                            is Dialog -> ShowDialog(resolved)
                            is ConditionalTarget -> ResolveCondition(resolved)
                            else -> null
                        }
                    }
                    .getOrNull()

                if (resolvedAction != null) {
                    head.reduce(state, resolvedAction)
                } else {
                    onResolveFailed(action.deeplink)
                    state
                }
            }
            else -> {
                next.reduce(state, action)
            }
        }
}
