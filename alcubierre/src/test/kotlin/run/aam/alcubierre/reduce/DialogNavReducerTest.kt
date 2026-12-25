package run.aam.alcubierre.reduce

import android.os.Parcel
import com.google.common.truth.Truth.assertThat
import run.aam.alcubierre.action.DismissDialog
import run.aam.alcubierre.action.ShowDialog
import run.aam.alcubierre.screen.Dialog
import run.aam.alcubierre.screen.Screen
import run.aam.alcubierre.screen.extra.ExtrasContainer
import run.aam.alcubierre.screen.extra.LazyExtrasContainer
import run.aam.alcubierre.state.AnyDialogQueue
import kotlin.test.Test

class DialogNavReducerTest {

    // region Helpers

    private class TestDialog(
        override val priority: Int
    ) : Dialog(), ExtrasContainer by LazyExtrasContainer() {
        override fun describeContents(): Int = 0
        override fun writeToParcel(dest: Parcel, flags: Int) = Unit
    }

    private val reducer = DialogNavReducer()

    private fun show(state: AnyDialogQueue, dialog: Dialog): AnyDialogQueue =
        reducer.reduce(state, ShowDialog<Screen, Dialog>(dialog))

    private fun dismiss(state: AnyDialogQueue): AnyDialogQueue =
        reducer.reduce(state, DismissDialog)

    /** Simulates the render: isShowing is set when the dialog is shown. */
    private fun Dialog.shownByRender() = apply { isShowing = true }

    // endregion

    @Test
    fun `higher priority dialog does not displace dialog shown to user`() {
        val visible = TestDialog(priority = 5)
        val urgent = TestDialog(priority = 9)

        var state = show(emptyList(), visible)
        visible.shownByRender()
        state = show(state, urgent)

        // The user already sees the dialog, so it is not displaced, the one with a higher priority becomes next.
        assertThat(state).containsExactly(visible, urgent).inOrder()
    }

    @Test
    fun `higher priority dialog displaces queued dialog that was never shown`() {
        val queued = TestDialog(priority = 5)
        val urgent = TestDialog(priority = 9)

        // The render is not attached (e.g. navigation in background), nobody has seen the dialog.
        var state = show(emptyList(), queued)
        state = show(state, urgent)

        // A dialog nobody has seen gives way to the one with a higher priority.
        assertThat(state).containsExactly(urgent, queued).inOrder()
    }

    @Test
    fun `queued dialogs are ordered by priority behind visible one`() {
        val visible = TestDialog(priority = 1).shownByRender()
        val low = TestDialog(priority = 3)
        val high = TestDialog(priority = 7)

        var state = show(emptyList(), visible)
        state = show(state, low)
        state = show(state, high)

        assertThat(state).containsExactly(visible, high, low).inOrder()
    }

    @Test
    fun `dismiss removes visible dialog and does not touch showing flags`() {
        val first = TestDialog(priority = 5)
        val second = TestDialog(priority = 3)
        var state = show(emptyList(), first)
        first.shownByRender()
        state = show(state, second)

        state = dismiss(state)

        assertThat(state).containsExactly(second)
        // Only the render controls the flag: it is reset when the dialog is closed
        // and set for the next dialog when that dialog is shown.
        assertThat(first.isShowing).isTrue()
        assertThat(second.isShowing).isFalse()
    }

    @Test
    fun `stale showing flag on queued dialog does not affect ordering`() {
        val head = TestDialog(priority = 5)
        val stale = TestDialog(priority = 3)
        var state = show(emptyList(), head)
        state = show(state, stale)
        // Outdated flag (e.g. the dialog was closed without an attached render and shown again).
        stale.shownByRender()

        val urgent = TestDialog(priority = 9)
        state = show(state, urgent)

        // Only the flag of the head dialog matters: nobody has seen the head, so it is displaced.
        assertThat(state).containsExactly(urgent, head, stale).inOrder()
    }
}
