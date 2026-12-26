plugins {
    id("java")
}

group = "io.github.piscescup"
version = "1.0.0"

repositories {
    mavenCentral()
}

fabricApi {
    configureDataGeneration {
        client = true
        addToResources = false
    }
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    implementation(project(":"))
}

tasks.test {
    useJUnitPlatform()
}

// runDatagen needs processResources before it can start. Read generated files
// directly so the runtime and both archives see the data from the current run.
val generatedResources = layout.projectDirectory.dir("src/main/generated")
sourceSets.main {
    output.dir(generatedResources)
}

// Fabric Loader only reads a mod's own resource roots. Group the extra Gradle
// output with the directory containing fabric.mod.json in development runs.
loom.mods {
    register("pcmc-dev-lib-test") {
        sourceSet("main")
        modFiles.from(generatedResources)
    }
}

tasks.named<Jar>("sourcesJar") {
    from(generatedResources)
}

// Javadoc also puts the main output directories on its classpath.
tasks.named("javadoc") {
    mustRunAfter("runDatagen")
}

tasks.withType<Jar>().configureEach {
    mustRunAfter("runDatagen")
    exclude(".cache/**")
}
