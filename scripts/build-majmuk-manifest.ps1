param(
    [string]$BaseUrl = "https://raw.githubusercontent.com/fardzridz/diqotapp/main/content/majmuk",
    [string]$MinAppVersion = "0.2.0",
    [string]$ContentDir = ""
)

$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($ContentDir)) {
    $ContentDir = Join-Path $repoRoot "content\majmuk"
}

$kindTitles = @{
    "sholawat"        = "Sholawat Lengkap"
    "kitab_maulid"    = "Kitab Maulid"
    "mahallul_qiyam"  = "Mahallul Qiyam"
    "rotib"           = "Rotib"
    "yasin_tahlil"    = "Yasin & Tahlil"
}

$manifestPath = Join-Path $ContentDir "manifest.json"
$base = $BaseUrl.TrimEnd("/")
$packs = @()
$latestUpdatedAt = ""

Get-ChildItem -LiteralPath $ContentDir -Filter "*.json" -File |
    Where-Object { $_.Name -ne "manifest.json" -and $_.Name -notlike "*.removed.json" } |
    Sort-Object Name |
    ForEach-Object {
        $file = $_
        $packId = [System.IO.Path]::GetFileNameWithoutExtension($file.Name)
        $content = Get-Content -LiteralPath $file.FullName -Raw -Encoding UTF8 | ConvertFrom-Json

        if ($content.schemaVersion -notin @(2, 3)) {
            throw "$($file.Name): schemaVersion harus 2 atau 3 (skema paket konten Majmuk)."
        }
        if ($content.schemaVersion -eq 3) {
            foreach ($reading in $content.readings) {
                if ($null -eq $reading.sections -or $reading.sections.Count -eq 0) {
                    throw "$($file.Name): bacaan '$($reading.id)' tidak memiliki sections."
                }
                foreach ($section in $reading.sections) {
                    if ($null -eq $section.bait -or $section.bait.Count -eq 0) {
                        throw "$($file.Name): bagian '$($section.title)' pada bacaan '$($reading.id)' tidak memiliki bait."
                    }
                    foreach ($bait in $section.bait) {
                        if ([string]::IsNullOrWhiteSpace([string]$bait.shadr)) {
                            throw "$($file.Name): bait nomor $($bait.number) pada bacaan '$($reading.id)' tidak memiliki shadr."
                        }
                    }
                }
            }
        }
        $packageId = [string]$content.packageId
        if ([string]::IsNullOrWhiteSpace($packageId)) { throw "$($file.Name): packageId kosong." }
        $version = [string]$content.packageVersion
        if ([string]::IsNullOrWhiteSpace($version)) { throw "$($file.Name): packageVersion kosong." }
        $updatedAt = [string]$content.updatedAt
        if ([string]::IsNullOrWhiteSpace($updatedAt)) { throw "$($file.Name): updatedAt kosong." }
        if ($updatedAt -gt $latestUpdatedAt) { $latestUpdatedAt = $updatedAt }

        if ($null -eq $content.readings -or $content.readings.Count -eq 0) {
            throw "$($file.Name): readings kosong (paket minimal berisi 1 bacaan)."
        }
        $kinds = @($content.readings | ForEach-Object { [string]$_.kind } | Sort-Object -Unique)
        if ($kinds.Count -ne 1) {
            throw "$($file.Name): semua bacaan dalam satu paket harus satu kind (ditemukan: $($kinds -join ', '))."
        }
        $kind = $kinds[0]
        if (-not $kindTitles.ContainsKey($kind)) {
            throw "$($file.Name): kind '$kind' tidak dikenal."
        }

        $removedIds = @()
        $removedPath = Join-Path $ContentDir "$packId.removed.json"
        if (Test-Path -LiteralPath $removedPath) {
            $parsedRemoved = Get-Content -LiteralPath $removedPath -Raw -Encoding UTF8 | ConvertFrom-Json
            $removedIds = @()
            foreach ($item in $parsedRemoved) { $removedIds += [string]$item }
            if ($removedIds.Count -eq 0) { $removedIds = @() }
        }

        $hash = (Get-FileHash -LiteralPath $file.FullName -Algorithm SHA256).Hash.ToLowerInvariant()
        $sizeBytes = (Get-Item -LiteralPath $file.FullName).Length

        $packs += [ordered]@{
            id             = $packId
            title          = $kindTitles[$kind]
            kind           = $kind
            version        = $version
            releasedAt     = $updatedAt
            minAppVersion  = $MinAppVersion
            packUrl        = "$base/$($file.Name)"
            sha256         = $hash
            sizeBytes      = $sizeBytes
            removedIds     = $removedIds
        }
    }

if ($packs.Count -eq 0) {
    throw "Tidak ada paket konten (*.json) di $ContentDir."
}

if ([string]::IsNullOrWhiteSpace($latestUpdatedAt)) {
    $latestUpdatedAt = (Get-Date).ToString("yyyy-MM-dd")
}

$manifest = [ordered]@{
    format    = 1
    module    = "majmuk"
    updatedAt = $latestUpdatedAt
    packs     = $packs
}

$json = $manifest | ConvertTo-Json -Depth 8
[System.IO.File]::WriteAllText($manifestPath, $json + "`n", [System.Text.UTF8Encoding]::new($false))
Write-Host "Manifest Majmuk dibuat: $manifestPath ($($packs.Count) paket, base $base)"
