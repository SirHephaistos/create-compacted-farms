"""Regenerates the optional built-in resource pack "Compacted Farms: 64x" (src/main/resources/resourcepacks/textures_64).

Every mod texture wider than 64 px is downscaled by 2 (128 -> 64) with a box filter, keeping RGBA, at the same path.
Run after art changes:  python tools/gen_texture_pack_64.py
"""
import json
import os
import shutil

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "createcompactedfarms")
PACK = os.path.join(ROOT, "src", "main", "resources", "resourcepacks", "textures_64")

shutil.rmtree(PACK, ignore_errors=True)
count = 0
for folder, _, files in os.walk(os.path.join(ASSETS, "textures")):
    for name in files:
        if not name.endswith(".png"):
            continue
        src = os.path.join(folder, name)
        img = Image.open(src).convert("RGBA")
        if img.width <= 64:
            continue
        out = os.path.join(PACK, "assets", "createcompactedfarms", os.path.relpath(src, ASSETS))
        os.makedirs(os.path.dirname(out), exist_ok=True)
        img.resize((img.width // 2, img.height // 2), Image.BOX).save(out)
        if os.path.exists(src + ".mcmeta"):
            shutil.copy(src + ".mcmeta", out + ".mcmeta")
        count += 1

with open(os.path.join(PACK, "pack.mcmeta"), "w", encoding="utf-8") as f:
    json.dump({"pack": {"pack_format": 15, "description": "Compacted Farms: 64x textures (lighter on VRAM)"}}, f)
shutil.copy(os.path.join(ASSETS, "icon.png"), os.path.join(PACK, "pack.png"))
print(f"{count} textures written to {os.path.relpath(PACK, ROOT)}")
