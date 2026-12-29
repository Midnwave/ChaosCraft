"""Draws everything Daybreak shows that is not a block, and packs it.

    python tools/daybreak/make_daybreak.py [folder for big pictures to look at]

Writes:

    src/main/resources/daybreak/pack.zip   the resource pack: the drawn sun, its eye, the ash cloud and the ash figure
    betterhud/daybreak/...                 the timer HUD, laid out like the server's BetterHud folder
"""
import json
import math
import random
import struct
import sys
import zipfile
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
PACK = ROOT / 'src' / 'main' / 'resources' / 'daybreak' / 'pack.zip'
HUD = ROOT / 'betterhud' / 'daybreak'
PACK_FORMAT = 84
CLEAR = (0, 0, 0, 0)


# ---- Small helpers ----

def rgb(value, alpha=255):
    return value >> 16 & 255, value >> 8 & 255, value & 255, alpha


def mix(a, b, share):
    return tuple(round(x + (y - x) * share) for x, y in zip(a, b))


def over(under, top):
    """One colour laid on another."""
    a = top[3] / 255
    if a >= 1 or under[3] == 0:
        return top
    return (*(round(u + (t - u) * a) for u, t in zip(under[:3], top[:3])), max(under[3], top[3]))


def blank(width, height, colour=CLEAR):
    return [[colour] * width for _ in range(height)]


def paste(canvas, picture, left, top):
    for y, line in enumerate(picture):
        for x, pixel in enumerate(line):
            if pixel[3] and 0 <= top + y < len(canvas) and 0 <= left + x < len(canvas[0]):
                canvas[top + y][left + x] = over(canvas[top + y][left + x], pixel)


def png(picture):
    raw = b''.join(b'\0' + b''.join(bytes(pixel) for pixel in line) for line in picture)

    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data))
    return (b'\x89PNG\r\n\x1a\n'
            + chunk(b'IHDR', struct.pack('>IIBBBBB', len(picture[0]), len(picture), 8, 6, 0, 0, 0))
            + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))


def steps(value, stops):
    """The colour of the last stop at or under the value: flat bands, like pixel art."""
    colour = stops[0][1]
    for at, next_colour in stops:
        if value >= at:
            colour = next_colour
    return colour


# ---- The sun ----

SUN = 64
FRAMES = 8


def wobble(angle, frame, seed, reach):
    """How far the burning edge sticks out in this direction. The same at frame 0 and FRAMES, so it loops."""
    turn = 2 * math.pi * frame / FRAMES
    rng = random.Random(seed)
    out = 0
    for lobes in (5, 7, 11, 17):
        phase = rng.random() * 2 * math.pi
        out += math.sin(lobes * angle + phase + turn * rng.choice((-1, 1, 2))) / lobes ** 0.45
    return reach * max(0.0, 0.35 + out * 0.45)


def sun(frame, core, bands, glow, seed=7, body=17, reach=7.5):
    picture = blank(SUN, SUN)
    middle = (SUN - 1) / 2
    for y in range(SUN):
        for x in range(SUN):
            dx, dy = x - middle, y - middle
            far = math.hypot(dx, dy)
            angle = math.atan2(dy, dx)
            edge = body + wobble(angle, frame, seed, reach)
            if far <= edge:
                # 0 in the middle, 1 at the burning edge
                picture[y][x] = steps(far / edge, [(0, core)] + bands)
            else:
                fade = 1 - (far - edge) / (middle - edge) if middle > edge else 0
                if fade > 0:
                    # Whole steps of see-through, so the glow is made of rings instead of a blur
                    alpha = math.ceil(fade ** 1.6 * 5) / 5 * 120
                    picture[y][x] = (*glow[:3], round(alpha))
    return picture


# What is solid on the sun is only nearly so, and its red, green and blue leave 1, 2 and 3 when divided by 8. Hardly a
# pixel of anything else does both: that is how the shader knows it
SOLID = 251
GLOW = 0xBC4A17
# A sun that hangs deep in the fog: dull red, with a darker rim that burns
FOGGY = (rgb(0xBB5B38, SOLID), [(0.45, rgb(0xBC592F, SOLID)), (0.62, rgb(0xBC5623, SOLID)), (0.76, rgb(0xBD5019, SOLID)),
                                (0.88, rgb(0xBD4714, SOLID)), (0.95, rgb(0xB93E11, SOLID))], rgb(GLOW))


def marked(picture):
    """The same picture with the marks on it that the shader looks for. Nobody can see them."""
    def near(value, rest):
        return min(range(rest, 256, 8), key=lambda other: abs(other - value))
    return [[(near(r, 1), near(g, 2), near(b, 3), SOLID) if a >= SOLID else (r, g, b, a) for r, g, b, a in line] for line in picture]


def eye(frame, opened):
    """The same sun with an eye in it that has a slit for a pupil. {@code opened} is 0 shut to 1 wide open."""
    picture = sun(frame, *FOGGY)
    middle = (SUN - 1) / 2
    wide, high = 14.5, 10 * opened
    for y in range(SUN):
        for x in range(SUN):
            dx, dy = x - middle, y - middle
            if abs(dx) > wide + 1.5:
                continue
            lid = high * math.sqrt(max(0, 1 - (dx / wide) ** 2)) if abs(dx) <= wide else 0
            if abs(dy) > lid + 1.6:
                continue
            if abs(dy) > lid:
                picture[y][x] = rgb(0x2A0308)  # the rim
                continue
            far = math.hypot(dx, dy)
            white = steps(far, [(0, rgb(0xFFF3C9)), (10, rgb(0xFFE08A)), (14, rgb(0xFFB84A))])
            if far < 9.2:
                white = steps(far, [(0, rgb(0xFFD23A)), (4.5, rgb(0xFF9A14)), (6.8, rgb(0xE85A08)), (8.4, rgb(0x7A1C04))])
            # A slit that is widest in the middle
            slit = 2.6 * math.sqrt(max(0, 1 - (dy / 8.8) ** 2)) if abs(dy) < 8.8 else 0
            if abs(dx) <= slit:
                white = rgb(0x120205)
            picture[y][x] = white
    if opened > 0.4:
        for x, y in ((-5, -4), (-4, -4), (-5, -3)):  # a glint
            picture[round(middle + y)][round(middle + x)] = rgb(0xFFFFFF)
    return picture


def cloud():
    """A flat puff of ash, seen from any side."""
    picture = blank(SUN, SUN)
    rng = random.Random(3)
    puffs = [(rng.uniform(14, 50), rng.uniform(24, 40), rng.uniform(8, 14)) for _ in range(11)]
    for y in range(SUN):
        for x in range(SUN):
            inside = max(1 - math.hypot(x - px, (y - py) * 1.25) / size for px, py, size in puffs)
            if inside <= 0:
                continue
            light = 0.5 + (32 - y) / 40
            grey = mix(rgb(0x2B2826), rgb(0x8A837C), max(0, min(1, light)))
            grain = rng.choice((-7, 0, 0, 7))
            picture[y][x] = (*(max(0, min(255, part + grain)) for part in grey[:3]),
                             235 if inside > 0.3 else 170 if inside > 0.14 else 95)
    return picture


# Where each side of a body part is on a skin: left, top, width, height
def sides(left, top, wide, high, deep):
    return {'top': (left + deep, top, wide, deep), 'bottom': (left + deep + wide, top, wide, deep),
            'right': (left, top + deep, deep, high), 'front': (left + deep, top + deep, wide, high),
            'left': (left + deep + wide, top + deep, deep, high),
            'back': (left + 2 * deep + wide, top + deep, wide, high)}


BODY = {'head': sides(0, 0, 8, 8, 8), 'body': sides(16, 16, 8, 12, 4), 'right_arm': sides(40, 16, 4, 12, 4),
        'left_arm': sides(32, 48, 4, 12, 4), 'right_leg': sides(0, 16, 4, 12, 4), 'left_leg': sides(16, 48, 4, 12, 4)}
# Hollow eyes and an open mouth
FACE = '''
........
........
.oo..oo.
.oo..oo.
........
..oooo..
..oooo..
...oo...
'''


def ash_figure():
    """A skin for someone the sun has burned to ash: grey, cracked, with a last glow in the deepest cracks."""
    picture = blank(64, 64)
    rng = random.Random(21)
    for part, faces in BODY.items():
        for side, (left, top, wide, high) in faces.items():
            low = {'head': 0, 'body': 8}.get(part, 8 if 'arm' in part else 20)
            for y in range(high):
                for x in range(wide):
                    down = 0 if side == 'top' else (low + y) / 32
                    grey = mix(rgb(0xA8A29B), rgb(0x55504C), min(1, down))
                    if side in ('left', 'back'):
                        grey = mix(grey, rgb(0x000000), 0.1)
                    grain = rng.choice((-14, -7, 0, 0, 0, 7, 12))
                    picture[top + y][left + x] = (*(max(0, min(255, c + grain)) for c in grey[:3]), 255)
            # A crack wanders down each side
            for _ in range(max(1, wide * high // 40)):
                x, y = rng.randrange(wide), rng.randrange(max(1, high // 2))
                for step in range(rng.randint(3, 3 + high // 2)):
                    if not (0 <= x < wide and 0 <= y < high):
                        break
                    glows = rng.random() < 0.22
                    picture[top + y][left + x] = rgb(rng.choice((0xE8641A, 0xB83E10))) if glows else rgb(0x2A2624)
                    y += rng.choice((0, 1, 1))
                    x += rng.choice((-1, 0, 1))
    left, top, _, _ = BODY['head']['front']
    for y, line in enumerate(FACE.strip('\n').split('\n')):
        for x, dot in enumerate(line):
            if dot == 'o':
                picture[top + y][left + x] = rgb(0x171412)
    for x, y in ((2, 3), (5, 3)):  # an ember deep in each eye
        picture[top + y][left + x] = rgb(0x8A2C0C)
    return picture


def flat(texture):
    """A single sheet, lit by itself, that is seen from both sides."""
    face = {'uv': [0, 0, 16, 16], 'texture': '#0'}
    return {'textures': {'0': texture, 'particle': texture},
            'elements': [{'from': [0, 0, 8], 'to': [16, 16, 8], 'shade': False, 'light_emission': 15,
                          'faces': {'north': face, 'south': face}}]}


# How the game of this version draws items, but without fog and light on the sun: it always has the colours it was drawn
# with. Another version may do it in another way, so it only counts for this one; there the sun is just foggier.
SHADER_FOLDER = 'mc_26_1'
SHADER = f"""#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

void main() {{
    vec4 color = texture(Sampler0, texCoord0);
#ifdef ALPHA_CUTOUT
    if (color.a < ALPHA_CUTOUT) {{
        discard;
    }}
#endif

    // The sun of Daybreak and the glow around it
    if (abs(color.a * 255.0 - {SOLID}.0) < 0.5 && (ivec3(round(color.rgb * 255.0)) & 7) == ivec3(1, 2, 3)) {{
        fragColor = vec4(color.rgb, 1.0);
        return;
    }}
    if (color.a < 0.5 && distance(color.rgb * 255.0, vec3({GLOW >> 16}.0, {GLOW >> 8 & 255}.0, {GLOW & 255}.0)) < 1.0) {{
        fragColor = color;
        return;
    }}

    color *= vertexColor * ColorModulator;
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}}
"""


def write_pack():
    files = {'pack.mcmeta': {'pack': {'description': 'ChaosCraft Daybreak', 'min_format': PACK_FORMAT,
                                      'max_format': 999},
                             'overlays': {'entries': [{'directory': SHADER_FOLDER, 'min_format': PACK_FORMAT,
                                                       'max_format': PACK_FORMAT}]}},
             f'{SHADER_FOLDER}/assets/minecraft/shaders/core/item.fsh': SHADER.encode()}
    looks = {'sun': [marked(sun(f, *FOGGY)) for f in range(FRAMES)]}
    for name, opened in (('eye_shut', 0.0), ('eye_narrow', 0.3), ('eye_half', 0.65), ('eye_open', 1.0)):
        looks[name] = [marked(eye(f, opened)) for f in range(FRAMES)]
    looks['ash_cloud'] = [cloud()]
    for name, frames in looks.items():
        texture = f'assets/chaoscraft/textures/item/daybreak/{name}.png'
        files[texture] = png([line for frame in frames for line in frame])
        if len(frames) > 1:
            files[texture + '.mcmeta'] = {'animation': {'frametime': 4, 'interpolate': False}}
        files[f'assets/chaoscraft/models/item/daybreak/{name}.json'] = flat(f'chaoscraft:item/daybreak/{name}')
        files[f'assets/chaoscraft/items/daybreak/{name}.json'] = {
            'model': {'type': 'minecraft:model', 'model': f'chaoscraft:item/daybreak/{name}'}}
    looks['ash_figure'] = [ash_figure()]
    files['assets/chaoscraft/textures/entity/daybreak/ash.png'] = png(looks['ash_figure'][0])
    PACK.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(PACK, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as pack:
        for path in sorted(files):
            content = files[path]
            if not isinstance(content, bytes):
                content = json.dumps(content, separators=(',', ':')).encode()
            # The same drawing always gives the same file, so players only download real changes
            entry = zipfile.ZipInfo(path, (2026, 1, 1, 0, 0, 0))
            entry.compress_type = zipfile.ZIP_DEFLATED
            pack.writestr(entry, content)
    return looks


# ---- The timer bar, in the style of the other modes' ----

BAR = (256, 28)
DIVIDER = 64
# The grey of each row of the other bars, top to bottom
ROWS = [0x74, 0x2D, 0x26, 0x20, 0x1A, 0x16, 0x14, 0x13, 0x14, 0x16, 0x17, 0x18, 0x1A, 0x1B, 0x1B, 0x19, 0x18, 0x16,
        0x15, 0x13, 0x12, 0x10, 0x0F, 0x0D, 0x0C, 0x0A, 0x09, 0x20]
# How many pixels are cut off the corner of each row
CORNERS = {0: 3, 1: 2, 2: 1, 25: 1, 26: 2, 27: 3}

LETTERS = {
    'D': ('####.', '##.##', '##.##', '##.##', '##.##', '####.'),
    'A': ('.###.', '##.##', '##.##', '#####', '##.##', '##.##'),
    'Y': ('##.##', '##.##', '.###.', '..##.', '..##.', '..##.'),
    'B': ('####.', '##.##', '####.', '##.##', '##.##', '####.'),
    'R': ('####.', '##.##', '##.##', '####.', '##.##', '##.##'),
    'E': ('#####', '##...', '####.', '##...', '##...', '#####'),
    'K': ('##.##', '##.##', '####.', '####.', '##.##', '##.##'),
}
FIRE = [(0.0, rgb(0xFFF7C2)), (0.16, rgb(0xFFE169)), (0.36, rgb(0xFFBD34)), (0.56, rgb(0xFF8E1C)),
        (0.76, rgb(0xF25A12)), (0.9, rgb(0xC4300E))]


def bar():
    width, height = BAR
    picture = blank(width, height)
    for y in range(height):
        cut = CORNERS.get(y, 0)
        for x in range(cut, width - cut):
            edge = x == cut or x == width - 1 - cut
            grey = min(255, ROWS[y] + (0x18 if edge and 0 < y < 27 else 0))
            picture[y][x] = (grey, grey, grey, 255)

    # The sun comes up behind the name: a low half disc and its rays
    middle = (DIVIDER + width) / 2 + 1
    for y in range(1, height - 1):
        for x in range(DIVIDER + 2, width - 2):
            dx, dy = x - middle, (height + 3) - y
            far = math.hypot(dx, dy)
            angle = math.atan2(dy, dx)
            ray = math.cos(angle * 22) > 0.25
            if far < 15:
                shade = rgb(0xFF9A2E, 120)
            elif ray and far < 98:
                shade = rgb(0xFF7A1A, round(max(0, 72 * (1 - far / 98))))
            else:
                continue
            if picture[y][x][3]:
                picture[y][x] = over(picture[y][x], shade)

    for y in range(3, 25):
        picture[y][DIVIDER] = rgb(0x747474)

    scale, gap = 3, 4
    word = 'DAYBREAK'
    wide = len(word) * 5 * scale + (len(word) - 1) * gap
    left, top = round(middle - wide / 2), 6
    shape = set()
    for index, letter in enumerate(word):
        for row, line in enumerate(LETTERS[letter]):
            for column, dot in enumerate(line):
                if dot == '#':
                    for sy in range(scale):
                        for sx in range(scale):
                            shape.add((left + index * (5 * scale + gap) + column * scale + sx, top + row * scale + sy))
    rng = random.Random(5)
    tall = 6 * scale
    flames = {}
    for x in {x for x, y in shape}:
        highest = min(y for px, y in shape if px == x)
        # Small tongues of fire on top of each letter
        for up in range(1, rng.choice((0, 1, 1, 2, 3)) + 1):
            flames[x, highest - up] = up
    for x, y in shape:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1)):
            if (x + dx, y + dy) not in shape and (x + dx, y + dy) not in flames:
                picture[y + dy][x + dx] = rgb(0x4A0D05)
    for (x, y), up in flames.items():
        picture[y][x] = rgb((0xFFB02E, 0xF2690F, 0xA82A08)[up - 1])
    for x, y in shape:
        picture[y][x] = steps((y - top) / tall, FIRE)
    return picture


TRACK = (256, 18)
STEPS = 24


def way(step):
    """Where the little sun is in the track, from sunrise on the left to sunset on the right."""
    share = step / (STEPS - 1)
    return round(14 + share * (TRACK[0] - 28)), round(13 - 9 * math.sin(math.pi * share))


def track():
    """The way across the sky, with the ground under it. The last bit, before sunset, is red."""
    width, height = TRACK
    picture = blank(width, height)
    for x in range(8, width - 8):
        share = (x - 14) / (width - 28)
        late = share > 0.895
        picture[height - 3][x] = rgb(0x7A1A10 if late else 0x3A322C, 230)
        picture[height - 2][x] = rgb(0x3A0A08 if late else 0x1A1613, 230)
        if 0 <= share <= 1 and x % 4 == 0:
            y = round(13 - 9 * math.sin(math.pi * share))
            picture[y][x] = rgb(0xFF4A2A if late else 0xE8C48A, 200)
            picture[y + 1][x] = rgb(0x000000, 110)
    for y in range(height - 6, height - 3):  # noon
        picture[y][width // 2] = rgb(0xFFE169, 230)
    return picture


LITTLE_SUN = '''
....r....
.r.ooo.r.
..ooyoo..
.ooywyoo.
rryw.wyrr
.ooywyoo.
..ooyoo..
.r.ooo.r.
....r....
'''
COLOURS = {'r': rgb(0xF25A12), 'o': rgb(0xFF9A2E), 'y': rgb(0xFFE169), 'w': rgb(0xFFFBE0)}
FLAME = '''
...r...
..rr.r.
..rorr.
.roorr.
.royor.
rroyyor
rowwyor
.rowor.
'''


def drawn(art, middle=None):
    lines = art.strip('\n').split('\n')
    return [[middle if dot == '.' and middle and y == len(lines) // 2 and x == len(line) // 2
             else COLOURS.get(dot, CLEAR) for x, dot in enumerate(line)] for y, line in enumerate(lines)]


# One pixel for each percent. With its flame it ends before the off hand slot, also on a big GUI scale
HEAT = (100, 5)
# Where the fill begins inside the frame's picture
HEAT_LEFT, HEAT_TOP = 12, 2


def heat_frame():
    width, height = HEAT_LEFT + HEAT[0] + 2, HEAT[1] + 4
    picture = blank(width, height)
    for y in range(1, height - 1):
        for x in range(11, width - 1):
            edge = y in (1, height - 2) or x in (11, width - 2)
            picture[y][x] = rgb(0x4D4D4D) if edge else rgb(0x141414, 220)
    paste(picture, drawn(FLAME), 1, 0)
    return picture


def heat_fill():
    width, height = HEAT
    stops = [(0, rgb(0xFFE169)), (0.35, rgb(0xFFB02E)), (0.6, rgb(0xFF7A1A)), (0.8, rgb(0xEE3A12))]
    picture = []
    for y in range(height):
        shine = (0.35, 0.15, 0, -0.12, -0.28)[y]
        line = []
        for x in range(width):
            colour = steps(x / width, stops)
            line.append(mix(colour, rgb(0xFFFFFF) if shine > 0 else rgb(0x000000), abs(shine)))
        picture.append(line)
    return picture


# The frame's left side and its top, from the bottom left corner of the screen
HEAT_AT = (4, -14)


# ---- The BetterHud files ----

def condition(what, value, indent, operation='=='):
    pad = ' ' * indent
    return (f'{pad}conditions:\n{pad}  1:\n{pad}    first: "papi:{what}"\n'
            f'{pad}    second: "\'{value}\'"\n{pad}    operation: \'{operation}\'\n')


def clock(x, y, scale):
    text = ''
    for name, colour, flash in (('white', 'white', 'false'), ('red', '#FF0000', 'true')):
        text += (f'    timer_{name}:\n      name: cc_timer_font\n'
                 f'      pattern: "<{colour}>[papi:chaoscraft_timer_m_ss]"\n      align: center\n'
                 + (f'      scale: {scale}\n' if scale else '')
                 + f'      layer: 5\n      x: {x}\n      y: {y}\n'
                 + condition('chaoscraft_mode_timer_flash', flash, 6))
    return text


def image(name, picture, x, y, layer, extra=''):
    """x is the left side of the picture: BetterHud starts every picture of a layout at the same place."""
    return f'    {name}:\n      name: {picture}\n      layer: {layer}\n      x: {x}\n      y: {y}\n{extra}'


def write_hud():
    pictures = {'bar': bar(), 'track': track(), 'sun': drawn(LITTLE_SUN, rgb(0xFFFFFF)),
                'heat_frame': heat_frame(), 'heat': heat_fill()}
    for folder in ('assets/daybreak', 'images', 'layouts', 'huds'):
        (HUD / folder).mkdir(parents=True, exist_ok=True)
    for name, picture in pictures.items():
        (HUD / 'assets' / 'daybreak' / f'{name}.png').write_bytes(png(picture))

    def write(path, text):
        (HUD / path).write_text('# Daybreak\'s timer. Made by tools/daybreak/make_daybreak.py.\n\n' + text,
                                encoding='utf-8', newline='\n')

    write('images/daybreak.yml', ''.join(
        f'daybreak_{name}:\n  type: single\n  file: daybreak/{name}.png\n\n'
        for name in ('bar', 'track', 'sun', 'heat_frame'))
        + 'daybreak_heat:\n  type: listener\n  file: daybreak/heat.png\n  split: 50\n  split-type: left\n'
          '  setting:\n    listener:\n      class: placeholder\n'
          '      value: "(number)papi:chaoscraft_daybreak_heat"\n      max: 100\n')

    under = BAR[1] + 1
    suns = ''
    for step in range(STEPS):
        x, y = way(step)
        suns += image(f'sun_{step}', 'daybreak_sun', x - 4, under + y - 4, 3,
                      condition('chaoscraft_daybreak_step', step, 6))
    left, up = HEAT_AT
    write('layouts/daybreak.yml',
          '# The bar while it drops in, moved like the other modes\' bars\n'
          'daybreak_slide_layout:\n  images:\n' + image('bar', 'daybreak_bar', 0, 0, 1)
          + '  texts:\n' + clock(-42, 3, None)
          + '  animations:\n    type: loop\n    duration: 20\n    x-equation: 0\n    y-equation: -35 + (t * 2.5)\n\n'
          '# The bar in its place, with the sun on its way across the sky. Every x counts from the left side of the bar\n'
          'daybreak_layout:\n  images:\n' + image('bar', 'daybreak_bar', 0, 0, 1)
          + image('track', 'daybreak_track', 0, under, 2) + suns
          + '  texts:\n' + clock(38, -5, 2.5) + '\n'
          '# The player\'s own heat. Every x counts from the left side of the screen, and y from the bottom up\n'
          'daybreak_heat_layout:\n  offset: left\n  images:\n'
          + image('heat_frame', 'daybreak_heat_frame', left, up, 2)
          + image('heat', 'daybreak_heat', left + HEAT_LEFT, up + HEAT_TOP, 3,
                  condition('chaoscraft_daybreak_heat', 0, 6, '!=')))

    huds = ''
    corner = '    2:\n      name: daybreak_heat_layout\n      x: 0\n      y: 100\n'
    for name, layout, y, more in (('daybreak_timer', 'daybreak_slide_layout', 0, ''),
                                  ('daybreak_timer_static', 'daybreak_layout', 3, corner)):
        huds += (f'{name}:\n  layouts:\n    1:\n      name: {layout}\n      x: 50\n      y: {y}\n' + more
                 + condition('chaoscraft_mode_timer_active', 'true', 2) + '\n')
    write('huds/daybreak.yml', huds.rstrip('\n') + '\n')
    return pictures


def big(picture, scale, back=(0x3A, 0x4A, 0x66, 255)):
    return [[over(back, pixel) for pixel in line for _ in range(scale)] for line in picture for _ in range(scale)]


def main():
    looks = write_pack()
    pictures = write_hud()
    print(f'pack {PACK.stat().st_size // 1024} KB, HUD in {HUD}')
    if len(sys.argv) < 2:
        return
    folder = Path(sys.argv[1])
    row = blank(SUN * 6, SUN * 2, (0x3A, 0x4A, 0x66, 255))
    for index, name in enumerate(('sun', 'eye_shut', 'eye_narrow', 'eye_half', 'eye_open', 'ash_cloud')):
        for line in (0, 1):
            paste(row, looks[name][min(line * 3, len(looks[name]) - 1)], index * SUN, line * SUN)
    (folder / 'daybreak-suns.png').write_bytes(png(big(row, 4)))
    # The figure from the front and from behind, put together from its skin
    skin = looks['ash_figure'][0]
    figure = blank(40, 34, (0x3A, 0x4A, 0x66, 255))
    for side, x in (('front', 2), ('back', 21)):
        for part, dx, dy in (('head', 4, 0), ('body', 4, 8), ('right_arm', 0, 8), ('left_arm', 12, 8), ('right_leg', 4, 20),
                             ('left_leg', 8, 20)):
            left, top, wide, high = BODY[part][side]
            paste(figure, [line[left:left + wide] for line in skin[top:top + high]], x + dx, 1 + dy)
    (folder / 'daybreak-ash.png').write_bytes(png(big(figure, 12)))
    hud = blank(270, 54, (0x3A, 0x4A, 0x66, 255))
    paste(hud, pictures['bar'], 7, 2)
    under = 2 + BAR[1] + 1
    paste(hud, pictures['track'], 7, under)
    x, y = way(15)
    paste(hud, pictures['sun'], 7 + x - 4, under + y - 4)
    (folder / 'daybreak-hud.png').write_bytes(png(big(hud, 4)))
    # The corner of the screen with little, more and all of the heat
    corner = blank(130, 60, (0x3A, 0x4A, 0x66, 255))
    for line, share in enumerate((0.1, 0.7, 1)):
        left, top = HEAT_AT[0], 20 * (line + 1) + HEAT_AT[1]
        paste(corner, pictures['heat_frame'], left, top)
        paste(corner, [row[:round(HEAT[0] * share)] for row in pictures['heat']], left + HEAT_LEFT, top + HEAT_TOP)
    (folder / 'daybreak-heat.png').write_bytes(png(big(corner, 6)))


main()
