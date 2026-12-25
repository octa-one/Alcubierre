plugins {
    alias(libs.plugins.buildlogic.android.library)
    alias(libs.plugins.buildlogic.publish)
}

android {
    namespace = "run.aam.alcubierre.fragment"
}

dependencies {
    api(projects.alcubierreCore)

    implementation(libs.androidx.fragment)
}
