# Copies a converted translation pack to a phone over USB; the app imports it on its next start.
# Usage: .\sideload.ps1 -Pack opus-ve-en -From C:\Users\tlhog\AndroidStudioProjects\model-convert\out\push\opus-ve-en
param(
    [Parameter(Mandatory)] [string] $Pack,
    [Parameter(Mandatory)] [string] $From,
    [string] $AppId = "com.openvision.android"
)
$adb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
if (-not (Test-Path $adb)) { $adb = "adb" }
$target = "/sdcard/Android/data/$AppId/files/translate-import/$Pack"
& $adb shell mkdir -p $target
Get-ChildItem $From -File | ForEach-Object { & $adb push $_.FullName "$target/$($_.Name)" }
Write-Host "Done. Open OpenVision (or restart it): the $Pack pack installs on start."
