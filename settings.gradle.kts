pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/")
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "vista-client"

include("core", "fabric", "old")

// Every folder in "versions" is one more version of the game. All of them take a while to set up, so -Pgames=26.4.1
// builds only those named, and -Pgames= none.
val games = providers.gradleProperty("games").orNull?.split(",")
file("versions").listFiles { file -> file.resolve("gradle.properties").exists() }.orEmpty().sorted()
    .filter { games == null || it.name in games }.forEach {
        include(it.name)
        project(":${it.name}").projectDir = it
        project(":${it.name}").buildFileName = if (it.name.startsWith("1.")) "../old.gradle.kts" else "../new.gradle.kts"
    }
