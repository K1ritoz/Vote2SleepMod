pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
        maven("https://maven.minecraftforge.net/") { name = "Forge" }
        maven("https://maven.kikugie.dev/releases/") { name = "KikuGie" }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    id("dev.kikugie.stonecutter") version "0.10.2"
}

rootProject.name = "Vote2SleepMod"

include(":core")

val targetFilterProp = providers.gradleProperty("vote2sleep.targets").orNull?.trim()
val coreOnly = targetFilterProp.equals("none", ignoreCase = true)
val selectedTargets: Set<String>? = if (targetFilterProp.isNullOrEmpty() || coreOnly) {
    null
} else {
    targetFilterProp.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet() + "1.21.1-fabric"
}

if (!coreOnly) {
    stonecutter {
        kotlinController = true
        create(rootProject) {
            fun target(mcVersion: String, loader: String, script: String) {
                val id = "$mcVersion-$loader"
                if (selectedTargets == null || id in selectedTargets) {
                    version(id, mcVersion).buildscript = script
                }
            }

            // Fabric (11 targets: 1.17.1 -> 26.1.2)
            target("1.17.1", "fabric", "build.fabric.gradle.kts")
            target("1.18.2", "fabric", "build.fabric.gradle.kts")
            target("1.19.2", "fabric", "build.fabric.gradle.kts")
            target("1.19.4", "fabric", "build.fabric.gradle.kts")
            target("1.20.1", "fabric", "build.fabric.gradle.kts")
            target("1.20.4", "fabric", "build.fabric.gradle.kts")
            target("1.20.6", "fabric", "build.fabric.gradle.kts")
            target("1.21.1", "fabric", "build.fabric.gradle.kts")
            target("1.21.4", "fabric", "build.fabric.gradle.kts")
            target("1.21.11", "fabric", "build.fabric.gradle.kts")
            target("26.1.2", "fabric", "build.fabric-unobf.gradle.kts")

            // NeoForge (6 targets: 1.20.4 -> 26.1.2)
            target("1.20.4", "neoforge", "build.neoforge.gradle.kts")
            target("1.20.6", "neoforge", "build.neoforge.gradle.kts")
            target("1.21.1", "neoforge", "build.neoforge.gradle.kts")
            target("1.21.4", "neoforge", "build.neoforge.gradle.kts")
            target("1.21.11", "neoforge", "build.neoforge.gradle.kts")
            target("26.1.2", "neoforge", "build.neoforge.gradle.kts")

            // Forge (10 targets: 1.17.1 -> 1.21.11)
            target("1.17.1", "forge", "build.legacyforge.gradle.kts")
            target("1.18.2", "forge", "build.legacyforge.gradle.kts")
            target("1.19.2", "forge", "build.legacyforge.gradle.kts")
            target("1.19.4", "forge", "build.legacyforge.gradle.kts")
            target("1.20.1", "forge", "build.legacyforge.gradle.kts")
            target("1.20.4", "forge", "build.forge-srg.gradle.kts")
            target("1.20.6", "forge", "build.forge.gradle.kts")
            target("1.21.1", "forge", "build.forge.gradle.kts")
            target("1.21.4", "forge", "build.forge.gradle.kts")
            target("1.21.11", "forge", "build.forge.gradle.kts")

            vcsVersion = "1.21.1-fabric"
        }
    }
}
