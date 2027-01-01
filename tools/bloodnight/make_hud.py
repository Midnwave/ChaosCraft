"""Draws Blood Night's screen for BetterHud: red static, flashing words, boss bar, timer and the teleport screen.

    python tools/bloodnight/make_hud.py --bars <folder> --betterhud <folder> --out <folder> [--giant <picture>] [--look <folder>]

    --bars       has bloodnighthealthbar.png and bnhealth.png
    --giant      the giant from the front, without a background. Without it the pictures of it that are in --out stay
    --betterhud  a copy of the server's BetterHud folder: Armageddon's static and the fonts come from there
    --out        gets every picture that is made from somebody's own files. It does not belong in the repository
    --look       gets the whole screen as pictures, in the sizes players have

The rest, the settings files and what is drawn here from nothing, goes to betterhud/bloodnight. Both folders are laid out
like the server's BetterHud folder and go on top of it.

Every number about places and sizes is in the lists under "What is on the screen": the settings files and the pictures to
look at are both made from them. tools/oblivion/make_hud.py makes another screen with what is in here.
"""
import argparse
import io
import json
import math
import random
import zipfile
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parents[2]
HUD = ROOT / 'betterhud' / 'bloodnight'
NUMBERS = ('one', 'two', 'three', 'four', 'five', 'six', 'seven', 'eight', 'nine', 'ten')
NEAREST = Image.Resampling.NEAREST
# BetterHud can not show anything bigger
MOST = 256


def rgb(value, alpha=255):
    return value >> 16 & 255, value >> 8 & 255, value & 255, alpha


def mix(a, b, share):
    share = max(0, min(1, share))
    return tuple(round(x + (y - x) * share) for x, y in zip(a, b))


# ---- Static and noise: Armageddon's frames in blood ----

STATIC = (26, 2, 4)
# From nearly black to blood
NOISE = [rgb(c)[:3] for c in (0x120103, 0x260206, 0x430408, 0x5F050A, 0x7C060B, 0x99080D, 0xB20B10)]


def tinted_static(frame, colour=STATIC):
    """The dark dashes. They have one colour, and are only see-through or not."""
    alpha = frame.convert('RGBA').getchannel('A')
    return Image.merge('RGBA', [Image.new('L', frame.size, c) for c in colour] + [alpha])


def tinted_noise(frame, shades=NOISE):
    """The grain. Darker green becomes the first of the shades, lighter green the last one."""
    frame = frame.convert('RGBA')
    green = frame.getchannel('G')
    low, high = green.getextrema()
    pick = [min(len(shades) - 1, max(0, (g - low) * len(shades) // max(1, high - low + 1))) for g in range(256)]
    parts = [green.point([shades[at][part] for at in pick]) for part in range(3)]
    return Image.merge('RGBA', parts + [frame.getchannel('A')])


def second_half(tile):
    """The same picture again, one picture further to the right. BetterHud keeps the empty columns as distance."""
    wide = Image.new('RGBA', (tile.width * 2, tile.height))
    wide.paste(tile, (tile.width, 0))
    return wide


# ---- The teleport screen ----

SCREENS = 6
# Dark and broken: from black over dried blood to a little light
GRAIN = [rgb(c)[:3] for c in (0x070102, 0x0E0204, 0x160306, 0x1F0408, 0x2A0609, 0x380809, 0x4A0A0B, 0x600D0D)]
EDGE = ((62, 2, 6), (132, 2, 6))


def broken_picture(seed):
    """What is left of a picture when its data breaks: little blocks full of stripes."""
    rng = random.Random(seed)
    picture = Image.new('RGB', (MOST, MOST))
    pixels = picture.load()
    block = 16
    # Bigger patches that are lighter or darker, the same on both ends so that pictures can stand next to each other
    count = MOST // block
    waves = [(rng.choice((1, 1, 2, 3)), rng.choice((1, 1, 2, 3)), rng.random() * math.tau) for _ in range(4)]
    for row in range(count):
        for column in range(count):
            patch = sum(math.sin(math.tau * (column * a + row * b) / count + turn) for a, b, turn in waves) / 4
            flat = rng.random() < 0.18
            across, down = rng.choice((0, 0, 1, 2, 3, 5, 7)), rng.choice((0, 1, 2, 3, 5, 6, 7))
            strength = 0 if flat else rng.uniform(0.7, 2.4)
            base = 2.4 + patch * 1.5
            for y in range(block):
                for x in range(block):
                    wave = (math.cos((2 * x + 1) * across * math.pi / (2 * block) * 2)
                            * math.cos((2 * y + 1) * down * math.pi / (2 * block) * 2))
                    level = base + wave * strength + rng.uniform(-0.45, 0.45)
                    pixels[column * block + x, row * block + y] = GRAIN[max(0, min(len(GRAIN) - 1, round(level)))]
    return picture


def clouds(width, height, cell, rng):
    """Soft blotches between 0 and 1."""
    small = Image.new('L', (width // cell + 2, height // cell + 2))
    small.putdata([rng.randrange(256) for _ in range(small.width * small.height)])
    return small.resize((width, height), Image.Resampling.BICUBIC, (0.5, 0.5, small.width - 0.5, small.height - 0.5))


def bloody_edge(length, depth, seed, colours=EDGE):
    """Red, or whatever else is between those two colours, that comes in from the top side of the picture and falls apart further in."""
    rng = random.Random(seed)
    big, small = clouds(length, depth, 40, rng), clouds(length, depth, 9, rng)
    picture = Image.new('RGBA', (length, depth))
    out, a, b = picture.load(), big.load(), small.load()
    for y in range(depth):
        for x in range(length):
            # Blocks of four pixels, like the rest of the broken picture
            bx, by = x // 4 * 4, y // 4 * 4
            blotch = (a[bx, by] - 128) / 128 * 0.62 + (b[bx, by] - 128) / 128 * 0.2
            into = 1 - y / (depth - 1)
            thick = into * 1.5 + blotch * min(1, into * 3) - 0.1
            thick = max(0, min(1, thick)) * min(1, into * 4)
            level = math.floor(thick * 8 + rng.random() * 0.6) / 8
            if level > 0:
                shade = mix(*colours, level * 0.8 + (b[bx, by] - 128) / 500)
                out[x, y] = (*shade, min(255, round(level * 255)))
    return picture


GIANTS = 6


def giants(picture):
    """The giant as it flickers: whole, torn, only a shadow with eyes, doubled, jumping and in two colours."""
    picture = picture.convert('RGBA')
    picture = picture.crop(picture.getchannel('A').getbbox())
    wide = 232
    high = round(picture.height * wide / picture.width)
    small = picture.resize((wide, high), Image.Resampling.LANCZOS)
    alpha = small.getchannel('A').point(lambda a: 255 if a > 110 else 0)
    small.putalpha(alpha)
    canvas = Image.new('RGBA', (MOST, high))
    canvas.paste(small, ((MOST - wide) // 2, 0))
    shape = canvas.getchannel('A')

    # A thin red line and a dark shine around it, so that its dark body does not get lost in the dark picture behind
    line = ImageChops.subtract(shape.filter(ImageFilter.MaxFilter(3)), shape)
    shine = shape.filter(ImageFilter.MaxFilter(9)).filter(ImageFilter.GaussianBlur(5)).point(lambda a: a * 200 // 255 // 25 * 25)

    def finish(body, colour=(150, 4, 8)):
        out = Image.new('RGBA', canvas.size)
        out.paste((8, 0, 2, 255), (0, 0), shine)
        out.paste((*colour, 255), (0, 0), line)
        out.alpha_composite(body)
        return out

    light = canvas.convert('RGB').point(lambda c: min(255, round(c * 1.15 + 6)))
    normal = Image.merge('RGBA', (*light.split(), shape))

    # What burns or shines: the eyes and the teeth
    pixels = canvas.load()
    lit = Image.new('L', canvas.size)
    marks = lit.load()
    for y in range(high):
        for x in range(MOST):
            r, g, b, a = pixels[x, y]
            eye = 0.27 * high < y < 0.42 * high and r > 120 and r > 2 * g
            tooth = 0.42 * high < y < 0.6 * high and 0.38 * MOST < x < 0.62 * MOST and r > 120 and g > 100
            if a and (eye or tooth):
                marks[x, y] = 255
    shadow = Image.new('RGBA', canvas.size, (6, 0, 1, 255))
    shadow.putalpha(shape)
    glow = lit.filter(ImageFilter.MaxFilter(5)).filter(ImageFilter.GaussianBlur(2))
    shadow.paste((150, 0, 4, 255), (0, 0), ImageChops.multiply(glow, shape))
    shadow.paste(normal, (0, 0), lit)

    # Two colours, like a bad copy
    grey = canvas.convert('L')
    copy = Image.new('RGBA', canvas.size, (10, 0, 2, 255))
    copy.paste((190, 6, 10, 255), (0, 0), grey.point(lambda g: 255 if g > 44 else 0))
    copy.paste((255, 214, 190, 255), (0, 0), grey.point(lambda g: 255 if g > 150 else 0))
    copy.putalpha(shape)

    def torn(source, seed, reach):
        rng = random.Random(seed)
        out = Image.new('RGBA', source.size)
        y = 0
        while y < source.height:
            band = rng.choice((3, 5, 8, 13, 21))
            shift = rng.randint(-reach, reach) if rng.random() < 0.6 else 0
            out.paste(source.crop((0, y, source.width, y + band)), (shift, y))
            y += band
        return out

    whole = finish(normal)
    ghost = Image.new('RGBA', canvas.size)
    red = Image.new('RGBA', canvas.size, (170, 0, 6, 255))
    red.putalpha(shape.point(lambda a: a * 150 // 255))
    ghost.alpha_composite(red.crop((9, 0, MOST, high)), (0, 0))
    ghost.alpha_composite(red.crop((0, 0, MOST - 9, high)), (9, 0))
    ghost.alpha_composite(whole)
    looks = [whole, torn(whole, 4, 16), finish(shadow, (110, 0, 4)), ghost, torn(finish(copy), 11, 7), finish(copy)]
    for look in looks:
        # Hardly there, so nobody sees them. They keep BetterHud from cutting the sides off, which would move the picture
        look.putpixel((0, high - 1), (0, 0, 0, 1))
        look.putpixel((MOST - 1, high - 1), (0, 0, 0, 1))
    return looks


# ---- The timer, in the style of the other modes ----

BAR = (256, 28)
DIVIDER = 64
# The grey of each row of the other bars, top to bottom
ROWS = [0x74, 0x2D, 0x26, 0x20, 0x1A, 0x16, 0x14, 0x13, 0x14, 0x16, 0x17, 0x18, 0x1A, 0x1B, 0x1B, 0x19, 0x18, 0x16,
        0x15, 0x13, 0x12, 0x10, 0x0F, 0x0D, 0x0C, 0x0A, 0x09, 0x20]
# How many pixels are cut off the corner of each row
CORNERS = {0: 3, 1: 2, 2: 1, 25: 1, 26: 2, 27: 3}
LETTERS = {
    'B': ('####.', '##.##', '####.', '##.##', '##.##', '####.'),
    'L': ('##...', '##...', '##...', '##...', '##...', '#####'),
    'O': ('.###.', '##.##', '##.##', '##.##', '##.##', '.###.'),
    'D': ('####.', '##.##', '##.##', '##.##', '##.##', '####.'),
    'N': ('##..#', '###.#', '#####', '##.##', '##..#', '##..#'),
    'I': ('##', '##', '##', '##', '##', '##'),
    'G': ('.####', '##...', '##...', '##.##', '##.##', '.####'),
    'H': ('##.##', '##.##', '#####', '##.##', '##.##', '##.##'),
    'T': ('#####', '..##.', '..##.', '..##.', '..##.', '..##.'),
}
BLOOD = [(0.0, rgb(0xFF4A3C)), (0.17, rgb(0xF01E1A)), (0.42, rgb(0xCC0C10)), (0.68, rgb(0x9C060B)), (0.86, rgb(0x6E0408))]


def steps(value, stops):
    """The colour of the last stop at or under the value: flat bands, like pixel art."""
    colour = stops[0][1]
    for at, next_colour in stops:
        if value >= at:
            colour = next_colour
    return colour


def title(broken):
    """The bar with the name on it. Whole: blood that runs down. Broken: black letters that burn at the edges, torn apart."""
    width, height = BAR
    picture = Image.new('RGBA', BAR)
    pixels = picture.load()
    rng = random.Random(9 if broken else 3)
    for y in range(height):
        cut = CORNERS.get(y, 0)
        for x in range(cut, width - cut):
            edge = x == cut or x == width - 1 - cut
            grey = min(255, ROWS[y] + (0x18 if edge and 0 < y < 27 else 0))
            colour = (grey, grey, grey, 255)
            if x > DIVIDER and not edge and 0 < y < 27:
                # The right side is soaked in red, more so when it is broken
                deep = 1 - abs(x - (DIVIDER + width) / 2) / 110
                soak = (0.62 if broken else 0.2) * max(0.0, deep) + (rng.random() * 0.14 if broken else 0)
                colour = mix(colour, rgb(0x9A060A if broken else 0x5C0206), soak)
            pixels[x, y] = colour
    for y in range(3, 25):
        pixels[DIVIDER, y] = rgb(0x8A1014 if broken else 0x747474)

    scale, gap, top = 3, 3, 5
    words = 'BLOOD NIGHT'
    wide = sum(8 if c == ' ' else len(LETTERS[c][0]) * scale + gap for c in words) - gap
    left = round((DIVIDER + width) / 2 - wide / 2)
    shape = set()
    for char in words:
        if char == ' ':
            left += 8
            continue
        for row, line in enumerate(LETTERS[char]):
            for column, dot in enumerate(line):
                if dot == '#':
                    shape |= {(left + column * scale + sx, top + row * scale + sy) for sx in range(scale) for sy in range(scale)}
        left += len(LETTERS[char][0]) * scale + gap
    tall = 6 * scale
    if broken:
        # Rows that slipped to the side
        slip = {}
        for y in range(top, top + tall):
            slip[y] = slip[y - 1] if y - 1 in slip and rng.random() < 0.7 else rng.choice((0, 0, 0, -2, 2, 3))
        shape = {(x + slip[y], y) for x, y in shape}
    drops = {}
    if not broken:
        # Blood that runs out of the letters
        for x in sorted({x for x, y in shape}):
            lowest = max(y for px, y in shape if px == x)
            if lowest >= top + tall - 2 and rng.random() < 0.3 and (x - 1, lowest + 1) not in drops:
                for down in range(1, rng.choice((1, 2, 2, 3)) + 1):
                    drops[x, lowest + down] = down
    for x, y in shape | set(drops):
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1)):
            at = (x + dx, y + dy)
            if at not in shape and at not in drops and 0 < at[1] < height - 1:
                pixels[at] = rgb(0xFF2A1E if broken else 0x1E0002)
    for (x, y), down in drops.items():
        if y < height - 1:
            pixels[x, y] = rgb(0x8E060A if down < 3 else 0x640307)
    for x, y in shape:
        pixels[x, y] = rgb(0x100002) if broken else steps((y - top) / tall, BLOOD)
    return picture


# ---- What is on the screen ----

FILE = 'bloodnight'


def picture(name, x=0, y=0, layer=1, scale=1.0, grow=None, still=False, opacity=1.0, when=None):
    """One picture. grow makes it bigger from its top corner on; still keeps its size whatever the player's GUI scale is."""
    return {'name': name, 'x': x, 'y': y, 'layer': layer, 'scale': scale, 'grow': grow, 'still': still, 'opacity': opacity,
            'when': when}


def words(font, value, colour, x=0, y=0, layer=1, scale=1.0, grow=None, still=False):
    return {'font': font, 'value': value, 'colour': colour, 'x': x, 'y': y, 'layer': layer, 'scale': scale, 'grow': grow,
            'still': still, 'when': None, 'opacity': 1.0}


# Pictures with frames: which files, and the placeholder that says which one shows (0 = none)
FRAMES = {
    **{f'{kind}{side}_{level}': ([f'{kind}{side}_{frame}' for frame in range(1, 11)], f'{kind}_{level}')
       for kind in ('static', 'noise') for side in ('', '_right') for level in (1, 2, 3)},
    'title': (['title_1', 'title_2'], 'title'),
    'screen': ([f'screen_{frame}' for frame in range(1, SCREENS + 1)], 'screen'),
    'veil': ([f'screen_{frame}' for frame in range(1, SCREENS + 1)], 'veil'),
    # The edges move only half as fast as the grain
    **{f'edge_{side}': ([f'edge_{side}_{frame // 2 + 1}' for frame in range(SCREENS)], 'edges')
       for side in ('left', 'right', 'top_left', 'top_right', 'bottom_left', 'bottom_right')},
    'giant': ([f'giant_{frame}' for frame in range(1, GIANTS + 1)], 'giant'),
    'black': (['black'], 'black'),
}
SINGLES = ('bar', 'bar_empty')
FILL = 'bar_fill'

# How much of the static and the noise shows at each strength, where 1 is as much as Armageddon has. Everybody still has to see where they run
STATIC_SHOWS = (0.36, 0.52, 0.74)
NOISE_SHOWS = (0.23, 0.37, 0.56)

# Armageddon's seven places for words, but two: one was behind the timer, one so low that big words were cut off
PLACES = ((30, 30), (35, 70), (75, 30), (75, 70), (50, 50), (20, 50), (50, 80))
# On a screen of the usual size with the usual GUI scale they are a third bigger than Armageddon's
WORD_SIZE = (0.66, 0.66)
PLAIN, SCARY = '#FF2A2A', '#E80C10'

# The boss bar has the size and the place of the other modes' bars. Those keep their size whatever the GUI scale is
BAR_SIZE = (3.2, 2.5)
BAR_TOP, BAR_WORDS = 12, 22
# Where the top left corner of what is in its frame is
IN_FRAME = {'bar_empty': (0, 33), 'bar_fill': (1, 33)}
EDGE_SIZE = 2.2
SIDE, LID = 96, 48


def bar_part(name, layer):
    return picture(name, layer=layer, grow=BAR_SIZE, still=True, when=('bar', 'true'))


def on_bar(image, name, size):
    """A part of the boss bar at its place in a picture as big as all of it, so that they stay together on every screen.
    The pixel in the corner is hardly there, so nobody sees it. It keeps BetterHud from cutting off what is empty."""
    whole = Image.new('RGBA', size)
    whole.paste(image, IN_FRAME.get(name, (0, 0)))
    if not whole.getpixel((0, 0))[3]:
        whole.putpixel((0, 0), (0, 0, 0, 1))
    return whole


# Each: name, where from (left, center or right), pictures, words, and its places in percent of the screen
LAYOUTS = [
    ('static', 'left',
     [picture(f'{kind}{side}_{level}', layer=layer, scale=2, grow=(4, 5), still=True, opacity=shows[level - 1])
      for kind, layer, shows in (('noise', 1, NOISE_SHOWS), ('static', 4, STATIC_SHOWS))
      for level in (1, 2, 3) for side in ('', '_right')], [], [(0, 0)]),
    ('timer', 'center', [picture('title', layer=5)],
     [words('cc_timer_font', value, colour, 32, -3, 8, 2.5)
      for value, colour in (('clock', '#A80C10'), ('time', 'white'), ('time_red', '#FF2020'))],
     [(50, 3)]),
    ('bar', 'center', [bar_part('bar_empty', 5), bar_part(FILL, 6), bar_part('bar', 7)], [], [(50, BAR_TOP)]),
    ('bar_words', 'center', [], [words('default_font', 'bar_word', '#FF3A3A', layer=8, grow=BAR_SIZE, still=True)], [(50, BAR_WORDS)]),
    *[(f'word_{at}', 'center', [],
       [words('REGULAR-20', f'word_{at}', PLAIN, layer=23, scale=2, grow=WORD_SIZE),
        words('blood_scary', f'scary_{at}', SCARY, layer=23, scale=2, grow=WORD_SIZE)], [place])
      for at, place in enumerate(PLACES, 1)],
    ('screen', 'left', [picture('screen', layer=30, grow=(5, 5), still=True),
                        picture('veil', layer=30, grow=(5, 5), still=True, opacity=0.62)],
     [], [(x, y) for y in (0, 50) for x in (0, 33.3333, 66.6666)]),
    ('edge_left', 'left', [picture('edge_left', y=-128 * EDGE_SIZE, layer=31, grow=(EDGE_SIZE, EDGE_SIZE))], [], [(0, 50)]),
    ('edge_right', 'right', [picture('edge_right', y=-128 * EDGE_SIZE, layer=31, grow=(EDGE_SIZE, EDGE_SIZE))], [], [(100, 50)]),
    ('edge_top_left', 'right', [picture('edge_top_left', layer=31, grow=(EDGE_SIZE, EDGE_SIZE))], [], [(50, 0)]),
    ('edge_top_right', 'left', [picture('edge_top_right', layer=31, grow=(EDGE_SIZE, EDGE_SIZE))], [], [(50, 0)]),
    ('edge_bottom_left', 'right', [picture('edge_bottom_left', y=-LID * EDGE_SIZE, layer=31, grow=(EDGE_SIZE, EDGE_SIZE))], [],
     [(50, 100)]),
    ('edge_bottom_right', 'left', [picture('edge_bottom_right', y=-LID * EDGE_SIZE, layer=31, grow=(EDGE_SIZE, EDGE_SIZE))], [],
     [(50, 100)]),
    ('giant', 'center', [picture('giant', y=-250, layer=32, grow=(1.05, 1.05))], [], [(50, 100)]),
    ('screen_word', 'center', [], [words('blood_scary', 'screen_word', '#F01014', layer=34, scale=3.6, grow=(0.6, 0.6))], [(50, 70)]),
    ('big', 'center', [], [words('blood_scary', 'big', '#F01014', layer=36, scale=4.4, grow=(0.6, 0.6))], [(50, 38)]),
    ('black', 'left', [picture('black', layer=35, grow=(256, 256), still=True)], [], [(0, 0)]),
]


class Hud:
    """
    A whole screen.

    folder   its settings files and what is drawn from nothing go there
    file     what those files and the folder with its pictures are called
    short    what everything of it begins with, also its placeholders
    name     what the HUD is called
    title    the line at the top of its files
    frames, singles, layouts   like those above
    texts    its own fonts, if it has any
    """

    def __init__(self, folder, file, short, name, title, frames, singles, layouts, texts=''):
        self.folder, self.file, self.short, self.name, self.title = folder, file, short, name, title
        self.frames, self.singles, self.layouts, self.texts = frames, singles, layouts, texts


BLOOD_NIGHT = Hud(HUD, FILE, 'blood', 'blood_night', "Blood Night's screen. Made by tools/bloodnight/make_hud.py.", FRAMES, SINGLES, LAYOUTS,
                  '# The scratchy letters of the tutorial, but finer. This font has no digits and no dots\n'
                  'blood_scary:\n  file: ScaryNotes.otf\n  scale: 30\n')


# ---- The settings files ----

def number(value):
    value = round(value, 4)
    return str(int(value)) if value == int(value) else str(value)


def write_settings(hud):
    short = hud.short

    def write(folder, text):
        (hud.folder / folder).mkdir(parents=True, exist_ok=True)
        (hud.folder / folder / f'{hud.file}.yml').write_text(f'# {hud.title}\n\n' + text.rstrip('\n') + '\n', encoding='utf-8', newline='\n')

    text = ''
    for name, (files, value) in hud.frames.items():
        text += f'{short}_{name}:\n  type: sequence\n  files:\n'
        text += ''.join(f'    - {hud.file}/{file}.png\n' for file in files)
        text += (f'  setting:\n    listener:\n      class: placeholder\n      value: "(number)papi:chaoscraft_{short}_{value}"\n'
                 f'      max: {len(files)}\n\n')
    text += (f'{short}_{FILL}:\n  type: listener\n  file: {hud.file}/{FILL}.png\n  split: 100\n  split-type: left\n'
             f'  setting:\n    listener:\n      class: placeholder\n      value: "(number)papi:chaoscraft_{short}_fill"\n      max: 100\n\n')
    for name in hud.singles:
        text += f'{short}_{name}:\n  type: single\n  file: {hud.file}/{name}.png\n\n'
    write('images', text)

    if hud.texts:
        write('texts', hud.texts)

    def element(at, thing):
        out = f'    {at}:\n      name: {thing["font"] if "font" in thing else short + "_" + thing["name"]}\n'
        if 'font' in thing:
            out += f'      pattern: "<{thing["colour"]}>[papi:chaoscraft_{short}_{thing["value"]}]"\n      align: center\n'
        out += f'      layer: {thing["layer"]}\n      x: {number(round(thing["x"]))}\n      y: {number(round(thing["y"]))}\n'
        if thing['scale'] != 1:
            out += f'      scale: {number(thing["scale"])}\n'
        if thing['opacity'] != 1:
            out += f'      opacity: {number(thing["opacity"])}\n'
        if thing['grow']:
            out += (f'      render-scale:\n        x: {number(thing["grow"][0])}\n        y: {number(thing["grow"][1])}\n'
                    + ('        static-scale: true\n' if thing['still'] else ''))
        if thing['when']:
            out += (f'      conditions:\n        1:\n          first: "papi:chaoscraft_{short}_{thing["when"][0]}"\n'
                    f'          second: "\'{thing["when"][1]}\'"\n          operation: \'==\'\n')
        return out

    text = ''
    for name, side, pictures, texts, _ in hud.layouts:
        text += f'{short}_{name}_layout:\n' + (f'  offset: {side}\n' if side != 'center' else '')
        for kind, things in (('images', pictures), ('texts', texts)):
            if things:
                text += f'  {kind}:\n' + ''.join(element(at, thing) for at, thing in enumerate(things, 1))
        text += '\n'
    write('layouts', text)

    text = ('# Everyone has it, and it only shows while the plugin says so. No command has to switch anything on\n'
            f'{hud.name}:\n  default: true\n  conditions:\n    1:\n      first: "papi:chaoscraft_{short}_hud"\n'
            '      second: "\'true\'"\n      operation: \'==\'\n  layouts:\n')
    at = 0
    for name, _, _, _, places in hud.layouts:
        for x, y in places:
            at += 1
            text += f'    {at}:\n      name: {short}_{name}_layout\n      x: {number(x)}\n      y: {number(y)}\n'
    write('huds', text)


# ---- The whole screen, the way BetterHud and its shader put it together ----

class Letters:
    """A font as BetterHud cuts it into pictures: each letter as high as 1.4 times its size, standing on 1 times its size."""

    def __init__(self, path, size):
        self.size, self.high = size, round(size * 1.4)
        self.font = ImageFont.truetype(str(path), size)

    def cell(self, char):
        cell = Image.new('1', (self.size * 2, self.high))
        draw = ImageDraw.Draw(cell)
        draw.fontmode = '1'
        draw.text((self.size // 2, self.size), char, 1, font=self.font, anchor='ls')
        box = cell.getbbox()
        return cell.convert('L').crop((box[0], 0, min(box[2], box[0] + self.size), self.high)) if box else None


class PackLetters:
    """The letters that BetterHud really made, out of a pack it has built."""

    def __init__(self, pack, user, size):
        self.size, self.cells = size, {}
        with zipfile.ZipFile(pack) as files:
            for part in json.loads(files.read(f'assets/betterhud/font/hud_{user}_text_1_2_1.json'))['providers']:
                wanted = [(row, column, char) for row, line in enumerate(part.get('chars', ())) for column, char in enumerate(line)
                          if ' ' < char < '\x7f' and char not in self.cells]
                if not wanted:
                    continue
                sheet = Image.open(io.BytesIO(files.read('assets/betterhud/textures/' + part['file'].split(':')[1])))
                sheet = sheet.convert('RGBA').getchannel('A')
                wide, self.high = sheet.width // len(part['chars'][0]), sheet.height // len(part['chars'])
                for row, column, char in wanted:
                    cell = sheet.crop((column * wide, row * self.high, (column + 1) * wide, (row + 1) * self.high))
                    self.cells[char] = cell.crop((0, 0, cell.getbbox()[2], self.high)) if cell.getbbox() else None

    def cell(self, char):
        return self.cells.get(char)


class Screen:
    def __init__(self, hud, size, gui, pictures, fonts, behind):
        self.hud, self.size, self.gui, self.pictures, self.fonts = hud, size, gui, pictures, fonts
        self.view = behind.resize(size).convert('RGBA')

    def show(self, values):
        """values: what the placeholders say. Without a value a picture or a word does not show."""
        jobs = []
        for name, side, pictures, texts, places in self.hud.layouts:
            widest = max([self.width(thing) for thing in pictures], default=0)
            for place in places:
                for thing in pictures:
                    jobs.append((thing['layer'], self.draw_picture, thing, side, widest, place))
                for thing in texts:
                    jobs.append((thing['layer'], self.draw_words, thing, side, widest, place))
        for _, draw, thing, side, widest, place in sorted(jobs, key=lambda job: job[0]):
            draw(thing, side, widest, place, values)
        return self.view

    @staticmethod
    def cropped(image, single):
        """What BetterHud leaves of a picture, and how much it cut off its left side."""
        box = image.getchannel('A').getbbox()
        return (image.crop(box), box[0]) if single else (image.crop((box[0], 0, box[2], image.height)), box[0])

    def files(self, thing):
        name = thing['name']
        return self.hud.frames[name][0] if name in self.hud.frames else [name]

    def width(self, thing):
        single = thing['name'] not in self.hud.frames
        return max(round(self.cropped(self.pictures[file], single)[0].width * thing['scale']) for file in self.files(thing))

    def place(self, thing, place, x, y):
        """From BetterHud's own numbers to pixels: it makes things bigger away from the thing's x and y."""
        grow = thing['grow'] or (1, 1)
        unit = 1 if thing['still'] else self.gui
        left = math.ceil(self.size[0] / self.gui) * place[0] / 100 + round(thing['x'])
        top = math.ceil(self.size[1] / self.gui) * place[1] / 100 + round(thing['y'])
        return left * self.gui + x * grow[0] * unit, top * self.gui + y * grow[1] * unit, grow[0] * unit, grow[1] * unit

    def put(self, image, x, y, wide, high, opacity=1.0):
        left, top, right, low = round(x), round(y), round(x + wide), round(y + high)
        if right <= 0 or low <= 0 or left >= self.size[0] or top >= self.size[1] or right <= left or low <= top:
            return
        # Only the part that is on the screen
        cut = (max(0, -left), max(0, -top), min(right, self.size[0]) - left, min(low, self.size[1]) - top)
        box = tuple(value * part / whole for value, part, whole in zip(cut, (image.width, image.height) * 2, (right - left, low - top) * 2))
        part = image.resize((cut[2] - cut[0], cut[3] - cut[1]), NEAREST, box)
        # The shader leaves out what is nearly see-through
        part.putalpha(part.getchannel('A').point(lambda a: 0 if a * opacity < 25.5 else round(a * opacity)))
        self.view.alpha_composite(part, (max(0, left), max(0, top)))

    def draw_picture(self, thing, side, widest, place, values):
        name = thing['name']
        if thing['when'] and values.get(thing['when'][0]) != thing['when'][1]:
            return
        if name in self.hud.frames:
            files, value = self.hud.frames[name]
            at = values.get(value, 0)
            if not at:
                return
            image, cut = self.cropped(self.pictures[files[min(at, len(files)) - 1]], False)
        else:
            image, cut = self.cropped(self.pictures[name], True)
            if name == FILL:
                image = image.crop((0, 0, round(image.width * values.get('fill', 0) / 100), image.height))
                if not image.width:
                    return
        start = {'left': 0, 'center': -widest / 2, 'right': -widest}[side] + cut * thing['scale']
        x, y, across, down = self.place(thing, place, start, 0)
        self.put(image, x, y, round(image.width * thing['scale']) * across, round(image.height * thing['scale']) * down, thing['opacity'])

    def draw_words(self, thing, side, widest, place, values):
        text = values.get(thing['value'])
        if not text:
            return
        font = self.fonts[thing['font']]
        high = round(font.size * thing['scale'])
        by = high / font.high
        parts, wide = [], 0
        for piece in text.replace('<space:', '\0').split('\0'):
            if '>' in piece and piece.split('>')[0].isdigit():
                gap, piece = piece.split('>', 1)
                wide += int(gap)
            for char in piece:
                if char == ' ':
                    wide += 4
                    continue
                cell = font.cell(char)
                if cell:
                    parts.append((wide, cell))
                    wide += int(0.5 + cell.width * by) + 1
        colour = {'white': '#FFFFFF'}.get(thing['colour'], thing['colour'])
        for at, cell in parts:
            x, y, across, down = self.place(thing, place, at - wide // 2 - (widest // 2 if side == 'center' else 0), (high - 8) // 4)
            letter = Image.new('RGBA', cell.size, colour)
            letter.putalpha(cell.point(lambda a: 255 if a else 0))
            self.put(letter, x, y, cell.width * by * across, high * down)


def night():
    """Something to look through: a dark red sky over a dark wood."""
    view = Image.new('RGB', (480, 270))
    pixels = view.load()
    rng = random.Random(2)
    ground = [150 + round(12 * math.sin(x / 47) + 6 * math.sin(x / 13)) for x in range(480)]
    for y in range(270):
        for x in range(480):
            pixels[x, y] = mix((44, 6, 10), (92, 14, 16), y / 160) if y < ground[x] else mix((30, 34, 22), (14, 18, 12), (y - ground[x]) / 110 + rng.random() * 0.2)
    draw = ImageDraw.Draw(view)
    for _ in range(26):
        x, base = rng.randrange(480), rng.randrange(150, 235)
        size = (base - 120) / 22
        draw.rectangle((x - size, base - 26 * size, x + size, base), (34, 24, 16))
        for _ in range(7):
            dx, dy = rng.uniform(-7, 7) * size, rng.uniform(-34, -18) * size
            draw.rectangle((x + dx - 4 * size, base + dy - 3 * size, x + dx + 4 * size, base + dy + 3 * size), (16 + rng.randrange(8), 30 + rng.randrange(10), 14))
    return view


def look(folder, pictures, hud):
    folder.mkdir(parents=True, exist_ok=True)
    pack = hud / 'build.zip'
    fonts = {'blood_scary': Letters(hud / 'fonts' / 'ScaryNotes.otf', 30), 'REGULAR-20': PackLetters(pack, 'armageddontextone', 20),
             'cc_timer_font': PackLetters(pack, 'cc_timer_static', 10), 'default_font': PackLetters(pack, 'armageddonhealthtext', 8)}
    behind = night()
    top = {'title': 1, 'time': '2:31', 'bar': 'true', 'fill': 72, 'bar_word': 'DO NOT FIGHT'}
    scenes = {
        'calm': {**top, 'static_1': 3, 'noise_1': 5, 'scary_3': 'IT<space:16>HEARD<space:16>THAT'},
        'near': {**top, 'title': 2, 'time': '', 'clock': 'K:7$', 'fill': 23, 'bar_word': 'NoMercyException', 'static_2': 6, 'noise_2': 2,
                 'word_5': 'java.net.SocketTimeoutException:<space:10>heart<space:10>did<space:10>not<space:10>answer', 'scary_4': 'COUNT<space:16>AGAIN'},
        'close': {**top, 'fill': 96, 'bar_word': 'YOUR DOOM', 'static_3': 8, 'noise_3': 9, 'scary_1': 'IT<space:16>IS<space:16>UNDER<space:16>YOU',
                  'scary_7': 'IT<space:16>LIKES<space:16>IT<space:16>WHEN<space:16>YOU<space:16>RUN'},
        'teleport_1': {**top, 'screen': 3, 'edges': 3, 'giant': 1, 'screen_word': 'IT<space:26>MISSED<space:26>YOU'},
        'teleport_2': {**top, 'screen': 4, 'edges': 4, 'giant': 2, 'screen_word': 'DO<space:26>NOT<space:26>MOVE'},
        'veil': {**top, 'veil': 2, 'edges': 2, 'giant': 5, 'screen_word': 'NO<space:26>DOORS'},
        'found': {**top, 'static_3': 1, 'noise_3': 4, 'big': 'FOUND<space:30>YOU'},
        'black': {'black': 1},
    }
    for name, values in scenes.items():
        Screen(BLOOD_NIGHT, (1920, 1080), 4, pictures, fonts, behind).show(values).convert('RGB').save(folder / f'{name}.png')
    for size, gui in (((854, 480), 2), ((1920, 1080), 2), ((1920, 1080), 3), ((2560, 1440), 6), ((3840, 2160), 8), ((1280, 720), 3)):
        for name in ('close', 'teleport_1'):
            view = Screen(BLOOD_NIGHT, size, gui, pictures, fonts, behind).show(scenes[name]).convert('RGB')
            view.save(folder / f'{name}_{size[0]}x{size[1]}_gui{gui}.png')


def main():
    options = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    for name in ('bars', 'betterhud', 'out'):
        options.add_argument(f'--{name}', type=Path, required=True)
    for name in ('giant', 'look'):
        options.add_argument(f'--{name}', type=Path)
    options = options.parse_args()

    # Made from somebody's own files
    theirs = {}
    for frame, name in enumerate(NUMBERS, 1):
        static = tinted_static(Image.open(options.betterhud / 'assets' / f'armstatic{name}.png'))
        noise = tinted_noise(Image.open(options.betterhud / 'assets' / f'armframe{name}.png'))
        theirs |= {f'static_{frame}': static, f'static_right_{frame}': second_half(static),
                   f'noise_{frame}': noise, f'noise_right_{frame}': second_half(noise)}
    if options.giant:
        theirs |= {f'giant_{at}': giant for at, giant in enumerate(giants(Image.open(options.giant)), 1)}
    else:
        for at in range(1, GIANTS + 1):
            with Image.open(options.out / 'assets' / FILE / f'giant_{at}.png') as before:
                theirs[f'giant_{at}'] = before.convert('RGBA')
    parts = {'bar': options.bars / 'bloodnighthealthbar.png', FILL: options.bars / 'bnhealth.png',
             'bar_empty': options.betterhud / 'assets' / 'lmhealthempty.png'}
    parts = {name: Image.open(file).convert('RGBA') for name, file in parts.items()}
    theirs |= {name: on_bar(image, name, parts['bar'].size) for name, image in parts.items()}

    # Drawn here
    ours = {'title_1': title(False), 'title_2': title(True), 'black': Image.new('RGBA', (16, 16), (0, 0, 0, 255))}
    ours |= {f'screen_{at}': broken_picture(at).convert('RGBA') for at in range(1, SCREENS + 1)}
    for at in range(1, SCREENS // 2 + 1):
        ours[f'edge_left_{at}'] = bloody_edge(MOST, SIDE, 10 + at).transpose(Image.Transpose.ROTATE_90)
        ours[f'edge_right_{at}'] = bloody_edge(MOST, SIDE, 20 + at).transpose(Image.Transpose.ROTATE_270)
        # Too long for one picture. Both halves meet in the middle of the screen
        top, bottom = bloody_edge(2 * MOST, LID, 30 + at), bloody_edge(2 * MOST, LID, 50 + at).transpose(Image.Transpose.ROTATE_180)
        for index, side in enumerate(('left', 'right')):
            half = (index * MOST, 0, (index + 1) * MOST, LID)
            ours[f'edge_top_{side}_{at}'], ours[f'edge_bottom_{side}_{at}'] = top.crop(half), bottom.crop(half)

    for folder, pictures in ((options.out, theirs), (HUD, ours)):
        folder = folder / 'assets' / FILE
        folder.mkdir(parents=True, exist_ok=True)
        for old in folder.glob('*.png'):
            if old.stem not in pictures:
                old.unlink()
        for name, image in pictures.items():
            image.save(folder / f'{name}.png', optimize=True)
        print(f'{len(pictures)} pictures, {sum(file.stat().st_size for file in folder.iterdir()) // 1024} KB in {folder}')
    write_settings(BLOOD_NIGHT)
    if options.look:
        look(options.look, theirs | ours, options.betterhud)


if __name__ == '__main__':
    main()
