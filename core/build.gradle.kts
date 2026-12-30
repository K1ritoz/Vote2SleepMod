plugins {
    id("java-library")
    id("com.gradleup.shadow") version "9.4.1"
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.yaml:snakeyaml:2.3")
    compileOnly("org.slf4j:slf4j-api:2.0.16")
    compileOnly("org.xerial:sqlite-jdbc:3.49.1.0")

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.slf4j:slf4j-simple:2.0.16")
    testImplementation("org.xerial:sqlite-jdbc:3.49.1.0")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(17)
}

tasks.test {
    useJUnitPlatform()
}

tasks.shadowJar {
    archiveClassifier.set("shaded")
    relocate("org.yaml.snakeyaml", "com.github.k1ritoz.vote2sleep.lib.snakeyaml")
    exclude(
        "META-INF/versions/**",
        "module-info.class",
        "META-INF/*.SF",
        "META-INF/*.DSA",
        "META-INF/*.RSA",
        "META-INF/maven/**"
    )
    dependencies {
        include(dependency("org.yaml:snakeyaml"))
    }
}

tasks.build {
    dependsOn(tasks.shadowJar)
}
