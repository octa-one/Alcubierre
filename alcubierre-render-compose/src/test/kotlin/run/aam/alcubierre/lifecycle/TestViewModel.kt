package run.aam.alcubierre.lifecycle

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner

/**
 * ViewModel for checking the moment when ViewModelStore is cleared.
 */
internal class TestViewModel : ViewModel() {

    var cleared: Boolean = false
        private set

    override fun onCleared() {
        cleared = true
    }
}

/**
 * Creates or returns [TestViewModel] from the ViewModelStore of the owner.
 */
internal fun ViewModelStoreOwner.testViewModel(): TestViewModel =
    ViewModelProvider(this)[TestViewModel::class.java]

/**
 * Records lifecycle events to verify that their sequence is correct.
 */
internal class RecordingObserver : LifecycleEventObserver {

    val events = mutableListOf<Lifecycle.Event>()

    override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
        events.add(event)
    }
}

/**
 * Subscribes [RecordingObserver] to the lifecycle of the owner.
 */
internal fun LifecycleOwner.recordEvents(): RecordingObserver =
    RecordingObserver().also(lifecycle::addObserver)
