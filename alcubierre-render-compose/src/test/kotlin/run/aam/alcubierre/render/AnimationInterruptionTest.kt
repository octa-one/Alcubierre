package run.aam.alcubierre.render

import androidx.activity.ComponentActivity
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import run.aam.alcubierre.action.back
import run.aam.alcubierre.action.forward
import run.aam.alcubierre.action.replace
import run.aam.alcubierre.state.singleStackRootState
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class AnimationInterruptionTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun setAnimatedContent(owner: run.aam.alcubierre.ComposeNavDriveOwner) {
        composeTestRule.setContent {
            AlcubierreAnimatedRender(
                navDriveOwner = owner,
                transition = {
                    fadeIn(tween(5000)) togetherWith fadeOut(tween(5000))
                }
            )
        }
    }

    @Test
    fun `forward during forward animation - interrupted screen is stacked`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.mainClock.autoAdvance = false
        setAnimatedContent(owner)
        composeTestRule.mainClock.advanceTimeBy(1000)

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)

        // Start A→B animation
        owner.forward(b)
        composeTestRule.mainClock.advanceTimeBy(500)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.STARTED)

        // Interrupt with forward C while A→B animation is still running
        owner.forward(c)
        composeTestRule.mainClock.advanceTimeBy(500)
        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.STARTED)

        // B should be stacked (in backstack, not destroyed)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)

        // Let animation complete
        composeTestRule.mainClock.advanceTimeBy(10_000)
        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }

    @Test
    fun `back during forward animation - entering screen is destroyed`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.mainClock.autoAdvance = false
        setAnimatedContent(owner)
        composeTestRule.mainClock.advanceTimeBy(1000)

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)

        // Start A→B animation
        owner.forward(b)
        composeTestRule.mainClock.advanceTimeBy(500)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.STARTED)

        // Back while B is still animating in
        owner.back()
        composeTestRule.mainClock.advanceTimeBy(10_000)

        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
    }

    @Test
    fun `replace during forward animation`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.mainClock.autoAdvance = false
        setAnimatedContent(owner)
        composeTestRule.mainClock.advanceTimeBy(1000)

        // Start A→B animation
        owner.forward(b)
        composeTestRule.mainClock.advanceTimeBy(500)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.STARTED)

        // Replace B with C while animation is running
        owner.replace(c)
        composeTestRule.mainClock.advanceTimeBy(10_000)

        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
        // A is still in backstack
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
    }

    @Test
    fun `multiple forwards without waiting for animation`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val d = TestScreen("D")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.mainClock.autoAdvance = false
        setAnimatedContent(owner)
        composeTestRule.mainClock.advanceTimeBy(1000)

        // Rapid-fire forwards
        owner.forward(b)
        composeTestRule.mainClock.advanceTimeBy(100)
        owner.forward(c)
        composeTestRule.mainClock.advanceTimeBy(100)
        owner.forward(d)
        composeTestRule.mainClock.advanceTimeBy(10_000)

        assertThat(d.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
    }

    @Test
    fun `forward then back then forward during single animation window`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.mainClock.autoAdvance = false
        setAnimatedContent(owner)
        composeTestRule.mainClock.advanceTimeBy(1000)

        owner.forward(b)
        composeTestRule.mainClock.advanceTimeBy(500)
        owner.back()
        composeTestRule.mainClock.advanceTimeBy(500)
        owner.forward(c)
        composeTestRule.mainClock.advanceTimeBy(10_000)

        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.DESTROYED)
    }

    @Test
    fun `crossfade forward during animation`() {
        val a = TestScreen("A")
        val b = TestScreen("B")
        val c = TestScreen("C")
        val owner = createTestNavDriveOwner(singleStackRootState { screen(a) })

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            @OptIn(androidx.compose.animation.ExperimentalAnimationApi::class)
            AlcubierreCrossfadeRender(
                navDriveOwner = owner,
                animationSpec = tween(5000)
            )
        }
        composeTestRule.mainClock.advanceTimeBy(1000)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)

        // Start A→B crossfade
        owner.forward(b)
        composeTestRule.mainClock.advanceTimeBy(500)

        // Interrupt with forward C
        owner.forward(c)
        composeTestRule.mainClock.advanceTimeBy(10_000)

        assertThat(c.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
        assertThat(b.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
        assertThat(a.lifecycleState).isEqualTo(Lifecycle.State.CREATED)
    }
}
