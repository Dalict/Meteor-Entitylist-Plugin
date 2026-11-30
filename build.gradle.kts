plugins {
    id("net.fabricmc.fabric-loom") version "1.18-SNAPSHOT"
}

val minecraftVersion = providers.gradleProperty("minecraft_version").get()
val loaderVersion = providers.gradleProperty("loader_version").get()
val meteorVersion = providers.gradleProperty("meteor_version").get()

base {
    archivesName = providers.gradleProperty("archives_base_name").get()
    group = providers.gradleProperty("maven_group").get()
    version = providers.gradleProperty("mod_version").get()
}

repositories {
    maven {
        name = "meteor-maven"
        url = uri("https://maven.meteordev.org/releases")
    }
    maven {
        name = "meteor-maven-snapshots"
        url = uri("https://maven.meteordev.org/snapshots")
    }
    maven {
        name = "Fabric"
        url = uri("https://maven.fabricmc.net/")
    }
    mavenCentral()
}

dependencies {
    // This project uses Loom's non-obfuscated mode, matching Meteor Client's
    // own build (Mojang names at runtime, no remapping step).
    minecraft("com.mojang:minecraft:$minecraftVersion")

    compileOnly("net.fabricmc:fabric-loader:$loaderVersion")
    compileOnly("meteordevelopment:meteor-client:$meteorVersion")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

tasks {
    processResources {
        val propertyMap = mapOf(
            "version" to project.version,
            "minecraft_version" to minecraftVersion,
            "loader_version" to loaderVersion,
            "meteor_version" to meteorVersion
        )

        inputs.properties(propertyMap)
        filesMatching("fabric.mod.json") {
            expand(propertyMap)
        }
    }

    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.compilerArgs.addAll(listOf("-Xlint:deprecation", "-Xlint:unchecked"))
    }

    jar {
        from("LICENSE") {
            rename { "LICENSE_entity-list" }
        }
    }
}
