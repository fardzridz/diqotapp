param(
    [ValidateSet("debug", "release")]
    [string]$Channel = "release",
    [string]$Apk
)
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
if (!$Apk) { $Apk = Join-Path $root "android/app/build/outputs/apk/$Channel/app-$Channel.apk" }
if (!(Test-Path -LiteralPath $Apk -PathType Leaf)) { throw "APK bertanda tangan belum tersedia di $Apk." }
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { "C:\AndroidSdk" }
$tools = Get-ChildItem -Path "$sdk/build-tools" -Directory |
    Where-Object { $_.Name -match '^\d+\.\d+\.\d+$' } |
    Sort-Object { [version]$_.Name } -Descending | Select-Object -First 1
if (!$tools) { throw "Android Build Tools tidak ditemukan." }
& (Join-Path $tools.FullName "apksigner.bat") verify --print-certs $Apk
if ($LASTEXITCODE) { throw "Tanda tangan APK tidak valid." }
$info = & (Join-Path $tools.FullName "aapt.exe") dump badging $Apk
if ($LASTEXITCODE -or $info[0] -notmatch "^package: name='id\.far\.diqot\.app' versionCode='(\d+)' versionName='(\d+\.\d+\.\d+(-beta\.\d+)?)'") {
    throw "Paket atau format versi tidak sesuai."
}
$code = $Matches[1]
$version = $Matches[2]
if ($version -match '-beta\.0$') { throw "APK simulasi tidak boleh diterbitkan." }
$debug = [bool]($info -match "^application-debuggable")
if ($debug -ne ($Channel -eq "debug")) { throw "Jenis APK berbeda dari saluran yang dipilih." }
$dir = Join-Path $root "android/app/build/updates/v$version"
New-Item -ItemType Directory -Force -Path $dir | Out-Null
$target = Join-Path $dir "diqot-$Channel-$code.apk"
Copy-Item -LiteralPath $Apk -Destination $target
Write-Output "APK $target"
Write-Output "Tag v$version"
Write-Output "Prarilis $($version.Contains('-beta.'))"
Write-Output "SHA-256 $((Get-FileHash -LiteralPath $target -Algorithm SHA256).Hash.ToLowerInvariant())"
