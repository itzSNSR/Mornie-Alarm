#!/usr/bin/env python3
"""Generate Mornie's original built-in sounds.

All audio is synthesised from sine/triangle partials and simple noise. No
third-party samples are used, so the output is original and licence-free.
Run from the repository root: python scripts/generate_sounds.py
"""
from __future__ import annotations

import array
import math
import random
import struct
import wave
from pathlib import Path

RATE = 16000
OUT = Path(__file__).resolve().parent.parent / "app/src/main/res/raw"


def note(freq: float, t: float) -> float:
    return 2.0 * math.pi * freq * t


def env(t: float, length: float, attack: float = 0.02, release: float = 0.35) -> float:
    if t < 0 or t > length:
        return 0.0
    a = min(1.0, t / attack) if attack > 0 else 1.0
    r = min(1.0, (length - t) / release) if release > 0 else 1.0
    return max(0.0, min(a, r))


def bell(freq: float, t: float) -> float:
    return (
        0.62 * math.sin(note(freq, t))
        + 0.22 * math.sin(note(freq * 2.01, t))
        + 0.10 * math.sin(note(freq * 3.0, t))
        + 0.05 * math.sin(note(freq * 4.2, t))
    )


def pluck(freq: float, t: float, decay: float = 2.2) -> float:
    return math.sin(note(freq, t)) * math.exp(-t * decay)


def pad(freq: float, t: float) -> float:
    vib = 0.0018 * math.sin(2 * math.pi * 0.18 * t)
    return (
        0.45 * math.sin(note(freq, t) + vib)
        + 0.28 * math.sin(note(freq * 2.0, t))
        + 0.12 * math.sin(note(freq * 0.5, t))
        + 0.06 * math.sin(note(freq * 3.0, t) + 0.4)
    )


def bird(t: float, base: float, seed: int) -> float:
    rnd = random.Random(seed)
    out = 0.0
    for _ in range(3):
        start = rnd.uniform(0.0, 0.85)
        if start <= t <= start + 0.12:
            local = t - start
            freq = base * (1.0 + 0.45 * local / 0.12)
            out += 0.16 * math.sin(note(freq, local)) * math.sin(math.pi * local / 0.12)
    return out


def write(name: str, samples: array.array) -> None:
    path = OUT / name
    with wave.open(str(path), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(samples.tobytes())
    print(f"{path.name}: {path.stat().st_size} bytes")


def render(duration: float, fn) -> array.array:
    total = int(duration * RATE)
    data = array.array("h")
    peak = 0.0
    raw = [0.0] * total
    for i in range(total):
        t = i / RATE
        v = fn(t)
        raw[i] = v
        peak = max(peak, abs(v))
    gain = 0.82 / peak if peak > 0 else 1.0
    fade = int(0.035 * RATE)
    for i, v in enumerate(raw):
        if i < fade:
            v *= i / fade
        if i >= total - fade:
            v *= (total - i) / fade
        data.append(int(max(-1.0, min(1.0, v * gain)) * 32767))
    return data


def golden_sunrise(t: float) -> float:
    # Warm marimba arpeggio that repeats every 4 seconds.
    pattern = [523.25, 659.25, 783.99, 659.25, 587.33, 783.99, 880.0, 783.99]
    beat = 0.5
    idx = int(t / beat) % len(pattern)
    local = t % beat
    tone = bell(pattern[idx], local) * math.exp(-local * 2.4) * 0.55
    bass = math.sin(note(pattern[(int(t / 4) * 2) % len(pattern)] / 2, t)) * 0.12
    return tone + bass


def morning_forest(t: float) -> float:
    pad_note = 220.0 * (1.0 if int(t / 8) % 2 == 0 else 1.25)
    base = pad(pad_note, t) * 0.18
    chirp = bird(t % 2.6, 2100.0, int(t / 2.6)) + bird((t + 0.7) % 3.4, 2750.0, 11 + int(t / 3.4))
    return base + chirp * 0.6


def soft_horizon(t: float) -> float:
    chord = [261.63, 329.63, 392.0]
    s = sum(pad(f * (1.0 + 0.002 * math.sin(t * 0.12 + i)), t) for i, f in enumerate(chord))
    swell = 0.55 + 0.45 * math.sin(2 * math.pi * t / 8.0)
    return s * 0.12 * swell


def dream_escape(t: float) -> float:
    melody = [783.99, 659.25, 587.33, 523.25, 587.33, 659.25, 783.99, 1046.5]
    step = 0.75
    idx = int(t / step) % len(melody)
    local = t % step
    return pluck(melody[idx], local, 1.6) * 0.42 + math.sin(note(130.81, t)) * 0.06


def fresh_start(t: float) -> float:
    chords = [[261.63, 329.63, 392.0], [293.66, 369.99, 440.0], [329.63, 415.3, 493.88], [261.63, 349.23, 392.0]]
    bar = int(t / 2.0) % len(chords)
    local = t % 2.0
    strum = sum(pluck(f, local + i * 0.03, 2.0) for i, f in enumerate(chords[bar])) * 0.24
    return strum


def morning_energy(t: float) -> float:
    pattern = [659.25, 783.99, 987.77, 783.99, 880.0, 987.77, 1174.66, 987.77]
    step = 0.25
    idx = int(t / step) % len(pattern)
    local = t % step
    lead = math.sin(note(pattern[idx], local)) * math.exp(-local * 9) * 0.44
    pulse = math.sin(note(164.81, t)) * (0.18 if int(t * 2) % 4 == 0 else 0.05)
    return lead + pulse


def midnight_echo(t: float) -> float:
    melody = [440.0, 523.25, 659.25, 523.25]
    step = 1.0
    idx = int(t / step) % len(melody)
    local = t % step
    return bell(melody[idx], local) * math.exp(-local * 1.2) * 0.32 + pad(110.0, t) * 0.08


def gentle_reminder(t: float) -> float:
    if t < 0.9:
        return bell(1046.5, t) * math.exp(-t * 4.0) * 0.45
    if t < 1.8:
        return bell(783.99, t - 0.9) * math.exp(-(t - 0.9) * 4.0) * 0.42
    return 0.0


SOUNDS = [
    ("golden_sunrise.wav", 24.0, golden_sunrise),
    ("morning_forest.wav", 24.0, morning_forest),
    ("soft_horizon.wav", 24.0, soft_horizon),
    ("dream_escape.wav", 24.0, dream_escape),
    ("fresh_start.wav", 24.0, fresh_start),
    ("morning_energy.wav", 24.0, morning_energy),
    ("midnight_echo.wav", 24.0, midnight_echo),
    ("gentle_reminder.wav", 1.8, gentle_reminder),
]


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    for name, duration, fn in SOUNDS:
        write(name, render(duration, fn))


if __name__ == "__main__":
    main()
