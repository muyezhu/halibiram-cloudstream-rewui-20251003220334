pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

// This applies the Foojay resolver plugin to the settings script itself.
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.8.0"
}

rootProject.name = "CloudStream"

// The foojay-resolver-convention plugin should automatically configure
// Foojay as a toolchain provider. So, the explicit toolchainManagement
// block for Foojay is removed. Gradle will use jvmToolchain(17)
// specified in build.gradle.kts files and this plugin to find a suitable JDK.

include(":app")
include(":library")
include(":docs")