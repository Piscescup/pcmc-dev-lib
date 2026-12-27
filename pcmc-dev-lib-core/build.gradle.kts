dependencies {
    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    // Add `utils` module support
    api(project(":pcmc-dev-lib-utils"))
}

tasks.test {
    // Keep logs from Minecraft bootstrap out of the module's source tree.
    workingDir(layout.buildDirectory)
    useJUnitPlatform()
}
