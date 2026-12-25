package run.aam.alcubierre.screen

import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentFactory
import run.aam.alcubierre.annotation.AlcubierreInternalApi
import run.aam.alcubierre.screen.extra.ExtrasContainer
import run.aam.alcubierre.screen.extra.LazyExtrasContainer
import run.aam.alcubierre.util.ClassReference
import kotlin.reflect.KClass

/**
 * [Dialog] implementation based on [DialogFragment].
 * @param fragment Reference to the class of the fragment representing the dialog.
 *
 * Android uses fragment names to instantiate fragments (see [FragmentFactory.instantiate]).
 * To prevent failures due to typos in fragment names,
 * the primary constructor is annotated with [AlcubierreInternalApi] and should not be used directly.
 * Use the secondary constructor with a class reference instead.
 *
 * In some multi-module architectures you may not have a class reference,
 * in that case use `FragmentNameDialog` from module `alcubierre-render-fragment-screen-reflect`.
 * It creates a [FragmentDialog] from a String name.
 *
 * @see FragmentCreator for manual Fragment instantiation.
 */
public abstract class FragmentDialog @AlcubierreInternalApi constructor(
    public val fragment: ClassReference<out Fragment>
) : Dialog(), ExtrasContainer by LazyExtrasContainer() {

    /**
     * Priority of the dialog in the queue.
     * Priority handling depends on the implementation of the reducer.
     * The default implementation assumes that the visible dialog has the highest priority.
     */
    override val priority: Int get() = DEFAULT_PRIORITY

    public constructor(
        fragmentClass: KClass<out DialogFragment>
    ) : this(ClassReference.forClass(fragmentClass))
}

private const val DEFAULT_PRIORITY = 5
