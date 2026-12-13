#!/usr/bin/env python3
"""用本仓库内容重新组装整合包文件 AeroHordePack-1.1.10.rebuilt.mrpack（输出另存，不覆盖发布版）。
用法: python3 build.py  (在仓库根目录运行, 需要 Python 3)

5 个自制/修改过的二进制文件（见 custom-files.sha256.txt）现在也在 git 仓库的 overrides/ 里。
overrides/config/hordes/ 是尸潮配置的完整一套（36 个文件，含版本标记 hordes-info.json、
贴图和音效），必须整套进包：尸潮模组找不到版本标记文件时，会把已有配置备份后删掉、
重新生成默认配置，整合包改过的波次表等会被冲掉。
仓库根目录的 AeroHordePack-1.1.10.mrpack 就是发布版。"""
import os, sys, zipfile, hashlib, re

# 尸潮配置必须整套齐全（36 个文件），缺任何一个都会让全新安装时配置被重新生成冲掉
HORDES_REQUIRED = 36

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

hordes_dir = os.path.join(HERE, "overrides", "config", "hordes")
hordes_count = sum(len(files) for _, _, files in os.walk(hordes_dir))
if hordes_count != HORDES_REQUIRED or not os.path.isfile(os.path.join(hordes_dir, "hordes-info.json")):
    sys.exit(f"尸潮配置不完整（现有 {hordes_count} 个文件，应为 {HORDES_REQUIRED} 个且含 hordes-info.json）。"
             "缺的文件可从仓库根目录的 AeroHordePack-1.1.10.mrpack 里解出 overrides/config/hordes/ 对应文件补齐。")

with zipfile.ZipFile(OUT, "w", zipfile.ZIP_DEFLATED) as z:
    z.write(os.path.join(HERE, "modrinth.index.json"), "modrinth.index.json")
    ov = os.path.join(HERE, "overrides")
    for root, _, files in os.walk(ov):
        for fn in sorted(files):
            full = os.path.join(root, fn)
            rel = os.path.relpath(full, ov).replace(os.sep, "/")
            z.write(full, f"overrides/{rel}")
print("已生成:", OUT)
print("把这个 .mrpack 文件拖进 PCL 窗口即可自动安装 NeoForge 并下载全部模组。")
