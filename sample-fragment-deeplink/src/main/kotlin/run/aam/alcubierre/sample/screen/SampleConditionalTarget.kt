package run.aam.alcubierre.sample.screen

import run.aam.alcubierre.action.forward
import run.aam.alcubierre.condition.AnyNavDrive
import run.aam.alcubierre.condition.ConditionalTarget
import run.aam.alcubierre.condition.NavCondition
import run.aam.alcubierre.deeplink.processor.api.Deeplink

@Deeplink("myapp://sample/condition")
class SampleConditionalTarget(
    @Deeplink.Query val id: Int
) : ConditionalTarget(SampleNavCondition::class)

class SampleNavCondition : NavCondition {

    override fun AnyNavDrive.resolve(target: ConditionalTarget) {
        target as SampleConditionalTarget
        forward(SampleScreen(target.id * -1))
    }
}
