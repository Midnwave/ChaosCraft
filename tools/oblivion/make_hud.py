"""Draws Oblivion's screen for BetterHud: purple static, flickering words, the timer, and a health bar whose owner is only a question mark.

    python tools/oblivion/make_hud.py --betterhud <folder> --out <folder> [--look <folder>]

    --betterhud  a copy of the server's BetterHud folder: Armageddon's static and the fonts come from there
    --out        gets every picture that is made from somebody's own files. It does not belong in the repository
    --look       gets the whole screen as pictures, in the sizes players have

The rest goes to betterhud/oblivion, and both folders go on top of the server's BetterHud folder. How a screen is written down and
put together is in tools/bloodnight/make_hud.py.
"""
import argparse
import math
import random
import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools' / 'bloodnight'))
import make_hud as kit
from make_hud import BAR, CORNERS, DIVIDER, LETTERS, MOST, NUMBERS, ROWS, mix, picture, rgb, steps, words

STATIC = (16, 2, 30)
# From nearly black to a strong purple
NOISE = [rgb(c)[:3] for c in (0x0B0214, 0x180428, 0x2A0846, 0x3E0C66, 0x54128A, 0x6A1AAE, 0x8228D4)]
# How much of the static and the noise shows at each strength, where 1 is as much as Armageddon has
STATIC_SHOWS = (0.3, 0.42, 0.6)
NOISE_SHOWS = (0.18, 0.28, 0.45)
EDGE = ((12, 2, 24), (54, 12, 100))
# From the top of something down: the name on the timer, and whoever this is
VOID = [(0.0, rgb(0xCB93FF)), (0.17, rgb(0xA75AFA)), (0.42, rgb(0x8032DE)), (0.68, rgb(0x591BA8)), (0.86, rgb(0x3A1074))]
DEEP = [(0.0, rgb(0x6E2BC4)), (0.16, rgb(0x561CA2)), (0.4, rgb(0x3E107E)), (0.66, rgb(0x290858)), (0.85, rgb(0x190438))]
GLOW = (186, 108, 255)

# ---- The timer ----

ALL = LETTERS | {
    'V': ('##.##', '##.##', '##.##', '##.##', '.###.', '..#..'),
    'o': ('.....', '.....', '.###.', '##.##', '##.##', '.###.'),
    'b': ('##...', '##...', '####.', '##.##', '##.##', '####.'),
    'l': ('##', '##', '##', '##', '##', '##'),
    'i': ('##', '..', '##', '##', '##', '##'),
    'v': ('.....', '.....', '##.##', '##.##', '.###.', '..#..'),
    'n': ('.....', '.....', '####.', '##.##', '##.##', '##.##'),
}
# The name as it jumps about, and whether it is broken then
TITLES = (('OBLIVION', False), ('oBLiViON', False), ('ObLIvIoN', True), ('oblIVioN', True))


def title(name, broken, seed):
    """The bar with the name on it. Whole: purple that falls apart at the bottom. Broken: black letters that glow at the edges, torn apart."""
    width, height = BAR
    image = Image.new('RGBA', BAR)
    pixels = image.load()
    rng = random.Random(seed)
    for y in range(height):
        cut = CORNERS.get(y, 0)
        for x in range(cut, width - cut):
            edge = x == cut or x == width - 1 - cut
            grey = min(255, ROWS[y] + (0x18 if edge and 0 < y < 27 else 0))
            colour = (grey, grey, grey, 255)
            if x > DIVIDER and not edge and 0 < y < 27:
                deep = 1 - abs(x - (DIVIDER + width) / 2) / 110
                soak = (0.66 if broken else 0.3) * max(0.0, deep) + (rng.random() * 0.16 if broken else 0)
                colour = mix(colour, rgb(0x5A12A6 if broken else 0x34086A), soak)
            pixels[x, y] = colour
    for y in range(3, 25):
        pixels[DIVIDER, y] = rgb(0x7A2BD0 if broken else 0x747474)

    scale, gap, top = 3, 4, 5
    wide = sum(len(ALL[c][0]) * scale + gap for c in name) - gap
    left = round((DIVIDER + width) / 2 - wide / 2)
    shape = set()
    for char in name:
        for row, line in enumerate(ALL[char]):
            shape |= {(left + column * scale + sx, top + row * scale + sy) for column, dot in enumerate(line) if dot == '#'
                      for sx in range(scale) for sy in range(scale)}
        left += len(ALL[char][0]) * scale + gap
    tall = 6 * scale
    if broken:
        # Rows that slipped to the side
        slip = {}
        for y in range(top, top + tall):
            slip[y] = slip[y - 1] if y - 1 in slip and rng.random() < 0.7 else rng.choice((0, 0, 0, -3, -2, 2, 3))
        shape = {(x + slip[y], y) for x, y in shape}
    loose = set()
    if not broken:
        # Bits that have come off and are on their way up
        for x, y in sorted(shape):
            if (x, y - 1) not in shape and y > top and rng.random() < 0.05:
                loose.add((x, y - rng.choice((2, 3))))
            if y == top and rng.random() < 0.16:
                loose.add((x, y - rng.choice((2, 3))))
        loose -= shape
    for x, y in shape | loose:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1)):
            at = (x + dx, y + dy)
            if at not in shape and at not in loose and 0 < at[1] < height - 1:
                pixels[at] = rgb(0xB45CFF if broken else 0x12001F)
    for x, y in loose:
        if y > 0:
            pixels[x, y] = rgb(0x8A35E8)
    for x, y in shape:
        pixels[x, y] = rgb(0x0A0014) if broken else steps((y - top) / tall, VOID)
    return image


# ---- Whoever this is ----

LOOKS = 4


def question(high, seed=5):
    """A question mark so many pixels high, as if it was made of something that falls apart. @return where it is, and what it looks like"""
    fine = 8
    unit = high * fine / 60
    size = (round(44 * unit), round(60 * unit))
    mask = Image.new('L', size)
    draw = ImageDraw.Draw(mask)
    middle, turn, far, thick = 22, 20, 14.5, 10.5
    line = [(middle + far * math.cos(math.radians(a)), turn - far * math.sin(math.radians(a))) for a in range(196, -47, -4)]
    # From the lower right back to the middle, and down
    a, b, c = line[-1], (middle + 1.5, turn + 14), (middle, turn + 19)
    line += [tuple((1 - t) ** 2 * p + 2 * t * (1 - t) * q + t * t * r for p, q, r in zip(a, b, c)) for t in (0.2, 0.4, 0.6, 0.8, 1)]
    line.append((middle, turn + 24.5))
    draw.line([(x * unit, y * unit) for x, y in line], fill=255, width=round(thick * unit), joint='curve')
    dot = (middle - 5.6, 49.2, middle + 5.6, 59.8)
    draw.rounded_rectangle([value * unit for value in dot], radius=2.2 * unit, fill=255)
    shape = mask.resize((round(44 * high / 60), high), Image.Resampling.BOX).point(lambda a: 255 if a > 127 else 0)

    rng = random.Random(seed)
    image = Image.new('RGBA', shape.size)
    there, out = shape.load(), image.load()
    block = max(1, round(high / 60))
    bits = {}
    for y in range(shape.height):
        for x in range(shape.width):
            if not there[x, y]:
                continue
            at = (x // block, y // block)
            if at not in bits:
                bits[at] = rng.random()
            shade = steps(y / shape.height + (bits[at] - 0.5) * 0.16, DEEP)
            # Lighter on its left, darker on its right, with holes that lead nowhere
            side = there[min(shape.width - 1, x + 2 * block), y] == 0, there[max(0, x - 2 * block), y] == 0
            shade = mix(shade, rgb(0x0A0014), 0.5) if side[0] else mix(shade, rgb(0xB46CFF), 0.3) if side[1] else shade
            if bits[at] > 0.9:
                shade = rgb(0x0A0014)
            out[x, y] = shade
    return shape, image


def looks(high, room):
    """How it flickers: whole, torn apart, in two colours that do not fit together, and as a hole with a glowing edge."""
    shape, body = question(high)
    block = max(1, round(high / 60))
    size = (shape.width + 2 * room, shape.height + 2 * room)
    grown = Image.new('L', size)
    grown.paste(shape, (room, room))
    line = ImageChops.subtract(grown.filter(ImageFilter.MaxFilter(2 * block + 1)), grown)
    halo = grown.filter(ImageFilter.MaxFilter(4 * block + 1)).filter(ImageFilter.GaussianBlur(2 * block)).point(lambda a: a * 150 // 255 // 30 * 30)

    def finish(inside, colour):
        out = Image.new('RGBA', size)
        out.paste((20, 2, 40, 255), (0, 0), halo)
        out.paste((*colour, 255), (0, 0), line)
        out.alpha_composite(inside, (room, room))
        return out

    def torn(source, seed, reach):
        rng = random.Random(seed)
        out = Image.new('RGBA', source.size)
        y = 0
        while y < source.height:
            band = rng.choice((2, 3, 5, 8)) * block
            out.paste(source.crop((0, y, source.width, y + band)), (rng.randint(-reach, reach) if rng.random() < 0.6 else 0, y))
            y += band
        return out

    def flat(colour):
        out = Image.new('RGBA', shape.size, colour)
        out.putalpha(shape)
        return out

    whole = finish(body, GLOW)
    twice = Image.new('RGBA', size)
    for shift, colour in ((-3 * block, (150, 18, 176, 255)), (3 * block, (52, 28, 214, 255))):
        twice.alpha_composite(ImageChops.offset(finish(flat(colour), (22, 2, 44)), shift, 0))
    twice.alpha_composite(finish(body, (22, 2, 44)))
    hole = finish(flat((6, 0, 12, 255)), GLOW)
    return [whole, torn(whole, 4, min(room, 6 * block)), twice, torn(hole, 9, min(room, 4 * block))]


# ---- Its health bar, as big as Blood Night's and the others ----

WHOLE = (202, 64)
FRAME, FILL_COLOUR, EMPTY = (84, 24, 152, 255), (50, 10, 94, 255), (32, 25, 46, 255)


def strip(width, height, colour, inside=None):
    """A bar with round corners. With a colour for the inside it is only as thick as a line."""
    image = Image.new('RGBA', (width, height))
    draw = ImageDraw.Draw(image)
    draw.rounded_rectangle((0, 0, width - 1, height - 1), radius=3, fill=colour)
    if inside is not None:
        draw.rounded_rectangle((2, 2, width - 3, height - 3), radius=1, fill=inside)
    return image


def frames_of_the_bar():
    """The frame with the question mark in front of its left end, once for each look."""
    room = 6
    bars = []
    for look in looks(58, room):
        bar = Image.new('RGBA', WHOLE)
        bar.alpha_composite(strip(WHOLE[0], 32, FRAME, (0, 0, 0, 0)), (0, 32))
        # The middle of the giant on Blood Night's bar
        at, top = 42 - look.width // 2, WHOLE[1] - 2 - 58 - room
        bar.alpha_composite(look.crop((0, max(0, -top), look.width, WHOLE[1] - top)), (at, max(0, top)))
        bars.append(kit.on_bar(bar, 'bar', WHOLE))
    return bars


# ---- What is on the screen ----

FILE = 'oblivion'
RIMS = 6
SIDES = ('left', 'right', 'top_left', 'top_right', 'bottom_left', 'bottom_right')
FRAMES = {
    **{f'{kind}{side}_{level}': ([f'{kind}{side}_{frame}' for frame in range(1, 11)], f'{kind}_{level}')
       for kind in ('static', 'noise') for side in ('', '_right') for level in (1, 2, 3)},
    'title': ([f'title_{at}' for at in range(1, len(TITLES) + 1)], 'title'),
    **{f'edge_{side}': ([f'edge_{side}_{frame // 2 + 1}' for frame in range(RIMS)], 'edges') for side in SIDES},
    'bar': ([f'bar_{at}' for at in range(1, LOOKS + 1)], 'bar'),
    'mark': ([f'mark_{at}' for at in range(1, LOOKS + 1)], 'mark'),
    'black': (['black'], 'black'),
}
SINGLES = ('bar_empty',)
# Every other word is darker
LIGHT, DARK = '#B974FF', '#8A3BF0'
HAS_BAR = ('has_bar', 'true')
SIZE = kit.EDGE_SIZE
# How far the purple comes in from the edges of the screen
SIDE, LID = 56, 26


def rim(side, x, y):
    """One side of that purple. It is behind the timer, the health bar and the words."""
    from_the_end = side == 'right' or side.endswith('_left') and side != 'left'
    down = {'left': -128, 'right': -128}.get(side, -LID if side.startswith('bottom') else 0) * SIZE
    return f'edge_{side}', 'right' if from_the_end else 'left', [picture(f'edge_{side}', y=down, layer=4, grow=(SIZE, SIZE))], [], [(x, y)]


LAYOUTS = [
    ('static', 'left',
     [picture(f'{kind}{side}_{level}', layer=layer, scale=2, grow=(4, 5), still=True, opacity=shows[level - 1])
      for kind, layer, shows in (('noise', 1, NOISE_SHOWS), ('static', 4, STATIC_SHOWS))
      for level in (1, 2, 3) for side in ('', '_right')], [], [(0, 0)]),
    ('timer', 'center', [picture('title', layer=5)],
     [words('cc_timer_font', value, colour, 32, -3, 8, 2.5)
      for value, colour in (('clock', '#7A2BD0'), ('time', 'white'), ('time_last', '#C98CFF'))], [(50, 3)]),
    ('bar', 'center', [picture('bar_empty', layer=5, grow=kit.BAR_SIZE, still=True, when=HAS_BAR),
                       picture(kit.FILL, layer=6, grow=kit.BAR_SIZE, still=True, when=HAS_BAR),
                       picture('bar', layer=7, grow=kit.BAR_SIZE, still=True)], [], [(50, kit.BAR_TOP)]),
    ('bar_words', 'center', [], [words('default_font', 'bar_word', '#D6A8FF', layer=8, grow=kit.BAR_SIZE, still=True)], [(50, kit.BAR_WORDS)]),
    *[(f'word_{at}', 'center', [], [words('REGULAR-20', f'word_{at}', LIGHT if at % 2 else DARK, layer=23, scale=2, grow=kit.WORD_SIZE)], [place])
      for at, place in enumerate(kit.PLACES, 1)],
    *[rim(side, x, y) for side, x, y in (('left', 0, 50), ('right', 100, 50), ('top_left', 50, 0), ('top_right', 50, 0),
                                       ('bottom_left', 50, 100), ('bottom_right', 50, 100))],
    ('mark', 'center', [picture('mark', y=-70, layer=32, grow=(0.6, 0.6))], [], [(50, 50)]),
    ('big', 'center', [], [words('REGULAR-20', 'big', '#C98CFF', layer=36, scale=4, grow=(0.8, 0.8))], [(50, 71)]),
    ('black', 'left', [picture('black', layer=35, grow=(256, 256), still=True)], [], [(0, 0)]),
]
SCREEN = kit.Hud(ROOT / 'betterhud' / 'oblivion', FILE, 'oblivion', 'oblivion', "Oblivion's screen. Made by tools/oblivion/make_hud.py.",
                 FRAMES, SINGLES, LAYOUTS)


def tinted(view, parts):
    """Blood Night's land to look through, in another colour: how much red, green and blue its sky has."""
    red, green, blue = view.convert('RGB').split()
    return Image.merge('RGB', [ImageChops.lighter(red.point(lambda c, much=much: min(255, round(c * much))), own.point(lambda c: round(c * 0.6)))
                               for much, own in zip(parts, (red, green, blue))])


def spaced(text, gap=10):
    return text.replace(' ', f'<space:{gap}>')


def look(folder, pictures, hud):
    folder.mkdir(parents=True, exist_ok=True)
    pack = hud / 'build.zip'
    fonts = {'REGULAR-20': kit.PackLetters(pack, 'armageddontextone', 20), 'cc_timer_font': kit.PackLetters(pack, 'cc_timer_static', 10),
             'default_font': kit.PackLetters(pack, 'armageddonhealthtext', 8)}
    usual, dark = tinted(kit.night(), (1.1, 1.5, 2.2)), tinted(kit.night(), (0.42, 0.12, 0.8))
    top = {'title': 1, 'time': '3:41', 'has_bar': 'true', 'bar': 1, 'fill': 64, 'bar_word': spaced('rUn iF YoU cAN', 4)}
    scenes = {
        'trigger_early': (usual, {'title': 1, 'time': '0:38', 'static_1': 2, 'noise_1': 4}),
        'trigger_late': (usual, {**top, 'title': 3, 'time': '', 'clock': 'K:7$', 'bar': 2, 'fill': 88, 'bar_word': 'oBliViOn', 'static_2': 5, 'noise_2': 8,
                                 'edges': 3, 'word_2': spaced('nO WaY OuT'), 'word_5': spaced('rUn iF yOu CaN')}),
        'begins': (dark, {**top, 'time': '4:06', 'static_3': 5, 'noise_3': 1, 'edges': 1, 'mark': 1, 'big': 'oBLiViON'}),
        'song': (dark, {**top, 'bar': 3, 'bar_word': spaced('hP: nAn', 4), 'static_1': 7, 'noise_1': 3,
                        'word_3': spaced('OBLiViOn'), 'word_4': spaced('ruN If yOU cAn')}),
        'laughs': (dark, {**top, 'bar': 4, 'title': 4, 'static_3': 9, 'noise_3': 6, 'edges': 5, 'mark': 3,
                          'word_6': spaced('YoU aRE neXt'), 'word_7': spaced('jaVA.LAnG.oBliViONExCePtIOn')}),
    }
    for name, (behind, values) in scenes.items():
        kit.Screen(SCREEN, (1920, 1080), 4, pictures, fonts, behind).show(values).convert('RGB').save(folder / f'{name}.png')
    for size, gui in (((854, 480), 2), ((1920, 1080), 2), ((1920, 1080), 3), ((2560, 1440), 6)):
        for name in ('begins', 'laughs'):
            view = kit.Screen(SCREEN, size, gui, pictures, fonts, scenes[name][0]).show(scenes[name][1]).convert('RGB')
            view.save(folder / f'{name}_{size[0]}x{size[1]}_gui{gui}.png')


def main():
    options = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    for name in ('betterhud', 'out'):
        options.add_argument(f'--{name}', type=Path, required=True)
    options.add_argument('--look', type=Path)
    options = options.parse_args()

    # Made from somebody's own files
    theirs = {}
    for frame, name in enumerate(NUMBERS, 1):
        static = kit.tinted_static(Image.open(options.betterhud / 'assets' / f'armstatic{name}.png'), STATIC)
        noise = kit.tinted_noise(Image.open(options.betterhud / 'assets' / f'armframe{name}.png'), NOISE)
        theirs |= {f'static_{frame}': static, f'static_right_{frame}': kit.second_half(static),
                   f'noise_{frame}': noise, f'noise_right_{frame}': kit.second_half(noise)}

    # Drawn here
    ours = {f'title_{at}': title(name, broken, 2 + at) for at, (name, broken) in enumerate(TITLES, 1)}
    ours |= {f'bar_{at}': bar for at, bar in enumerate(frames_of_the_bar(), 1)}
    ours |= {'bar_empty': kit.on_bar(strip(201, 30, EMPTY), 'bar_empty', WHOLE), kit.FILL: kit.on_bar(strip(200, 30, FILL_COLOUR), kit.FILL, WHOLE),
             'black': Image.new('RGBA', (16, 16), (0, 0, 0, 255))}
    marks = looks(236, 10)
    for at, mark in enumerate(marks, 1):
        whole = Image.new('RGBA', (MOST, MOST))
        whole.alpha_composite(mark, ((MOST - mark.width) // 2, 0))
        # Hardly there. They keep BetterHud from cutting the sides off, which would move the picture
        for corner in ((0, MOST - 1), (MOST - 1, MOST - 1)):
            whole.putpixel(corner, (0, 0, 0, 1))
        ours[f'mark_{at}'] = whole
    for at in range(1, RIMS // 2 + 1):
        ours[f'edge_left_{at}'] = kit.bloody_edge(MOST, SIDE, 110 + at, EDGE).transpose(Image.Transpose.ROTATE_90)
        ours[f'edge_right_{at}'] = kit.bloody_edge(MOST, SIDE, 120 + at, EDGE).transpose(Image.Transpose.ROTATE_270)
        top = kit.bloody_edge(2 * MOST, LID, 130 + at, EDGE)
        bottom = kit.bloody_edge(2 * MOST, LID, 150 + at, EDGE).transpose(Image.Transpose.ROTATE_180)
        for index, side in enumerate(('left', 'right')):
            half = (index * MOST, 0, (index + 1) * MOST, LID)
            ours[f'edge_top_{side}_{at}'], ours[f'edge_bottom_{side}_{at}'] = top.crop(half), bottom.crop(half)

    for folder, pictures in ((options.out, theirs), (SCREEN.folder, ours)):
        folder = folder / 'assets' / FILE
        folder.mkdir(parents=True, exist_ok=True)
        for old in folder.glob('*.png'):
            if old.stem not in pictures:
                old.unlink()
        for name, image in pictures.items():
            image.save(folder / f'{name}.png', optimize=True)
        print(f'{len(pictures)} pictures, {sum(file.stat().st_size for file in folder.iterdir()) // 1024} KB in {folder}')
    kit.write_settings(SCREEN)
    if options.look:
        look(options.look, theirs | ours, options.betterhud)


if __name__ == '__main__':
    main()
