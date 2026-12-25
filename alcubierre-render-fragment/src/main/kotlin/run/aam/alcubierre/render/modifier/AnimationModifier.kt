package run.aam.alcubierre.render.modifier

import androidx.annotation.AnimRes
import androidx.annotation.AnimatorRes
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentTransaction
import run.aam.alcubierre.fragment.R
import run.aam.alcubierre.screen.FragmentScreen

/**
 * Adds custom animations to a transaction.
 * Default constructor uses animations similar to the default animations from Jetpack Navigation.
 */
public class AnimationModifier(
    @param:AnimatorRes @param:AnimRes private val enter: Int,
    @param:AnimatorRes @param:AnimRes private val exit: Int,
    @param:AnimatorRes @param:AnimRes private val popEnter: Int,
    @param:AnimatorRes @param:AnimRes private val popExit: Int
) : FragmentTransactionModifier {

    public constructor(): this(
        R.animator.alcubierre_default_enter_anim, R.animator.alcubierre_default_exit_anim,
        R.animator.alcubierre_default_pop_enter_anim, R.animator.alcubierre_default_pop_exit_anim
    )

    override fun modify(
        transaction: FragmentTransaction,
        screen: FragmentScreen,
        fragment: Fragment
    ): FragmentTransaction =
        transaction.setCustomAnimations(enter, exit, popEnter, popExit)
}
