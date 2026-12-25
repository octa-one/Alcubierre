package run.aam.alcubierre.deeplink.processor

import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSAnnotation
import kotlin.reflect.KClass

/**
 * Annotations of type [annotationClass] on the symbol, found by the fully qualified name of the annotation type.
 *
 * getAnnotationsByType from KSP is not suitable: it compares the short name at the use site with the class name
 * and skips annotations imported with an alias (`import ...Deeplink as ScreenDeeplink`).
 */
internal fun KSAnnotated.findAnnotations(annotationClass: KClass<out Annotation>): Sequence<KSAnnotation> {
    val qualifiedName = requireNotNull(annotationClass.qualifiedName)
    return annotations.filter { annotation ->
        annotation.annotationType.resolve().declaration.qualifiedName?.asString() == qualifiedName
    }
}

/**
 * Value of the [name] argument. If the argument is not specified, the default value is used.
 */
internal fun KSAnnotation.argument(name: String): Any? =
    (arguments.firstOrNull { it.name?.asString() == name } ?: defaultArguments.firstOrNull { it.name?.asString() == name })
        ?.value

/**
 * Value of the [name] array argument, e.g. vararg. KSP represents arrays as lists.
 */
internal fun KSAnnotation.stringListArgument(name: String): List<String> =
    when (val value = argument(name)) {
        null -> emptyList()
        is List<*> -> value.map { it as String }
        is Array<*> -> value.map { it as String }
        else -> listOf(value as String)
    }
