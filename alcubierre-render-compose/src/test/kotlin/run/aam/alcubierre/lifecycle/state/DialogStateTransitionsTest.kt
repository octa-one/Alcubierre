package run.aam.alcubierre.lifecycle.state

import androidx.lifecycle.Lifecycle.State
import com.google.common.truth.Truth.assertThat
import run.aam.alcubierre.lifecycle.state.DialogEvent.Disposed
import run.aam.alcubierre.lifecycle.state.DialogEvent.Launched
import run.aam.alcubierre.lifecycle.state.DialogEvent.ParentLifecycleStateChanged
import run.aam.alcubierre.lifecycle.state.DialogEvent.Removed
import kotlin.test.Test
import kotlin.test.assertFailsWith

class DialogStateTransitionsTest {

    // region Helper

    private fun DialogState.dispatch(vararg events: DialogEvent): DialogState =
        events.fold(this) { state, event -> state.transition(event) }

    private val initial = DialogState.Companion.INITIAL

    // endregion

    // region Initial state

    @Test
    fun `initial state`() {
        assertThat(initial.lifecycleTarget).isEqualTo(State.INITIALIZED)
        assertThat(initial.parentLifecycleState).isEqualTo(State.INITIALIZED)
        assertThat(initial.launched).isFalse()
    }

    // endregion

    // region Launched

    @Test
    fun `launched with parent RESUMED`() {
        val state = initial.transition(Launched(State.RESUMED))

        assertThat(state.lifecycleTarget).isEqualTo(State.RESUMED)
        assertThat(state.parentLifecycleState).isEqualTo(State.RESUMED)
        assertThat(state.launched).isTrue()
    }

    @Test
    fun `launched with parent STARTED`() {
        val state = initial.transition(Launched(State.STARTED))

        assertThat(state.lifecycleTarget).isEqualTo(State.STARTED)
        assertThat(state.parentLifecycleState).isEqualTo(State.STARTED)
        assertThat(state.launched).isTrue()
    }

    @Test
    fun `launched with parent CREATED`() {
        val state = initial.transition(Launched(State.CREATED))

        assertThat(state.lifecycleTarget).isEqualTo(State.CREATED)
        assertThat(state.parentLifecycleState).isEqualTo(State.CREATED)
        assertThat(state.launched).isTrue()
    }

    @Test
    fun `launched with parent INITIALIZED - fails check`() {
        assertFailsWith<IllegalStateException> {
            initial.transition(Launched(State.INITIALIZED))
        }
    }

    @Test
    fun `launched with parent DESTROYED - fails check`() {
        assertFailsWith<IllegalStateException> {
            initial.transition(Launched(State.DESTROYED))
        }
    }

    @Test
    fun `launched when already launched - no-op`() {
        val launched = initial.transition(Launched(State.RESUMED))
        val again = launched.transition(Launched(State.RESUMED))

        assertThat(again).isSameInstanceAs(launched)
    }

    // endregion

    // region Normal dialog lifecycle

    @Test
    fun `normal lifecycle - launched, parent advances`() {
        val state = initial.dispatch(
            Launched(State.CREATED),
            ParentLifecycleStateChanged(State.STARTED),
            ParentLifecycleStateChanged(State.RESUMED)
        )

        assertThat(state.lifecycleTarget).isEqualTo(State.RESUMED)
    }

    @Test
    fun `parent goes to background and foreground`() {
        val active = initial.transition(Launched(State.RESUMED))

        val backgrounded = active.dispatch(
            ParentLifecycleStateChanged(State.STARTED),
            ParentLifecycleStateChanged(State.CREATED)
        )
        assertThat(backgrounded.lifecycleTarget).isEqualTo(State.CREATED)

        val foregrounded = backgrounded.dispatch(
            ParentLifecycleStateChanged(State.STARTED),
            ParentLifecycleStateChanged(State.RESUMED)
        )
        assertThat(foregrounded.lifecycleTarget).isEqualTo(State.RESUMED)
    }

    // endregion

    // region Removed

    @Test
    fun `removed when active - immediate DESTROYED`() {
        val active = initial.transition(Launched(State.RESUMED))

        val removed = active.transition(Removed)

        assertThat(removed.lifecycleTarget).isEqualTo(State.DESTROYED)
    }

    @Test
    fun `removed when at CREATED - immediate DESTROYED`() {
        val created = initial.transition(Launched(State.CREATED))

        val removed = created.transition(Removed)

        assertThat(removed.lifecycleTarget).isEqualTo(State.DESTROYED)
    }

    @Test
    fun `removed when not yet created - no-op`() {
        val removed = initial.transition(Removed)
        assertThat(removed).isSameInstanceAs(initial)
    }

    @Test
    fun `removed when already DESTROYED - no-op`() {
        val destroyed = initial.dispatch(
            Launched(State.RESUMED),
            Removed
        )
        assertThat(destroyed.lifecycleTarget).isEqualTo(State.DESTROYED)

        val again = destroyed.transition(Removed)
        assertThat(again).isSameInstanceAs(destroyed)
    }

    // endregion

    // region Disposed

    @Test
    fun `disposed resets launched`() {
        val active = initial.transition(Launched(State.RESUMED))
        assertThat(active.launched).isTrue()

        val disposed = active.transition(Disposed)
        assertThat(disposed.launched).isFalse()
        assertThat(disposed.lifecycleTarget).isEqualTo(active.lifecycleTarget)
        assertThat(disposed.parentLifecycleState).isEqualTo(active.parentLifecycleState)
    }

    // endregion

    // region ParentLifecycleStateChanged

    @Test
    fun `parent state change when DESTROYED - no-op`() {
        val destroyed = initial.dispatch(
            Launched(State.RESUMED),
            Removed
        )
        assertThat(destroyed.lifecycleTarget).isEqualTo(State.DESTROYED)

        val after = destroyed.transition(ParentLifecycleStateChanged(State.RESUMED))
        assertThat(after).isSameInstanceAs(destroyed)
    }

    @Test
    fun `parent state change with same state - no-op`() {
        val active = initial.transition(Launched(State.RESUMED))

        val after = active.transition(ParentLifecycleStateChanged(State.RESUMED))
        assertThat(after).isSameInstanceAs(active)
    }

    @Test
    fun `parent state follows directly - no flags or caps`() {
        val active = initial.transition(Launched(State.RESUMED))

        val started = active.transition(ParentLifecycleStateChanged(State.STARTED))
        assertThat(started.lifecycleTarget).isEqualTo(State.STARTED)

        val created = started.transition(ParentLifecycleStateChanged(State.CREATED))
        assertThat(created.lifecycleTarget).isEqualTo(State.CREATED)

        val resumed = created.dispatch(
            ParentLifecycleStateChanged(State.STARTED),
            ParentLifecycleStateChanged(State.RESUMED)
        )
        assertThat(resumed.lifecycleTarget).isEqualTo(State.RESUMED)
    }

    // endregion

    // region Full scenarios

    @Test
    fun `full scenario - dialog shown, parent backgrounds, foregrounds, dialog dismissed`() {
        val dialog = initial.transition(Launched(State.RESUMED))
        assertThat(dialog.lifecycleTarget).isEqualTo(State.RESUMED)

        val backgrounded = dialog.dispatch(
            ParentLifecycleStateChanged(State.STARTED),
            ParentLifecycleStateChanged(State.CREATED)
        )
        assertThat(backgrounded.lifecycleTarget).isEqualTo(State.CREATED)

        val foregrounded = backgrounded.dispatch(
            ParentLifecycleStateChanged(State.STARTED),
            ParentLifecycleStateChanged(State.RESUMED)
        )
        assertThat(foregrounded.lifecycleTarget).isEqualTo(State.RESUMED)

        val removed = foregrounded.transition(Removed)
        assertThat(removed.lifecycleTarget).isEqualTo(State.DESTROYED)

        val disposed = removed.transition(Disposed)
        assertThat(disposed.launched).isFalse()
    }

    @Test
    fun `full scenario - dialog removed while parent in background`() {
        val dialog = initial.transition(Launched(State.RESUMED))

        val backgrounded = dialog.dispatch(
            ParentLifecycleStateChanged(State.STARTED),
            ParentLifecycleStateChanged(State.CREATED)
        )
        assertThat(backgrounded.lifecycleTarget).isEqualTo(State.CREATED)

        val removed = backgrounded.transition(Removed)
        assertThat(removed.lifecycleTarget).isEqualTo(State.DESTROYED)
    }

    @Test
    fun `full scenario - nested render, inner dialog follows outer screen lifecycle`() {
        // Outer screen at STARTED (e.g., during enter animation)
        val dialog = initial.transition(Launched(State.STARTED))
        assertThat(dialog.lifecycleTarget).isEqualTo(State.STARTED)

        // Outer screen promotes to RESUMED
        val promoted = dialog.transition(ParentLifecycleStateChanged(State.RESUMED))
        assertThat(promoted.lifecycleTarget).isEqualTo(State.RESUMED)

        // Outer screen gets stacked → lifecycle drops to CREATED
        val frozen = promoted.transition(ParentLifecycleStateChanged(State.CREATED))
        assertThat(frozen.lifecycleTarget).isEqualTo(State.CREATED)

        // Outer screen returns
        val recovered = frozen.dispatch(
            ParentLifecycleStateChanged(State.STARTED),
            ParentLifecycleStateChanged(State.RESUMED)
        )
        assertThat(recovered.lifecycleTarget).isEqualTo(State.RESUMED)
    }

    // endregion

    // region Host recreation (Activity destroyed while dialog is retained)

    @Test
    fun `parent destroyed while active - capped at CREATED, not DESTROYED`() {
        val active = initial.transition(Launched(State.RESUMED))

        val afterHostDestroy = active.transition(ParentLifecycleStateChanged(State.DESTROYED))

        assertThat(afterHostDestroy.lifecycleTarget).isEqualTo(State.CREATED)
        assertThat(afterHostDestroy.parentLifecycleState).isEqualTo(State.DESTROYED)
    }

    @Test
    fun `parent destroyed, disposed, relaunched - full recovery`() {
        val active = initial.transition(Launched(State.RESUMED))

        val detached = active.dispatch(
            ParentLifecycleStateChanged(State.DESTROYED),
            Disposed
        )
        assertThat(detached.lifecycleTarget).isEqualTo(State.CREATED)
        assertThat(detached.launched).isFalse()

        val relaunched = detached.transition(Launched(State.RESUMED))
        assertThat(relaunched.lifecycleTarget).isEqualTo(State.RESUMED)
        assertThat(relaunched.launched).isTrue()
    }

    // endregion
}
