// To run against an Android SDK that is not released yet, publish it with
// `./gradlew publishToMavenLocal` in android-sdks and set `thunderidUseMavenLocal=true` in
// ~/.gradle/gradle.properties (or run with ORG_GRADLE_PROJECT_thunderidUseMavenLocal=true). The
// plugin then resolves that build instead of the JitPack release.
val useLocalAndroidSdk = providers.gradleProperty("thunderidUseMavenLocal").orNull == "true"

allprojects {
    repositories {
        if (useLocalAndroidSdk) mavenLocal()
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
    if (useLocalAndroidSdk) {
        configurations.all {
            resolutionStrategy.dependencySubstitution {
                substitute(module("com.github.thunder-id:android-sdks")).using(module("dev.thunderid:android:1.4.0"))
            }
        }
    }
}

val newBuildDir: Directory =
    rootProject.layout.buildDirectory
        .dir("../../build")
        .get()
rootProject.layout.buildDirectory.value(newBuildDir)

subprojects {
    val newSubprojectBuildDir: Directory = newBuildDir.dir(project.name)
    project.layout.buildDirectory.value(newSubprojectBuildDir)
}
subprojects {
    project.evaluationDependsOn(":app")
}

tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}
