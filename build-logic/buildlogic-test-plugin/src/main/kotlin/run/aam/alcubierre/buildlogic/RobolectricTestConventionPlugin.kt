package run.aam.alcubierre.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType
import run.aam.alcubierre.buildlogic.util.androidTestOptionsIfPresent

class RobolectricTestBuildLogicPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("buildlogic.android-test")
            }

            androidTestOptionsIfPresent {
                unitTests.isIncludeAndroidResources = true
            }

            val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
            dependencies {
                "testImplementation"(libs.findLibrary("robolectric").get())
            }
        }
    }
}
