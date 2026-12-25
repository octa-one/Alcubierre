package run.aam.alcubierre.owner

import android.os.Bundle
import android.os.Parcel
import android.os.Parcelable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import run.aam.alcubierre.reduce.DialogRootNavReducer
import run.aam.alcubierre.reduce.ScreenRootNavReducer
import run.aam.alcubierre.reduce.builder.reducerLinkedListOf
import run.aam.alcubierre.render.AlcubierreRender
import run.aam.alcubierre.screen.ComposeDialog
import run.aam.alcubierre.screen.ComposeScreen
import run.aam.alcubierre.screen.HideRequest
import run.aam.alcubierre.state.ComposeRootNavState
import run.aam.alcubierre.state.singleStackRootState
import kotlin.test.Test

/**
 * Tests of saving and restoring navigation. They verify that:
 * - navigation state (stack, screenId, extras, dialogs) survives a real Parcel:
 *   this is what the owner saves by itself via [AlcubierreNavDriveOwner.saveState] / restoreState
 *   (including the "detached" mode, when the owner is created in DI without rememberNavDriveOwner);
 * - per-screen savedState is restored by the full render and is bound by screenId.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SaveRestoreTest {

    @get:Rule
    val rule = createComposeRule()

    private fun newOwner(initial: ComposeRootNavState) =
        AlcubierreNavDriveOwner<ComposeScreen, ComposeDialog>().apply {
            initialize(reducerLinkedListOf(DialogRootNavReducer(), ScreenRootNavReducer()), initial)
        }

    /** Passes the [Bundle] through a real Parcel to simulate process death, so the restored objects are not the original instances. */
    private fun Bundle.copyViaParcel(): Bundle {
        val parcel = Parcel.obtain()
        return try {
            parcel.writeBundle(this)
            parcel.setDataPosition(0)
            requireNotNull(parcel.readBundle(SavedScreen::class.java.classLoader))
        } finally {
            parcel.recycle()
        }
    }

    @Test
    fun `owner save and restore round-trips stack, ids, extras and dialog through a real parcel`() {
        val screenA = SavedScreen("A").apply { extras.putString("k", "vA") }
        val screenB = SavedScreen("B")
        val dialog = SavedDialog("D").apply { isShowing = true }

        val owner = newOwner(
            singleStackRootState<ComposeScreen, ComposeDialog> {
                screen(screenA)
                screen(screenB)
            }.copy(dialogs = listOf(dialog))
        )
        val idA = screenA.screenId
        val idB = screenB.screenId
        val dialogId = dialog.dialogId

        val saved = Bundle().also(owner::saveState).copyViaParcel()
        val restored = newOwner(singleStackRootState { screen(SavedScreen("init")) })
            .apply { restoreState(saved) }

        val stack = restored.state.currentStack
        assertThat(stack.map { it.screenId }).containsExactly(idA, idB).inOrder()
        assertThat((stack[0] as SavedScreen).tag).isEqualTo("A")
        assertThat(stack[0].extras.getString("k")).isEqualTo("vA")
        assertThat((stack[1] as SavedScreen).tag).isEqualTo("B")

        val restoredDialog = restored.state.dialogs.single()
        assertThat(restoredDialog.dialogId).isEqualTo(dialogId)
        assertThat(restoredDialog.isShowing).isTrue()
        assertThat((restoredDialog as SavedDialog).label).isEqualTo("D")
    }

    // region per-screen saved state

    private var counterValue = -1
    private var setCounter: (Int) -> Unit = {}

    /** Screen that keeps a value in rememberSaveable and exposes it for verification. */
    private inner class CounterScreen : ComposeScreen() {
        @Composable
        override fun Content() {
            var count by rememberSaveable { mutableStateOf(0) }
            counterValue = count
            setCounter = { count = it }
        }

        override fun describeContents(): Int = 0
        override fun writeToParcel(dest: Parcel, flags: Int) = Unit
    }

    @Test
    fun `screen saveable state survives state restoration`() {
        val restorationTester = StateRestorationTester(rule)
        val owner = newOwner(singleStackRootState { screen(CounterScreen()) })

        restorationTester.setContent { AlcubierreRender(owner) }
        rule.waitForIdle()

        rule.runOnIdle { setCounter(7) }
        rule.waitForIdle()
        assertThat(counterValue).isEqualTo(7)

        // Saving the state and restoring the composition (as on process death):
        // the screen value is restored and bound by screenId, restore does not happen twice.
        restorationTester.emulateSavedInstanceStateRestore()
        rule.waitForIdle()

        assertThat(counterValue).isEqualTo(7)
    }

    // endregion
}

/** Screen with a real Parcelable, so that [run.aam.alcubierre.screen.parcel.ScreenParceler] can restore it. */
private class SavedScreen : ComposeScreen {
    val tag: String

    constructor(tag: String) : super() {
        this.tag = tag
    }

    private constructor(parcel: Parcel) : super() {
        tag = parcel.readString().orEmpty()
    }

    @Composable
    override fun Content() = Unit

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(tag)
    }

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<SavedScreen> = object : Parcelable.Creator<SavedScreen> {
            override fun createFromParcel(parcel: Parcel): SavedScreen = SavedScreen(parcel)
            override fun newArray(size: Int): Array<SavedScreen?> = arrayOfNulls(size)
        }
    }
}

/** Dialog with a real Parcelable for testing [run.aam.alcubierre.screen.parcel.DialogParceler]. */
private class SavedDialog : ComposeDialog {
    val label: String

    constructor(label: String) : super() {
        this.label = label
    }

    private constructor(parcel: Parcel) : super() {
        label = parcel.readString().orEmpty()
    }

    @Composable
    override fun Content(hideRequest: HideRequest, onDismissRequest: () -> Unit) = Unit

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(label)
    }

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<SavedDialog> = object : Parcelable.Creator<SavedDialog> {
            override fun createFromParcel(parcel: Parcel): SavedDialog = SavedDialog(parcel)
            override fun newArray(size: Int): Array<SavedDialog?> = arrayOfNulls(size)
        }
    }
}
