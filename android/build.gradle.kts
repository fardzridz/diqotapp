plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

// Unit test Alhan memakai UniFFI yang sama dengan aplikasi, ditautkan untuk OS pengembang.
tasks.register<Exec>("buildMusicTestLibrary") {
    workingDir(rootDir.resolve("../rust-core"))
    commandLine("cargo", "build", "--locked", "-p", "diqot-bindings", "--lib")
}
