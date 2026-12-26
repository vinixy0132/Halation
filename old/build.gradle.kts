import java.nio.file.Files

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

/** Files of the newer version that have no counterpart here. */
val leftOut = file("left-out.txt").readLines().filter { it.isNotBlank() }

class Rename(val files: Set<String>, val from: Regex, val to: String)

/** A line [One Two] before some renames says that they are only for these files. */
val renames = buildList {
    var files = emptySet<String>()
    for (line in file("renames.txt").readLines()) {
        if (line.startsWith("[")) {
            files = line.trim('[', ']').split(" ").filter { it != "all" }.toSet()
        } else if (line.isNotBlank() && !line.startsWith("#")) {
            add(Rename(files, line.substringBefore(" => ").toRegex(), line.substringAfter(" => ")))
        }
    }
}

/** All files of the newer version except those that have a version of their own here. */
fun shared(from: String, own: String, to: String) = tasks.register<Sync>("shared" + to.replaceFirstChar { it.uppercase() }) {
    val here = file(own).toPath()
    from(rootProject.file("fabric/$from")) {
        exclude { !it.isDirectory && Files.exists(here.resolve(it.path)) }
        exclude(leftOut)
    }
    inputs.file("renames.txt")
    filesMatching("**/*.java") {
        val ours = renames.filter { it.files.isEmpty() || name.removeSuffix(".java") in it.files }
        filter { line -> ours.fold(line) { text, r -> r.from.replace(text, r.to) } }
    }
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
    into(layout.buildDirectory.dir("shared/$to"))
}

val sharedJava = shared("src/main/java", "src/main/java", "java")
val sharedResources = shared("src/main/resources", "src/main/resources", "resources")

sourceSets.main {
    java.srcDir(sharedJava)
    resources.srcDir(sharedResources)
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
    java.srcDir(shared("src/gametest/java", "src/gametest/java", "gametestJava"))
    resources.srcDir(shared("src/gametest/resources", "src/gametest/resources", "gametestResources"))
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
