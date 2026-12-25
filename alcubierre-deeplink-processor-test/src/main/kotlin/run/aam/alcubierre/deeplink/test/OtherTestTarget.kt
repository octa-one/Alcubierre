package run.aam.alcubierre.deeplink.test

import run.aam.alcubierre.deeplink.processor.api.Deeplink

/**
 * Second allowed base type, not related to [TestScreen].
 * Verifies that `alcubierre.allowedTypes` accepts a semicolon-separated list.
 */
open class OtherTestTarget

@Deeplink("scheme://host/other/{id}")
data class OtherTarget(@Deeplink.Path val id: String) : OtherTestTarget()
