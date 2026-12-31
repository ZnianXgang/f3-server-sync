plugins {
	id("net.fabricmc.fabric-loom")
}

version = "${providers.gradleProperty("mod_version").get()}+mc${providers.gradleProperty("minecraft_version").get()}"

loom {
	splitEnvironmentSourceSets()

	mods {
		register("integrated-server-debug-info-port") {
			sourceSet(sourceSets.main.get())
			sourceSet(sourceSets.getByName("client"))
		}
	}
}

dependencies {
	minecraft("com.mojang:minecraft:${providers.gradleProperty("minecraft_version").get()}")
	implementation("net.fabricmc:fabric-loader:${providers.gradleProperty("fabric_loader_version").get()}")
	implementation("net.fabricmc.fabric-api:fabric-api:${providers.gradleProperty("fabric_api_version").get()}")
}

tasks.processResources {
	val properties = mapOf(
		"mod_version" to project.version,
		"minecraft_version_depends" to project.property("minecraft_version_depends"),
		"fabric_loader_version" to project.property("fabric_loader_version"),
		"fabric_api_version" to project.property("fabric_api_version"),
	)
	inputs.properties(properties)

	filesMatching("fabric.mod.json") {
		expand(properties)
	}
}

tasks.withType<JavaCompile>().configureEach {
	options.release = 25
}

java {
	withSourcesJar()
	sourceCompatibility = JavaVersion.VERSION_25
	targetCompatibility = JavaVersion.VERSION_25
}

tasks.jar {
	val projectName = project.name
	inputs.property("projectName", projectName)

	from("LICENSE") {
		rename { "${it}_$projectName" }
	}
}

tasks.register<JavaExec>("codecTest") {
	group = "verification"
	description = "Runs the debug info port snapshot codec round-trip test."
	classpath = sourceSets["test"].runtimeClasspath
	mainClass.set("me.znianxgang.integratedserverdebuginfoport.debug.DebugCodecTest")
}

tasks.register<JavaExec>("logicTest") {
	group = "verification"
	description = "Runs the debug info port request logic checks."
	classpath = sourceSets["test"].runtimeClasspath
	mainClass.set("me.znianxgang.integratedserverdebuginfoport.debug.DebugLogicTest")
}

tasks.check {
	dependsOn("codecTest")
	dependsOn("logicTest")
}

// The verification source is a plain-main codec test, not a JUnit suite.
tasks.test {
	failOnNoDiscoveredTests = false
}
