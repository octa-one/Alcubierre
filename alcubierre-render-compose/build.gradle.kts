plugins {
    alias(libs.plugins.buildlogic.android.library)
    alias(libs.plugins.buildlogic.compose)
    alias(libs.plugins.buildlogic.publish)
    alias(libs.plugins.buildlogic.robolectric.test)
}

android {
    namespace = "run.aam.alcubierre.compose"
}

dependencies {
    api(projects.alcubierreCore)

    implementation(libs.compose.animation)
    implementation(libs.androidx.lifecycle.common)
    implementation(libs.androidx.lifecycle.compose)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.viewmodel)
    implementation(libs.androidx.viewmodel.savedstate)
    implementation(libs.androidx.savedstate)

    testImplementation(projects.alcubierre)
    testImplementation(libs.compose.foundation)
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.compose.ui.test.manifest)
}
