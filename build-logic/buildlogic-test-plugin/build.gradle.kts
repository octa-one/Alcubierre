dependencies {
    implementation(project(":buildlogic-util"))

    compileOnly(libs.gradle.android.tools)
}

gradlePlugin {
    plugins {
        register("AndroidTestBuildLogic") {
            id = "buildlogic.android-test"
            implementationClass = "run.aam.alcubierre.buildlogic.AndroidTestBuildLogicPlugin"
        }
        register("RobolectricTestBuildLogic") {
            id = "buildlogic.robolectric-test"
            implementationClass = "run.aam.alcubierre.buildlogic.RobolectricTestBuildLogicPlugin"
        }
        register("KotlinTestBuildLogic") {
            id = "buildlogic.kotlin-test"
            implementationClass = "run.aam.alcubierre.buildlogic.KotlinTestBuildLogicPlugin"
        }
    }
}