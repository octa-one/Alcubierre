package run.aam.alcubierre.buildlogic.util

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.BuildFeatures
import com.android.build.api.dsl.CommonExtension
import com.android.build.api.dsl.CompileOptions
import com.android.build.api.dsl.DefaultConfig
import com.android.build.api.dsl.DynamicFeatureExtension
import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.dsl.Lint
import com.android.build.api.dsl.TestExtension
import com.android.build.api.dsl.TestOptions
import com.android.build.api.variant.AndroidComponentsExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.DynamicFeatureAndroidComponentsExtension
import com.android.build.api.variant.LibraryAndroidComponentsExtension
import com.android.build.api.variant.TestAndroidComponentsExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.findByType

typealias AnyCommonExtension = CommonExtension
typealias AnyAndroidComponentsExtension = AndroidComponentsExtension<*, *, *>

fun Project.androidIfPresent(configuration: AnyCommonExtension.() -> Unit) {
    val extension = extensions.findByType<LibraryExtension>()
        ?: extensions.findByType<ApplicationExtension>()
        ?: extensions.findByType<TestExtension>()
        ?: extensions.findByType<DynamicFeatureExtension>()
    extension?.configuration()
}

// AGP 9 exposes buildFeatures, defaultConfig, compileOptions, lint and testOptions only through the extension
// of a specific module type. The settings themselves have the same shape for every module type,
// so these helpers provide the settings directly.
fun Project.androidBuildFeaturesIfPresent(configuration: BuildFeatures.() -> Unit) {
    val buildFeatures = extensions.findByType<LibraryExtension>()?.buildFeatures
        ?: extensions.findByType<ApplicationExtension>()?.buildFeatures
        ?: extensions.findByType<TestExtension>()?.buildFeatures
        ?: extensions.findByType<DynamicFeatureExtension>()?.buildFeatures
    buildFeatures?.configuration()
}

fun Project.androidDefaultConfigIfPresent(configuration: DefaultConfig.() -> Unit) {
    val defaultConfig = extensions.findByType<LibraryExtension>()?.defaultConfig
        ?: extensions.findByType<ApplicationExtension>()?.defaultConfig
        ?: extensions.findByType<TestExtension>()?.defaultConfig
        ?: extensions.findByType<DynamicFeatureExtension>()?.defaultConfig
    defaultConfig?.configuration()
}

fun Project.androidCompileOptionsIfPresent(configuration: CompileOptions.() -> Unit) {
    val compileOptions = extensions.findByType<LibraryExtension>()?.compileOptions
        ?: extensions.findByType<ApplicationExtension>()?.compileOptions
        ?: extensions.findByType<TestExtension>()?.compileOptions
        ?: extensions.findByType<DynamicFeatureExtension>()?.compileOptions
    compileOptions?.configuration()
}

fun Project.androidLintIfPresent(configuration: Lint.() -> Unit) {
    val lint = extensions.findByType<LibraryExtension>()?.lint
        ?: extensions.findByType<ApplicationExtension>()?.lint
        ?: extensions.findByType<TestExtension>()?.lint
        ?: extensions.findByType<DynamicFeatureExtension>()?.lint
    lint?.configuration()
}

fun Project.androidTestOptionsIfPresent(configuration: TestOptions.() -> Unit) {
    val testOptions = extensions.findByType<LibraryExtension>()?.testOptions
        ?: extensions.findByType<ApplicationExtension>()?.testOptions
        ?: extensions.findByType<TestExtension>()?.testOptions
        ?: extensions.findByType<DynamicFeatureExtension>()?.testOptions
    testOptions?.configuration()
}

fun Project.androidComponentsIfPresent(configuration: AnyAndroidComponentsExtension.() -> Unit) {
    val extension = extensions.findByType<LibraryAndroidComponentsExtension>()
        ?: extensions.findByType<ApplicationAndroidComponentsExtension>()
        ?: extensions.findByType<TestAndroidComponentsExtension>()
        ?: extensions.findByType<DynamicFeatureAndroidComponentsExtension>()
    extension?.configuration()
}
