pluginManagement {
    includeBuild("build-logic")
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
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Wahlkampf"
include(":app")
include(":core:design")
include(":core:data")
include(":feature:aktionen")
include(":feature:plakate")
include(":feature:haustuer")
include(":feature:anliegen")
include(":feature:kontakte")
include(":feature:mehr")
include(":feature:orte")
