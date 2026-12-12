"""Synthesize all game SFX as 16-bit mono WAV files."""
import numpy as np, wave, os

SR = 44100
OUT = os.path.join(os.path.dirname(__file__), "app", "src", "main", "assets", "sounds")
os.makedirs(OUT, exist_ok=True)


def save(name, data, gain=1.0):
    data = np.asarray(data, dtype=np.float64) * gain
    peak = np.max(np.abs(data)) or 1.0
    if peak > 1.0:
        data = data / peak
    pcm = (data * 32767).astype(np.int16)
    with wave.open(os.path.join(OUT, name), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())
    print(name, "%.2fs" % (len(data) / SR))


def t(dur):
    return np.linspace(0, dur, int(SR * dur), endpoint=False)


def env(n, a, d, curve=3.0):
    """attack/decay envelope over n samples"""
    x = np.linspace(0, 1, n)
    e = np.minimum(x / max(a, 1e-6), 1.0)
    dec = np.exp(-curve * np.maximum(x - a, 0) / max(1 - a, 1e-6))
    return e * dec


rng = np.random.default_rng(7)


def noise(dur):
    return rng.uniform(-1, 1, int(SR * dur))


def lowpass(sig, alpha):
    out = np.empty_like(sig)
    acc = 0.0
    for i, s in enumerate(sig):
        acc += alpha * (s - acc)
        out[i] = acc
    return out


def sine_sweep(dur, f0, f1, curve=1.0):
    x = t(dur)
    p = (x / dur) ** curve
    f = f0 + (f1 - f0) * p
    phase = 2 * np.pi * np.cumsum(f) / SR
    return np.sin(phase)


# ---- jab: quick mid punch: noise snap + 150Hz body ----
n = 0.16
snap = lowpass(noise(n), 0.35) * env(int(SR * n), 0.01, 1, 26) * 0.9
body = sine_sweep(n, 190, 60, 0.6) * env(int(SR * n), 0.008, 1, 20) * 0.8
save("jab.wav", snap * 0.7 + body)

# ---- heavy: deep impact ----
n = 0.42
snap = lowpass(noise(n), 0.18) * env(int(SR * n), 0.012, 1, 14) * 1.0
body = sine_sweep(n, 120, 34, 0.5) * env(int(SR * n), 0.01, 1, 9) * 1.1
crack = lowpass(noise(n), 0.6) * env(int(SR * n), 0.004, 1, 55) * 0.5
save("heavy.wav", snap + body + crack)

# ---- block: metallic clang ----
n = 0.5
x = t(n)
clang = (np.sin(2 * np.pi * 720 * x) * 0.5 + np.sin(2 * np.pi * 1080 * x) * 0.3
         + np.sin(2 * np.pi * 1450 * x) * 0.22 + np.sin(2 * np.pi * 2310 * x) * 0.12)
clang *= env(int(SR * n), 0.004, 1, 11)
cl = lowpass(noise(n), 0.5) * env(int(SR * n), 0.002, 1, 60) * 0.4
save("block.wav", clang + cl)

# ---- whoosh: band noise sweep ----
n = 0.22
sweep = np.concatenate([np.linspace(0.2, 1.0, int(SR * n * 0.55)), np.linspace(1.0, 0.1, int(SR * n * 0.45))])
w = lowpass(noise(n), 0.12)[: len(sweep)]
e = env(len(sweep), 0.12, 1, 4)
save("whoosh.wav", w * sweep * e, 2.2)

# ---- bell: ring ding x2 ----
def bell_hit(f0, dur):
    x = t(dur)
    s = (np.sin(2 * np.pi * f0 * x) * 1.0 + np.sin(2 * np.pi * f0 * 2.76 * x) * 0.45
         + np.sin(2 * np.pi * f0 * 5.4 * x) * 0.2 + np.sin(2 * np.pi * f0 * 8.9 * x) * 0.08)
    s *= np.exp(-3.2 * x)
    return s

n = 2.4
sig = np.zeros(int(SR * n))
b1 = bell_hit(660, 2.3)
sig[: len(b1)] += b1
i = int(SR * 0.65)
b2 = bell_hit(660, 1.7) * 0.85
sig[i:i + len(b2)] += b2
save("bell.wav", sig, 0.6)

# ---- ko: massive impact + descending boom ----
n = 1.6
boom = sine_sweep(n, 90, 22, 0.4) * env(int(SR * n), 0.01, 1, 4.5) * 1.2
crash = lowpass(noise(n), 0.25) * env(int(SR * n), 0.01, 1, 6) * 0.9
metal = (np.sin(2 * np.pi * 340 * t(n)) * np.exp(-5 * t(n)) * 0.3)
save("ko.wav", boom + crash + metal)

# ---- special charge: rising energy ----
n = 1.1
rise = sine_sweep(n, 180, 900, 1.6) * (0.4 + 0.6 * t(n) / n)
shimmer = np.sin(2 * np.pi * 1350 * t(n)) * np.exp(-2.5 * t(n)) * 0.15
save("charge.wav", rise * 0.5 + shimmer, 0.8)

# ---- special fire: blast ----
n = 0.9
blast = lowpass(noise(n), 0.3) * env(int(SR * n), 0.006, 1, 7) * 1.1
boom = sine_sweep(n, 240, 45, 0.7) * env(int(SR * n), 0.006, 1, 6)
save("special.wav", blast + boom)

# ---- ui click ----
n = 0.07
click = np.sin(2 * np.pi * 1250 * t(n)) * env(int(SR * n), 0.002, 1, 40)
save("ui.wav", click, 0.5)

# ---- round win: short arpeggio jingle ----
notes = [(523, 0.0), (659, 0.13), (784, 0.26), (1047, 0.4)]
n = 1.5
sig = np.zeros(int(SR * n))
for f, st in notes:
    d = 0.8
    seg = (np.sin(2 * np.pi * f * t(d)) + 0.4 * np.sin(2 * np.pi * f * 2 * t(d)))
    seg *= np.exp(-3.5 * t(d))
    i = int(SR * st)
    sig[i:i + len(seg)] += seg
save("win.wav", sig, 0.55)

# ---- lose: descending ----
notes = [(392, 0.0), (330, 0.2), (262, 0.4), (196, 0.62)]
n = 2.2
sig = np.zeros(int(SR * n))
for f, st in notes:
    d = 1.2
    seg = (np.sin(2 * np.pi * f * t(d)) + 0.35 * np.sin(2 * np.pi * f * 0.5 * t(d)))
    seg *= np.exp(-2.8 * t(d))
    i = int(SR * st)
    sig[i:i + len(seg)] += seg
save("lose.wav", sig, 0.55)

# ---- crowd ambience loop ----
n = 6.0
base = lowpass(noise(n), 0.06)
x = t(n)
wob = 0.75 + 0.25 * np.sin(2 * np.pi * x / 3.1) * np.sin(2 * np.pi * x / 1.7 + 1.3)
cheer = lowpass(noise(n), 0.10) * (0.4 + 0.3 * np.sin(2 * np.pi * x / 2.3 + 0.7))
loop = (base * 0.8 + cheer * 0.5) * wob
fade = int(SR * 0.4)
ramp = np.linspace(0, 1, fade)
loop[:fade] *= ramp
loop[-fade:] *= ramp[::-1]
save("crowd.wav", loop, 1.6)

# ---- hit high (head snap) ----
n = 0.3
snap = lowpass(noise(n), 0.5) * env(int(SR * n), 0.003, 1, 30)
body = sine_sweep(n, 300, 90, 0.8) * env(int(SR * n), 0.004, 1, 18) * 0.7
save("hit_high.wav", snap * 0.8 + body)

print("done")
