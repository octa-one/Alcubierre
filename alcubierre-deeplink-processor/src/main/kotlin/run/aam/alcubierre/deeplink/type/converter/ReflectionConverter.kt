package run.aam.alcubierre.deeplink.type.converter

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterizedTypeName
import com.squareup.kotlinpoet.buildCodeBlock
import run.aam.alcubierre.deeplink.processor.ConstructorParameter
import run.aam.alcubierre.deeplink.processor.DeeplinkInformation

/**
 * A bitmask is used for default parameters filled from the deeplink.
 * If the parameter was obtained from the received placeholders, and the parameter != null,
 * then the bit at the position equal to the parameter index in the constructor is set to 0.
 *
 * If all necessary parameters != null, we can call the constructor directly,
 * otherwise we call the constructor with reflection.
 *
 * Generated for class Screen(val a: String = "S", val b: Int = 1)
 * ```
 * var _mask = -1
 *
 * val a = _from["a"]
 * if (a != null) _mask = _mask and 0xfffffffe.toInt()
 *
 * val b = _from["b"]?.toInt()
 * if (b != null) _mask = _mask and 0xfffffffd.toInt()
 * ```
 *  see [generateReflector]
 */
public fun generateReflectionConverter(info: DeeplinkInformation): CodeBlock = buildCodeBlock {
    // Default values are passed to the synthetic constructor with a single int mask,
    // so there are not enough positions in the mask for more parameters.
    require(info.constructorParams.size <= MAX_MASKED_PARAMS) {
        "${info.targetClass.simpleName}: constructors with more than $MAX_MASKED_PARAMS parameters " +
                "are not supported, because default values are passed as a single bit mask."
    }

    var maskAllSet = -1 // mask value if all parameters != null

    addStatement("var %N = -1\n", LOCAL_MASK) // 0xffffffff

    info.constructorParams.forEachIndexed { index, param ->
        val placeholder = param.placeholder ?: return@forEachIndexed

        add("val %N = %N[%S]", param.name, PARAM_FROM, placeholder)
        add(typeConversion(param))
        add("\n")

        if (param.hasDefault) {
            val propertySet = (1 shl index).inv()
            maskAllSet = maskAllSet and propertySet
            add(
                "if (%N != null) %N = %N and 0x%L.toInt()\n\n",
                param.name,
                LOCAL_MASK,
                LOCAL_MASK,
                Integer.toHexString(propertySet)
            )
        } else {
            add("\n")
        }
    }

    add(generateReflector(maskAllSet, info.targetClass, info.constructorParams))
}

/**
 * Generated for class Screen(val a: String = "S", val b: Int = 1)
 *
 * ```
 *  return if (_mask == 0xfffffffc.toInt()) {
 *      Screen(a = a, b = b)
 *  } else {
 *      val _constructor = Screen::class.java.getDeclaredConstructor(
 *          String::class.java, // a
 *          Int::class.java, // b
 *          Int::class.java, // mask
 *          _DEFAULT_CONSTRUCTOR_MARKER
 *      )
 *      _constructor.newInstance(a, b, _mask, null)
 *  }
 * ```
 */
private fun generateReflector(
    maskAllSet: Int,
    targetClass: ClassName,
    constructorParameters: List<ConstructorParameter>
) = buildCodeBlock {

    beginControlFlow("return if (%N == 0x%L.toInt())", LOCAL_MASK, Integer.toHexString(maskAllSet))
    add(generateBasicConstructor(targetClass, constructorParameters))
    nextControlFlow("else")

    add("val %N = %T::class.java.getDeclaredConstructor(\n", LOCAL_CONSTRUCTOR, targetClass)
    indent()

    for (param in constructorParameters) {
        val statement = when {
            param.type.isPrimitive && param.type.isNullable -> "%T::class.javaObjectType"
            else -> "%T::class.java"
        }
        val raw = when (param.type) {
            is ClassName -> param.type
            is ParameterizedTypeName -> param.type.rawType
            else -> throw IllegalArgumentException(
                "${targetClass.simpleName}.${param.name}: unsupported parameter type ${param.type}."
            )
        }
        add("$statement,\n", raw.copy(nullable = false))
    }

    add("Int::class.java,\n")
    add(DEFAULT_CONSTRUCTOR_MARKER_TYPE_BLOCK)
    add("\n")

    unindent()
    add(")")

    add("\n")

    add("%N.newInstance(\n", LOCAL_CONSTRUCTOR)
    indent()

    for (param in constructorParameters) {
        add(param.reflectionArgument())
        add(",\n")
    }
    add("%N,\n", LOCAL_MASK)
    add("null\n")

    unindent()
    add(")")

    add("\n")
    endControlFlow()
}

/**
 * Argument of the constructor call made via reflection.
 *
 * A fallback value is only used for non-null primitives because null cannot be represented for them.
 * The value itself does not matter: if the local variable is null, the mask bit is still set,
 * and the constructor will use the real default value.
 */
private fun ConstructorParameter.reflectionArgument(): CodeBlock = buildCodeBlock {
    // For parameters outside of the deeplink the value always comes from the default value.
    if (placeholder == null) {
        add(type.defaultPrimitiveValue())
        return@buildCodeBlock
    }

    add("%N", name)
    // The local variable is nullable only if the value can be absent,
    // otherwise typeConversion has already thrown an exception.
    if (type in PRIMITIVES && hasDefault) {
        add(" ?: ")
        add(type.defaultPrimitiveValue())
    }
}

private fun generateBasicConstructor(
    targetClass: ClassName,
    params: List<ConstructorParameter>
) = buildCodeBlock {

    addStatement("%T(", targetClass)
    indent()

    for (param in params.filter { it.placeholder != null }) {
        add("%N = %N", param.name, param.name)
        if (!param.type.isNullable && param.hasDefault) add("!!")
        addStatement(",")
    }

    unindent()
    addStatement(")")
}

private const val MAX_MASKED_PARAMS = 32

private val DEFAULT_CONSTRUCTOR_MARKER_TYPE_BLOCK = CodeBlock.of(
    "%M",
    MemberName("run.aam.alcubierre.deeplink.processor.api", "_DEFAULT_CONSTRUCTOR_MARKER")
)
