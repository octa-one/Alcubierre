package run.aam.alcubierre.render

import android.os.Bundle
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentTransaction
import run.aam.alcubierre.FragmentNavDriveOwner
import run.aam.alcubierre.render.modifier.EmptyModifier
import run.aam.alcubierre.render.modifier.FragmentTransactionModifier
import run.aam.alcubierre.screen.FragmentDialog
import run.aam.alcubierre.screen.FragmentScreen
import run.aam.alcubierre.state.DialogQueue
import run.aam.alcubierre.state.FragmentRootNavState
import run.aam.alcubierre.state.RootNavState
import run.aam.alcubierre.state.ScreenStack
import run.aam.alcubierre.util.getParcelableArrayCompat

/**
 * Render for [FragmentRootNavState].
 * Calculates the difference between [RootNavState]s and calls the necessary [FragmentTransaction]s.
 *
 * Behavior of the default implementation:
 * * [FragmentManager.saveBackStack]/[FragmentManager.restoreBackStack] API is used to manage multiple backstacks.
 * * Rendering consists of 4 steps:
 *   1. Dialogs are rendered with [dialogRender].
 *   2. BackStackEntries records are cleared if the corresponding fragments are no longer represented in the state.
 *   3. If the stack is changed, the current stack is saved and the destination stack is restored.
 *   4. Current stack is rendered with associated render from [stackRenders].
 * * If a fragment screen was replaced in the middle of the backstack,
 * all fragments above the modified screen will also be deleted and recreated,
 * because FragmentManager cannot replace a fragment in the middle of the backstack.
 */
public open class AlcubierreRootNavRender(
    protected val containerId: Int,
    protected val classLoader: ClassLoader,
    protected val fragmentManager: FragmentManager,
    protected val navDriveOwner: FragmentNavDriveOwner,
    protected val transactionModifier: FragmentTransactionModifier = EmptyModifier
) : FragmentNavRender<FragmentRootNavState> {

    private var currentStackId: Int = -1
    private val stackRenders = HashMap<Int, RootIdAndStackRender>()
    private val dialogRender: FragmentNavRender<DialogQueue<FragmentDialog>> by lazy(LazyThreadSafetyMode.NONE) {
        createDialogRender()
    }

    /**
     * Creates [FragmentNavRender] for [ScreenStack].
     * The root render delegates rendering of each stack to a separate stack render.
     */
    public open fun createStackRender(): FragmentNavRender<ScreenStack<FragmentScreen>> =
        AlcubierreStackNavRender(containerId, classLoader, fragmentManager, transactionModifier)

    /**
     * Creates [FragmentNavRender] for [DialogQueue].
     * The root render delegates dialog rendering to a separate dialog render.
     */
    public open fun createDialogRender(): FragmentNavRender<DialogQueue<FragmentDialog>> =
        AlcubierreDialogNavRender(classLoader, fragmentManager, navDriveOwner::requestDismissDialog)

    override fun render(state: FragmentRootNavState) {
        // Apply dialog state changes.
        dialogRender.render(state.dialogs)

        val fromStackId = currentStackId
        val fromStackRootId = stackRenders[fromStackId]?.rootId
        val toStackId = state.currentStackId
        val toStackRootId = requireNotNull(state.stacks[toStackId]).firstOrNull()?.screenId

        if (fromStackId == toStackId) {
            // If current stack is not changed just call render of corresponding StackNavRender.
            clearUnusedStacks(fromStackId, state.stacks)
            doRender(state)
        } else {
            // Save the old stack and restore the new stack if the stack has been changed.
            // Once the stack is restored, call the rendering of the corresponding StackNavRender.
            clearUnusedStacks(fromStackId, state.stacks)
            fromStackRootId?.let { rootId ->
                fragmentManager.saveBackStack(rootId)
            }
            toStackRootId?.let { rootId ->
                fragmentManager.restoreBackStack(rootId)
            }

            doRender(state)
        }
    }

    override fun saveState(outState: Bundle) {
        dialogRender.saveState(outState)
        outState.putInt(BUNDLE_KEY_CURRENT_STACK, currentStackId)
        val stacksIterator = stackRenders.iterator()
        val stackBundles = Array(stackRenders.size) {
            val stackEntry = stacksIterator.next()
            Bundle().also { stackBundle ->
                stackBundle.putInt(BUNDLE_KEY_STACK_ID, stackEntry.key)
                stackBundle.putString(BUNDLE_KEY_STACK_ROOT, stackEntry.value.rootId)
                stackEntry.value.render.saveState(stackBundle)
            }
        }
        outState.putParcelableArray(BUNDLE_KEY_STACK_STATE, stackBundles)
    }

    override fun restoreState(savedState: Bundle?) {
        savedState ?: return
        dialogRender.restoreState(savedState)
        currentStackId = savedState.getInt(BUNDLE_KEY_CURRENT_STACK)

        stackRenders.clear()
        savedState.getParcelableArrayCompat<Bundle>(BUNDLE_KEY_STACK_STATE)?.forEach { stackBundle ->
            val stackId = stackBundle.getInt(BUNDLE_KEY_STACK_ID)
            stackRenders[stackId] = RootIdAndStackRender(
                rootId = stackBundle.getString(BUNDLE_KEY_STACK_ROOT)!!,
                render = createStackRender().also { render -> render.restoreState(stackBundle) }
            )
        }
    }

    private fun doRender(newState: FragmentRootNavState) {
        val toStackId = newState.currentStackId
        val toStack = requireNotNull(newState.stacks[toStackId])
        if (toStack.isNotEmpty()) {
            val render = stackRenders[toStackId]?.render ?: createStackRender()

            render.render(toStack)

            stackRenders[toStackId] = RootIdAndStackRender(
                rootId = toStack[0].screenId,
                render = render
            )
        }
        currentStackId = toStackId
    }

    /**
     * Finds and clears old stacks.
     * Removes unnecessary fragments from the FragmentManager
     * when one stack has been completely replaced by another.
     */
    private fun clearUnusedStacks(fromStackId: Int, toStacks: Map<Int, ScreenStack<FragmentScreen>>) {
        val stacksIterator = stackRenders.iterator()
        // Iterate through stacks
        while (stacksIterator.hasNext()) {
            val (stackId, rootIdAndRender) = stacksIterator.next()
            // Get new state of existing stack
            val toStack = toStacks[stackId]
            if (toStack == null || toStack.isEmpty() || toStack[0].screenId != rootIdAndRender.rootId) {
                stacksIterator.remove()
                popOrClearBackStack(rootIdAndRender.rootId, isSameStack = stackId == fromStackId)
            }
        }
    }

    private fun popOrClearBackStack(name: String, isSameStack: Boolean) {
        if (isSameStack) {
            fragmentManager.popBackStack(name, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        } else {
            fragmentManager.clearBackStack(name)
        }
    }

    private data class RootIdAndStackRender(
        val rootId: String,
        val render: FragmentNavRender<ScreenStack<FragmentScreen>>
    )
}

private const val BUNDLE_KEY_CURRENT_STACK = "alc_root_current_stack"
private const val BUNDLE_KEY_STACK_ID = "alc_root_stack_id"
private const val BUNDLE_KEY_STACK_ROOT = "alc_root_stack_root"
private const val BUNDLE_KEY_STACK_STATE = "alc_root_stack_states"
