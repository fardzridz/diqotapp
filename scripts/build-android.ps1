$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$android = Join-Path $root "android"
$jdk = "C:\Program Files\Android\Android Studio\jbr"

if (Test-Path $jdk) {
    $env:JAVA_HOME = $jdk
    $env:Path = "$jdk\bin;$env:Path"
}

Push-Location $android
try {
    & .\gradlew.bat :app:assembleDebug --no-daemon
    if ($LASTEXITCODE -ne 0) {
        throw "Gradle build gagal (exit $LASTEXITCODE)."
    }
    Write-Host "APK: $android\app\build\outputs\apk\debug\app-debug.apk"
}
finally {
    Pop-Location
}
