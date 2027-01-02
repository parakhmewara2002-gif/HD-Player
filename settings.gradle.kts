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
    }
}

rootProject.name = "HDPlayer"

include(
    ":nextlib-media3ext",
    ":app",
    ":core:common",
    ":core:ui",
    ":core:preferences",
    ":core:database",
    ":core:media-index",
    ":core:subtitles",
    ":core:ai",
    ":core:security",
    ":core:player",
    ":feature:updater",
)
