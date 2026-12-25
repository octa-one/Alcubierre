package run.aam.alcubierre.action

import run.aam.alcubierre.screen.Screen
import run.aam.alcubierre.screen.tag
import run.aam.alcubierre.state.RootNavState
import kotlin.reflect.KClass

/**
 * Finds the [kClass] class screen in the current backstack.
 * @return Screen or null if it is not found.
 */
@Suppress("UNCHECKED_CAST")
public fun <S : Screen> RootNavState<*, *>.findScreenByClass(kClass: KClass<S>): S? =
    currentStack.lastOrNull { kClass.isInstance(it) } as S?

/**
 * Finds the [S] class screen in the current backstack.
 * @return Screen or null if it is not found.
 */
public inline fun <reified S : Screen> RootNavState<*, *>.findScreenByClass(): S? =
    findScreenByClass(S::class)

/**
 * Finds the screen tagged with [tag] in the current backstack.
 * @return Screen or null if it is not found.
 */
public fun <S : Screen> RootNavState<S, *>.findScreenByTag(tag: String): S? =
    currentStack.lastOrNull { it.tag == tag }
