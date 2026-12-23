import java.io.File
import java.util.Properties

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Island"
include(":app")

val requiredModules = listOf("island-sdk", "island-bridge")

fun File.hasRequiredModules(): Boolean =
    isDirectory && requiredModules.all { File(this, it).isDirectory }

val localProps = Properties().apply {
    val file = file("local.properties")
    if (file.isFile) file.inputStream().use(::load)
}

val configuredEssentialsPath =
    providers.gradleProperty("essentialsDir").orNull
        ?: localProps.getProperty("essentials.dir")
        ?: providers.environmentVariable("ESSENTIALS_DIR").orNull

val essentialsDir: File =
    if (!configuredEssentialsPath.isNullOrBlank()) {
        file(configuredEssentialsPath)
    } else {
        val defaultDir = file("../essentials")
        if (defaultDir.hasRequiredModules()) {
            defaultDir
        } else {
            rootDir.parentFile
                ?.listFiles()
                ?.firstOrNull { it != rootDir && it.hasRequiredModules() }
                ?: defaultDir
        }
    }

val missingModules = requiredModules.filterNot { File(essentialsDir, it).isDirectory }
if (missingModules.isNotEmpty()) {
    throw GradleException(
        "Essentials directory '${essentialsDir.absolutePath}' is missing required module(s): " +
            "${missingModules.joinToString(", ")}. " +
            "Make sure your Essentials repo (or fork) is up to date with upstream 'develop', " +
            "or set 'essentials.dir=/path/to/essentials' in local.properties (or -PessentialsDir=...)."
    )
}

include(":island-sdk")
project(":island-sdk").projectDir = File(essentialsDir, "island-sdk")
include(":island-bridge")
project(":island-bridge").projectDir = File(essentialsDir, "island-bridge")
