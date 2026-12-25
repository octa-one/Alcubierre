plugins {
    alias(libs.plugins.buildlogic.android.library)
    alias(libs.plugins.buildlogic.publish)
    alias(libs.plugins.buildlogic.robolectric.test)
}

android {
    namespace = "run.aam.alcubierre.deeplink"
}

dependencies {
    api(projects.alcubierreCore)
    api(projects.alcubierreDeeplinkProcessorApi)
    implementation(projects.alcubierre)
    implementation(projects.alcubierreCondition)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
