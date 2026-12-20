param(
    [string]$NdkVersion = "28.2.13676358"
)

$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$rust = Join-Path $root "rust-core"
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { "C:\AndroidSdk" }
$ndk = Join-Path $sdk "ndk/$NdkVersion"
$out = Join-Path $root "android/core/nativebridge/src/main/jniLibs"

if (-not (Test-Path $ndk)) {
    throw "NDK tidak ditemukan di $ndk. Pilih versi dengan -NdkVersion."
}

$env:ANDROID_HOME = $sdk
$env:ANDROID_SDK_ROOT = $sdk
$env:ANDROID_NDK_HOME = $ndk
$env:ANDROID_NDK_ROOT = $ndk

Push-Location $rust
try {
    New-Item -ItemType Directory -Force -Path $out | Out-Null
    cargo ndk `
        -t arm64-v8a `
        -t armeabi-v7a `
        -t x86_64 `
        -P 26 `
        -o $out `
        build --release -p far-fajr-bindings

    Write-Host "Native library Android dibuat di: $out"
}
finally {
    Pop-Location
}
