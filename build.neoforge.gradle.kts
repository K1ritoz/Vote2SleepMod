plugins {
    id("net.neoforged.moddev")
    id("dev.kikugie.stonecutter")
}

val mcVersion = property("mc_version").toString()
val loader = property("loader").toString()
val javaVersion = property("java_version").toString().toInt()
val modId = property("mod_id").toString()
val modVersion = property("mod_version").toString()
val neoforgeVersion = property("neoforge_version").toString()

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

repositories {
    mavenCentral()
    maven("https://maven.neoforged.net/releases/")
}

evaluationDependsOn(":core")
val coreProject = project(":core")
val coreShadowJar = coreProject.tasks.named<Jar>("shadowJar")

neoForge {
    version = neoforgeVersion

    runs {
        create("server") {
            server()
            programArgument("--nogui")
            systemProperty("vote2sleep.selftest", "true")
        }
    }

    mods {
        create(modId) {
            sourceSet(sourceSets.main.get())
        }
    }
}

dependencies {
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
    val isLegacyModsToml = mcVersion == "1.20.4"
    inputs.properties(resourceProps)
    exclude("fabric.mod.json")
    if (isLegacyModsToml) {
        exclude("META-INF/neoforge.mods.toml")
        filesMatching(listOf("META-INF/mods.toml", "pack.mcmeta")) {
            expand(resourceProps)
        }
    } else {
        exclude("META-INF/mods.toml")
        filesMatching(listOf("META-INF/neoforge.mods.toml", "pack.mcmeta")) {
            expand(resourceProps)
        }
    }
}

tasks.jar {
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

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(javaVersion)
}
