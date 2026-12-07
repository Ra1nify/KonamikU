# KonamikU Non-APAC HCE-F Device Survey Collector

Cross-platform ADB scripts to inspect your Android device's NFC capabilities, permission XMLs, vendor NFC configurations, and NFC initialization logs for the **Non-APAC HCE-F Compatibility Survey**.

- **Strictly Read-Only**: Never writes, pushes, or modifies any file on your Android device.
- **No KonamikU or Arcade Reader Required**: Works even if your device cannot install KonamikU or lacks `android.hardware.nfc.hcef`.
- **Interactive & Explicit Consent**: Every step explains what it is about to do and waits for your confirmation. Nothing runs silently.
- **Rootless & Root Modes**: Works without Root; optionally asks whether you want to grant Root (`su`) for deeper read-only HAL/firmware inspection.

## Prerequisites

1. Enable **USB Debugging** on your Android phone:
   - Go to **Settings → About phone** and tap **Build number** 7 times to unlock Developer options.
   - Go to **Settings → System → Developer options** and turn on **USB debugging**.
2. Have **ADB (Android SDK Platform-Tools)** on your computer:
   - Download from Google: <https://developer.android.com/tools/releases/platform-tools>
   - Extract the ZIP file.
   - Either add `platform-tools` to your system `PATH`, or place these scripts next to `adb` / `adb.exe` (or inside a `platform-tools` subfolder).

## Usage

### Windows
Double-click **`collect-hcef-survey.bat`** and follow the on-screen prompts.

### macOS / Linux
Open Terminal in this folder and run:
```bash
bash collect-hcef-survey.sh
```

During execution, the script will:
1. Ask permission before starting ADB and scanning connected devices.
2. Ask permission before reading NFC properties, permission XMLs, and vendor NFC `.conf` files.
3. Explicitly ask: **"Do you want to allow this script to use Root (su)?"** (`[y/N]`).
   - Choose **`N`** (default) for **Rootless** mode.
   - Choose **`y`** for **Root** mode, then tap **Grant / Allow** when your root manager (Magisk / KernelSU / APatch) prompts for **Shell (`com.android.shell`)**.
4. Ask permission before clearing the logcat buffer and capturing NFC cold-start initialization:
   - In **Rootless** mode (or if you decline NFC restart), the script instructs you to turn NFC **OFF** and back **ON** from Quick Settings.
   - In **Root** mode, the script asks if you allow a temporary in-memory NFC service restart (no file writes) to capture full HAL startup logs.
5. Ask permission before redacting sensitive values, generating `summary.json`, and creating the ZIP archive on your computer.

## What It Collects

A single archive (`konamiku-hcef-survey-YYYYMMDD-HHMMSS.zip`, or `.tar.gz` if `zip` is unavailable) containing:

- `summary.json` — Machine-readable device/NFC summary (region SKU, features, `dumpsys_hcef_capable`, HAL, chip prop/device nodes, `*hcef*` & `unavail.*hcef*` XMLs, key `.conf` flags, mode).
- `device_info.txt` — Whitelisted device/build/region SKU properties (`persist.sys.nfc.chip_name`, etc.), NFC properties, and `pm list features | grep -i nfc`.
- `nfc_hal_and_pkgs.txt` — Running NFC processes/HAL services and NFC system package versions.
- `nfc_permissions.txt` — Matching NFC/FeliCa/MIFARE/eSE permission XML files (including `unavail.*hcef*`) plus `/odm`, `/vendor`, `/product` `sku_*` and `*hcef*` directory listings.
- `nfc_configs/` — Read-only copies of readable `libnfc*.conf` / `*nfc*.conf` / `felica*` files plus `_manifest.txt`.
- `dumpsys_nfc_init.txt` — `dumpsys nfc` snapshot captured after NFC initialization.
- `nfc_init_logcat.txt` — Filtered NFC/HAL/NCI initialization logcat entries.
- `root_inspect.txt` *(Root mode only)* — `/dev/*nfc*` & `/dev/*nci*` nodes, firmware/library filenames, HAL `/proc/<pid>/maps`, device-tree NFC `compatible` entries, and NFC `dmesg` lines.

## Privacy & Redaction

- **Zero device writes**: All commands read via stdout directly to your computer.
- **No unrelated personal data**: Unrelated app logs, contacts, messages, installed third-party apps, IMEI, and device serial numbers are excluded or masked.
- **Sensitive identifier masking**: Explicit `IDm`, `NFCID2`, `SPAD0`, `CPLC`, `Chip UID`, `ICCID`/`IMSI`/`IMEI`, `MAC`, email addresses, and `adb` serial numbers are masked before packaging, while static `.conf` protocol flags (such as `HOST_LISTEN_TECH_MASK` and `NXP_RF_CONF_BLK_*`) are preserved for compatibility analysis.
- You are encouraged to inspect the files inside the archive before attaching it to a public GitHub issue or community thread.

## Submitting Your Survey

1. Open a new issue using the **Non-APAC HCE-F Device Survey** template on GitHub (or share the ZIP in the community thread as instructed).
2. Attach `konamiku-hcef-survey-YYYYMMDD-HHMMSS.zip` to the issue.
