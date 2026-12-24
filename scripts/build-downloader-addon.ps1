param(
    [string]$NdkVersion = "28.2.13676358",
    [string]$Version = "1.0.0",
    [switch]$SkipBuild
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$rust = Join-Path $root "rust-core"
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { "C:\AndroidSdk" }
$ndk = Join-Path $sdk "ndk/$NdkVersion"
$strip = Join-Path $ndk "toolchains/llvm/prebuilt/windows-x86_64/bin/llvm-strip.exe"
$outDir = Join-Path $root "content/downloader"

if (-not (Test-Path $ndk)) {
    throw "NDK tidak ditemukan di $ndk. Pilih versi dengan -NdkVersion."
}

$env:ANDROID_HOME = $sdk
$env:ANDROID_SDK_ROOT = $sdk
$env:ANDROID_NDK_HOME = $ndk
$env:ANDROID_NDK_ROOT = $ndk

$abis = @(
    @{ Abi = "arm64-v8a"; Triple = "aarch64-linux-android" },
    @{ Abi = "armeabi-v7a"; Triple = "armv7-linux-androideabi" },
    @{ Abi = "x86_64"; Triple = "x86_64-linux-android" }
)

Push-Location $rust
try {
    if (-not $SkipBuild) {
        cargo ndk `
            -t arm64-v8a `
            -t armeabi-v7a `
            -t x86_64 `
            -P 26 `
            build --release -p diqot-downloader-addon
    }
}
finally {
    Pop-Location
}

New-Item -ItemType Directory -Force -Path $outDir | Out-Null
$artifacts = [ordered]@{}
foreach ($item in $abis) {
    $src = Join-Path $rust "target/$($item.Triple)/release/libdiqot_downloader_addon.so"
    if (-not (Test-Path $src)) {
        throw "Hasil build add-on tidak ditemukan: $src"
    }
    $dest = Join-Path $outDir "addon-$($item.Abi).so"
    Copy-Item $src $dest -Force
    if (Test-Path $strip) {
        & $strip --strip-unneeded $dest
    }
    $hash = (Get-FileHash $dest -Algorithm SHA256).Hash.ToLowerInvariant()
    $size = (Get-Item $dest).Length
    $artifacts[$item.Abi] = [ordered]@{
        # URL relatif terhadap lokasi manifest (bisa GitHub raw maupun server lokal saat tes).
        url = "addon-$($item.Abi).so"
        sha256 = $hash
        sizeBytes = $size
    }
    Write-Host ("Add-on {0}: {1:N2} MB  sha256={2}" -f $item.Abi, ($size / 1MB), $hash)
}

$manifest = [ordered]@{
    format = 1
    version = $Version
    releasedAt = (Get-Date -Format "yyyy-MM-dd")
    artifacts = $artifacts
}
$manifestPath = Join-Path $outDir "addon-manifest.json"
$manifest | ConvertTo-Json -Depth 6 | Set-Content -Path $manifestPath -Encoding utf8
Write-Host "Manifest add-on ditulis di: $manifestPath"
