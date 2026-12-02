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

rootProject.name = "watchily-android-tv"

include(":app")
include(":core:model")
include(":core:auth")
include(":core:network")

// Reuse phone shared modules (do not duplicate).
project(":core:model").projectDir = file("../android/core/model")
project(":core:auth").projectDir = file("../android/core/auth")
project(":core:network").projectDir = file("../android/core/network")
