package run.aam.alcubierre.state

import run.aam.alcubierre.screen.Dialog
import run.aam.alcubierre.screen.Screen

/**
 * Builder for constructing a [ScreenStack] with a DSL.
 * @see rootState
 * @see singleStackRootState
 */
public class StackStateBuilder<S : Screen>  {

    private val screens = mutableListOf<S>()

    /** Adds a [screen] to the stack. Screens are ordered bottom-to-top (first added = root). */
    public fun screen(screen: S) {
        screens.add(screen)
    }

    /** Builds the [ScreenStack] from the added screens. */
    public fun build(): ScreenStack<S> =
        screens.toList()
}

/**
 * Builder for constructing a [RootNavState] with a DSL.
 * The first added stack is selected as current unless [selectStack] is called.
 * @see rootState
 * @see singleStackRootState
 */
public class RootStateBuilder<S : Screen, D : Dialog> @PublishedApi internal constructor() {

    private val stacks = HashMap<Int, ScreenStack<S>>()
    private var stackId: Int? = null

    /** Adds a stack with the given [id] using a [StackStateBuilder] DSL. */
    public inline fun stack(id: Int, builder: StackStateBuilder<S>.() -> Unit) {
        stack(id, StackStateBuilder<S>().apply(builder).build())
    }

    @PublishedApi
    internal fun stack(id: Int, screens: ScreenStack<S>) {
        if (stackId == null) stackId = id
        stacks[id] = screens
    }

    /** Selects the stack with the given [id] as the current stack. */
    public fun selectStack(id: Int) {
        stackId = id
    }

    /** Builds the [RootNavState] from the added stacks. */
    public fun build(): RootNavState<S, D> =
        RootNavState(emptyList(), stacks.toMap(), checkNotNull(stackId))
}

/**
 * DSL for creating [RootNavState].
 *
 * Example:
 * ```
 * rootState {
 *     stack(1) {
 *         screen(SampleScreen1())
 *     }
 *     stack(2) {
 *         screen(SampleScreen2())
 *         screen(SampleScreen3())
 *     }
 * }
 * ```
 */
public inline fun <S : Screen, D : Dialog> rootState(builder: RootStateBuilder<S, D>.() -> Unit): RootNavState<S, D> =
    RootStateBuilder<S, D>().apply(builder).build()

/**
 * DSL for creating [RootNavState] without multi backstack.
 * All screens will be in the same stack with id [SINGLE_STACK_ID].
 *
 * Example:
 * ```
 * singleStackRootState {
 *     screen(SampleScreen1())
 *     screen(SampleScreen2())
 *     screen(SampleScreen3())
 * }
 * ```
 */
public inline fun <S : Screen, D : Dialog> singleStackRootState(
    stackId: Int = SINGLE_STACK_ID,
    builder: StackStateBuilder<S>.() -> Unit
): RootNavState<S, D> =
    RootStateBuilder<S, D>()
        .apply { stack(stackId, builder) }
        .build()

/**
 * Stack id, used in [singleStackRootState].
 */
public const val SINGLE_STACK_ID: Int = 100
