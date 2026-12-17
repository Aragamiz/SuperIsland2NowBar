param(
    [string]$PhoneSerial = "",
    [string]$WatchSerial = "",
    [string]$PhoneBtMac = "",
    [string]$ApkDir = "",
    [string]$Adb = "adb"
)
$ErrorActionPreference = "Continue"
$Here = Split-Path -Parent $MyInvocation.MyCommand.Path
$RepoRoot = Split-Path -Parent $Here
if (-not $ApkDir) {
    $DefaultBuildOut = Join-Path $RepoRoot "build\out"
    $ApkDir = if (Test-Path $DefaultBuildOut) { $DefaultBuildOut } else { $Here }
}
$PhoneApk = Join-Path $ApkDir "si2nb-phone.apk"
$WatchApk = Join-Path $ApkDir "si2nb-watch.apk"
$P = "io.github.aragamiz.superisland2nowbar.phone"
$W = "io.github.aragamiz.superisland2nowbar.watch"

if ($PhoneSerial) {
    Write-Host "=== [1/2] Configuring Phone ($PhoneSerial) ==="
    & $Adb -s $PhoneSerial install -r --no-incremental $PhoneApk
    if ($LASTEXITCODE -ne 0) {
        Write-Host "USB install blocked by HyperOS, pushing to /sdcard/Download/si2nb-phone.apk ..."
        & $Adb -s $PhoneSerial push $PhoneApk /sdcard/Download/si2nb-phone.apk
        Write-Host "Please install si2nb-phone.apk manually from Download folder, then re-run this script to grant permissions."
    } else {
        & $Adb -s $PhoneSerial shell "pm grant --user 0 $P android.permission.BLUETOOTH_CONNECT; pm grant --user 0 $P android.permission.POST_NOTIFICATIONS; appops set --user 0 $P ACCESS_RESTRICTED_SETTINGS allow; appops set --user 0 $P POST_PROMOTED_NOTIFICATIONS allow; cmd notification allow_listener $P/$P.SuperIslandListenerService; dumpsys deviceidle whitelist +$P"
        Write-Host "Phone grants applied! Remember to set Battery -> Unrestricted + Autostart in HyperOS settings."
    }
}

if ($WatchSerial) {
    Write-Host "=== [2/2] Configuring Watch ($WatchSerial) ==="
    & $Adb connect $WatchSerial | Out-Null
    & $Adb -s $WatchSerial install -r --no-incremental $WatchApk
    & $Adb -s $WatchSerial shell "pm grant $W android.permission.BLUETOOTH_CONNECT; pm grant $W android.permission.POST_NOTIFICATIONS; dumpsys deviceidle whitelist +$W"
    if ($PhoneBtMac) {
        & $Adb -s $WatchSerial shell "cmd companiondevice associate 0 $W $PhoneBtMac; dumpsys deviceidle whitelist +$W"
    } else {
        Write-Host "TIP: Pass -PhoneBtMac xx:xx:xx:xx:xx:xx to enable zero-notification CDM keepalive."
    }
    & $Adb -s $WatchSerial shell "am broadcast -a $W.START_LINK -n $W/.DebugReceiver -f 0x20"
    Write-Host "Watch configured! Remember to switch SI2NowBar to Icon + Text in Watch Now Bar settings."
}

if (-not $PhoneSerial -and -not $WatchSerial) {
    Write-Host "Usage:"
    Write-Host "  .\scripts\setup_adb.ps1 -PhoneSerial <phone_adb_id> -WatchSerial <watch_ip:port> -PhoneBtMac <phone_bt_mac> [-ApkDir build\out]"
}
