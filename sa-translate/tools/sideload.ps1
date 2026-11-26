# Copies a converted translation pack to a phone over USB.
# Usage: .\sideload.ps1 -Pack opus-ve-en -From C:\Users\tlhog\AndroidStudioProjects\model-convert\out\push\opus-ve-en
#
# Debug builds: copied straight into the app's private storage with run-as (shows as installed after a restart).
# Release builds: run-as isn't allowed, so files go flat into the app's import folder as "<pack>__<file>"
# and the app moves them in on its next start. (The app must have been opened once so the folder exists.)
param(
    [Parameter(Mandatory)] [string] $Pack,
    [Parameter(Mandatory)] [string] $From,
    [string] $AppId = "com.openvision.android"
)
$adb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
if (-not (Test-Path $adb)) { $adb = "adb" }
$files = Get-ChildItem $From -File
$tmp = "/data/local/tmp/sideload-$Pack"

& $adb shell "run-as $AppId true" 2>$null | Out-Null
if ($LASTEXITCODE -eq 0) {
    & $adb shell "mkdir -p $tmp"
    foreach ($f in $files) {
        & $adb push $f.FullName "$tmp/$($f.Name)"
        & $adb shell "chmod 644 $tmp/$($f.Name)"
    }
    & $adb shell "run-as $AppId mkdir -p files/translate/$Pack"
    foreach ($f in $files) { & $adb shell "run-as $AppId cp $tmp/$($f.Name) files/translate/$Pack/$($f.Name)" }
    & $adb shell "rm -rf $tmp"
    Write-Host "Done (debug build): restart OpenVision and the $Pack pack shows as installed."
} else {
    $inbox = "/sdcard/Android/data/$AppId/files/translate-import"
    foreach ($f in $files) { & $adb push $f.FullName "$inbox/${Pack}__$($f.Name)" }
    Write-Host "Done (release build): restart OpenVision and the $Pack pack installs on start."
}
