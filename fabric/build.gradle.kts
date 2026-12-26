plugins {
    java
    id("net.fabricmc.fabric-loom") version "1.20.2"
}

val minecraft_version: String by project
val loader_version: String by project
val fabric_api_version: String by project

base {
    // Updates look for a file with this name.
    archivesName = "halation-mc$minecraft_version"
}

repositories {
    mavenCentral()
}

// gradlew :fabric:runClientGameTest starts the real game and checks the mod in it
fabricApi {
    configureTests {
        createSourceSet = true
        modId = "vista-gametest"
        enableGameTests = false
        enableClientGameTests = true
        eula = true
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraft_version")
    implementation("net.fabricmc:fabric-loader:$loader_version")
    implementation("net.fabricmc.fabric-api:fabric-api:$fabric_api_version")
    implementation(project(":core"))
    include(project(":core"))
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.release = 25
}

tasks.processResources {
    val values = mapOf("version" to version, "minecraft" to minecraft_version, "loader" to loader_version)
    inputs.properties(values)
    filesMatching("fabric.mod.json") {
        expand(values)
    }
}
