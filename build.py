#!/usr/bin/env python3
"""用本仓库内容重新组装整合包文件 AeroHordePack-1.1.10.rebuilt.mrpack（输出另存，不覆盖发布版）。
用法: python3 build.py  (在仓库根目录运行, 需要 Python 3)

5 个自制/修改过的二进制文件（见 custom-files.sha256.txt）现在也在 git 仓库的 overrides/ 里。
overrides/config/hordes/ 下另有 17 个“尸潮配置参考副本”（尸潮模组自带的默认文本），
发布的 1.1.10 .mrpack 里没有它们，所以本脚本会跳过，保证重建出的文件与发布版内容一致。
仓库根目录的 AeroHordePack-1.1.10.mrpack 就是发布版。"""
import os, sys, zipfile, hashlib, re

# 仓库里保留、但不放进发布 .mrpack 的尸潮配置参考副本
REFERENCE_ONLY = {
    "config/hordes/assets/hordes/attributes.json",
    "config/hordes/assets/hordes/lang/en_us.json",
    "config/hordes/assets/hordes/lang/ru_ru.json",
    "config/hordes/assets/hordes/lang/zh_cn.json",
    "config/hordes/assets/hordes/sounds.json",
    "config/hordes/assets/hordes/textures/mob_effect/infected.png.mcmeta",
    "config/hordes/data/hordes/horde_data/scripts/default.json",
    "config/hordes/data/hordes/horde_data/tables/drowned.json",
    "config/hordes/data/hordes/horde_data/tables/illagers.json",
    "config/hordes/data/hordes/horde_data/tables/mixed_mobs.json",
    "config/hordes/data/hordes/horde_data/tables/skeletons.json",
    "config/hordes/data/hordes/infection/infection_conversions.json",
    "config/hordes/data/hordes/infection/infection_entities.json",
    "config/hordes/data/hordes/infection/wearables_protection.json",
    "config/hordes/data/hordes/tags/worldgen/biome/husk_player_spawn_biomes.json",
    "config/hordes/hordes-info.json",
    "config/hordes/pack.mcmeta",
}

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "AeroHordePack-1.1.10.rebuilt.mrpack")  # 不覆盖仓库里的发布版

missing = []
for line in open(os.path.join(HERE, "custom-files.sha256.txt"), encoding="utf-8"):
    m = re.match(r"([0-9a-f]{64})  (\S.*?)  \(\d+ bytes\)\s*$", line)
    if not m:
        continue
    want, rel = m.groups()
    p = os.path.join(HERE, *rel.split("/"))
    if not os.path.isfile(p):
        missing.append(rel); continue
    if hashlib.sha256(open(p, "rb").read()).hexdigest() != want:
        sys.exit("校验失败（文件与发布版不一致）: " + rel)
if missing:
    sys.exit("缺少自制文件（可从仓库根目录的 AeroHordePack-1.1.10.mrpack 里解出 overrides/ 对应文件）:\n  " + "\n  ".join(missing))

with zipfile.ZipFile(OUT, "w", zipfile.ZIP_DEFLATED) as z:
    z.write(os.path.join(HERE, "modrinth.index.json"), "modrinth.index.json")
    ov = os.path.join(HERE, "overrides")
    for root, _, files in os.walk(ov):
        for fn in sorted(files):
            full = os.path.join(root, fn)
            rel = os.path.relpath(full, ov).replace(os.sep, "/")
            if rel in REFERENCE_ONLY:
                continue
            z.write(full, f"overrides/{rel}")
print("已生成:", OUT)
print("把这个 .mrpack 文件拖进 PCL 窗口即可自动安装 NeoForge 并下载全部模组。")
