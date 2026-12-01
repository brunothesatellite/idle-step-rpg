"""Génère les trois effets sonores des sorts de gardien (CC0, projet)."""

import math
import os
import random
import struct
import wave

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
RATE = 22050


def write(name: str, samples: list[float]) -> None:
    pcm = b"".join(struct.pack("<h", max(-32767, min(32767, int(s * 32767)))) for s in samples)
    for base in (os.path.join(ROOT, "assets", "audio"),
                 os.path.join(ROOT, "android", "app", "src", "main", "assets", "audio")):
        os.makedirs(base, exist_ok=True)
        with wave.open(os.path.join(base, name), "wb") as out:
            out.setnchannels(1)
            out.setsampwidth(2)
            out.setframerate(RATE)
            out.writeframes(pcm)
    print("wrote", name)


def ice() -> list[float]:
    rng = random.Random(7)
    n = int(RATE * 1.25)
    out = []
    for i in range(n):
        t = i / RATE
        env = math.exp(-3.4 * t) * min(1.0, t * 30)
        shimmer = math.sin(2 * math.pi * (1250 - 380 * t) * t)
        sparkle = math.sin(2 * math.pi * (2100 - 500 * t) * t) * 0.45
        noise = (rng.random() * 2 - 1) * 0.10 * math.exp(-6.0 * t)
        out.append((shimmer * 0.45 + sparkle + noise) * env * 0.35)
    return out


def fire() -> list[float]:
    rng = random.Random(11)
    n = int(RATE * 1.15)
    out = []
    low = 0.0
    for i in range(n):
        t = i / RATE
        env = math.exp(-2.6 * t) * min(1.0, t * 25)
        freq = 90 - 38 * min(1.0, t / 0.9)
        low += 2 * math.pi * freq / RATE
        rumble = math.sin(low) * 0.55
        noise = (rng.random() * 2 - 1) * 0.45 * math.exp(-1.5 * t)
        crackle = 0.0
        if rng.random() < 0.012:
            crackle = (rng.random() * 2 - 1) * 0.6
        out.append((rumble + noise + crackle) * env * 0.32)
    return out


def bell() -> list[float]:
    rng = random.Random(3)
    n = int(RATE * 2.0)
    partials = ((220.0, 0.55), (440.0, 0.30), (661.0, 0.18), (882.0, 0.12), (1320.0, 0.06))
    out = []
    for i in range(n):
        t = i / RATE
        value = 0.0
        for freq, amp in partials:
            value += math.sin(2 * math.pi * freq * t) * amp * math.exp(-1.7 * t)
        if t < 0.015:
            value += (rng.random() * 2 - 1) * 0.25 * (1 - t / 0.015)
        out.append(value * 0.32)
    return out


def main() -> None:
    write("spell_ice.wav", ice())
    write("spell_fire.wav", fire())
    write("spell_bell.wav", bell())


if __name__ == "__main__":
    main()
