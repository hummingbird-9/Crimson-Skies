plugins {
    id("com.github.xpenatan.gdx-teavm") version "1.7.1"
}

dependencies {
    implementation(project(":core"))
}

gdxTeaVM {
    assets("assets")

    webDefaults {
        mainClass = "com.hummingbird.crimsonskies.web.WebLauncher"
        htmlTitle = "Crimson Skies"
    }

    js {}
    wasm {}
}
