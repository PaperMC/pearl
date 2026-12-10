pluginManagement {
  includeBuild("build-logic")
}

dependencyResolutionManagement {
  repositories {
    mavenCentral()
  }
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
}

plugins {
  id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "pearl-parent"

include("pearl-bom")
include("pearl-console")
include("pearl-console-log4j")
include("pearl-sandbox")
