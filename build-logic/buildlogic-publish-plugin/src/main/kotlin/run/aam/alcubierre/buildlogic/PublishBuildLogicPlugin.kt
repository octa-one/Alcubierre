package run.aam.alcubierre.buildlogic

import com.android.build.api.dsl.LibraryExtension
import com.vanniktech.maven.publish.MavenPublishBaseExtension
import kotlinx.validation.ApiValidationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.findByType
import org.gradle.plugins.signing.SigningExtension
import run.aam.alcubierre.buildlogic.util.kotlinIfPresent

class PublishBuildLogicPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("com.vanniktech.maven.publish")
                apply("signing")
                apply("org.jetbrains.kotlinx.binary-compatibility-validator")
            }

            kotlinIfPresent {
                explicitApi()
            }

            extensions.configure<ApiValidationExtension> {
                nonPublicMarkers.add("run.aam.alcubierre.annotation.AlcubierreInternalApi")

                validationDisabled = false
                apiDumpDirectory = "api"
            }

            val libraryExtension = extensions.findByType<LibraryExtension>()

            if (libraryExtension != null) {
                registerAndroidApiValidation(apiDirectory = "api")
            }

            extensions.configure<SigningExtension> { useGpgCmd() }

            extensions.configure<MavenPublishBaseExtension> {
                publishToMavenCentral()
                signAllPublications()
                coordinates("run.aam.alcubierre", project.name, "1.0-rc1")

                pom {
                    name.set("Alcubierre")
                    description.set("Alcubierre: An Android Navigation library")
                    url.set("https://github.com/octa-one/Alcubierre")
                    licenses {
                        license {
                            name.set("The Apache License, Version 2.0")
                            url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                        }
                    }
                    developers {
                        developer {
                            id.set("octa-one")
                            name.set("Alexander Mitropolsky")
                            url.set("https://github.com/octa-one")
                        }
                    }
                    scm {
                        url.set("https://github.com/octa-one/Alcubierre")
                        connection.set("scm:git:https://github.com/octa-one/Alcubierre.git")
                        developerConnection.set("scm:git:ssh://git@github.com/octa-one/Alcubierre.git")
                    }
                }
            }
        }
    }
}
