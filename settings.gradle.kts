pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io") {
            content { includeGroup("com.github.anilbeesetti.nextlib") }
        }
    }
}

rootProject.name = "HDPlayer"

include(
    ":app",
    ":core:common",
    ":core:ui",
    ":core:preferences",
    ":core:database",
    ":core:media-index",
    ":core:subtitles",
    ":core:security",
    ":core:player",
    ":feature:updater",
)
