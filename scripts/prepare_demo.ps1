# HanoiBus - Script chuan bi moi truong demo (Windows PowerShell 5.1)
# Cach dung:
#   .\scripts\prepare_demo.ps1              # Build + cai APK + reset du lieu + mo app
#   .\scripts\prepare_demo.ps1 -SkipBuild   # Bo qua buoc Gradle build (cai & reset nhanh)

param(
    [switch]$SkipBuild
)

$ErrorActionPreference = "Stop"
$PackageName = "com.hanoibus.app"
$MainActivity = "$PackageName/.MainActivity"
$ApkPath = ".\app\build\outputs\apk\debug\app-debug.apk"

Write-Host "=== HanoiBus Demo Preparation ===" -ForegroundColor Cyan

if (-not $SkipBuild) {
    Write-Host "[1/5] Dang build debug APK..." -ForegroundColor Yellow
    .\gradlew.bat assembleDebug
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Build that bai! Vui long kiem tra loi Gradle." -ForegroundColor Red
        exit $LASTEXITCODE
    }
} else {
    Write-Host "[1/5] Bo qua buoc build (--SkipBuild)." -ForegroundColor DarkGray
}

if (-not (Test-Path $ApkPath)) {
    Write-Host "Khong tim thay APK tai $ApkPath. Hay chay khong co -SkipBuild." -ForegroundColor Red
    exit 1
}

$adb = Get-Command adb -ErrorAction SilentlyContinue
if (-not $adb) {
    Write-Host "Khong tim thay 'adb' trong PATH. Vui long them Android SDK platform-tools vao PATH." -ForegroundColor Red
    exit 1
}

Write-Host "[2/5] Kiem tra thiet bi / Emulator ket noi..." -ForegroundColor Yellow
$devices = adb devices | Select-String -Pattern "\tdevice$"
if (-not $devices) {
    Write-Host "Chua co thiet bi hoac Emulator nao o trang thai 'device'. Hay khoi dong Emulator truoc." -ForegroundColor Red
    exit 1
}

Write-Host "[3/5] Dang cai dat APK ($ApkPath)..." -ForegroundColor Yellow
adb install -r $ApkPath
if ($LASTEXITCODE -ne 0) {
    Write-Host "Cai dat APK that bai." -ForegroundColor Red
    exit $LASTEXITCODE
}

Write-Host "[4/5] Reset du lieu app & cap quyen thong bao..." -ForegroundColor Yellow
adb shell pm clear $PackageName | Out-Null
adb shell pm grant $PackageName android.permission.POST_NOTIFICATIONS 2>$null

Write-Host "[5/5] Mo ung dung HanoiBus..." -ForegroundColor Yellow
adb shell am start -n $MainActivity | Out-Null

Write-Host ""
Write-Host "San sang demo! Tham khao kich ban tai: Plan\DEMO_SCRIPT.md" -ForegroundColor Green
