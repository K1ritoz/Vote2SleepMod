plugins {
    id("net.fabricmc.fabric-loom-remap")
    id("dev.kikugie.stonecutter")
}

val mcVersion = property("mc_version").toString()
val loader = property("loader").toString()
val javaVersion = property("java_version").toString().toInt()
val modId = property("mod_id").toString()
val modVersion = property("mod_version").toString()
val fabricLoaderVersion = property("fabric_loader_version").toString()
val fabricApiVersion = property("fabric_api_version").toString()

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
    maven("https://maven.fabricmc.net/")
}

evaluationDependsOn(":core")
val coreProject = project(":core")
val coreShadowJar = coreProject.tasks.named<Jar>("shadowJar")

dependencies {
    minecraft("com.mojang:minecraft:$mcVersion")
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:$fabricLoaderVersion")
    modImplementation("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")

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
    "java_version" to javaVersion.toString(),
    "fabric_loader_version" to fabricLoaderVersion,
    "fabric_api_dep_id" to if (mcVersion == "1.17.1") "fabric" else "fabric-api"
)

tasks.processResources {
    inputs.properties(resourceProps)
    exclude("META-INF/mods.toml", "META-INF/neoforge.mods.toml")
    filesMatching(listOf("fabric.mod.json", "pack.mcmeta")) {
        expand(resourceProps)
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
