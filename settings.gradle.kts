pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
                excludeGroup("com.google.devtools.ksp")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            content {
                excludeGroup("com.google.devtools.ksp")
            }
        }
        mavenCentral()
    }
}

rootProject.name = "JarvisAssistant"
include(":app")
include(":core:domain")
include(":core:security")
include(":core:database")
include(":ai:online")
include(":ai:offline")
include(":ai:orchestrator")
include(":feature:actions")
