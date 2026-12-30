plugins {
    id("dev.kikugie.stonecutter")
    id("net.fabricmc.fabric-loom-remap") version "1.20.2" apply false
    id("net.fabricmc.fabric-loom") version "1.20.2" apply false
    id("net.neoforged.moddev") version "2.0.152" apply false
    id("net.neoforged.moddev.legacyforge") version "2.0.152" apply false
    id("net.minecraftforge.gradle") version "7.0.42" apply false
    id("net.minecraftforge.renamer") version "1.1.0" apply false
}

stonecutter active "1.21.1-fabric"

tasks.register<Copy>("collectJars") {
    group = "build"
    description = "Collects all built Vote2SleepMod production JARs into build/libs/"
    into(layout.buildDirectory.dir("libs"))
    duplicatesStrategy = DuplicatesStrategy.INCLUDE
    subprojects.filter { it.path != ":core" }.forEach { sub ->
        val prodJar = sub.tasks.findByName("remapJar")
            ?: sub.tasks.findByName("reobfJar")
            ?: sub.tasks.findByName("renameJar")
            ?: sub.tasks.findByName("jar")
        if (prodJar != null) {
            dependsOn(prodJar)
            from(prodJar.outputs.files) {
                include("*.jar")
                exclude("*-sources.jar", "*-dev.jar", "*-slim.jar", "*-dev-renamed.jar")
            }
        }
    }
}
