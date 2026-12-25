package run.aam.alcubierre.sample.screen

import kotlinx.parcelize.Parcelize
import run.aam.alcubierre.deeplink.processor.api.Deeplink
import run.aam.alcubierre.sample.fragment.SampleDialogFragment
import run.aam.alcubierre.screen.FragmentDialog

@Parcelize
@Deeplink("myapp://dialog")
class SampleDialog : FragmentDialog(SampleDialogFragment::class)
