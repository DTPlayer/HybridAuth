
plugins {
    id("java-library")
    id("xyz.jpenilla.run-velocity") version "3.0.2"
    id("com.gradleup.shadow") version "9.3.1"
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    implementation("org.bstats:bstats-velocity:3.2.1")
    compileOnly("com.velocitypowered:velocity-api:3.5.0-SNAPSHOT")
    implementation(project(":common"))
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
}

tasks {
  runVelocity {
    // Configure the Velocity version for our task.
    // This is the only required configuration besides applying the plugin.
    // Your plugin's jar (or shadowJar if present) will be used automatically.
    velocityVersion("3.5.0-SNAPSHOT")
  }

    processResources {
        val props = mapOf("version" to version )
        filesMatching("velocity-plugin.json") {
            expand(props)
        }
    }

    shadowJar {
        configurations = listOf(project.configurations.runtimeClasspath.get())

        relocate("org.bstats", "${project.group}.hybridauth.libs.bstats")
    }

    build {
        dependsOn(shadowJar)
    }
}
