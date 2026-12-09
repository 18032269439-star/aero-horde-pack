#!/usr/bin/env python3
"""把本仓库内容组装成 PCL 可导入的整合包文件 AeroHordePack-1.1.8.mrpack。
用法: python3 build.py  (在仓库根目录运行, 需要 Python 3)

注意：4 个自制/修改过的二进制文件（见 custom-files.sha256.txt）不在 git 仓库里，
需要先放到 overrides/ 对应位置，否则脚本会报错并停止。发布的 .mrpack 里已经包含它们。"""
import os, sys, zipfile, hashlib, re

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "AeroHordePack-1.1.8.mrpack")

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
    sys.exit("缺少自制文件（请从发布的 .mrpack 里的 overrides/ 解出来放到仓库对应位置）:\n  " + "\n  ".join(missing))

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
