# 航空机甲×枪械×尸潮整合包（MC 1.21.1 NeoForge）

当前版本：**1.1.10**　｜　Minecraft 1.21.1　｜　NeoForge 21.1.265　｜　机械动力（Create）锁定 6.0.10

机械动力航空学 + Sable 物理 + Let it Walk 机甲 + TaCZ 枪械（生死狙击 / EMX 电磁 / MS-Mobius / Far Cry / Weapons and Tactics 枪包）+ The Hordes 尸潮 + Champions 星级精英 + Mutant Monsters 突变体，另含 JEI、Jade、精妙存储与背包、Xaero 地图、FTB 任务书、性能优化等常用模组。

## 本仓库是什么

本仓库是整合包 1.1.10 的**完整文件**：发布用的整合包文件、随包附带的全部配置和自制内容、以及两个自制模组的源代码。
第三方模组和枪包（由清单从 Modrinth / CurseForge 下载的那些）不放在仓库里，安装时由启动器自动下载。

### 目录结构

```
AeroHordePack-1.1.10.mrpack   发布版整合包文件（PCL 可直接导入），约 12 MB
modrinth.index.json          整合包清单：66 个第三方文件的下载地址（Modrinth CDN / CurseForge 直链）、校验值、大小
overrides/                   随整合包落地到游戏目录的文件（与 .mrpack 里的 overrides/ 一致）
  options.txt                  预先排好的键位和设置（含击杀图标 Home / End 键位）
  安装说明.txt                  游戏内中文安装说明
  config/ftbquests/            FTB 任务书（8 章中文引导与进度任务）
  config/gd656killicon/        六五六击杀图标配置（已默认关闭 TACZ 原版击杀音效）
  config/hordes-common.toml    尸潮主配置
  config/hordes/               尸潮数据包配置（波次、感染、解毒等）
  config/ragdollmod.toml       布娃娃物理配置
  mods/aerohordecure-1.0.4.jar 自制模组「航空尸潮解毒」：解毒剂系列物品、感染相关、火药/下界合金等配方
  mods/aerominer-1.0.1.jar     自制模组「数字型采矿机」：应力/FE 供能的自动采矿机
  mods/DeltaForce-Melee-Pack-0.2.0-neoforge.jar  三角洲刀包（1.21.1 NeoForge 适配版）：11 把近战刀，含北极星，靠绿葡萄刀包系统
  resourcepacks/航空尸潮汉化补丁.zip  自制汉化补丁资源包：补全未汉化模组的简体中文（含按键绑定界面）
  tacz/[CC 0]生死狙击英雄级武器v1.4.1.zip  修复版生死狙击枪包（补了 1.21.1 的兼容配方格式）
custom-mods/                 两个自制模组的源代码（NeoForge 1.21.1，Gradle）
  aerohordecure/               航空尸潮解毒 1.0.4 源码（含 3 个火药配方）
  aerominer/                   数字型采矿机 1.0.1 源码
build.py                     组装脚本：用仓库内容重新组装 .mrpack（输出 AeroHordePack-1.1.10.rebuilt.mrpack，不覆盖发布版）
custom-files.sha256.txt      自制/修改过的二进制文件及发布版 .mrpack 的 SHA256 校验值
```

说明：
- `overrides/config/hordes/` 是尸潮配置的完整一套（36 个文件，含版本标记 `hordes-info.json`、贴图和音效），整套随整合包一起发布。
  不能只带改动过的 3 个文件（波次表 `tables/default.json`、`immunity_items.json`、`infection_cures.json`）：
  尸潮模组找不到版本标记文件时，会把已有配置备份后删掉、重新生成默认配置，改动会被冲掉。
- 自制模组源码编译时需要的第三方依赖 jar（尸潮、机械动力、JEI 等）没有放进仓库，需要自己放进各自的 `libs/` 文件夹。

## 安装（PCL 启动器）

1. 下载仓库根目录的 `AeroHordePack-1.1.10.mrpack`（或在 Releases 页面下载 v1.1.10 附件）。
2. 把它拖进 PCL 窗口，或在「下载 → 整合包 → 导入」里选它。
3. 启动器会自动安装 NeoForge 21.1.265，并按清单下载全部第三方模组和枪包，同时放入 `overrides/` 里的配置和自制内容。

也可以手动安装：先装好 NeoForge 21.1.265 的 1.21.1 实例，把 `overrides/` 里的内容复制到该实例的游戏目录，再按 `modrinth.index.json` 里的地址下载各个模组和枪包放到对应位置。

## 更新记录

### 1.1.10
- **新增三角洲刀包**（DeltaForce Melee Pack 0.2.0 的 1.21.1 NeoForge 适配版）：11 把近战刀，含「北极星」，在枪械工作台制作，靠绿葡萄（LRTactical）刀包系统。
- **尸潮配置整套随包**：修复全新安装时自定义波次/解毒规则会被尸潮模组重新生成的默认配置冲掉的问题。

### 1.1.9
- **修复「你感到了恐惧，你无法入睡」却没有尸潮的问题**：`config/hordes-common.toml` 里 `hordeEventByPlayerTime` 由 `true` 改为 `false`（尸潮改按世界时间计算）。
  原因：尸潮模组 The Hordes 1.6.3f 在「按玩家游戏时间」模式下，判断能不能睡觉用的是「游玩时间 + 睡觉跳过的时间」，判断尸潮何时开始用的却是只算实际游玩的统计时间，两个计时越睡越对不上，结果就是不让睡觉、尸潮又不来。改成世界时间后两处用同一个时钟。
  改后表现（测试副本实测）：普通夜晚可正常睡觉；尸潮进行中睡觉会提示恐惧；若在尸潮日（世界第 10、20 天……）傍晚睡觉跳过了夜晚，这次尸潮顺延到第二天夜里，那晚提示恐惧、午夜准时来尸潮。
  老存档注意：存档里记着下一次尸潮日；改后若世界天数已超过它，会在接下来的午夜（0 点）连着补发尸潮，补到追平为止（约「世界天数 ÷ 10」次，补发期间的夜里不能睡觉）。
- 其余内容与 1.1.8 完全相同。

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
