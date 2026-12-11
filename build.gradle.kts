allprojects {
    group = "com.hummingbird.crimsonskies"
    version = "0.1.0"

    repositories {
        mavenCentral()
        maven { url = uri("https://teavm.org/maven/repository/") }
    }
}

subprojects {
    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(17)
    }
}
