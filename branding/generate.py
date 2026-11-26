#!/usr/bin/env python3
"""Generates every M3U Glow logo asset. Run from the repo root: python3 branding/generate.py

The mark: the "#" that starts every M3U playlist (#EXTM3U), which also reads as a TV-guide
grid, with a glowing play in the centre cell (the channel on air).

Needs rsvg-convert (librsvg) and, for the wordmark, the JetBrains Mono font. Inkscape is used,
when installed, to turn the wordmark into outlines in the SVG masters.
Colors come from Charm's charmtone palette (MIT).
"""
import pathlib
import shutil
import subprocess
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from mark import HI, LO, cell_path, hash_path, play_path  # noqa: E402

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = ROOT / "branding"

PINK, VIOLET = "#FF60FF", "#6B50FF"
BG_TOP, BG_BOTTOM = "#2D2C36", "#18171D"
LIGHT = "#FFFAF1"
WORDMARK_FONT = "JetBrains Mono"

# Adaptive icon: 108dp canvas, the mark spans 48dp so its corners stay inside the 66dp safe circle.
ICON_CANVAS, MARK_SPAN = 108, 48
SCALE = MARK_SPAN / (HI - LO)
OFFSET = ICON_CANVAS / 2 - 128 * SCALE


def defs():
    return f'''<defs>
<linearGradient id="bg" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="{BG_TOP}"/><stop offset="1" stop-color="{BG_BOTTOM}"/></linearGradient>
<linearGradient id="mark" x1="{LO}" y1="{LO}" x2="{HI}" y2="{HI}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="{PINK}"/><stop offset="1" stop-color="{VIOLET}"/></linearGradient>
<radialGradient id="halo" cx="128" cy="128" r="36" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="{PINK}" stop-opacity="0.9"/><stop offset="0.6" stop-color="{PINK}" stop-opacity="0.35"/><stop offset="1" stop-color="{PINK}" stop-opacity="0"/></radialGradient>
</defs>'''


def mark_group():
    """The colour mark on the 256 grid."""
    return (f'<path fill="url(#mark)" d="{hash_path()}"/>'
            f'<circle cx="128" cy="128" r="36" fill="url(#halo)"/>'
            f'<path fill="{LIGHT}" d="{play_path()}"/>')


def svg(view_w, view_h, body):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {view_w} {view_h}">'
            f'<title>M3U Glow</title>{defs()}{body}</svg>\n')


def placed(x, y, size):
    return f'<g transform="translate({x} {y}) scale({size / 256})">{mark_group()}</g>'


def icon_svg():
    s = ICON_CANVAS
    return svg(s, s, f'<rect width="{s}" height="{s}" fill="url(#bg)"/>'
                     f'<g transform="translate({OFFSET} {OFFSET}) scale({SCALE})">{mark_group()}</g>')


def wordmark(x, baseline, size):
    # Two runs placed explicitly: a trailing space inside a run is lost when outlining.
    advance = size * 0.6  # JetBrains Mono advance width
    glow_x = x + advance * 4
    common = f'font-family="{WORDMARK_FONT}" font-weight="800" font-size="{size}"'
    return (f'<text x="{x}" y="{baseline}" {common} fill="#F7F6FB">M3U</text>'
            f'<text x="{glow_x:.1f}" y="{baseline}" {common} fill="url(#word)">GLOW</text>')


def word_gradient(x1, x2):
    return (f'<defs><linearGradient id="word" x1="{x1}" y1="0" x2="{x2}" y2="0" gradientUnits="userSpaceOnUse">'
            f'<stop offset="0" stop-color="{PINK}"/><stop offset="1" stop-color="{VIOLET}"/></linearGradient></defs>')


def tv_banner_svg():
    # 320x180: mark on the left, wordmark on the right, optically centred as a group.
    return svg(320, 180, word_gradient(126, 300) + '<rect width="320" height="180" fill="url(#bg)"/>'
               + placed(34, 52, 76) + wordmark(126, 104, 30))


def feature_graphic_svg():
    return svg(1024, 500, word_gradient(470, 860)
               + '<rect width="1024" height="500" fill="url(#bg)"/>'
               + f'<radialGradient id="soft" cx="300" cy="250" r="260" gradientUnits="userSpaceOnUse">'
                 f'<stop offset="0" stop-color="{VIOLET}" stop-opacity="0.28"/>'
                 f'<stop offset="1" stop-color="{VIOLET}" stop-opacity="0"/></radialGradient>'
               + '<rect width="1024" height="500" fill="url(#soft)"/>'
               + placed(170, 120, 260)
               + wordmark(470, 262, 80)
               + f'<text x="474" y="318" font-family="{WORDMARK_FONT}" font-size="26" fill="#BFBCC8">'
                 f'IPTV for your own playlists</text>')


def master_svgs():
    black = (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 256 256"><title>M3U Glow</title>'
             f'<path fill="#000" d="{hash_path()} {play_path()}"/></svg>\n')
    small = (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 256 256"><title>M3U Glow</title>'
             f'<path fill="#000" d="{hash_path()} {cell_path()}"/></svg>\n')
    return {
        "mark-black.svg": black,
        "mark-small-black.svg": small,  # for 16-24 px: the play becomes a lit cell
        "mark-color.svg": svg(256, 256, mark_group()),
        "icon.svg": icon_svg(),
        "tv-banner.svg": tv_banner_svg(),
        "feature-graphic.svg": feature_graphic_svg(),
    }


def render(source, path, width, height):
    path.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(["rsvg-convert", "-w", str(width), "-h", str(height), "-o", str(path), str(source)],
                   check=True)


def outline_text(path):
    """Turn live text into paths so the SVG master does not depend on the font."""
    if shutil.which("inkscape"):
        subprocess.run(["inkscape", str(path), "--export-text-to-path", "--export-plain-svg",
                        f"--export-filename={path}"], check=True, capture_output=True)


def vector_foreground(monochrome=False):
    """Android VectorDrawable of the mark for the 108dp adaptive icon grid."""
    group = (f'android:scaleX="{SCALE:.6f}" android:scaleY="{SCALE:.6f}" '
             f'android:translateX="{OFFSET:.4f}" android:translateY="{OFFSET:.4f}"')
    if monochrome:
        body = f'''
        <path
            android:fillColor="#FFFFFFFF"
            android:pathData="{hash_path()} {play_path()}" />'''
    else:
        body = f'''
        <path android:pathData="{hash_path()}">
            <aapt:attr name="android:fillColor">
                <gradient
                    android:type="linear"
                    android:startX="{LO}" android:startY="{LO}"
                    android:endX="{HI}" android:endY="{HI}"
                    android:startColor="{PINK}"
                    android:endColor="{VIOLET}" />
            </aapt:attr>
        </path>
        <path android:pathData="M92,128 A36,36 0 1,0 164,128 A36,36 0 1,0 92,128 Z">
            <aapt:attr name="android:fillColor">
                <gradient
                    android:type="radial"
                    android:centerX="128" android:centerY="128"
                    android:gradientRadius="36"
                    android:startColor="#E6FF60FF"
                    android:centerColor="#59FF60FF"
                    android:endColor="#00FF60FF" />
            </aapt:attr>
        </path>
        <path
            android:fillColor="#FF{LIGHT[1:]}"
            android:pathData="{play_path()}" />'''
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Generated by branding/generate.py. Edit the script, not this file. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <group {group}>{body}
    </group>
</vector>
'''


def main():
    for name, content in master_svgs().items():
        path = OUT / name
        path.write_text(content)
        if name in ("tv-banner.svg", "feature-graphic.svg"):
            outline_text(path)

    res = ROOT / "app/smartphone/src/main/res"
    (res / "drawable/ic_launcher_foreground.xml").write_text(vector_foreground())
    (res / "drawable/ic_splash.xml").write_text(vector_foreground())
    (res / "drawable/ic_launcher_monochrome.xml").write_text(vector_foreground(monochrome=True))

    render(OUT / "icon.svg", ROOT / "app/smartphone/src/main/ic_launcher-playstore.png", 512, 512)
    render(OUT / "icon.svg", OUT / "icon-512.png", 512, 512)
    render(OUT / "feature-graphic.svg", OUT / "feature-graphic.png", 1024, 500)
    tv = ROOT / "app/tv/src/main/res"
    for density, (w, h) in {
        "mdpi": (160, 90), "hdpi": (240, 135), "xhdpi": (320, 180),
        "xxhdpi": (480, 270), "xxxhdpi": (640, 360),
    }.items():
        render(OUT / "tv-banner.svg", tv / f"mipmap-{density}/ic_launcher.png", w, h)


if __name__ == "__main__":
    main()
