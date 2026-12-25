package run.aam.alcubierre.render

import android.os.Parcelable
import androidx.fragment.app.FragmentTransaction
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.coroutineScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Renders the navigation state from [stateFlow] while [lifecycle] is at least STARTED.
 *
 * This is necessary because the default render commits transactions with [FragmentTransaction.commit],
 * which prevents the transaction from being executed after the state is saved.
 *
 * [FragmentTransaction.commitAllowingStateLoss] could be used instead,
 * but the default implementation of NavDriveOwner does the same thing.
 *
 * @param stateFlow The StateFlow emitting navigation state updates.
 * @param lifecycle The lifecycle of the Fragment or Activity where the renderer is created.
 */
public fun <T : Parcelable> FragmentNavRender<T>.renderFrom(stateFlow: StateFlow<T>, lifecycle: Lifecycle) {
    lifecycle.coroutineScope.launch {
        var lastState: T? = null
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            stateFlow.collect { state ->
                if (state !== lastState) {
                    lastState = state
                    render(state)
                }
            }
        }
    }
}
