package run.aam.alcubierre.render

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.updateTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.NonSkippableComposable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.node.Ref
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import run.aam.alcubierre.ComposeNavDriveOwner
import run.aam.alcubierre.LocalNavDrive
import run.aam.alcubierre.LocalRenderAnimatedContentScope
import run.aam.alcubierre.lifecycle.LifecycleHandler
import run.aam.alcubierre.lifecycle.LifecycleHolderStore
import run.aam.alcubierre.lifecycle.ScreenLifecycleOwner
import run.aam.alcubierre.render.internal.DialogRootNavStateProjection
import run.aam.alcubierre.render.internal.ScreenRootNavStateProjection
import run.aam.alcubierre.screen.ComposeScreen
import run.aam.alcubierre.screen.HideRequest
import run.aam.alcubierre.screen.Screen
import run.aam.alcubierre.state.ComposeRootNavState

@Composable
@NonRestartableComposable
internal fun AlcubierreRenderImplWithProvider(
    navDriveOwner: ComposeNavDriveOwner,
    animationType: Int,
    addTransition: (ScreenTransitionScope.() -> ContentTransform)?,
    removeTransition: (ScreenTransitionScope.() -> ContentTransform)?,
    animationSpec: FiniteAnimationSpec<Float>?
) {
    CompositionLocalProvider(LocalNavDrive provides navDriveOwner) {
        AlcubierreRenderImpl(navDriveOwner, animationType, addTransition, removeTransition, animationSpec)
    }
}

/**
 * Behavior of the default implementation:
 * * State is produced from [navDriveOwner] StateFlow.
 * * Before the new state is rendered, the old state is disposed.
 *   The dialog closes with a hiding animation if [HideRequest.HideEffect] is registered.
 *   Screens that are no longer in any stack are closed. Unlike in fragment rendering,
 *   a screen that stays in the state is not recreated when it moves to another position or stack.
 * * The lifecycle of a screen follows the transition: [Lifecycle.Event.ON_RESUME] is only called
 *   after the transition is complete, and so is [Lifecycle.Event.ON_DESTROY] of a removed screen.
 * * [Lifecycle.Event.ON_DESTROY] cannot be observed by an observer
 *   inside [DisposableEffect] because Composition will be disposed earlier.
 *   Check [ScreenLifecycleOwner.isFinishing] instead, it is true if [Screen] is being destroyed.
 */
@Composable
@NonSkippableComposable
internal fun AlcubierreRenderImpl(
    navDriveOwner: ComposeNavDriveOwner,
    animationType: Int,
    addTransition: (ScreenTransitionScope.() -> ContentTransform)?,
    removeTransition: (ScreenTransitionScope.() -> ContentTransform)?,
    animationSpec: FiniteAnimationSpec<Float>?
) {

    val parentLifecycle = LocalLifecycleOwner.current.lifecycle

    // The render does nothing until the parent reaches CREATED.
    val parentCreated by parentLifecycle.isAtLeastCreatedAsState()
    if (!parentCreated) return

    val stateHolder = rememberSaveableStateHolder()
    val holderStore: LifecycleHolderStore = viewModel()

    @SuppressLint("StateFlowValueCalledInComposition")
    val currentState by produceState(
        navDriveOwner.stateFlow.value,
        navDriveOwner.stateFlow, parentLifecycle
    ) {
        var previousState: ComposeRootNavState? = holderStore.lastRenderedState(navDriveOwner)
        parentLifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            navDriveOwner.stateFlow.collect { currentState ->
                if (currentState === previousState) return@collect
                disposeDialog(previousState, currentState, stateHolder, holderStore)
                disposeUnusedScreens(previousState, currentState, stateHolder, holderStore)
                previousState = currentState
                holderStore.rememberRenderedState(navDriveOwner, currentState)
                value = currentState
            }
        }
    }

    when (animationType) {
        NO_ANIMATION -> {
            ImmediateCurrentScreen(
                currentStateProjection = ScreenRootNavStateProjection(currentState),
                stateHolder = stateHolder,
                holderStore = holderStore
            )
        }
        GENERIC_ANIMATION -> {
            AnimatedCurrentScreen(
                currentStateProjection = ScreenRootNavStateProjection(currentState),
                stateHolder = stateHolder,
                holderStore = holderStore,
                addTransition = addTransition!!,
                removeTransition = removeTransition!!,
                sameTransitions = false
            )
        }
        GENERIC_ANIMATION_SAME_ENTER_EXIT -> {
            AnimatedCurrentScreen(
                currentStateProjection = ScreenRootNavStateProjection(currentState),
                stateHolder = stateHolder,
                holderStore = holderStore,
                addTransition = addTransition!!,
                removeTransition = removeTransition!!,
                sameTransitions = true
            )
        }
        CROSSFADE -> {
            CrossfadeCurrentScreen(
                currentStateProjection = ScreenRootNavStateProjection(currentState),
                stateHolder = stateHolder,
                holderStore = holderStore,
                animationSpec = animationSpec!!
            )
        }
    }

    CurrentDialog(
        currentStateProjection = DialogRootNavStateProjection(currentState),
        stateHolder = stateHolder,
        holderStore = holderStore,
        onDismissRequest = navDriveOwner::requestDismissDialog
    )
}

@Composable
private fun ImmediateCurrentScreen(
    currentStateProjection: ScreenRootNavStateProjection,
    stateHolder: SaveableStateHolder,
    holderStore: LifecycleHolderStore
) {
    CurrentScreen(
        currentStateProjection = currentStateProjection,
        stateHolder = stateHolder,
        holderStore = holderStore
    )

    // Keeps the order of lifecycle events the same as with an animated transition.
    val currentScreen = currentStateProjection.state.currentScreen
    val previousScreenRef = remember { Ref<ComposeScreen>() }
    LaunchedEffect(currentScreen) {
        previousScreenRef.value?.let { holderStore.peekScreen(it.screenId)?.onExitTransitionFinished() }
        previousScreenRef.value = currentScreen
        currentScreen?.let { holderStore.peekScreen(it.screenId)?.onEnterTransitionFinished() }
    }
}

@Composable
private fun AnimatedCurrentScreen(
    currentStateProjection: ScreenRootNavStateProjection,
    stateHolder: SaveableStateHolder,
    holderStore: LifecycleHolderStore,
    addTransition: ScreenTransitionScope.() -> ContentTransform,
    removeTransition: ScreenTransitionScope.() -> ContentTransform,
    sameTransitions: Boolean
) {
    val transition = updateTransition(currentStateProjection.state, label = "Alcubierre")
    transition.AnimatedContent(
        contentKey = { state -> state.currentScreen?.screenId },
        transitionSpec = {
            val transitionScope = ScreenTransitionScope(initialState.currentScreen, targetState.currentScreen)
            // No need to check if the previous screen is removed if the transitions are the same.
            if (sameTransitions) {
                addTransition.invoke(transitionScope)
            } else {
                val initialScreen = initialState.currentScreen
                if (initialScreen == null || containsScreen(targetState, initialScreen)) { // Previous screen is preserved
                    addTransition.invoke(transitionScope)
                } else {
                    val targetScreen = targetState.currentScreen
                    if (targetScreen == null || containsScreen(initialState, targetScreen)) { // Target screen was already in the stack
                        removeTransition.invoke(transitionScope)
                    } else {
                        addTransition.invoke(transitionScope)
                    }
                }
            }
        }
    ) { targetState ->
        CompositionLocalProvider(LocalRenderAnimatedContentScope provides this) {
            CurrentScreen(ScreenRootNavStateProjection(targetState), stateHolder, holderStore)
        }
    }
    AnimationEffects(transition, holderStore)
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun CrossfadeCurrentScreen(
    currentStateProjection: ScreenRootNavStateProjection,
    stateHolder: SaveableStateHolder,
    holderStore: LifecycleHolderStore,
    animationSpec: FiniteAnimationSpec<Float>
) {
    val transition = updateTransition(currentStateProjection.state, label = "Alcubierre")
    transition.Crossfade(
        contentKey = { state -> state.currentScreen?.screenId },
        animationSpec = animationSpec,
    ) { targetState ->
        CurrentScreen(ScreenRootNavStateProjection(targetState), stateHolder, holderStore)
    }
    AnimationEffects(transition, holderStore)
}

@Composable
@NonRestartableComposable
private fun AnimationEffects(
    transition: Transition<ComposeRootNavState>,
    holderStore: LifecycleHolderStore
) {
    val previousScreenRef = remember { Ref<ComposeScreen>() }
    LaunchedEffect(transition.currentState.currentScreen, transition.targetState.currentScreen) {
        if (transition.currentState.currentScreen == transition.targetState.currentScreen) {
            previousScreenRef.value?.let { holderStore.peekScreen(it.screenId)?.onExitTransitionFinished() }
            previousScreenRef.value = null
            transition.currentState.currentScreen?.let { holderStore.peekScreen(it.screenId)?.onEnterTransitionFinished() }
        } else {
            previousScreenRef.value?.let { holderStore.peekScreen(it.screenId)?.onExitTransitionFinished() }
            previousScreenRef.value = transition.currentState.currentScreen
        }
    }
    // When you leave the screen, current transition will be marked completed.
    DisposableEffect(Unit) {
        onDispose {
            previousScreenRef.value?.let { holderStore.peekScreen(it.screenId)?.onExitTransitionFinished() }
        }
    }
}

@Composable
private fun CurrentScreen(
    currentStateProjection: ScreenRootNavStateProjection,
    stateHolder: SaveableStateHolder,
    holderStore: LifecycleHolderStore
) {
    val parentLifecycle = LocalLifecycleOwner.current.lifecycle

    currentStateProjection.state.currentScreen?.let { screen ->
        val key = screen.screenId
        val lifecycleManager = holderStore.screen(
            key = key,
            name = screen::class.java.simpleName,
            defaultArguments = screen.getSavedStateDefaultArguments(),
        )
        CompositionLocalProvider(*lifecycleManager.providedValues) {
            stateHolder.SaveableStateProvider(key) {
                lifecycleManager.LifecycleHandler(parentLifecycle, onAbandoned = { holderStore.abandonScreen(key) })
                screen.DecoratedContent()
            }
        }
    }
}

@Composable
private fun CurrentDialog(
    currentStateProjection: DialogRootNavStateProjection,
    stateHolder: SaveableStateHolder,
    holderStore: LifecycleHolderStore,
    onDismissRequest: () -> Unit,
) {
    val parentLifecycle = LocalLifecycleOwner.current.lifecycle

    currentStateProjection.state.currentDialog?.let { dialog ->
        val key = dialog.dialogId
        key(key) {
            val lifecycleManager = holderStore.dialog(
                key = key,
                name = dialog::class.java.simpleName,
                defaultArguments = dialog.getSavedStateDefaultArguments(),
            )
            // The visibility flag is set when the dialog is shown (same as in the Fragment render).
            DisposableEffect(key) {
                dialog.isShowing = true
                onDispose { }
            }
            CompositionLocalProvider(*lifecycleManager.providedValues) {
                stateHolder.SaveableStateProvider(key) {
                    lifecycleManager.LifecycleHandler(parentLifecycle, onAbandoned = { holderStore.abandonDialog(key) })
                    dialog.DecoratedContent(dialog.hideRequest, onDismissRequest)
                }
            }
        }
    }
}

private fun containsScreen(state: ComposeRootNavState, screen: Screen): Boolean {
    val targetScreenId = screen.screenId
    for (stack in state.stacks.values) {
        for (i in stack.indices) {
            if (stack[i].screenId == targetScreenId) {
                return true
            }
        }
    }
    return false
}

private suspend fun disposeDialog(
    previous: ComposeRootNavState?,
    current: ComposeRootNavState,
    stateHolder: SaveableStateHolder,
    holderStore: LifecycleHolderStore
) {
    val previousDialog = previous?.currentDialog ?: return
    val currentDialog = current.currentDialog
    if (previousDialog.dialogId == currentDialog?.dialogId) return

    previousDialog.hideRequest.hide()
    previousDialog.isShowing = false
    holderStore.peekDialog(previousDialog.dialogId)?.onRemoved()
    stateHolder.removeState(previousDialog.dialogId)
}

private fun disposeUnusedScreens(
    previous: ComposeRootNavState?,
    current: ComposeRootNavState,
    stateHolder: SaveableStateHolder,
    holderStore: LifecycleHolderStore
) {
    if (previous == null) return

    // A screen can move to another position or stack, e.g. after replaceRoot with the current screen.
    // It is closed only when it is no longer in the state.
    previous.stacks.values.forEach { previousStack ->
        previousStack.forEach { screen ->
            if (!containsScreen(current, screen)) {
                holderStore.peekScreen(screen.screenId)?.onRemoved()
                stateHolder.removeState(screen.screenId)
            }
        }
    }

    previous.currentScreen?.let { previousScreen ->
        if (previousScreen.screenId != current.currentScreen?.screenId) {
            holderStore.peekScreen(previousScreen.screenId)?.onStacked()
        }
    }
}

@Composable
private fun Lifecycle.isAtLeastCreatedAsState(): State<Boolean> {
    val created = remember(this) { mutableStateOf(currentState.isAtLeast(Lifecycle.State.CREATED)) }
    DisposableEffect(this) {
        val observer = LifecycleEventObserver { owner, _ ->
            created.value = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.CREATED)
        }
        addObserver(observer)
        onDispose { removeObserver(observer) }
    }
    return created
}

internal const val NO_ANIMATION = 0
internal const val GENERIC_ANIMATION = 1
internal const val GENERIC_ANIMATION_SAME_ENTER_EXIT = 2
internal const val CROSSFADE = 3
