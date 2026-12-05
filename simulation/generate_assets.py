#!/usr/bin/env python3
"""
Generates original, royalty-free acoustic-inspired WAV sound effects,
optional Renaissance Dorian modal ambient music, and launcher icon PNGs
for Révjog (1526).
"""
import os
import wave
import math
import numpy as np
from PIL import Image, ImageDraw

ROOT = "artifacts/file_generation/ttl=63d/intermediate/Revjog/app/src/main/res"
RAW_DIR = os.path.join(ROOT, "raw")
SR = 22050


def save_wav(filename: str, samples: np.ndarray):
    os.makedirs(RAW_DIR, exist_ok=True)
    path = os.path.join(RAW_DIR, filename)
    clipped = np.clip(samples, -1.0, 1.0)
    pcm = (clipped * 32767.0).astype(np.int16)
    with wave.open(path, "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SR)
        wf.writeframes(pcm.tobytes())


def wood_tap(freq=420.0, duration=0.08, amp=0.55):
    t = np.linspace(0, duration, int(SR * duration), endpoint=False)
    env = np.exp(-t * 55.0)
    sig = (
        0.65 * np.sin(2 * np.pi * freq * t)
        + 0.25 * np.sin(2 * np.pi * (freq * 2.13) * t)
        + 0.10 * np.sin(2 * np.pi * (freq * 3.41) * t)
    )
    return sig * env * amp


def harp_note(freq: float, duration: float, amp: float = 0.35):
    t = np.linspace(0, duration, int(SR * duration), endpoint=False)
    attack = np.minimum(1.0, t / 0.012)
    decay = np.exp(-t * (2.8 / max(0.3, duration)))
    sig = (
        0.60 * np.sin(2 * np.pi * freq * t)
        + 0.24 * np.sin(2 * np.pi * freq * 2.0 * t)
        + 0.10 * np.sin(2 * np.pi * freq * 3.0 * t)
        + 0.06 * np.sin(2 * np.pi * freq * 4.0 * t)
    )
    return sig * attack * decay * amp


def generate_audio():
    # 1. Select cell: crisp light wood tap
    save_wav("sfx_select.wav", wood_tap(520.0, 0.065, 0.45))

    # 2. Confirm proposal: warm double wooden knock
    k1 = wood_tap(340.0, 0.08, 0.50)
    gap = np.zeros(int(SR * 0.045))
    k2 = wood_tap(460.0, 0.09, 0.55)
    save_wav("sfx_propose.wav", np.concatenate([k1, gap, k2]))

    # 3. Place wooden/bone discs: deeper resonant walnut thud
    t = np.linspace(0, 0.13, int(SR * 0.13), endpoint=False)
    env = np.exp(-t * 32.0)
    thud = (
        0.70 * np.sin(2 * np.pi * 195.0 * t * np.exp(-t * 2.5))
        + 0.25 * np.sin(2 * np.pi * 390.0 * t)
        + 0.05 * np.sin(2 * np.pi * 880.0 * t)
    ) * env * 0.65
    save_wav("sfx_place.wav", thud)

    # 4. Scoring square completed: Renaissance D-minor / D-Dorian harp fifth + octave
    dur = 0.42
    n_len = int(SR * dur)
    buf = np.zeros(n_len)
    for idx, f in enumerate([293.66, 440.0, 587.33]):
        offset = int(idx * 0.04 * SR)
        note = harp_note(f, dur - idx * 0.04, 0.28)
        buf[offset : offset + len(note)] += note
    save_wav("sfx_score.wav", buf)

    # 5. Victory cadence (D4 -> F4 -> A4 -> D5)
    v_dur = 1.15
    v_buf = np.zeros(int(SR * v_dur))
    for i, f in enumerate([293.66, 349.23, 440.0, 587.33]):
        off = int(i * 0.14 * SR)
        note = harp_note(f, v_dur - i * 0.14, 0.30)
        v_buf[off : off + len(note)] += note
    save_wav("sfx_win.wav", v_buf)

    # 6. Defeat cadence (A4 -> F4 -> E4 -> D4)
    l_dur = 1.15
    l_buf = np.zeros(int(SR * l_dur))
    for i, f in enumerate([440.0, 349.23, 329.63, 293.66]):
        off = int(i * 0.17 * SR)
        note = harp_note(f, l_dur - i * 0.17, 0.26)
        l_buf[off : off + len(note)] += note
    save_wav("sfx_lose.wav", l_buf)

    # 7. Draw cadence (D4 + A4 open fifth)
    d_dur = 0.75
    d_buf = harp_note(293.66, d_dur, 0.26) + harp_note(440.0, d_dur, 0.24)
    save_wav("sfx_draw.wav", d_buf)

    # 8. Subtle looping 1526 Dorian modal harp/lute background ambient (~12 seconds)
    loop_dur = 12.0
    m_buf = np.zeros(int(SR * loop_dur))
    # D Dorian progression: Dm - C - G - Dm (gentle plucked arpeggios)
    melody = [
        (0.0, 146.83, 1.8), (0.5, 220.00, 1.4), (1.0, 293.66, 1.4), (1.5, 349.23, 1.5),
        (2.0, 329.63, 1.2), (2.5, 293.66, 1.2),
        (3.0, 130.81, 1.8), (3.5, 196.00, 1.4), (4.0, 261.63, 1.4), (4.5, 329.63, 1.5),
        (5.0, 293.66, 1.2), (5.5, 261.63, 1.2),
        (6.0, 196.00, 1.8), (6.5, 246.94, 1.4), (7.0, 293.66, 1.4), (7.5, 392.00, 1.5),
        (8.0, 349.23, 1.2), (8.5, 329.63, 1.2),
        (9.0, 146.83, 2.6), (9.5, 220.00, 2.2), (10.0, 293.66, 2.0), (10.5, 349.23, 1.5),
        (11.0, 293.66, 1.0),
    ]
    for start_s, freq, dur_s in melody:
        off = int(start_s * SR)
        rem = min(dur_s, loop_dur - start_s)
        note = harp_note(freq, rem, 0.14)
        m_buf[off : off + len(note)] += note
    # Smooth loop fade
    fade = int(0.08 * SR)
    m_buf[:fade] *= np.linspace(0, 1, fade)
    m_buf[-fade:] *= np.linspace(1, 0, fade)
    save_wav("music_danube_1526.wav", m_buf)


def draw_icon(size: int, round_mask: bool = False) -> Image.Image:
    # Draw at 4x supersampling for crisp anti-aliased edges
    s = size * 4
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)

    # Background: Deep carved walnut with antique brass double frame
    walnut = (44, 30, 22, 255)
    brass = (197, 155, 67, 255)
    brass_dark = (138, 104, 38, 255)
    parchment = (244, 234, 213, 255)
    ebony = (32, 24, 20, 255)
    danube = (46, 74, 89, 255)

    pad = int(s * 0.04)
    if round_mask:
        draw.ellipse([pad, pad, s - pad, s - pad], fill=walnut, outline=brass, width=max(2, s // 28))
    else:
        draw.rounded_rectangle([pad, pad, s - pad, s - pad], radius=s // 5, fill=walnut, outline=brass, width=max(2, s // 28))

    # Inner decorative Danube river band
    band_top = int(s * 0.44)
    band_bot = int(s * 0.56)
    draw.rectangle([int(s * 0.14), band_top, int(s * 0.86), band_bot], fill=danube)

    # 2x2 Rarity Grid Emblem in center: 1 Light bone disc + 3 Dark ebony discs (visualizing the Law of Rarity!)
    grid_pad = int(s * 0.22)
    cell = (s - 2 * grid_pad) // 2
    r_disc = int(cell * 0.38)
    for rr in range(2):
        for cc in range(2):
            cx = grid_pad + cc * cell + cell // 2
            cy = grid_pad + rr * cell + cell // 2
            # Subtle brass cell outline
            draw.rectangle(
                [grid_pad + cc * cell, grid_pad + rr * cell, grid_pad + (cc + 1) * cell, grid_pad + (rr + 1) * cell],
                outline=brass_dark,
                width=max(1, s // 96),
            )
            is_light = (rr == 0 and cc == 0)
            fill = parchment if is_light else ebony
            outline = brass if is_light else brass_dark
            draw.ellipse([cx - r_disc, cy - r_disc, cx + r_disc, cy + r_disc], fill=fill, outline=outline, width=max(2, s // 48))
            if is_light:
                # Golden rarity highlight dot in center of the rare Light disc
                dot = max(2, r_disc // 3)
                draw.ellipse([cx - dot, cy - dot, cx + dot, cy + dot], fill=brass)

    return img.resize((size, size), Image.Resampling.LANCZOS)


def generate_icons():
    densities = {
        "mipmap-mdpi": 48,
        "mipmap-hdpi": 72,
        "mipmap-xhdpi": 96,
        "mipmap-xxhdpi": 144,
        "mipmap-xxxhdpi": 192,
    }
    for folder, px in densities.items():
        out_dir = os.path.join(ROOT, folder)
        os.makedirs(out_dir, exist_ok=True)
        draw_icon(px, round_mask=False).save(os.path.join(out_dir, "ic_launcher.png"))
        draw_icon(px, round_mask=True).save(os.path.join(out_dir, "ic_launcher_round.png"))


if __name__ == "__main__":
    generate_audio()
    generate_icons()
    print("Generated all WAV audio assets and mipmap PNG launcher icons successfully.")
