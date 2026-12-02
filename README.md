# 航空机甲×枪械×尸潮整合包（MC 1.21.1 NeoForge）

Create 航空学 + Sable 物理 + Let it Walk 机甲 + TaCZ 枪械（生死狙击 / EMX 电磁 / MS-Mobius / Far Cry / Weapons and Tactics 枪包）+ The Hordes 尸潮 + Champions 星级精英 + Mutant Monsters 突变体，共 38 个模组文件（50 个模组）。

## 给 AI / 脚本的说明（如何拿到整合包文件）

本仓库是这个整合包的 **Modrinth 格式（.mrpack）源码**。清单与全部玩法配置与发布版 .mrpack 一致；仅一处差别：`overrides/config/hordes/assets/` 下尸潮 mod 自带的 15 张默认贴图和 1 个音效文件（约 95KB 二进制）因上传通道只收文本未能包含，不影响波次、感染等任何玩法配置。

- `modrinth.index.json` —— 整合包清单：42 个文件（38 个 mod + 4 个枪包）的下载地址（Modrinth CDN / CurseForge forgecdn 直链）、SHA1/SHA512 校验值、依赖（Minecraft 1.21.1 + NeoForge 21.1.265）。
- `overrides/` —— 需要随包落地的配置文件（键位 options.txt、尸潮完整配置含波次表、布娃娃配置、中文安装说明）。
- `build.py` —— 组装脚本。

生成可导入的整合包只需一步：

```bash
python3 build.py
# 生成 AeroHordePack-1.1.0.mrpack
```

（等价做法：把 `modrinth.index.json` 放在 zip 根目录、`overrides/` 文件夹一并打进 zip，改名为 `.mrpack`。）

## 安装（PCL）

把 `AeroHordePack-1.1.0.mrpack` 拖进 PCL 窗口，或在 PCL 里「下载 → 整合包 → 导入」。
启动器会自动安装 NeoForge 21.1.265，并按清单下载全部 mod 与枪包，导入完成即可游玩。

## 注意

- 不要加 TaCZ Fixes：它与 ParCool 冲突会导致启动崩溃，本包已剔除。
- 生死狙击枪包自带的「军火库」、MS-Mobius 自带工作台在新版 TaCZ 下无法读取（本体兼容问题），枪械本身不受影响。
- 键位已预先排好冲突（见 overrides/options.txt 与 overrides/安装说明.txt）。
