package run.aam.alcubierre.deeplink.processor

import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.ksp.toClassName
import com.squareup.kotlinpoet.ksp.toTypeName
import com.squareup.kotlinpoet.ksp.writeTo
import run.aam.alcubierre.deeplink.processor.api.Deeplink
import run.aam.alcubierre.deeplink.type.KNOWN_TYPES
import run.aam.alcubierre.deeplink.type.converter.generateConverter
import run.aam.alcubierre.deeplink.type.generateDeeplinkRegistry

/**
 * The processor performs the following tasks:
 * Creates ScreenConverter classes to create Screen instances from a set of parameters from the deeplink.
 * Creates DeeplinkRegistry classes to map a deeplink to the corresponding converter.
 */
public class DeeplinkProcessor(
    private val environment: SymbolProcessorEnvironment
) : SymbolProcessor {

    private val codeGenerator = environment.codeGenerator

    private val allowedTypes = environment.options[ARG_ALLOWED_TYPES]
        ?.split(';')
        ?.mapTo(mutableSetOf()) { ClassName.bestGuess(it.trim()) }
        .orEmpty()

    private val extractor = DeeplinkInformationExtractor()

    override fun process(resolver: Resolver): List<KSAnnotated> {
        val annotatedClasses = resolver
            .getSymbolsWithAnnotation(Deeplink::class.qualifiedName!!)
            .filterIsInstance<KSClassDeclaration>() // Deeplink target = class
            .onEach(::validateDeclaration)
            .toList()

        val classInformation = collectClassInformation(annotatedClasses)

        createScreenConverters(classInformation)
        createDeeplinkRegistry(classInformation)

        return emptyList()
    }

    private fun collectClassInformation(
        annotatedClasses: List<KSClassDeclaration>
    ): List<DeeplinkInformation> =
        annotatedClasses.flatMap { classDeclaration ->
            val constructorParameters = if (classDeclaration.classKind != ClassKind.OBJECT) {
                requireNotNull(classDeclaration.primaryConstructor) {
                    "Classes marked with ${Deeplink::class.simpleName} must have a primary constructor."
                }.parameters
            } else {
                emptyList()
            }

            val annotation = requireNotNull(classDeclaration.findAnnotations(Deeplink::class).firstOrNull()) {
                "${classDeclaration.toClassName().simpleName}: ${Deeplink::class.simpleName} annotation is not found."
            }
            val patterns = annotation.stringListArgument(Deeplink::patterns.name)
            require(patterns.isNotEmpty()) {
                "${classDeclaration.toClassName().simpleName}: " +
                        "${Deeplink::class.simpleName} annotation must have at least one pattern."
            }

            extractor.extract(patterns, classDeclaration, constructorParameters)
        }

    private fun createScreenConverters(classInformation: List<DeeplinkInformation>) {
        for (info in classInformation) {
            val converter = generateConverter(info)
            val dependencies = Dependencies(
                aggregating = false,
                sources = arrayOf(requireNotNull(info.classDeclaration.containingFile))
            )
            FileSpec.builder(info.screenConverter.packageName, requireNotNull(converter.name))
                .addType(converter)
                .build()
                .writeTo(codeGenerator, dependencies)
        }
    }

    private fun createDeeplinkRegistry(classInformation: List<DeeplinkInformation>) {
        if (classInformation.isEmpty()) return
        val registryBase = environment.options[ARG_REGISTRY_BASE_NAME] ?: throw IllegalArgumentException(
            "$ARG_REGISTRY_BASE_NAME is not specified. Make sure that the convention navigation plugin is applied to the module."
        )
        val registry = generateDeeplinkRegistry(registryBase, classInformation)

        val dependencies = Dependencies(
            aggregating = true,
            sources = classInformation.map { requireNotNull(it.classDeclaration.containingFile) }.toTypedArray()
        )
        FileSpec.builder("alcubierre.codegen", requireNotNull(registry.name))
            .addType(registry)
            .build()
            .writeTo(codeGenerator, dependencies)
    }

    private fun validateDeclaration(declaration: KSClassDeclaration) {
        for (type in declaration.superTypes) {
            val typeName = type.toTypeName()
            if (typeName !is ClassName) continue

            if (KNOWN_TYPES.contains(typeName)) return
            if (allowedTypes.contains(typeName)) return
        }

        error(
            "${declaration.toClassName().simpleName}: Deeplink annotation can only be used on: " +
                    (KNOWN_TYPES + allowedTypes).joinToString { it.simpleName }
        )
    }
}

private const val ARG_ALLOWED_TYPES = "alcubierre.allowedTypes"
private const val ARG_REGISTRY_BASE_NAME = "alcubierre.registryBaseName"
