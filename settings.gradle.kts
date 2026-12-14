pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "EkHoGaming"

include(":core")
include(":game-astrastack")
include(":game-prismbreak")
include(":game-pacnova")
include(":game-jungleblast")
include(":game-viperflux")
include(":game-orbstrike")
include(":game-fuse2048")
include(":game-starvanguard")
include(":game-skywing")
include(":game-rexdash")
include(":game-gridduel")
include(":game-crowncheckers")
include(":game-poolnova")
include(":app")
