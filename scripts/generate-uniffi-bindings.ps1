$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$rust = Join-Path $root "rust-core"
$out = Join-Path $root "android/core/nativebridge/src/main/kotlin"

Push-Location $rust
try {
    cargo build -p far-fajr-bindings

    $hostLib = if ($IsWindows -or $env:OS -eq "Windows_NT") {
        "target/debug/far_fajr_core.dll"
    } elseif ($IsMacOS) {
        "target/debug/libfar_fajr_core.dylib"
    } else {
        "target/debug/libfar_fajr_core.so"
    }

    if (-not (Test-Path $hostLib)) {
        throw "Host library tidak ditemukan: $hostLib"
    }

    New-Item -ItemType Directory -Force -Path $out | Out-Null
    cargo run -p far-fajr-bindings --bin uniffi-bindgen -- generate `
        --library $hostLib `
        --language kotlin `
        --out-dir $out

    Write-Host "UniFFI bindings dibuat di: $out"
}
finally {
    Pop-Location
}
