plugins {
    alias(libs.plugins.buildlogic.android.library)
    id(libs.plugins.kotlin.parcelize.get().pluginId)
    alias(libs.plugins.buildlogic.publish)
    alias(libs.plugins.buildlogic.android.test)
}

android {
    namespace = "run.aam.alcubierre"
}

dependencies {
    api(projects.alcubierreCore)
}
