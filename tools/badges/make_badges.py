"""Draws the badge pictures and packs them for the game and the web panel.

    python tools/badges/make_badges.py [folder for a big contact sheet]

Every picture is 16 by 16: a frame (coin, shield or rosette) whose rim shows how rare the badge is,
with a 10 by 10 drawing in it. Each is made once per rarity and once greyed out, so changing a badge
on the panel never needs a new resource pack. Writes:

    src/main/resources/badges/pack.zip     the resource pack: item models and the chat font
    src/main/resources/badges/icons.json   the list of pictures, in the order of the sheet
    src/main/resources/web/badges.png      all of them on one sheet, for the panel
"""
import json
import struct
import sys
import zipfile
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RESOURCES = ROOT / 'src' / 'main' / 'resources'
PACK_FORMAT = 84
FIRST_GLYPH = 0xF4C00

RARITIES = {
    'common': 0xB9C2CB, 'uncommon': 0x4FD06A, 'rare': 0x4DA3FF, 'epic': 0xB866FF, 'legendary': 0xFFB52E,
}
VARIANTS = list(RARITIES) + ['locked']

PALETTE = {
    'k': 0x1B1722, 'w': 0xF7F4EA, 'g': 0xA9B2BC, 'G': 0x646D79, 'r': 0xEA4B41, 'R': 0x9C2230,
    'o': 0xF78D30, 'O': 0xB9541A, 'y': 0xFFDB4D, 'Y': 0xC9962A, 'n': 0x66CC50, 'N': 0x2E7D3B,
    'c': 0x74E3F2, 'C': 0x2F9CC0, 'b': 0x5794FF, 'B': 0x2B4FB5, 'p': 0xB573FF, 'P': 0x6E3AB6,
    'm': 0xFF94CA, 'M': 0xC9508F, 't': 0xC8925E, 'T': 0x7D522E, 'V': 0x3F2069,
}

COIN = '''
.....######.....
...##======##...
..#==------==#..
.#=----------=#.
.#=----------=#.
#=------------=#
#=------------=#
#=------------=#
#=------------=#
#=------------=#
#=------------=#
.#=----------=#.
.#=----------=#.
..#==------==#..
...##======##...
.....######.....
'''
SHIELD = '''
.##############.
#==============#
#=------------=#
#=------------=#
#=------------=#
#=------------=#
#=------------=#
#=------------=#
#=------------=#
#=------------=#
#=------------=#
.#=----------=#.
.#==--------==#.
..##==----==##..
....##====##....
......####......
'''
ROSETTE = '''
...##..##..##...
..#==##==##==#..
.#============#.
#==----------==#
#=------------=#
.#=----------=#.
.#=----------=#.
#=------------=#
#=------------=#
.#=----------=#.
.#=----------=#.
#=------------=#
#==----------==#
.#============#.
..#==##==##==#..
...##..##..##...
'''
FRAMES = {'coin': (COIN, 3, 3), 'shield': (SHIELD, 3, 2), 'rosette': (ROSETTE, 3, 3)}

FLAME = '''
....r.....
...rr..r..
..rro.rr..
..roo.ror.
.rroooorr.
.rooyyoor.
rrooyyyorr
rroywwyorr
.royywyor.
..rooyor..
'''

# id, name on the panel, frame, colour behind it, the item shown to players without the pack, drawing
ICONS = [
    ('tutorial', 'Book', 'coin', 0x2C5A2E, 'BOOK', '''
..........
.www..www.
wwwwkkwwww
wggwkkwggw
wwwwkkwwww
wggwkkwggw
wwwwkkwwww
Twwwkkwwwt
.TTTkkTTT.
..........
'''),
    ('freezing_ice', 'Snowflake', 'coin', 0x1F4F78, 'PACKED_ICE', '''
....cc....
.c..cc..c.
..c.ww.c..
...cwwc...
ccwwwwwwcc
ccwwwwwwcc
...cwwc...
..c.ww.c..
.c..cc..c.
....cc....
'''),
    ('blue_moon', 'Crescent moon', 'coin', 0x16235C, 'LAPIS_LAZULI', '''
...bccw...
..bccw..w.
.bccw.....
.bcw......
.bcw......
.bcww....b
.bccwwwwcb
..bcccccb.
...bbbbb..
..........
'''),
    ('devils_dream', "Devil's eye", 'coin', 0x3B0A14, 'BLAZE_POWDER', '''
R........R
Rr......rR
.RrrrrrrR.
RrroyyorrR
RrrykkyrrR
RrrykkyrrR
RrroyyorrR
.RrrrrrrR.
..RRRRRR..
..........
'''),
    ('corruption', 'Rotten block', 'coin', 0x24123D, 'CRYING_OBSIDIAN', '''
....pp....
..pppppp..
pppnppnppp
PPppppppVV
PPPPppVVVV
PnPPPVVVnV
PPPnPVVnVV
PPnPPVVVVV
..PPPVVV..
....PV....
'''),
    ('doom', 'Flame', 'coin', 0x3A1208, 'MAGMA_BLOCK', FLAME),
    ('chain', 'Chain', 'coin', 0x4A2A12, 'IRON_CHAIN', '''
.wwww.....
wwGGww....
wG..Gw....
wG.gggg...
wwGgGGgg..
.wgG.wGg..
..gGwwGg..
..gg..Gg..
...ggggg..
..........
'''),
    ('seer', 'All-seeing eye', 'coin', 0x0E3D36, 'ENDER_EYE', '''
....n.....
.n..n..n..
..n....n..
...cccc...
.ccwwwwcc.
cwwwCCwwwc
cwwCkkCwwc
cwwwCCwwwc
.ccwwwwcc.
...cccc...
'''),
    ('fluffy', 'Paw', 'coin', 0x6B2450, 'PINK_WOOL', '''
..mm..mm..
..mm..mm..
mm......mm
mm.mmmm.mm
..mmmmmm..
.mwmmmmmm.
.mmmmmmmm.
.mmmMMmmm.
..mM..Mm..
..........
'''),
    ('crown', 'Crown', 'shield', 0x5A1420, 'GOLDEN_HELMET', '''
..........
y...yy...y
yy..yy..yy
ywy.wy.ywy
yyyyyyyyyy
yrryccynny
yyyyyyyyyy
YYYYYYYYYY
.yyyyyyyy.
..........
'''),
    ('ghost', 'Ghost', 'shield', 0x2B2F55, 'PHANTOM_MEMBRANE', '''
...wwww...
..wwwwww..
.wwwwwwww.
.wkkwwkkw.
.wkkwwkkw.
.wwwwwwww.
.wwwkkwwg.
.wwwwwwwg.
.wgwwgwwg.
.g..g..g..
'''),
    ('heart', 'Heart', 'shield', 0x3D0F1F, 'GOLDEN_APPLE', '''
..........
.rrr..rrr.
rwwrrrrrrr
rwrrrrrrrr
rrrrrrrrrR
.rrrrrrrR.
..rrrrrR..
...rrrR...
....rR....
..........
'''),
    ('broken_heart', 'Broken heart', 'shield', 0x4A4F5C, 'POISONOUS_POTATO', '''
..........
.rrr..rrr.
rwwrk.rrrr
rwrk.rrrrr
rrrrk.rrrR
.rrk.rrrR.
..rrk.rR..
...k.rR...
....k.....
..........
'''),
    ('skull', 'Skull', 'shield', 0x2A2D36, 'SKELETON_SKULL', '''
..wwwwww..
.wwwwwwww.
wwwwwwwwww
wkkkwwkkkw
wkrkwwkrkw
wkkkwwkkkg
.wwwkkwwg.
..wwwwwg..
..wkwkwk..
..gkgkgk..
'''),
    ('sword', 'Sword', 'shield', 0x35402B, 'IRON_SWORD', '''
.......ccc
......cwwc
.....cwwc.
....cwwc..
Y..cwwc...
YYcwwc....
.YYwc.....
..YY......
.T.YY.....
T...Y.....
'''),
    ('crossed_swords', 'Crossed swords', 'shield', 0x4A1D14, 'DIAMOND_SWORD', '''
w........w
ww......ww
.wg....gw.
..wg..gw..
...wggw...
...gwwg...
Y.gw..wg.Y
.Yw....wY.
.TY....YT.
T..Y..Y..T
'''),
    ('winged_boot', 'Winged boot', 'shield', 0x234A5E, 'LEATHER_BOOTS', '''
..TTTT....
..tttt.ww.
..ttttwww.
..tttwwww.
..ttttww..
..ttttt...
.tttttttt.
tttttttttt
TTTTTTTTTT
..........
'''),
    ('bolt', 'Lightning', 'shield', 0x3A3466, 'LIGHTNING_ROD', '''
.....yyy..
....yyy...
...yyy....
..yyyyyy..
....yyY...
...yyY....
..yyY.....
..yY......
.yY.......
.y........
'''),
    ('wind', 'Wind', 'shield', 0x1E5560, 'WIND_CHARGE', '''
....www...
......ww..
.wwwwwww..
..........
cccccccc..
.......ccc
..www...cc
....ww.cc.
....ww....
..www.....
'''),
    ('target', 'Target', 'shield', 0x39414D, 'TARGET', '''
..rrrrrr..
.rwwwwwwr.
rwwrrrrwwr
rwrwwwwrwr
rwrwrrwrwr
rwrwrrwrwr
rwrwwwwrwr
rwwrrrrwwr
.rwwwwwwr.
..rrrrrr..
'''),
    ('blue_flame', 'Blue flame', 'shield', 0x101C4A, 'SOUL_LANTERN',
     FLAME.translate(str.maketrans({'r': 'B', 'o': 'b', 'y': 'c'}))),
    ('horned_skull', 'Horned skull', 'shield', 0x33101A, 'WITHER_SKELETON_SKULL', '''
o........o
oO......Oo
.OwwwwwwO.
.wwwwwwww.
.wrrwwrrw.
.wrkwwkrw.
.wwwkkwwg.
..wwwwwg..
..wkwwkw..
..g.gg.g..
'''),
    ('broken_moon', 'Broken moon', 'shield', 0x16235C, 'AMETHYST_SHARD', '''
..cccccc..
.cwwwkwwc.
cwbwkkwwwc
cbbwwkkwbc
cwwwwwkwwc
cwbwwkkwwc
cwwwkkwbbc
cwwwwkwbbc
.cbwwkkwc.
..cccccc..
'''),
    ('blinded_eye', 'Blinded eye', 'shield', 0x0E3D36, 'ENDER_PEARL', '''
........rr
.......rr.
..cccccr..
.cwwwrrwc.
cwwCrrkwwc
cwwkrrCwwc
.cwrrwwwc.
..rccccc..
.rr.......
rr........
'''),
    ('flag', 'Flag', 'shield', 0x2B5C86, 'WHITE_BANNER', '''
..T.......
..Trrrr...
..Trrrrrr.
..Trrwwrrr
..Trrrrrr.
..Trrrr...
..T.......
..T.......
.nTnn.....
nnnnnnnn..
'''),
    ('diamond', 'Diamond', 'shield', 0x1B3F63, 'DIAMOND', '''
..........
..cccccc..
.cwwccccC.
cwwcccccCC
CcccccccCC
.CccccCCC.
..CccCCC..
...CcCC...
....CC....
..........
'''),
    ('star', 'Star', 'shield', 0x3A2A6B, 'NETHER_STAR', '''
....yy....
....yy....
...ywyy...
yyyywyyyyy
.yywyyyyy.
..yyyyyy..
..yyyyyy..
.yyyYYyyy.
.yyY..Yyy.
.Y......Y.
'''),
    ('trophy', 'Trophy', 'shield', 0x1F4A3A, 'GOLD_INGOT', '''
.yyyyyyyy.
yyywyyyYyy
y.ywyyyY.y
y.ywyyyY.y
.yyyyyyyy.
...yyyY...
....yY....
....yY....
...yyyY...
..TTTTTT..
'''),
    ('hourglass', 'Hourglass', 'shield', 0x36495E, 'CLOCK', '''
.tttttttt.
..wyyyyw..
..wyyyyw..
...wyyw...
....wy....
....yw....
...w.yw...
..w.yyyw..
..wyyyyw..
.tttttttt.
'''),
    ('key', 'Key', 'shield', 0x43305C, 'TRIPWIRE_HOOK', '''
..yyyy....
.yy..yY...
.y....Y...
.yy..yY...
..yyyY....
....yY....
....yyyy..
....yY....
....yyy...
....YY....
'''),
    ('question', 'Question mark', 'shield', 0x3D4250, 'GRAY_DYE', '''
...wwww...
..wwwwww..
..ww..ww..
......ww..
.....ww...
....ww....
....ww....
..........
....ww....
....ww....
'''),
    ('shield', 'Shield', 'shield', 0x4B3A1E, 'SHIELD', '''
..........
.gggggggg.
.gwwbbbbg.
.gwbbbbbg.
.gbbyybbg.
.gbbyybBg.
.gbbbbbBg.
..gbbBBg..
...gBBg...
....gg....
'''),
    ('bug', 'Bug', 'shield', 0x5E9A4A, 'SPIDER_EYE', '''
..k....k..
...k..k...
...kkkk...
..rrkkrr..
k.rkkkkr.k
.krrkkrrk.
..rkkkkr..
.krrkkrrk.
k.rkkkkr.k
...rkkr...
'''),
    ('wrench', 'Wrench', 'shield', 0x35506B, 'IRON_PICKAXE', '''
......ww..
.....wg...
.....wg..g
.....wwwwg
....wwwgg.
...wwg....
..wwg.....
.wwg......
wwg.......
.g........
'''),
    ('comet', 'Comet', 'rosette', 0x32101C, 'FIRE_CHARGE', '''
........yo
......yyor
....yyyor.
..wyyyoor.
.gwwyoor..
gwwggor...
gwggGG....
gggGG.....
.GGG......
..........
'''),
    ('explosion', 'Explosion', 'rosette', 0x3A1208, 'TNT_MINECART', '''
r...y....r
.r..yy..r.
..ryooyr..
...owwo..y
yyowwwwoy.
.yowwwwoyy
y..owwo...
..ryooyr..
.r..yy..r.
r....y...r
'''),
    ('full_moon', 'Full moon', 'rosette', 0x16235C, 'BLUE_ICE', '''
..cccccc..
.cwwwwwwc.
cwwbbwwwwc
cwwbbwwbwc
cwwwwwwwwc
cwwwwbbwwc
cwbwwbbwwc
cwwwwwwwwc
.cwwwwwwc.
..cccccc..
'''),
    ('pumpkin', 'Pumpkin', 'rosette', 0x33204A, 'JACK_O_LANTERN', '''
.....NN...
....NN....
.ooOooOoo.
ooyOooOyoo
oyyyooyyyo
oooooooooo
oyoyyyyoyo
ooyyooyyoo
.OoOooOoO.
..........
'''),
    ('bat', 'Bat', 'rosette', 0x8A3E12, 'CARVED_PUMPKIN', '''
..........
...k..k...
k..kkkk..k
kk.krrk.kk
kkkkkkkkkk
kkkkwwkkkk
k.kkkkkk.k
...k..k...
..........
..........
'''),
    ('cake', 'Cake', 'rosette', 0x5B2348, 'CAKE', '''
....oy....
....w.....
.wwwwwwww.
wwrwwrwwrw
wwwwwwwwww
ttwttwttwt
tttttttttt
mmmmmmmmmm
tttttttttt
.TTTTTTTT.
'''),
    ('tnt', 'TNT', 'rosette', 0x2E5C3E, 'TNT', '''
......oy..
.....g....
.rrrgrrrr.
.rrrrrrrr.
.wwwwwwww.
.wkwkwkkw.
.wwwwwwww.
.rrrrrrrr.
.RrRrRrRr.
..........
'''),
    ('firework', 'Fireworks', 'rosette', 0x141A45, 'FIREWORK_ROCKET', '''
....y.....
.m..y..c..
..m.y.c...
...m.c....
yyy.w.yyy.
...c.m....
..c.y.m...
.c..y..m..
....y.....
..........
'''),
    ('snowman', 'Snowman', 'rosette', 0x2F6FA8, 'SNOWBALL', '''
...kkkk...
...krrk...
..kkkkkk..
...wwww...
..wkwwkw..
..wwooow..
..rrrrrr..
.wwwkwwwg.
.wwwwwwwg.
.gwwkwwg..
'''),
    ('tree', 'Decorated tree', 'rosette', 0x5C1A20, 'SPRUCE_SAPLING', '''
....yy....
....nn....
...nnNn...
..nrnnNn..
...nnNn...
..nnnnyN..
.nbnnnnNN.
nnnnrnnnNN
....tT....
....tT....
'''),
    ('gift', 'Gift', 'rosette', 0x1F5136, 'CHEST', '''
..yy..yy..
.y..yy..y.
..yyyyyy..
rrrryyrrrr
rrrryyrrrr
RRRRYYRRRR
rrrryyrrrr
rrrryyrrrr
rrrryyrrrr
RRRRYYRRRR
'''),
    ('egg', 'Painted egg', 'rosette', 0x3F7A4E, 'EGG', '''
....mm....
...mmmm...
..mwmmwm..
..mmmmmm..
.yyyyyyyy.
.ccyccycc.
.cccccccc.
.mmmmmmmm.
..mmmmmm..
...MMMM...
'''),
    ('sun', 'Sun', 'rosette', 0x2F86B8, 'SUNFLOWER', '''
y...yy...y
.y......y.
...yyyy...
..ywyyyo..
y.yyyyyo.y
y.yyyyyo.y
..yyyyoo..
...oooo...
.y......y.
y...yy...y
'''),
    ('leaf', 'Autumn leaf', 'rosette', 0x5B2C14, 'OAK_LEAVES', '''
.......oo.
....ooooo.
...ooooyo.
..oooyyoo.
.oooyoooo.
.ooyoooo..
.oyooooo..
.yooooo...
Tyooo.....
T.........
'''),
    ('clover', 'Clover', 'rosette', 0x1D4A2B, 'LILY_PAD', '''
..nn..nn..
.nnnnnnnn.
.nnNnnNnn.
..nnNNnn..
.nnnNNnnn.
.nnNnnNnn.
.nnn.Nnnn.
..n..N.n..
.....N....
....N.....
'''),
    ('daybreak', 'Sunrise', 'coin', 0x3A2A6B, 'BLAZE_ROD', '''
....yy....
.y......y.
...oooo...
..oyyyyo..
y.oywwyo.y
.oyywwyyo.
.oywwwwyo.
TTTTTTTTTT
.kTTkkTTk.
..kkTTkk..
'''),
    ('blood_night', 'Blood moon', 'coin', 0x2E0508, 'REDSTONE', '''
..RRRRRR..
.RRRRRRRR.
RRkRkkRkRR
RRkkkkkkRR
RkkkkkkkkR
RkrrkkrrkR
.kkrkkrkk.
..kkkkkk..
.kkkkkkkk.
kkkkkkkkkk
'''),
    ('fallen_giant', 'Fallen giant', 'shield', 0x6B1418, 'NETHERITE_SWORD', '''
.k..kk..k.
.kk.kk.kk.
.kkkkkkkk.
krkrkkrkrk
kkrkkkkrkk
krkrkkrkrk
.kkkkkkkk.
..kwkwkw..
...kkkk...
..........
'''),
]


def rows(art, size, name):
    lines = [line for line in art.split('\n') if line]
    if len(lines) != size or any(len(line) != size for line in lines):
        bad = [f'{len(line)}: {line}' for line in lines if len(line) != size]
        raise SystemExit(f'{name} is not {size} by {size}: {len(lines)} rows, {bad}')
    return lines


def rgb(value):
    return value >> 16 & 255, value >> 8 & 255, value & 255


def mix(a, b, share):
    return tuple(round(x + (y - x) * share) for x, y in zip(a, b))


def draw(frame, back, art, variant, name):
    """The picture as rows of (r, g, b, a)."""
    template, left, top = FRAMES[frame]
    shape = rows(template, 16, frame)
    symbol = rows(art, 10, name)
    locked = variant == 'locked'
    rim = rgb(0x6A7079 if locked else RARITIES[variant])
    back = rgb(back)
    white, black = (255, 255, 255), (0, 0, 0)
    picture = [[(0, 0, 0, 0)] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            part = shape[y][x]
            if part == '.':
                continue
            light = (15 - x - y) / 15  # lit from the top left
            if part == '#':
                colour = mix(rim, black, 0.68)
            elif part == '=':
                colour = mix(rim, white, light * 0.5) if light > 0 else mix(rim, black, -light * 0.42)
            else:
                colour = mix(back, white, 0.10 * (1 - y / 15))
                dot = symbol[y - top][x - left] if 0 <= y - top < 10 and 0 <= x - left < 10 else '.'
                under = symbol[y - top - 1][x - left - 1] if 1 <= y - top < 11 and 1 <= x - left < 11 else '.'
                if dot != '.':
                    colour = rgb(PALETTE[dot])
                elif under != '.':
                    colour = mix(colour, black, 0.35)  # a soft shadow lifts the drawing off
                if locked:
                    grey = round(colour[0] * 0.3 + colour[1] * 0.59 + colour[2] * 0.11)
                    colour = mix((grey, grey, grey), (0x2A, 0x2D, 0x33), 0.55)
            picture[y][x] = (*colour, 255)
    return picture


def png(picture):
    height, width = len(picture), len(picture[0])
    raw = b''.join(b'\0' + b''.join(bytes(pixel) for pixel in line) for line in picture)

    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data))
    return (b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', width, height, 8, 6, 0, 0, 0))
            + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))


def sheet(pictures, columns, scale=1, gap=0, back=(0, 0, 0, 0)):
    cell = 16 * scale + gap
    count = -(-len(pictures) // columns)
    canvas = [[back] * (columns * cell + gap) for _ in range(count * cell + gap)]
    for index, picture in enumerate(pictures):
        left, top = gap + index % columns * cell, gap + index // columns * cell
        for y in range(16 * scale):
            for x in range(16 * scale):
                pixel = picture[y // scale][x // scale]
                if pixel[3]:
                    canvas[top + y][left + x] = pixel
    return canvas


def main():
    names = [icon[0] for icon in ICONS]
    if len(set(names)) != len(names):
        raise SystemExit('two pictures share a name')
    pictures = {(icon[0], variant): draw(icon[2], icon[3], icon[5], variant, icon[0])
                for icon in ICONS for variant in VARIANTS}
    together = png(sheet([pictures[name, variant] for name in names for variant in VARIANTS], len(VARIANTS)))

    files = {
        'pack.mcmeta': {'pack': {'description': 'ChaosCraft badges', 'min_format': PACK_FORMAT,
                                 'max_format': 999}},
        'assets/minecraft/font/default.json': {'providers': [{
            'type': 'bitmap', 'file': 'chaoscraft:font/badges.png', 'height': 8, 'ascent': 7,
            'chars': [''.join(chr(FIRST_GLYPH + row * len(VARIANTS) + column) for column in range(len(VARIANTS)))
                      for row in range(len(names))],
        }]},
        'assets/chaoscraft/textures/font/badges.png': together,
    }
    for (name, variant), picture in pictures.items():
        full = f'badge/{name}_{variant}'
        files[f'assets/chaoscraft/items/{full}.json'] = {
            'model': {'type': 'minecraft:model', 'model': f'chaoscraft:item/{full}'}}
        files[f'assets/chaoscraft/models/item/{full}.json'] = {
            'parent': 'minecraft:item/generated', 'textures': {'layer0': f'chaoscraft:item/{full}'}}
        files[f'assets/chaoscraft/textures/item/{full}.png'] = png(picture)

    target = RESOURCES / 'badges'
    target.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(target / 'pack.zip', 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as pack:
        for path in sorted(files):
            content = files[path]
            if not isinstance(content, bytes):
                content = json.dumps(content, separators=(',', ':')).encode()
            # The same drawing always gives the same file, so players only download real changes
            entry = zipfile.ZipInfo(path, (2026, 1, 1, 0, 0, 0))
            entry.compress_type = zipfile.ZIP_DEFLATED
            pack.writestr(entry, content)
    listing = [{'id': icon[0], 'name': icon[1], 'item': icon[4]} for icon in ICONS]
    (target / 'icons.json').write_text(
        '[\n' + ',\n'.join('  ' + json.dumps(entry) for entry in listing) + '\n]\n', encoding='utf-8', newline='\n')
    (RESOURCES / 'web' / 'badges.png').write_bytes(together)
    print(f"{len(names)} pictures, pack {(target / 'pack.zip').stat().st_size // 1024} KB")

    if len(sys.argv) > 1:
        mixed = [pictures[name, VARIANTS[index % 5]] for index, name in enumerate(names)]
        mixed += [pictures['blue_moon', variant] for variant in VARIANTS]
        (Path(sys.argv[1]) / 'badges-big.png').write_bytes(
            png(sheet(mixed, 11, 7, 10, (0x23, 0x25, 0x2D, 255))))


main()
