package run.aam.alcubierre.sample.fragment

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import run.aam.alcubierre.FragmentNavDrive
import run.aam.alcubierre.action.back
import run.aam.alcubierre.action.backToRoot
import run.aam.alcubierre.action.clearStack
import run.aam.alcubierre.action.forward
import run.aam.alcubierre.action.newStack
import run.aam.alcubierre.action.replace
import run.aam.alcubierre.action.replaceRoot
import run.aam.alcubierre.action.showDialog
import run.aam.alcubierre.sample.Counter
import run.aam.alcubierre.sample.R
import run.aam.alcubierre.sample.SampleApplication
import run.aam.alcubierre.sample.databinding.Fmt0Binding
import run.aam.alcubierre.sample.screen.SampleDialog
import run.aam.alcubierre.sample.screen.SampleScreen
import run.aam.alcubierre.screen.screenData
import run.aam.alcubierre.state.FragmentRootNavState
import kotlin.random.Random

class SampleFragment : Fragment(R.layout.fmt_0) {

    private val navDrive: FragmentNavDrive
        get() = SampleApplication.from(requireContext()).navDrive
    private val screen: SampleScreen by screenData()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = Fmt0Binding.bind(view)

        binding.text.text = screen.someId.toString()
        binding.textState.text = navDrive.state.toStackString()

        binding.btnBack.setOnClickListener {
            navDrive.back()
        }

        binding.btnBackToRoot.setOnClickListener {
            navDrive.backToRoot()
        }

        binding.btnForward.setOnClickListener {
            navDrive.forward(SampleScreen(Counter.increment()))
        }

        binding.btnReplace.setOnClickListener {
            navDrive.replace(SampleScreen(Counter.increment()))
        }

        binding.btnNewRoot.setOnClickListener {
            navDrive.replaceRoot(SampleScreen(Counter.increment()))
        }

        binding.btnNewStack.setOnClickListener {
            val navDrive = navDrive
            if (navDrive.state.stacks.containsKey(R.id.stack_2)) {
                Toast.makeText(requireContext(), "Stack already exists", Toast.LENGTH_SHORT).show()
            } else {
                navDrive.newStack(R.id.stack_2, SampleScreen(Counter.increment()))
            }
        }

        binding.btnClearStack.setOnClickListener {
            navDrive.clearStack(R.id.stack_2)
        }

        binding.btnShowDialog.setOnClickListener {
            navDrive.showDialog(SampleDialog(Counter.increment(), Random.nextInt(0, 10)))
        }

        binding.btnShowMultipleDialog.setOnClickListener {
            repeat(3) {
                navDrive.showDialog(SampleDialog(Counter.increment(), Random.nextInt(0, 10)))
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
                append(
                    when (id) {
                        R.id.stack_0 -> "0"
                        R.id.stack_1 -> "1"
                        else -> "2"
                    }
                )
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
