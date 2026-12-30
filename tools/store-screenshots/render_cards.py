#!/usr/bin/env python3
"""
Deterministic Store Promo Screenshot Scrubber & Editorial Compositor for Inhabit.
- Programmatically erases the real Android top status bar (5G, VoNR, VoLTE, notifications, clock)
  and bottom gesture bar pill by sampling adjacent clean rows column-by-column.
- Composites 5 crisp 1080x2160 store cards with real local Plus Jakarta Sans TTF fonts,
  exact SVG G2 continuous-curvature squircles (smoothing = 0.6), minimal vector 9:41 status bar,
  matte obsidian titanium device bezel, and two-layer architectural shadows via headless Chromium.
"""

from __future__ import annotations

import base64
import math
import os
import shutil
import subprocess
import sys
from pathlib import Path
from PIL import Image

REPO_ROOT = Path(__file__).resolve().parents[2]
TOOL_DIR = Path(__file__).resolve().parent
RAW_DIR = TOOL_DIR / "raw"
WORK_DIR = TOOL_DIR / "_work"
OUT_DIR = TOOL_DIR / "out"
FONT_DIR = REPO_ROOT / "app" / "src" / "main" / "res" / "font"
ICON_PATH = REPO_ROOT / "assets" / "icon.png"
CHROME_BIN = Path("/data/user/0/com.agy/files/runtime/bin/chrome")

CARD_W = 1080
CARD_H = 2160
STATUS_BAR_H_PX = 120   # Measured from dumpsys window displays (statusBars & displayCutout)
BOTTOM_BAR_H_PX = 68    # Measured from dumpsys window displays (navigationBars)


def g2_squircle_svg_path(width: float, height: float, radius: float, smoothing: float = 0.6) -> str:
    """Exact G2 continuous-curvature squircle SVG path matching G2RoundedCornerShape.kt."""
    w, h = float(width), float(height)
    half_min = min(w, h) * 0.5
    r = min(max(0.0, radius), half_min)
    if r <= 0.001:
        return f"M 0 0 L {w:.2f} 0 L {w:.2f} {h:.2f} L 0 {h:.2f} Z"

    max_ratio = half_min / r
    if smoothing <= 0.001 or max_ratio <= 1.001:
        s = 0.0
    elif max_ratio >= 1.0 + smoothing:
        s = smoothing
    else:
        s = max(0.0, min(smoothing, max_ratio - 1.0))

    if s <= 0.001:
        p = r
        return (
            f"M {p:.2f} 0 L {w-p:.2f} 0 A {r:.2f} {r:.2f} 0 0 1 {w:.2f} {p:.2f} "
            f"L {w:.2f} {h-p:.2f} A {r:.2f} {r:.2f} 0 0 1 {w-p:.2f} {h:.2f} "
            f"L {p:.2f} {h:.2f} A {r:.2f} {r:.2f} 0 0 1 0 {h-p:.2f} "
            f"L 0 {p:.2f} A {r:.2f} {r:.2f} 0 0 1 {p:.2f} 0 Z"
        )

    p = min(r * (1.0 + s), half_min)
    beta_rad = math.radians(45.0 * s)
    half_beta = beta_rad * 0.5
    sin_b = math.sin(beta_rad)
    cos_b = math.cos(beta_rad)
    arc_inset = r * (1.0 - math.tan(half_beta))
    max_k = max(0.0, p - arc_inset)
    cos_half = math.cos(half_beta)
    k = max(0.0, min(max_k, 0.75 * r * math.sin(half_beta) / (cos_half ** 3)))

    def arc_pt_tr():
        return (w - r + r * sin_b, r - r * cos_b)

    def arc_end_tr():
        return (w - r + r * cos_b, r - r * sin_b)

    def arc_pt_br():
        return (w - r + r * cos_b, h - r + r * sin_b)

    def arc_end_br():
        return (w - r + r * sin_b, h - r + r * cos_b)

    def arc_pt_bl():
        return (r - r * sin_b, h - r + r * cos_b)

    def arc_end_bl():
        return (r - r * cos_b, h - r + r * sin_b)

    def arc_pt_tl():
        return (r - r * cos_b, r - r * sin_b)

    def arc_end_tl():
        return (r - r * sin_b, r - r * cos_b)

    tr1x, tr1y = arc_pt_tr()
    tr2x, tr2y = arc_end_tr()
    br1x, br1y = arc_pt_br()
    br2x, br2y = arc_end_br()
    bl1x, bl1y = arc_pt_bl()
    bl2x, bl2y = arc_end_bl()
    tl1x, tl1y = arc_pt_tl()
    tl2x, tl2y = arc_end_tl()

    parts = [
        f"M {p:.2f} 0",
        # Top-right
        f"L {w-p:.2f} 0",
        f"C {w-arc_inset-k:.2f} 0 {w-arc_inset:.2f} 0 {tr1x:.2f} {tr1y:.2f}",
        f"A {r:.2f} {r:.2f} 0 0 1 {tr2x:.2f} {tr2y:.2f}",
        f"C {w:.2f} {arc_inset:.2f} {w:.2f} {arc_inset+k:.2f} {w:.2f} {p:.2f}",
        # Bottom-right
        f"L {w:.2f} {h-p:.2f}",
        f"C {w:.2f} {h-arc_inset-k:.2f} {w:.2f} {h-arc_inset:.2f} {br1x:.2f} {br1y:.2f}",
        f"A {r:.2f} {r:.2f} 0 0 1 {br2x:.2f} {br2y:.2f}",
        f"C {w-arc_inset:.2f} {h:.2f} {w-arc_inset-k:.2f} {h:.2f} {w-p:.2f} {h:.2f}",
        # Bottom-left
        f"L {p:.2f} {h:.2f}",
        f"C {arc_inset+k:.2f} {h:.2f} {arc_inset:.2f} {h:.2f} {bl1x:.2f} {bl1y:.2f}",
        f"A {r:.2f} {r:.2f} 0 0 1 {bl2x:.2f} {bl2y:.2f}",
        f"C 0 {h-arc_inset:.2f} 0 {h-arc_inset-k:.2f} 0 {h-p:.2f}",
        # Top-left
        f"L 0 {p:.2f}",
        f"C 0 {arc_inset+k:.2f} 0 {arc_inset:.2f} {tl1x:.2f} {tl1y:.2f}",
        f"A {r:.2f} {r:.2f} 0 0 1 {tl2x:.2f} {tl2y:.2f}",
        f"C {arc_inset:.2f} 0 {arc_inset+k:.2f} 0 {p:.2f} 0",
        "Z",
    ]
    return " ".join(parts)


def avg_luminance(img: Image.Image, y_row: int) -> float:
    w, _ = img.size
    samples = [img.getpixel((x, y_row)) for x in range(0, w, max(1, w // 40))]
    lums = [(0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0 for r, g, b in samples]
    return sum(lums) / len(lums)


def scrub_raw_screen(src: Path, dst: Path) -> bool:
    """Erase real top status bar (y=0..120) and bottom gesture pill (y=2602..2670).
    Uses a small horizontal median on the bottom sample row so narrow chart ticks
    never stretch as vertical streaks behind the clean gesture pill.
    Returns True if background is dark (use light glyphs), False if light."""
    im = Image.open(src).convert("RGB")
    w, h = im.size
    top_sample_y = min(STATUS_BAR_H_PX + 2, h - 1)
    top_strip = im.crop((0, top_sample_y, w, top_sample_y + 1)).resize((w, STATUS_BAR_H_PX), Image.NEAREST)
    im.paste(top_strip, (0, 0))

    bot_sample_y = max(0, h - BOTTOM_BAR_H_PX - 2)
    raw_bot_row = [im.getpixel((x, bot_sample_y)) for x in range(w)]
    clean_bot_row = Image.new("RGB", (w, 1))
    radius = 18
    for x in range(w):
        lo = max(0, x - radius)
        hi = min(w, x + radius + 1)
        window = raw_bot_row[lo:hi]
        mid = len(window) // 2
        r = sorted(p[0] for p in window)[mid]
        g = sorted(p[1] for p in window)[mid]
        b = sorted(p[2] for p in window)[mid]
        clean_bot_row.putpixel((x, 0), (r, g, b))
    bot_strip = clean_bot_row.resize((w, BOTTOM_BAR_H_PX), Image.NEAREST)
    im.paste(bot_strip, (0, h - BOTTOM_BAR_H_PX))

    im.save(dst, "PNG")
    return avg_luminance(im, top_sample_y) < 0.55


def crop_box(src: Path, box: tuple[int, int, int, int], dst: Path) -> tuple[int, int]:
    im = Image.open(src).convert("RGB")
    cropped = im.crop(box)
    cropped.save(dst, "PNG")
    return cropped.size


def data_uri_png(path: Path) -> str:
    return "data:image/png;base64," + base64.b64encode(path.read_bytes()).decode("ascii")


def font_face_css() -> str:
    weights = [
        (400, "plus_jakarta_regular.ttf"),
        (500, "plus_jakarta_medium.ttf"),
        (600, "plus_jakarta_semibold.ttf"),
        (700, "plus_jakarta_bold.ttf"),
    ]
    blocks = []
    for w, fname in weights:
        fpath = FONT_DIR / fname
        blocks.append(
            f"@font-face {{ font-family: 'Plus Jakarta Sans'; font-weight: {w}; "
            f"font-style: normal; src: url('file://{fpath}') format('truetype'); }}"
        )
    return "\n".join(blocks)


def minimal_status_bar_svg(screen_w: float, is_dark: bool) -> str:
    """Crisp minimal 9:41 + punch-hole dot + signal bars + Wi-Fi + full battery (zero 5G/VoLTE)."""
    scale = screen_w / 1200.0
    bar_h = STATUS_BAR_H_PX * scale
    ink = "#F4F5FA" if is_dark else "#14141A"
    hole_outer = "#000000"
    hole_ring = "#1F2028" if is_dark else "#2B2D38"
    font_size = round(42 * scale, 1)
    cy = bar_h * 0.54
    left_x = 64 * scale
    hole_r = 22 * scale
    icon_s = scale * 1.0

    # Right cluster positioned cleanly inside right margin
    right_end = screen_w - 62 * scale
    bat_w = 64 * scale
    bat_h = 30 * scale
    bat_x = right_end - bat_w
    bat_y = cy - bat_h / 2

    wifi_cx = bat_x - 50 * scale
    wifi_cy = cy + 9 * scale

    sig_x = wifi_cx - 88 * scale
    sig_base = cy + 12 * scale

    return f"""
    <svg class="status-overlay" viewBox="0 0 {screen_w:.2f} {bar_h:.2f}" width="{screen_w:.2f}" height="{bar_h:.2f}" xmlns="http://www.w3.org/2000/svg">
      <text x="{left_x:.1f}" y="{cy + font_size * 0.35:.1f}" fill="{ink}"
            font-family="Plus Jakarta Sans" font-weight="600" font-size="{font_size:.1f}"
            style="font-variant-numeric: tabular-nums; letter-spacing: -0.02em;">9:41</text>

      <circle cx="{screen_w * 0.5:.2f}" cy="{cy:.2f}" r="{hole_r:.2f}" fill="{hole_outer}" stroke="{hole_ring}" stroke-width="{2.4 * scale:.2f}" />

      <!-- Signal bars -->
      <rect x="{sig_x:.1f}" y="{sig_base - 10 * icon_s:.1f}" width="{7.5 * icon_s:.1f}" height="{10 * icon_s:.1f}" rx="{2 * icon_s:.1f}" fill="{ink}" />
      <rect x="{sig_x + 12.5 * icon_s:.1f}" y="{sig_base - 16 * icon_s:.1f}" width="{7.5 * icon_s:.1f}" height="{16 * icon_s:.1f}" rx="{2 * icon_s:.1f}" fill="{ink}" />
      <rect x="{sig_x + 25 * icon_s:.1f}" y="{sig_base - 22 * icon_s:.1f}" width="{7.5 * icon_s:.1f}" height="{22 * icon_s:.1f}" rx="{2 * icon_s:.1f}" fill="{ink}" />
      <rect x="{sig_x + 37.5 * icon_s:.1f}" y="{sig_base - 28 * icon_s:.1f}" width="{7.5 * icon_s:.1f}" height="{28 * icon_s:.1f}" rx="{2 * icon_s:.1f}" fill="{ink}" />

      <!-- Wi-Fi arc -->
      <path d="M {wifi_cx - 21 * icon_s:.1f} {wifi_cy - 18 * icon_s:.1f} A {29 * icon_s:.1f} {29 * icon_s:.1f} 0 0 1 {wifi_cx + 21 * icon_s:.1f} {wifi_cy - 18 * icon_s:.1f}"
            fill="none" stroke="{ink}" stroke-width="{4.5 * icon_s:.1f}" stroke-linecap="round" />
      <path d="M {wifi_cx - 12.5 * icon_s:.1f} {wifi_cy - 9.5 * icon_s:.1f} A {17 * icon_s:.1f} {17 * icon_s:.1f} 0 0 1 {wifi_cx + 12.5 * icon_s:.1f} {wifi_cy - 9.5 * icon_s:.1f}"
            fill="none" stroke="{ink}" stroke-width="{4.5 * icon_s:.1f}" stroke-linecap="round" />
      <circle cx="{wifi_cx:.1f}" cy="{wifi_cy + 1 * icon_s:.1f}" r="{4.2 * icon_s:.1f}" fill="{ink}" />

      <!-- Full rounded battery -->
      <rect x="{bat_x:.1f}" y="{bat_y:.1f}" width="{bat_w - 7 * icon_s:.1f}" height="{bat_h:.1f}" rx="{8 * icon_s:.1f}"
            fill="none" stroke="{ink}" stroke-opacity="0.45" stroke-width="{3.2 * icon_s:.1f}" />
      <rect x="{bat_x + 5 * icon_s:.1f}" y="{bat_y + 5 * icon_s:.1f}" width="{bat_w - 17 * icon_s:.1f}" height="{bat_h - 10 * icon_s:.1f}" rx="{4.5 * icon_s:.1f}"
            fill="{ink}" />
      <rect x="{bat_x + bat_w - 4 * icon_s:.1f}" y="{cy - 6.5 * icon_s:.1f}" width="{4.2 * icon_s:.1f}" height="{13 * icon_s:.1f}" rx="{2 * icon_s:.1f}"
            fill="{ink}" fill-opacity="0.45" />
    </svg>
    """


def bottom_gesture_pill_html(is_dark: bool) -> str:
    pill_color = "rgba(244,245,250,0.40)" if is_dark else "rgba(20,20,26,0.34)"
    return f'<div class="gesture-pill" style="background:{pill_color};"></div>'


def base_page_shell(body_inner: str, extra_css: str = "") -> str:
    return f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<style>
{font_face_css()}
* {{ box-sizing: border-box; margin: 0; padding: 0; }}
html, body {{
  width: {CARD_W}px;
  height: {CARD_H}px;
  overflow: hidden;
  font-family: 'Plus Jakarta Sans', sans-serif;
  background: linear-gradient(180deg, #F7F7FA 0%, #EFEFF5 100%);
  -webkit-font-smoothing: antialiased;
  position: relative;
}}
{extra_css}
</style>
</head>
<body>
{body_inner}
</body>
</html>"""


def render_card1_html() -> str:
    # Real high-res crops from captured Inhabit screenshots
    story_tile = WORK_DIR / "tile_story.png"
    presence_tile = WORK_DIR / "tile_presence.png"
    rhythm_tile = WORK_DIR / "tile_rhythm.png"
    hydration_tile = WORK_DIR / "tile_hydration.png"
    shields_tile = WORK_DIR / "tile_shields.png"

    crop_box(RAW_DIR / "raw_story.png", (278, 334, 922, 1525), story_tile)
    crop_box(RAW_DIR / "raw_today.png", (28, 142, 646, 480), presence_tile)
    crop_box(RAW_DIR / "raw_reports.png", (51, 605, 1149, 1424), rhythm_tile)
    crop_box(RAW_DIR / "raw_reports_hydration.png", (51, 556, 1149, 1516), hydration_tile)
    crop_box(RAW_DIR / "raw_shields.png", (51, 375, 1149, 1528), shields_tile)

    left_w, right_w = 478, 438
    story_h, presence_h = 900, 270
    rhythm_h, hyd_h, shield_h = 327, 383, 440
    # Check total heights:
    # Left = 900 + 20 + 270 = 1190px
    # Right = 327 + 20 + 383 + 20 + 440 = 1190px

    p_story = g2_squircle_svg_path(left_w, story_h, 36, 0.6)
    p_presence = g2_squircle_svg_path(left_w, presence_h, 36, 0.6)
    p_rhythm = g2_squircle_svg_path(right_w, rhythm_h, 36, 0.6)
    p_hyd = g2_squircle_svg_path(right_w, hyd_h, 36, 0.6)
    p_shield = g2_squircle_svg_path(right_w, shield_h, 36, 0.6)
    p_icon = g2_squircle_svg_path(86, 86, 22, 0.6)

    css = f"""
    .hero-wrap {{
      position: absolute;
      left: 88px;
      right: 76px;
      top: 150px;
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
    }}
    .hero-title {{
      font-size: 124px;
      font-weight: 700;
      line-height: 1.04;
      letter-spacing: -0.04em;
    }}
    .hero-muted {{ color: #9A9CA8; }}
    .hero-dark {{ color: #111218; }}
    .app-icon-wrap {{
      width: 86px;
      height: 86px;
      margin-top: 16px;
      filter: drop-shadow(0 16px 32px rgba(17,18,24,0.18));
    }}
    .bento-grid {{
      position: absolute;
      left: 72px;
      top: 800px;
      width: 936px;
      height: 1190px;
      display: flex;
      gap: 20px;
    }}
    .col-left {{
      width: {left_w}px;
      display: flex;
      flex-direction: column;
      gap: 20px;
    }}
    .col-right {{
      width: {right_w}px;
      display: flex;
      flex-direction: column;
      gap: 20px;
    }}
    .tile {{
      position: relative;
      filter: drop-shadow(0 24px 48px rgba(17,18,24,0.14)) drop-shadow(0 8px 18px rgba(17,18,24,0.08));
    }}
    """

    def svg_tile(uid: str, w: int, h: int, path_d: str, img_path: Path, bg: str = "#181826", preserve: str = "xMidYMid slice") -> str:
        return f"""
        <div class="tile" style="width:{w}px;height:{h}px;">
          <svg viewBox="0 0 {w} {h}" width="{w}" height="{h}" xmlns="http://www.w3.org/2000/svg">
            <defs><clipPath id="{uid}"><path d="{path_d}" /></clipPath></defs>
            <g clip-path="url(#{uid})">
              <rect width="{w}" height="{h}" fill="{bg}" />
              <image href="{data_uri_png(img_path)}" width="{w}" height="{h}" preserveAspectRatio="{preserve}" />
            </g>
            <path d="{path_d}" fill="none" stroke="rgba(255,255,255,0.10)" stroke-width="1.5" />
          </svg>
        </div>
        """

    body = f"""
    <div class="hero-wrap">
      <div class="hero-title">
        <div class="hero-muted">Wake.</div>
        <div class="hero-muted">Hydrate.</div>
        <div class="hero-dark">Inhabit.</div>
      </div>
      <div class="app-icon-wrap">
        <svg viewBox="0 0 86 86" width="86" height="86" xmlns="http://www.w3.org/2000/svg">
          <defs><clipPath id="clip_icon"><path d="{p_icon}" /></clipPath></defs>
          <image clip-path="url(#clip_icon)" href="{data_uri_png(ICON_PATH)}" width="86" height="86" preserveAspectRatio="xMidYMid slice" />
        </svg>
      </div>
    </div>

    <div class="bento-grid">
      <div class="col-left">
        {svg_tile("clip_story", left_w, story_h, p_story, story_tile, "#0B0C12", "xMidYMid slice")}
        {svg_tile("clip_presence", left_w, presence_h, p_presence, presence_tile, "#191926", "xMidYMid slice")}
      </div>
      <div class="col-right">
        {svg_tile("clip_rhythm", right_w, rhythm_h, p_rhythm, rhythm_tile, "#3E1B5E", "xMidYMid slice")}
        {svg_tile("clip_hyd", right_w, hyd_h, p_hyd, hydration_tile, "#184644", "xMidYMid slice")}
        {svg_tile("clip_shield", right_w, shield_h, p_shield, shields_tile, "#191926", "xMidYTop slice")}
      </div>
    </div>
    """
    return base_page_shell(body, css)


def render_phone_card_html(
    card_num: int,
    line1: str,
    line2: str,
    raw_name: str,
) -> str:
    cleaned_path = WORK_DIR / f"clean_{raw_name}"
    is_dark = scrub_raw_screen(RAW_DIR / raw_name, cleaned_path)

    # Matte obsidian titanium frame sized cleanly with balanced margins & zero clipping
    screen_w = 754.0
    screen_h = screen_w * (2670.0 / 1200.0)  # 1677.65px
    inner_border = 5.0
    bezel = 16.0
    frame_w = screen_w + (bezel + inner_border) * 2.0  # 796px
    frame_h = screen_h + (bezel + inner_border) * 2.0  # 1719.65px
    frame_x = (CARD_W - frame_w) / 2.0
    frame_y = 354.0

    outer_path = g2_squircle_svg_path(frame_w, frame_h, 76, 0.6)
    inner_rim_path = g2_squircle_svg_path(screen_w + inner_border * 2, screen_h + inner_border * 2, 60, 0.6)
    screen_path = g2_squircle_svg_path(screen_w, screen_h, 55, 0.6)

    bar_h_px = STATUS_BAR_H_PX * (screen_w / 1200.0)
    status_svg = minimal_status_bar_svg(screen_w, is_dark)

    css = f"""
    .headline {{
      position: absolute;
      top: 122px;
      left: 72px;
      right: 72px;
      text-align: center;
    }}
    .headline .l1 {{
      font-size: 68px;
      font-weight: 700;
      line-height: 1.12;
      letter-spacing: -0.03em;
      color: #111218;
    }}
    .headline .l2 {{
      font-size: 64px;
      font-weight: 500;
      line-height: 1.14;
      letter-spacing: -0.025em;
      color: #767885;
      margin-top: 2px;
    }}
    .phone-shadow {{
      position: absolute;
      left: {frame_x:.2f}px;
      top: {frame_y:.2f}px;
      width: {frame_w:.2f}px;
      height: {frame_h:.2f}px;
      filter: drop-shadow(0 40px 90px rgba(17,18,24,0.18)) drop-shadow(0 12px 28px rgba(17,18,24,0.10));
    }}
    .phone-screen-layer {{
      position: absolute;
      left: {frame_x + bezel + inner_border:.2f}px;
      top: {frame_y + bezel + inner_border:.2f}px;
      width: {screen_w:.2f}px;
      height: {screen_h:.2f}px;
      overflow: hidden;
    }}
    .status-overlay {{
      position: absolute;
      left: 0;
      top: 0;
      width: {screen_w:.2f}px;
      height: {bar_h_px:.2f}px;
      pointer-events: none;
    }}
    .gesture-pill {{
      position: absolute;
      left: 50%;
      bottom: 14px;
      width: 224px;
      height: 7px;
      border-radius: 99px;
      transform: translateX(-50%);
    }}
    """

    body = f"""
    <div class="headline">
      <div class="l1">{line1}</div>
      <div class="l2">{line2}</div>
    </div>

    <div class="phone-shadow">
      <svg viewBox="0 0 {frame_w:.2f} {frame_h:.2f}" width="{frame_w:.2f}" height="{frame_h:.2f}" xmlns="http://www.w3.org/2000/svg">
        <defs>
          <linearGradient id="titan_{card_num}" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stop-color="#22242E" />
            <stop offset="45%" stop-color="#14151B" />
            <stop offset="100%" stop-color="#0D0E13" />
          </linearGradient>
          <clipPath id="screen_clip_{card_num}">
            <path d="{screen_path}" />
          </clipPath>
        </defs>
        <!-- Outer titanium bezel -->
        <path d="{outer_path}" fill="url(#titan_{card_num})" />
        <!-- Brushed rim highlight -->
        <path d="{outer_path}" fill="none" stroke="#323442" stroke-width="2" />
        <!-- Inner dark glass border -->
        <g transform="translate({bezel:.2f},{bezel:.2f})">
          <path d="{inner_rim_path}" fill="#050508" />
        </g>
        <!-- Real cleaned screenshot clipped strictly to G2 squircle -->
        <g transform="translate({bezel + inner_border:.2f},{bezel + inner_border:.2f})" clip-path="url(#screen_clip_{card_num})">
          <image href="{data_uri_png(cleaned_path)}" width="{screen_w:.2f}" height="{screen_h:.2f}" preserveAspectRatio="xMidYMid slice" />
        </g>
      </svg>
    </div>

    <div class="phone-screen-layer">
      {status_svg}
      {bottom_gesture_pill_html(is_dark)}
    </div>
    """
    return base_page_shell(body, css)


def render_with_chrome(html_path: Path, out_png: Path) -> None:
    user_data = Path("/data/user/0/com.agy/files/usr/tmp/inhabit_chrome_profile")
    if user_data.exists():
        shutil.rmtree(user_data, ignore_errors=True)
    user_data.mkdir(parents=True, exist_ok=True)
    cmd = [
        str(CHROME_BIN),
        "--headless=new",
        "--disable-gpu",
        "--no-sandbox",
        "--disable-dev-shm-usage",
        "--hide-scrollbars",
        f"--user-data-dir={user_data}",
        f"--window-size={CARD_W},{CARD_H}",
        f"--screenshot={out_png}",
        f"file://{html_path}",
    ]
    res = subprocess.run(cmd, capture_output=True, text=True, timeout=60)
    shutil.rmtree(user_data, ignore_errors=True)
    if res.returncode != 0 or not out_png.exists() or out_png.stat().st_size == 0:
        print(f"ERROR rendering {out_png}: rc={res.returncode}\nstderr={res.stderr}", file=sys.stderr)
        sys.exit(1)


def main() -> None:
    if not CHROME_BIN.exists():
        print(f"Chrome binary not found at {CHROME_BIN}", file=sys.stderr)
        sys.exit(1)
    required_raw = [
        "raw_today.png",
        "raw_reports.png",
        "raw_reports_hydration.png",
        "raw_story.png",
        "raw_shields.png",
    ]
    for name in required_raw:
        if not (RAW_DIR / name).exists():
            print(f"Missing raw capture: {RAW_DIR / name}", file=sys.stderr)
            sys.exit(1)

    if WORK_DIR.exists():
        shutil.rmtree(WORK_DIR)
    WORK_DIR.mkdir(parents=True, exist_ok=True)
    OUT_DIR.mkdir(parents=True, exist_ok=True)

    specs = [
        (1, render_card1_html),
        (2, lambda: render_phone_card_html(2, "Your daily rhythm,", "guided without the noise", "raw_today.png")),
        (3, lambda: render_phone_card_html(3, "Track real wake,", "sleep, and hydration drift", "raw_reports.png")),
        (4, lambda: render_phone_card_html(4, "Turn your progress", "into shareable story cards", "raw_story.png")),
        (5, lambda: render_phone_card_html(5, "Protect focus with", "quiet rules and shields", "raw_shields.png")),
    ]

    for num, builder in specs:
        html_file = WORK_DIR / f"card_{num}.html"
        out_png = OUT_DIR / f"{num}.png"
        html_file.write_text(builder(), encoding="utf-8")
        render_with_chrome(html_file, out_png)
        with Image.open(out_png) as check:
            w, h = check.size
            if (w, h) != (CARD_W, CARD_H):
                print(f"Dimension mismatch for {out_png}: got {w}x{h}, expected {CARD_W}x{CARD_H}", file=sys.stderr)
                sys.exit(1)
        print(f"Rendered {out_png} ({w}x{h}, {out_png.stat().st_size} bytes)")

    shutil.rmtree(WORK_DIR, ignore_errors=True)
    print("DONE: All 5 promo cards rendered cleanly.")


if __name__ == "__main__":
    main()
