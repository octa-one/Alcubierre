package run.aam.alcubierre.screen

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentFactory
import run.aam.alcubierre.annotation.AlcubierreInternalApi
import run.aam.alcubierre.screen.extra.ExtrasContainer
import run.aam.alcubierre.screen.extra.LazyExtrasContainer
import run.aam.alcubierre.util.ClassReference
import kotlin.reflect.KClass

/**
 * [Screen] implementation based on [Fragment].
 * @param fragment Reference to the class of the fragment representing the screen.
 * @param replace Transaction to commit: replace if true, add if false.
 *
 * Android uses fragment names to instantiate fragments (see [FragmentFactory.instantiate]).
 * To prevent failures due to typos in fragment names,
 * the primary constructor is annotated with [AlcubierreInternalApi] and should not be used directly.
 * Use the secondary constructor with a class reference instead.
 *
 * In some multi-module architectures you may not have a class reference,
 * in that case use `FragmentNameScreen` from module `alcubierre-render-fragment-screen-reflect`.
 * It creates a [FragmentScreen] from a String name.
 *
 * @see FragmentCreator for manual Fragment instantiation.
 */
public abstract class FragmentScreen @AlcubierreInternalApi constructor(
    public val fragment: ClassReference<out Fragment>,
    public val replace: Boolean
) : Screen(), ExtrasContainer by LazyExtrasContainer() {

    public constructor(
        fragmentClass: KClass<out Fragment>,
        replace: Boolean = true
    ) : this(ClassReference.forClass(fragmentClass), replace)
}
