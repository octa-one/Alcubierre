package run.aam.alcubierre.sample.fragment

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import run.aam.alcubierre.FragmentNavDrive
import run.aam.alcubierre.action.back
import run.aam.alcubierre.action.forward
import run.aam.alcubierre.action.replaceRoot
import run.aam.alcubierre.sample.Counter
import run.aam.alcubierre.sample.R
import run.aam.alcubierre.sample.SampleApplication
import run.aam.alcubierre.sample.databinding.Fmt0Binding
import run.aam.alcubierre.sample.screen.SampleScreen
import run.aam.alcubierre.screen.deeplinkUri
import run.aam.alcubierre.screen.screenData
import run.aam.alcubierre.state.FragmentRootNavState

class SampleFragment : Fragment(R.layout.fmt_0) {

    private val navDrive: FragmentNavDrive
        get() = SampleApplication.from(requireContext()).navDrive
    private val screen: SampleScreen by screenData()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = Fmt0Binding.bind(view)

        with(binding) {
            text.text = "${screen.someId}, uri: ${screen.deeplinkUri}"
            binding.textState.text = navDrive.state.toStackString()

            btnBack.setOnClickListener {
                navDrive.back()
            }

            btnShowDialog.setOnClickListener {
                navDrive.forward("myapp://dialog")
            }

            btnForward.setOnClickListener {
                navDrive.forward("myapp://sample?id=${Counter.increment()}")
            }

            btnForwardConditional.setOnClickListener {
                navDrive.forward("myapp://sample/condition?id=${Counter.increment()}")
            }

            btnNewRoot.setOnClickListener {
                navDrive.replaceRoot(SampleScreen(Counter.increment()))
            }
        }

        parentFragmentManager.setFragmentResultListener("state", this) { _, _ ->
            view.post { binding.textState.text = navDrive.state.toStackString() }
        }
    }

    private fun FragmentRootNavState.toStackString() =
        buildString {
            appendLine("Stacks (* - current screen):")
            stacks.forEach { (id, stack) ->
                append(id)
                append(" : ")
                stack.joinTo(this) { it.screenId.takeLast(4) }
                if (id == currentStackId) append("*")
                appendLine()
            }
            appendLine("Dialogs queue (* - visible dialog):")
            dialogs.joinTo(this) {
                val shortId = it.dialogId.takeLast(4)
                if (it.isShowing) "$shortId(p=${it.priority})*" else "$shortId(p=${it.priority})"
            }
        }
}
