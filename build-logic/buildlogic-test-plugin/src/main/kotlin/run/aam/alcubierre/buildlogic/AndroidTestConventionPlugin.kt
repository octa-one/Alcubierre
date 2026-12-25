package run.aam.alcubierre.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import run.aam.alcubierre.buildlogic.util.androidTestOptionsIfPresent

class AndroidTestBuildLogicPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("buildlogic.kotlin-test")
            }

            androidTestOptionsIfPresent {
                unitTests.isReturnDefaultValues = true
            }
        }
    }
}
