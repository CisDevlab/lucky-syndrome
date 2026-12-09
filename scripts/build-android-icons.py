#!/usr/bin/env python3
"""Rasterise assets/vector/*.svg into Android drawables.

Android cannot load SVG directly and several icons use gradients that need a VectorDrawable
conversion spike, so the MVP ships WebP rasters (development-plan: "raster fallback").
Outputs are checked in under android/app/src/main/res/drawable-nodpi/ as ic_<name>.webp, plus the
adaptive launcher foreground. Requires rsvg-convert and cwebp (brew install librsvg webp).

    python3 scripts/build-android-icons.py
"""
import pathlib
import shutil
import subprocess
import sys
import tempfile

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "assets" / "vector"
OUT = ROOT / "android" / "app" / "src" / "main" / "res" / "drawable-nodpi"
ICON_PX = 192          # 48dp at xxxhdpi; icons render at ≤64dp in the app
LAUNCHER_PX = 432      # 108dp adaptive canvas at xxxhdpi
LAUNCHER_ART_PX = 264  # brand seal inside the 66dp safe zone


def need(tool: str) -> str:
    path = shutil.which(tool)
    if not path:
        sys.exit(f"missing {tool}; install with: brew install librsvg webp")
    return path


def rasterise(svg: pathlib.Path, png: pathlib.Path, size: int) -> None:
    subprocess.run([need("rsvg-convert"), "-w", str(size), "-h", str(size), "-o", str(png), str(svg)], check=True)


def to_webp(png: pathlib.Path, webp: pathlib.Path) -> None:
    subprocess.run([need("cwebp"), "-quiet", "-lossless", "-exact", str(png), "-o", str(webp)], check=True)


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        tmpdir = pathlib.Path(tmp)
        written = []
        for svg in sorted(SRC.glob("*.svg")):
            if svg.stem == "notification-mark":
                continue  # shipped as a hand-converted monochrome VectorDrawable (ic_stat_lucky.xml)
            name = "ic_" + svg.stem.replace("-", "_")
            png = tmpdir / f"{name}.png"
            rasterise(svg, png, ICON_PX)
            to_webp(png, OUT / f"{name}.webp")
            written.append(name)

        seal = tmpdir / "seal.png"
        rasterise(SRC / "brand-seal.svg", seal, LAUNCHER_ART_PX)
        canvas = tmpdir / "launcher.png"
        subprocess.run([
            need("magick"), "-size", f"{LAUNCHER_PX}x{LAUNCHER_PX}", "xc:none", str(seal),
            "-gravity", "center", "-composite", str(canvas),
        ], check=True)
        to_webp(canvas, OUT / "ic_launcher_foreground.webp")
        written.append("ic_launcher_foreground")
    print(f"wrote {len(written)} drawables to {OUT.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
