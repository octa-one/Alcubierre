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
import run.aam.alcubierre.action.forward
import run.aam.alcubierre.state.singleStackRootState
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class AnimationIntegrationTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `lifecycle is STARTED during enter animation and RESUMED after completion`() {
        val screenA = TestScreen("A")
        val screenB = TestScreen("B")
        val owner = createTestNavDriveOwner(
            singleStackRootState { screen(screenA) }
        )

        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.setContent {
            AlcubierreAnimatedRender(
                navDriveOwner = owner,
                transition = {
                    fadeIn(tween(5000)) togetherWith fadeOut(tween(5000))
                }
            )
        }

        // Let initial composition and effects settle
        composeTestRule.mainClock.advanceTimeBy(1000)
        assertThat(screenA.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)

        // Push screen B to start the animation
        owner.forward(screenB)

        // Advance into the animation (500ms of 5000ms)
        composeTestRule.mainClock.advanceTimeBy(500)

        // During animation: B should be STARTED (RESUMING phase, capped at STARTED)
        assertThat(screenB.lifecycleState).isEqualTo(Lifecycle.State.STARTED)

        // Advance past the full animation duration
        composeTestRule.mainClock.advanceTimeBy(5000)

        // After animation completes: B should be RESUMED
        assertThat(screenB.lifecycleState).isEqualTo(Lifecycle.State.RESUMED)
    }
}
