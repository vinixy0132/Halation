import com.vinixy.neighbour.Neighbour

// The same mod for Minecraft 1.21.11. It is built from the files in "fabric", except those which this folder has its own
// version of, because the game was different there.
plugins {
    java
    id("net.fabricmc.fabric-loom-remap") version "1.20.2"
}

val old_minecraft_version: String by project
val old_fabric_api_version: String by project
val loader_version: String by project

base {
    // Updates look for a file with this name.
    archivesName = "halation-mc$old_minecraft_version"
}

repositories {
    mavenCentral()
}

val newer = Neighbour(project, ":fabric")

fun shared(folder: String) = newer.take(folder).apply {
    configure {
        filesMatching("*.json") {
            filter { it.replace("JAVA_25", "JAVA_21").replace("\">=25\"", "\">=21\"") }
        }
        // The older game compiles shaders on its own, without numbers for what goes in and out.
        filesMatching(listOf("**/*.vsh", "**/*.fsh")) {
            filter { line ->
                line.replace(Regex("^#extension GL_ARB_separate_shader_objects.*"), "")
                    .replace(Regex("^layout\\(location = \\d+\\) "), "").replace("gl_VertexIndex", "gl_VertexID")
                    .replace(Regex("^#include "), "#moj_import ")
                    // The older game counts depth from the eye outwards.
                    .replace("if (depth <= 0.0)", "if (depth >= 1.0)")
            }
        }
    }
}

sourceSets.main {
    java.srcDir(shared("src/main/java"))
    resources.srcDir(shared("src/main/resources"))
}

// gradlew :old:runClientGameTest starts the real game and checks the mod in it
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
    java.srcDir(shared("src/gametest/java"))
    resources.srcDir(shared("src/gametest/resources"))
}

dependencies {
    minecraft("com.mojang:minecraft:$old_minecraft_version")
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:$loader_version")
    modImplementation("net.fabricmc.fabric-api:fabric-api:$old_fabric_api_version")
    implementation(project(":core"))
    include(project(":core"))
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.release = 21
    options.compilerArgs.addAll(listOf("-Xmaxerrs", "5000"))
}

tasks.processResources {
    val values = mapOf("version" to version, "minecraft" to old_minecraft_version, "loader" to loader_version)
    inputs.properties(values)
    filesMatching("fabric.mod.json") {
        expand(values)
    }
}
