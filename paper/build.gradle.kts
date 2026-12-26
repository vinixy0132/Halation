// The plugin for servers: passes outfits on between players who have the mod.
plugins {
    java
}

version = property("version")!!

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
    compileOnly(project(":core"))
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.release = 21
}

tasks.processResources {
    val values = mapOf("version" to version)
    inputs.properties(values)
    filesMatching("plugin.yml") { expand(values) }
}

tasks.jar {
    archiveBaseName = "halation-share"
    // The one class both sides have in common.
    from(project(":core").extensions.getByType<SourceSetContainer>()["main"].output) {
        include("com/vinixy/vista/core/OutfitRelay*.class")
    }
}
