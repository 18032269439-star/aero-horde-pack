# 航空机甲×枪械×尸潮整合包（MC 1.21.1 NeoForge）

当前版本：**1.1.8**　｜　Minecraft 1.21.1　｜　NeoForge 21.1.265　｜　机械动力（Create）锁定 6.0.10

机械动力航空学 + Sable 物理 + Let it Walk 机甲 + TaCZ 枪械（生死狙击 / EMX 电磁 / MS-Mobius / Far Cry / Weapons and Tactics 枪包）+ The Hordes 尸潮 + Champions 星级精英 + Mutant Monsters 突变体，另含 JEI、Jade、精妙存储与背包、Xaero 地图、FTB 任务书、性能优化等常用模组。

## 安装（PCL 启动器）

把发布的 `AeroHordePack-1.1.8.mrpack` 拖进 PCL 窗口，或在「下载 → 整合包 → 导入」里选它。启动器会自动安装 NeoForge 21.1.265，并按清单下载全部模组和枪包。

## 本仓库是什么（给 AI / 脚本）

本仓库是整合包的 Modrinth 格式（.mrpack）源码：

- `modrinth.index.json` —— 整合包清单：66 个文件的下载地址（Modrinth CDN / CurseForge 直链）、SHA1/SHA512 校验值、文件大小、依赖。
- `overrides/` —— 随包落地的配置文本（键位 options.txt、尸潮配置、FTB 任务书、击杀图标配置、中文安装说明）。
- `custom-files.sha256.txt` —— 4 个自制/修改过的二进制文件的校验值（见下）。
- `build.py` —— 组装脚本：`python3 build.py` → `AeroHordePack-1.1.8.mrpack`。

**自制二进制文件不放在 git 里**（只含在发布的 .mrpack 的 `overrides/` 中）：
`mods/aerohordecure-1.0.4.jar`（自制：解毒剂/火药配方）、`mods/aerominer-1.0.1.jar`（自制：数字型采矿机）、
`resourcepacks/航空尸潮汉化补丁.zip`（汉化补丁）、`tacz/[CC 0]生死狙击英雄级武器v1.4.1.zip`（修复版枪包）。
要用 `build.py` 自己组装，先把它们从发布的 .mrpack 里解出来放到对应位置，脚本会按 `custom-files.sha256.txt` 校验。

## 更新记录

### 1.1.8
- **修复生死狙击枪包**：新版枪械工坊（TaCZ）下枪械工作台/军火库读不出来、造不出枪的问题。清单里不再下载旧版，改用随包的修复版。
- **火药配方**（aerohordecure 1.0.3 → 1.0.4，共 4209 个配方，原来 4206）：
  - 工作台：2 煤炭 + 2 骨粉 + 1 燧石 → 3 火药
  - 搅拌器（不加热）：2 煤炭 + 2 骨粉 → 4 火药
  - 搅拌器（加热）：3 灰烬粉 + 1 煤炭 → 6 火药
- **换掉血腥模组**：移除「Gore and More Redux 断肢血腥」（1.0.18）和「Blood N' Particles 血粒子」（1.4.0，每刻扫描实体较卡），
  换成「简单血液 Simple Blood」1.4.1：受击喷血、血泊、脚印、碎肉，纯客户端视觉，兼容好、BUG 少。设置界面已汉化（汉化补丁新增 639 条翻译，删掉 Gore 的 121 条）。注意：没有「断肢」效果。
- **新增「六五六击杀图标 GD656Killicon」** 1.1.0.020：击杀时弹出击杀图标、分数和连杀，屏幕下方显示「谁 用什么武器 击败了 谁」，有 CF、CS2、战地、PUBG、三角洲等 8 套样式，需客户端和服务端都装。
  已默认打开「禁用 TACZ 原版击杀音效」（`config/gd656killicon/client_config.json`），「TaCZ Kill Feed 击杀播报」保持不变。
  键位：打开设置 = Home，查看计分板 = End（模组默认的 G 与枪械「射击模式」冲突，已改掉）。
- `options.txt` 去掉 Gore 的 F10 按键；`安装说明.txt` 的模组名称和版本号同步更新。

### 1.1.7
- 新增自制模组「数字型采矿机 aerominer 1.0.1」（应力/FE 供能，JEI 可查配方）。
- 新增「航空尸潮汉化补丁」资源包：补全未汉化模组的简体中文（含按键绑定界面）。
- FTB 任务书新增章节 `04b_brass_miner`「黄铜与数字型采矿机」。

### 1.1.4 – 1.1.6
- 新增 FTB Quests 任务书 + FTB Teams（8 章中文引导与进度任务），默认语言改为 `zh_cn`。
- 解毒剂改为「感染精华 → 解毒剂培基 → 解毒剂（培基 + 骨粉）」线，旧玻璃瓶配方删除；空针筒/解毒针筒做法不变。
- 自制模组 aerohordecure 随之升级。

### 1.1.1 – 1.1.3
- 在 1.1.0 的 42 个文件基础上追加 21 个常用模组文件（JEI、Jade、精妙存储/背包、Xaero 地图、性能优化等），Create 仍为 6.0.10。

## 注意

- 不要加 TaCZ Fixes：它与 ParCool 冲突会导致启动崩溃，本包已剔除。
- MS-Mobius 枪包自带的工作台在新版 TaCZ 下无法读取（本体兼容问题），枪械本身不受影响。
- 键位已预先排好冲突（见 `overrides/options.txt` 与 `overrides/安装说明.txt`）。精妙背包默认 B 仍与 ParCool 冲突，请自行改键。
- 枪械「腰射」本身有约 4.5° 散布，近距离偶尔打不中属正常，右键开镜更准。
- 尸潮自带的贴图/音效未随仓库包含（不影响玩法配置）。
