# KonamikU

> Extend NFC Capabilities

![minSdk](https://img.shields.io/badge/minSdk-31-blue)
![targetSdk](https://img.shields.io/badge/targetSdk-37-blue)
![ABI](https://img.shields.io/badge/abi-arm64--v8a-blue)
![Root](https://img.shields.io/badge/root-optional-orange)
![Xposed](https://img.shields.io/badge/xposed-optional-orange)
![License](https://img.shields.io/badge/license-GPL--3.0-green)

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

## Screenshots

<p align="center" title="COUI-Kit">
  <img src="https://github.com/user-attachments/assets/4209f453-242b-4824-9c1f-44ef37b0fcd4" width="32%" alt="cards" />
  <img src="https://github.com/user-attachments/assets/a516f134-9792-4c39-b86a-a48435d5a16a" width="32%" alt="tools" />
  <img src="https://github.com/user-attachments/assets/27026914-c8c3-421b-81ea-aa2a7bbc7895" width="32%" alt="Settings" />
</p>
<p align="center" title="M3E">
  <img src="https://github.com/user-attachments/assets/c9eece9e-e4cd-49f1-8a6e-f869ec0daec1" width="32%" alt="cards" />
  <img src="https://github.com/user-attachments/assets/c7b59c88-e594-4bab-aebd-8e2b2e06cb27" width="32%" alt="tools" />
  <img src="https://github.com/user-attachments/assets/7232cac0-06f5-4fb5-978d-f15610a30da3" width="32%" alt="Settings" />
</p>

## Features

| Feature | Details |
| --- | --- |
| FeliCa emulation | Read, save, search, import/export, emulate (`88B4` / `FFFF`) |
| Per-card config | IDm head (`012E` / `02FE`), response format (native / FeliCa), issuer DFC, SPAD0 |
| Xposed + native PMm hook | `libxposed` API 102, DexKit, ShadowHook (`libpmm.so`) |
| ID converter & diagnostics | IDm / Konami ID / Amusement IC access code; NCI PMm snapshot; FeliCa frames |
| Dual UI | Material You (Expressive) and COUI-Kit (Native / Monet) |
| Status indicators | NFC, Root, Xposed |
| Background emulation & updates | Foreground/live update notifications; GitHub Releases updater with mirrors |
| Languages | en, zh-CN, zh-HK/TW, ja, ko, fr |

## Requirements

| Requirement | Notes |
| --- | --- |
| Android 12+ | API 31+, `arm64-v8a` |
| HCE-F / NFC-F device | `android.hardware.nfc.hcef` |
| Root | Optional; NFC service restart and hardware node detection |
| LSPosed | Optional; unlocks `012E` head and PMm injection on restricted ROMs |


## FAQ

> **What is HCE-F / NFC-F and how do I check if my device supports it?**  
> See Android's official documentation: https://source.android.com/docs/core/connect/felica

> **Do I need Root/LSPosed for `02FE`?**  
> No. Any device with standard Android HCE-F support can use `02FE` without Root or LSPosed. `012E` requires either native ROM support or an active LSPosed module on an HCE-F-capable device.


## Credits

- Inspiration: **[AICEmu](https://github.com/tqlwsl/aicemu)**, **[eAMEMu_RN](https://github.com/juchan1220/eAMEMu_RN)**
- Native Inline Hooking: **[ShadowHook](https://github.com/bytedance/android-inline-hook)**
- Dynamic DEX Resolution: **[DexKit](https://github.com/LuckyPray/DexKit)**
- COUI Compose Kit: **[COUI-Kit](https://github.com/ItosEO/COUI-Kit)**


## License

KonamikU is licensed under **GNU GPL v3.0** — see [LICENSE](LICENSE).

**ShadowHook** (`com.bytedance.android:shadowhook`) is licensed by ByteDance under the **MIT License** — see [ShadowHook/LICENSE](https://github.com/bytedance/android-inline-hook/blob/main/LICENSE).
