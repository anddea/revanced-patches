pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        @Suppress("UnstableApiUsage")
        maven("https://git.reseam.app/api/packages/reseam/maven") {
            mavenContent { includeGroupAndSubgroups("app.reseam") }
        }
    }
    (System.getenv("RESEAM_WORKSPACE") ?: providers.gradleProperty("reseam.workspace").orNull)
        ?.takeIf { it.isNotBlank() }
        ?.let { includeBuild(it) }
}

plugins {
    id("app.reseam.workspace") version "1.4.1"
}

rootProject.name = "rvx"
