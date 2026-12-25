dependencies {
    implementation(project(":buildlogic-util"))
    compileOnly(libs.gradle.android.tools)
    compileOnly(libs.gradle.kotlin)
}

gradlePlugin {
    plugins {
        register("KotlinAndroidBuildLogic") {
            id = "buildlogic.kotlin-android"
            implementationClass = "run.aam.alcubierre.buildlogic.KotlinAndroidBuildLogicPlugin"
        }
        register("KotlinJvmBuildLogic") {
            id = "buildlogic.kotlin-jvm"
            implementationClass = "run.aam.alcubierre.buildlogic.KotlinJvmBuildLogicPlugin"
        }
        register("KotlinBaseBuildLogic") {
            id = "buildlogic.kotlin-base"
            implementationClass = "run.aam.alcubierre.buildlogic.KotlinBaseBuildLogicPlugin"
        }
    }
}