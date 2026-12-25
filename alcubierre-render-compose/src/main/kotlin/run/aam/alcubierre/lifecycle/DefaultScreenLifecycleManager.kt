package run.aam.alcubierre.lifecycle

import android.app.Application
import android.os.Bundle
import androidx.compose.runtime.ProvidedValue
import androidx.lifecycle.DEFAULT_ARGS_KEY
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.Lifecycle.State
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.SAVED_STATE_REGISTRY_OWNER_KEY
import androidx.lifecycle.SavedStateViewModelFactory
import androidx.lifecycle.VIEW_MODEL_STORE_OWNER_KEY
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.enableSavedStateHandles
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import run.aam.alcubierre.lifecycle.state.ScreenEvent
import run.aam.alcubierre.lifecycle.state.ScreenState
import run.aam.alcubierre.lifecycle.state.ScreenState.Phase
import run.aam.alcubierre.lifecycle.state.transition

/**
 * Default implementation of [ScreenLifecycleManager].
 * Implements the same interfaces as fragments:
 * [LifecycleOwner], [ViewModelStoreOwner], [SavedStateRegistryOwner], [HasDefaultViewModelProviderFactory].
 * Also provides them to the corresponding composition locals.
 *
 * Notes on LifecycleOwner implementation:
 * * Parent Lifecycle events are propagated to the local LifecycleOwner.
 * * When a screen enters a composition, ON_RESUME will only be called after [onEnterTransitionFinished].
 * * When a screen is being destroyed, ON_DESTROY will be called after [onExitTransitionFinished].
 *   The ViewModelStore is also cleared only after [onExitTransitionFinished].
 */
internal class DefaultScreenLifecycleManager(
    override val key: String,
    private val defaultArguments: Bundle?,
    private val name: String,
) : ScreenLifecycleManager,
    ScreenLifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner,
    HasDefaultViewModelProviderFactory {

    private var machineState = ScreenState.INITIAL

    override val isFinishing: Boolean
        get() = machineState.phase == Phase.FINISHING

    private var application: Application? = null
    private var savedState: Bundle? = null

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()
    private val defaultFactory by lazy(LazyThreadSafetyMode.NONE) {
        SavedStateViewModelFactory(requireNotNull(application), this)
    }
    private val defaultCreationExtras by lazy(LazyThreadSafetyMode.NONE) {
        MutableCreationExtras().also { extras ->
            extras[APPLICATION_KEY] = requireNotNull(application)
            extras[SAVED_STATE_REGISTRY_OWNER_KEY] = this
            extras[VIEW_MODEL_STORE_OWNER_KEY] = this
            if (defaultArguments != null) extras[DEFAULT_ARGS_KEY] = defaultArguments
        }
    }

    override val providedValues: Array<ProvidedValue<*>> by lazy(LazyThreadSafetyMode.NONE) {
        arrayOf(
            LocalLifecycleOwner provides this,
            LocalViewModelStoreOwner provides this,
            LocalSavedStateRegistryOwner provides this
        )
    }

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry
    override val defaultViewModelProviderFactory: ViewModelProvider.Factory get() = defaultFactory
    override val defaultViewModelCreationExtras: CreationExtras get() = defaultCreationExtras

    init {
        savedStateRegistryController.performAttach()
        enableSavedStateHandles()
        lifecycleRegistry.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                savedStateRegistryController.performSave(requireNotNull(savedState))
            }

            override fun onDestroy(owner: LifecycleOwner) {
                viewModelStore.clear()
            }
        })
    }

    /** true if the lifecycle has never advanced, i.e. the holder was created by an abandoned composition. */
    internal val neverLaunched: Boolean
        get() = machineState.lifecycleTarget == State.INITIALIZED

    override fun initialize(application: Application, savedState: Bundle) {
        this.application = application
        this.savedState = savedState
        // SavedState is restored in composition, before Content is executed and before the lifecycle advances.
        // If the holder survived host recreation, its registry is already restored.
        if (!savedStateRegistry.isRestored) {
            savedStateRegistryController.performRestore(savedState)
        }
    }

    private fun dispatch(event: ScreenEvent) {
        val oldState = machineState
        val newState = oldState.transition(event)

        if (newState.lifecycleTarget != oldState.lifecycleTarget) {
            try {
                lifecycleRegistry.currentState = newState.lifecycleTarget
            } catch (e: IllegalStateException) {
                throw IllegalStateException(
                    "invalid transition $name: " +
                        "${oldState.lifecycleTarget} → ${newState.lifecycleTarget} " +
                        "(registry=${lifecycleRegistry.currentState}, event=$event, phase=${newState.phase})",
                    e
                )
            }
        }

        machineState = newState
    }

    override fun onStacked() {
        dispatch(ScreenEvent.Stacked)
    }

    override fun onRemoved() {
        dispatch(ScreenEvent.Removed)
    }

    override fun onLaunched(parentLifecycleState: State) {
        dispatch(ScreenEvent.Launched(parentLifecycleState))
    }

    override fun onDisposed() {
        dispatch(ScreenEvent.Disposed)
    }

    override fun onParentLifecycleStateChanged(state: State) {
        dispatch(ScreenEvent.ParentLifecycleStateChanged(state))
    }

    override fun onEnterTransitionFinished() {
        dispatch(ScreenEvent.EnterTransitionFinished)
    }

    override fun onExitTransitionFinished() {
        dispatch(ScreenEvent.ExitTransitionFinished)
        if (machineState.lifecycleTarget == State.DESTROYED) {
            application = null
            savedState = null
        }
    }

    internal fun forceDestroy() {
        // Moving to DESTROYED is only valid from a state ≥ CREATED:
        // LifecycleRegistry sends intermediate ON_PAUSE/ON_STOP/ON_DESTROY by itself,
        // and observers clear the ViewModelStore and remove the holder from the store.
        if (lifecycleRegistry.currentState.isAtLeast(State.CREATED)) {
            lifecycleRegistry.currentState = State.DESTROYED
        } else {
            // The lifecycle has not advanced, but Content of the abandoned composition could have created a ViewModel.
            viewModelStore.clear()
        }
        machineState = machineState.copy(lifecycleTarget = State.DESTROYED, phase = Phase.ACTIVE)
        application = null
        savedState = null
    }
}
