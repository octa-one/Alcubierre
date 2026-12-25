package run.aam.alcubierre.render

import android.os.Bundle
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.commit
import run.aam.alcubierre.render.modifier.FragmentTransactionModifier
import run.aam.alcubierre.screen.FragmentCreator
import run.aam.alcubierre.screen.FragmentScreen
import run.aam.alcubierre.screen.withScreenData
import run.aam.alcubierre.state.ScreenStack

/**
 * Render for [ScreenStack].
 * Calculates the difference between states of the same stack and translates it into FragmentManager calls.
 *
 * Behavior of the default implementation:
 * If a fragment screen was replaced in the middle of the backstack,
 * all fragments above the modified screen will also be deleted and recreated,
 * because FragmentManager cannot replace a fragment in the middle of the backstack.
 */
internal class AlcubierreStackNavRender(
    private val containerId: Int,
    private val classLoader: ClassLoader,
    private val fragmentManager: FragmentManager,
    private val transactionModifier: FragmentTransactionModifier
) : FragmentNavRender<ScreenStack<FragmentScreen>> {

    private var currentStack: List<String> = emptyList()

    override fun render(state: ScreenStack<FragmentScreen>) {
        val diff = diff(currentStack, state)
        diff.forEach { action ->
            when (action) {
                is Pop -> pop(action.count)
                is Push -> push(action.screens)
            }
        }
        currentStack = state.map { it.screenId }
    }

    override fun saveState(outState: Bundle) {
        outState.putStringArray(BUNDLE_KEY_STACK_STATE, currentStack.toTypedArray())
    }

    override fun restoreState(savedState: Bundle?) {
        savedState ?: return
        currentStack = savedState.getStringArray(BUNDLE_KEY_STACK_STATE)?.toList().orEmpty()
    }

    /**
     * Pops backstack [count] times.
     */
    private fun pop(count: Int) {
        val entryName = currentStack[currentStack.size - count]
        fragmentManager.popBackStack(entryName, FragmentManager.POP_BACK_STACK_INCLUSIVE)
    }

    /**
     * Performs replace or add transaction for each [screen][screens].
     */
    private fun push(screens: ScreenStack<FragmentScreen>) {
        screens.forEach { screen ->
            val fragment = createFragment(screen).withScreenData(screen)
            fragmentManager.commit {
                setReorderingAllowed(true)
                transactionModifier.modify(this, screen, fragment)
                if (screen.replace) {
                    replace(containerId, fragment, screen.screenId)
                } else {
                    add(containerId, fragment, screen.screenId)
                }
                addToBackStack(screen.screenId)
            }
        }
    }

    private fun createFragment(screen: FragmentScreen): Fragment =
        if (screen is FragmentCreator) {
            screen.create()
        } else {
            fragmentManager.fragmentFactory.instantiate(classLoader, screen.fragment.getName())
        }

    /**
     * Calculates diff of two stacks.
     * Comparison begins from the root.
     * Starting from the first mismatch, screens of the old stack [prev] are popped
     * and screens of the new stack [next] are pushed.
     */
    private fun diff(prev: List<String>, next: ScreenStack<FragmentScreen>): List<StackAction> = when {
        prev.isEmpty() && next.isEmpty() -> emptyList()
        prev.isEmpty() -> listOf(Push(next))
        next.isEmpty() -> listOf(Pop(prev.size))
        else -> {
            var result: List<StackAction>? = null
            for (i in 0 until maxOf(prev.size, next.size)) {
                val p = prev.getOrNull(i)
                val n = next.getOrNull(i)?.screenId
                if (p == n) continue
                result = when {
                    p == null -> listOf(
                        Push(next.subList(i, next.size))
                    )
                    n == null -> listOf(
                        Pop(prev.size - i)
                    )
                    else -> listOf(
                        Pop(prev.size - i),
                        Push(next.subList(i, next.size))
                    )
                }
                break
            }
            result ?: emptyList()
        }
    }
}

private const val BUNDLE_KEY_STACK_STATE = "alc_stack_render_state"
