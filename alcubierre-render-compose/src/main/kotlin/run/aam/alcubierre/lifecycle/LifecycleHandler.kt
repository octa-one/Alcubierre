package run.aam.alcubierre.lifecycle

import android.app.Application
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.RememberObserver
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

@Composable
@NonRestartableComposable
internal fun LifecycleManager.LifecycleHandler(
    parentLifecycle: Lifecycle,
    onAbandoned: () -> Unit,
) {
    val savedState = rememberSaveable { Bundle() }
    val context = LocalContext.current

    initialize(context.applicationContext as Application, savedState)

    // The lifecycle advances only after the composition is applied (onRemembered).
    // An abandoned composition does not advance the lifecycle, and uses [onAbandoned]
    // to remove a never launched holder from LifecycleHolderStore.
    remember(this) {
        LifecycleLaunchObserver(this, parentLifecycle, onAbandoned)
    }

    DisposableEffect(parentLifecycle) {
        val parentObserver = LifecycleEventObserver { owner, _ ->
            onParentLifecycleStateChanged(owner.lifecycle.currentState)
        }

        parentLifecycle.addObserver(parentObserver)

        onDispose {
            parentLifecycle.removeObserver(parentObserver)
        }
    }
}

/**
 * Connects entering/leaving the composition with [LifecycleManager] events.
 */
private class LifecycleLaunchObserver(
    private val manager: LifecycleManager,
    private val parentLifecycle: Lifecycle,
    private val abandoned: () -> Unit,
) : RememberObserver {

    override fun onRemembered() = manager.onLaunched(parentLifecycle.currentState)

    override fun onForgotten() = manager.onDisposed()

    override fun onAbandoned() = abandoned()
}
