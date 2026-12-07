#!/usr/bin/env bash
set -u

SCRIPT_VERSION="1.1.0"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SKIP_WAIT=0
for arg in "$@"; do
    if [ "${arg}" = "--skip-wait" ]; then
        SKIP_WAIT=1
    fi
done

echo "============================================================"
echo "  KonamikU - ADB NFC Diagnostic Log Collector (v${SCRIPT_VERSION})"
echo "============================================================"
echo ""

# ------------------------------------------------------------
# Step 1: Locate adb (no automatic download)
# ------------------------------------------------------------
echo "[Step 1/5] Checking for ADB..."
ADB=""

if [ -x "${SCRIPT_DIR}/adb" ]; then
    ADB="${SCRIPT_DIR}/adb"
elif [ -x "${SCRIPT_DIR}/platform-tools/adb" ]; then
    ADB="${SCRIPT_DIR}/platform-tools/adb"
elif command -v adb >/dev/null 2>&1; then
    ADB="$(command -v adb)"
fi

if [ -z "${ADB}" ]; then
    echo ""
    echo "[ERROR] ADB was not found on this computer."
    echo ""
    echo "How to fix:"
    echo "  1. Download Android SDK Platform-Tools from:"
    echo "     https://developer.android.com/tools/releases/platform-tools"
    echo "  2. Extract the ZIP file."
    echo "  3. Copy this script into the extracted 'platform-tools' folder"
    echo "     (next to adb), or install adb via your package manager"
    echo "     (e.g. 'brew install android-platform-tools' / 'sudo apt install adb')."
    echo ""
    exit 1
fi

echo "  Found ADB: ${ADB}"
"${ADB}" start-server >/dev/null 2>&1 || true

# ------------------------------------------------------------
# Step 2: Wait for a connected and authorized Android device
# ------------------------------------------------------------
echo ""
echo "[Step 2/5] Waiting for your Android device..."
SERIAL=""
LAST_HINT=""

while [ -z "${SERIAL}" ]; do
    READY_LIST=()
    UNAUTH_COUNT=0
    OFFLINE_COUNT=0

    while IFS=$' \t\r' read -r dev state _; do
        [ -z "${dev}" ] && continue
        [ "${dev}" = "List" ] && continue
        case "${state}" in
            device)       READY_LIST+=("${dev}") ;;
            unauthorized) UNAUTH_COUNT=$((UNAUTH_COUNT + 1)) ;;
            offline)      OFFLINE_COUNT=$((OFFLINE_COUNT + 1)) ;;
        esac
    done < <("${ADB}" devices 2>/dev/null)

    if [ "${#READY_LIST[@]}" -eq 1 ]; then
        SERIAL="${READY_LIST[0]}"
        break
    elif [ "${#READY_LIST[@]}" -gt 1 ]; then
        echo ""
        echo "Multiple Android devices detected:"
        idx=1
        for d in "${READY_LIST[@]}"; do
            model="$("${ADB}" -s "${d}" shell getprop ro.product.model 2>/dev/null | tr -d '\r')"
            echo "  [${idx}] ${d}  (${model})"
            idx=$((idx + 1))
        done
        echo ""
        printf "Enter device number (1-%d): " "${#READY_LIST[@]}"
        read -r choice
        if [[ "${choice}" =~ ^[0-9]+$ ]] && [ "${choice}" -ge 1 ] && [ "${choice}" -le "${#READY_LIST[@]}" ]; then
            SERIAL="${READY_LIST[$((choice - 1))]}"
            break
        fi
        echo "Invalid selection. Please try again."
        continue
    fi

    if [ "${UNAUTH_COUNT}" -gt 0 ]; then
        if [ "${LAST_HINT}" != "unauth" ]; then
            echo "  [WAIT] Device found, but USB debugging is not authorized yet."
            echo "         Look at your phone screen, check 'Always allow', and tap 'Allow'."
            LAST_HINT="unauth"
        fi
    elif [ "${OFFLINE_COUNT}" -gt 0 ]; then
        if [ "${LAST_HINT}" != "offline" ]; then
            echo "  [WAIT] Device is offline. Replug the USB cable or toggle USB Debugging."
            LAST_HINT="offline"
        fi
    else
        if [ "${LAST_HINT}" != "none" ]; then
            echo "  [WAIT] No device detected yet."
            echo "         - Connect your phone with a data-capable USB cable."
            echo "         - Enable Settings > Developer options > USB debugging."
            echo "         Waiting... (Press Ctrl+C to cancel)"
            LAST_HINT="none"
        fi
    fi

    sleep 2
done

DEV_MODEL="$("${ADB}" -s "${SERIAL}" shell getprop ro.product.model 2>/dev/null | tr -d '\r')"
DEV_ANDROID="$("${ADB}" -s "${SERIAL}" shell getprop ro.build.version.release 2>/dev/null | tr -d '\r')"
echo "  Connected: ${DEV_MODEL} (Android ${DEV_ANDROID}) [${SERIAL}]"

# ------------------------------------------------------------
# Step 3: Collect baseline info + pre-activation NFC dump
# ------------------------------------------------------------
echo ""
echo "[Step 3/5] Collecting baseline NFC state and clearing old log buffer..."

TS="$(date +%Y%m%d-%H%M%S)"
OUT_NAME="konamiku-adb-diag-${TS}"
WORKDIR="${SCRIPT_DIR}/${OUT_NAME}"
ZIP_PATH="${SCRIPT_DIR}/${OUT_NAME}.zip"
TAR_PATH="${SCRIPT_DIR}/${OUT_NAME}.tar.gz"
mkdir -p "${WORKDIR}"

{
    echo "=== KonamikU ADB Diagnostic Info ==="
    echo "Script Version: ${SCRIPT_VERSION}"
    echo "Host OS: $(uname -s)"
    echo "Captured: ${TS}"
    echo "Serial: ${SERIAL}"
    echo ""
    echo "--- Device Properties ---"
    for prop in \
        ro.product.manufacturer \
        ro.product.brand \
        ro.product.model \
        ro.product.device \
        ro.build.version.release \
        ro.build.version.sdk \
        ro.build.version.security_patch \
        ro.build.fingerprint \
        ro.product.cpu.abi; do
        val="$("${ADB}" -s "${SERIAL}" shell getprop "${prop}" 2>/dev/null | tr -d '\r')"
        echo "${prop}=${val}"
    done
    echo ""
    echo "--- NFC Related Properties ---"
    "${ADB}" -s "${SERIAL}" shell "getprop | grep -iE 'nfc|felica|hce|t3t|cuptsm'" 2>/dev/null | tr -d '\r' || true
    echo ""
    echo "--- NFC Hardware Features ---"
    "${ADB}" -s "${SERIAL}" shell "pm list features | grep -i nfc" 2>/dev/null | tr -d '\r' || true
    echo ""
    echo "--- KonamikU Package Info ---"
    "${ADB}" -s "${SERIAL}" shell "dumpsys package org.cf0x.konamiku | grep -iE 'versionName|versionCode|firstInstallTime|lastUpdateTime|userId'" 2>/dev/null | tr -d '\r' || true
} > "${WORKDIR}/device_info.txt"

"${ADB}" -s "${SERIAL}" shell dumpsys nfc > "${WORKDIR}/dumpsys_nfc_before.txt" 2>&1 || true
"${ADB}" -s "${SERIAL}" logcat -c >/dev/null 2>&1 || true

echo "  Baseline captured."

# ------------------------------------------------------------
# Step 4: Guide user and auto-detect card activation
# ------------------------------------------------------------
echo ""
echo "============================================================"
echo "[Step 4/5] Prepare and activate your card on the phone:"
echo ""
echo "  1. Open KonamikU on your phone."
echo "  2. Go to Settings > Debug > Log Level and set it to INFO"
echo "     (default NONE prints no app logs)."
echo "  3. Return to the main screen and ACTIVATE the card to test."
echo "============================================================"
echo ""

ACTIVATION_DETECTED="NONE"
if [ "${SKIP_WAIT}" -eq 0 ]; then
    echo "Waiting for card activation in logcat..."
    echo "(Press ENTER anytime to skip waiting if activation fails.)"
    while true; do
        if read -r -t 1 _; then
            ACTIVATION_DETECTED="SKIPPED"
            break
        fi
        probe="$("${ADB}" -s "${SERIAL}" logcat -d -v brief 2>/dev/null || true)"
        if printf '%s' "${probe}" | grep -qE 'KM_EVENT:CARD_ACTIVATED|registerOnce result: idmOk=true'; then
            ACTIVATION_DETECTED="KONAMIKU"
            break
        fi
        if printf '%s' "${probe}" | grep -qE 'registerEnabledForegroundService|onEnabledForegroundNfcFServiceChanged'; then
            ACTIVATION_DETECTED="SYSTEM_NFC"
            break
        fi
    done
fi

if [ "${ACTIVATION_DETECTED}" = "KONAMIKU" ]; then
    echo "  [OK] Card activation detected (KonamikU)."
    "${ADB}" -s "${SERIAL}" shell dumpsys nfc > "${WORKDIR}/dumpsys_nfc_active.txt" 2>&1 || true
elif [ "${ACTIVATION_DETECTED}" = "SYSTEM_NFC" ]; then
    echo "  [OK] Foreground NFC-F activation detected (system NFC)."
    "${ADB}" -s "${SERIAL}" shell dumpsys nfc > "${WORKDIR}/dumpsys_nfc_active.txt" 2>&1 || true
else
    echo "  [INFO] Proceeding without automatic activation trigger."
fi

echo ""
echo "  Now keep KonamikU open on screen and tap the reader 2-3 times."
echo "  DO NOT deactivate the card yet."
echo ""
printf "When finished tapping, press ENTER here to collect logs... "
read -r _

# ------------------------------------------------------------
# Step 5: Capture active NFC state, filter/redact logs, zip
# ------------------------------------------------------------
echo ""
echo "[Step 5/5] Capturing NFC routing state and logs..."

if [ ! -f "${WORKDIR}/dumpsys_nfc_active.txt" ]; then
    "${ADB}" -s "${SERIAL}" shell dumpsys nfc > "${WORKDIR}/dumpsys_nfc_active.txt" 2>&1 || true
fi

NFC_PIDS="$("${ADB}" -s "${SERIAL}" shell pidof com.android.nfc 2>/dev/null | tr -d '\r')"
APP_PIDS="$("${ADB}" -s "${SERIAL}" shell pidof org.cf0x.konamiku 2>/dev/null | tr -d '\r')"

RAW_LOG="${WORKDIR}/_raw_logcat.txt"
OUT_LOG="${WORKDIR}/nfc_logcat.txt"
"${ADB}" -s "${SERIAL}" logcat -d -v threadtime > "${RAW_LOG}" 2>&1 || true

PID_LIST="$(printf '%s %s' "${NFC_PIDS}" "${APP_PIDS}" | tr -s ' ' | sed 's/^ //; s/ $//')"

redact_stream() {
    sed -E \
        -e 's/([Nn][Ff][Cc][Ii][Dd]2|[Ii][Dd][Mm])([[:space:]]*[:=(][[:space:]]*)([0-9A-Fa-f]{4})[0-9A-Fa-f]{8}([0-9A-Fa-f]{4})/\1\2\3********\4/g' \
        -e 's/([0-9A-Fa-f]{4}\/)([0-9A-Fa-f]{4})[0-9A-Fa-f]{8}([0-9A-Fa-f]{4})/\1\2********\3/g' \
        -e 's/([0-9A-Fa-f]{4})[0-9A-Fa-f]{8}([0-9A-Fa-f]{4})(\/ComponentInfo)/\1********\2\3/g'
}

{
    echo "=== Filtered NFC & KonamikU Logcat (non-NFC apps removed, IDm/NFCID2 redacted) ==="
    echo "Tracked PIDs: com.android.nfc=[${NFC_PIDS}] org.cf0x.konamiku=[${APP_PIDS}]"
    echo ""
    awk -v pids="${PID_LIST}" '
        BEGIN {
            n = split(pids, arr, /[[:space:]]+/)
            for (i = 1; i <= n; i++) {
                if (arr[i] ~ /^[0-9]+$/) tracked[arr[i]] = 1
            }
        }
        {
            if (($3 in tracked) || tolower($0) ~ /(km_event|konamiku|nfcf|hcef|hce-f|felica|t3t|nfcservice|nfcc|nci|routingmanager|cardemulation|hostnfcf|enablednfcf|registeredt3t|nfcfcardemulation|libnfc|nxpnfc|stnfc|brcmnfc|oplusnfc|minfc|secnfc|lsposed|xposed|shadowhook|dexkit|sensf|pmm)/) {
                print $0
            }
        }
    ' "${RAW_LOG}" | redact_stream
} > "${OUT_LOG}"

rm -f "${RAW_LOG}"

KM_LINES="$(grep -c 'KonamikU' "${OUT_LOG}" 2>/dev/null || true)"
ACT_COUNT="$(grep -cE 'KM_EVENT:CARD_ACTIVATED|registerOnce result: idmOk=true' "${OUT_LOG}" 2>/dev/null || true)"
RX_COUNT="$(grep -c 'KM_EVENT:HCEF_RX' "${OUT_LOG}" 2>/dev/null || true)"
TOTAL_LINES="$(wc -l < "${OUT_LOG}" 2>/dev/null | tr -d ' ')"

echo "  Summary: activation_trigger=${ACTIVATION_DETECTED}, km_activation_logs=${ACT_COUNT}, hcef_rx=${RX_COUNT}, konamiku_lines=${KM_LINES}, total_nfc_lines=${TOTAL_LINES}"
if [ "${KM_LINES:-0}" -eq 0 ]; then
    echo "  [TIP] No KonamikU app logs were captured. Make sure Log Level is set to INFO in KonamikU Settings."
fi

for f in dumpsys_nfc_before.txt dumpsys_nfc_active.txt; do
    if [ -f "${WORKDIR}/${f}" ]; then
        redact_stream < "${WORKDIR}/${f}" > "${WORKDIR}/${f}.tmp" && mv "${WORKDIR}/${f}.tmp" "${WORKDIR}/${f}"
    fi
done

if command -v zip >/dev/null 2>&1; then
    (cd "${WORKDIR}" && zip -q -r "${ZIP_PATH}" .)
    rm -rf "${WORKDIR}"
    OUTPUT_ITEM="${ZIP_PATH}"
elif command -v tar >/dev/null 2>&1; then
    tar -czf "${TAR_PATH}" -C "${WORKDIR}" .
    rm -rf "${WORKDIR}"
    OUTPUT_ITEM="${TAR_PATH}"
else
    OUTPUT_ITEM="${WORKDIR}"
fi

echo ""
echo "============================================================"
echo "  Done. Diagnostic package created:"
echo "  ${OUTPUT_ITEM}"
echo ""
echo "  Non-NFC app logs were filtered out and explicit IDm/NFCID2"
echo "  fields were redacted. Please attach this file to your"
echo "  GitHub issue."
echo "  Tip: You can set Log Level back to NONE in KonamikU now."
echo "============================================================"
echo ""
