package run.aam.alcubierre.render

import android.os.Bundle
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentFactory
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import run.aam.alcubierre.NavDriveOwner
import run.aam.alcubierre.screen.ARG_DIALOG
import run.aam.alcubierre.screen.FragmentCreator
import run.aam.alcubierre.screen.FragmentDialog
import run.aam.alcubierre.screen.withDialogData
import run.aam.alcubierre.state.DialogQueue
import run.aam.alcubierre.util.getParcelableCompat

/**
 * Render for [DialogQueue].
 *
 * @property classLoader [ClassLoader] for [FragmentFactory].
 * @property fragmentManager [FragmentManager] for [FragmentFactory].
 * @property onDismissRequest see [NavDriveOwner.requestDismissDialog]
 */
internal class AlcubierreDialogNavRender(
    private val classLoader: ClassLoader,
    private val fragmentManager: FragmentManager,
    private val onDismissRequest: () -> Unit
) : FragmentNavRender<DialogQueue<FragmentDialog>> {

    private var currentDialogId: String? = null

    // A lifecycle observer that reacts
    // if a dialog has been dismissed by a user interaction that bypasses NavDrive.
    private val dialogObserver = object : DefaultLifecycleObserver {

        override fun onStop(owner: LifecycleOwner) {
            val dialogFragment = owner as DialogFragment
            if (!dialogFragment.requireDialog().isShowing) {
                dialogFragment.setIsNotShowing()
                dialogFragment.lifecycle.removeObserver(this)
                currentDialogId = null
                onDismissRequest()
            }
        }
    }

    override fun render(state: DialogQueue<FragmentDialog>) {
        val newDialog = state.firstOrNull()
        val newDialogId = newDialog?.dialogId
        if (currentDialogId == newDialogId) return

        // Need to dismiss the old Dialog.
        if (currentDialogId != null) {
            fragmentManager.findFragmentByTag(currentDialogId)
                ?.let { it as DialogFragment }
                ?.let { fragment ->
                    fragment.setIsNotShowing()
                    fragment.lifecycle.removeObserver(dialogObserver)
                    fragment.dismiss()
                }
        }
        // Show a new dialog and subscribe to its lifecycle.
        if (newDialog != null) {
            val fragment = createFragment(newDialog).withDialogData(newDialog)
            newDialog.isShowing = true
            fragment.lifecycle.addObserver(dialogObserver)
            fragment.show(fragmentManager, newDialogId)
        }
        currentDialogId = newDialogId
    }

    override fun saveState(outState: Bundle) {
        outState.putString(BUNDLE_KEY_DIALOG_STATE, currentDialogId)
    }

    override fun restoreState(savedState: Bundle?) {
        savedState ?: return
        val restoredDialogId = savedState.getString(BUNDLE_KEY_DIALOG_STATE)
        currentDialogId = restoredDialogId
        if (restoredDialogId != null) {
            val fragment = requireNotNull(fragmentManager.findFragmentByTag(restoredDialogId))
            fragment.lifecycle.addObserver(dialogObserver)
        }
    }

    private fun createFragment(dialog: FragmentDialog): DialogFragment {
        val fragment = if (dialog is FragmentCreator) {
            dialog.create()
        } else {
            fragmentManager.fragmentFactory.instantiate(classLoader, dialog.fragment.getName())
        }
        return fragment as DialogFragment
    }

    private fun DialogFragment.setIsNotShowing() {
        val dialog = requireArguments().getParcelableCompat<FragmentDialog>(ARG_DIALOG)
        requireNotNull(dialog).isShowing = false
    }
}

private const val BUNDLE_KEY_DIALOG_STATE = "alc_dialog_render_state"
