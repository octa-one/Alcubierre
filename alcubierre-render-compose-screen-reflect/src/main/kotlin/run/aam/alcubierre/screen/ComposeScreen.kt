package run.aam.alcubierre.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStoreOwner
import androidx.savedstate.SavedStateRegistryOwner
import run.aam.alcubierre.util.ClassReference
import kotlin.reflect.KClass

/**
 * [Screen] implementation for Compose where the content is provided by a separate [ComposeScreenContent] class.
 *
 * In some app architectures the [Screen] classes used for navigation may be separate from their content implementation.
 * In such cases, you can pass a class name or a class of the [ComposeScreenContent].
 * Once navigated, the content will be created using the default constructor via reflection.
 * The same idea is used in FragmentFactory.
 *
 * But if the screen and content are placed in the same module, it's better to use [ComposeScreen] directly.
 *
 * The screen does not own its lifecycle, see [ComposeScreen].
 * The render provides [LifecycleOwner], [ViewModelStoreOwner], and [SavedStateRegistryOwner] to the content.
 */
@Stable
public abstract class ComposeNameScreen private constructor(
    public val composeContent: ClassReference<out ComposeScreenContent<*>>
) : ComposeScreen() {

    public constructor(contentName: String) : this(ClassReference.forName(contentName))
    public constructor(contentClass: KClass<out ComposeScreenContent<*>>) : this(ClassReference.forClass(contentClass))

    internal var content: ComposeScreenContent<*>? = null

    @Composable
    final override fun Content() {
        val classLoader = LocalContext.current.classLoader
        getContent(classLoader).GenericContent(this)
    }
}

/**
 * Separate interface for classes containing composable contents.
 * It is separate from [ComposeScreen] because in some app architectures
 * the [Screen] classes used for navigation may be separate from its implementation.
 * If this is not the case, you can implement this interface in the [Screen] class.
 */
public abstract class ComposeScreenContent<S : ComposeScreen> {

    /**
     * Content of the [ComposeScreen].
     */
    @Composable
    public abstract fun Content(screen: S)
}
