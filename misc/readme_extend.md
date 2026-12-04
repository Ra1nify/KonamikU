# KonamikU Protocol & Emulation Parameters Guide

This supplemental document explains the underlying mechanisms, protocol layers, and practical effects of the FeliCa / HCE-F emulation parameters exposed in KonamikU: **`012E / 02FE` (IDm Head)**, **`PMm`**, **`Response Format`**, **`Vendor / Issuer DFC`**, and **`SPAD0`**.

---

## 1. FeliCa / HCE-F Transaction Overview

A standard FeliCa (NFC-F, JIS X 6319-4) card transaction runs in two distinct phases:

1. **Phase 1: Polling (`SENSF_REQ` / `SENSF_RES`)**
   - The reader broadcasts a `SENSF_REQ` polling command containing a target **System Code** (such as wildcard `FFFF` or FeliCa Lite-S `88B4`).
   - The phone's NFC controller (NFCC / NCI firmware layer) responds directly with `SENSF_RES`, carrying:
     - **8-byte `IDm` (`NFCID2`)**
     - **8-byte `PMm` (Manufacture Parameter)**
   - This phase is handled completely by the **NFCC hardware and `com.android.nfc` routing table**; the app's `HostNfcFService` is not invoked yet.

2. **Phase 2: Block Data Exchange (`0x06 Read` / `0x08 Write`)**
   - Once the reader receives the `IDm`, readers that verify card memory send commands such as `Read Without Encryption (0x06)` targeting specific 16-byte blocks (e.g., `0x00 SPAD0`, `0x82 ID`, `0x83 D_ID`).
   - Android binds `HostNfcFService` (`EmuCard.processNfcFPacket`) and forwards these frames to KonamikU to construct the response packet.

> **Answering NFC-F only.** A phone with HCE services (payment apps, digital keys, nearby sharing) also answers NFC-A polls with ISO-DEP. Readers that poll both A and F pick whichever answers first, and A usually wins, so the FeliCa exchange never starts. On Android 15+, while a card is active and KonamikU is in the foreground, the app calls `NfcAdapter.setDiscoveryTechnology` so the phone listens on NFC-F only and stops polling for tags; leaving the app restores the system default, and with background emulation the phone keeps answering A as well. Android 14 and older have no such API: there the LSPosed module does the same inside the NFC service whenever KonamikU's card emulation is enabled, background emulation included. Without the module these versions keep answering A.

> **MIUI card pop-up.** On Chinese MIUI builds with the card emulation location set to the secure element, every reader field opens Mi Wallet's swipe-card screen. That takes KonamikU out of the foreground, Android then disables its card emulation mid-read, and a door card in the secure element answers instead. While KonamikU's card emulation is enabled, the LSPosed module stops the NFC service from opening that screen.

---

## 2. Parameter Details

### 1. IDm Head Override: `012E` vs. `02FE`

#### Mechanism
- A FeliCa `IDm` (referred to as `NFCID2` in Android APIs) is **8 bytes (16 hex characters)**. The first 2 bytes (4 hex chars) identify the manufacturer/specification prefix, and the remaining 6 bytes (12 hex chars) identify the card.
- **`012E`**: The standard prefix commonly used on physical FeliCa Lite-S / Amusement IC cards (e.g., physical e-amusement pass or Aime cards).
- **`02FE`**: The **reserved HCE-F prefix** defined by AOSP. `NfcFCardEmulation.isValidNfcid2()` strictly requires third-party HCE-F services to register an `NFCID2` starting with `02FE`, rejecting any other prefix on unpatched stock ROMs.

#### Behavior in KonamikU
- **`012E` (Original / No Fallback)**: Registers the card's real `IDm` (e.g., `012E...`) directly as the RF `NFCID2`.
  - **Requirement**: Requires an active Xposed/LSPosed hook bypassing `isValidNfcid2()` inside `com.android.nfc` (or a ROM that natively permits `012E`).
  - **Use case**: Readers that strictly check the RF `IDm` prefix in `SENSF_RES` and reject `02FE`.
- **`02FE` (Compat Mode)**: Preserves the last 12 hex digits and replaces only the first 4 hex digits of the RF `NFCID2` with `02FE` (`toCompatIdm()`), allowing registration on stock Android. Meanwhile, the **real `IDm` is still preserved inside Block `0x82` and Block `0x83`**.
  - **Requirement**: **No Root / No Xposed required**; works on any device with `android.hardware.nfc.hcef`.
  - **Use case**: Unrooted devices and readers that identify cards via block data or the trailing 12 hex digits.

> **Note on System Code (`88B4` vs. `4000`)**: Similarly, stock AOSP `NfcFCardEmulation.isValidSystemCode()` only accepts `4000`–`4FFF` (excluding `4*FF`), rejecting the FeliCa Lite-S system code `88B4`. With Xposed active, KonamikU registers `88B4`; on stock devices where `88B4` is rejected, KonamikU automatically falls back to `4000` so readers polling with wildcard `FFFF` can still route to the app. (Readers that poll exclusively for `88B4` without `FFFF` will not receive a `SENSF_RES` on unhooked stock Android.)

---

### 2. PMm (Manufacture Parameter) & PMm Tool

#### Mechanism
- `PMm` is an 8-byte manufacturing parameter returned in `SENSF_RES`. Bytes `0..1` represent the IC code, and bytes `2..7` specify maximum response time parameters.
- Standard FeliCa / KONAMI-compatible `PMm` bytes are **`00 F1 00 00 00 01 43 00`**.
- When Android pushes HCE-F configuration down to the NFC controller (via `t3tPmm-filter` in `hce_f_service.xml` or NCI `SET_CONFIG`), devices commonly supply `FF FF FF FF FF FF FF FF` or OEM placeholder bytes. Strict card readers can reject the card during Phase 1 before ever issuing a `0x06 Read`.

#### Implementation in KonamikU (`libpmm.so` & `NCI PMm Snapshot`)
- **Why app-layer changes alone aren't enough**: Phase 1 `SENSF_RES` is sent directly by the NFC controller firmware before the app is bound. Writing `00F1000000014300` into Block `0x83 (D_ID)` does not change the `PMm` sent over RF during polling.
- **Native Hook**: When the Xposed module and **PMm Tool** are enabled, `libpmm.so` uses ShadowHook inside `com.android.nfc` to hook `nfa_dm_check_set_config`. Whenever the NFC stack submits an NCI `SET_CONFIG` TLV buffer containing `LF_T3T_PMM` (`51 08` + 8 bytes) or an `FF*8` placeholder, it patches those 8 bytes in place to `00 F1 00 00 00 01 43 00`.
- **What `NCI PMm Snapshot` is**: It is a diagnostic snapshot captured by `libpmm.so` during local `SET_CONFIG` interception (formatted as `len=... <original 8 bytes> -> 00F1000000014300`, or `(bypass)` when disabled). It verifies whether the native hook intercepted the device's NFCC config, and does **not** come from external readers or contain card IDs.

---

### 3. Response Format (`FeliCa` vs. `Native`)

#### Mechanism
During Phase 2, commands addressed to the active `NFCID2` arrive at `EmuCard.processNfcFPacket()`:

- **`FeliCa (0x82/0x83)` (Default, Recommended)**
  - KonamikU intercepts FeliCa read/write commands in user space:
    - On **`0x06 Read`**: Builds a standard `0x07 Read Response` (status flags `00 00`) from `felica_template.json` overlaid with runtime block overrides (`0x00 SPAD0`, `0x82 ID`, `0x83 D_ID`).
    - On **`0x08 Write`**: Returns a standard `0x09 Write Response` (`00 00`).
  - **Requirements**: Pure user-space HCE-F; **no Root or Xposed required**.

- **`Native (0x06/0x08)` (Pass-through / No App Response)**
  - `processNfcFPacket()` immediately returns `null`, leaving read/write commands unanswered by the app.
  - **Use case**: Readers that only inspect `IDm` from Phase 1 `SENSF_RES` without reading blocks, or testing raw lower-layer controller behavior. Readers expecting block `0x82`/`0x00` data will time out or fail under this mode.

---

### 4. Vendor / Issuer DFC (Block `0x82`)

#### Mechanism
- In the FeliCa Lite-S memory map, **Block `0x82` (`ID` block, 16 bytes)** is structured as:
  - Bytes `0..7`: The card's **real 8-byte `IDm`** (even when RF polling uses the `02FE` fallback head).
  - Bytes `8..9`: **DFC (Data Format Code)**, a 2-byte vendor/issuer identifier.
  - Bytes `10..15`: Remaining template bytes.
- Built-in presets in KonamikU:
  - `NONE`: `0000` (Default)
  - `KONAMI`: `0068`
  - `SEGA`: `0078`
  - `BANDAI`: `002A`
  - `TAITO`: `0079`

#### Purpose
- Allows readers that inspect Block `0x82` bytes `8..9` (beyond just the RF `IDm`) to recognize the emulated card as belonging to a specific arcade/vendor ecosystem.
- **Requirements**: Pure block payload returned by `0x06 Read` (effective when `Response Format = FeliCa`); **no Root or Xposed required**.

---

### 5. SPAD0 (Scratch Pad 0, Block `0x00`)

#### Mechanism
- In FeliCa Lite-S, **Blocks `0x00`–`0x0D` form the user Scratch Pad (`SPAD0`–`SPAD13`)**, 16 bytes (32 hex chars) per block.
- **`SPAD0` corresponds to Block `0x00`**.
- By default, `SPAD0` is all zeroes (`00 * 16`). If a 32-hex-character payload is configured on a card, `FelicaCard.buildBlocks()` overrides `blocks[0x00]` with those 16 bytes.

#### Purpose
- Some readers and proprietary card systems read `Block 0x00 (SPAD0)` during Phase 2 to check magic headers, card format versions, or issuer metadata. When cloning/emulating such a card, paste the 32-hex `SPAD0` dump read from the original card.
- **Requirements**: Pure block payload returned by `0x06 Read` (effective when `Response Format = FeliCa`); **no Root or Xposed required**.

---

## 3. Quick Reference Matrix

| Parameter | Protocol Layer / Location | Works Without Root/Xposed? | Primary Purpose |
| --- | --- | --- | --- |
| **IDm Head (`02FE`)** | Phase 1 `SENSF_RES` RF `NFCID2` (real `IDm` kept in `0x82`/`0x83`) | Yes | Standard AOSP-compatible HCE-F mode |
| **IDm Head (`012E`)** | Phase 1 `SENSF_RES` RF `NFCID2` | No (requires Xposed or permissive ROM) | Readers strictly validating `012E` prefix |
| **System Code (`88B4` / `4000`)** | Phase 1 `SENSF_REQ` routing | `4000`: Yes / `88B4`: No (needs Xposed) | Exact `88B4` polling vs. `FFFF` wildcard fallback |
| **PMm Tool** | NFCC NCI `SET_CONFIG` (`LF_T3T_PMM`) | No (requires Xposed + NFC restart) | Patches default `FF*8` `PMm` to `00F1000000014300` |
| **Response Format (`FeliCa`)** | Phase 2 `0x06`/`0x08` packet handler | Yes | Emulates FeliCa memory blocks (`0x00`, `0x82`, `0x83`, etc.) |
| **Response Format (`Native`)** | Phase 2 `HostNfcFService` returns `null` | Yes (no block responses) | `IDm`-only polling or low-level pass-through testing |
| **Vendor / Issuer DFC** | Phase 2 Block `0x82`, Bytes `8..9` | Yes (requires `FeliCa` format) | Sets vendor format code (`0068`/`0078`/`002A`/`0079`) |
| **Custom SPAD0** | Phase 2 Block `0x00` (16 bytes / 32 hex) | Yes (requires `FeliCa` format) | Supplies custom Scratch Pad 0 payload |
