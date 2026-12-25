package run.aam.alcubierre.sample.condition

import javax.inject.Inject
import kotlin.random.Random

class Toggle @Inject constructor() {

    fun enabled(): Boolean =
        Random.nextBoolean()
}
