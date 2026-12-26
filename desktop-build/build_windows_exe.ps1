param(
    [ValidateSet("apk", "check")]
    [string]$Target = "apk"
)

$ErrorActionPreference = "Stop"

Write-Host "=== Notechat PC Helper ===" -ForegroundColor Cyan

$javaCmd = Get-Command java -ErrorAction SilentlyContinue
if (-not $javaCmd) {
    Write-Host "JDK 17+ is not installed or not in PATH." -ForegroundColor Red
    Write-Host "Install Eclipse Temurin JDK 17+ and re-run this script."
    exit 1
}

$javaVersion = (& java -version 2>&1 | Select-Object -First 1)
Write-Host "Found Java: $javaVersion" -ForegroundColor Green

$repoRoot = Resolve-Path (Join-Path $PSScriptRoot "..")
Write-Host "Project root: $repoRoot"

if ($Target -eq "check") {
    Write-Host "Check complete. Run with '-Target apk' to build the debug APK for PC Android runtimes." -ForegroundColor Green
    exit 0
}

Push-Location $repoRoot
try {
    if (Test-Path ".\gradlew.bat") {
        Write-Host "Building Notechat APK (with Desktop mode enabled for wide windows)..." -ForegroundColor Cyan
        & .\gradlew.bat :app:assembleDebug
        $apkPath = Join-Path $repoRoot "app\build\outputs\apk\debug\app-debug.apk"
        if (Test-Path $apkPath) {
            Write-Host "APK ready: $apkPath" -ForegroundColor Green
            Write-Host "Install this APK in your Windows Android runtime/emulator (e.g., BlueStacks, LDPlayer, or Google Play Games Developer Emulator)."
        }
    } else {
        Write-Host "gradlew.bat not found in project root." -ForegroundColor Red
        exit 1
    }
} finally {
    Pop-Location
}
