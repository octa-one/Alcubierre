package run.aam.alcubierre.sample.screen

import kotlinx.parcelize.Parcelize
import run.aam.alcubierre.sample.fragment.SampleDialogFragment
import run.aam.alcubierre.screen.FragmentDialog

@Parcelize
data class SampleDialog(
    val someId: Int,
    override val priority: Int
) : FragmentDialog(SampleDialogFragment::class)
