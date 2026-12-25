package run.aam.alcubierre.deeplink.processor

import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.TypeName
import run.aam.alcubierre.deeplink.processor.api.Deeplink
import run.aam.alcubierre.deeplink.processor.api.ScreenConverter

/**
 * Information about a class annotated with [Deeplink].
 * There can be several [DeeplinkInformation] for one class with different [patterns] and [placeholders].
 * Patterns specified in [Deeplink.patterns] are grouped by their set of placeholders,
 * and a separate converter is generated for each group.
 *
 * @property targetClass Name of the class annotated with [Deeplink].
 * @property screenConverter Name and package of the [ScreenConverter] generated for [patterns].
 * @property constructorParams Information about constructor parameters of [targetClass].
 */
public class DeeplinkInformation(
    public val classDeclaration: KSClassDeclaration,
    public val targetClass: ClassName,
    public val screenConverter: ClassName,
    public val patterns: List<String>,
    public val placeholders: List<String>,
    public val targetIsObject: Boolean,
    public val constructorParams: List<ConstructorParameter>
)

/**
 * Information about a constructor parameter.
 *
 * @property hasDefault Whether the parameter has a default value.
 * @property name Parameter name.
 * @property placeholder Key used by the converter to get the parameter value:
 * name of a path placeholder, or name of a query parameter if the parameter is annotated with [Deeplink.Query].
 * It can differ from [name] if the name is specified in [Deeplink.Path] or [Deeplink.Query].
 * Absent if the value is not available from the link and the parameter is filled with its default value.
 * @property type Parameter type.
 * @property isEnum Whether the type is an Enum.
 */
public data class ConstructorParameter(
    val hasDefault: Boolean,
    val name: String,
    val placeholder: String?,
    val type: TypeName,
    val isEnum: Boolean
)
