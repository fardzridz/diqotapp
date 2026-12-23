param(
    [string]$BaseUrl = "https://raw.githubusercontent.com/fardzridz/diqotapp/main/content/alhan",
    [string]$ContentDir = ""
)

$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($ContentDir)) {
    $ContentDir = Join-Path $repoRoot "content\alhan"
}

$packPath = Join-Path $ContentDir "music-module.json"
$manifestPath = Join-Path $ContentDir "music-module-manifest.json"
if (-not (Test-Path -LiteralPath $packPath)) {
    throw "Paket modul tidak ditemukan: $packPath"
}

$content = Get-Content -LiteralPath $packPath -Raw -Encoding UTF8 | ConvertFrom-Json
if ($content.format -ne 1) { throw "format paket harus 1." }
if ([string]$content.moduleId -ne "music") { throw "moduleId paket harus 'music'." }
$version = [string]$content.version
if ([string]::IsNullOrWhiteSpace($version)) { throw "version paket kosong." }

$base = $BaseUrl.TrimEnd("/")
$hash = (Get-FileHash -LiteralPath $packPath -Algorithm SHA256).Hash.ToLowerInvariant()
$sizeBytes = (Get-Item -LiteralPath $packPath).Length

$manifest = [ordered]@{
    format    = 1
    version   = $version
    packUrl   = "$base/music-module.json"
    sha256    = $hash
    sizeBytes = $sizeBytes
}
$json = $manifest | ConvertTo-Json -Depth 4
[System.IO.File]::WriteAllText($manifestPath, $json + "`n", [System.Text.UTF8Encoding]::new($false))
Write-Host "Manifest Alhan dibuat: $manifestPath (versi $version, $sizeBytes byte)"
