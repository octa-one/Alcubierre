package run.aam.alcubierre.state

import android.os.Parcel
import com.google.common.truth.Truth.assertThat
import run.aam.alcubierre.annotation.AlcubierreInternalApi
import run.aam.alcubierre.screen.Dialog
import run.aam.alcubierre.screen.Screen
import run.aam.alcubierre.screen.extra.ExtrasContainer
import run.aam.alcubierre.screen.extra.LazyExtrasContainer
import kotlin.test.Test

@OptIn(AlcubierreInternalApi::class)
class RootNavStateTest {

    // region Helpers

    private class TestScreen : Screen(), ExtrasContainer by LazyExtrasContainer() {
        override fun describeContents(): Int = 0
        override fun writeToParcel(dest: Parcel, flags: Int) = Unit
    }

    private class TestDialog : Dialog(), ExtrasContainer by LazyExtrasContainer() {
        override val priority: Int = 0
        override fun describeContents(): Int = 0
        override fun writeToParcel(dest: Parcel, flags: Int) = Unit
    }

    /** New instance with the same id, as after restoring from Parcel. */
    private fun TestScreen.restored() = TestScreen().also { it.screenId = screenId }

    private fun TestDialog.restored() = TestDialog().also { it.dialogId = dialogId }

    private fun state(
        stacks: Map<Int, AnyScreenStack>,
        dialogs: AnyDialogQueue = emptyList(),
        currentStackId: Int = stacks.keys.first()
    ): AnyRootNavState = RootNavState(dialogs, stacks, currentStackId)

    // endregion

    @Test
    fun `states with same ids are equal even with different instances`() {
        val a = TestScreen()
        val b = TestScreen()
        val d = TestDialog()

        val original = state(mapOf(1 to listOf(a, b), 2 to listOf(a)), listOf(d))
        val restored = state(mapOf(2 to listOf(a.restored()), 1 to listOf(a.restored(), b.restored())), listOf(d.restored()), 1)

        assertThat(restored).isEqualTo(original)
        assertThat(restored.hashCode()).isEqualTo(original.hashCode())
    }

    @Test
    fun `different screen ids make states not equal`() {
        val a = TestScreen()

        assertThat(state(mapOf(1 to listOf(a, TestScreen()))))
            .isNotEqualTo(state(mapOf(1 to listOf(a, TestScreen()))))
    }

    @Test
    fun `screen order matters`() {
        val a = TestScreen()
        val b = TestScreen()

        assertThat(state(mapOf(1 to listOf(a, b)))).isNotEqualTo(state(mapOf(1 to listOf(b, a))))
    }

    @Test
    fun `different dialog ids make states not equal`() {
        val stacks = mapOf(1 to listOf<Screen>(TestScreen()))

        assertThat(state(stacks, listOf(TestDialog()))).isNotEqualTo(state(stacks, listOf(TestDialog())))
        assertThat(state(stacks, listOf(TestDialog()))).isNotEqualTo(state(stacks))
    }

    @Test
    fun `stack ids and current stack matter`() {
        val a = TestScreen()

        assertThat(state(mapOf(1 to listOf(a)))).isNotEqualTo(state(mapOf(2 to listOf(a))))
        assertThat(state(mapOf(1 to listOf(a), 2 to emptyList()), currentStackId = 1))
            .isNotEqualTo(state(mapOf(1 to listOf(a), 2 to emptyList()), currentStackId = 2))
        assertThat(state(mapOf(1 to listOf(a), 2 to emptyList())))
            .isNotEqualTo(state(mapOf(1 to listOf(a))))
    }
}
