import org.gradle.jvm.tasks.Jar

plugins {
    id("fabric-loom") version "1.14-SNAPSHOT"
}

val minecraftVersion = providers.gradleProperty("minecraft_version").get()
val yarnMappings = providers.gradleProperty("yarn_mappings").get()
val loaderVersion = providers.gradleProperty("loader_version").get()
val meteorVersion = providers.gradleProperty("meteor_version").get()
val modVersion = providers.gradleProperty("mod_version").get()
val javaVersion = providers.gradleProperty("java_version").get()
val archivesBaseName = providers.gradleProperty("archives_base_name").get()

val minecraftCompat = if (minecraftVersion.startsWith("1.21")) "~1.21" else minecraftVersion
val meteorCompat = ">=$minecraftVersion-0"

base {
    archivesName = archivesBaseName
    group = providers.gradleProperty("maven_group").get()
    version = modVersion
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
    minecraft("com.mojang:minecraft:$minecraftVersion")
    mappings("net.fabricmc:yarn:$yarnMappings:v2")

    modImplementation("net.fabricmc:fabric-loader:$loaderVersion")
    modImplementation("meteordevelopment:meteor-client:$meteorVersion")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(javaVersion.toInt()))
    }
}

tasks {
    processResources {
        val propertyMap = mapOf(
            "version" to project.version,
            "minecraft_compat" to minecraftCompat,
            "meteor_compat" to meteorCompat,
            "loader_version" to loaderVersion,
            "java_version" to javaVersion
        )

        inputs.properties(propertyMap)
        filesMatching("fabric.mod.json") {
            expand(propertyMap)
        }
    }

    named<Jar>("remapJar") {
        archiveFileName.set("$archivesBaseName-$modVersion-fabric-$minecraftVersion.jar")
    }

    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(javaVersion.toInt())
    }
}
