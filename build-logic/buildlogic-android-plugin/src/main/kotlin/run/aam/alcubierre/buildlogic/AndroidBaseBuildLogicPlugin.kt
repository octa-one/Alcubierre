package run.aam.alcubierre.buildlogic

import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType
import run.aam.alcubierre.buildlogic.util.androidCompileOptionsIfPresent
import run.aam.alcubierre.buildlogic.util.androidDefaultConfigIfPresent
import run.aam.alcubierre.buildlogic.util.androidIfPresent
import run.aam.alcubierre.buildlogic.util.androidLintIfPresent

class AndroidBaseBuildLogicPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
            androidIfPresent {
                compileSdk = 36
                buildToolsVersion = libs.findVersion("buildTools").get().toString()
            }

            androidDefaultConfigIfPresent {
                minSdk = 23
            }

            androidCompileOptionsIfPresent {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }

            androidLintIfPresent {
                baseline = project.file("config/baseline-lint.xml")
            }
        }
    }
}
