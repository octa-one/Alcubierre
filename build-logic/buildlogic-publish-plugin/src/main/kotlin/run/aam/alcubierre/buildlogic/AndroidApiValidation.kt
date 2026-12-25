package run.aam.alcubierre.buildlogic

import kotlinx.validation.KotlinApiBuildTask
import kotlinx.validation.KotlinApiCompareTask
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.register
import org.gradle.work.DisableCachingByDefault
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

/**
 * Registers apiBuild, apiCheck and apiDump tasks for the release variant of an Android library.
 *
 * binary-compatibility-validator creates these tasks only when the `kotlin-android` plugin is applied,
 * but with the built-in Kotlin of AGP 9 it is not, so public API of Android modules would silently stay unchecked.
 * For the same reason the metadata library needed by the validator is added here.
 */
internal fun Project.registerAndroidApiValidation(apiDirectory: String) {
    val apiFileName = "$name.api"
    val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
    dependencies.add("bcv-rt-jvm-cp", libs.findLibrary("kotlin-metadata").get())

    val referenceApiFile = layout.projectDirectory.file("$apiDirectory/$apiFileName")

    val apiBuild = tasks.register<KotlinApiBuildTask>("apiBuild") {
        description = "Builds Kotlin API of the release variant."
        // The compile task is registered by AGP later, so it is looked up lazily.
        inputClassesDirs.from({
            tasks.named<KotlinCompile>("compileReleaseKotlin").flatMap { it.destinationDirectory }
        })
        outputApiFile.set(layout.buildDirectory.file("$apiDirectory/$apiFileName"))
        runtimeClasspath.from(configurations.named("bcv-rt-jvm-cp-resolver"))
    }

    val apiCheck = tasks.register<KotlinApiCompareTask>("apiCheck") {
        group = "verification"
        description = "Checks signatures of public API against the golden value in the API directory."
        projectApiFile.set(referenceApiFile)
        generatedApiFile.set(apiBuild.flatMap { it.outputApiFile })
    }

    tasks.register<DumpApiTask>("apiDump") {
        group = "other"
        description = "Updates the golden value of public API in the API directory."
        from.set(apiBuild.flatMap { it.outputApiFile })
        to.set(referenceApiFile)
    }

    tasks.named("check") { dependsOn(apiCheck) }
}

@DisableCachingByDefault(because = "No computations, only copying files")
internal abstract class DumpApiTask : DefaultTask() {

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val from: RegularFileProperty

    @get:OutputFile
    abstract val to: RegularFileProperty

    @TaskAction
    fun dump() {
        from.get().asFile.copyTo(to.get().asFile, overwrite = true)
    }
}
