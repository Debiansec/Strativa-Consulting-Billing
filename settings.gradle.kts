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

rootProject.name = "Strativa Consulting"

include(":app")
include(":core")
include(":authentication")
include(":dashboard")
include(":maps")
include(":customers")
include(":quotes")
include(":jobcards")
include(":invoices")
include(":payments")
include(":inventory")
include(":technicians")
include(":company")
include(":reports")
include(":settings")
include(":sync")
include(":security")
include(":pdf")
