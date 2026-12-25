package run.aam.alcubierre.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import run.aam.alcubierre.buildlogic.util.androidBuildFeaturesIfPresent

class ApplicationBuildLogicPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("com.android.application")
                apply("buildlogic.kotlin-android")
                apply("buildlogic.android-base")
            }

            extensions.configure<ApplicationExtension> {
                defaultConfig {
                    applicationId = "run.aam.alcubierre_sample"
                    minSdk = 23
                    targetSdk = 36
                    versionCode = 1
                    versionName = "1.0"
                }
            }

            androidBuildFeaturesIfPresent {
                viewBinding = true
            }
        }
    }
}
