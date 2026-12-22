$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$rust = Join-Path $root "rust-core"
$android = Join-Path $root "android"
$jdk = "C:\Program Files\Android\Android Studio\jbr"

Push-Location $rust
try {
    cargo fmt --all -- --check
    if ($LASTEXITCODE -ne 0) { throw "cargo fmt gagal (exit $LASTEXITCODE)." }

    cargo clippy --workspace --all-targets -- -D warnings
    if ($LASTEXITCODE -ne 0) { throw "cargo clippy gagal (exit $LASTEXITCODE)." }

    cargo test --workspace
    if ($LASTEXITCODE -ne 0) { throw "cargo test gagal (exit $LASTEXITCODE)." }
}
finally {
    Pop-Location
}

# Selaraskan binding Kotlin UniFFI dan native library Android dengan sumber Rust terbaru.
& (Join-Path $PSScriptRoot "generate-uniffi-bindings.ps1")
& (Join-Path $PSScriptRoot "build-rust-android.ps1")

if (Test-Path $jdk) {
    $env:JAVA_HOME = $jdk
    $env:Path = "$jdk\bin;$env:Path"
}

Push-Location $android
try {
    & .\gradlew.bat testDebugUnitTest :app:assembleDebug --no-daemon
    if ($LASTEXITCODE -ne 0) { throw "Gradle verify gagal (exit $LASTEXITCODE)." }
}
finally {
    Pop-Location
}

Write-Host "Verifikasi selesai: Rust fmt/clippy/test + regenerasi binding/Android native lib + Android unit test & assembleDebug lulus."
