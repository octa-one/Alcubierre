package run.aam.alcubierre.util

import run.aam.alcubierre.annotation.AlcubierreInternalApi
import kotlin.reflect.KClass

/**
 * A lazy class reference that can be created from either a fully qualified class name or a [Class] instance.
 * Resolves the class or name on first access and caches it, so reflection is used only when needed.
 *
 * Used internally for screen content and condition classes that may be loaded via reflection.
 */
@AlcubierreInternalApi
public class ClassReference<T : Any> private constructor(
    private var name: String?,
    private var cl: Class<T>?
) {

    /**
     * Returns the [Class] instance, loading it via the provided [classLoader] if needed.
     */
    @Suppress("UNCHECKED_CAST")
    public fun getClass(classLoader: ClassLoader? = null): Class<T> =
        cl ?: (Class.forName(requireNotNull(name), false, requireNotNull(classLoader)) as Class<T>).also { cl = it }

    /**
     * Returns the fully qualified class name, deriving it from the [Class] instance if needed.
     */
    public fun getName(): String =
        name ?: requireNotNull(cl).name.also { name = it }

    public companion object {

        /**
         * Creates a [ClassReference] from a fully qualified class [name].
         * The class will be loaded lazily on first [getClass] call.
         */
        public fun <T : Any> forName(name: String): ClassReference<T> = ClassReference(name, null)

        /**
         * Creates a [ClassReference] from a [Class] instance.
         */
        public fun <T : Any> forClass(cl: Class<T>): ClassReference<T> = ClassReference(null, cl)

        /**
         * Creates a [ClassReference] from a [KClass] instance.
         */
        public fun <T : Any> forClass(cl: KClass<T>): ClassReference<T> = ClassReference(null, cl.java)
    }
}
