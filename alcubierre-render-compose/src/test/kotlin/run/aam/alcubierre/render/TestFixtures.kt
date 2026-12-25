package run.aam.alcubierre.render

import android.os.Parcel
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import run.aam.alcubierre.ComposeNavDriveOwner
import run.aam.alcubierre.owner.AlcubierreNavDriveOwner
import run.aam.alcubierre.reduce.BatchRootNavReducer
import run.aam.alcubierre.reduce.DialogRootNavReducer
import run.aam.alcubierre.reduce.NavReducer
import run.aam.alcubierre.reduce.ScreenRootNavReducer
import run.aam.alcubierre.reduce.builder.reducerLinkedListOf
import run.aam.alcubierre.screen.ComposeDialog
import run.aam.alcubierre.screen.ComposeScreen
import run.aam.alcubierre.screen.HideRequest
import run.aam.alcubierre.state.AnyRootNavState
import run.aam.alcubierre.state.ComposeRootNavState

/**
 * Owners provided by the render to the content of a screen or a dialog.
 * Captured during composition because destinations do not own their lifecycle.
 */
class CapturedOwners {

    private var lifecycleOwner: LifecycleOwner? = null

    var viewModelStoreOwner: ViewModelStoreOwner? = null
        private set

    /** INITIALIZED if the content has never been composed. */
    val lifecycleState: Lifecycle.State
        get() = lifecycleOwner?.lifecycle?.currentState ?: Lifecycle.State.INITIALIZED

    @Composable
    fun Capture() {
        lifecycleOwner = LocalLifecycleOwner.current
        viewModelStoreOwner = LocalViewModelStoreOwner.current
    }
}

class TestScreen(val label: String) : ComposeScreen() {

    val owners = CapturedOwners()

    val lifecycleState: Lifecycle.State
        get() = owners.lifecycleState

    override fun writeToParcel(dest: Parcel, flags: Int) = Unit
    override fun describeContents(): Int = 0

    @Composable
    override fun Content() {
        owners.Capture()
        BasicText(text = label)
    }
}

class TestScreenWithInnerNav(
    val label: String,
    private val innerNavDriveOwner: ComposeNavDriveOwner
) : ComposeScreen() {

    private val owners = CapturedOwners()

    val lifecycleState: Lifecycle.State
        get() = owners.lifecycleState

    override fun writeToParcel(dest: Parcel, flags: Int) = Unit
    override fun describeContents(): Int = 0

    @Composable
    override fun Content() {
        owners.Capture()
        BasicText(text = label)
        AlcubierreRender(innerNavDriveOwner)
    }
}

class TestDialog(
    val label: String,
    private val hideAction: suspend () -> Unit = { }
) : ComposeDialog() {

    private val owners = CapturedOwners()

    val lifecycleState: Lifecycle.State
        get() = owners.lifecycleState

    override fun writeToParcel(dest: Parcel, flags: Int) = Unit
    override fun describeContents(): Int = 0

    @Composable
    override fun Content(hideRequest: HideRequest, onDismissRequest: () -> Unit) {
        owners.Capture()
        hideRequest.HideEffect(hideAction)
        BasicText(text = label)
    }
}

fun createTestNavDriveOwner(
    initialState: ComposeRootNavState,
    reducer: NavReducer<AnyRootNavState> = reducerLinkedListOf(
        BatchRootNavReducer(),
        DialogRootNavReducer(),
        ScreenRootNavReducer()
    )
): ComposeNavDriveOwner =
    AlcubierreNavDriveOwner<ComposeScreen, ComposeDialog>().also {
        it.initialize(reducer, initialState)
    }
