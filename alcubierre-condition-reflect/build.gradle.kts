plugins {
    alias(libs.plugins.buildlogic.android.library)
    alias(libs.plugins.buildlogic.publish)
}

android {
    namespace = "run.aam.alcubierre.condition.reflect"
}

dependencies {
    api(projects.alcubierreCore)
    api(projects.alcubierreCondition)
}
