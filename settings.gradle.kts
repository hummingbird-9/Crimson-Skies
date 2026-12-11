pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven { url = uri("https://teavm.org/maven/repository/") }
    }
}

rootProject.name = "Crimson-Skies"

include(":core", ":desktop", ":web")
