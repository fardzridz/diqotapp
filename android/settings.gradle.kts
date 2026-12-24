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

rootProject.name = "diqot"
include(":app")
include(":core:designsystem")
include(":core:nativebridge")
include(":core:common")
include(":core:preferences")
include(":core:sholawat")
include(":core:tasbih")
include(":core:music")
include(":platform:location")
include(":platform:notification")
include(":platform:alarm")
include(":platform:sensor")
include(":platform:widget")
include(":platform:media")
include(":platform:prayer-audio")
include(":feature:home")
include(":feature:calendar")
include(":feature:qibla")
include(":feature:settings")
include(":feature:sholawat")
include(":feature:profile")
include(":feature:tasbih")
include(":feature:music")
include(":feature:onboarding")
