"""Makes the sounds of Blood Night that are ours, and puts them where the jar takes them from.

    python make_sounds.py                 all of them
    python make_sounds.py bnheart ...     only some

All of them are worked out here from numbers: nothing is recorded or taken from anywhere else. Staff can put a file with
the same name into plugins/ChaosCraft/sounds to hear that instead. Needs numpy and soundfile.
"""
import struct
import sys
from pathlib import Path

import numpy as np
import soundfile

RATE = 44100
OUT = Path(__file__).resolve().parents[2] / 'src/main/resources/bloodnight/sounds'


# ---- What they are made of ----

def seconds(long):
    return np.arange(int(long * RATE)) / RATE


def line(t, *points):
    """Straight from one point to the next, each a time and a value."""
    times, values = zip(*points)
    return np.interp(t, times, values)


def drift(t, often, seed):
    """Wanders between -1 and 1, and turns so many times a second."""
    many = int(t[-1] * often) + 3
    return np.interp(t * often, np.arange(many), np.random.default_rng(seed).uniform(-1, 1, many))


def turns(pitch):
    """How far a tone is by now that has this pitch all the time."""
    return 2 * np.pi * np.cumsum(pitch) / RATE


def hiss(t, seed):
    return np.random.default_rng(seed).standard_normal(len(t))


def filtered(sound, gain):
    """Each pitch in it as strong as gain says."""
    size = 2 * len(sound)
    pitches = np.fft.rfftfreq(size, 1 / RATE)
    return np.fft.irfft(np.fft.rfft(sound, size) * gain(pitches), size)[:len(sound)]


def between(low, high, steep=3):
    return lambda f: 1 / np.sqrt((1 + (low / np.maximum(f, 1)) ** (2 * steep)) * (1 + (f / high) ** (2 * steep)))


def throat(*bumps):
    """Lets some pitches through better than others, each a pitch, how wide that is and how strong."""
    return lambda f: sum(loud / (1 + ((f - at) / wide) ** 2) for at, wide, loud in bumps)


def morph(t, sound, *shapes):
    """Filtered in one way first and then more and more in the next one, each a time and what lets how much through."""
    times = [at for at, _ in shapes]
    result = np.zeros(len(t))
    for i, (_, gain) in enumerate(shapes):
        result += np.interp(t, times, np.eye(len(shapes))[i]) * filtered(sound, gain)
    return result


def voice(pitch, gain, most=70, dull=1.0):
    """All the tones a throat makes at this pitch, as strong as it lets them through."""
    turned = turns(pitch)
    result = np.zeros(len(pitch))
    for k in range(1, most + 1):
        high = k * pitch
        result += np.where(high < 15000, gain(high) / k ** dull, 0) * np.sin(k * turned + k * k)
    return result


def warm(sound, much):
    """Pushed until it distorts, which can also be heard on small speakers."""
    return np.tanh(much * sound / np.abs(sound).max()) / np.tanh(much)


def room(sound, long, seed, low=80, high=4000, much=0.3):
    """The same with the walls of a room around it."""
    t = seconds(long)
    walls = filtered(hiss(t, seed) * np.exp(-t * 6.9 / long), between(low, high))
    size = len(sound) + len(walls)
    echo = np.fft.irfft(np.fft.rfft(sound, size) * np.fft.rfft(walls, size), size)
    echo *= np.abs(sound).max() / np.abs(echo).max()
    echo[:len(sound)] = echo[:len(sound)] * much + sound
    echo[len(sound):] *= much
    return echo


def put(into, at, sound):
    """Adds something to a longer sound."""
    start = int(at * RATE)
    many = min(len(sound), len(into) - start)
    into[start:start + many] += sound[:many]


# ---- The sounds ----

def thump(low, fast, long, seed):
    """One beat of something big and wet."""
    t = seconds(0.45)
    swell = np.minimum(t / 0.004, 1)
    deep = np.sin(turns(low + 1.4 * low * np.exp(-t / fast))) * np.exp(-t / long)
    # What small speakers can play of it
    chest = np.sin(turns(3.1 * low + 2 * low * np.exp(-t / fast))) * np.exp(-t / (long * 0.7))
    flesh = filtered(hiss(t, seed), between(130, 620)) * np.exp(-t / 0.034)
    wet = morph(t, hiss(t, seed + 1), (0, throat((1150, 160, 1))), (0.03, throat((760, 110, 1))), (0.09, throat((380, 70, 1)))) * np.exp(-t / 0.045)
    return swell * (warm(deep, 3.2) * np.exp(-t / (long * 3)) + 0.42 * chest + 0.5 * flesh / np.abs(flesh).max() + 0.42 * wet / np.abs(wet).max())


def bnheart():
    """Both beats, the second one 0.3 seconds after the first."""
    all_ = np.zeros(int(0.9 * RATE))
    put(all_, 0, thump(52, 0.018, 0.075, 1))
    put(all_, 0.3, 0.74 * thump(65, 0.014, 0.055, 3))
    return room(all_, 0.3, 5, 60, 700, 0.35), 0.92


def bnheartstops():
    """It loses its beat, gives up and goes limp."""
    t = seconds(2.9)
    all_ = np.zeros(len(t))
    for at, loud, low in ((0, 1, 50), (0.24, 0.6, 58), (0.72, 0.8, 45), (1.06, 0.4, 50), (1.62, 0.45, 38), (1.76, 0.25, 40), (2.2, 0.16, 34)):
        put(all_, at, loud * thump(low, 0.018, 0.08, int(at * 100) + 7))
    flutter = 1 + 0.55 * np.sin(turns(line(t, (0, 13), (2.6, 4))))
    air = morph(t, hiss(t, 21), (0, throat((900, 200, 1), (2100, 400, 0.3))), (0.9, throat((560, 150, 1), (1500, 300, 0.2))), (2.6, throat((190, 90, 1))))
    air *= line(t, (0, 0), (0.12, 0.05), (0.5, 0.16), (1.5, 0.1), (2.7, 0)) * flutter
    pitch = line(t, (0, 118), (0.5, 104), (2.6, 41)) * (1 + 0.03 * drift(t, 9, 22))
    moan = voice(pitch, throat((130, 90, 1), (480, 160, 0.35)), 24) * line(t, (0, 0), (0.35, 0.2), (1.4, 0.22), (2.7, 0))
    return room(all_ + air + moan, 0.7, 23, 50, 1400, 0.35), 0.9


def bnshriek():
    """Not from any throat there is: three voices that do not fit together, as rough as it gets."""
    t = seconds(1.25)
    pitch = line(t, (0, 560), (0.05, 1120), (0.16, 1560), (0.55, 1690), (0.85, 1480), (1.25, 430))
    pitch *= 1 + 0.045 * np.sin(turns(line(t, (0, 9), (1.2, 17)))) + 0.05 * drift(t, 42, 31)
    mouth = throat((1250, 380, 1), (2900, 520, 0.9), (4300, 700, 0.45))
    three = voice(pitch, mouth, 12, 0.7) + 0.8 * voice(pitch * 1.031, mouth, 12, 0.7) + 0.7 * voice(pitch * 0.497, mouth, 24, 0.7)
    rasp = filtered(hiss(t, 32), throat((2600, 900, 1), (5200, 1400, 0.6))) * 0.9
    rough = 0.55 + 0.45 * np.sin(turns(78 + 22 * drift(t, 11, 33))) * (0.7 + 0.3 * drift(t, 60, 34))
    loud = line(t, (0, 0), (0.02, 0.8), (0.16, 1), (0.8, 0.9), (1.05, 0.45), (1.25, 0))
    return room(warm((three / np.abs(three).max() + 0.35 * rasp / np.abs(rasp).max()) * rough * loud, 2.6), 0.55, 35, 300, 5000, 0.28), 0.86


def bnthread():
    """A string as tight as it gets gives way, and something far below takes notice."""
    t = seconds(1.5)
    snap = filtered(hiss(t, 41), between(1800, 9000)) * np.exp(-t / 0.007) * 0.5
    string = np.zeros(len(t))
    for start, share in ((166, 1), (177.5, 0.6)):
        pitch = start * (0.9 + 0.1 * np.exp(-t / 0.16))
        for k in range(1, 18):
            string += share / k ** 0.9 * np.sin(turns(k * np.sqrt(1 + 0.0011 * k * k) * pitch) + 1.7 * k) * np.exp(-t * (2.6 + 0.8 * k))
    string *= np.minimum(t / 0.0015, 1)
    deep = np.sin(turns(line(t, (0, 58), (0.5, 41), (1.5, 33)))) * line(t, (0, 0), (0.12, 0.15), (0.34, 1), (0.6, 0.7), (1.45, 0))
    return room(snap + 0.8 * string / np.abs(string).max() + 0.4 * warm(deep, 3), 0.6, 42, 90, 3500, 0.35), 0.9


def bnstatic():
    """A screen that tears, all at once: it has seen somebody."""
    t = seconds(0.95)
    rng = np.random.default_rng(51)
    # Held for a few samples each time, longer or shorter, so that it is not just noise
    held = np.repeat(rng.standard_normal(len(t)), rng.integers(1, 9, len(t)))[:len(t)]
    gates = np.repeat(rng.choice([0.12, 0.5, 1, 1], len(t) // 700 + 1), 700)[:len(t)]
    gates[:int(0.09 * RATE)] = 1
    snow = filtered(held, between(350, 8500, 2)) * gates
    hum = np.sign(np.sin(turns(113 + 9 * drift(t, 25, 52)))) * (0.6 + 0.4 * np.sin(turns(np.full(len(t), 37.0))))
    fall = np.sin(turns(44 + 130 * np.exp(-t / 0.07))) * np.exp(-t / 0.16)
    loud = line(t, (0, 0), (0.002, 1), (0.42, 0.8), (0.6, 0.42), (0.95, 0))
    mixed = snow / np.abs(snow).max() + 0.25 * filtered(hum * gates, between(150, 3500))
    return warm(1.5 * warm(mixed, 2) * loud + 0.6 * fall, 1.6), 0.9


# The noise of a screen without a picture is played again after so long. By then the last one fades out as fast as the next one fades in
AGAIN, FADE = 1.0, 0.25


def untuned(seed):
    """Every pitch as loud as all the others, the whole time, with a little crackle in it. It fades out in the end."""
    t = seconds(AGAIN + FADE)
    snow = filtered(hiss(t, seed), between(120, 15000, 2))
    rng = np.random.default_rng(seed + 1)
    crackle = np.zeros(len(t))
    for at, loud in zip(rng.uniform(0, t[-1] - 0.01, 34), rng.uniform(0.4, 1, 34)):
        c = seconds(0.006)
        put(crackle, at, loud * hiss(c, int(at * 1e6)) * np.exp(-c / 0.0011))
    return t, warm(snow / snow.std() + 1.6 * crackle, 2.4) * np.cos(np.pi / 2 * np.clip((t - AGAIN) / FADE, 0, 1))


def bnnoise():
    """It fades in as well, so that one after the other is one even noise."""
    t, noise = untuned(101)
    return noise * np.sin(np.pi / 2 * np.clip(t / FADE, 0, 1)), 0.42


def bnnoiseflash():
    """The same, but there all at once."""
    return untuned(103)[1], 0.42


def bnbreath():
    """In through a wet throat, a moment of nothing, and slowly out again. No room around it: it is right there."""
    t = seconds(3.3)
    ragged = 1 + 0.22 * drift(t, 17, 61) + 0.12 * drift(t, 55, 62)
    into = morph(t, hiss(t, 63), (0, throat((520, 130, 0.7), (1500, 260, 1), (2700, 420, 0.7))), (1.1, throat((680, 150, 0.8), (1850, 300, 1), (3100, 480, 0.6))))
    into *= line(t, (0, 0), (0.35, 0.35), (0.85, 1), (1.05, 0.7), (1.16, 0)) ** 1.4
    out = morph(t, hiss(t, 64), (1.4, throat((760, 170, 1), (1180, 220, 0.8), (2450, 420, 0.4))), (2.2, throat((600, 140, 1), (1020, 200, 0.7), (2300, 400, 0.25))),
                (3.2, throat((430, 120, 1), (900, 180, 0.4))))
    out *= line(t, (0, 0), (1.38, 0), (1.52, 1), (1.8, 0.95), (2.6, 0.5), (3.25, 0)) ** 1.2
    # Whatever is stuck in there rattles, the more the less air is left
    rattles = np.maximum(0, np.sin(turns(27 + 7 * drift(t, 6, 65)))) ** 12
    rattle = filtered(rattles * (1 + 0.8 * drift(t, 200, 66)), throat((140, 50, 1), (560, 110, 0.9), (1150, 180, 0.5)))
    rattle *= line(t, (0, 0), (1.45, 0), (1.9, 0.5), (2.5, 1), (3.0, 0.6), (3.2, 0))
    clicks = np.zeros(len(t))
    for at, loud, pitch in ((1.2, 1, 1700), (1.255, 0.6, 2300), (1.33, 0.8, 1400)):
        c = seconds(0.04)
        click = filtered(hiss(c, int(pitch)), throat((pitch, 260, 1), (pitch * 0.42, 120, 0.7))) * np.exp(-c / 0.006)
        put(clicks, at, loud * click / np.abs(click).max())
    parts = 0.8 * into / np.abs(into).max() + out / np.abs(out).max() + 0.55 * rattle / np.abs(rattle).max()
    body = filtered(parts * ragged, lambda f: between(70, 7000, 2)(f) * (1 + 1.2 * np.exp(-((f - 170) / 90) ** 2)))
    return warm(body / np.abs(body).max() + 0.2 * clicks, 1.8), 0.88


def bnlaughbackwards():
    """Something deep laughs in a big empty place, and all of it is played backwards."""
    t = seconds(2.0)
    laugh = np.zeros(len(t))
    mouth = throat((560, 130, 1), (930, 150, 0.8), (2250, 300, 0.35), (3100, 400, 0.2))
    at = 0.03
    for i, loud in enumerate((0.75, 1, 0.95, 0.85, 0.7, 0.52, 0.36, 0.2)):
        long = 0.2 + 0.012 * i
        h = seconds(long)
        pitch = (104 - 3.6 * i) * (1.1 - 0.22 * h / long) * (1 + 0.035 * drift(h, 45, 70 + i))
        # The lower one of the two is only there every second time around
        sung = voice(pitch, mouth, 60, 0.8) + 0.7 * voice(pitch / 2, mouth, 90, 0.8)
        sung *= line(h, (0, 0), (0.035, 0.1), (0.07, 1), (0.13, 0.7), (long, 0))
        breath = filtered(hiss(h, 90 + i), mouth) * line(h, (0, 0), (0.015, 1), (0.06, 0.4), (long, 0))
        put(laugh, at, loud * (sung / np.abs(sung).max() + 0.4 * breath / np.abs(breath).max()))
        at += long + 0.012
    big = room(warm(laugh, 1.9), 1.5, 99, 90, 2600, 0.6)
    # Most of what is left of its echo is too quiet to wait for
    backwards = big[::-1][int(0.95 * RATE):]
    long = len(backwards) / RATE
    return backwards * line(seconds(long + 1)[:len(backwards)], (0, 0), (0.5, 1), (long - 0.05, 1), (long, 0)), 0.88


SOUNDS = {make.__name__: make for make in (bnheart, bnheartstops, bnshriek, bnthread, bnstatic, bnnoise, bnnoiseflash, bnbreath, bnlaughbackwards)}


# ---- The files ----

def checksums():
    table = []
    for i in range(256):
        check = i << 24
        for _ in range(8):
            check = (check << 1 ^ (0x04C11DB7 if check & 0x80000000 else 0)) & 0xFFFFFFFF
        table.append(check)
    return table


def steady(file):
    """Every new .ogg file gets a random number of its own. With always the same one it only changes when the sound does."""
    data, table, at = bytearray(file.read_bytes()), checksums(), 0
    while at < len(data):
        pieces = data[at + 26]
        end = at + 27 + pieces + sum(data[at + 27:at + 27 + pieces])
        data[at + 14:at + 18] = struct.pack('<I', 1)
        data[at + 22:at + 26] = bytes(4)
        check = 0
        for part in data[at:end]:
            check = (check << 8 & 0xFFFFFFFF) ^ table[check >> 24 ^ part]
        data[at + 22:at + 26] = struct.pack('<I', check)
        at = end
    file.write_bytes(data)


def save(name):
    sound, loudest = SOUNDS[name]()
    sound = filtered(sound, between(24, 20000, 2))
    ends = np.minimum(np.minimum(np.arange(len(sound)) / 40, 1), np.arange(len(sound))[::-1] / 900)
    sound = sound * np.minimum(ends, 1)
    sound *= loudest / np.abs(sound).max()
    OUT.mkdir(parents=True, exist_ok=True)
    file = OUT / (name + '.ogg')
    # In small pieces, as the encoder cannot take a lot at once
    with soundfile.SoundFile(str(file), 'w', RATE, 1, format='OGG', subtype='VORBIS', compression_level=0.4) as to:
        for start in range(0, len(sound), 4096):
            to.write(sound[start:start + 4096].astype(np.float32))
    steady(file)
    print(f'{file.name}: {len(sound) / RATE:.2f} s, {file.stat().st_size / 1024:.1f} KB')


if __name__ == '__main__':
    for wanted in sys.argv[1:] or SOUNDS:
        save(wanted)
