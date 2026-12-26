import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.jvm.tasks.Jar
import org.gradle.language.jvm.tasks.ProcessResources

plugins {
	id("net.fabricmc.fabric-loom")
	`java-library`
	`maven-publish`
}

val minecraftVersion = providers.gradleProperty("minecraft_version").get()
val loaderVersion = providers.gradleProperty("loader_version").get()
val fabricApiVersion = providers.gradleProperty("fabric_api_version").get()
val libraryVersion = providers.gradleProperty("version").get()
val mavenGroup = providers.gradleProperty("group").get()
val pcommonUtilVersion = providers.gradleProperty("pcommon_util_version").get()
val pcommonUtil = "io.github.piscescup:pcommon-util:$pcommonUtilVersion"

allprojects {
	group = mavenGroup
	version = libraryVersion

	repositories {
		mavenCentral()

		maven {
			name = "Fabric"
			url = uri("https://maven.fabricmc.net/")
		}
	}
}

subprojects {
	apply(plugin = "net.fabricmc.fabric-loom")
	apply(plugin = "java-library")
	apply(plugin = "maven-publish")
	val moduleName = project.name

	dependencies {
		add(
			"minecraft",
			"com.mojang:minecraft:$minecraftVersion"
		)

		add(
			"implementation",
			"net.fabricmc:fabric-loader:$loaderVersion"
		)

		add(
			"implementation",
			"net.fabricmc.fabric-api:fabric-api:$fabricApiVersion"
		)

		// DataProviderConfiguration exposes pcommon's Builder in its public API.
		add(if (moduleName == "pcmc-dev-lib-datagen") "api" else "implementation", pcommonUtil)
	}

	extensions.configure<JavaPluginExtension> {
		toolchain {
			languageVersion = JavaLanguageVersion.of(25)
		}

		sourceCompatibility = JavaVersion.VERSION_25
		targetCompatibility = JavaVersion.VERSION_25

		withSourcesJar()
		withJavadocJar()
	}

	tasks.withType<JavaCompile>().configureEach {
		options.encoding = "UTF-8"
		options.release = 25
	}

	tasks.named<ProcessResources>("processResources") {
		inputs.property("version", libraryVersion)

		filesMatching("fabric.mod.json") {
			expand("version" to libraryVersion)
		}
	}

	tasks.named<Jar>("jar") {
		from(rootProject.file("LICENSE")) {
			rename { "${it}_$moduleName" }
		}
	}

	extensions.configure<PublishingExtension> {
		publications {
			register<MavenPublication>("mavenJava") {
				from(components["java"])
				artifactId = project.name
			}
		}
	}
}

dependencies {
	minecraft("com.mojang:minecraft:$minecraftVersion")

	implementation(
		"net.fabricmc:fabric-loader:$loaderVersion"
	)

	implementation(
		"net.fabricmc.fabric-api:fabric-api:$fabricApiVersion"
	)

	implementation(pcommonUtil)

	// Loom's include is non-transitive. Bundle pcommon-util's runtime dependencies too.
	include(pcommonUtil)
	include("io.github.piscescup:pcommon-lang:$pcommonUtilVersion")
	include("io.github.piscescup:pcommon-contract:$pcommonUtilVersion")
	include("io.github.piscescup:pcommon-function:$pcommonUtilVersion")

	// Publish the Java dependency graph as well as the nested Fabric jars.
	api(project(":pcmc-dev-lib-core"))
	api(project(":pcmc-dev-lib-datagen"))
	include(project(":pcmc-dev-lib-core"))
	include(project(":pcmc-dev-lib-datagen"))
	include(project(":pcmc-dev-lib-utils"))
}

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(25)
	}

	sourceCompatibility = JavaVersion.VERSION_25
	targetCompatibility = JavaVersion.VERSION_25

	withSourcesJar()
	withJavadocJar()
}

publishing {
	publications {
		register<MavenPublication>("mavenJava") {
			from(components["java"])
			artifactId = rootProject.name
		}
	}
}

tasks.withType<JavaCompile>().configureEach {
	options.encoding = "UTF-8"
	options.release = 25
}

tasks.register("buildAll") {
	group = "build"
	description = "Builds all PCMC Dev Lib modules."

	dependsOn(tasks.named("build"))
	dependsOn(subprojects.map { "${it.path}:build" })
}

tasks.register("publishAllToMavenLocal") {
	group = "publishing"
	description = "Publishes all PCMC Dev Lib modules to Maven Local."

	dependsOn(tasks.named("publishToMavenLocal"))
	dependsOn(
		subprojects
			.filterNot { it.name == "pcmc-dev-lib-test" }
			.map { "${it.path}:publishToMavenLocal" }
	)
}

tasks.named<ProcessResources>("processResources") {
	inputs.property("version", libraryVersion)

	filesMatching("fabric.mod.json") {
		expand("version" to libraryVersion)
	}
}
