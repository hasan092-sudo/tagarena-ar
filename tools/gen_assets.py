#!/usr/bin/env python3
"""Generate TagArena AR's original artwork + audio. Every output is loaded by the game.
Art: PIL-drawn detailed hologram arena scenes, enemy animation sheet, 111-weapon sprite
sheet, pickup icons. Audio: numpy-synthesised stereo music + layered SFX -> OGG (ffmpeg).
Re-run: python3 tools/gen_assets.py   (deterministic seeds)"""
import math, os, random, subprocess, wave
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "res", "drawable-nodpi"); RAW = os.path.join(ROOT, "res", "raw")
os.makedirs(RES, exist_ok=True); os.makedirs(RAW, exist_ok=True)
rng = random.Random(20261220)

def lerp(a, b, t): return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))

def arena_scene(path, sky_top, sky_bot, accent, glow, seed, night=False):
    r = random.Random(seed); W, H = 1920, 1080
    img = Image.new("RGB", (W, H)); d = ImageDraw.Draw(img, "RGBA")
    for y in range(H):
        t = y / H
        d.line([(0, y), (W, y)], fill=lerp(sky_top, sky_bot, t ** 1.2))
    # stars / dust
    for _ in range(900 if night else 350):
        x, y = r.random() * W, r.random() * H * 0.62; s = r.random() * 2.4 + 0.4
        a = int(r.random() * 170 + 40)
        d.ellipse([x, y, x + s, y + s], fill=(255, 255, 255, a))
    # distant skyline silhouettes with lit windows
    for layer, (base, col, hmax) in enumerate([(620, lerp(sky_bot, (0,0,0), .55), 330),
                                                (680, lerp(sky_bot, (0,0,0), .78), 240)]):
        x = -40
        while x < W + 40:
            bw = r.randint(70, 190); bh = r.randint(90, hmax)
            d.rectangle([x, base - bh, x + bw, base], fill=col + (235,))
            d.rectangle([x, base - bh, x + bw, base - bh + 4], fill=accent + (150,))
            for _ in range(int(bw * bh / 2600)):
                wx, wy = x + r.random() * (bw - 10), base - bh + r.random() * (bh - 14)
                d.rectangle([wx, wy, wx + 5, wy + 7], fill=(255, 214, 130, r.randint(70, 210)))
            x += bw + r.randint(4, 26)
    # hologram pillars + rings (arena)
    for i in range(9):
        x = 90 + i * 218; top = 300 + (i % 3) * 46
        for k in range(5):
            d.line([(x - k * 3, 720), (x - k * 3, top)], fill=accent + (36 - k * 6,), width=16)
        d.line([(x, 720), (x, top)], fill=accent + (215,), width=5)
        d.ellipse([x - 34, top - 16, x + 34, top + 16], outline=glow + (220,), width=5)
        d.ellipse([x - 12, top - 7, x + 12, top + 7], fill=glow + (255,))
    # perspective grid floor
    horizon = 720
    for i in range(-14, 15):
        d.line([(W/2 + i * 46, horizon), (W/2 + i * 240, H)], fill=accent + (105,), width=3)
    y = horizon; step = 9
    while y < H:
        d.line([(0, y), (W, y)], fill=accent + (120,), width=3); y += step; step *= 1.42
    # centre arena ring + glow
    glow_img = Image.new("RGBA", (W, H), (0, 0, 0, 0)); gd = ImageDraw.Draw(glow_img)
    gd.ellipse([W/2 - 470, horizon - 60, W/2 + 470, horizon + 215], outline=glow + (255,), width=14)
    gd.ellipse([W/2 - 330, horizon - 34, W/2 + 330, horizon + 152], outline=accent + (220,), width=8)
    img.paste(Image.alpha_composite(img.convert("RGBA"),
              glow_img.filter(ImageFilter.GaussianBlur(16))).convert("RGB"), (0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    d.ellipse([W/2 - 470, horizon - 60, W/2 + 470, horizon + 215], outline=glow + (255,), width=6)
    # scanlines + vignette
    for y in range(0, H, 5): d.line([(0, y), (W, y)], fill=(0, 0, 0, 26))
    vig = Image.new("L", (W, H), 0); vd = ImageDraw.Draw(vig)
    vd.ellipse([-W*0.25, -H*0.35, W*1.25, H*1.35], fill=255)
    black = Image.new("RGB", (W, H), (2, 6, 14))
    img = Image.composite(img, black, vig.filter(ImageFilter.GaussianBlur(180)))
    img.save(path, "WEBP", quality=88, method=6)
    print(path, os.path.getsize(path))

def soldier(d, cx, base, s, col, glow, pose):
    """Detailed hologram soldier, pose 0..7 (idle/run/aim/hit/fall variations)."""
    bob = [0, -6, 0, 6, 0, -3, 10, 26][pose] * s
    lean = [0, 8, 0, -8, 4, -14, 22, 40][pose] * s
    hip = (cx + lean * .3, base - 150 * s + bob); neck = (cx + lean, base - 252 * s + bob)
    head = (neck[0] + lean * .25, neck[1] - 42 * s)
    limb = lambda pts, w: d.line(pts, fill=col + (235,), width=max(2, int(w * s)), joint="curve")
    # legs (run cycle / stance)
    la = [( -34, 0), (30, -8), (44, -26), (8, 0), (-26, 0), (20, -4), (52, -6), (70, 14)][pose]
    lb = [(34, 0), (-40, -20), (-8, 0), (-46, -12), (30, 0), (-18, 0), (-30, 4), (-8, 22)][pose]
    limb([hip, (hip[0] - 26*s, base - 76*s + bob), (cx + la[0]*s, base + la[1]*s)], 26)
    limb([hip, (hip[0] + 26*s, base - 76*s + bob), (cx + lb[0]*s, base + lb[1]*s)], 26)
    # torso armour
    d.polygon([(hip[0]-40*s, hip[1]), (hip[0]+40*s, hip[1]),
               (neck[0]+46*s, neck[1]+8*s), (neck[0]-46*s, neck[1]+8*s)], fill=col + (205,))
    d.polygon([(hip[0]-40*s, hip[1]), (hip[0]+40*s, hip[1]),
               (neck[0]+46*s, neck[1]+8*s), (neck[0]-46*s, neck[1]+8*s)], outline=glow + (255,), width=max(2,int(4*s)))
    d.ellipse([neck[0]-17*s, neck[1]+34*s, neck[0]+17*s, neck[1]+68*s], outline=glow + (255,), width=max(2,int(5*s)))
    d.ellipse([neck[0]-5*s, neck[1]+46*s, neck[0]+5*s, neck[1]+56*s], fill=(255, 82, 82, 255))
    for i in range(3):  # armour ribs
        yy = neck[1] + (26 + i * 26) * s
        d.line([(neck[0]-40*s, yy), (neck[0]+40*s, yy)], fill=glow + (120,), width=max(1,int(3*s)))
    # arms + gun (aim pose variants)
    gun_y = neck[1] + [70, 66, 52, 74, 40, 88, 96, 120][pose] * s
    sh = (neck[0] - 44*s, neck[1] + 16*s); sh2 = (neck[0] + 44*s, neck[1] + 16*s)
    grip = (neck[0] + 66*s, gun_y + 14*s); fore = (neck[0] + 128*s, gun_y + 8*s)
    limb([sh, (neck[0]+6*s, gun_y+34*s), grip], 22)
    limb([sh2, (neck[0]+88*s, gun_y+40*s), fore], 22)
    d.polygon([(neck[0]+34*s, gun_y-8*s), (neck[0]+176*s, gun_y-4*s),
               (neck[0]+176*s, gun_y+8*s), (neck[0]+40*s, gun_y+16*s)], fill=(16, 28, 42, 255))
    d.line([(neck[0]+34*s, gun_y-8*s), (neck[0]+176*s, gun_y-4*s)], fill=glow + (255,), width=max(2,int(4*s)))
    d.rectangle([neck[0]+150*s, gun_y-20*s, neck[0]+168*s, gun_y-6*s], fill=(16,28,42,255))
    d.polygon([(grip[0]-8*s, grip[1]), (grip[0]+12*s, grip[1]), (grip[0]+2*s, grip[1]+30*s)], fill=(16,28,42,255))
    # helmet + visor
    d.ellipse([head[0]-34*s, head[1]-34*s, head[0]+34*s, head[1]+38*s], fill=col + (225,))
    d.ellipse([head[0]-34*s, head[1]-34*s, head[0]+34*s, head[1]+38*s], outline=glow + (255,), width=max(2,int(4*s)))
    d.polygon([(head[0]-6*s, head[1]-14*s), (head[0]+34*s, head[1]-8*s),
               (head[0]+30*s, head[1]+12*s), (head[0]-4*s, head[1]+10*s)], fill=glow + (255,))
    d.line([(head[0]-30*s, head[1]-22*s), (head[0]+26*s, head[1]-26*s)], fill=(255,255,255,190), width=max(2,int(5*s)))
    # hologram scanlines
    for yy in range(int(base - 330*s), int(base), max(4, int(9*s))):
        d.line([(cx-110*s, yy), (cx+190*s, yy)], fill=(0, 0, 0, 42), width=2)

def enemy_sheet(path):
    FW, FH, N = 512, 640, 8
    img = Image.new("RGBA", (FW * N, FH), (0, 0, 0, 0)); d = ImageDraw.Draw(img, "RGBA")
    for i in range(N):
        soldier(d, i * FW + 190, FH - 40, 1.55, (24, 120, 160), (0, 229, 255), i)
    img.save(path, "WEBP", quality=90, method=6); print(path, os.path.getsize(path))

import re as _re
WEAPON_IDS = _re.findall(r'add\(new W\("([a-z0-9_]+)"',
    open(os.path.join(ROOT, "src/com/shahriar/tagarena/Weapons.java")).read())

def weapon_sprite(d, wid, x0, y0, cw, ch):
    r = random.Random(hash(wid) & 0xffff)
    hue = r.random(); col = tuple(int(120 + 120 * math.sin(hue * 6.28 + k * 2.1)) for k in range(3))
    dark = (14, 26, 40, 255); cy = y0 + ch * 0.52; L = cw * 0.78; x = x0 + cw * 0.11
    glow = col + (255,)
    melee = any(k in wid for k in "knife katana axe spear mace dagger hammer staff sword club rapier scimitar trident nunchaku halberd shuriken".split())
    bow = "bow" in wid or "slingshot" in wid
    gren = "grenade" in wid or wid in ("molotov",)
    if melee:
        d.polygon([(x, cy+26), (x+L*0.72, cy-30), (x+L, cy-44), (x+L*0.8, cy+6), (x+L*0.2, cy+34)], fill=col+(235,))
        d.line([(x, cy+26), (x+L, cy-44)], fill=(255,255,255,220), width=4)
        d.rectangle([x-6, cy+18, x+34, cy+40], fill=dark)
    elif bow:
        d.arc([x+L*0.25, y0+8, x+L*0.95, y0+ch-8], start=115, end=245, fill=glow, width=9)
        d.line([(x+L*0.42, y0+16), (x+L*0.42, y0+ch-16)], fill=(255,255,255,200), width=3)
        d.line([(x, cy), (x+L, cy)], fill=glow, width=6)
        d.polygon([(x+L, cy), (x+L-26, cy-11), (x+L-26, cy+11)], fill=(255,255,255,255))
    elif gren:
        d.ellipse([x+L*0.32, cy-42, x+L*0.68, cy+46], fill=col+(240,))
        d.rectangle([x+L*0.44, cy-62, x+L*0.56, cy-40], fill=dark)
        d.ellipse([x+L*0.56, cy-74, x+L*0.72, cy-52], outline=(255,255,255,255), width=5)
        for i in range(3): d.line([(x+L*0.34, cy-18+i*26), (x+L*0.66, cy-18+i*26)], fill=dark, width=4)
    else:
        big = any(k in wid for k in "launcher mortar minigun gatling hmg gpmg railgun cannon".split())
        body_h = 46 if big else 30
        d.polygon([(x, cy+body_h*0.5), (x+L*0.16, cy-body_h*0.5), (x+L*0.82, cy-body_h*0.42),
                   (x+L, cy-6), (x+L, cy+8), (x+L*0.8, cy+body_h*0.42), (x+L*0.2, cy+body_h*0.55)], fill=dark)
        d.line([(x+L*0.16, cy-body_h*0.5), (x+L*0.82, cy-body_h*0.42)], fill=glow, width=5)
        d.rectangle([x+L*0.78, cy-body_h*0.42-16, x+L*0.86, cy-body_h*0.42], fill=dark)  # sight
        d.polygon([(x+L*0.42, cy+body_h*0.4), (x+L*0.56, cy+body_h*0.4),
                   (x+L*0.52, cy+body_h*0.4+44), (x+L*0.4, cy+body_h*0.4+40)], fill=col+(240,))  # magazine
        d.polygon([(x+L*0.2, cy+body_h*0.45), (x+L*0.3, cy+body_h*0.45),
                   (x+L*0.26, cy+body_h*0.45+34), (x+L*0.18, cy+body_h*0.45+30)], fill=dark)  # grip
        for i in range(4):  # vents / detail
            vx = x + L * (0.6 + i * 0.055)
            d.line([(vx, cy-10), (vx, cy+10)], fill=glow, width=4)
        d.ellipse([x+L*0.3, cy-9, x+L*0.3+18, cy+9], outline=glow, width=4)
    # soft glow copy handled by caller via blur composite

def weapons_sheet(path):
    cols, cw, ch = 12, 340, 200
    rows = math.ceil(len(WEAPON_IDS) / cols)
    img = Image.new("RGBA", (cols * cw, rows * ch), (0, 0, 0, 0))
    for i, wid in enumerate(WEAPON_IDS):
        layer = Image.new("RGBA", (cw, ch), (0, 0, 0, 0)); ld = ImageDraw.Draw(layer, "RGBA")
        weapon_sprite(ld, wid, 0, 0, cw, ch)
        glow = layer.filter(ImageFilter.GaussianBlur(7))
        x, y = (i % cols) * cw, (i // cols) * ch
        img.alpha_composite(glow, (x, y)); img.alpha_composite(layer, (x, y))
    img.save(path, "WEBP", quality=90, method=6); print(path, len(WEAPON_IDS), os.path.getsize(path))

def pickups(path):
    names = ["medkit", "ammo", "armor", "shield", "speed", "damage"]
    img = Image.new("RGBA", (256 * len(names), 256), (0, 0, 0, 0)); d = ImageDraw.Draw(img, "RGBA")
    cols = [(105,240,174), (255,215,64), (128,222,234), (0,229,255), (255,171,145), (255,82,82)]
    for i, c in enumerate(cols):
        cx, cy = i * 256 + 128, 128
        d.ellipse([cx-104, cy-104, cx+104, cy+104], fill=c + (36,), outline=c + (255,), width=7)
        if i == 0:
            d.rectangle([cx-18, cy-62, cx+18, cy+62], fill=c+(255,)); d.rectangle([cx-62, cy-18, cx+62, cy+18], fill=c+(255,))
        elif i == 1:
            for k in range(3):
                bx = cx - 52 + k * 40
                d.polygon([(bx, cy-58), (bx+24, cy-58), (bx+24, cy+58), (bx, cy+58)], fill=c+(255,))
                d.polygon([(bx, cy-58), (bx+12, cy-84), (bx+24, cy-58)], fill=(255,255,255,255))
        elif i == 2:
            d.polygon([(cx, cy-76), (cx+62, cy-44), (cx+52, cy+40), (cx, cy+80), (cx-52, cy+40), (cx-62, cy-44)], fill=c+(235,))
        elif i == 3:
            d.arc([cx-72, cy-72, cx+72, cy+72], 200, 340, fill=c+(255,), width=16)
            d.line([(cx, cy-72), (cx, cy+72)], fill=c+(255,), width=10)
        elif i == 4:
            d.polygon([(cx+16, cy-84), (cx-44, cy+8), (cx-2, cy+8), (cx-20, cy+84), (cx+48, cy-14), (cx+4, cy-14)], fill=c+(255,))
        else:
            d.ellipse([cx-58, cy-58, cx+58, cy+58], outline=c+(255,), width=12)
            d.ellipse([cx-14, cy-14, cx+14, cy+14], fill=c+(255,))
            for a in range(0, 360, 90):
                d.line([(cx+math.cos(math.radians(a))*66, cy+math.sin(math.radians(a))*66),
                        (cx+math.cos(math.radians(a))*92, cy+math.sin(math.radians(a))*92)], fill=c+(255,), width=10)
    img.save(path, "WEBP", quality=92, method=6); print(path, os.path.getsize(path))

# ---------------- audio ----------------
SR = 44100
def write_ogg(name, stereo, quality=5):
    wav = os.path.join(RAW, name + ".wav"); ogg = os.path.join(RAW, name + ".ogg")
    pcm = np.clip(stereo, -1, 1)
    frames = (pcm * 32767).astype("<i2").tobytes()
    with wave.open(wav, "wb") as w:
        w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes(frames)
    subprocess.run(["ffmpeg", "-y", "-v", "error", "-i", wav, "-c:a", "libvorbis",
                    "-q:a", str(quality), ogg], check=True)
    os.remove(wav); print(ogg, os.path.getsize(ogg))

def tone(freq, dur, vol=0.3, kind="sine", attack=0.01, decay=None):
    t = np.arange(int(SR * dur)) / SR
    if kind == "sine": s = np.sin(2 * np.pi * freq * t)
    elif kind == "saw": s = 2 * ((freq * t) % 1) - 1
    elif kind == "square": s = np.sign(np.sin(2 * np.pi * freq * t))
    elif kind == "tri": s = 2 * np.abs(2 * ((freq * t) % 1) - 1) - 1
    env = np.minimum(1, t / max(attack, 1e-4))
    if decay: env *= np.exp(-t / decay)
    else: env *= np.minimum(1, (dur - t) / 0.05 + 0.2)
    return s * vol * env

def noise(dur, vol=0.4, lp=0.25, decay=0.08, seed=1):
    r = np.random.default_rng(seed); n = int(SR * dur)
    x = r.standard_normal(n); y = np.zeros(n); a = lp
    for i in range(n): y[i] = y[i-1] + a * (x[i] - y[i-1]) if i else x[i] * a
    t = np.arange(n) / SR
    return y / (np.max(np.abs(y)) + 1e-9) * vol * np.exp(-t / decay)

def place(buf, sig, at, pan=0.0):
    i = int(at * SR); n = min(len(sig), len(buf) - i)
    if n <= 0: return
    buf[i:i+n, 0] += sig[:n] * math.sqrt((1 - pan) / 2) * 1.4
    buf[i:i+n, 1] += sig[:n] * math.sqrt((1 + pan) / 2) * 1.4

def music(name, bpm, root, mode, seed, energy):
    """Original loop: chord pads, bass, arp, drums. 16 bars."""
    r = np.random.default_rng(seed); beat = 60.0 / bpm; bars = 16
    dur = beat * 4 * bars; buf = np.zeros((int(SR * dur) + SR, 2))
    scale = [0, 2, 3, 5, 7, 8, 10] if mode == "minor" else [0, 2, 4, 5, 7, 9, 11]
    prog = [0, 5, 3, 6] if mode == "minor" else [0, 4, 5, 3]
    f = lambda semi: root * 2 ** (semi / 12)
    for bar in range(bars):
        deg = prog[bar % 4]; base = scale[deg % 7] + 12 * (deg // 7)
        chord = [base, base + (3 if mode == "minor" else 4), base + 7, base + 14]
        t0 = bar * beat * 4
        for j, semi in enumerate(chord):  # pad
            place(buf, tone(f(semi), beat * 4, 0.055, "tri", attack=beat * 0.8), t0, pan=-0.4 + j * 0.27)
            place(buf, tone(f(semi) * 2, beat * 4, 0.02, "sine", attack=beat), t0, pan=0.4 - j * 0.27)
        for b in range(4):  # bass + kick
            place(buf, tone(f(base - 12), beat * 0.9, 0.30, "sine", decay=beat * 0.5), t0 + b * beat)
            place(buf, tone(120, 0.16, 0.5 * energy, "sine", decay=0.07), t0 + b * beat)
            if b % 2 == 1: place(buf, noise(0.14, 0.22 * energy, 0.5, 0.05, seed + bar * 4 + b), t0 + b * beat)
            for h in range(2):
                place(buf, noise(0.04, 0.07 * energy, 0.9, 0.015, seed + 99 + bar * 8 + b * 2 + h),
                      t0 + (b + h * 0.5) * beat, pan=0.25 if h else -0.25)
        steps = 16  # arp melody
        for s_i in range(steps):
            if r.random() < 0.32: continue
            semi = chord[int(r.integers(0, len(chord)))] + 12
            place(buf, tone(f(semi), beat * 0.45, 0.11, "tri", decay=beat * 0.3),
                  t0 + s_i * beat / 4, pan=float(r.uniform(-0.5, 0.5)))
    buf = buf[:int(SR * dur)]
    # gentle loop crossfade
    xf = SR // 2; buf[:xf] = buf[:xf] * np.linspace(0.7, 1, xf)[:, None] + buf[-xf:] * np.linspace(0.3, 0, xf)[:, None]
    buf /= (np.max(np.abs(buf)) + 1e-9); buf *= 0.82
    write_ogg(name, buf, quality=7)

def sfx():
    def mix(*sigs):
        n=max(len(x) for x in sigs); out=np.zeros(n)
        for x in sigs: out[:len(x)]+=x
        return out
    def one(name, sig, pan=0.0):
        buf = np.zeros((len(sig) + 2048, 2)); place(buf, sig, 0, pan)
        buf /= (np.max(np.abs(buf)) + 1e-9); write_ogg("sfx_" + name, buf * 0.9, quality=5)
    one("shot", mix(noise(0.22, .9, .55, .05, 3), tone(140, .18, .5, "sine", decay=.05)))
    one("shot_heavy", mix(noise(0.4, 1, .3, .11, 4), tone(80, .35, .7, "sine", decay=.12)))
    one("shot_auto", mix(noise(0.13, .8, .6, .035, 5), tone(180, .1, .4, "sine", decay=.03)))
    one("shotgun", mix(noise(0.5, 1, .22, .16, 6), tone(65, .45, .8, "sine", decay=.16)))
    one("sniper", mix(noise(0.7, 1, .35, .22, 7), tone(55, .6, .8, "sine", decay=.25)))
    one("pistol", mix(noise(0.16, .85, .65, .04, 8), tone(220, .12, .4, "sine", decay=.035)))
    one("boom", mix(noise(1.1, 1, .12, .4, 9), tone(42, 1.0, .9, "sine", decay=.45)))
    one("launch", mix(noise(0.8, .6, .3, .3, 10), tone(300, .7, .25, "saw", decay=.4)))
    t = np.arange(int(SR * .35)) / SR
    one("laser", np.sin(2*np.pi*(1600-1100*t/.35)*t) * .4 * np.exp(-t/.12))
    one("plasma", mix(np.sin(2*np.pi*(500+900*t/.35)*t) * .42 * np.exp(-t/.14), noise(.3, .25, .4, .1, 11)))
    one("rail", mix(np.sin(2*np.pi*(200+2200*t/.35)*t) * .5 * (t/.35), noise(.35, .5, .5, .1, 12)))
    one("freeze", mix(np.sin(2*np.pi*(1400-900*t/.35)*t) * .35 * np.exp(-t/.16), noise(.35, .3, .8, .12, 13)))
    one("flame", noise(0.5, .7, .18, .3, 14))
    one("bow", mix(tone(700, .25, .3, "tri", decay=.1), noise(.2, .35, .7, .06, 15)))
    one("slash", noise(0.22, .55, .85, .07, 16))
    one("melee_hit", mix(noise(0.25, .8, .3, .09, 17), tone(110, .22, .6, "sine", decay=.09)))
    one("hit", tone(1500, .09, .35, "sine", decay=.035))
    one("headshot", mix(tone(2200, .14, .4, "sine", decay=.06), tone(3300, .1, .25, "sine", decay=.04)))
    one("tag", mix(tone(700, .35, .4, "tri", decay=.2), np.concatenate([np.zeros(SR//8), tone(1400, .3, .4, "tri", decay=.18)])))
    one("hurt", tone(160, .25, .55, "saw", decay=.12))
    one("reload", mix(noise(.12, .4, .8, .04, 18), np.concatenate([np.zeros(SR//5), noise(.12, .45, .7, .04, 19)])))
    one("empty", tone(950, .07, .3, "square", decay=.03))
    one("pickup", mix(tone(880, .3, .35, "tri", decay=.15), np.concatenate([np.zeros(SR//10), tone(1320, .3, .35, "tri", decay=.15)])))
    one("scan", np.sin(2*np.pi*(500+700*np.arange(int(SR*.6))/SR/.6)*np.arange(int(SR*.6))/SR) * .3)
    one("lock", tone(1900, .22, .4, "sine", decay=.1))
    one("click", tone(1100, .06, .3, "tri", decay=.025))
    one("win", mix(*[np.concatenate([np.zeros(int(SR*.14*i)), tone(fq, .7, .32, "tri", decay=.35)])
                   for i, fq in enumerate([523, 659, 784, 1047])]))
    one("lose", mix(*[np.concatenate([np.zeros(int(SR*.18*i)), tone(fq, .8, .3, "tri", decay=.4)])
                    for i, fq in enumerate([392, 330, 262, 196])]))
    one("shieldblock", mix(tone(520, .18, .45, "square", decay=.07), noise(.15, .3, .6, .05, 20)))
    one("refill", np.sin(2*np.pi*(600+1200*np.arange(int(SR*.4))/SR/.4)*np.arange(int(SR*.4))/SR) * .35)
    one("round", mix(tone(440, .5, .4, "tri", decay=.25), np.concatenate([np.zeros(SR//4), tone(880, .5, .4, "tri", decay=.25)])))
    one("connect", mix(tone(700, .4, .35, "tri", decay=.2), np.concatenate([np.zeros(SR//6), tone(1400, .4, .35, "tri", decay=.2)])))
    one("taser", mix(noise(0.35, .5, .95, .2, 21), tone(2400, .3, .2, "square", decay=.15)))
    one("throw", noise(0.3, .4, .5, .14, 22))

if __name__ == "__main__":
    arena_scene(os.path.join(RES, "menu_bg.webp"), (4, 18, 42), (8, 62, 96), (0, 184, 212), (0, 229, 255), 11)
    arena_scene(os.path.join(RES, "splash_bg.webp"), (2, 10, 30), (6, 44, 84), (0, 150, 200), (105, 240, 174), 22, night=True)
    arena_scene(os.path.join(RES, "arena_day.webp"), (10, 42, 78), (16, 96, 120), (0, 200, 220), (255, 215, 64), 33)
    arena_scene(os.path.join(RES, "arena_night.webp"), (1, 6, 20), (4, 26, 52), (0, 140, 190), (105, 240, 174), 44, night=True)
    enemy_sheet(os.path.join(RES, "enemy_sheet.webp"))
    weapons_sheet(os.path.join(RES, "weapons_sheet.webp"))
    pickups(os.path.join(RES, "pickups.webp"))
    music("music_menu", 92, 220.0, "minor", 101, 0.55)
    music("music_battle", 128, 196.0, "minor", 202, 1.0)
    music("music_night", 76, 174.61, "minor", 303, 0.35)
    sfx()

def extra_art():
    # hero character (menu + profile), victory / defeat scenes (result screen)
    img = Image.new("RGBA", (900, 1100), (0, 0, 0, 0)); d = ImageDraw.Draw(img, "RGBA")
    soldier(d, 330, 1060, 2.9, (20, 110, 155), (0, 229, 255), 4)
    img.save(os.path.join(RES, "hero.webp"), "WEBP", quality=92, method=6)
    print("hero", os.path.getsize(os.path.join(RES, "hero.webp")))
    arena_scene(os.path.join(RES, "victory_bg.webp"), (6, 30, 26), (10, 84, 70), (0, 220, 180), (255, 215, 64), 55)
    arena_scene(os.path.join(RES, "defeat_bg.webp"), (26, 8, 18), (74, 16, 34), (220, 60, 90), (255, 120, 90), 66, night=True)
