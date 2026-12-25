package run.aam.alcubierre.lifecycle.state

import androidx.lifecycle.Lifecycle.State
import com.google.common.truth.Truth.assertThat
import run.aam.alcubierre.lifecycle.state.ScreenEvent.Disposed
import run.aam.alcubierre.lifecycle.state.ScreenEvent.EnterTransitionFinished
import run.aam.alcubierre.lifecycle.state.ScreenEvent.ExitTransitionFinished
import run.aam.alcubierre.lifecycle.state.ScreenEvent.Launched
import run.aam.alcubierre.lifecycle.state.ScreenEvent.ParentLifecycleStateChanged
import run.aam.alcubierre.lifecycle.state.ScreenEvent.Removed
import run.aam.alcubierre.lifecycle.state.ScreenEvent.Stacked
import run.aam.alcubierre.lifecycle.state.ScreenState.Phase
import kotlin.test.Test
import kotlin.test.assertFailsWith

class ScreenStateTransitionsTest {

    // region Helper

    private fun ScreenState.dispatch(vararg events: ScreenEvent): ScreenState =
        events.fold(this) { state, event -> state.transition(event) }

    private val initial = ScreenState.Companion.INITIAL

    // endregion

    // region Initial state

    @Test
    fun `initial state`() {
        assertThat(initial.phase).isEqualTo(Phase.ACTIVE)
        assertThat(initial.lifecycleTarget).isEqualTo(State.INITIALIZED)
        assertThat(initial.parentLifecycleState).isEqualTo(State.INITIALIZED)
        assertThat(initial.launched).isFalse()
    }

    // endregion

    // region Launched

    @Test
    fun `launched with parent RESUMED - RESUMING, capped at STARTED`() {
        val state = initial.transition(Launched(State.RESUMED))

        assertThat(state.phase).isEqualTo(Phase.RESUMING)
        assertThat(state.lifecycleTarget).isEqualTo(State.STARTED)
        assertThat(state.parentLifecycleState).isEqualTo(State.RESUMED)
        assertThat(state.launched).isTrue()
    }

    @Test
    fun `launched with parent STARTED - RESUMING, at STARTED`() {
        val state = initial.transition(Launched(State.STARTED))

        assertThat(state.phase).isEqualTo(Phase.RESUMING)
        assertThat(state.lifecycleTarget).isEqualTo(State.STARTED)
        assertThat(state.parentLifecycleState).isEqualTo(State.STARTED)
        assertThat(state.launched).isTrue()
    }

    @Test
    fun `launched with parent CREATED - NONE, at CREATED`() {
        val state = initial.transition(Launched(State.CREATED))

        assertThat(state.phase).isEqualTo(Phase.ACTIVE)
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

    // region Normal screen lifecycle: Activity parent

    @Test
    fun `normal lifecycle - launched CREATED, parent advances to RESUMED, enter transition`() {
        val state = initial.dispatch(
            Launched(State.CREATED),
            ParentLifecycleStateChanged(State.STARTED),
            ParentLifecycleStateChanged(State.RESUMED)
        )

        assertThat(state.phase).isEqualTo(Phase.ACTIVE)
        assertThat(state.lifecycleTarget).isEqualTo(State.RESUMED)
    }

    @Test
    fun `normal lifecycle - launched RESUMED, enter transition finishes`() {
        val state = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished
        )

        assertThat(state.phase).isEqualTo(Phase.ACTIVE)
        assertThat(state.lifecycleTarget).isEqualTo(State.RESUMED)
    }

    @Test
    fun `parent goes to background and foreground`() {
        val resumed = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished
        )

        val backgrounded = resumed.dispatch(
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

    // region Enter transition gating

    @Test
    fun `RESUMING phase caps lifecycle at STARTED until enter transition`() {
        val state = initial.transition(Launched(State.RESUMED))

        assertThat(state.phase).isEqualTo(Phase.RESUMING)
        assertThat(state.lifecycleTarget).isEqualTo(State.STARTED)

        // Parent state change while RESUMING stays capped
        val parentChanged = state.transition(ParentLifecycleStateChanged(State.STARTED))
        assertThat(parentChanged.lifecycleTarget).isEqualTo(State.STARTED)
    }

    @Test
    fun `enter transition promotes to RESUMED when parent is RESUMED`() {
        val state = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished
        )

        assertThat(state.phase).isEqualTo(Phase.ACTIVE)
        assertThat(state.lifecycleTarget).isEqualTo(State.RESUMED)
    }

    @Test
    fun `enter transition caps at parent state when parent is STARTED`() {
        val state = initial.dispatch(
            Launched(State.STARTED),
            EnterTransitionFinished
        )

        assertThat(state.phase).isEqualTo(Phase.ACTIVE)
        assertThat(state.lifecycleTarget).isEqualTo(State.STARTED)
    }

    @Test
    fun `parent drops to STARTED during RESUMING - enter transition caps at STARTED`() {
        val state = initial.dispatch(
            Launched(State.RESUMED),
            ParentLifecycleStateChanged(State.STARTED),
            EnterTransitionFinished
        )

        assertThat(state.phase).isEqualTo(Phase.ACTIVE)
        assertThat(state.lifecycleTarget).isEqualTo(State.STARTED)
    }

    // endregion

    // region Stacked

    @Test
    fun `stacked - lifecycle drops to CREATED, phase becomes STACKED`() {
        val active = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished
        )

        val stacked = active.transition(Stacked)

        assertThat(stacked.phase).isEqualTo(Phase.STACKED)
        assertThat(stacked.lifecycleTarget).isEqualTo(State.CREATED)
        assertThat(stacked.launched).isTrue()
    }

    @Test
    fun `stacked screen is capped at CREATED when parent changes`() {
        val stacked = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished,
            Stacked
        )

        // Parent goes to STARTED - stacked screen stays at CREATED
        val parentChanged = stacked.transition(ParentLifecycleStateChanged(State.STARTED))
        assertThat(parentChanged.lifecycleTarget).isEqualTo(State.CREATED)
        assertThat(parentChanged.phase).isEqualTo(Phase.STACKED)
    }

    @Test
    fun `stacked screen follows parent below CREATED`() {
        val stacked = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished,
            Stacked
        )

        val parentCreated = stacked.transition(ParentLifecycleStateChanged(State.CREATED))
        assertThat(parentCreated.lifecycleTarget).isEqualTo(State.CREATED)
    }

    @Test
    fun `stacked when not yet created - no-op`() {
        val stacked = initial.transition(Stacked)
        assertThat(stacked).isSameInstanceAs(initial)
    }

    @Test
    fun `stacked when FINISHING - no-op`() {
        val finishing = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished,
            Removed
        )
        assertThat(finishing.phase).isEqualTo(Phase.FINISHING)

        val stacked = finishing.transition(Stacked)
        assertThat(stacked.phase).isEqualTo(Phase.FINISHING)
    }

    // endregion

    // region Stacked → return (AnimatedContent bug fix)

    @Test
    fun `stacked screen returns via enter transition - lifecycle restored`() {
        val stacked = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished,
            Stacked
        )

        assertThat(stacked.phase).isEqualTo(Phase.STACKED)
        assertThat(stacked.lifecycleTarget).isEqualTo(State.CREATED)

        // Enter transition fires when screen becomes target again
        val returned = stacked.transition(EnterTransitionFinished)

        assertThat(returned.phase).isEqualTo(Phase.ACTIVE)
        assertThat(returned.lifecycleTarget).isEqualTo(State.RESUMED)
    }

    @Test
    fun `stacked screen returns - caps at parent state`() {
        val stacked = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished,
            Stacked,
            ParentLifecycleStateChanged(State.STARTED)
        )

        val returned = stacked.transition(EnterTransitionFinished)

        assertThat(returned.phase).isEqualTo(Phase.ACTIVE)
        assertThat(returned.lifecycleTarget).isEqualTo(State.STARTED)
    }

    // endregion

    // region Stacked → disposed → relaunched (normal pop)

    @Test
    fun `stacked, disposed, relaunched - full recovery`() {
        val stacked = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished,
            Stacked,
            Disposed
        )

        assertThat(stacked.launched).isFalse()
        assertThat(stacked.lifecycleTarget).isEqualTo(State.CREATED)

        // Re-enters composition
        val relaunched = stacked.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished
        )

        assertThat(relaunched.phase).isEqualTo(Phase.ACTIVE)
        assertThat(relaunched.lifecycleTarget).isEqualTo(State.RESUMED)
        assertThat(relaunched.launched).isTrue()
    }

    // endregion

    // region Removed

    @Test
    fun `removed when visible - FINISHING, lifecycle to CREATED`() {
        val active = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished
        )

        val removed = active.transition(Removed)

        assertThat(removed.phase).isEqualTo(Phase.FINISHING)
        assertThat(removed.lifecycleTarget).isEqualTo(State.CREATED)
    }

    @Test
    fun `removed when at CREATED - immediate DESTROYED`() {
        val stacked = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished,
            Stacked
        )
        assertThat(stacked.lifecycleTarget).isEqualTo(State.CREATED)

        val removed = stacked.transition(Removed)

        assertThat(removed.phase).isEqualTo(Phase.ACTIVE)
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
            EnterTransitionFinished,
            Stacked,
            Removed
        )
        assertThat(destroyed.lifecycleTarget).isEqualTo(State.DESTROYED)

        val again = destroyed.transition(Removed)
        assertThat(again).isSameInstanceAs(destroyed)
    }

    // endregion

    // region FINISHING lifecycle

    @Test
    fun `FINISHING screen is capped at CREATED when parent changes`() {
        val finishing = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished,
            Removed
        )
        assertThat(finishing.phase).isEqualTo(Phase.FINISHING)

        val parentChanged = finishing.transition(ParentLifecycleStateChanged(State.STARTED))
        assertThat(parentChanged.lifecycleTarget).isEqualTo(State.CREATED)
    }

    @Test
    fun `exit transition finishes FINISHING screen - DESTROYED`() {
        val finishing = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished,
            Removed
        )

        val destroyed = finishing.transition(ExitTransitionFinished)

        assertThat(destroyed.phase).isEqualTo(Phase.ACTIVE)
        assertThat(destroyed.lifecycleTarget).isEqualTo(State.DESTROYED)
    }

    @Test
    fun `exit transition on non-FINISHING screen - no-op`() {
        val active = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished
        )

        val after = active.transition(ExitTransitionFinished)
        assertThat(after).isSameInstanceAs(active)
    }

    // endregion

    // region Disposed

    @Test
    fun `disposed resets launched`() {
        val active = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished
        )
        assertThat(active.launched).isTrue()

        val disposed = active.transition(Disposed)
        assertThat(disposed.launched).isFalse()
        // Everything else stays the same
        assertThat(disposed.phase).isEqualTo(active.phase)
        assertThat(disposed.lifecycleTarget).isEqualTo(active.lifecycleTarget)
        assertThat(disposed.parentLifecycleState).isEqualTo(active.parentLifecycleState)
    }

    // endregion

    // region ParentLifecycleStateChanged

    @Test
    fun `parent state change when DESTROYED - no-op`() {
        val destroyed = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished,
            Stacked,
            Removed
        )
        assertThat(destroyed.lifecycleTarget).isEqualTo(State.DESTROYED)

        val after = destroyed.transition(ParentLifecycleStateChanged(State.RESUMED))
        assertThat(after).isSameInstanceAs(destroyed)
    }

    @Test
    fun `parent state change with same state - no-op`() {
        val active = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished
        )

        val after = active.transition(ParentLifecycleStateChanged(State.RESUMED))
        assertThat(after).isSameInstanceAs(active)
    }

    // endregion

    // region Nested render scenarios

    @Test
    fun `nested - inner screen launched with parent at STARTED gets RESUMING gate`() {
        // Outer screen is RESUMING (at STARTED), inner screen launched
        val inner = initial.transition(Launched(State.STARTED))

        assertThat(inner.phase).isEqualTo(Phase.RESUMING)
        assertThat(inner.lifecycleTarget).isEqualTo(State.STARTED)

        // Outer screen finishes animation, promotes to RESUMED
        // Inner observer fires
        val parentResumed = inner.transition(ParentLifecycleStateChanged(State.RESUMED))
        // RESUMING caps at STARTED
        assertThat(parentResumed.lifecycleTarget).isEqualTo(State.STARTED)
        assertThat(parentResumed.phase).isEqualTo(Phase.RESUMING)

        // Inner enter transition finishes
        val entered = parentResumed.transition(EnterTransitionFinished)
        assertThat(entered.phase).isEqualTo(Phase.ACTIVE)
        assertThat(entered.lifecycleTarget).isEqualTo(State.RESUMED)
    }

    @Test
    fun `nested - stacked outer screen freezes inner render`() {
        // Inner screen is active, outer screen gets stacked
        // Outer lifecycle → CREATED → inner ParentLifecycleStateChanged(CREATED)
        val active = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished
        )

        val parentStacked = active.transition(ParentLifecycleStateChanged(State.CREATED))
        assertThat(parentStacked.lifecycleTarget).isEqualTo(State.CREATED)
    }

    @Test
    fun `nested - outer screen returns, inner screen recovers`() {
        val active = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished
        )

        // Outer stacked → inner follows parent to CREATED
        val frozen = active.transition(ParentLifecycleStateChanged(State.CREATED))
        assertThat(frozen.lifecycleTarget).isEqualTo(State.CREATED)

        // Outer returns → inner follows parent back to RESUMED
        val recovered = frozen.dispatch(
            ParentLifecycleStateChanged(State.STARTED),
            ParentLifecycleStateChanged(State.RESUMED)
        )
        assertThat(recovered.lifecycleTarget).isEqualTo(State.RESUMED)
    }

    // endregion

    // region Full scenario: forward navigation with animation

    @Test
    fun `full scenario - forward, animation, back (screen leaves composition)`() {
        // Screen A enters
        val screenA = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished
        )
        assertThat(screenA.lifecycleTarget).isEqualTo(State.RESUMED)

        // Push screen B → A stacked
        val aStacked = screenA.transition(Stacked)
        assertThat(aStacked.phase).isEqualTo(Phase.STACKED)
        assertThat(aStacked.lifecycleTarget).isEqualTo(State.CREATED)

        // Animation finishes, A leaves composition
        val aDisposed = aStacked.transition(Disposed)
        assertThat(aDisposed.launched).isFalse()

        // Pop screen B → A re-enters composition
        val aRelaunched = aDisposed.transition(Launched(State.RESUMED))
        assertThat(aRelaunched.phase).isEqualTo(Phase.RESUMING)
        assertThat(aRelaunched.lifecycleTarget).isEqualTo(State.STARTED)

        // Enter animation finishes
        val aResumed = aRelaunched.transition(EnterTransitionFinished)
        assertThat(aResumed.phase).isEqualTo(Phase.ACTIVE)
        assertThat(aResumed.lifecycleTarget).isEqualTo(State.RESUMED)
    }

    @Test
    fun `full scenario - forward, quick back (screen stays in composition - AnimatedContent)`() {
        // Screen A enters
        val screenA = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished
        )

        // Push screen B → A stacked, stays in composition (AnimatedContent)
        val aStacked = screenA.transition(Stacked)
        assertThat(aStacked.phase).isEqualTo(Phase.STACKED)
        assertThat(aStacked.lifecycleTarget).isEqualTo(State.CREATED)
        assertThat(aStacked.launched).isTrue() // never disposed!

        // Quick back → A becomes target again, enter transition finishes
        val aReturned = aStacked.transition(EnterTransitionFinished)
        assertThat(aReturned.phase).isEqualTo(Phase.ACTIVE)
        assertThat(aReturned.lifecycleTarget).isEqualTo(State.RESUMED)
    }

    // endregion

    // region Full scenario: screen removal with animation

    @Test
    fun `full scenario - removed while visible, exit animation, destroyed`() {
        val active = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished
        )

        // Removed while visible
        val removed = active.transition(Removed)
        assertThat(removed.phase).isEqualTo(Phase.FINISHING)
        assertThat(removed.lifecycleTarget).isEqualTo(State.CREATED)

        // Exit animation finishes
        val destroyed = removed.transition(ExitTransitionFinished)
        assertThat(destroyed.phase).isEqualTo(Phase.ACTIVE)
        assertThat(destroyed.lifecycleTarget).isEqualTo(State.DESTROYED)
    }

    @Test
    fun `full scenario - removed after stacked (not visible) - immediate destroy`() {
        val stacked = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished,
            Stacked
        )

        val removed = stacked.transition(Removed)
        assertThat(removed.phase).isEqualTo(Phase.ACTIVE)
        assertThat(removed.lifecycleTarget).isEqualTo(State.DESTROYED)
    }

    // endregion

    // region Full scenario: onRemoved then onStacked (documented edge case)

    @Test
    fun `removed then stacked on visible screen - FINISHING preserved`() {
        val active = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished
        )

        val state = active.dispatch(Removed, Stacked)

        assertThat(state.phase).isEqualTo(Phase.FINISHING)
        assertThat(state.lifecycleTarget).isEqualTo(State.CREATED)
    }

    @Test
    fun `removed then stacked on invisible screen - already DESTROYED`() {
        val stacked = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished,
            Stacked
        )

        val state = stacked.dispatch(Removed, Stacked)

        assertThat(state.lifecycleTarget).isEqualTo(State.DESTROYED)
    }

    // endregion

    // region Config change scenario

    @Test
    fun `stacked screen - parent oscillates during animation - stays capped at CREATED`() {
        val stacked = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished,
            Stacked
        )

        // Activity goes to background and back during exit animation
        val oscillated = stacked.dispatch(
            ParentLifecycleStateChanged(State.STARTED),
            ParentLifecycleStateChanged(State.CREATED),
            ParentLifecycleStateChanged(State.STARTED),
            ParentLifecycleStateChanged(State.RESUMED)
        )

        // STACKED phase keeps lifecycle capped at CREATED
        assertThat(oscillated.phase).isEqualTo(Phase.STACKED)
        assertThat(oscillated.lifecycleTarget).isEqualTo(State.CREATED)
    }

    // endregion

    // region Host recreation (Activity destroyed while screen is retained)

    @Test
    fun `parent destroyed while active - capped at CREATED, not DESTROYED`() {
        val active = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished
        )

        // Host Activity is destroyed (not a config change, not a screen removal).
        // The screen is retained (held outside presentation), so it must NOT be destroyed.
        val afterHostDestroy = active.dispatch(
            ParentLifecycleStateChanged(State.CREATED),
            ParentLifecycleStateChanged(State.DESTROYED)
        )

        assertThat(afterHostDestroy.lifecycleTarget).isEqualTo(State.CREATED)
        assertThat(afterHostDestroy.parentLifecycleState).isEqualTo(State.DESTROYED)
    }

    @Test
    fun `parent destroyed, disposed, relaunched - full recovery (no invalid DESTROYED to STARTED)`() {
        // Reproduces the original crash: a retained screen whose host Activity is destroyed and
        // then recreated must come back up cleanly instead of jumping DESTROYED → STARTED.
        val active = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished
        )

        // Host destroyed → composition disposed.
        val detached = active.dispatch(
            ParentLifecycleStateChanged(State.CREATED),
            ParentLifecycleStateChanged(State.DESTROYED),
            Disposed
        )
        assertThat(detached.lifecycleTarget).isEqualTo(State.CREATED)
        assertThat(detached.launched).isFalse()

        // Same screen re-enters composition under the recreated host.
        val relaunched = detached.transition(Launched(State.RESUMED))
        // CREATED → STARTED is a legal forward transition (the crash was DESTROYED → STARTED).
        assertThat(relaunched.lifecycleTarget).isEqualTo(State.STARTED)
        assertThat(relaunched.phase).isEqualTo(Phase.RESUMING)
        assertThat(relaunched.launched).isTrue()

        val resumed = relaunched.transition(EnterTransitionFinished)
        assertThat(resumed.lifecycleTarget).isEqualTo(State.RESUMED)
        assertThat(resumed.phase).isEqualTo(Phase.ACTIVE)
    }

    @Test
    fun `parent destroyed while stacked - stays CREATED`() {
        val stacked = initial.dispatch(
            Launched(State.RESUMED),
            EnterTransitionFinished,
            Stacked
        )

        val afterHostDestroy = stacked.transition(ParentLifecycleStateChanged(State.DESTROYED))

        assertThat(afterHostDestroy.lifecycleTarget).isEqualTo(State.CREATED)
        assertThat(afterHostDestroy.phase).isEqualTo(Phase.STACKED)
    }

    // endregion
}
