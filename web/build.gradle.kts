plugins {
    id("com.github.xpenatan.gdx-teavm") version "1.7.1"
}

dependencies {
    implementation(project(":core"))
    implementation("org.teavm:teavm-jso:0.17.1")
}

gdxTeaVM {
    assets(rootProject.file("assets").path)

    webDefaults {
        mainClass = "com.hummingbird.crimsonskies.web.WebLauncher"
        htmlTitle = "Crimson Skies"
    }

    js {}
    wasm {}
}
