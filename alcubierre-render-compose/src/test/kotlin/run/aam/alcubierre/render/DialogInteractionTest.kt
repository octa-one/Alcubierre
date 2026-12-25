package run.aam.alcubierre.render

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import run.aam.alcubierre.action.back
import run.aam.alcubierre.action.dismissDialog
import run.aam.alcubierre.action.forward
import run.aam.alcubierre.action.showDialog
import run.aam.alcubierre.reduce.BatchRootNavReducer
import run.aam.alcubierre.reduce.DialogRootNavReducer
import run.aam.alcubierre.reduce.ScreenRootNavReducer
import run.aam.alcubierre.reduce.builder.reducerLinkedListOf
import run.aam.alcubierre.state.singleStackRootState
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class DialogInteractionTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `screen stays RESUMED when dialog is shown`() {
        val a = TestScreen("A")
        val dialog = TestDialog("D1")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.showDialog(dialog)
        composeTestRule.waitForIdle()

        assertThat(dialog.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `dismiss dialog via action`() {
        val a = TestScreen("A")
        val dialog = TestDialog("D1")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.showDialog(dialog)
        composeTestRule.waitForIdle()

        owner.dismissDialog()
        composeTestRule.waitForIdle()

        assertThat(dialog.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `back dismisses dialog - does not pop screen`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val dialog = TestDialog("D1")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()

        owner.showDialog(dialog)
        composeTestRule.waitForIdle()

        owner.back()
        composeTestRule.waitForIdle()

        // Dialog dismissed, screen B still on top
        assertThat(dialog.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
    }

    @Test
    fun `multiple dialogs - only first is visible`() {
        val a = TestScreen("A")
        val d1 = TestDialog("D1")
        val d2 = TestDialog("D2")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.showDialog(d1)
        composeTestRule.waitForIdle()

        owner.showDialog(d2)
        composeTestRule.waitForIdle()

        assertThat(d1.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `dismiss first dialog - next becomes visible`() {
        val a = TestScreen("A")
        val d1 = TestDialog("D1")
        val d2 = TestDialog("D2")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.showDialog(d1)
        composeTestRule.waitForIdle()
        owner.showDialog(d2)
        composeTestRule.waitForIdle()

        owner.dismissDialog()
        composeTestRule.waitForIdle()

        assertThat(d1.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        assertThat(d2.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `requestDismissDialog closes dialog without reducer`() {
        val a = TestScreen("A")
        val dialog = TestDialog("D1")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.showDialog(dialog)
        composeTestRule.waitForIdle()

        owner.requestDismissDialog()
        composeTestRule.waitForIdle()

        assertThat(dialog.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `forward auto-closes dialog when closeDialogsOnActions enabled`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val dialog = TestDialog("D1")
        val owner = createTestNavDriveOwner(
            initialState = singleStackRootState { screen(a) },
            reducer = reducerLinkedListOf(
                BatchRootNavReducer(),
                DialogRootNavReducer(closeDialogsOnActions = true),
                ScreenRootNavReducer()
            )
        )

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.showDialog(dialog)
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()

        assertThat(dialog.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `dialog survives forward when closeDialogsOnActions disabled`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val dialog = TestDialog("D1")
        val owner = createTestNavDriveOwner(
            initialState = singleStackRootState { screen(a) },
            reducer = reducerLinkedListOf(
                BatchRootNavReducer(),
                DialogRootNavReducer(closeDialogsOnActions = false),
                ScreenRootNavReducer()
            )
        )

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.showDialog(dialog)
        composeTestRule.waitForIdle()

        owner.forward(b)
        composeTestRule.waitForIdle()

        assertThat(dialog.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `interrupted hide animation does not stop navigation`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        // SheetState.hide() throws CancellationException when the animation is interrupted by a gesture.
        val dialog = TestDialog("D1", hideAction = { throw CancellationException("interrupted") })
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.showDialog(dialog)
        composeTestRule.waitForIdle()

        owner.dismissDialog()
        composeTestRule.waitForIdle()
        assertThat(dialog.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)

        owner.forward(b)
        composeTestRule.waitForIdle()
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `dialog is closed after the host stops during the hide animation`() {
        var hideCalls = 0
        val a = TestScreen("A")
        val dialog = TestDialog("D1", hideAction = { if (++hideCalls == 1) awaitCancellation() })
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.setContent { AlcubierreRender(owner) }
        composeTestRule.waitForIdle()

        owner.showDialog(dialog)
        composeTestRule.waitForIdle()

        owner.dismissDialog()
        composeTestRule.waitForIdle()

        // The render is cancelled, not the animation, so the dialog is hidden again after the restart.
        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        assertThat(dialog.lifecycleState).isEqualTo(Lifecycle.State.CREATED)

        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeTestRule.waitForIdle()
        assertThat(hideCalls).isEqualTo(2)
        assertThat(dialog.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }
}
