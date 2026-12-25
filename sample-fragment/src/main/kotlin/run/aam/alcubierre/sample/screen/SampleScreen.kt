package run.aam.alcubierre.sample.screen

import kotlinx.parcelize.Parcelize
import run.aam.alcubierre.sample.fragment.SampleFragment
import run.aam.alcubierre.screen.FragmentScreen

@Parcelize
data class SampleScreen(
    val someId: Int
) : FragmentScreen(SampleFragment::class)
