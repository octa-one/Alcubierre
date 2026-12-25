package run.aam.alcubierre.sample.condition

import run.aam.alcubierre.action.forward
import run.aam.alcubierre.condition.AnyNavDrive
import run.aam.alcubierre.condition.ConditionalTarget
import run.aam.alcubierre.condition.NavCondition
import run.aam.alcubierre.sample.Counter
import run.aam.alcubierre.sample.screen.SampleScreen
import javax.inject.Inject

class SampleConditionalTarget : ConditionalTarget(SampleNavCondition::class)

class SampleNavCondition @Inject constructor(
    private val toggle: Toggle
) : NavCondition {

    override fun AnyNavDrive.resolve(target: ConditionalTarget) {
        if (toggle.enabled()) {
            forward(SampleScreen(Counter.increment()))
        } else {
            null
        }
    }
}
