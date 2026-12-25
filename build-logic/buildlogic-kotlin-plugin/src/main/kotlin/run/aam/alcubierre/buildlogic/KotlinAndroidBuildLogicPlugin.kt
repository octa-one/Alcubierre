package run.aam.alcubierre.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project

class KotlinAndroidBuildLogicPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("buildlogic.kotlin-base")
            }
        }
    }
}
