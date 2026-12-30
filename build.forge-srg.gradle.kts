plugins {
    id("java")
    id("net.minecraftforge.gradle")
    id("net.minecraftforge.renamer")
    id("dev.kikugie.stonecutter")
}

val mcVersion = property("mc_version").toString()
val loader = property("loader").toString()
val javaVersion = property("java_version").toString().toInt()
val modId = property("mod_id").toString()
val modVersion = property("mod_version").toString()
val forgeVersion = property("forge_version").toString()

version = "$modVersion+$mcVersion-$loader"
group = property("mod_group").toString()

base {
    archivesName.set(modId)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(javaVersion))
    }
    sourceCompatibility = JavaVersion.toVersion(javaVersion)
    targetCompatibility = JavaVersion.toVersion(javaVersion)
}

minecraft {
    mappings(mapOf("channel" to "official", "version" to mcVersion))

    runs {
        register("server") {
            workingDir.set(layout.projectDirectory.dir("run"))
            args("--nogui")
            systemProperty("vote2sleep.selftest", "true")
        }
    }
}

repositories {
    minecraft.mavenizer(this)
    maven(fg.forgeMaven)
    maven(fg.minecraftLibsMaven)
    mavenCentral()
}

evaluationDependsOn(":core")
val coreProject = project(":core")
val coreShadowJar = coreProject.tasks.named<Jar>("shadowJar")
val forgeDep = minecraft.dependency("net.minecraftforge:forge:$mcVersion-$forgeVersion")

dependencies {
    implementation(forgeDep)
    implementation(project(":core"))
}

stonecutter {
    constants {
        match(loader, "fabric", "neoforge", "forge")
    }
}

val resourceProps = mapOf(
    "mod_id" to modId,
    "mod_name" to property("mod_name").toString(),
    "mod_version" to modVersion,
    "mod_description" to property("mod_description").toString(),
    "mod_author" to property("mod_author").toString(),
    "mod_license" to property("mod_license").toString(),
    "mod_homepage" to property("mod_homepage").toString(),
    "mod_sources" to property("mod_sources").toString(),
    "mc_version" to mcVersion,
    "mc_version_range" to property("mc_version_range").toString(),
    "loader_version_range" to property("loader_version_range").toString(),
    "loader" to loader,
    "java_version" to javaVersion.toString()
)

tasks.processResources {
    inputs.properties(resourceProps)
    exclude("fabric.mod.json", "META-INF/neoforge.mods.toml")
    filesMatching(listOf("META-INF/mods.toml", "pack.mcmeta")) {
        expand(resourceProps)
    }
}

tasks.jar {
    archiveClassifier.set("dev")
    dependsOn(coreShadowJar)
    from(coreShadowJar.map { zipTree(it.archiveFile) }) {
        exclude(
            "META-INF/MANIFEST.MF",
            "META-INF/versions/**",
            "module-info.class",
            "META-INF/*.SF",
            "META-INF/*.DSA",
            "META-INF/*.RSA"
        )
    }
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

renamer.classes(tasks.named<Jar>("jar")) {
    map.from(forgeDep.toSrgFile)
    archiveClassifier.set("")
}

tasks.named<net.minecraftforge.renamer.gradle.RenameJar>("renameJar") {
    output.set(layout.buildDirectory.file("libs/$modId-$version.jar"))
}

tasks.named("assemble") {
    dependsOn("renameJar")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(javaVersion)
}
