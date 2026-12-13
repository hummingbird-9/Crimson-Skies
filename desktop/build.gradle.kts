plugins {
    id("application")
}

val gdxVersion = "1.14.2"
val lwjglVersion = "3.3.3"
val os = System.getProperty("os.name").lowercase()
val arch = System.getProperty("os.arch").lowercase()
val lwjglNatives = when {
    os.contains("win") && (arch == "amd64" || arch == "x86_64") -> "natives-windows"
    os.contains("win") -> "natives-windows-x86"
    os.contains("mac") && (arch == "aarch64" || arch == "arm64") -> "natives-macos-arm64"
    os.contains("mac") -> "natives-macos"
    os.contains("linux") && (arch == "aarch64" || arch == "arm64") -> "natives-linux-arm64"
    os.contains("linux") -> "natives-linux"
    else -> throw GradleException("Unsupported desktop platform: $os / $arch")
}

dependencies {
    implementation(project(":core"))
    implementation("com.badlogicgames.gdx:gdx-backend-lwjgl3:$gdxVersion")
    runtimeOnly("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-desktop")

    listOf("lwjgl", "lwjgl-glfw", "lwjgl-jemalloc", "lwjgl-openal", "lwjgl-opengl", "lwjgl-stb").forEach {
        runtimeOnly("org.lwjgl:$it:$lwjglVersion:$lwjglNatives")
    }
}

application {
    mainClass.set("com.hummingbird.crimsonskies.desktop.DesktopLauncher")
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED", "-Xmx4G")
}

tasks.named<JavaExec>("run") {
    // LibGDX resolves internal files relative to the process working directory.
    // Keep desktop asset lookup aligned with the WebAssembly packaging root.
    workingDir = rootProject.file("assets")

    if (System.getProperty("os.name").startsWith("Mac", ignoreCase = true)) {
        jvmArgs("-XstartOnFirstThread")
    }
}
