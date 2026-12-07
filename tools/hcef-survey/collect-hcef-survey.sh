#!/usr/bin/env bash
set -u

SCRIPT_VERSION="1.0.0"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo "============================================================"
echo "  KonamikU - Non-APAC HCE-F Device Survey (v${SCRIPT_VERSION})"
echo "============================================================"
echo ""
echo "  - Strictly READ-ONLY on your Android device (zero files written)."
echo "  - Every step asks for your confirmation before running."
echo "  - Supports both Rootless and Root (su) inspection modes."
echo ""

ask_yes_no() {
    local prompt="$1"
    local default="$2" # "Y" or "N"
    local ans=""
    while true; do
        if [ "${default}" = "Y" ]; then
            printf "%s [Y/n]: " "${prompt}"
        else
            printf "%s [y/N]: " "${prompt}"
        fi
        read -r ans || return 1
        ans="$(printf '%s' "${ans}" | tr -d ' \t\r\n')"
        if [ -z "${ans}" ]; then
            [ "${default}" = "Y" ] && return 0 || return 1
        fi
        case "${ans}" in
            y|Y|yes|YES) return 0 ;;
            n|N|no|NO)   return 1 ;;
            *) echo "  Please answer y or n." ;;
        esac
    done
}

pause_enter() {
    local prompt="$1"
    printf "%s" "${prompt}"
    read -r _ || true
}

abort_exit() {
    echo ""
    echo "Cancelled by user. Nothing was modified on your phone."
    if [ -n "${WORKDIR:-}" ] && [ -d "${WORKDIR}" ]; then
        rm -rf "${WORKDIR}"
    fi
    exit 0
}

# ------------------------------------------------------------
# Step 1: Locate ADB and connect to target device
# ------------------------------------------------------------
echo "[Step 1/5] ADB Check & Device Selection"
echo "  About to locate 'adb' on this computer, start the local ADB server,"
echo "  and scan for connected Android devices."
if ! ask_yes_no "  Proceed with Step 1?" "Y"; then
    abort_exit
fi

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

echo "  Waiting for an authorized Android device..."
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
        echo "  Multiple Android devices detected:"
        idx=1
        for d in "${READY_LIST[@]}"; do
            m="$("${ADB}" -s "${d}" shell getprop ro.product.model 2>/dev/null | tr -d '\r')"
            echo "    [${idx}] ${d}  (${m})"
            idx=$((idx + 1))
        done
        echo ""
        printf "  Enter device number (1-%d), or 'q' to quit: " "${#READY_LIST[@]}"
        read -r choice
        if [ "${choice}" = "q" ] || [ "${choice}" = "Q" ]; then
            abort_exit
        fi
        if [[ "${choice}" =~ ^[0-9]+$ ]] && [ "${choice}" -ge 1 ] && [ "${choice}" -le "${#READY_LIST[@]}" ]; then
            SERIAL="${READY_LIST[$((choice - 1))]}"
            break
        fi
        echo "  Invalid selection. Please try again."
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

DEV_MFR="$("${ADB}" -s "${SERIAL}" shell getprop ro.product.manufacturer 2>/dev/null | tr -d '\r')"
DEV_BRAND="$("${ADB}" -s "${SERIAL}" shell getprop ro.product.brand 2>/dev/null | tr -d '\r')"
DEV_MODEL="$("${ADB}" -s "${SERIAL}" shell getprop ro.product.model 2>/dev/null | tr -d '\r')"
DEV_DEVICE="$("${ADB}" -s "${SERIAL}" shell getprop ro.product.device 2>/dev/null | tr -d '\r')"
DEV_ANDROID="$("${ADB}" -s "${SERIAL}" shell getprop ro.build.version.release 2>/dev/null | tr -d '\r')"
DEV_SDK="$("${ADB}" -s "${SERIAL}" shell getprop ro.build.version.sdk 2>/dev/null | tr -d '\r')"

echo "  Target device: ${DEV_MFR} ${DEV_MODEL} (${DEV_DEVICE}, Android ${DEV_ANDROID} / SDK ${DEV_SDK})"
if ! ask_yes_no "  Confirm starting read-only NFC survey on this device?" "Y"; then
    abort_exit
fi

TS="$(date +%Y%m%d-%H%M%S)"
OUT_NAME="konamiku-hcef-survey-${TS}"
WORKDIR="${SCRIPT_DIR}/${OUT_NAME}"
ZIP_PATH="${SCRIPT_DIR}/${OUT_NAME}.zip"
TAR_PATH="${SCRIPT_DIR}/${OUT_NAME}.tar.gz"
mkdir -p "${WORKDIR}/nfc_configs"

# ------------------------------------------------------------
# Step 2: Read-only baseline info, permissions XML, and .conf files
# ------------------------------------------------------------
echo ""
echo "[Step 2/5] Read-Only Static NFC Inspection"
echo "  About to read (without writing anything to your phone):"
echo "    1. Whitelisted device/ROM/region SKU properties & 'pm list features | grep nfc'"
echo "    2. Running NFC processes, HAL services, and NFC system package versions"
echo "    3. NFC/FeliCa/MIFARE permission XML files under /system, /product, /vendor, /odm"
echo "    4. Readable libnfc*.conf / *nfc*.conf / felica* files under /vendor, /odm, /system"
if ! ask_yes_no "  Run Step 2 read-only inspection?" "Y"; then
    abort_exit
fi

{
    echo "=== KonamikU Non-APAC HCE-F Survey: Device Info ==="
    echo "Script Version: ${SCRIPT_VERSION}"
    echo "Host OS: $(uname -s)"
    echo "Captured: ${TS}"
    echo ""
    echo "--- Whitelisted Device & Region SKU Properties ---"
    for prop in \
        ro.product.manufacturer \
        ro.product.brand \
        ro.product.model \
        ro.product.name \
        ro.product.device \
        ro.product.vendor.manufacturer \
        ro.product.vendor.brand \
        ro.product.vendor.model \
        ro.product.vendor.device \
        ro.boot.hwc \
        ro.boot.hwversion \
        ro.boot.hardware.sku \
        ro.boot.product.hardware.sku \
        ro.boot.product.vendor.sku \
        ro.boot.em.model \
        ro.build.version.release \
        ro.build.version.sdk \
        ro.build.version.security_patch \
        ro.build.version.incremental \
        ro.build.display.id \
        ro.build.fingerprint \
        ro.product.cpu.abi \
        ro.miui.ui.version.name \
        ro.miui.region \
        ro.oplus.version.base \
        ro.vendor.oplus.regionmark \
        ro.csc.sales_code \
        ro.csc.country_code \
        ro.csc.countryiso_code \
        ro.vendor.nfc.feature \
        ro.vendor.nfc.chip \
        ro.hardware.nfc \
        ro.hardware.nfc_nci \
        persist.sys.nfc.chip_name; do
        val="$("${ADB}" -s "${SERIAL}" shell getprop "${prop}" 2>/dev/null | tr -d '\r')"
        echo "${prop}=${val}"
    done
    echo ""
    echo "--- NFC Related Properties (Filtered, Non-Identifier) ---"
    "${ADB}" -s "${SERIAL}" shell "getprop 2>/dev/null | grep -iE 'nfc|felica|hce|t3t|cuptsm|ese|uicc' | grep -ivE 'serial|imei|meid|imsi|iccid|mac|bssid|ssid|phone|account|token'" 2>/dev/null | tr -d '\r' || true
    echo ""
    echo "--- NFC Hardware Features (pm list features) ---"
    "${ADB}" -s "${SERIAL}" shell "pm list features 2>/dev/null | grep -iE 'nfc|felica|mifare|ese|oma'" 2>/dev/null | tr -d '\r' || true
} > "${WORKDIR}/device_info.txt"

{
    echo "=== Running NFC Processes & HAL Services ==="
    echo ""
    echo "--- ps -A (NFC / FeliCa / SE) ---"
    "${ADB}" -s "${SERIAL}" shell "ps -A 2>/dev/null | grep -iE 'nfc|felica|secure_element|st21|nxp|brcm|secnfc'" 2>/dev/null | tr -d '\r' || true
    echo ""
    echo "--- dumpsys -l (NFC / SE services) ---"
    "${ADB}" -s "${SERIAL}" shell "dumpsys -l 2>/dev/null | grep -iE 'nfc|felica|secure_element'" 2>/dev/null | tr -d '\r' || true
    echo ""
    echo "--- HAL Binaries in /vendor/bin/hw & /odm/bin/hw ---"
    "${ADB}" -s "${SERIAL}" shell "ls -la /vendor/bin/hw/*nfc* /odm/bin/hw/*nfc* /system/bin/*nfc* 2>/dev/null" 2>/dev/null | tr -d '\r' || true
    echo ""
    echo "--- System NFC Packages ---"
    for pkg in com.android.nfc com.google.android.nfc com.miui.nfc com.samsung.android.nfc com.oplus.nfc com.android.se org.cf0x.konamiku; do
        out="$("${ADB}" -s "${SERIAL}" shell "dumpsys package ${pkg} 2>/dev/null | grep -iE 'Package \[|versionName|versionCode|codePath=|resourcePath='" 2>/dev/null | tr -d '\r' || true)"
        if [ -n "${out}" ]; then
            echo "[${pkg}]"
            printf '%s\n' "${out}"
        fi
    done
} > "${WORKDIR}/nfc_hal_and_pkgs.txt"

PERM_LIST="$("${ADB}" -s "${SERIAL}" shell "for d in /system/etc/permissions /product/etc /system_ext/etc /vendor/etc /odm; do [ -d \"\$d\" ] && find \"\$d\" -maxdepth 5 -type f -name '*.xml' 2>/dev/null; done | grep -iE 'nfc|felica|mifare|ese|hce|t3t' | sort -u" 2>/dev/null | tr -d '\r' || true)"
SKU_HCEF_TREE="$("${ADB}" -s "${SERIAL}" shell "for d in /odm /vendor /product; do [ -d \"\$d\" ] && find \"\$d\" -maxdepth 5 \\( -iname '*hcef*' -o -iname 'sku_*' \\) 2>/dev/null; done | sort -u" 2>/dev/null | tr -d '\r' || true)"

{
    echo "=== NFC Permission XML Files ==="
    echo ""
    echo "--- SKU Directories & *hcef* Paths (/odm, /vendor, /product) ---"
    if [ -z "${SKU_HCEF_TREE}" ]; then
        echo "(none found or not readable without root)"
    else
        printf '%s\n' "${SKU_HCEF_TREE}"
    fi
    if [ -z "${PERM_LIST}" ]; then
        echo ""
        echo "(no matching permission XML files found or not readable without root)"
    else
        while IFS= read -r pfile; do
            [ -z "${pfile}" ] && continue
            echo ""
            echo "=== FILE: ${pfile} ==="
            "${ADB}" -s "${SERIAL}" shell "cat \"${pfile}\" 2>/dev/null || echo '(unreadable without root)'" 2>/dev/null | tr -d '\r' || true
        done <<< "${PERM_LIST}"
    fi
} > "${WORKDIR}/nfc_permissions.txt"

CONF_LIST="$("${ADB}" -s "${SERIAL}" shell "for d in /system/etc /product/etc /vendor/etc /odm /vendor/nfc; do [ -d \"\$d\" ] && find \"\$d\" -maxdepth 5 -type f 2>/dev/null; done | grep -iE '(libnfc|nfc|felica|t3t|st21|nxp|secnfc|brcm|tms).*(\.conf|\.cfg)$' | sort -u" 2>/dev/null | tr -d '\r' || true)"

CONF_MANIFEST="${WORKDIR}/nfc_configs/_manifest.txt"
{
    echo "# Mapping of saved config files to on-device paths"
} > "${CONF_MANIFEST}"

if [ -n "${CONF_LIST}" ]; then
    while IFS= read -r cfile; do
        [ -z "${cfile}" ] && continue
        safe_name="$(printf '%s' "${cfile}" | sed 's|^/||; s|/|_|g')"
        dest="${WORKDIR}/nfc_configs/${safe_name}"
        if "${ADB}" -s "${SERIAL}" shell "[ -r \"${cfile}\" ]" >/dev/null 2>&1; then
            "${ADB}" -s "${SERIAL}" shell "cat \"${cfile}\"" 2>/dev/null | tr -d '\r' > "${dest}" || true
            echo "READ_OK (adb): ${cfile} -> ${safe_name}" >> "${CONF_MANIFEST}"
        else
            echo "UNREADABLE (adb): ${cfile}" >> "${CONF_MANIFEST}"
        fi
    done <<< "${CONF_LIST}"
else
    echo "(no matching config files found via standard adb)" >> "${CONF_MANIFEST}"
fi

echo "  Step 2 completed."

# ------------------------------------------------------------
# Step 3: Optional Root (su) Consent & Read-Only Inspection
# ------------------------------------------------------------
echo ""
echo "[Step 3/5] Optional Root (su) Inspection"
echo "  Would you like to allow this script to invoke Root (su)?"
echo "    - Root mode asks your permission on-phone for Shell (com.android.shell),"
echo "      reads restricted /vendor or /odm NFC configs, /dev/*nfc* nodes,"
echo "      firmware filenames, HAL /proc/<pid>/maps, device-tree, and NFC dmesg,"
echo "      and can optionally restart NFC in memory to capture cold-start logs."
echo "    - Rootless mode skips 'su' completely (still strictly read-only)."
echo ""

ROOT_GRANTED=0
MODE="rootless"

if ask_yes_no "  Do you want to allow this script to use Root (su)?" "N"; then
    echo ""
    echo "  Please watch your phone screen and tap 'Grant' / 'Allow' if"
    echo "  Magisk, KernelSU, or APatch asks for Superuser access for Shell."
    pause_enter "  Press ENTER when you are ready to test Root (su) access... "

    SU_CHECK="$("${ADB}" -s "${SERIAL}" shell "su -c id 2>/dev/null" 2>/dev/null | tr -d '\r' || true)"
    if printf '%s' "${SU_CHECK}" | grep -q 'uid=0'; then
        ROOT_GRANTED=1
        MODE="root"
        echo "  [OK] Root (su) granted."
    else
        echo "  [INFO] Root (su) was unavailable or denied."
        if ! ask_yes_no "  Continue in Rootless mode instead?" "Y"; then
            abort_exit
        fi
    fi
else
    echo "  [INFO] Continuing in Rootless mode (no su calls)."
fi

if [ "${ROOT_GRANTED}" -eq 1 ]; then
    echo ""
    echo "  About to run read-only Root queries:"
    echo "    - Check restricted permission XMLs & .conf files under /vendor & /odm"
    echo "    - List /dev/*nfc* nodes and NFC firmware/library filenames"
    echo "    - Read NFC HAL /proc/<pid>/maps, device-tree NFC compatible, and NFC dmesg"
    if ask_yes_no "  Run Root read-only inspection now?" "Y"; then
        # Re-read any unreadable permission XMLs or config files via su
        ROOT_SKU_HCEF="$("${ADB}" -s "${SERIAL}" shell "su -c 'for d in /odm /vendor /product; do [ -d \"\$d\" ] && find \"\$d\" -maxdepth 5 \\( -iname \"*hcef*\" -o -iname \"sku_*\" \\) 2>/dev/null; done | sort -u'" 2>/dev/null | tr -d '\r' || true)"
        if [ -n "${ROOT_SKU_HCEF}" ]; then
            {
                echo ""
                echo "--- Root SKU Directories & *hcef* Paths (/odm, /vendor, /product) ---"
                printf '%s\n' "${ROOT_SKU_HCEF}"
            } >> "${WORKDIR}/nfc_permissions.txt"
        fi

        ROOT_PERM_LIST="$("${ADB}" -s "${SERIAL}" shell "su -c 'for d in /system/etc/permissions /product/etc /system_ext/etc /vendor/etc /odm; do [ -d \"\$d\" ] && find \"\$d\" -maxdepth 5 -type f -name \"*.xml\" 2>/dev/null; done | grep -iE \"nfc|felica|mifare|ese|hce|t3t\" | sort -u'" 2>/dev/null | tr -d '\r' || true)"
        if [ -n "${ROOT_PERM_LIST}" ]; then
            {
                echo ""
                echo "=== Root Permission XML Re-Check ==="
                while IFS= read -r pfile; do
                    [ -z "${pfile}" ] && continue
                    echo ""
                    echo "=== FILE (su): ${pfile} ==="
                    "${ADB}" -s "${SERIAL}" shell "su -c 'cat \"${pfile}\" 2>/dev/null'" 2>/dev/null | tr -d '\r' || true
                done <<< "${ROOT_PERM_LIST}"
            } >> "${WORKDIR}/nfc_permissions.txt"
        fi

        ROOT_CONF_LIST="$("${ADB}" -s "${SERIAL}" shell "su -c 'for d in /system/etc /product/etc /vendor/etc /odm /vendor/nfc; do [ -d \"\$d\" ] && find \"\$d\" -maxdepth 5 -type f 2>/dev/null; done | grep -iE \"(libnfc|nfc|felica|t3t|st21|nxp|secnfc|brcm|tms).*(\.conf|\.cfg)$\" | sort -u'" 2>/dev/null | tr -d '\r' || true)"
        if [ -n "${ROOT_CONF_LIST}" ]; then
            while IFS= read -r cfile; do
                [ -z "${cfile}" ] && continue
                safe_name="$(printf '%s' "${cfile}" | sed 's|^/||; s|/|_|g')"
                dest="${WORKDIR}/nfc_configs/${safe_name}"
                if [ ! -s "${dest}" ]; then
                    "${ADB}" -s "${SERIAL}" shell "su -c 'cat \"${cfile}\" 2>/dev/null'" 2>/dev/null | tr -d '\r' > "${dest}" || true
                    if [ -s "${dest}" ]; then
                        echo "READ_OK (su): ${cfile} -> ${safe_name}" >> "${CONF_MANIFEST}"
                    else
                        rm -f "${dest}"
                        echo "UNREADABLE (su): ${cfile}" >> "${CONF_MANIFEST}"
                    fi
                fi
            done <<< "${ROOT_CONF_LIST}"
        fi

        {
            echo "=== KonamikU Non-APAC HCE-F Survey: Root Read-Only Inspection ==="
            echo ""
            echo "--- /dev NFC & NCI Nodes ---"
            "${ADB}" -s "${SERIAL}" shell "su -c 'ls -la /dev/*nfc* /dev/*nci* /dev/pn5* /dev/sn1* /dev/sn2* /dev/st21* /dev/st54* /dev/sec-nfc /dev/bcm2079x* /dev/tms_nfc 2>/dev/null'" 2>/dev/null | tr -d '\r' || true
            echo ""
            echo "--- Firmware & Vendor Library Filenames ---"
            "${ADB}" -s "${SERIAL}" shell "su -c 'for d in /vendor/firmware /odm/firmware /vendor/lib64 /vendor/lib /odm/lib64 /odm/lib; do [ -d \"\$d\" ] && find \"\$d\" -maxdepth 3 2>/dev/null; done | grep -iE \"nfc|felica|pn5|sn1|sn2|st21|st54|secnfc|brcm|tms|thn31\" | sort -u'" 2>/dev/null | tr -d '\r' || true
            echo ""
            echo "--- NFC & HAL Process /proc/<pid>/maps (NFC libs/fw only) ---"
            "${ADB}" -s "${SERIAL}" shell "su -c 'for p in \$(ps -A 2>/dev/null | grep -iE \"nfc|felica\" | sed \"s/^[[:space:]]*//\" | tr -s \" \" | cut -d\" \" -f2); do echo \"=== PID \$p ===\"; cat /proc/\$p/cmdline 2>/dev/null | tr \"\\0\" \" \"; echo \"\"; grep -iE \"nfc|pn5|sn1|sn2|st21|st54|sec|brcm|felica|tms|thn31\" /proc/\$p/maps 2>/dev/null; done'" 2>/dev/null | tr -d '\r' || true
            echo ""
            echo "--- Device Tree NFC Nodes ---"
            "${ADB}" -s "${SERIAL}" shell "su -c 'find /proc/device-tree /sys/firmware/devicetree/base -maxdepth 4 -iname \"*nfc*\" 2>/dev/null | while read n; do echo \"=== \$n ===\"; [ -f \"\$n/compatible\" ] && tr \"\\0\" \" \" < \"\$n/compatible\"; echo \"\"; [ -f \"\$n/status\" ] && tr \"\\0\" \" \" < \"\$n/status\"; echo \"\"; done'" 2>/dev/null | tr -d '\r' || true
            echo ""
            echo "--- Kernel dmesg (NFC lines, last 150) ---"
            "${ADB}" -s "${SERIAL}" shell "su -c 'dmesg 2>/dev/null | grep -iE \"nfc|pn5|sn1|sn2|st21|st54|sec-nfc|nq-nci|nxp-nci|tms|thn31|felica\" | tail -n 150'" 2>/dev/null | tr -d '\r' || true
        } > "${WORKDIR}/root_inspect.txt"
        echo "  Root read-only inspection completed."
    else
        echo "  [INFO] Skipped Root deep inspection."
    fi
fi

# ------------------------------------------------------------
# Step 4: Cold-Start NFC Initialization Logcat & Dumpsys
# ------------------------------------------------------------
echo ""
echo "[Step 4/5] Capture NFC Cold-Start Initialization Logs"
echo "  To capture NFCC startup parameters (CORE_INIT_RSP, LF_T3T_MAX, loaded .conf),"
echo "  we should clear the old logcat buffer and re-initialize NFC once."
echo ""

if ask_yes_no "  Clear the old logcat ring buffer now ('adb logcat -c')?" "Y"; then
    "${ADB}" -s "${SERIAL}" logcat -c >/dev/null 2>&1 || true
    echo "  Logcat buffer cleared."
else
    echo "  [INFO] Keeping existing logcat buffer."
fi

DID_ROOT_RESTART=0
if [ "${ROOT_GRANTED}" -eq 1 ]; then
    echo ""
    echo "  You can either:"
    echo "    [y] Let this script temporarily restart the NFC service via Root (in-memory only,"
    echo "        zero file writes) so both HAL and com.android.nfc log a full cold start."
    echo "    [N] Toggle NFC OFF and ON manually in Quick Settings instead."
    if ask_yes_no "  Allow temporary in-memory NFC service restart via Root?" "N"; then
        echo "  Restarting NFC service (disable -> respawn HAL/NfcService -> enable)..."
        "${ADB}" -s "${SERIAL}" shell "su -c 'svc nfc disable >/dev/null 2>&1 || true; sleep 2; for p in \$(ps -A 2>/dev/null | grep -iE \"android\.hardware\.nfc|vendor\..*nfc|com\.android\.nfc|com\.google\.android\.nfc|com\.miui\.nfc\" | sed \"s/^[[:space:]]*//\" | tr -s \" \" | cut -d\" \" -f2); do kill \$p 2>/dev/null || true; done; sleep 2; svc nfc enable >/dev/null 2>&1 || true'" >/dev/null 2>&1 || true
        echo "  Waiting 4 seconds for NFC initialization to settle..."
        sleep 4
        DID_ROOT_RESTART=1
    fi
fi

if [ "${DID_ROOT_RESTART}" -eq 0 ]; then
    echo ""
    echo "============================================================"
    echo "  Please perform this quick manual step on your phone:"
    echo ""
    echo "    1. Swipe down Quick Settings and turn NFC OFF."
    echo "    2. Wait 2 seconds, then turn NFC BACK ON."
    echo "    3. Wait 3 seconds for NFC to finish starting."
    echo "============================================================"
    pause_enter "  When NFC is back ON, press ENTER here to continue... "
fi

echo ""
echo "  About to capture 'dumpsys nfc' and 'logcat -d' into your local temp folder."
if ! ask_yes_no "  Capture NFC dump and logcat now?" "Y"; then
    abort_exit
fi

"${ADB}" -s "${SERIAL}" shell dumpsys nfc > "${WORKDIR}/dumpsys_nfc_init.txt" 2>&1 || true
if [ "${ROOT_GRANTED}" -eq 1 ]; then
    "${ADB}" -s "${SERIAL}" shell "su -c 'logcat -d -v threadtime'" > "${WORKDIR}/_raw_logcat.txt" 2>&1 || true
    if [ ! -s "${WORKDIR}/_raw_logcat.txt" ]; then
        "${ADB}" -s "${SERIAL}" logcat -d -v threadtime > "${WORKDIR}/_raw_logcat.txt" 2>&1 || true
    fi
else
    "${ADB}" -s "${SERIAL}" logcat -d -v threadtime > "${WORKDIR}/_raw_logcat.txt" 2>&1 || true
fi

NFC_PIDS="$("${ADB}" -s "${SERIAL}" shell "ps -A 2>/dev/null | grep -iE 'com\.android\.nfc|com\.google\.android\.nfc|com\.miui\.nfc|android\.hardware\.nfc|vendor\..*nfc' | awk '{print \$2}'" 2>/dev/null | tr '\r\n' ' ' | sed 's/  */ /g; s/^ //; s/ $//')"

# ------------------------------------------------------------
# Step 5: Filter, Redact, Generate summary.json, and Package
# ------------------------------------------------------------
echo ""
echo "[Step 5/5] Redact Sensitive Data & Package Survey Archive"
echo "  About to:"
echo "    1. Filter out unrelated app logs and mask sensitive identifiers (IDm/NFCID2,"
echo "       SPAD0, CPLC, Chip UID, MAC/IMEI/email, device serial)"
echo "    2. Generate machine-readable 'summary.json'"
echo "    3. Create archive: ${ZIP_PATH}"
if ! ask_yes_no "  Proceed with redaction and packaging?" "Y"; then
    abort_exit
fi

redact_stream() {
    sed -E \
        -e "s|${SERIAL}|<REDACTED_SERIAL>|g" \
        -e 's/([Nn][Ff][Cc][Ii][Dd]2|[Ii][Dd][Mm])([[:space:]]*[:=(][[:space:]]*)([0-9A-Fa-f]{4})[0-9A-Fa-f]{8}([0-9A-Fa-f]{4})/\1\2\3********\4/g' \
        -e 's/([0-9A-Fa-f]{4}\/)([0-9A-Fa-f]{4})[0-9A-Fa-f]{8}([0-9A-Fa-f]{4})/\1\2********\3/g' \
        -e 's/([0-9A-Fa-f]{4})[0-9A-Fa-f]{8}([0-9A-Fa-f]{4})(\/ComponentInfo)/\1********\2\3/g' \
        -e 's/([Ss][Pp][Aa][Dd]0[[:space:]]*[:=(][[:space:]]*)[0-9A-Fa-f]{32}/\1<REDACTED_SPAD0>/g' \
        -e 's/([Cc][Pp][Ll][Cc][^:=]*[:=][[:space:]]*)[0-9A-Fa-f ]{16,}/\1<REDACTED_CPLC>/g' \
        -e 's/([Cc]hip_?[Uu][Ii][Dd]|[Dd]ie_?[Ii][Dd]|[Ss]erial[Nn]o|[Ii][Cc][Cc][Ii][Dd]|[Ii][Mm][Ee][Ii]|[Mm][Ee][Ii][Dd]|[Ii][Mm][Ss][Ii])([[:space:]]*[:=][[:space:]]*)[A-Za-z0-9:_-]{6,}/\1\2<REDACTED_ID>/g' \
        -e 's/([Mm][Aa][Cc]|[Bb][Ss][Ss][Ii][Dd])([[:space:]]*[:=][[:space:]]*)([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}/\1\2<REDACTED_MAC>/g' \
        -e 's/[A-Za-z0-9._%+-]+@[A-Za-z][A-Za-z0-9.-]*\.[A-Za-z]{2,}/<REDACTED_EMAIL>/g' \
        -e 's/\b([0-9A-Fa-f]{32})\b/<REDACTED_HEX32>/g'
}

OUT_LOG="${WORKDIR}/nfc_init_logcat.txt"
{
    echo "=== Filtered & Redacted NFC Initialization Logcat ==="
    echo "Mode: ${MODE} | Tracked NFC/HAL PIDs: [${NFC_PIDS}]"
    echo ""
    awk -v pids="${NFC_PIDS}" '
        BEGIN {
            n = split(pids, arr, /[[:space:]]+/)
            for (i = 1; i <= n; i++) {
                if (arr[i] ~ /^[0-9]+$/) tracked[arr[i]] = 1
            }
        }
        {
            if (($3 in tracked) || tolower($0) ~ /(konamiku|nfcf|hcef|hce-f|felica|t3t|nfcservice|nfcc|(^|[^a-z0-9_])nci([^a-z0-9_]|$)|libnfc[-_]?nci|nq-nci|nxp-nci|routingmanager|cardemulation|hostnfcf|enablednfcf|registeredt3t|nfcfcardemulation|libnfc|nxpnfc|stnfc|st21nfc|brcmnfc|oplusnfc|oplus_nfc|minfc|secnfc|tmshal|tmstml|tmsnci|thn31|core_init|set_config|lf_t3t|sensf|(^|[^a-z0-9_])pmm([^a-z0-9_]|$)|t3tpmm)/) {
                print $0
            }
        }
    ' "${WORKDIR}/_raw_logcat.txt" | redact_stream
} > "${OUT_LOG}"
rm -f "${WORKDIR}/_raw_logcat.txt"

for txt in device_info.txt nfc_hal_and_pkgs.txt nfc_permissions.txt dumpsys_nfc_init.txt root_inspect.txt; do
    if [ -f "${WORKDIR}/${txt}" ]; then
        redact_stream < "${WORKDIR}/${txt}" > "${WORKDIR}/${txt}.tmp" && mv "${WORKDIR}/${txt}.tmp" "${WORKDIR}/${txt}"
    fi
done

# Strip any serial lines if present in copied configs, preserving RF/protocol blocks
for cf in "${WORKDIR}"/nfc_configs/*; do
    [ -f "${cf}" ] || continue
    [ "$(basename "${cf}")" = "_manifest.txt" ] && continue
    sed -E -e 's/([Ss]erial[Nn]o[[:space:]]*[:=][[:space:]]*).*/\1<REDACTED_ID>/g' "${cf}" > "${cf}.tmp" && mv "${cf}.tmp" "${cf}"
done

# Build summary.json (pure shell + awk JSON escaping)
json_escape() {
    printf '%s' "$1" | sed -e 's/\\/\\\\/g' -e 's/"/\\"/g' -e 's/	/\\t/g' | tr -d '\r\n'
}

get_prop_first() {
    local p=""
    local v=""
    for p in "$@"; do
        v="$(grep -m1 "^${p}=" "${WORKDIR}/device_info.txt" 2>/dev/null | cut -d'=' -f2-)"
        if [ -n "${v}" ]; then
            printf '%s' "${v}"
            return 0
        fi
    done
    return 0
}

REGION_SKU="$(get_prop_first ro.boot.hwc ro.boot.product.hardware.sku ro.boot.hardware.sku ro.boot.product.vendor.sku ro.vendor.oplus.regionmark ro.csc.sales_code ro.miui.region)"
ROM_HINT=""
if grep -q '^ro.miui.ui.version.name=.' "${WORKDIR}/device_info.txt" 2>/dev/null; then
    ROM_HINT="MIUI/HyperOS $(get_prop_first ro.miui.ui.version.name)"
elif grep -q '^ro.oplus.version.base=.' "${WORKDIR}/device_info.txt" 2>/dev/null; then
    ROM_HINT="ColorOS/OxygenOS"
elif grep -q '^ro.csc.sales_code=.' "${WORKDIR}/device_info.txt" 2>/dev/null; then
    ROM_HINT="OneUI ($(get_prop_first ro.csc.sales_code))"
else
    ROM_HINT="$(get_prop_first ro.build.display.id)"
fi

HAS_NFC=false; grep -q 'feature:android.hardware.nfc$' "${WORKDIR}/device_info.txt" 2>/dev/null && HAS_NFC=true
HAS_HCE=false; grep -q 'feature:android.hardware.nfc.hce$' "${WORKDIR}/device_info.txt" 2>/dev/null && HAS_HCE=true
HAS_HCEF=false; grep -q 'feature:android.hardware.nfc.hcef$' "${WORKDIR}/device_info.txt" 2>/dev/null && HAS_HCEF=true

CHIP_NAME_PROP="$(get_prop_first persist.sys.nfc.chip_name ro.vendor.nfc.chip ro.hardware.nfc_nci)"
DEV_NODES_LINES="$(awk '/^--- \/dev NFC & NCI Nodes ---/{flag=1;next}/^--- /{flag=0}flag' "${WORKDIR}/root_inspect.txt" 2>/dev/null | grep -oE '/dev/[A-Za-z0-9_.-]+' | sort -u)"

CHIP_HINT="Unknown"
if printf '%s\n%s\n' "${CHIP_NAME_PROP}" "${DEV_NODES_LINES}" | cat - "${WORKDIR}/nfc_hal_and_pkgs.txt" "${WORKDIR}/nfc_configs/_manifest.txt" "${WORKDIR}/root_inspect.txt" 2>/dev/null | grep -qiE 'tms|thn31|tms_nfc'; then
    CHIP_HINT="TMS"
elif printf '%s\n%s\n' "${CHIP_NAME_PROP}" "${DEV_NODES_LINES}" | cat - "${WORKDIR}/nfc_hal_and_pkgs.txt" "${WORKDIR}/nfc_configs/_manifest.txt" "${WORKDIR}/root_inspect.txt" 2>/dev/null | grep -qiE 'st21|st54|stnfc|libnfc-hal-st'; then
    CHIP_HINT="STMicroelectronics"
elif printf '%s\n%s\n' "${CHIP_NAME_PROP}" "${DEV_NODES_LINES}" | cat - "${WORKDIR}/nfc_hal_and_pkgs.txt" "${WORKDIR}/nfc_configs/_manifest.txt" "${WORKDIR}/root_inspect.txt" 2>/dev/null | grep -qiE 'secnfc|sec-nfc|s3fwrn|s3nrn'; then
    CHIP_HINT="Samsung"
elif printf '%s\n%s\n' "${CHIP_NAME_PROP}" "${DEV_NODES_LINES}" | cat - "${WORKDIR}/nfc_hal_and_pkgs.txt" "${WORKDIR}/nfc_configs/_manifest.txt" "${WORKDIR}/root_inspect.txt" 2>/dev/null | grep -qiE 'brcm|bcm2079'; then
    CHIP_HINT="Broadcom"
elif printf '%s\n%s\n' "${CHIP_NAME_PROP}" "${DEV_NODES_LINES}" | cat - "${WORKDIR}/nfc_hal_and_pkgs.txt" "${WORKDIR}/nfc_configs/_manifest.txt" "${WORKDIR}/root_inspect.txt" 2>/dev/null | grep -qiE 'mt66|mtk.*nfc'; then
    CHIP_HINT="MediaTek"
elif printf '%s\n%s\n' "${CHIP_NAME_PROP}" "${DEV_NODES_LINES}" | cat - "${WORKDIR}/nfc_hal_and_pkgs.txt" "${WORKDIR}/nfc_configs/_manifest.txt" "${WORKDIR}/root_inspect.txt" 2>/dev/null | grep -qiE 'nq-nci|nxp-nci|libnfc-nxp|sn100|sn110|sn220|pn54|pn55|nxp\.hardware\.nfc|android\.hardware\.nfc-service\.nxp'; then
    CHIP_HINT="NXP"
fi

DUMPSYS_HCEF_CAPABLE="null"
if grep -qiE 'mIsHceFCapable[[:space:]]*[:=][[:space:]]*true|hce-?f[[:space:]]+capable[[:space:]]*[:=][[:space:]]*true|isHceFCapable[[:space:]]*[:=][[:space:]]*true|Registered HCE-F services|HCE-F routing table|Bound HCE-F services' "${WORKDIR}/dumpsys_nfc_init.txt" 2>/dev/null; then
    DUMPSYS_HCEF_CAPABLE="true"
elif grep -qiE 'mIsHceFCapable[[:space:]]*[:=][[:space:]]*false|hce-?f[[:space:]]+capable[[:space:]]*[:=][[:space:]]*false|isHceFCapable[[:space:]]*[:=][[:space:]]*false' "${WORKDIR}/dumpsys_nfc_init.txt" 2>/dev/null; then
    DUMPSYS_HCEF_CAPABLE="false"
fi

extract_conf_val() {
    local key="$1"
    local val=""
    val="$(grep -hE "^[[:space:]]*${key}[[:space:]]*=" "${WORKDIR}"/nfc_configs/* 2>/dev/null | head -n1 | sed -E 's/^[^=]*=[[:space:]]*//; s/[[:space:]]*#.*$//; s/[[:space:]]*$//')"
    printf '%s' "${val}"
}

HOST_LISTEN_MASK="$(extract_conf_val HOST_LISTEN_TECH_MASK)"
DEFAULT_NFCF_ROUTE="$(extract_conf_val DEFAULT_NFCF_ROUTE)"
DEFAULT_SYSCODE_ROUTE="$(extract_conf_val DEFAULT_SYS_CODE_ROUTE)"

json_str_or_null() {
    if [ -z "$1" ]; then
        printf 'null'
    else
        printf '"%s"' "$(json_escape "$1")"
    fi
}

json_array_from_lines() {
    local lines="$1"
    local out="["
    local first=1
    while IFS= read -r item; do
        [ -z "${item}" ] && continue
        if [ "${first}" -eq 1 ]; then
            first=0
        else
            out="${out}, "
        fi
        out="${out}\"$(json_escape "${item}")\""
    done <<< "${lines}"
    out="${out}]"
    printf '%s' "${out}"
}

HAL_SERVICES_LINES="$(grep -hE 'android\.hardware\.nfc|vendor\..*nfc' "${WORKDIR}/nfc_hal_and_pkgs.txt" 2>/dev/null | awk '{print $NF}' | sort -u)"
HCEF_XML_LINES="$(awk '
    /^=== FILE/ {
        if (cur != "" && has_hcef && !is_unavail) print cur
        cur = $0; sub(/^=== FILE[^:]*:[[:space:]]*/, "", cur); sub(/[[:space:]]*===$/, "", cur)
        has_hcef = 0; is_unavail = (tolower(cur) ~ /unavail/)
        next
    }
    /^=== Root Permission/ {
        if (cur != "" && has_hcef && !is_unavail) print cur
        cur = ""; has_hcef = 0; is_unavail = 0
        next
    }
    {
        if (cur != "" && $0 ~ /android\.hardware\.nfc\.hcef/) has_hcef = 1
        if (cur != "" && $0 ~ /<unavailable-feature[^>]*android\.hardware\.nfc\.hcef/) is_unavail = 1
    }
    END { if (cur != "" && has_hcef && !is_unavail) print cur }
' "${WORKDIR}/nfc_permissions.txt" 2>/dev/null | sort -u)"
UNAVAIL_HCEF_XML_LINES="$(awk '
    /^=== FILE/ {
        if (cur != "" && has_hcef && is_unavail) print cur
        cur = $0; sub(/^=== FILE[^:]*:[[:space:]]*/, "", cur); sub(/[[:space:]]*===$/, "", cur)
        has_hcef = 0; is_unavail = (tolower(cur) ~ /unavail/)
        next
    }
    /^=== Root Permission/ {
        if (cur != "" && has_hcef && is_unavail) print cur
        cur = ""; has_hcef = 0; is_unavail = 0
        next
    }
    {
        if (cur != "" && $0 ~ /android\.hardware\.nfc\.hcef/) has_hcef = 1
        if (cur != "" && $0 ~ /<unavailable-feature[^>]*android\.hardware\.nfc\.hcef/) is_unavail = 1
    }
    END { if (cur != "" && has_hcef && is_unavail) print cur }
' "${WORKDIR}/nfc_permissions.txt" 2>/dev/null | sort -u)"
CONF_FOUND_LINES="$(grep -E '^READ_OK' "${WORKDIR}/nfc_configs/_manifest.txt" 2>/dev/null | sed -E 's/^READ_OK[^:]*:[[:space:]]*//; s/[[:space:]]*->.*$//' | sort -u)"

CAPTURED_ISO="$(date '+%Y-%m-%dT%H:%M:%S%z' | sed -E 's/([+-][0-9]{2})([0-9]{2})$/\1:\2/')"
ROOT_BOOL=false
[ "${ROOT_GRANTED}" -eq 1 ] && ROOT_BOOL=true

{
    echo "{"
    echo "  \"schema_version\": 1,"
    echo "  \"script_version\": \"${SCRIPT_VERSION}\","
    echo "  \"mode\": \"${MODE}\","
    echo "  \"captured_at\": \"$(json_escape "${CAPTURED_ISO}")\","
    echo "  \"device\": {"
    echo "    \"manufacturer\": $(json_str_or_null "${DEV_MFR}"),"
    echo "    \"brand\": $(json_str_or_null "${DEV_BRAND}"),"
    echo "    \"model\": $(json_str_or_null "${DEV_MODEL}"),"
    echo "    \"device\": $(json_str_or_null "${DEV_DEVICE}"),"
    echo "    \"region_sku\": $(json_str_or_null "${REGION_SKU}"),"
    echo "    \"android_release\": $(json_str_or_null "${DEV_ANDROID}"),"
    echo "    \"sdk\": $( [ -n "${DEV_SDK}" ] && printf '%s' "${DEV_SDK}" || printf 'null' ),"
    echo "    \"rom_hint\": $(json_str_or_null "${ROM_HINT}")"
    echo "  },"
    echo "  \"nfc\": {"
    echo "    \"has_nfc\": ${HAS_NFC},"
    echo "    \"has_hce\": ${HAS_HCE},"
    echo "    \"has_hcef\": ${HAS_HCEF},"
    echo "    \"dumpsys_hcef_capable\": ${DUMPSYS_HCEF_CAPABLE},"
    echo "    \"chip_hint\": $(json_str_or_null "${CHIP_HINT}"),"
    echo "    \"chip_name_prop\": $(json_str_or_null "${CHIP_NAME_PROP}"),"
    echo "    \"nfc_dev_nodes\": $(json_array_from_lines "${DEV_NODES_LINES}"),"
    echo "    \"hal_entries\": $(json_array_from_lines "${HAL_SERVICES_LINES}"),"
    echo "    \"hcef_xml_files_found\": $(json_array_from_lines "${HCEF_XML_LINES}"),"
    echo "    \"unavailable_hcef_xml_files_found\": $(json_array_from_lines "${UNAVAIL_HCEF_XML_LINES}"),"
    echo "    \"conf_files_found\": $(json_array_from_lines "${CONF_FOUND_LINES}"),"
    echo "    \"host_listen_tech_mask\": $(json_str_or_null "${HOST_LISTEN_MASK}"),"
    echo "    \"default_nfcf_route\": $(json_str_or_null "${DEFAULT_NFCF_ROUTE}"),"
    echo "    \"default_sys_code_route\": $(json_str_or_null "${DEFAULT_SYSCODE_ROUTE}"),"
    echo "    \"root_granted\": ${ROOT_BOOL}"
    echo "  }"
    echo "}"
} > "${WORKDIR}/summary.json"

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
echo "  Survey complete! Archive created:"
echo "  ${OUTPUT_ITEM}"
echo ""
echo "  Summary:"
echo "    mode=${MODE} | has_nfc=${HAS_NFC} | has_hce=${HAS_HCE} | has_hcef=${HAS_HCEF}"
echo "    chip_hint=${CHIP_HINT} | host_listen_tech_mask=${HOST_LISTEN_MASK:-unknown}"
echo ""
echo "  Privacy check: Zero files were written on your phone, and"
echo "  sensitive identifiers were masked. You are welcome to"
echo "  inspect the files inside before submitting."
echo ""
echo "  Next step: Attach this archive to the 'Non-APAC HCE-F Device"
echo "  Survey' GitHub Issue template (or share in the community)."
echo "============================================================"
echo ""
