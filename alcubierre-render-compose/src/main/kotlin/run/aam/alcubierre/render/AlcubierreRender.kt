package run.aam.alcubierre.render

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import run.aam.alcubierre.ComposeNavDriveOwner
import run.aam.alcubierre.state.ComposeRootNavState
import run.aam.alcubierre.state.RootNavState

/**
 * Render for [ComposeRootNavState].
 * Screens switch instantly, without animated transitions.
 *
 * @see AlcubierreRenderImpl
 */
@Composable
@NonRestartableComposable
public fun AlcubierreRender(
    navDriveOwner: ComposeNavDriveOwner
) {
    AlcubierreRenderImplWithProvider(
        navDriveOwner = navDriveOwner,
        animationType = NO_ANIMATION,
        addTransition = null,
        removeTransition = null,
        animationSpec = null
    )
}

/**
 * Render for [ComposeRootNavState].
 * Screens switch with an animated [transition], the same for any screen change.
 * To specify different transitions for add and remove actions, use an overload with two transitions.
 *
 * @see AlcubierreRenderImpl
 */
@Composable
@NonRestartableComposable
public fun AlcubierreAnimatedRender(
    navDriveOwner: ComposeNavDriveOwner,
    transition: ScreenTransitionScope.() -> ContentTransform
) {
    AlcubierreRenderImplWithProvider(
        navDriveOwner = navDriveOwner,
        animationType = GENERIC_ANIMATION_SAME_ENTER_EXIT,
        addTransition = transition,
        removeTransition = transition,
        animationSpec = null
    )
}

/**
 * Render for [ComposeRootNavState].
 * Screens switch with animated transitions.
 * [addTransition] is used when the screen is added to [RootNavState].
 * [removeTransition] is used when the screen is removed from [RootNavState].
 *
 * @see AlcubierreRenderImpl
 */
@Composable
@NonRestartableComposable
public fun AlcubierreAnimatedRender(
    navDriveOwner: ComposeNavDriveOwner,
    addTransition: ScreenTransitionScope.() -> ContentTransform,
    removeTransition: ScreenTransitionScope.() -> ContentTransform
) {
    AlcubierreRenderImplWithProvider(
        navDriveOwner = navDriveOwner,
        animationType = GENERIC_ANIMATION,
        addTransition = addTransition,
        removeTransition = removeTransition,
        animationSpec = null
    )
}

/**
 * Render for [ComposeRootNavState].
 * Screens switch with [Crossfade],
 * which is simpler than the generic [AnimatedContent] used in [AlcubierreAnimatedRender].
 *
 * @see AlcubierreRenderImpl
 */
@ExperimentalAnimationApi
@Composable
@NonRestartableComposable
public fun AlcubierreCrossfadeRender(
    navDriveOwner: ComposeNavDriveOwner,
    animationSpec: FiniteAnimationSpec<Float> = tween()
) {
    AlcubierreRenderImplWithProvider(
        navDriveOwner = navDriveOwner,
        animationType = CROSSFADE,
        addTransition = null,
        removeTransition = null,
        animationSpec = animationSpec
    )
}
