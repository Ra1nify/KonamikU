# KonamikU ADB NFC Diagnostic Collector

Cross-platform scripts to collect system-level NFC routing tables (`dumpsys nfc`) and filtered NFC/KonamikU logs over ADB **without root**.

## Prerequisites

1. Enable **USB Debugging** on your Android phone:
   - Go to **Settings → About phone** and tap **Build number** 7 times to unlock Developer options.
   - Go to **Settings → System → Developer options** and turn on **USB debugging**.
2. Have **ADB (Android SDK Platform-Tools)** on your computer:
   - Download from Google: <https://developer.android.com/tools/releases/platform-tools>
   - Extract the ZIP file.
   - Either add `platform-tools` to your system `PATH`, or simply place the script next to `adb` / `adb.exe`.

## Usage

1. In **KonamikU → Settings → Debug → Log Level**, set it to **INFO** (default `NONE` prints no app logs to save battery).
2. Run the script for your OS:

### Windows
Double-click **`collect-nfc-logs.bat`** and follow the on-screen instructions.

### macOS / Linux
Open Terminal in this folder and run:
```bash
bash collect-nfc-logs.sh
```

3. When prompted, activate your card in KonamikU. The script automatically detects the activation event, captures the live NFC routing table, and then asks you to tap the reader 2–3 times before pressing **ENTER**.
4. You can switch **Log Level** back to **NONE** afterwards.

## What It Collects

A single archive (`konamiku-adb-diag-YYYYMMDD-HHMMSS.zip`, or `.tar.gz` if `zip` is unavailable) containing:

- `device_info.txt` — Device model, Android/SDK version, NFC properties, NFC hardware features, and installed KonamikU version.
- `dumpsys_nfc_before.txt` — NFC service & routing table snapshot **before** activating your card.
- `dumpsys_nfc_active.txt` — NFC service & routing table snapshot **while** your card is active.
- `nfc_logcat.txt` — Filtered logcat keeping `com.android.nfc`, `org.cf0x.konamiku`, and NFC/HCE-F/FeliCa/Xposed-related entries.

## Privacy

- Logs from unrelated apps are filtered out before saving.
- Explicit `IDm` / `NFCID2` fields are masked (`02FE********1234`).
- You are still welcome to inspect the `.txt` files inside the archive before uploading to a public GitHub issue.
