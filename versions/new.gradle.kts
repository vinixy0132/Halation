import com.vinixy.neighbour.Neighbour

// The build of every version from Minecraft 26 on that has a folder here. "gradle.properties" in that folder says which
// one it is and which neighbour it takes its files from. Only what is different there lies in the folder itself.
plugins {
    java
    id("net.fabricmc.fabric-loom") version "1.20.2"
}

val minecraft_version: String by project
val loader_version: String by project
val fabric_api_version: String by project
val neighbour: String by project

base {
    // Updates look for a file with this name.
    archivesName = "halation-mc$minecraft_version"
}

repositories {
    mavenCentral()
}

val files = Neighbour(project, neighbour)

sourceSets.main {
    java.srcDir(files.take("src/main/java"))
    resources.srcDir(files.take("src/main/resources"))
}

// gradlew :26.4.1:runClientGameTest starts the real game and checks the mod in it
fabricApi {
    configureTests {
        createSourceSet = true
        modId = "vista-gametest"
        enableGameTests = false
        enableClientGameTests = true
        eula = true
    }
}

sourceSets.named("gametest") {
    java.srcDir(files.take("src/gametest/java"))
    resources.srcDir(files.take("src/gametest/resources"))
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
    options.compilerArgs.addAll(listOf("-Xmaxerrs", "5000"))
}

tasks.processResources {
    val values = mapOf("version" to version, "minecraft" to minecraft_version, "loader" to loader_version)
    inputs.properties(values)
    filesMatching("fabric.mod.json") {
        expand(values)
    }
}
