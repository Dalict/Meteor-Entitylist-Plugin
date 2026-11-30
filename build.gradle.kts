plugins {
    id("net.fabricmc.fabric-loom") version "1.18-SNAPSHOT"
}

val minecraftVersion = providers.gradleProperty("minecraft_version").get()
val loaderVersion = providers.gradleProperty("loader_version").get()
val meteorVersion = providers.gradleProperty("meteor_version").get()
val meteorBuild = providers.gradleProperty("meteor_build").getOrElse("").trim()
val javaVersion = providers.gradleProperty("java_version").get()
val minecraftCompat = toMinecraftCompat(minecraftVersion)
val meteorCompat = if (meteorBuild.isEmpty()) "*" else ">=$minecraftVersion-$meteorBuild"

fun toMinecraftCompat(version: String): String {
    // Stable release: 26.3 / 26.3.1 -> ~26.3
    Regex("""^(\d{2})\.([1-9]\d*)(?:\.(\d+))?$""").matchEntire(version)?.let {
        val (year, drop, _) = it.destructured
        return "~$year.$drop"
    }

    // Pre-release / release candidate
    Regex("""^(\d{2})\.([1-9]\d*)-pre[-.](\d+)$""").matchEntire(version)?.let {
        return version.replace("-pre-", "-pre.")
    }

    Regex("""^(\d{2})\.([1-9]\d*)-rc[-.](\d+)$""").matchEntire(version)?.let {
        return version.replace("-rc-", "-rc.")
    }

    return version
}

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
        languageVersion.set(JavaLanguageVersion.of(javaVersion.toInt()))
    }
}

tasks {
    processResources {
        val propertyMap = mapOf(
            "version" to project.version,
            "minecraft_version" to minecraftVersion,
            "minecraft_compat" to minecraftCompat,
            "loader_version" to loaderVersion,
            "meteor_version" to meteorVersion,
            "meteor_compat" to meteorCompat,
            "java_version" to javaVersion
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
        archiveClassifier.set("fabric-$minecraftVersion")

        from("LICENSE") {
            rename { "LICENSE_entity-list" }
        }
    }
}
