#!/usr/bin/env python3
"""Generate docs/assets/demo-connect.{gif,cast,poster.png} — illustrative, placeholders only."""
from __future__ import annotations

import glob
import json
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "docs" / "assets"

LINES = [
    (700, "dim", "# rustdesk-pf demo (示意 · placeholders only)"),
    (400, "blank", ""),
    (500, "dim", "# 1) controlled: register ID"),
    (700, "pc", "$ export RUSTDESK_PF_SERVER=203.0.113.10:21116 \\"),
    (500, "cmd", "       RUSTDESK_PF_KEY=<server-public-key> \\"),
    (500, "cmd", "       RUSTDESK_PF_PASSWORD=<device-password>"),
    (700, "pc", "$ rustdesk-pf serve"),
    (900, "out", " INFO RegisterPk OK; id=123456789 online"),
    (500, "blank", ""),
    (500, "dim", "# 2) controller -> peer :22 (relay fallback)"),
    (700, "pc", "$ rustdesk-pf connect 123456789 -L 127.0.0.1:2222:127.0.0.1:22"),
    (800, "out", " INFO listening on 127.0.0.1:2222 -> 127.0.0.1:22"),
    (700, "out", " INFO punch failed; falling back to relay"),
    (800, "out", " INFO login ok peer=lab ver=1.5.0"),
    (500, "blank", ""),
    (500, "dim", "# 3) SSH / Moshi -> 127.0.0.1:2222"),
    (700, "pc", "$ ssh -p 2222 user@127.0.0.1"),
    (800, "out", " user@lab:~$ hostname && nvidia-smi -L | head -1"),
    (600, "out", " lab-gpu"),
    (700, "out", " GPU 0: NVIDIA GeForce RTX 3090"),
    (500, "blank", ""),
    (900, "dim", "# Android APK + Moshi · docs/android-moshi.md"),
    (1200, "dim", "# Agent setup · docs/agent-setup-prompt.md"),
]

COLS, ROWS = 74, 20
CW, CH = 7, 15
PAD, TH = 8, 22
W = PAD * 2 + COLS * CW
H = TH + PAD * 2 + ROWS * CH
BG = (18, 18, 22)
DIM = (110, 120, 135)
CMD = (140, 200, 130)
OUTC = (170, 180, 200)
PROMPT = (110, 190, 245)
TITLE = (140, 145, 160)
ACC = (70, 150, 255)


def load_font(sz: int) -> ImageFont.ImageFont:
    candidates = [
        "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc",
        "/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf",
    ]
    candidates += glob.glob("/usr/share/fonts/**/*CJK*", recursive=True)[:10]
    for p in candidates:
        try:
            return ImageFont.truetype(p, sz)
        except Exception:
            continue
    return ImageFont.load_default()


F, FS = load_font(12), load_font(11)


def wrap(vis):
    rows = []
    for k, t in vis:
        if k == "blank":
            rows.append((k, ""))
            continue
        first = True
        while t or first:
            chunk, t = t[:COLS], t[COLS:]
            rows.append((k if first else ("cmd" if k == "pc" else k), chunk))
            first = False
            if not t:
                break
    return rows[-ROWS:]


def frame(vis):
    im = Image.new("RGB", (W, H), BG)
    d = ImageDraw.Draw(im)
    d.rectangle([0, 0, W, TH], fill=(28, 28, 34))
    for i, c in enumerate([(255, 95, 86), (255, 189, 46), (39, 201, 63)]):
        x = 6 + i * 11
        d.ellipse([x, 6, x + 7, 13], fill=c)
    d.text((44, 3), "rustdesk-pf · headless TCP port-forward (示意)", fill=TITLE, font=FS)
    y0 = TH + PAD
    rows = wrap(vis)
    for i, (k, t) in enumerate(rows):
        x, y = PAD, y0 + i * CH
        if k == "pc" and t.startswith("$"):
            d.text((x, y), "$", fill=PROMPT, font=F)
            rest = t[1:].lstrip() if t[1:].startswith(" ") else t[1:]
            if rest:
                d.text((x + CW * 2, y), rest, fill=CMD, font=F)
        else:
            col = (
                DIM
                if k == "dim"
                else CMD
                if k in ("cmd", "pc")
                else OUTC
                if k == "out"
                else (220, 223, 228)
            )
            d.text((x, y), t, fill=col, font=F)
    if rows:
        last = rows[-1][1]
        cx = PAD + min(len(last), COLS) * CW
        cy = y0 + (len(rows) - 1) * CH
        d.rectangle([cx, cy + 1, cx + 3, cy + CH - 3], fill=ACC)
    return im


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    vis: list[tuple[str, str]] = []
    frames: list[Image.Image] = []
    delays: list[int] = []
    for delay, k, t in LINES:
        vis.append((k, t))
        frames.append(frame(vis))
        delays.append(delay)
    for _ in range(3):
        frames.append(frame(vis))
        delays.append(400)

    q = [
        im.quantize(colors=48, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE)
        for im in frames
    ]
    gif = OUT / "demo-connect.gif"
    q[0].save(
        gif,
        save_all=True,
        append_images=q[1:],
        duration=delays,
        loop=0,
        optimize=True,
        disposal=2,
    )
    frames[-1].convert("RGB").save(OUT / "demo-connect-poster.png", optimize=True)

    header = {
        "version": 2,
        "width": COLS,
        "height": ROWS,
        "timestamp": 1760793600,
        "title": "rustdesk-pf demo (示意)",
        "env": {"TERM": "xterm-256color", "SHELL": "/bin/bash"},
    }
    events = []
    t = 0.0
    for delay, k, text in LINES:
        t += delay / 1000.0
        if k == "blank":
            events.append([round(t, 3), "o", "\r\n"])
            continue
        if k == "pc":
            body = text[1:] if text.startswith("$") else text
            events.append(
                [round(t, 3), "o", "\u001b[96m$\u001b[0m\u001b[92m" + body + "\u001b[0m\r\n"]
            )
        else:
            code = {"dim": "90", "out": "37", "cmd": "92"}.get(k, "0")
            events.append([round(t, 3), "o", f"\u001b[{code}m{text}\u001b[0m\r\n"])
    cast = OUT / "demo-connect.cast"
    with cast.open("w", encoding="utf-8") as f:
        f.write(json.dumps(header, ensure_ascii=False) + "\n")
        for ev in events:
            f.write(json.dumps(ev, ensure_ascii=False) + "\n")
    print(f"wrote {gif} ({gif.stat().st_size} bytes)")
    print(f"wrote {cast} ({cast.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
