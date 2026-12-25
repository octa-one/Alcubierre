package run.aam.alcubierre.sample.screen

import kotlinx.parcelize.Parcelize
import run.aam.alcubierre.deeplink.processor.api.Deeplink
import run.aam.alcubierre.sample.fragment.SampleFragment
import run.aam.alcubierre.screen.FragmentScreen

@Parcelize
@Deeplink("myapp://sample")
data class SampleScreen(
    @Deeplink.Query("id") val someId: Int
) : FragmentScreen(SampleFragment::class)
