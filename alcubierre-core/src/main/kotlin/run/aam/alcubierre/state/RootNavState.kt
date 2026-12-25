package run.aam.alcubierre.state

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.WriteWith
import run.aam.alcubierre.screen.Dialog
import run.aam.alcubierre.screen.Screen
import run.aam.alcubierre.screen.parcel.DialogParceler
import run.aam.alcubierre.screen.parcel.ScreenParceler

/**
 * Stack of screens. The last screen in the stack is the one the user sees.
 */
public typealias ScreenStack<S> = List<S>

/**
 * Queue of dialogs. The first dialog in the queue is the one the user sees.
 */
public typealias DialogQueue<D> = List<D>

/**
 * State of entire navigation of application (dialogs and every stack).
 * @param [dialogs] Dialogs queue, see [DialogQueue].
 * The order of invisible dialogs is defined by the reducer, the default one sorts them by priority.
 * @param [stacks] Screen stack for each stack id, see [ScreenStack].
 * @param [currentStackId] Id of the currently selected stack.
 *
 * [equals] compares screens only by [Screen.screenId] and dialogs only by [Dialog.dialogId].
 */
@Parcelize
public data class RootNavState<out S : Screen, out D : Dialog>(
    val dialogs: DialogQueue<@WriteWith<DialogParceler> D>,
    val stacks: Map<Int, ScreenStack<@WriteWith<ScreenParceler> S>>,
    val currentStackId: Int
): Parcelable {

    /**
     * [ScreenStack] for [currentStackId] stack.
     */
    val currentStack: ScreenStack<S> get() = requireNotNull(stacks[currentStackId])

    /**
     * Currently visible Screen (last Screen in [currentStackId] stack).
     */
    val currentScreen: S? get() = currentStack.lastOrNull()

    /**
     * Currently visible Dialog (first Dialog in the queue).
     */
    val currentDialog: D? get() = dialogs.firstOrNull()

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as RootNavState<*, *>

        if (currentStackId != other.currentStackId) return false
        if (stacks.size != other.stacks.size) return false
        if (!sameIds(dialogs, other.dialogs, Dialog::dialogId)) return false
        for ((id, stack) in stacks) {
            val otherStack = other.stacks[id] ?: return false
            if (!sameIds(stack, otherStack, Screen::screenId)) return false
        }

        return true
    }

    override fun hashCode(): Int {
        var result = currentStackId
        result = 31 * result + idsHashCode(dialogs, Dialog::dialogId)
        var stacksHash = 0
        for ((id, stack) in stacks) {
            stacksHash += id xor idsHashCode(stack, Screen::screenId)
        }
        return 31 * result + stacksHash
    }

    public companion object {

        /** An empty [RootNavState] with a single empty stack. Used as the initial value before initialization. */
        public val EMPTY: RootNavState<Nothing, Nothing> = RootNavState(
            dialogs = emptyList(),
            stacks = mapOf(-1 to emptyList()),
            currentStackId = -1
        )
    }
}

private inline fun <T> sameIds(a: List<T>, b: List<T>, id: (T) -> String): Boolean {
    if (a.size != b.size) return false
    for (i in a.indices) {
        if (id(a[i]) != id(b[i])) return false
    }
    return true
}

private inline fun <T> idsHashCode(list: List<T>, id: (T) -> String): Int {
    var result = 1
    for (i in list.indices) {
        result = 31 * result + id(list[i]).hashCode()
    }
    return result
}
