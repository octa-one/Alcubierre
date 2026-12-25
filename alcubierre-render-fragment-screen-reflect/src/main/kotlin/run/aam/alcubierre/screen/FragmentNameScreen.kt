package run.aam.alcubierre.screen

import androidx.fragment.app.Fragment
import run.aam.alcubierre.util.ClassReference

/**
 * "Unsafe" version of [FragmentScreen], allowing the fully qualified name to be used to reference the Fragment class.
 *
 * @param fragmentName Fully qualified name of the [Fragment] class.
 * @param replace Transaction to commit: replace if true, add if false.
 *
 * @see FragmentCreator for manual Fragment instantiation.
 */
public abstract class FragmentNameScreen(
    fragmentName: String,
    replace: Boolean = true
) : FragmentScreen(ClassReference.forName(fragmentName), replace)
