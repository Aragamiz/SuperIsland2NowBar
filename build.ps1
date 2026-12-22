param(
    [switch]$PhoneOnly,
    [switch]$WatchOnly,
    [switch]$ProbeOnly,
    [switch]$Install,
    [string]$PhoneSerial = "",
    [string]$WatchSerial = ""
)
$ErrorActionPreference = "Stop"
$Here = Split-Path -Parent $MyInvocation.MyCommand.Path
$ToolsCandidates = @(
    @(
        $env:SI2NB_TOOLS,
        $env:FLIPCLOCK_TOOLS,
        "G:\work\code\mixflip_tool\04_工具链\tools"
    ) | Where-Object { $_ -and (Test-Path $_) }
)
if ($ToolsCandidates.Count -eq 0) {
    throw "Android offline build tools not found. Set `$env:SI2NB_TOOLS (or `$env:FLIPCLOCK_TOOLS) to a folder containing javac, android-all.jar, framework-res.apk, build-tools/, and a keystore."
}
$Tools = (Resolve-Path $ToolsCandidates[0]).Path
$JdkBin = if (Test-Path "$Tools\bin\javac.exe") { "$Tools\bin" } else { "$Tools\jdk-17.0.2\bin" }
$KsFile = if ($env:SI2NB_KS) { $env:SI2NB_KS } else { Join-Path $Tools "flipclock.keystore" }
$KsPass = if ($env:SI2NB_KS_PASS) { $env:SI2NB_KS_PASS } else { "flipclock" }
$KeyAlias = if ($env:SI2NB_KEY_ALIAS) { $env:SI2NB_KEY_ALIAS } else { "flipclock" }
$KeyPass = if ($env:SI2NB_KEY_PASS) { $env:SI2NB_KEY_PASS } else { "flipclock" }

$OutDir = Join-Path $Here "build\out"
New-Item -ItemType Directory -Path $OutDir -Force | Out-Null

$GitCommit = ""
try {
    $GitCommit = (& git -C $Here rev-parse --short HEAD 2>$null | Select-Object -First 1)
    if ($GitCommit) { $GitCommit = $GitCommit.Trim() }
} catch {}
if (-not $GitCommit) { $GitCommit = "dev" }

function Build-Module {
    param(
        [string]$ModuleName,
        [string[]]$ExtraJars
    )
    $ModDir = Join-Path $Here $ModuleName
    $WorkDir = Join-Path $env:TEMP ("si2nb_stage_" + $ModuleName)
    if (Test-Path $WorkDir) { Remove-Item -Recurse -Force $WorkDir }
    New-Item -ItemType Directory -Path "$WorkDir\gen","$WorkDir\classes","$WorkDir\dex" -Force | Out-Null

    $OutApk = Join-Path $OutDir ("si2nb-" + ($ModuleName -replace '_', '-') + ".apk")
    try {
        Copy-Item "$ModDir\AndroidManifest.xml" "$WorkDir\AndroidManifest.xml" -Force
        Copy-Item -Recurse "$ModDir\src" "$WorkDir\src" -Force
        if (Test-Path "$ModDir\res") {
            Copy-Item -Recurse "$ModDir\res" "$WorkDir\res" -Force
        }
        Copy-Item "$Tools\framework-res.apk" "$WorkDir\framework-res.apk" -Force
        Copy-Item "$Tools\android-all.jar" "$WorkDir\android-all.jar" -Force
        Copy-Item $KsFile "$WorkDir\release.keystore" -Force

        Push-Location $WorkDir

        $LinkArgs = @("link", "-o", "base.apk", "-I", "framework-res.apk",
            "--manifest", "AndroidManifest.xml", "--java", "gen",
            "--min-sdk-version", "31", "--target-sdk-version", "34", "--auto-add-overlay")
        if (Test-Path "res") {
            & "$Tools\build-tools\aapt2.exe" compile --dir "res" -o "res.zip"
            if ($LASTEXITCODE -ne 0) { throw "$ModuleName aapt2 compile failed" }
            $LinkArgs += @("-R", "res.zip")
        }
        & "$Tools\build-tools\aapt2.exe" @LinkArgs
        if ($LASTEXITCODE -ne 0) { throw "$ModuleName aapt2 link failed" }

        $CpParts = @("android-all.jar")
        foreach ($j in $ExtraJars) { $CpParts += $j }
        $Cp = $CpParts -join ";"

        $MetaPkg = if ($ModuleName -eq "coloros_probe") { "probe" } else { $ModuleName }
        $MetaDir = Join-Path $WorkDir ("gen\io\github\aragamiz\superisland2nowbar\" + $MetaPkg)
        New-Item -ItemType Directory -Path $MetaDir -Force | Out-Null
        $MetaCode = @"
package io.github.aragamiz.superisland2nowbar.$MetaPkg;

public final class BuildMeta {
    public static final String GIT_COMMIT = "$GitCommit";
    private BuildMeta() {}
}
"@
        [System.IO.File]::WriteAllText((Join-Path $MetaDir "BuildMeta.java"), $MetaCode, (New-Object System.Text.UTF8Encoding($false)))

        $JavaFiles = (Get-ChildItem -Recurse -Filter *.java "src","gen").FullName
        & "$JdkBin\javac.exe" -encoding UTF-8 -source 11 -target 11 -nowarn `
            -cp $Cp -d "classes" $JavaFiles
        if ($LASTEXITCODE -ne 0) { throw "$ModuleName javac failed" }

        $ClassFiles = (Get-ChildItem -Recurse -Filter *.class "classes").FullName
        $D8Args = @("-cp", "$Tools\build-tools\lib\d8.jar", "com.android.tools.r8.D8",
            "--lib", "android-all.jar", "--min-api", "31", "--output", "dex") + $ClassFiles + $ExtraJars
        & "$JdkBin\java.exe" @D8Args
        if ($LASTEXITCODE -ne 0) { throw "$ModuleName d8 failed" }

        python -c "import zipfile, shutil; shutil.copy('base.apk', 'unsigned.apk'); z=zipfile.ZipFile('unsigned.apk', 'a', zipfile.ZIP_DEFLATED); z.write('dex/classes.dex', 'classes.dex'); z.close()"
        if ($LASTEXITCODE -ne 0) { throw "$ModuleName zip failed" }

        & "$Tools\build-tools\zipalign.exe" -p -f 4 "unsigned.apk" "aligned.apk"
        if ($LASTEXITCODE -ne 0) { throw "$ModuleName zipalign failed" }

        & "$JdkBin\java.exe" -jar "$Tools\build-tools\lib\apksigner.jar" sign `
            --ks "release.keystore" --ks-pass "pass:$KsPass" --key-pass "pass:$KeyPass" `
            --ks-key-alias $KeyAlias --out "signed.apk" "aligned.apk"
        if ($LASTEXITCODE -ne 0) { throw "$ModuleName apksigner failed" }

        Copy-Item "signed.apk" $OutApk -Force
        Write-Host "BUILD_OK [$ModuleName] $((Get-Item $OutApk).Length) bytes -> $OutApk"
    } finally {
        Pop-Location -ErrorAction SilentlyContinue
        Remove-Item -Recurse -Force $WorkDir -ErrorAction SilentlyContinue
    }
}

$BuildPhone = (-not $WatchOnly) -and (-not $ProbeOnly)
$BuildWatch = (-not $PhoneOnly) -and (-not $ProbeOnly)

if ($ProbeOnly) {
    Build-Module -ModuleName "coloros_probe" -ExtraJars @()
}
if ($BuildPhone) {
    Build-Module -ModuleName "phone" -ExtraJars @()
}
if ($BuildWatch) {
    $Libs = Join-Path $Here "libs"
    Build-Module -ModuleName "watch" -ExtraJars @(
        (Join-Path $Libs "wear-ongoing-1.0.0.jar"),
        (Join-Path $Libs "versionedparcelable-1.1.1.jar"),
        (Join-Path $Libs "collection-1.1.0.jar")
    )
}

if ($Install) {
    $Adb = if (Test-Path "G:\work\code\flip2_root\adb.exe") {
        "G:\work\code\flip2_root\adb.exe"
    } elseif (Test-Path "$Tools\adb\adb.exe") {
        "$Tools\adb\adb.exe"
    } else {
        "adb"
    }
    if ($BuildPhone) {
        if (-not $PhoneSerial) {
            Write-Host "SKIP phone install: pass -PhoneSerial <adb_serial> to install si2nb-phone.apk"
        } else {
            $P = "io.github.aragamiz.superisland2nowbar.phone"
            & $Adb -s $PhoneSerial install -r --no-incremental (Join-Path $OutDir "si2nb-phone.apk")
            & $Adb -s $PhoneSerial shell "pm grant --user 0 $P android.permission.BLUETOOTH_CONNECT; pm grant --user 0 $P android.permission.POST_NOTIFICATIONS; appops set --user 0 $P ACCESS_RESTRICTED_SETTINGS allow; cmd notification allow_listener $P/$P.SuperIslandListenerService 0; dumpsys deviceidle whitelist +$P"
        }
    }
    if ($BuildWatch) {
        if (-not $WatchSerial) {
            Write-Host "SKIP watch install: pass -WatchSerial <watch_ip:port> to install si2nb-watch.apk"
        } else {
            $W = "io.github.aragamiz.superisland2nowbar.watch"
            & $Adb connect $WatchSerial | Out-Null
            & $Adb -s $WatchSerial install -r --no-incremental (Join-Path $OutDir "si2nb-watch.apk")
            & $Adb -s $WatchSerial shell "pm grant $W android.permission.BLUETOOTH_CONNECT; pm grant $W android.permission.POST_NOTIFICATIONS; dumpsys deviceidle whitelist +$W"
        }
    }
}
