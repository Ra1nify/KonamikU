# KonamikU 协议与参数原理说明（补充文档）

本文用于解释 KonamikU 卡片模拟中所涉及的核心 FeliCa / HCE-F 协议参数：**`012E / 02FE`（IDm Head）**、**`PMm`**、**`Response Format`**、**`Vendor / Issuer DFC`** 与 **`SPAD0`** 的底层原理、在通信流程中的位置以及各自作用。

---

## 一、FeliCa / HCE-F 通信流程概览

一次标准的 FeliCa（NFC-F，JIS X 6319-4）读卡交互通常分为两个阶段：

1. **阶段 1：轮询识别（Polling — `SENSF_REQ` / `SENSF_RES`）**
   - 读卡器发出 `SENSF_REQ`（携带目标 `System Code`，如通配 `FFFF` 或 FeliCa Lite-S `88B4`）。
   - 手机 NFC 控制器（NFCC / NCI 固件层）直接应答 `SENSF_RES`，返回：
     - **8 字节 `IDm`（NFCID2）**
     - **8 字节 `PMm`（Manufacture Parameter）**
   - 此阶段由 **NFC 控制器芯片与 `com.android.nfc` 底层路由**直接完成，不会唤醒应用层的 `HostNfcFService`。

2. **阶段 2：块读写交互（Data Exchange — `0x06 Read` / `0x08 Write`）**
   - 读卡器拿到 `IDm` 后，若需要验证卡内数据，会继续发送 `Read Without Encryption (0x06)` 等指令读取指定 Block（如 `0x00 SPAD0`、`0x82 ID`、`0x83 D_ID`）。
   - 系统通过 `HostNfcFService`（`EmuCard.processNfcFPacket`）将指令转发给 KonamikU 应用层处理并返回响应帧。

> **只以 NFC-F 应答**：手机上有 HCE 服务（支付应用、数字钥匙、互传等）时，也会以 ISO-DEP 应答 NFC-A 轮询。同时轮询 A 和 F 的读卡器会选先应答的那个，通常是 A，FeliCa 交互就不会开始。Android 15+ 上，卡片激活且 KonamikU 在前台时，应用调用 `NfcAdapter.setDiscoveryTechnology`，让手机只监听 NFC-F，同时停止读取标签；离开应用后恢复系统默认，开启后台模拟时手机仍会应答 A。Android 14 及以下没有这个 API，改由 LSPosed 模块在 NFC 服务内做同样的限制：只要 KonamikU 的卡模拟处于启用状态就生效，后台模拟也包括在内。没有模块时，这些版本仍会应答 A。

> **MIUI 刷卡弹窗**：国行 MIUI 把卡片模拟位置设为安全芯片时，每次靠近读卡器都会弹出小米钱包的刷卡界面。KonamikU 因此退到后台，系统随即在读卡中途停用它的卡模拟，改由安全芯片里的门卡应答。KonamikU 的卡模拟处于启用状态时，LSPosed 模块会阻止 NFC 服务弹出这个界面。

---

## 二、各项参数原理与作用

### 1. IDm Head Override：`012E` 与 `02FE`

#### 原理
- `IDm`（Manufacture ID，在 Android API 中称 `NFCID2`）共 **8 字节（16 位 Hex）**，前 2 字节（4 位 Hex）为厂商/规范前缀，后 6 字节（12 位 Hex）为卡号主体。
- **`012E`**：FeliCa Lite-S / Amusement IC 等实体卡片常见的标准前缀（例如实体 e-amusement pass、Aime 等卡片常见前缀）。
- **`02FE`**：Android AOSP 标准 **HCE-F 保留前缀**。在 `NfcFCardEmulation.isValidNfcid2()` 中，原生 AOSP 硬性规定：第三方 HCE-F 应用注册的 `NFCID2` **必须以 `02FE` 开头**，否则直接拒绝。

#### KonamikU 中的行为与作用
- **`012E`（无降级模式）**：直接把卡片真实 `IDm`（如 `012E...`）注册给系统 `NFCID2`。
  - **依赖条件**：需要激活 Xposed/LSPosed 模块 Hook 掉 `com.android.nfc` 中的 `isValidNfcid2()`（或设备本身 ROM 原生放行 `012E`）。
  - **适用场景**：读卡器严格校验射频层 `IDm` 前缀、只识别 `012E` 而拒绝 `02FE` 的机台或软件。
- **`02FE`（兼容模式）**：保持卡号后 12 位不变，仅将射频注册的 `NFCID2` 头 4 位替换为 `02FE`（`toCompatIdm()`），使其通过原生 Android 校验；同时在卡片内部的 **Block `0x82` / `0x83` 中仍然保留原始真实 `IDm`**。
  - **依赖条件**：**无需 Root / 无需 Xposed**，所有支持 `android.hardware.nfc.hcef` 的设备均可使用。
  - **适用场景**：无 Root 设备使用，以及支持通过块数据或后 12 位识别卡号的读卡器。

> **补充（System Code `88B4` / `4000`）**：与 `isValidNfcid2` 同理，原生 AOSP `isValidSystemCode()` 仅允许 `4000`–`4FFF`（排除 `4*FF`），会拒绝 FeliCa Lite-S 的 `88B4`。有 Xposed Hook 时 KonamikU 会注册 `88B4`；无 Hook 被拒绝时自动回退注册 `4000`，以配合采用通配符 `FFFF` 轮询的读卡器正常工作（若读卡器仅发送精确的 `88B4` 轮询而不发 `FFFF`，则在无 Hook 的原生系统上 NFCC 不会响应）。

---

### 2. PMm（Manufacture Parameter）与 PMm Tool

#### 原理
- `PMm` 是 FeliCa 的 8 字节制造参数，前 2 字节表示 IC 类型码（IC Code），后 6 字节表示各指令的响应时间参数（Maximum Response Time）。
- 标准 FeliCa / KONAMI 常见参数为 **`00 F1 00 00 00 01 43 00`**。
- Android 在向 NFC 芯片下发 HCE-F 配置时，框架层（`hce_f_service.xml` 的 `t3tPmm-filter`）或底层 NCI `SET_CONFIG` 默认往往发送 **`FF FF FF FF FF FF FF FF`** 或芯片默认占位值，部分严格校验 `PMm` 的读卡器在第一阶段收到不合法 `PMm` 时就会直接报错或拒识，甚至根本不会进入第二阶段的块读取。

#### KonamikU 中的实现（`libpmm.so` + `NCI PMm Snapshot`）
- **为什么只改应用层不够**：第一阶段 `SENSF_RES` 由 NFC 控制器直接发出，不经过应用层；即使 Block `0x83 (D_ID)` 后 8 字节写了正确的 `00F1000000014300`，第一阶段空口包里的 `PMm` 依然取决于芯片配置。
- **Native Hook 原理**：激活 Xposed 模块并开启「PMm Tool」后，`libpmm.so` 会通过 ShadowHook 挂载到 `com.android.nfc` 进程加载的 NCI 原生库（Hook `nfa_dm_check_set_config`），在系统向芯片提交 NCI `SET_CONFIG` TLV 参数时，定位 `LF_T3T_PMM` 标签（`51 08` + 8 字节）或 `FF*8` 占位，将其替换为 `00 F1 00 00 00 01 43 00`。
- **`NCI PMm Snapshot` 是什么**：它是 Native Hook 在拦截 `SET_CONFIG` 时记录的**本机芯片配置快照**（格式如 `len=... <原始8字节> -> 00F1000000014300`），用来确认 `libpmm.so` 是否成功拦截并改写了系统发往 NFC 芯片的配置，并非读卡器发来的数据。

---

### 3. Response Format（应答格式：`FeliCa` 与 `Native`）

#### 原理
在阶段 2 中，当读卡器向已经应答的 `NFCID2` 发送 `0x06 Read` / `0x08 Write` 指令时，数据包会进入 `EmuCard.processNfcFPacket()`：

- **`FeliCa (0x82/0x83)`（默认，推荐）**
  - 由 KonamikU 主动接管并解析 FeliCa 读写指令帧：
    - 收到 `0x06 Read`：从模板 `felica_template.json` 与当前卡片配置构造标准 `0x07 Read Response`（状态标志 `00 00`，依次填充请求的 16 字节块数据，包括被覆写的 `0x00 SPAD0`、`0x82 ID`、`0x83 D_ID`）。
    - 收到 `0x08 Write`：返回标准 `0x09 Write Response`（状态标志 `00 00`）。
  - **特点**：完整模拟 FeliCa Lite-S 块存储结构，**不依赖 Root/Xposed**。

- **`Native (0x06/0x08)`（透传 / 不回包模式）**
  - `processNfcFPacket()` 直接 `return null`，应用层不再构造和回复 `0x07`/`0x09` 数据帧（交由系统/控制器处理或超时丢弃）。
  - **特点**：适用于只需在阶段 1 `SENSF_RES` 中返回 `IDm`、无需读取卡片内部块数据，或排查底层控制器原生行为的测试场景；若读卡器必须读取 `0x82`/`0x00` 块，使用此模式会导致读卡无数据。

---

### 4. Vendor / Issuer DFC（发行商 DFC，Block `0x82`）

#### 原理
- 在 FeliCa Lite-S 内存映射中，**Block `0x82`（`ID` 块，16 字节）** 的结构为：
  - Bytes `0..7`：卡片的 **真实 8 字节 `IDm`**（即便射频层走 `02FE` 兼容头，这里也写入真实 `IDm`）。
  - Bytes `8..9`：**DFC（Data Format Code）**，共 2 字节，用于标识发卡商/卡种规格。
  - Bytes `10..15`：其余固定填充字节（沿用模板）。
- KonamikU 内置了常见厂商对应的 DFC 预设：
  - `NONE`：`0000`（默认，保持空白）
  - `KONAMI`：`0068`
  - `SEGA`：`0078`
  - `BANDAI`：`002A`
  - `TAITO`：`0079`

#### 作用
- 当读卡器读取 Block `0x82` 校验卡片归属与格式代码（而非仅读取空口 `IDm`）时，正确的 `Issuer DFC` 能让机台将其识别为对应厂商发行的合法卡片。
- **依赖条件**：纯应用层块响应数据，仅在 `Response Format = FeliCa` 时随 `0x06 Read` 返回，无需 Root / Xposed。

---

### 5. SPAD0（Scratch Pad 0，Block `0x00`）

#### 原理
- 在 FeliCa Lite-S 规范中，**Block `0x00` ~ `0x0D` 为通用用户读写区（Scratch Pad，`SPAD0`–`SPAD13`）**，每块 16 字节（32 位 Hex）。
- **`SPAD0` 即 Block `0x00`**，是很多业务系统存放卡片头部信息、版本号或兼容标识的首块位置。
- 在 KonamikU 中，`SPAD0` 默认全部为 `00`（16 字节全零）；如果用户在单卡配置中填写了 32 位 Hex，运行时 `FelicaCard.buildBlocks()` 会将这 16 字节覆写到 `blocks[0x00]`。

#### 作用
- 部分读卡器或专有协议会在阶段 2 读取 `Block 0x00 (SPAD0)` 并校验其中的固定魔数、卡面属性或派生数据。遇到此类机台时，可将实体卡读出的 `SPAD0` 32 位 Hex 填入该卡片配置中。
- **依赖条件**：纯应用层块数据，仅在 `Response Format = FeliCa` 时有效，无需 Root / Xposed。

---

## 三、参数快速对照表

| 参数 | 所在层级 / 协议位置 | 无 Root/Xposed 是否可用 | 主要用途 |
| --- | --- | --- | --- |
| **IDm Head (`02FE`)** | 阶段 1 `SENSF_RES` 射频注册（+ Block `0x82`/`0x83` 保留真 IDm） | ✅ 可用 | 原生 Android 标准兼容模式 |
| **IDm Head (`012E`)** | 阶段 1 `SENSF_RES` 射频注册 | ❌ 需 Xposed（或 ROM 原生支持） | 通过严格校验 `012E` 前缀的读卡器 |
| **System Code (`88B4` / `4000`)** | 阶段 1 `SENSF_REQ` 路由过滤 | `4000` ✅ / `88B4` ❌ 需 Xposed | `88B4` 精确轮询 vs `4000` 匹配 `FFFF` 通配 |
| **PMm Tool** | NFC 芯片 NCI `SET_CONFIG` (`LF_T3T_PMM`) | ❌ 需 Xposed + 重启 NFC | 修复 `FF*8` 默认 PMm 被严格读卡器拒识问题 |
| **Response Format (`FeliCa`)** | 阶段 2 `0x06`/`0x08` 帧处理 | ✅ 可用 | 在应用层完整返回 `0x00`/`0x82`/`0x83` 等块数据 |
| **Response Format (`Native`)** | 阶段 2 `HostNfcFService` 返回 `null` | ✅ 可用（不回块帧） | 仅做阶段 1 `IDm` 应答或底层透传测试 |
| **Vendor / Issuer DFC** | 阶段 2 Block `0x82` Bytes `8..9` | ✅ 可用（需 `FeliCa` 格式） | 模拟不同厂商卡片标识（Konami/SEGA/Bandai/Taito） |
| **Custom SPAD0** | 阶段 2 Block `0x00`（16 字节 / 32 Hex） | ✅ 可用（需 `FeliCa` 格式） | 模拟校验 Scratch Pad 0 首块内容的读卡器 |
