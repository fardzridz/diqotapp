$ErrorActionPreference = "Stop"

$appRoot = Split-Path -Parent $PSScriptRoot
$repoRoot = Split-Path -Parent $appRoot
$moduleMain = Join-Path $appRoot "android/platform/prayer-audio/src/main"
$rawDir = Join-Path $moduleMain "res/raw"
$assetAdhanDir = Join-Path $moduleMain "assets/adhan"

New-Item -ItemType Directory -Force -Path $rawDir, $assetAdhanDir | Out-Null

$files = @(
    @{ Src = (Join-Path $repoRoot "notif/audio/dragon-studio-notification-click-sound-455421.mp3"); Dst = (Join-Path $rawDir "notif_chime_click.mp3") },
    @{ Src = (Join-Path $repoRoot "notif/audio/universfield-new-notification-018-363746.mp3"); Dst = (Join-Path $rawDir "notif_chime_018.mp3") },
    @{ Src = (Join-Path $repoRoot "notif/audio/universfield-new-notification-040-493469.mp3"); Dst = (Join-Path $rawDir "notif_chime_040.mp3") },
    @{ Src = (Join-Path $repoRoot "notif/audio/universfield-new-notification-051-494246.mp3"); Dst = (Join-Path $rawDir "notif_chime_051.mp3") },
    @{ Src = (Join-Path $repoRoot "notif/audio/universfield-new-notification-056-494256.mp3"); Dst = (Join-Path $rawDir "notif_chime_056.mp3") },
    @{ Src = (Join-Path $repoRoot "notif/audio/universfield-new-notification-060-494264.mp3"); Dst = (Join-Path $rawDir "notif_chime_060.mp3") },
    @{ Src = (Join-Path $repoRoot "notif/audio/universfield-new-notification-09-352705.mp3"); Dst = (Join-Path $rawDir "notif_chime_09.mp3") },
    @{ Src = (Join-Path $repoRoot "adhan/audio/subuh/adhan_subuh_afasy.mp3"); Dst = (Join-Path $rawDir "adhan_subuh_afasy.mp3") },
    @{ Src = (Join-Path $repoRoot "adhan/audio/reguler/adhan_reguler_hamathani.mp3"); Dst = (Join-Path $rawDir "adhan_reguler_hamathani.mp3") },
    @{ Src = (Join-Path $repoRoot "adhan/audio/manifest.json"); Dst = (Join-Path $assetAdhanDir "manifest.json") },
    @{ Src = (Join-Path $repoRoot "adhan/licenses/LICENSE_ADHAN.txt"); Dst = (Join-Path $assetAdhanDir "LICENSE_ADHAN.txt") }
)

foreach ($file in $files) {
    if (-not (Test-Path -LiteralPath $file.Src)) {
        throw "Aset sumber tidak ditemukan: $($file.Src)"
    }
    Copy-Item -LiteralPath $file.Src -Destination $file.Dst -Force
    Write-Host ("Copied {0} -> {1}" -f (Split-Path -Leaf $file.Src), $file.Dst.Substring($moduleMain.Length + 1))
}

$manifestPath = Join-Path $assetAdhanDir "manifest.json"
$manifest = Get-Content -LiteralPath $manifestPath -Raw | ConvertFrom-Json
foreach ($item in $manifest.items) {
    $dest = Join-Path $rawDir $item.fileName
    if (-not (Test-Path -LiteralPath $dest)) {
        throw "File hasil salin tidak ditemukan: $dest"
    }
    $size = (Get-Item -LiteralPath $dest).Length
    if ($size -ne [int64]$item.sizeBytes) {
        throw "Ukuran $($item.fileName) tidak cocok: $size != $($item.sizeBytes)"
    }
    $sha256 = (Get-FileHash -LiteralPath $dest -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($sha256 -ne $item.sha256.ToLowerInvariant()) {
        throw "SHA-256 $($item.fileName) tidak cocok: $sha256 != $($item.sha256)"
    }
    Write-Host ("Verified {0} ({1} bytes, sha256 {2})" -f $item.fileName, $size, $sha256)
}

Write-Host "Sinkronisasi aset prayer-audio selesai."
