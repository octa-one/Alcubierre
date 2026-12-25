package run.aam.alcubierre.deeplink.type.converter

import com.squareup.kotlinpoet.ANY
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.MAP
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.buildCodeBlock
import run.aam.alcubierre.deeplink.processor.DeeplinkInformation
import run.aam.alcubierre.deeplink.type.SCREEN_CONVERTER

/**
 * Generating a converter from a set of placeholders to a screen instance.
 * ```
 * class FeatureScreenConverter : ScreenConverter {
 *      override fun convert(_from: Map<String, String>): Screen = FeatureScreen(
 *          id = _from["ID"],
 *      )
 * }
 * ```
 */
public fun generateConverter(info: DeeplinkInformation): TypeSpec {
    val converterFunction = FunSpec.builder("convert")
        .addModifiers(KModifier.OVERRIDE)
        .addParameter(PARAM_FROM, MAP.parameterizedBy(STRING, STRING))
        .addCode(generateConverterBody(info))
        // The pattern is passed as an argument rather than in the format string: it can contain %, e.g. in url encoded links.
        .addKdoc("Converter for templates:\n%L", info.patterns.joinToString(separator = "\n"))
        .returns(ANY)
        .build()

    return TypeSpec
        .classBuilder(info.screenConverter)
        .addSuperinterface(SCREEN_CONVERTER)
        .addFunction(converterFunction)
        .build()
}

private fun generateConverterBody(info: DeeplinkInformation): CodeBlock {

    // If an `object` is annotated, return that object.
    if (info.targetIsObject) return CodeBlock.of("return %T", info.targetClass)

    // To create an object, all constructor parameters without default values must be filled,
    // so they must be annotated with Deeplink.Path or Deeplink.Query.
    for (param in info.constructorParams) {
        if (!param.hasDefault) {
            requireNotNull(param.placeholder) {
                "${info.targetClass.simpleName}.${param.name} is not filled from patterns ${info.patterns}.\n" +
                        "Mark it with the Deeplink.Path or Deeplink.Query annotation, " +
                        "or give it a default value."
            }
        }
    }

    val paramWithPlaceholders = info.constructorParams.filter { it.placeholder != null }

    // Reflection is used to call the constructor with default values.
    // See DefaultConstructorMarker.
    return if (paramWithPlaceholders.any { it.hasDefault }) {
        generateReflectionConverter(info)
    } else {
        buildCodeBlock {
            add("return %T(\n", info.targetClass)
            indent()

            for (param in paramWithPlaceholders) {
                add("%N = %N[%S]", param.name, PARAM_FROM, requireNotNull(param.placeholder))
                add(typeConversion(param))
                addStatement(",")
            }

            unindent()
            add(")")
        }
    }
}

internal const val PARAM_FROM = "_from"
internal const val LOCAL_MASK = "_mask"
internal const val LOCAL_CONSTRUCTOR = "_constructor"

/**
 * Names used by declarations inside the generated converter.
 * A constructor parameter with such a name would shadow them, so it is forbidden, see DeeplinkInformationExtractor.
 */
internal val RESERVED_NAMES: Set<String> = setOf(PARAM_FROM, LOCAL_MASK, LOCAL_CONSTRUCTOR)
