package run.aam.alcubierre.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStoreOwner
import androidx.savedstate.SavedStateRegistryOwner
import run.aam.alcubierre.NavDriveOwner
import run.aam.alcubierre.util.ClassReference
import kotlin.reflect.KClass

/**
 * [Dialog] implementation for Compose where the content is provided by a separate [ComposeDialogContent] class.
 * See [HideRequest] for information on how dialog hiding works.
 *
 * In some app architectures the Dialog classes used for navigation may be separate from their content implementation.
 * In such cases, you can pass a class name or a class of the [ComposeDialogContent].
 * Once navigated, the content will be created using the default constructor via reflection.
 * The same idea is used in FragmentFactory.
 *
 * But if the dialog and content are placed in the same module, it's better to use [ComposeDialog] directly.
 *
 * The dialog does not own its lifecycle, see [ComposeDialog].
 * The render provides [LifecycleOwner], [ViewModelStoreOwner], and [SavedStateRegistryOwner] to the content.
 */
@Stable
public abstract class ComposeNameDialog private constructor(
    public val composeContent: ClassReference<out ComposeDialogContent<*>>
) : ComposeDialog() {

    public constructor(contentName: String) : this(ClassReference.forName(contentName))
    public constructor(contentClass: KClass<out ComposeDialogContent<*>>) : this(ClassReference.forClass(contentClass))

    internal var content: ComposeDialogContent<*>? = null

    @Composable
    final override fun Content(hideRequest: HideRequest, onDismissRequest: () -> Unit) {
        val classLoader = LocalContext.current.classLoader
        getContent(classLoader).GenericContent(this, hideRequest, onDismissRequest)
    }
}

/**
 * Separate interface for classes containing composable contents.
 * It is separate from [ComposeDialog] because in some app architectures
 * the Dialog classes used for navigation may be separate from its implementation.
 * If this is not the case, you can implement this interface in the Dialog class.
 */
public abstract class ComposeDialogContent<D : ComposeDialog> {

    /**
     * Content of the [ComposeDialog].
     * @param hideRequest see [HideRequest].
     * @param onDismissRequest callback, that can be
     * passed to any Dialog implementation (eg ModalBottomSheet) that requires it.
     * Internally, this callback calls [NavDriveOwner.requestDismissDialog].
     */
    @Composable
    public abstract fun Content(dialog: D, hideRequest: HideRequest, onDismissRequest: () -> Unit)
}
