package run.aam.alcubierre.deeplink.processor

import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSValueParameter
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.ksp.toClassName
import com.squareup.kotlinpoet.ksp.toTypeName
import run.aam.alcubierre.deeplink.processor.api.Deeplink
import run.aam.alcubierre.deeplink.type.converter.RESERVED_NAMES
import java.util.Locale

public class DeeplinkInformationExtractor {

    public fun extract(
        patterns: List<String>,
        classDeclaration: KSClassDeclaration,
        constructorParameters: List<KSValueParameter>
    ): List<DeeplinkInformation> {

        val className = classDeclaration.toClassName()

        for (pattern in patterns) {
            val error = patternError(pattern)
            require(error == null) { "${className.simpleName}: $error" }
        }

        /**
         * Group templates by their placeholders, a converter is generated for each group.
         * Grouping is necessary because multiple templates can be used for one screen.
         */
        val groupPatterns = patterns.groupBy { pattern -> pattern.placeholders() }

        // Placeholders that are present in at least one pattern.
        val allPlaceholders = groupPatterns.keys.flatten().toSet()

        val boundParameters = constructorParameters.map { param ->
            val paramName = requireNotNull(param.name).asString()
            require(paramName !in RESERVED_NAMES) {
                "${className.simpleName}.$paramName: this name is reserved by the generated converter, " +
                        "rename the parameter."
            }
            val binding = param.binding(paramName, className, patterns, allPlaceholders)

            val resolvedType = param.type.resolve()
            val parameter = ConstructorParameter(
                hasDefault = param.hasDefault,
                name = paramName,
                placeholder = null, // will be filled later
                type = resolvedType.toTypeName(),
                isEnum = (resolvedType.declaration as KSClassDeclaration).classKind == ClassKind.ENUM_CLASS
            )
            binding to parameter
        }

        return groupPatterns.entries.mapIndexed { i, (placeholders, patterns) ->
            var converterName = "${className.simpleName}Converter"
            if (i > 0) converterName += i

            val params = boundParameters.map { (binding, parameter) ->
                parameter.copy(placeholder = binding?.keyIn(placeholders))
            }
            requireDistinctKeys(params, className)
            requirePlaceholdersRead(placeholders, params, className, patterns)

            DeeplinkInformation(
                classDeclaration = classDeclaration,
                targetClass = className,
                screenConverter = ClassName(className.packageName, converterName),
                patterns = patterns,
                placeholders = placeholders,
                constructorParams = params,
                targetIsObject = classDeclaration.classKind == ClassKind.OBJECT
            )
        }
    }
}

/**
 * Deeplink values are read from a single map by key, so two parameters with the same key
 * would always receive the same value, which is almost certainly a mistake.
 */
private fun requireDistinctKeys(params: List<ConstructorParameter>, className: ClassName) {
    val duplicated = params
        .filter { it.placeholder != null }
        .groupBy { requireNotNull(it.placeholder) }
        .filterValues { it.size > 1 }

    require(duplicated.isEmpty()) {
        val details = duplicated.entries.joinToString { (key, params) ->
            "\"$key\" is read by ${params.joinToString { it.name }}"
        }
        "${className.simpleName}: $details. " +
                "Every deeplink parameter must be read by a single constructor parameter."
    }
}

/**
 * A named placeholder that no parameter reads is almost always a typo or a forgotten annotation.
 * If the screen does not need the value of a segment, the segment is written as [IGNORED_PLACEHOLDER].
 */
private fun requirePlaceholdersRead(
    placeholders: List<String>,
    params: List<ConstructorParameter>,
    className: ClassName,
    patterns: List<String>
) {
    val read = params.mapNotNullTo(mutableSetOf()) { it.placeholder }
    val unread = placeholders.filterNot(read::contains)

    require(unread.isEmpty()) {
        "${className.simpleName}: no constructor parameter reads " +
                "${unread.joinToString { "\"$it\"" }} of $patterns.\n" +
                "Mark a parameter with the Deeplink.Path annotation " +
                "or replace the placeholder with {$IGNORED_PLACEHOLDER} if the segment value is not needed."
    }
}

/**
 * Source of a constructor parameter value: a path segment or a query parameter of the link.
 * Absent for parameters that are not filled from the link.
 */
private sealed interface ParameterBinding {

    /**
     * Key used by the converter to get the value from the parameters passed to it,
     * or null if the value is not available for this group of patterns and the parameter is filled with its default value.
     */
    fun keyIn(placeholders: List<String>): String?

    data class Path(val name: String) : ParameterBinding {

        override fun keyIn(placeholders: List<String>): String? = name.takeIf(placeholders::contains)
    }

    /**
     * Query parameters are not a part of the pattern, so they are available in every group of patterns of the screen.
     */
    data class Query(val name: String) : ParameterBinding {

        override fun keyIn(placeholders: List<String>): String = name
    }
}

/**
 * A parameter without an annotation is not filled from the link, so it has no binding.
 */
private fun KSValueParameter.binding(
    paramName: String,
    className: ClassName,
    patterns: List<String>,
    allPlaceholders: Set<String>
): ParameterBinding? {
    val path = findAnnotations(Deeplink.Path::class).firstOrNull()
    val query = findAnnotations(Deeplink.Query::class).firstOrNull()

    require(path == null || query == null) {
        "${className.simpleName}.$paramName: Path and Query annotations are mutually exclusive."
    }

    if (query != null) {
        // Lowercased because the lookup of query parameters is case-insensitive, see PartialConverter.
        val queryName = (query.argument(Deeplink.Query::name.name) as String).ifBlank { paramName }.lowercase(Locale.US)
        require(allPlaceholders.none { it.equals(queryName, ignoreCase = true) }) {
            "${className.simpleName}.$paramName: \"$queryName\" is declared as a query parameter, " +
                    "but the same name is already used as a path placeholder in $patterns."
        }
        return ParameterBinding.Query(queryName)
    }

    if (path != null) {
        val pathName = (path.argument(Deeplink.Path::name.name) as String).ifBlank { paramName }
        require(allPlaceholders.contains(pathName)) {
            "${className.simpleName}.$paramName: placeholder \"$pathName\" is not found in $patterns."
        }
        return ParameterBinding.Path(pathName)
    }

    return null
}
