# KonamikU

> Extend Android NFC-F / HCE-F Capabilities

## Disclaimer

```
/* Your warranty is now void.
 *
 * I am not responsible for bricked devices, dead SD cards,
 * thermonuclear war, or you getting fired because the alarm app failed. Please
 * do some research if you have any concerns about features included in this ROM
 * before flashing it! YOU are choosing to make these modifications, and if
 * you point the finger at me for messing up your device, I will laugh at you.
 */
```

---

## Features

- **FeliCa Card Emulation (NFC-F / HCE-F)** — Read, save, search, import/export, and emulate FeliCa cards (`88B4` / `FFFF`).
- **4-Spec Per-Card Configuration**
  - **IDm Head Override** (`012E` / `02FE`) — Select the NFCID2 prefix sent to the NFC controller. Auto-defaults based on device `012E` compatibility (stock AOSP allowance or active LSPosed module) on card creation.
  - **Response Format** (`Native 0x06/0x08` / `FeliCa 0x82/0x83`) — Choose between system pass-through or `EmuCard` block-level FeliCa read/write handling.
  - **Issuer DFC** (`Default 0000` / `KONAMI` / `SEGA` / `BANDAI` / `TAITO`) — Inject publisher Data Format Code into `PMm` / Block `0x82`.
  - **SPAD0** (`32-hex` / `Blank`) — Optional custom Scratch Pad 0 block payload.
- **Xposed + Native PMm Hook** — Uses `libxposed` (API 102), `DexKit`, and `ShadowHook` (`libpmm.so`) to bypass `NfcFCardEmulation` system-code/NFCID2 restrictions and patch NCI PMm parameters at runtime.
- **ID Converter & Diagnostics** — Convert between `IDm`, `Konami ID`, and `Amusement IC Access Code`, plus live NCI PMm snapshot and FeliCa frame inspection.
- **Dual Design System UI** — Switch between **Material You** (with Expressive shapes and `MaterialKolor` palettes) and **COUI-Kit** (Native / Monet modes).
- **Status Indicator & Quick Actions** — Live status for **NFC** (`Status`, `HCE-F`, `Runtime`), **Root** (`Version`, `NFC Pid`, `NFC Chip`), and **Xposed** (`Version`, `012E Unlock`, `PMm`).
- **Background Emulation & Updates** — Foreground/Live Update notification controls and GitHub Releases auto-updater with mirror proxy support.
- **6 Languages** — English, 简体中文, 繁體中文 (香港/台灣), 日本語, 한국어, Français.

---

## Requirements

- **Android 12+** (API 31+, `arm64-v8a`)
- **Device with HCE-F / NFC-F support** (`android.hardware.nfc.hcef`)
- **Root** (Magisk / KernelSU / APatch) — optional, enables NFC service restart and hardware node detection
- **LSPosed** (modern `libxposed` API) — optional, unlocks `012E` IDm head and `PMm` injection on restricted ROMs

---

## FAQ

> **What is HCE-F / NFC-F and how do I check if my device supports it?**  
> See Android's official documentation: https://source.android.com/docs/core/connect/felica

> **Do I need Root/LSPosed for `02FE`?**  
> No. Any device with standard Android HCE-F support can use `02FE` without Root or LSPosed. `012E` requires either native ROM support or an active LSPosed module on an HCE-F-capable device.

---

## Credits

- Inspiration: **[AICEmu](https://github.com/tqlwsl/aicemu)**, **[eAMEMu_RN](https://github.com/juchan1220/eAMEMu_RN)**
- Native Inline Hooking: **[ShadowHook](https://github.com/bytedance/android-inline-hook)**
- Dynamic DEX Resolution: **[DexKit](https://github.com/LuckyPray/DexKit)**
- COUI Compose Kit: **[COUI-Kit](https://github.com/ItosEO/COUI-Kit)**

---

## License

KonamikU is licensed under **GNU GPL v3.0** — see [LICENSE](LICENSE).

**ShadowHook** (`com.bytedance.android:shadowhook`) is licensed by ByteDance under the **MIT License** — see [ShadowHook/LICENSE](https://github.com/bytedance/android-inline-hook/blob/main/LICENSE).
