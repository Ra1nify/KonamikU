@echo off
setlocal EnableExtensions EnableDelayedExpansion

set "SCRIPT_VERSION=1.1.0"
set "SCRIPT_DIR=%~dp0"
set "NO_PAUSE=0"
set "SKIP_WAIT=0"
for %%A in (%*) do (
    if /I "%%~A"=="--no-pause" set "NO_PAUSE=1"
    if /I "%%~A"=="--skip-wait" set "SKIP_WAIT=1"
)

title KonamikU NFC Diagnostic Log Collector (v%SCRIPT_VERSION%)

echo ============================================================
echo   KonamikU - ADB NFC Diagnostic Log Collector (v%SCRIPT_VERSION%)
echo ============================================================
echo.

:: ------------------------------------------------------------
:: Step 1: Locate adb (no automatic download)
:: ------------------------------------------------------------
echo [Step 1/5] Checking for ADB...
set "ADB="

if exist "%SCRIPT_DIR%adb.exe" (
    set "ADB=%SCRIPT_DIR%adb.exe"
) else if exist "%SCRIPT_DIR%platform-tools\adb.exe" (
    set "ADB=%SCRIPT_DIR%platform-tools\adb.exe"
) else (
    for /f "delims=" %%I in ('where adb 2^>nul') do (
        if not defined ADB set "ADB=%%I"
    )
)

if not defined ADB (
    echo.
    echo [ERROR] ADB was not found on this computer.
    echo.
    echo How to fix:
    echo   1. Download Android SDK Platform-Tools from:
    echo      https://developer.android.com/tools/releases/platform-tools
    echo   2. Extract the ZIP file.
    echo   3. Copy this script into the extracted "platform-tools" folder
    echo      ^(next to adb.exe^), then double-click it again.
    echo.
    goto :fail
)

echo   Found ADB: %ADB%
"%ADB%" start-server >nul 2>&1

:: ------------------------------------------------------------
:: Step 2: Wait for a connected and authorized Android device
:: ------------------------------------------------------------
echo.
echo [Step 2/5] Waiting for your Android device...
set "SERIAL="
set "LAST_HINT="

:wait_device
set /a READY_COUNT=0
set /a UNAUTH_COUNT=0
set /a OFFLINE_COUNT=0

for /f "skip=1 tokens=1,2" %%A in ('"%ADB%" devices 2^>nul') do (
    if "%%B"=="device" (
        set /a READY_COUNT+=1
        set "DEV_!READY_COUNT!=%%A"
    ) else if "%%B"=="unauthorized" (
        set /a UNAUTH_COUNT+=1
    ) else if "%%B"=="offline" (
        set /a OFFLINE_COUNT+=1
    )
)

if !READY_COUNT! EQU 1 (
    set "SERIAL=!DEV_1!"
    goto :device_selected
)

if !READY_COUNT! GTR 1 (
    echo.
    echo Multiple Android devices detected:
    for /l %%I in (1,1,!READY_COUNT!) do (
        set "M="
        for /f "delims=" %%M in ('""%ADB%" -s "!DEV_%%I!" shell getprop ro.product.model 2>nul"') do set "M=%%M"
        echo   [%%I] !DEV_%%I!  ^(!M!^)
    )
    echo.
    set "CHOICE="
    set /p "CHOICE=Enter device number (1-!READY_COUNT!): "
    if not defined CHOICE goto :wait_device
    for /l %%I in (1,1,!READY_COUNT!) do (
        if "!CHOICE!"=="%%I" set "SERIAL=!DEV_%%I!"
    )
    if defined SERIAL goto :device_selected
    echo Invalid selection. Please try again.
    goto :wait_device
)

if !UNAUTH_COUNT! GTR 0 (
    if not "!LAST_HINT!"=="unauth" (
        echo   [WAIT] Device found, but USB debugging is not authorized yet.
        echo          Look at your phone screen, check "Always allow", and tap "Allow".
        set "LAST_HINT=unauth"
    )
) else if !OFFLINE_COUNT! GTR 0 (
    if not "!LAST_HINT!"=="offline" (
        echo   [WAIT] Device is offline. Replug the USB cable or toggle USB Debugging.
        set "LAST_HINT=offline"
    )
) else (
    if not "!LAST_HINT!"=="none" (
        echo   [WAIT] No device detected yet.
        echo          - Connect your phone with a data-capable USB cable.
        echo          - Enable Settings ^> Developer options ^> USB debugging.
        echo          Waiting... ^(Press Ctrl+C to cancel^)
        set "LAST_HINT=none"
    )
)

timeout /t 2 /nobreak >nul
goto :wait_device

:device_selected
set "DEV_MODEL="
set "DEV_ANDROID="
for /f "delims=" %%M in ('""%ADB%" -s "%SERIAL%" shell getprop ro.product.model 2>nul"') do set "DEV_MODEL=%%M"
for /f "delims=" %%V in ('""%ADB%" -s "%SERIAL%" shell getprop ro.build.version.release 2>nul"') do set "DEV_ANDROID=%%V"
echo   Connected: %DEV_MODEL% (Android %DEV_ANDROID%) [%SERIAL%]

:: ------------------------------------------------------------
:: Step 3: Collect baseline info + pre-activation NFC dump
:: ------------------------------------------------------------
echo.
echo [Step 3/5] Collecting baseline NFC state and clearing old log buffer...

set "TS="
for /f "delims=" %%T in ('powershell -NoProfile -Command "Get-Date -Format yyyyMMdd-HHmmss" 2^>nul') do set "TS=%%T"
if not defined TS set "TS=manual"

set "OUT_NAME=konamiku-adb-diag-%TS%"
set "WORKDIR=%SCRIPT_DIR%%OUT_NAME%"
set "ZIP_PATH=%SCRIPT_DIR%%OUT_NAME%.zip"
mkdir "%WORKDIR%" >nul 2>&1

(
    echo === KonamikU ADB Diagnostic Info ===
    echo Script Version: %SCRIPT_VERSION%
    echo Host OS: Windows
    echo Captured: %TS%
    echo Serial: %SERIAL%
    echo.
    echo --- Device Properties ---
) > "%WORKDIR%\device_info.txt"

"%ADB%" -s "%SERIAL%" shell "for p in ro.product.manufacturer ro.product.brand ro.product.model ro.product.device ro.build.version.release ro.build.version.sdk ro.build.version.security_patch ro.build.fingerprint ro.product.cpu.abi; do echo \"$p=$(getprop $p)\"; done" >> "%WORKDIR%\device_info.txt" 2>nul

(
    echo.
    echo --- NFC Related Properties ---
) >> "%WORKDIR%\device_info.txt"
"%ADB%" -s "%SERIAL%" shell "getprop | grep -iE 'nfc|felica|hce|t3t|cuptsm'" >> "%WORKDIR%\device_info.txt" 2>nul

(
    echo.
    echo --- NFC Hardware Features ---
) >> "%WORKDIR%\device_info.txt"
"%ADB%" -s "%SERIAL%" shell "pm list features | grep -i nfc" >> "%WORKDIR%\device_info.txt" 2>nul

(
    echo.
    echo --- KonamikU Package Info ---
) >> "%WORKDIR%\device_info.txt"
"%ADB%" -s "%SERIAL%" shell "dumpsys package org.cf0x.konamiku | grep -iE 'versionName|versionCode|firstInstallTime|lastUpdateTime|userId'" >> "%WORKDIR%\device_info.txt" 2>nul

"%ADB%" -s "%SERIAL%" shell dumpsys nfc > "%WORKDIR%\dumpsys_nfc_before.txt" 2>&1
"%ADB%" -s "%SERIAL%" logcat -c >nul 2>&1

echo   Baseline captured.

:: ------------------------------------------------------------
:: Step 4: Guide user and auto-detect card activation
:: ------------------------------------------------------------
echo.
echo ============================================================
echo [Step 4/5] Prepare and activate your card on the phone:
echo.
echo   1. Open KonamikU on your phone.
echo   2. Go to Settings ^> Debug ^> Log Level and set it to INFO
echo      ^(default NONE prints no app logs^).
echo   3. Return to the main screen and ACTIVATE the card to test.
echo ============================================================
echo.

set "ACTIVATION_DETECTED=NONE"
set "KM_ADB=%ADB%"
set "KM_SERIAL=%SERIAL%"

if "%SKIP_WAIT%"=="0" (
    echo Waiting for card activation in logcat...
    echo ^(Press ENTER anytime to skip waiting if activation fails.^)
    for /f "delims=" %%R in ('powershell -NoProfile -ExecutionPolicy Bypass -Command ^
      "$adb = $env:KM_ADB; $ser = $env:KM_SERIAL; $found = 'NONE';" ^
      "while ($true) {" ^
      "  try { if ([Console]::KeyAvailable) { $k = [Console]::ReadKey($true); if ($k.Key -eq 'Enter') { $found = 'SKIPPED'; break } } } catch {}" ^
      "  $out = & $adb -s $ser logcat -d -v brief 2>$null | Out-String;" ^
      "  if ($out -match 'KM_EVENT:CARD_ACTIVATED|registerOnce result: idmOk=true') { $found = 'KONAMIKU'; break }" ^
      "  if ($out -match 'registerEnabledForegroundService|onEnabledForegroundNfcFServiceChanged') { $found = 'SYSTEM_NFC'; break }" ^
      "  Start-Sleep -Milliseconds 1200;" ^
      "}; Write-Output $found"') do set "ACTIVATION_DETECTED=%%R"
)

if "!ACTIVATION_DETECTED!"=="KONAMIKU" (
    echo   [OK] Card activation detected ^(KonamikU^).
    "%ADB%" -s "%SERIAL%" shell dumpsys nfc > "%WORKDIR%\dumpsys_nfc_active.txt" 2>&1
) else if "!ACTIVATION_DETECTED!"=="SYSTEM_NFC" (
    echo   [OK] Foreground NFC-F activation detected ^(system NFC^).
    "%ADB%" -s "%SERIAL%" shell dumpsys nfc > "%WORKDIR%\dumpsys_nfc_active.txt" 2>&1
) else (
    echo   [INFO] Proceeding without automatic activation trigger.
)

echo.
echo   Now keep KonamikU open on screen and tap the reader 2-3 times.
echo   DO NOT deactivate the card yet.
echo.
set "USER_DONE="
set /p "USER_DONE=When finished tapping, press ENTER here to collect logs... "

:: ------------------------------------------------------------
:: Step 5: Capture active NFC state, filter/redact logs, zip
:: ------------------------------------------------------------
echo.
echo [Step 5/5] Capturing NFC routing state and logs...

if not exist "%WORKDIR%\dumpsys_nfc_active.txt" (
    "%ADB%" -s "%SERIAL%" shell dumpsys nfc > "%WORKDIR%\dumpsys_nfc_active.txt" 2>&1
)

set "NFC_PIDS="
set "APP_PIDS="
for /f "delims=" %%P in ('""%ADB%" -s "%SERIAL%" shell pidof com.android.nfc 2>nul"') do set "NFC_PIDS=%%P"
for /f "delims=" %%P in ('""%ADB%" -s "%SERIAL%" shell pidof org.cf0x.konamiku 2>nul"') do set "APP_PIDS=%%P"

"%ADB%" -s "%SERIAL%" logcat -d -v threadtime > "%WORKDIR%\_raw_logcat.txt" 2>&1

set "KM_WORKDIR=%WORKDIR%"
set "KM_ZIP=%ZIP_PATH%"
set "KM_NFC_PIDS=%NFC_PIDS%"
set "KM_APP_PIDS=%APP_PIDS%"
set "KM_ACT_STATE=%ACTIVATION_DETECTED%"

powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$ProgressPreference = 'SilentlyContinue';" ^
  "$work = $env:KM_WORKDIR; $zip = $env:KM_ZIP;" ^
  "$pids = @(); ($env:KM_NFC_PIDS + ' ' + $env:KM_APP_PIDS) -split '\s+' | ForEach-Object { if ($_ -match '^\d+$') { $pids += $_ } };" ^
  "$kw = '(?i)km_event|konamiku|nfcf|hcef|hce-f|felica|t3t|nfcservice|nfcc|nci|routingmanager|cardemulation|hostnfcf|enablednfcf|registeredt3t|nfcfcardemulation|libnfc|nxpnfc|stnfc|brcmnfc|oplusnfc|minfc|secnfc|lsposed|xposed|shadowhook|dexkit|sensf|pmm';" ^
  "$redact = { param([string]$s) $s = [regex]::Replace($s, '(?i)(nfcid2|idm)(\s*[:=(]\s*)([0-9a-f]{4})[0-9a-f]{8}([0-9a-f]{4})\b', '$1$2$3********$4'); $s = [regex]::Replace($s, '(?i)\b([0-9a-f]{4}/)([0-9a-f]{4})[0-9a-f]{8}([0-9a-f]{4})\b', '$1$2********$3'); [regex]::Replace($s, '(?i)\b([0-9a-f]{4})[0-9a-f]{8}([0-9a-f]{4})(/ComponentInfo)', '$1********$2$3') };" ^
  "$raw = Join-Path $work '_raw_logcat.txt';" ^
  "$out = Join-Path $work 'nfc_logcat.txt';" ^
  "$lines = [System.Collections.Generic.List[string]]::new();" ^
  "$lines.Add('=== Filtered NFC & KonamikU Logcat (non-NFC apps removed, IDm/NFCID2 redacted) ===');" ^
  "$lines.Add('Tracked PIDs: com.android.nfc=[' + $env:KM_NFC_PIDS + '] org.cf0x.konamiku=[' + $env:KM_APP_PIDS + ']');" ^
  "$lines.Add('');" ^
  "$kmLines = 0; $rxCount = 0; $actCount = 0; $kept = 0;" ^
  "if (Test-Path $raw) {" ^
  "  foreach ($line in [System.IO.File]::ReadLines($raw)) {" ^
  "    $keep = $false;" ^
  "    if ($pids.Count -gt 0 -and $line -match '^\S+\s+\S+\s+(\d+)\s+\d+\s+') { if ($pids -contains $Matches[1]) { $keep = $true } }" ^
  "    if (-not $keep -and $line -match $kw) { $keep = $true }" ^
  "    if ($keep) {" ^
  "      $kept++;" ^
  "      if ($line -match 'KonamikU') { $kmLines++ }" ^
  "      if ($line -match 'KM_EVENT:CARD_ACTIVATED|registerOnce result: idmOk=true') { $actCount++ }" ^
  "      if ($line -match 'KM_EVENT:HCEF_RX') { $rxCount++ }" ^
  "      $lines.Add((& $redact $line));" ^
  "    }" ^
  "  }" ^
  "  Remove-Item -Force $raw -ErrorAction SilentlyContinue;" ^
  "}" ^
  "[System.IO.File]::WriteAllLines($out, $lines, [System.Text.UTF8Encoding]::new($false));" ^
  "foreach ($f in @('dumpsys_nfc_before.txt','dumpsys_nfc_active.txt')) {" ^
  "  $p = Join-Path $work $f;" ^
  "  if (Test-Path $p) { $c = [System.IO.File]::ReadAllText($p); [System.IO.File]::WriteAllText($p, (& $redact $c), [System.Text.UTF8Encoding]::new($false)) }" ^
  "}" ^
  "Compress-Archive -Path (Join-Path $work '*') -DestinationPath $zip -Force;" ^
  "Write-Output ('  Summary: activation_trigger=' + $env:KM_ACT_STATE + ', km_activation_logs=' + $actCount + ', hcef_rx=' + $rxCount + ', konamiku_lines=' + $kmLines + ', total_nfc_lines=' + $kept);" ^
  "if ($kmLines -eq 0) { Write-Output '  [TIP] No KonamikU app logs were captured. Make sure Log Level is set to INFO in KonamikU Settings.' }"

if exist "%ZIP_PATH%" (
    rmdir /s /q "%WORKDIR%" >nul 2>&1
    echo.
    echo ============================================================
    echo   Done. Diagnostic package created:
    echo   %ZIP_PATH%
    echo.
    echo   Non-NFC app logs were filtered out and explicit IDm/NFCID2
    echo   fields were redacted. Please attach this ZIP to your
    echo   GitHub issue.
    echo   Tip: You can set Log Level back to NONE in KonamikU now.
    echo ============================================================
) else (
    echo.
    echo [WARN] Could not create ZIP automatically.
    echo        Log files are saved in folder:
    echo        %WORKDIR%
)

echo.
if "%NO_PAUSE%"=="0" pause
exit /b 0

:fail
if "%NO_PAUSE%"=="0" pause
exit /b 1
