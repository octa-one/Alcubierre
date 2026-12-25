package run.aam.alcubierre.render.modifier

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentTransaction
import run.aam.alcubierre.screen.FragmentScreen

/**
 * Noop implementation. Does not modify transaction.
 */
public object EmptyModifier : FragmentTransactionModifier {

    override fun modify(
        transaction: FragmentTransaction,
        screen: FragmentScreen,
        fragment: Fragment
    ): FragmentTransaction = transaction
}
