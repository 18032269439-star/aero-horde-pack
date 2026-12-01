#!/usr/bin/env python3
"""把本仓库内容组装成 PCL 可导入的整合包文件 AeroHordePack-1.1.0.mrpack。
用法: python3 build.py  (在仓库根目录运行, 需要 Python 3)"""
import os, zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "AeroHordePack-1.1.0.mrpack")

with zipfile.ZipFile(OUT, "w", zipfile.ZIP_DEFLATED) as z:
    z.write(os.path.join(HERE, "modrinth.index.json"), "modrinth.index.json")
    ov = os.path.join(HERE, "overrides")
    for root, _, files in os.walk(ov):
        for fn in files:
            full = os.path.join(root, fn)
            rel = os.path.relpath(full, ov)
            z.write(full, f"overrides/{rel}")
print("已生成:", OUT)
print("把这个 .mrpack 文件拖进 PCL 窗口即可自动安装 NeoForge 并下载全部模组。")
