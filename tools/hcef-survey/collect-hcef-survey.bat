@echo off
setlocal
set "KM_SELF=%~f0"
set "KM_SCRIPT_DIR=%~dp0"
title KonamikU - Non-APAC HCE-F Device Survey
powershell -NoProfile -ExecutionPolicy Bypass -Command "$m = '###' + 'POWERSHELL_BELOW###'; & ([ScriptBlock]::Create(((Get-Content -LiteralPath $env:KM_SELF -Encoding UTF8 -Raw) -split $m, 2)[1]))"
set "RC=%ERRORLEVEL%"
echo.
pause
exit /b %RC%
###POWERSHELL_BELOW###
$ErrorActionPreference = 'Continue'
$ProgressPreference = 'SilentlyContinue'

$ScriptVersion = '1.0.0'
$ScriptDir = $env:KM_SCRIPT_DIR.TrimEnd('\')
$Utf8NoBom = [System.Text.UTF8Encoding]::new($false)
$WorkDir = $null
$Serial = $null

Write-Host '============================================================'
Write-Host "  KonamikU - Non-APAC HCE-F Device Survey (v$ScriptVersion)"
Write-Host '============================================================'
Write-Host ''
Write-Host '  - Strictly READ-ONLY on your Android device (zero files written).'
Write-Host '  - Every step asks for your confirmation before running.'
Write-Host '  - Supports both Rootless and Root (su) inspection modes.'
Write-Host ''

function Ask-YesNo {
    param(
        [string]$Prompt,
        [ValidateSet('Y', 'N')][string]$Default = 'Y'
    )
    $suffix = if ($Default -eq 'Y') { '[Y/n]' } else { '[y/N]' }
    while ($true) {
        $ans = Read-Host "$Prompt $suffix"
        if ($null -eq $ans) { return $false }
        $ans = $ans.Trim()
        if ($ans -eq '') { return ($Default -eq 'Y') }
        switch -Regex ($ans) {
            '^(y|yes)$' { return $true }
            '^(n|no)$'  { return $false }
            default     { Write-Host '  Please answer y or n.' }
        }
    }
}

function Abort-Survey {
    Write-Host ''
    Write-Host 'Cancelled by user. Nothing was modified on your phone.'
    if ($WorkDir -and (Test-Path $WorkDir)) {
        Remove-Item -Recurse -Force $WorkDir -ErrorAction SilentlyContinue
    }
    exit 0
}

function Invoke-AdbRaw {
    param([string[]]$AdbArgs)
    $all = @()
    if ($Serial) { $all += @('-s', $Serial) }
    $all += $AdbArgs
    $res = & $script:AdbPath @all 2>$null
    if ($null -eq $res) { return '' }
    return (($res -join "`n") -replace "`r", '')
}

function Redact-Text {
    param([string]$Text)
    if ([string]::IsNullOrEmpty($Text)) { return $Text }
    $t = $Text
    if ($Serial) {
        $t = $t.Replace($Serial, '<REDACTED_SERIAL>')
    }
    $t = [regex]::Replace($t, '(?i)(nfcid2|idm)(\s*[:=(]\s*)([0-9a-f]{4})[0-9a-f]{8}([0-9a-f]{4})\b', '$1$2$3********$4')
    $t = [regex]::Replace($t, '(?i)\b([0-9a-f]{4}/)([0-9a-f]{4})[0-9a-f]{8}([0-9a-f]{4})\b', '$1$2********$3')
    $t = [regex]::Replace($t, '(?i)\b([0-9a-f]{4})[0-9a-f]{8}([0-9a-f]{4})(/ComponentInfo)', '$1********$2$3')
    $t = [regex]::Replace($t, '(?i)(spad0\s*[:=(]\s*)[0-9a-f]{32}\b', '$1<REDACTED_SPAD0>')
    $t = [regex]::Replace($t, '(?i)(cplc[^:=\r\n]*[:=]\s*)[0-9a-f ]{16,}', '$1<REDACTED_CPLC>')
    $t = [regex]::Replace($t, '(?i)(chip_?uid|die_?id|serialno|iccid|imei|meid|imsi)(\s*[:=]\s*)[A-Za-z0-9:_-]{6,}', '$1$2<REDACTED_ID>')
    $t = [regex]::Replace($t, '(?i)(mac|bssid)(\s*[:=]\s*)([0-9a-f]{2}[:-]){5}[0-9a-f]{2}\b', '$1$2<REDACTED_MAC>')
    $t = [regex]::Replace($t, '[A-Za-z0-9._%+-]+@[A-Za-z][A-Za-z0-9.-]*\.[A-Za-z]{2,}(?!\.so\b)', '<REDACTED_EMAIL>')
    $t = [regex]::Replace($t, '\b[0-9A-Fa-f]{32}\b', '<REDACTED_HEX32>')
    return $t
}

# ------------------------------------------------------------
# Step 1: Locate ADB and connect to target device
# ------------------------------------------------------------
Write-Host '[Step 1/5] ADB Check & Device Selection'
Write-Host "  About to locate 'adb.exe' on this computer, start the local ADB server,"
Write-Host '  and scan for connected Android devices.'
if (-not (Ask-YesNo '  Proceed with Step 1?' 'Y')) { Abort-Survey }

$script:AdbPath = $null
$localAdb = Join-Path $ScriptDir 'adb.exe'
$ptAdb = Join-Path $ScriptDir 'platform-tools\adb.exe'
if (Test-Path $localAdb) {
    $script:AdbPath = $localAdb
} elseif (Test-Path $ptAdb) {
    $script:AdbPath = $ptAdb
} else {
    $cmd = Get-Command adb -ErrorAction SilentlyContinue
    if ($cmd) { $script:AdbPath = $cmd.Source }
}

if (-not $script:AdbPath) {
    Write-Host ''
    Write-Host '[ERROR] ADB was not found on this computer.'
    Write-Host ''
    Write-Host 'How to fix:'
    Write-Host '  1. Download Android SDK Platform-Tools from:'
    Write-Host '     https://developer.android.com/tools/releases/platform-tools'
    Write-Host '  2. Extract the ZIP file.'
    Write-Host '  3. Copy this script into the extracted "platform-tools" folder'
    Write-Host '     (next to adb.exe), then double-click it again.'
    exit 1
}

Write-Host "  Found ADB: $($script:AdbPath)"
& $script:AdbPath start-server 2>$null | Out-Null

Write-Host '  Waiting for an authorized Android device...'
$lastHint = ''
while (-not $Serial) {
    $ready = [System.Collections.Generic.List[string]]::new()
    $unauth = 0
    $offline = 0

    $lines = & $script:AdbPath devices 2>$null
    foreach ($line in $lines) {
        if ($line -match '^(\S+)\s+(device|unauthorized|offline)\b') {
            switch ($Matches[2]) {
                'device'       { $ready.Add($Matches[1]) }
                'unauthorized' { $unauth++ }
                'offline'      { $offline++ }
            }
        }
    }

    if ($ready.Count -eq 1) {
        $Serial = $ready[0]
        break
    } elseif ($ready.Count -gt 1) {
        Write-Host ''
        Write-Host '  Multiple Android devices detected:'
        for ($i = 0; $i -lt $ready.Count; $i++) {
            $d = $ready[$i]
            $m = ((& $script:AdbPath -s $d shell getprop ro.product.model 2>$null) -join '') -replace "`r", ''
            Write-Host "    [$($i + 1)] $d  ($m)"
        }
        Write-Host ''
        $choice = Read-Host "  Enter device number (1-$($ready.Count)), or 'q' to quit"
        if ($choice -match '^(q|quit)$') { Abort-Survey }
        if ($choice -match '^\d+$') {
            $idx = [int]$choice
            if ($idx -ge 1 -and $idx -le $ready.Count) {
                $Serial = $ready[$idx - 1]
                break
            }
        }
        Write-Host '  Invalid selection. Please try again.'
        continue
    }

    if ($unauth -gt 0) {
        if ($lastHint -ne 'unauth') {
            Write-Host '  [WAIT] Device found, but USB debugging is not authorized yet.'
            Write-Host "         Look at your phone screen, check 'Always allow', and tap 'Allow'."
            $lastHint = 'unauth'
        }
    } elseif ($offline -gt 0) {
        if ($lastHint -ne 'offline') {
            Write-Host '  [WAIT] Device is offline. Replug the USB cable or toggle USB Debugging.'
            $lastHint = 'offline'
        }
    } else {
        if ($lastHint -ne 'none') {
            Write-Host '  [WAIT] No device detected yet.'
            Write-Host '         - Connect your phone with a data-capable USB cable.'
            Write-Host '         - Enable Settings > Developer options > USB debugging.'
            Write-Host '         Waiting... (Press Ctrl+C to cancel)'
            $lastHint = 'none'
        }
    }
    Start-Sleep -Seconds 2
}

$DevMfr     = (Invoke-AdbRaw @('shell', 'getprop', 'ro.product.manufacturer')).Trim()
$DevBrand   = (Invoke-AdbRaw @('shell', 'getprop', 'ro.product.brand')).Trim()
$DevModel   = (Invoke-AdbRaw @('shell', 'getprop', 'ro.product.model')).Trim()
$DevDevice  = (Invoke-AdbRaw @('shell', 'getprop', 'ro.product.device')).Trim()
$DevAndroid = (Invoke-AdbRaw @('shell', 'getprop', 'ro.build.version.release')).Trim()
$DevSdk     = (Invoke-AdbRaw @('shell', 'getprop', 'ro.build.version.sdk')).Trim()

Write-Host "  Target device: $DevMfr $DevModel ($DevDevice, Android $DevAndroid / SDK $DevSdk)"
if (-not (Ask-YesNo '  Confirm starting read-only NFC survey on this device?' 'Y')) { Abort-Survey }

$Ts = Get-Date -Format 'yyyyMMdd-HHmmss'
$OutName = "konamiku-hcef-survey-$Ts"
$WorkDir = Join-Path $ScriptDir $OutName
$ConfDir = Join-Path $WorkDir 'nfc_configs'
$ZipPath = Join-Path $ScriptDir "$OutName.zip"
New-Item -ItemType Directory -Path $ConfDir -Force | Out-Null

# ------------------------------------------------------------
# Step 2: Read-only baseline info, permissions XML, and .conf files
# ------------------------------------------------------------
Write-Host ''
Write-Host '[Step 2/5] Read-Only Static NFC Inspection'
Write-Host '  About to read (without writing anything to your phone):'
Write-Host "    1. Whitelisted device/ROM/region SKU properties & 'pm list features | grep nfc'"
Write-Host '    2. Running NFC processes, HAL services, and NFC system package versions'
Write-Host '    3. NFC/FeliCa/MIFARE permission XML files under /system, /product, /vendor, /odm'
Write-Host '    4. Readable libnfc*.conf / *nfc*.conf / felica* files under /vendor, /odm, /system'
if (-not (Ask-YesNo '  Run Step 2 read-only inspection?' 'Y')) { Abort-Survey }

$whitelistProps = @(
    'ro.product.manufacturer', 'ro.product.brand', 'ro.product.model', 'ro.product.name', 'ro.product.device',
    'ro.product.vendor.manufacturer', 'ro.product.vendor.brand', 'ro.product.vendor.model', 'ro.product.vendor.device',
    'ro.boot.hwc', 'ro.boot.hwversion', 'ro.boot.hardware.sku', 'ro.boot.product.hardware.sku', 'ro.boot.product.vendor.sku',
    'ro.boot.em.model', 'ro.build.version.release', 'ro.build.version.sdk', 'ro.build.version.security_patch',
    'ro.build.version.incremental', 'ro.build.display.id', 'ro.build.fingerprint', 'ro.product.cpu.abi',
    'ro.miui.ui.version.name', 'ro.miui.region', 'ro.oplus.version.base', 'ro.vendor.oplus.regionmark',
    'ro.csc.sales_code', 'ro.csc.country_code', 'ro.csc.countryiso_code',
    'ro.vendor.nfc.feature', 'ro.vendor.nfc.chip', 'ro.hardware.nfc', 'ro.hardware.nfc_nci', 'persist.sys.nfc.chip_name'
)

$devInfo = [System.Collections.Generic.List[string]]::new()
$devInfo.Add('=== KonamikU Non-APAC HCE-F Survey: Device Info ===')
$devInfo.Add("Script Version: $ScriptVersion")
$devInfo.Add('Host OS: Windows')
$devInfo.Add("Captured: $Ts")
$devInfo.Add('')
$devInfo.Add('--- Whitelisted Device & Region SKU Properties ---')
foreach ($p in $whitelistProps) {
    $v = (Invoke-AdbRaw @('shell', 'getprop', $p)).Trim()
    $devInfo.Add("$p=$v")
}
$devInfo.Add('')
$devInfo.Add('--- NFC Related Properties (Filtered, Non-Identifier) ---')
$nfcProps = Invoke-AdbRaw @('shell', "getprop 2>/dev/null | grep -iE 'nfc|felica|hce|t3t|cuptsm|ese|uicc' | grep -ivE 'serial|imei|meid|imsi|iccid|mac|bssid|ssid|phone|account|token'")
if ($nfcProps) { $devInfo.Add($nfcProps) }
$devInfo.Add('')
$devInfo.Add('--- NFC Hardware Features (pm list features) ---')
$features = Invoke-AdbRaw @('shell', "pm list features 2>/dev/null | grep -iE 'nfc|felica|mifare|ese|oma'")
if ($features) { $devInfo.Add($features) }
[System.IO.File]::WriteAllLines((Join-Path $WorkDir 'device_info.txt'), $devInfo, $Utf8NoBom)

$halInfo = [System.Collections.Generic.List[string]]::new()
$halInfo.Add('=== Running NFC Processes & HAL Services ===')
$halInfo.Add('')
$halInfo.Add('--- ps -A (NFC / FeliCa / SE) ---')
$halInfo.Add((Invoke-AdbRaw @('shell', "ps -A 2>/dev/null | grep -iE 'nfc|felica|secure_element|st21|nxp|brcm|secnfc'")))
$halInfo.Add('')
$halInfo.Add('--- dumpsys -l (NFC / SE services) ---')
$halInfo.Add((Invoke-AdbRaw @('shell', "dumpsys -l 2>/dev/null | grep -iE 'nfc|felica|secure_element'")))
$halInfo.Add('')
$halInfo.Add('--- HAL Binaries in /vendor/bin/hw & /odm/bin/hw ---')
$halInfo.Add((Invoke-AdbRaw @('shell', 'ls -la /vendor/bin/hw/*nfc* /odm/bin/hw/*nfc* /system/bin/*nfc* 2>/dev/null')))
$halInfo.Add('')
$halInfo.Add('--- System NFC Packages ---')
foreach ($pkg in @('com.android.nfc', 'com.google.android.nfc', 'com.miui.nfc', 'com.samsung.android.nfc', 'com.oplus.nfc', 'com.android.se', 'org.cf0x.konamiku')) {
    $pkgOut = Invoke-AdbRaw @('shell', "dumpsys package $pkg 2>/dev/null | grep -iE 'Package \[|versionName|versionCode|codePath=|resourcePath='")
    if ($pkgOut.Trim()) {
        $halInfo.Add("[$pkg]")
        $halInfo.Add($pkgOut)
    }
}
[System.IO.File]::WriteAllLines((Join-Path $WorkDir 'nfc_hal_and_pkgs.txt'), $halInfo, $Utf8NoBom)

$permRaw = Invoke-AdbRaw @('shell', 'for d in /system/etc/permissions /product/etc /system_ext/etc /vendor/etc /odm; do [ -d \"$d\" ] && find \"$d\" -maxdepth 5 -type f -name \"*.xml\" 2>/dev/null; done | grep -iE \"nfc|felica|mifare|ese|hce|t3t\" | sort -u')
$skuHcefRaw = Invoke-AdbRaw @('shell', 'for d in /odm /vendor /product; do [ -d \"$d\" ] && find \"$d\" -maxdepth 5 \( -iname \"*hcef*\" -o -iname \"sku_*\" \) 2>/dev/null; done | sort -u')
$permLines = [System.Collections.Generic.List[string]]::new()
$permLines.Add('=== NFC Permission XML Files ===')
$permLines.Add('')
$permLines.Add('--- SKU Directories & *hcef* Paths (/odm, /vendor, /product) ---')
if ([string]::IsNullOrWhiteSpace($skuHcefRaw)) {
    $permLines.Add('(none found or not readable without root)')
} else {
    $permLines.Add($skuHcefRaw)
}
$permPaths = @($permRaw -split "`n" | Where-Object { $_.Trim() -ne '' })
if ($permPaths.Count -eq 0) {
    $permLines.Add('')
    $permLines.Add('(no matching permission XML files found or not readable without root)')
} else {
    foreach ($pf in $permPaths) {
        $permLines.Add('')
        $permLines.Add("=== FILE: $pf ===")
        $content = Invoke-AdbRaw @('shell', "cat \`"$pf\`" 2>/dev/null || echo '(unreadable without root)'")
        $permLines.Add($content)
    }
}
[System.IO.File]::WriteAllLines((Join-Path $WorkDir 'nfc_permissions.txt'), $permLines, $Utf8NoBom)

$confRaw = Invoke-AdbRaw @('shell', 'for d in /system/etc /product/etc /vendor/etc /odm /vendor/nfc; do [ -d \"$d\" ] && find \"$d\" -maxdepth 5 -type f 2>/dev/null; done | grep -iE \"(libnfc|nfc|felica|t3t|st21|nxp|secnfc|brcm|tms).*(\.conf|\.cfg)$\" | sort -u')
$confPaths = @($confRaw -split "`n" | Where-Object { $_.Trim() -ne '' })
$manifestLines = [System.Collections.Generic.List[string]]::new()
$manifestLines.Add('# Mapping of saved config files to on-device paths')

if ($confPaths.Count -eq 0) {
    $manifestLines.Add('(no matching config files found via standard adb)')
} else {
    foreach ($cf in $confPaths) {
        $safeName = $cf.TrimStart('/') -replace '/', '_'
        $dest = Join-Path $ConfDir $safeName
        $readable = Invoke-AdbRaw @('shell', "[ -r \`"$cf\`" ] && echo YES || echo NO")
        if ($readable.Trim() -eq 'YES') {
            $cContent = Invoke-AdbRaw @('shell', "cat \`"$cf\`" 2>/dev/null")
            [System.IO.File]::WriteAllText($dest, $cContent, $Utf8NoBom)
            $manifestLines.Add("READ_OK (adb): $cf -> $safeName")
        } else {
            $manifestLines.Add("UNREADABLE (adb): $cf")
        }
    }
}
[System.IO.File]::WriteAllLines((Join-Path $ConfDir '_manifest.txt'), $manifestLines, $Utf8NoBom)

Write-Host '  Step 2 completed.'

# ------------------------------------------------------------
# Step 3: Optional Root (su) Consent & Read-Only Inspection
# ------------------------------------------------------------
Write-Host ''
Write-Host '[Step 3/5] Optional Root (su) Inspection'
Write-Host '  Would you like to allow this script to invoke Root (su)?'
Write-Host '    - Root mode asks your permission on-phone for Shell (com.android.shell),'
Write-Host '      reads restricted /vendor or /odm NFC configs, /dev/*nfc* nodes,'
Write-Host '      firmware filenames, HAL /proc/<pid>/maps, device-tree, and NFC dmesg,'
Write-Host '      and can optionally restart NFC in memory to capture cold-start logs.'
Write-Host "    - Rootless mode skips 'su' completely (still strictly read-only)."
Write-Host ''

$RootGranted = $false
$Mode = 'rootless'

if (Ask-YesNo '  Do you want to allow this script to use Root (su)?' 'N') {
    Write-Host ''
    Write-Host "  Please watch your phone screen and tap 'Grant' / 'Allow' if"
    Write-Host '  Magisk, KernelSU, or APatch asks for Superuser access for Shell.'
    Read-Host '  Press ENTER when you are ready to test Root (su) access' | Out-Null

    $suCheck = Invoke-AdbRaw @('shell', 'su -c id 2>/dev/null')
    if ($suCheck -match 'uid=0') {
        $RootGranted = $true
        $Mode = 'root'
        Write-Host '  [OK] Root (su) granted.'
    } else {
        Write-Host '  [INFO] Root (su) was unavailable or denied.'
        if (-not (Ask-YesNo '  Continue in Rootless mode instead?' 'Y')) { Abort-Survey }
    }
} else {
    Write-Host '  [INFO] Continuing in Rootless mode (no su calls).'
}

if ($RootGranted) {
    Write-Host ''
    Write-Host '  About to run read-only Root queries:'
    Write-Host '    - Check restricted permission XMLs & .conf files under /vendor & /odm'
    Write-Host '    - List /dev/*nfc* nodes and NFC firmware/library filenames'
    Write-Host '    - Read NFC HAL /proc/<pid>/maps, device-tree NFC compatible, and NFC dmesg'
    if (Ask-YesNo '  Run Root read-only inspection now?' 'Y') {
        $rootSkuHcef = Invoke-AdbRaw @('shell', 'su -c ''for d in /odm /vendor /product; do [ -d \"$d\" ] && find \"$d\" -maxdepth 5 \( -iname \"*hcef*\" -o -iname \"sku_*\" \) 2>/dev/null; done | sort -u''')
        if (-not [string]::IsNullOrWhiteSpace($rootSkuHcef)) {
            [System.IO.File]::AppendAllLines((Join-Path $WorkDir 'nfc_permissions.txt'), [string[]]@('', '--- Root SKU Directories & *hcef* Paths (/odm, /vendor, /product) ---', $rootSkuHcef), $Utf8NoBom)
        }

        $rootPermRaw = Invoke-AdbRaw @('shell', 'su -c ''for d in /system/etc/permissions /product/etc /system_ext/etc /vendor/etc /odm; do [ -d \"$d\" ] && find \"$d\" -maxdepth 5 -type f -name \"*.xml\" 2>/dev/null; done | grep -iE \"nfc|felica|mifare|ese|hce|t3t\" | sort -u''')
        $rootPermPaths = @($rootPermRaw -split "`n" | Where-Object { $_.Trim() -ne '' })
        if ($rootPermPaths.Count -gt 0) {
            $extraPerms = [System.Collections.Generic.List[string]]::new()
            $extraPerms.Add('')
            $extraPerms.Add('=== Root Permission XML Re-Check ===')
            foreach ($pf in $rootPermPaths) {
                $extraPerms.Add('')
                $extraPerms.Add("=== FILE (su): $pf ===")
                $extraPerms.Add((Invoke-AdbRaw @('shell', "su -c 'cat \`"$pf\`" 2>/dev/null'")))
            }
            [System.IO.File]::AppendAllLines((Join-Path $WorkDir 'nfc_permissions.txt'), $extraPerms, $Utf8NoBom)
        }

        $rootConfRaw = Invoke-AdbRaw @('shell', 'su -c ''for d in /system/etc /product/etc /vendor/etc /odm /vendor/nfc; do [ -d \"$d\" ] && find \"$d\" -maxdepth 5 -type f 2>/dev/null; done | grep -iE \"(libnfc|nfc|felica|t3t|st21|nxp|secnfc|brcm|tms).*(\.conf|\.cfg)$\" | sort -u''')
        $rootConfPaths = @($rootConfRaw -split "`n" | Where-Object { $_.Trim() -ne '' })
        $extraManifest = [System.Collections.Generic.List[string]]::new()
        foreach ($cf in $rootConfPaths) {
            $safeName = $cf.TrimStart('/') -replace '/', '_'
            $dest = Join-Path $ConfDir $safeName
            if (-not (Test-Path $dest) -or (Get-Item $dest).Length -eq 0) {
                $cContent = Invoke-AdbRaw @('shell', "su -c 'cat \`"$cf\`" 2>/dev/null'")
                if ($cContent.Trim()) {
                    [System.IO.File]::WriteAllText($dest, $cContent, $Utf8NoBom)
                    $extraManifest.Add("READ_OK (su): $cf -> $safeName")
                } else {
                    $extraManifest.Add("UNREADABLE (su): $cf")
                }
            }
        }
        if ($extraManifest.Count -gt 0) {
            [System.IO.File]::AppendAllLines((Join-Path $ConfDir '_manifest.txt'), $extraManifest, $Utf8NoBom)
        }

        $rootInspect = [System.Collections.Generic.List[string]]::new()
        $rootInspect.Add('=== KonamikU Non-APAC HCE-F Survey: Root Read-Only Inspection ===')
        $rootInspect.Add('')
        $rootInspect.Add('--- /dev NFC & NCI Nodes ---')
        $rootInspect.Add((Invoke-AdbRaw @('shell', 'su -c ''ls -la /dev/*nfc* /dev/*nci* /dev/pn5* /dev/sn1* /dev/sn2* /dev/st21* /dev/st54* /dev/sec-nfc /dev/bcm2079x* /dev/tms_nfc 2>/dev/null''')))
        $rootInspect.Add('')
        $rootInspect.Add('--- Firmware & Vendor Library Filenames ---')
        $rootInspect.Add((Invoke-AdbRaw @('shell', 'su -c ''for d in /vendor/firmware /odm/firmware /vendor/lib64 /vendor/lib /odm/lib64 /odm/lib; do [ -d \"$d\" ] && find \"$d\" -maxdepth 3 2>/dev/null; done | grep -iE \"nfc|felica|pn5|sn1|sn2|st21|st54|secnfc|brcm|tms|thn31\" | sort -u''')))
        $rootInspect.Add('')
        $rootInspect.Add('--- NFC & HAL Process /proc/<pid>/maps (NFC libs/fw only) ---')
        $rootInspect.Add((Invoke-AdbRaw @('shell', 'su -c ''for p in $(ps -A 2>/dev/null | grep -iE \"nfc|felica\" | sed \"s/^[[:space:]]*//\" | tr -s \" \" | cut -d\" \" -f2); do echo \"=== PID $p ===\"; cat /proc/$p/cmdline 2>/dev/null | tr \"\0\" \" \"; echo \"\"; grep -iE \"nfc|pn5|sn1|sn2|st21|st54|sec|brcm|felica|tms|thn31\" /proc/$p/maps 2>/dev/null; done''')))
        $rootInspect.Add('')
        $rootInspect.Add('--- Device Tree NFC Nodes ---')
        $rootInspect.Add((Invoke-AdbRaw @('shell', 'su -c ''find /proc/device-tree /sys/firmware/devicetree/base -maxdepth 4 -iname \"*nfc*\" 2>/dev/null | while read n; do echo \"=== $n ===\"; [ -f \"$n/compatible\" ] && tr \"\0\" \" \" < \"$n/compatible\"; echo \"\"; [ -f \"$n/status\" ] && tr \"\0\" \" \" < \"$n/status\"; echo \"\"; done''')))
        $rootInspect.Add('')
        $rootInspect.Add('--- Kernel dmesg (NFC lines, last 150) ---')
        $rootInspect.Add((Invoke-AdbRaw @('shell', 'su -c ''dmesg 2>/dev/null | grep -iE \"nfc|pn5|sn1|sn2|st21|st54|sec-nfc|nq-nci|nxp-nci|tms|thn31|felica\" | tail -n 150''')))
        [System.IO.File]::WriteAllLines((Join-Path $WorkDir 'root_inspect.txt'), $rootInspect, $Utf8NoBom)
        Write-Host '  Root read-only inspection completed.'
    } else {
        Write-Host '  [INFO] Skipped Root deep inspection.'
    }
}

# ------------------------------------------------------------
# Step 4: Cold-Start NFC Initialization Logcat & Dumpsys
# ------------------------------------------------------------
Write-Host ''
Write-Host '[Step 4/5] Capture NFC Cold-Start Initialization Logs'
Write-Host '  To capture NFCC startup parameters (CORE_INIT_RSP, LF_T3T_MAX, loaded .conf),'
Write-Host '  we should clear the old logcat buffer and re-initialize NFC once.'
Write-Host ''

if (Ask-YesNo "  Clear the old logcat ring buffer now ('adb logcat -c')?" 'Y') {
    & $script:AdbPath -s $Serial logcat -c 2>$null | Out-Null
    Write-Host '  Logcat buffer cleared.'
} else {
    Write-Host '  [INFO] Keeping existing logcat buffer.'
}

$didRootRestart = $false
if ($RootGranted) {
    Write-Host ''
    Write-Host '  You can either:'
    Write-Host '    [y] Let this script temporarily restart the NFC service via Root (in-memory only,'
    Write-Host '        zero file writes) so both HAL and com.android.nfc log a full cold start.'
    Write-Host '    [N] Toggle NFC OFF and ON manually in Quick Settings instead.'
    if (Ask-YesNo '  Allow temporary in-memory NFC service restart via Root?' 'N') {
        Write-Host '  Restarting NFC service (disable -> respawn HAL/NfcService -> enable)...'
        Invoke-AdbRaw @('shell', 'su -c ''svc nfc disable >/dev/null 2>&1 || true; sleep 2; for p in $(ps -A 2>/dev/null | grep -iE \"android\.hardware\.nfc|vendor\..*nfc|com\.android\.nfc|com\.google\.android\.nfc|com\.miui\.nfc\" | sed \"s/^[[:space:]]*//\" | tr -s \" \" | cut -d\" \" -f2); do kill $p 2>/dev/null || true; done; sleep 2; svc nfc enable >/dev/null 2>&1 || true''') | Out-Null
        Write-Host '  Waiting 4 seconds for NFC initialization to settle...'
        Start-Sleep -Seconds 4
        $didRootRestart = $true
    }
}

if (-not $didRootRestart) {
    Write-Host ''
    Write-Host '============================================================'
    Write-Host '  Please perform this quick manual step on your phone:'
    Write-Host ''
    Write-Host '    1. Swipe down Quick Settings and turn NFC OFF.'
    Write-Host '    2. Wait 2 seconds, then turn NFC BACK ON.'
    Write-Host '    3. Wait 3 seconds for NFC to finish starting.'
    Write-Host '============================================================'
    Read-Host '  When NFC is back ON, press ENTER here to continue' | Out-Null
}

Write-Host ''
Write-Host "  About to capture 'dumpsys nfc' and 'logcat -d' into your local temp folder."
if (-not (Ask-YesNo '  Capture NFC dump and logcat now?' 'Y')) { Abort-Survey }

$dumpsysRaw = Invoke-AdbRaw @('shell', 'dumpsys nfc')
[System.IO.File]::WriteAllText((Join-Path $WorkDir 'dumpsys_nfc_init.txt'), $dumpsysRaw, $Utf8NoBom)

$rawLogPath = Join-Path $WorkDir '_raw_logcat.txt'
if ($RootGranted) {
    $logRaw = Invoke-AdbRaw @('shell', "su -c 'logcat -d -v threadtime'")
    if ([string]::IsNullOrWhiteSpace($logRaw)) {
        $logRaw = Invoke-AdbRaw @('logcat', '-d', '-v', 'threadtime')
    }
    [System.IO.File]::WriteAllText($rawLogPath, $logRaw, $Utf8NoBom)
} else {
    $logRaw = Invoke-AdbRaw @('logcat', '-d', '-v', 'threadtime')
    [System.IO.File]::WriteAllText($rawLogPath, $logRaw, $Utf8NoBom)
}

$pidsRaw = Invoke-AdbRaw @('shell', "ps -A 2>/dev/null | grep -iE 'com\.android\.nfc|com\.google\.android\.nfc|com\.miui\.nfc|android\.hardware\.nfc|vendor\..*nfc' | sed 's/^[[:space:]]*//' | tr -s ' ' | cut -d' ' -f2")
$nfcPidList = @($pidsRaw -split '\s+' | Where-Object { $_ -match '^\d+$' })

# ------------------------------------------------------------
# Step 5: Filter, Redact, Generate summary.json, and Package
# ------------------------------------------------------------
Write-Host ''
Write-Host '[Step 5/5] Redact Sensitive Data & Package Survey Archive'
Write-Host '  About to:'
Write-Host '    1. Filter out unrelated app logs and mask sensitive identifiers (IDm/NFCID2,'
Write-Host '       SPAD0, CPLC, Chip UID, MAC/IMEI/email, device serial)'
Write-Host "    2. Generate machine-readable 'summary.json'"
Write-Host "    3. Create archive: $ZipPath"
if (-not (Ask-YesNo '  Proceed with redaction and packaging?' 'Y')) { Abort-Survey }

$kw = '(?i)konamiku|nfcf|hcef|hce-f|felica|t3t|nfcservice|nfcc|\bnci\b|libnfc[-_]?nci|nq-nci|nxp-nci|routingmanager|cardemulation|hostnfcf|enablednfcf|registeredt3t|nfcfcardemulation|libnfc|nxpnfc|stnfc|st21nfc|brcmnfc|oplusnfc|oplus_nfc|minfc|secnfc|tmshal|tmstml|tmsnci|thn31|core_init|set_config|lf_t3t|sensf|\bpmm\b|t3tpmm'
$filteredLog = [System.Collections.Generic.List[string]]::new()
$filteredLog.Add('=== Filtered & Redacted NFC Initialization Logcat ===')
$filteredLog.Add("Mode: $Mode | Tracked NFC/HAL PIDs: [$($nfcPidList -join ' ')]")
$filteredLog.Add('')

if (Test-Path $rawLogPath) {
    foreach ($line in [System.IO.File]::ReadLines($rawLogPath)) {
        $keep = $false
        if ($nfcPidList.Count -gt 0 -and $line -match '^\S+\s+\S+\s+(\d+)\s+\d+\s+') {
            if ($nfcPidList -contains $Matches[1]) { $keep = $true }
        }
        if (-not $keep -and $line -match $kw) { $keep = $true }
        if ($keep) {
            $filteredLog.Add((Redact-Text $line))
        }
    }
    Remove-Item -Force $rawLogPath -ErrorAction SilentlyContinue
}
[System.IO.File]::WriteAllLines((Join-Path $WorkDir 'nfc_init_logcat.txt'), $filteredLog, $Utf8NoBom)

foreach ($txt in @('device_info.txt', 'nfc_hal_and_pkgs.txt', 'nfc_permissions.txt', 'dumpsys_nfc_init.txt', 'root_inspect.txt')) {
    $p = Join-Path $WorkDir $txt
    if (Test-Path $p) {
        $raw = [System.IO.File]::ReadAllText($p)
        [System.IO.File]::WriteAllText($p, (Redact-Text $raw), $Utf8NoBom)
    }
}

Get-ChildItem -Path $ConfDir -File | Where-Object { $_.Name -ne '_manifest.txt' } | ForEach-Object {
    $raw = [System.IO.File]::ReadAllText($_.FullName)
    $cleaned = [regex]::Replace($raw, '(?im)^(serialno\s*[:=]\s*).*$', '$1<REDACTED_ID>')
    [System.IO.File]::WriteAllText($_.FullName, $cleaned, $Utf8NoBom)
}

# Parse summary.json fields
$devInfoText = [System.IO.File]::ReadAllText((Join-Path $WorkDir 'device_info.txt'))
$halText     = [System.IO.File]::ReadAllText((Join-Path $WorkDir 'nfc_hal_and_pkgs.txt'))
$permText    = [System.IO.File]::ReadAllText((Join-Path $WorkDir 'nfc_permissions.txt'))
$manifestTxt = [System.IO.File]::ReadAllText((Join-Path $ConfDir '_manifest.txt'))
$rootTxtPath = Join-Path $WorkDir 'root_inspect.txt'
$rootTxt     = if (Test-Path $rootTxtPath) { [System.IO.File]::ReadAllText($rootTxtPath) } else { '' }

function Get-PropValue {
    param([string[]]$Keys)
    foreach ($k in $Keys) {
        if ($devInfoText -match "(?m)^$([regex]::Escape($k))=(.+)$") {
            $val = $Matches[1].Trim()
            if ($val) { return $val }
        }
    }
    return $null
}

$regionSku = Get-PropValue @('ro.boot.hwc', 'ro.boot.product.hardware.sku', 'ro.boot.hardware.sku', 'ro.boot.product.vendor.sku', 'ro.vendor.oplus.regionmark', 'ro.csc.sales_code', 'ro.miui.region')
$miuiVer = Get-PropValue @('ro.miui.ui.version.name')
$oplusVer = Get-PropValue @('ro.oplus.version.base')
$cscCode = Get-PropValue @('ro.csc.sales_code')
$romHint = if ($miuiVer) { "MIUI/HyperOS $miuiVer" } elseif ($oplusVer) { 'ColorOS/OxygenOS' } elseif ($cscCode) { "OneUI ($cscCode)" } else { Get-PropValue @('ro.build.display.id') }

$hasNfc  = [bool]($devInfoText -match '(?m)^feature:android\.hardware\.nfc\s*$')
$hasHce  = [bool]($devInfoText -match '(?m)^feature:android\.hardware\.nfc\.hce\s*$')
$hasHcef = [bool]($devInfoText -match '(?m)^feature:android\.hardware\.nfc\.hcef\s*$')

$dumpsysText = [System.IO.File]::ReadAllText((Join-Path $WorkDir 'dumpsys_nfc_init.txt'))
$chipNameProp = Get-PropValue @('persist.sys.nfc.chip_name', 'ro.vendor.nfc.chip', 'ro.hardware.nfc_nci')
$devNodesSection = if ($rootTxt -match '(?s)--- /dev NFC & NCI Nodes ---\r?\n(.*?)(?:\r?\n--- |\z)') { $Matches[1] } else { '' }
$nfcDevNodes = @([regex]::Matches($devNodesSection, '/dev/[A-Za-z0-9_.-]+') | ForEach-Object { $_.Value } | Select-Object -Unique)

$chipSignal = "$chipNameProp`n$($nfcDevNodes -join "`n")`n$halText`n$manifestTxt`n$rootTxt"
$chipHint = if ($chipSignal -match '(?i)tms|thn31|tms_nfc') {
    'TMS'
} elseif ($chipSignal -match '(?i)st21|st54|stnfc|libnfc-hal-st') {
    'STMicroelectronics'
} elseif ($chipSignal -match '(?i)secnfc|sec-nfc|s3fwrn|s3nrn') {
    'Samsung'
} elseif ($chipSignal -match '(?i)brcm|bcm2079') {
    'Broadcom'
} elseif ($chipSignal -match '(?i)mt66|mtk.*nfc') {
    'MediaTek'
} elseif ($chipSignal -match '(?i)nq-nci|nxp-nci|libnfc-nxp|sn100|sn110|sn220|pn54|pn55|nxp\.hardware\.nfc|android\.hardware\.nfc-service\.nxp') {
    'NXP'
} else {
    'Unknown'
}

$dumpsysHcefCapable = $null
if ($dumpsysText -match '(?i)(mIsHceFCapable\s*[:=]\s*true|hce-?f\s+capable\s*[:=]\s*true|isHceFCapable\s*[:=]\s*true|Registered HCE-F services|HCE-F routing table|Bound HCE-F services)') {
    $dumpsysHcefCapable = $true
} elseif ($dumpsysText -match '(?i)(mIsHceFCapable\s*[:=]\s*false|hce-?f\s+capable\s*[:=]\s*false|isHceFCapable\s*[:=]\s*false)') {
    $dumpsysHcefCapable = $false
}

$allConfText = (Get-ChildItem -Path $ConfDir -File | Where-Object { $_.Name -ne '_manifest.txt' } | ForEach-Object { [System.IO.File]::ReadAllText($_.FullName) }) -join "`n"
function Extract-ConfVal {
    param([string]$Key)
    if ($allConfText -match "(?m)^\s*$Key\s*=\s*([^\r\n#]+)") {
        return $Matches[1].Trim()
    }
    return $null
}

$halEntries = @([regex]::Matches($halText, '(?m)\b(android\.hardware\.nfc\S*|vendor\.\S*nfc\S*)\b') | ForEach-Object { $_.Groups[1].Value } | Select-Object -Unique)
$hcefXmlList = [System.Collections.Generic.List[string]]::new()
$unavailHcefXmlList = [System.Collections.Generic.List[string]]::new()
$fileMatches = [regex]::Matches($permText, '(?s)=== FILE[^:]*:\s*([^\r\n=]+?)\s*===\r?\n(.*?)(?=\r?\n=== (?:FILE|Root Permission)|\z)')
foreach ($fm in $fileMatches) {
    $fpath = $fm.Groups[1].Value.Trim()
    $fbody = $fm.Groups[2].Value
    if ($fbody -match 'android\.hardware\.nfc\.hcef') {
        if ($fpath -match '(?i)unavail' -or $fbody -match '<unavailable-feature[^>]*android\.hardware\.nfc\.hcef') {
            if (-not $unavailHcefXmlList.Contains($fpath)) { $unavailHcefXmlList.Add($fpath) }
        } else {
            if (-not $hcefXmlList.Contains($fpath)) { $hcefXmlList.Add($fpath) }
        }
    }
}
$hcefXmlFound = @($hcefXmlList | Select-Object -Unique)
$unavailHcefXmlFound = @($unavailHcefXmlList | Select-Object -Unique)
$confFound = @([regex]::Matches($manifestTxt, '(?m)^READ_OK[^:]*:\s*(.+?)\s*->') | ForEach-Object { $_.Groups[1].Value.Trim() } | Select-Object -Unique)

$hostListenMask = Extract-ConfVal 'HOST_LISTEN_TECH_MASK'
$defaultNfcfRoute = Extract-ConfVal 'DEFAULT_NFCF_ROUTE'
$defaultSysCodeRoute = Extract-ConfVal 'DEFAULT_SYS_CODE_ROUTE'

$summaryObj = [ordered]@{
    schema_version = 1
    script_version = $ScriptVersion
    mode           = $Mode
    captured_at    = (Get-Date -Format 'yyyy-MM-ddTHH:mm:ssK')
    device         = [ordered]@{
        manufacturer    = if ($DevMfr) { $DevMfr } else { $null }
        brand           = if ($DevBrand) { $DevBrand } else { $null }
        model           = if ($DevModel) { $DevModel } else { $null }
        device          = if ($DevDevice) { $DevDevice } else { $null }
        region_sku      = $regionSku
        android_release = if ($DevAndroid) { $DevAndroid } else { $null }
        sdk             = if ($DevSdk -match '^\d+$') { [int]$DevSdk } else { $null }
        rom_hint        = $romHint
    }
    nfc            = [ordered]@{
        has_nfc               = $hasNfc
        has_hce               = $hasHce
        has_hcef                        = $hasHcef
        dumpsys_hcef_capable            = $dumpsysHcefCapable
        chip_hint                       = $chipHint
        chip_name_prop                  = $chipNameProp
        nfc_dev_nodes                   = @($nfcDevNodes)
        hal_entries                     = @($halEntries)
        hcef_xml_files_found            = @($hcefXmlFound)
        unavailable_hcef_xml_files_found = @($unavailHcefXmlFound)
        conf_files_found      = @($confFound)
        host_listen_tech_mask = $hostListenMask
        default_nfcf_route    = $defaultNfcfRoute
        default_sys_code_route = $defaultSysCodeRoute
        root_granted          = $RootGranted
    }
}

$summaryJson = $summaryObj | ConvertTo-Json -Depth 4
[System.IO.File]::WriteAllText((Join-Path $WorkDir 'summary.json'), $summaryJson, $Utf8NoBom)

Compress-Archive -Path (Join-Path $WorkDir '*') -DestinationPath $ZipPath -Force
if (Test-Path $ZipPath) {
    Remove-Item -Recurse -Force $WorkDir -ErrorAction SilentlyContinue
}

Write-Host ''
Write-Host '============================================================'
Write-Host '  Survey complete! Archive created:'
Write-Host "  $ZipPath"
Write-Host ''
Write-Host '  Summary:'
$maskDisplay = if ($hostListenMask) { $hostListenMask } else { 'unknown' }
Write-Host "    mode=$Mode | has_nfc=$hasNfc | has_hce=$hasHce | has_hcef=$hasHcef"
Write-Host "    chip_hint=$chipHint | host_listen_tech_mask=$maskDisplay"
Write-Host ''
Write-Host '  Privacy check: Zero files were written on your phone, and'
Write-Host '  sensitive identifiers were masked. You are welcome to'
Write-Host '  inspect the files inside before submitting.'
Write-Host ''
Write-Host "  Next step: Attach this archive to the 'Non-APAC HCE-F Device"
Write-Host "  Survey' GitHub Issue template (or share in the community)."
Write-Host '============================================================'
