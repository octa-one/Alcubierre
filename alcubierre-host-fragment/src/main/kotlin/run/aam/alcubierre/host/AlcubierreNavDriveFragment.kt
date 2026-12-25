package run.aam.alcubierre.host

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.addCallback
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentContainerView
import androidx.fragment.app.commit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import run.aam.alcubierre.FragmentNavDriveOwner
import run.aam.alcubierre.NavDriveOwner
import run.aam.alcubierre.action.NavAction
import run.aam.alcubierre.action.back
import run.aam.alcubierre.host.util.getAndCast
import run.aam.alcubierre.owner.AlcubierreNavDriveOwner
import run.aam.alcubierre.reduce.NavReducer
import run.aam.alcubierre.render.AlcubierreRootNavRender
import run.aam.alcubierre.render.modifier.EmptyModifier
import run.aam.alcubierre.render.modifier.FragmentTransactionModifier
import run.aam.alcubierre.render.renderFrom
import run.aam.alcubierre.screen.FragmentDialog
import run.aam.alcubierre.screen.FragmentScreen
import run.aam.alcubierre.state.AnyRootNavState
import run.aam.alcubierre.state.FragmentRootNavState
import kotlin.reflect.KClass

/**
 * [NavDriveOwner] implementation based on [Fragment].
 * Saves and restores the navigation state, so you don't need to do it manually.
 * Intended for use in [FragmentContainerView]:
 * ```
 * <androidx.fragment.app.FragmentContainerView
 *     android:layout_width="match_parent"
 *     android:layout_height="match_parent"
 *     android:id="@+id/nav_host_fragment"
 *     android:name="run.aam.alcubierre.host.AlcubierreNavDriveFragment" />
 * ```
 *
 * Can be configured with a [FragmentTransactionModifier] passed to extras at [initialization][initialize].
 */
public class AlcubierreNavDriveFragment : Fragment(), FragmentNavDriveOwner {

    private val delegate = AlcubierreNavDriveOwner<FragmentScreen, FragmentDialog>()

    private var containerId: Int = View.NO_ID
    private var restoredState: Bundle? = null
    private var backPredicate: BackPredicate = BackPredicate.DEFAULT

    private var render: AlcubierreRootNavRender? = null

    override val stateFlow: StateFlow<FragmentRootNavState> get() = delegate.stateFlow

    override val state: FragmentRootNavState get() = delegate.state

    /**
     * NavDriveOwner initialization. Should be called before any [dispatch] methods.
     * Should not be called before onCreate.
     *
     * @see NavDriveOwner.initialize
     */
    override fun initialize(
        reducer: NavReducer<AnyRootNavState>,
        initialState: FragmentRootNavState,
        extras: Map<KClass<*>, Any>
    ) {
        check(lifecycle.currentState.isAtLeast(Lifecycle.State.CREATED))

        val render = AlcubierreRootNavRender(
            containerId = containerId,
            classLoader = requireContext().classLoader,
            fragmentManager = childFragmentManager,
            navDriveOwner = this,
            transactionModifier = extras.getAndCast() ?: EmptyModifier
        )
        this.render = render
        this.backPredicate = extras.getAndCast() ?: BackPredicate.DEFAULT

        delegate.initialize(
            reducer = reducer,
            initialState = initialState,
        )
        restoredState?.let { state ->
            delegate.restoreState(state)
            render.restoreState(state)
        }
        restoredState = null

        render.renderFrom(delegate.stateFlow, lifecycle)
    }

    override fun dispatch(action: NavAction<FragmentScreen, FragmentDialog>) {
        delegate.dispatch(action)
    }

    override fun requestDismissDialog() {
        delegate.requestDismissDialog()
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        // The callback is enabled only while [backPredicate] allows going back,
        // otherwise the system back is not intercepted and is handled in the standard way.
        // Reducers define what Back does, so the predicate is configured via extras.
        val backCallback = requireActivity().onBackPressedDispatcher.addCallback(this, enabled = false) { back() }
        lifecycleScope.launch {
            delegate.stateFlow.collect { state ->
                backCallback.isEnabled = backPredicate.canGoBack(state)
            }
        }
        parentFragmentManager.commit(allowStateLoss = true) {
            setPrimaryNavigationFragment(this@AlcubierreNavDriveFragment)
        }
    }

    override fun saveState(outState: Bundle) {
        throw UnsupportedOperationException("AlcubierreNavDriveFragment manages its own state.")
    }

    override fun restoreState(savedState: Bundle?) {
        throw UnsupportedOperationException("AlcubierreNavDriveFragment manages its own state.")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        containerId = savedInstanceState?.getInt(KEY_CONTAINER_ID) ?: View.generateViewId()
        restoredState = savedInstanceState
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        super.onCreateView(inflater, container, savedInstanceState)
        return FragmentContainerView(requireContext()).apply { id = containerId }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_CONTAINER_ID, containerId)
        render?.let { render ->
            delegate.saveState(outState)
            render.saveState(outState)
        }
    }

    private companion object {

        private const val KEY_CONTAINER_ID = "alcubierre_container"
    }
}
