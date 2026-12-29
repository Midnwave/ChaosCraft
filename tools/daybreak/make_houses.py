"""Builds the houses of /cc modes daybreak house and writes them down block by block.

    python tools/daybreak/make_houses.py [folder for pictures to look at]

Writes src/main/resources/daybreak/houses/<name>.txt. x goes to the east, y up and z to the south. The sun
crosses from east to west and never shines from the south or north, so every house has its door in the south
and is thick in the east, in the west and on top. Layers of different kinds last longer than the same one
again (see SunBlocks), and the innermost layer is the one players repair from inside.
"""
import random
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / 'src' / 'main' / 'resources' / 'daybreak' / 'houses'
AIR = 'air'
SIDES = {'east': (1, 0), 'west': (-1, 0), 'south': (0, 1), 'north': (0, -1)}
BACK = {'east': 'west', 'west': 'east', 'south': 'north', 'north': 'south'}
LEFT = {'north': 'west', 'west': 'south', 'south': 'east', 'east': 'north'}


class House:
    """Blocks by place. y 0 is the ground a player stands on, so their feet are at y 1."""

    def __init__(self, name, title, about, start, spare):
        self.name, self.title, self.about, self.start, self.spare = name, title, about, start, spare
        self.blocks = {}

    def put(self, x, y, z, block):
        self.blocks[x, y, z] = block

    def box(self, xs, ys, zs, block):
        for x in range(xs[0], xs[1] + 1):
            for y in range(ys[0], ys[1] + 1):
                for z in range(zs[0], zs[1] + 1):
                    self.put(x, y, z, block(x, y, z) if callable(block) else block)

    def solid(self, x, y, z):
        return self.blocks.get((x, y, z), AIR) != AIR

    def mass(self, shape, rooms, layers):
        """Fills a shape with layers around its rooms: the first one is what players see from inside."""
        for x, y, z in shape:
            away = min(max(a - x, x - b, c - y, y - d, e - z, z - f, 0) for (a, b), (c, d), (e, f) in rooms)
            self.put(x, y, z, AIR if away == 0 else layers[min(away, len(layers)) - 1])

    def clad(self, shape, skin, stairs=None, hip=True):
        """
        Gives the outside of a shape another block, and stairs on its steps so that they become a slope.
        With hip the slope goes around the corners, without it the south and the north are straight walls.
        """
        shape = set(shape)
        for x, y, z in shape:
            if not self.solid(x, y, z):
                continue
            open_sides = [side for side, (dx, dz) in SIDES.items() if (x + dx, y, z + dz) not in shape]
            top = (x, y + 1, z) not in shape
            if not open_sides and not top:
                continue
            if not hip:
                open_sides = [side for side in open_sides if side in ('east', 'west')]
            if stairs and top and len(open_sides) == 1 and y > 1:
                self.put(x, y, z, f'{stairs}[facing={BACK[open_sides[0]]},half=bottom]')
            elif stairs and top and len(open_sides) == 2 and y > 1 and BACK[open_sides[0]] != open_sides[1]:
                one, two = (BACK[side] for side in open_sides)
                facing = one if LEFT[one] == two else two
                self.put(x, y, z, f'{stairs}[facing={facing},half=bottom,shape=outer_left]')
            else:
                self.put(x, y, z, skin(x, y, z))

    def iron_door(self, x, y, z):
        """A door in the south wall, with a button on each side of that wall."""
        for up, half in enumerate(('lower', 'upper')):
            self.put(x, y + up, z, f'iron_door[facing=north,half={half},hinge=left]')
        self.put(x + 1, y + 1, z - 1, 'stone_button[face=wall,facing=north]')
        self.put(x + 1, y + 1, z + 1, 'stone_button[face=wall,facing=south]')

    def way_out(self, z, y=1):
        """Clears some land before the door, so that it opens also in the side of a hill."""
        for x in (-1, 0, 1):
            for up in range(3):
                for out in range(3):
                    self.blocks.setdefault((x, y + up, z + out), AIR)

    def write(self):
        places = [place for place in self.blocks]
        low = [min(p[i] for p in places) for i in range(3)]
        high = [max(p[i] for p in places) for i in range(3)]
        letters = 'abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789'
        kinds = sorted({block for block in self.blocks.values() if block != AIR})
        key = dict(zip(kinds, letters, strict=False))
        assert len(key) == len(kinds), 'too many kinds of blocks'
        key[AIR] = '.'
        lines = [f'title {self.title}', f'about {self.about}',
                 'start ' + ' '.join(str(self.start[i] - low[i]) for i in range(3)), f'ground {-low[1]}',
                 f'spare {self.spare}', '']
        lines += [f'{key[kind]} {kind}' for kind in kinds]
        for y in range(low[1], high[1] + 1):
            lines += ['', f'layer {y}']
            for z in range(low[2], high[2] + 1):
                lines.append(''.join(key.get(self.blocks.get((x, y, z)), '~') for x in range(low[0], high[0] + 1)))
        OUT.mkdir(parents=True, exist_ok=True)
        (OUT / f'{self.name}.txt').write_text('\n'.join(lines) + '\n', encoding='utf-8', newline='\n')
        size = 'x'.join(str(high[i] - low[i] + 1) for i in (0, 2, 1))
        count = sum(block != AIR for block in self.blocks.values())
        print(f'{self.name:10} {size:10} {count} blocks')


def pick(x, y, z, *choices):
    """One of the choices, always the same one at the same place."""
    return random.Random(x * 73856093 ^ y * 19349663 ^ z * 83492791).choice(choices)


def ends(width, z, deep):
    return range(-width, width + 1) if abs(z) <= deep else ()


# ---- The houses ----

def bunker():
    """Low, thick and round: nothing but layers around one small room."""
    house = House('bunker', 'The Bunker', 'One small room under the thickest roof of all.', (0, 1, 0), 'obsidian')
    wide = {**dict.fromkeys(range(0, 5), 10), 5: 9, 6: 9, 7: 8, 8: 7, 9: 6, 10: 5, 11: 3}
    deep = {**dict.fromkeys(range(0, 6), 5), 6: 5, 7: 4, 8: 4, 9: 3, 10: 3, 11: 2}
    shape = {(x, y, z) for y in wide for z in range(-6, 7) for x in ends(wide[y], z, deep[y])}
    room = ((-2, 2), (1, 3), (-2, 2))
    house.mass(shape, [room], ['obsidian', 'bricks', 'nether_bricks', 'end_stone', 'deepslate_bricks', 'obsidian',
                               'stone_bricks', 'smooth_stone'])
    house.box((-10, 10), (0, 0), (-5, 5), 'polished_blackstone_bricks')
    house.box((-2, 2), (0, 0), (-2, 2), lambda x, y, z: 'polished_deepslate' if abs(x) == 2 or abs(z) == 2 else 'smooth_stone')
    house.clad(shape, lambda x, y, z: 'polished_tuff' if y < 2 or y == 4 and abs(z) == 5 else
               pick(x, y, z, 'deepslate_tiles', 'deepslate_tiles', 'deepslate_bricks', 'cracked_deepslate_tiles'),
               'deepslate_tile_stairs')
    # Buttresses with lights between them, vents on the roof
    for z, facing in ((6, 'north'), (-6, 'south')):
        for x in (-10, -6, 6, 10):
            house.box((x, x), (0, 3), (z, z), 'tuff_bricks')
            house.put(x, 4, z, f'tuff_brick_stairs[facing={facing},half=bottom]')
        for x in (-8, 8):
            house.put(x, 3, z, f'soul_wall_torch[facing={BACK[facing]}]')
    for x in (-2, 2):
        house.put(x, 12, 0, 'polished_tuff_wall')
        house.put(x, 13, 0, 'soul_lantern[hanging=false]')
    house.box((-1, 1), (12, 12), (0, 0), 'tuff_brick_slab[type=bottom]')
    # A porch cut into the front
    house.box((-1, 1), (1, 3), (4, 5), AIR)
    house.box((-1, 1), (1, 3), (3, 3), 'deepslate_bricks')
    for x in (-2, 2):
        house.box((x, x), (0, 4), (6, 6), 'tuff_bricks')
        house.put(x, 3, 7, 'soul_wall_torch[facing=south]')
    house.box((-1, 1), (0, 0), (6, 6), 'polished_tuff')
    house.box((-2, 2), (4, 4), (6, 6), 'chiseled_tuff_bricks')
    for x in range(-2, 3):
        house.put(x, 5, 6, 'tuff_brick_stairs[facing=north,half=bottom]')
    house.iron_door(0, 1, 3)
    house.way_out(7)
    inside(house, room, 'gray_carpet')
    return house


def pyramid():
    """A mountain of stone in five steps, with a chamber sunk into its foot. Its sides are steep, as a slope is thin
    when the sun stands right over it."""
    house = House('pyramid', 'The Sun Pyramid', 'A burial chamber deep under a mountain of stone, with a long way in.', (0, -1, 0), 'obsidian')
    tall = 14
    wide = {-2: 9, -1: 9, 0: 13, **dict.fromkeys((1, 2, 3), 13), **dict.fromkeys((4, 5, 6), 11), **dict.fromkeys((7, 8, 9), 9),
            **dict.fromkeys((10, 11, 12), 7), 13: 4, 14: 2}
    shape = {(x, y, z) for y in wide for x in range(-13, 14) for z in range(-13, 14) if max(abs(x), abs(z)) <= wide[y]}
    room = ((-2, 2), (-1, 1), (-2, 2))
    house.mass(shape, [room], ['obsidian', 'bricks', 'nether_bricks', 'end_stone', 'crying_obsidian', 'deepslate_bricks',
                               'polished_blackstone_bricks', 'stone_bricks', 'smooth_stone', 'gray_concrete', 'polished_granite',
                               'polished_diorite'])
    house.box((-2, 2), (-2, -2), (-2, 2), lambda x, y, z: 'chiseled_sandstone' if x == z == 0 else 'cut_sandstone')
    # Each step has a red edge, and a slope of stairs on top of it
    edges = (3, 6, 9, 12)
    house.clad(shape, lambda x, y, z: 'cut_red_sandstone' if y in edges else
               pick(x, y, z, 'cut_sandstone', 'cut_sandstone', 'smooth_sandstone'), 'red_sandstone_stairs')
    house.box((-1, 1), (tall, tall), (-1, 1), 'ochre_froglight')
    for x in (-4, 4):
        for z in (-4, 4):
            house.put(x, 14, z, 'sandstone_wall')
            house.put(x, 15, z, 'lantern[hanging=false]')

    # The gate
    house.box((-2, 2), (1, 4), (12, 13), 'cut_sandstone')
    house.box((-2, 2), (4, 4), (12, 13), 'chiseled_red_sandstone')
    house.box((-1, 1), (1, 3), (11, 14), AIR)
    house.box((-1, 1), (1, 3), (10, 10), 'cut_sandstone')
    # The way in goes down two steps into the chamber
    house.box((0, 0), (1, 2), (7, 9), AIR)
    house.box((0, 0), (1, 3), (6, 6), AIR)
    house.box((0, 0), (0, 2), (5, 5), AIR)
    house.box((0, 0), (-1, 1), (3, 4), AIR)
    house.put(0, 0, 6, 'sandstone_stairs[facing=south,half=bottom]')
    house.put(0, -1, 5, 'sandstone_stairs[facing=south,half=bottom]')
    for z in range(3, 6):
        house.put(0, -2, z, 'cut_sandstone')
    house.iron_door(0, 1, 10)
    for x in (-2, 2):
        house.put(x, 3, 14, 'wall_torch[facing=south]')
        house.put(x, 5, 13, 'sandstone_wall')
    house.way_out(14)
    inside(house, room, 'orange_carpet')
    return house

def keep():
    """Three rooms on top of each other. When the sun is through the roof there is still the floor below."""
    house = House('keep', 'The Keep', 'A tower with three floors. When one is lost, climb down to the next.', (0, 1, 0), 'obsidian')
    rooms = [((-2, 2), (y, y + 2), (-2, 2)) for y in (1, 7, 13)]
    shape = {(x, y, z) for y in range(0, 21) for x in range(-8, 9) for z in range(-4, 5) if abs(x) < 8 or abs(z) < 4 or y in (0, 20)}
    house.mass(shape, rooms, ['obsidian', 'bricks', 'nether_bricks', 'end_stone', 'deepslate_bricks', 'polished_andesite'])
    for y in (4, 5, 6, 10, 11, 12):
        house.box((-2, 2), (y, y), (-2, 2), 'spruce_planks' if y in (6, 12) else 'bricks' if y in (5, 11) else 'obsidian')
    house.box((-2, 2), (0, 0), (-2, 2), 'polished_andesite')
    house.clad(shape, lambda x, y, z: 'polished_andesite' if abs(x) >= 7 and abs(z) >= 3 or y in (1, 18, 20) else
               pick(x, y, z, 'stone_bricks', 'stone_bricks', 'stone_bricks', 'mossy_stone_bricks', 'cracked_stone_bricks'))
    # Battlements
    for x in range(-8, 9):
        for z in range(-4, 5):
            if abs(x) == 8 or abs(z) == 4:
                house.put(x, 21, z, 'stone_bricks')
                if (x + z) % 2 == 0:
                    house.put(x, 22, z, 'stone_brick_wall')
    # A ladder in the north wall goes all the way up, where it leaves no hole for the sun over the rooms
    for y in range(1, 16):
        house.put(2, y, -3, 'ladder[facing=south]')
    house.box((-1, 1), (1, 3), (3, 3), 'stone_bricks')
    house.box((-1, 1), (1, 3), (4, 4), AIR)
    house.iron_door(0, 1, 3)
    for y in (8, 14):
        for x in (-1, 1):
            house.box((x, x), (y, y + 1), (3, 3), AIR)
            house.box((x, x), (y, y + 1), (4, 4), 'glass_pane[east=true,west=true]')
    for x in (-2, 2):
        house.put(x, 4, 5, 'lantern[hanging=false]')
        house.put(x, 3, 5, 'stone_brick_wall')
        house.box((x, x), (1, 2), (5, 5), 'stone_brick_wall')
    house.way_out(5)
    for y, carpet in ((1, 'red_carpet'), (7, 'red_carpet'), (13, 'red_carpet')):
        inside(house, ((-2, 1), (y, y + 2), (-2, 2)), carpet)
    return house


def longhouse():
    """One long hall from north to south. The sun has to burn through each stretch of its roof anew."""
    house = House('longhouse', 'The Longhouse', 'A long hall. Walk on when the roof over you gives way: each stretch has its own.',
                  (0, 1, 6), 'obsidian')
    wide = {**dict.fromkeys(range(0, 7), 9), 7: 10, **{y: 17 - y for y in range(8, 17)}}
    shape = {(x, y, z) for y in wide for z in range(-12, 13) for x in range(-wide[y], wide[y] + 1)}
    room = ((-2, 2), (1, 3), (-10, 10))
    house.mass(shape, [room], ['obsidian', 'bricks', 'nether_bricks', 'end_stone', 'crying_obsidian', 'deepslate_bricks',
                               'polished_blackstone_bricks', 'stone_bricks', 'smooth_stone', 'gray_concrete', 'polished_granite',
                               'polished_diorite'])
    house.box((-2, 2), (0, 0), (-10, 10), lambda x, y, z: 'dark_oak_planks' if abs(x) < 2 else 'polished_andesite')

    def skin(x, y, z):
        if y <= 6:
            if y < 2 or abs(z) == 12 and abs(x) in (5, 9) or abs(z) < 12 and z % 6 == 0:
                return 'polished_blackstone'
            return pick(x, y, z, 'stone_bricks', 'stone_bricks', 'mossy_stone_bricks')
        if abs(z) == 12:
            return 'white_terracotta' if abs(x) % 3 else 'polished_blackstone'
        return 'deepslate_tiles'
    house.clad(shape, skin, 'deepslate_tile_stairs', hip=False)
    for z in range(-12, 13):
        house.put(0, 17, z, 'deepslate_tile_wall' if z % 4 else 'polished_blackstone')
        house.box((-1, 1), (16, 16), (z, z), 'deepslate_tiles')
    # Dragon heads belong on a longhouse, and horns are the next best thing
    for z, facing in ((13, 'north'), (-13, 'south')):
        house.put(0, 17, z, 'polished_blackstone')
        house.put(0, 18, z, f'polished_blackstone_stairs[facing={facing},half=bottom]')
        house.put(0, 16, z, f'polished_blackstone_stairs[facing={facing},half=top]')
    house.box((-1, 1), (1, 3), (12, 12), AIR)
    house.box((-1, 1), (1, 3), (11, 11), 'stone_bricks')
    house.iron_door(0, 1, 11)
    for x in (-2, 2):
        house.put(x, 3, 13, 'wall_torch[facing=south]')
    for z in (-8, -2, 4):
        house.put(0, 3, z, 'lantern[hanging=true]')
        for x in (-2, 2):
            house.put(x, 1, z, f'dark_oak_stairs[facing={"west" if x < 0 else "east"},half=bottom]')
            house.put(x, 1, z + 1, f'dark_oak_stairs[facing={"west" if x < 0 else "east"},half=bottom]')
    house.way_out(13)
    inside(house, room, 'brown_carpet')
    return house


def cottage():
    """A little brick house on a stone foot, and under its floor a sunken room that the sun reaches last."""
    house = House('cottage', 'The Cottage', 'A cosy house on top, and a safe room under its floor.', (0, -1, 0), 'obsidian')
    room, upstairs = ((-2, 2), (-1, 1), (-2, 2)), ((-4, 4), (7, 9), (-3, 3))
    foot = {(x, y, z) for y in range(-2, 7) for x in range(-9, 10) for z in range(-5, 6)
            if abs(x) <= (9 if y < 4 else 8 if y < 6 else 7)}
    house.mass(foot, [room], ['obsidian', 'bricks', 'nether_bricks', 'end_stone', 'deepslate_bricks', 'stone_bricks', 'smooth_stone'])
    house.clad(foot, lambda x, y, z: pick(x, y, z, 'cobblestone', 'stone_bricks', 'mossy_cobblestone', 'stone_bricks'), 'stone_brick_stairs', hip=False)
    house.box((-2, 2), (-2, -2), (-2, 2), 'polished_andesite')
    house.box((-6, 6), (6, 6), (-5, 5), 'spruce_planks')
    # The house itself
    for y in range(7, 11):
        for x in range(-6, 7):
            for z in range(-4, 5):
                if abs(x) < 5 and abs(z) < 4:
                    house.put(x, y, z, AIR)
                elif abs(x) == 6 and abs(z) == 4:
                    house.put(x, y, z, 'dark_oak_log')
                else:
                    house.put(x, y, z, 'bricks' if y == 7 or abs(x) == 5 else 'white_terracotta')
    for x in (-3, 3):
        for side, z in (('south', 4), ('north', -4)):
            house.box((x - 1, x + 1), (8, 9), (z, z), 'glass_pane[east=true,west=true]')
    # A steep roof from north to south, with its gables in the east and west
    for up in range(0, 7):
        y, deep = 10 + up, 6 - up
        for x in range(-7, 8):
            for z in range(-deep, deep + 1):
                if abs(z) == deep and deep:
                    house.put(x, y, z, f'nether_brick_stairs[facing={"north" if z > 0 else "south"},half=bottom]')
                elif abs(z) >= deep - 1:
                    house.put(x, y, z, 'nether_bricks')
                elif abs(x) in (5, 6) and up:
                    house.put(x, y, z, 'dark_oak_planks' if abs(x) == 6 else 'bricks')
                elif abs(x) < 5:
                    # The attic is full: it is one more roof for the room below
                    house.put(x, y, z, ('dark_oak_planks', 'crying_obsidian', 'polished_blackstone_bricks', 'smooth_stone', 'gray_concrete')[up])
    # The chimney
    house.box((4, 4), (13, 18), (2, 2), 'bricks')
    house.put(4, 19, 2, 'brick_wall')
    # Steps up to the door
    house.box((-1, 1), (1, 6), (5, 5), 'stone_bricks')
    for step in range(6):
        for x in (-1, 0, 1):
            house.put(x, 6 - step, 6 + step, 'stone_brick_stairs[facing=north,half=bottom]')
            for y in range(1, 6 - step):
                house.put(x, y, 6 + step, 'cobblestone')
        for y in range(7 - step, 10 - step):
            for x in (-1, 0, 1):
                house.put(x, y, 6 + step, AIR)
    house.box((-1, 1), (7, 9), (5, 5), AIR)
    for up, half in enumerate(('lower', 'upper')):
        house.put(0, 7 + up, 4, f'dark_oak_door[facing=north,half={half},hinge=left]')
    for x in (-1, 1):
        house.put(x, 9, 5, 'wall_torch[facing=south]')
    # A ladder down into the safe room, in its north wall and under a hatch
    for y in range(-1, 6):
        house.put(2, y, -3, 'ladder[facing=south]')
    house.put(2, 6, -3, 'spruce_trapdoor[facing=south,half=top,open=false]')
    house.put(-4, 7, -3, 'bookshelf')
    house.put(-4, 8, -3, 'bookshelf')
    house.put(-4, 7, -2, 'crafting_table')
    house.put(4, 7, 3, 'flower_pot')
    house.put(-4, 7, 3, 'dark_oak_stairs[facing=west,half=bottom]')
    house.box((-1, 1), (7, 7), (-1, 1), 'white_carpet')
    house.put(0, 9, 0, 'lantern[hanging=true]')
    house.way_out(12)
    inside(house, ((-2, 1), (-1, 1), (-2, 2)), 'light_blue_carpet')
    return house


def citadel():
    """The strong one, about three times as strong as the others: two rooms on top of each other inside thirteen layers,
    three of them of a block that nobody can take home. HousePlanTest says how it does; with a stronger core or more
    layers the sun never gets in, and that would be a sure win."""
    house = House('citadel', 'The Citadel', 'Three times as strong as any other house, but the sun gets stronger the longer you stay '
                  'in one place. Leave it now and then.', (0, 1, 0), 'obsidian')
    tall = 23
    wide = {y: min(15, 31 - y) for y in range(0, tall + 1)}
    shape = {(x, y, z) for y in wide for x in range(-wide[y], wide[y] + 1) for z in range(-7, 8) if abs(z) <= 7 - max(0, y - 19) // 2}
    rooms = [((-2, 2), (y, y + 2), (-2, 2)) for y in (1, 8)]
    house.mass(shape, rooms, ['obsidian', 'reinforced_deepslate', 'bricks', 'tinted_glass', 'reinforced_deepslate', 'nether_bricks',
                              'obsidian', 'end_stone', 'reinforced_deepslate', 'polished_blackstone_bricks', 'stone_bricks',
                              'tinted_glass', 'gray_concrete'])
    for y in (0, 7):
        house.box((-2, 2), (y, y), (-2, 2), lambda x, y, z: 'chiseled_deepslate' if x == z == 0 else 'polished_deepslate')

    # Dark stone with a green copper band on each step
    bands = (6, 12, 17, 20, tall)
    house.clad(shape, lambda x, y, z: 'waxed_oxidized_cut_copper' if y in bands else 'polished_blackstone_bricks' if y < 2 else
               pick(x, y, z, 'deepslate_tiles', 'deepslate_tiles', 'deepslate_bricks', 'cracked_deepslate_tiles'), 'deepslate_tile_stairs')
    # Pillars along the front and the back, and a tower on each corner
    for z, side, facing in ((8, 1, 'north'), (-8, -1, 'south')):
        for x in (-10, -6, 6, 10):
            house.box((x, x), (0, 10), (z, z), 'polished_blackstone_bricks')
            house.put(x, 11, z, f'deepslate_tile_stairs[facing={facing},half=bottom]')
            house.put(x, 7, z + side, f'soul_wall_torch[facing={BACK[facing]}]')
        for x in (-14, 14):
            house.box((x - 1, x + 1), (0, 16), (z - 1, z + 1), lambda x, y, z: 'waxed_oxidized_cut_copper' if y in bands else
                      pick(x, y, z, 'deepslate_bricks', 'deepslate_bricks', 'cracked_deepslate_bricks'))
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    if dx or dz:
                        house.put(x + dx, 17, z + dz, 'deepslate_brick_wall' if dx and dz else 'deepslate_brick_slab[type=bottom]')
            house.put(x, 17, z, 'polished_blackstone_bricks')
            house.put(x, 18, z, 'soul_lantern[hanging=false]')
    # The crown
    for x in range(-8, 9):
        for z in range(-5, 6):
            if (abs(x) == 8 or abs(z) == 5) and (x + z) % 2 == 1:
                house.put(x, tall + 1, z, 'deepslate_brick_wall')
    for x in (-5, 5):
        house.put(x, tall + 1, 0, 'polished_blackstone_bricks')
        house.put(x, tall + 2, 0, 'soul_lantern[hanging=false]')

    # The gate, at the end of a deep porch
    house.box((-3, 3), (0, 5), (8, 8), 'polished_blackstone_bricks')
    house.box((-3, 3), (6, 6), (8, 8), 'deepslate_tile_stairs[facing=north,half=bottom]')
    house.box((-1, 1), (1, 3), (4, 8), AIR)
    house.box((-1, 1), (1, 3), (3, 3), 'reinforced_deepslate')
    house.box((-1, 1), (4, 4), (8, 8), 'waxed_oxidized_cut_copper')
    house.box((-1, 1), (0, 0), (3, 8), 'polished_deepslate')
    for x in (-2, 2):
        house.put(x, 3, 9, 'soul_wall_torch[facing=south]')
    house.iron_door(0, 1, 3)
    # Dark windows upstairs, which no light comes through, and the ladder between the rooms
    for x in (-1, 1):
        house.box((x, x), (9, 10), (3, 7), 'tinted_glass')
    for y in range(1, 10):
        house.put(2, y, -3, 'ladder[facing=south]')
    house.way_out(9)
    for y in (1, 8):
        inside(house, ((-2, 1), (y, y + 2), (-2, 2)), 'cyan_carpet')
    return house


def inside(house, room, carpet):
    """Light in the north wall, where the sun never comes, and something soft to stand on."""
    (left, right), (low, high), (north, south) = room
    middle = (left + right) // 2
    for z in range(north, south + 1):
        for x in range(left, right + 1):
            if (abs(x - middle) <= 1 and abs(z - (north + south) // 2) <= max(1, (south - north) // 2 - 1)
                    and house.blocks.get((x, low, z), AIR) == AIR):
                house.put(x, low, z, carpet)
    for x in (left, right):
        house.put(x, low + 1, north - 1, 'sea_lantern')
        house.put(x, low + 1, south + 1, 'sea_lantern')


# ---- Pictures ----

COLOURS = {
    'crying_obsidian': 0x2A0A4A,
    'obsidian': 0x1B1429, 'bricks': 0x966153, 'nether_bricks': 0x3A1C22, 'end_stone': 0xDBDE9E, 'deepslate_bricks': 0x464647,
    'stone_bricks': 0x7A797A, 'mossy_stone_bricks': 0x737969, 'cracked_stone_bricks': 0x767576, 'smooth_stone': 0x9E9E9E,
    'polished_blackstone_bricks': 0x302B32, 'polished_blackstone': 0x353139, 'polished_deepslate': 0x484849,
    'deepslate_tiles': 0x363637, 'cracked_deepslate_tiles': 0x343434, 'chiseled_deepslate': 0x363636, 'white_terracotta': 0xD1B2A1,
    'sandstone': 0xD8CB9B, 'cut_sandstone': 0xD9CE9F, 'chiseled_sandstone': 0xD8CB9A, 'cut_red_sandstone': 0xBD651F,
    'red_sandstone': 0xBA631D, 'chiseled_red_sandstone': 0xB7601B, 'ochre_froglight': 0xFAF5CE, 'polished_andesite': 0x848784,
    'spruce_planks': 0x735531, 'dark_oak_planks': 0x432B14, 'dark_oak_log': 0x3C2F1A, 'cobblestone': 0x807F80,
    'mossy_cobblestone': 0x6E765F, 'glass_pane': 0xB8DCE4, 'sea_lantern': 0xACC8BE, 'lantern': 0xE8A24A, 'iron_door': 0xC4C4C4,
    'dark_oak_door': 0x4A3018, 'bookshelf': 0x75603E, 'ladder': 0x7C6236, 'crafting_table': 0x7A4B2B, 'wall_torch': 0xFFC94A,
    'soul_wall_torch': 0x5BD6E0, 'red_carpet': 0xA12723, 'gray_carpet': 0x3F4448, 'orange_carpet': 0xF07613,
    'brown_carpet': 0x724829, 'light_blue_carpet': 0x3AAFD9, 'white_carpet': 0xE9ECEC, 'flower_pot': 0x7C4536,
    'stone_button': 0x7D7D7D, 'polished_tuff': 0x626864, 'tuff_bricks': 0x62675F, 'chiseled_tuff_bricks': 0x636860,
    'soul_lantern': 0x5BD6E0, 'gray_concrete': 0x373A3E, 'polished_granite': 0x9A6A59, 'polished_diorite': 0xC0C1C2,
    'smooth_sandstone': 0xDFD6AA, 'reinforced_deepslate': 0x666D65, 'tinted_glass': 0x2C262F, 'waxed_oxidized_cut_copper': 0x509A7E,
    'cracked_deepslate_bricks': 0x404041, 'cyan_carpet': 0x158A91,
}
THIN = ('wall', 'torch', 'button', 'lantern', 'ladder', 'pot')


def colour(kind):
    for name, base in (('_stairs', ''), ('_wall', ''), ('_slab', ''), ('_trapdoor', '_planks')):
        if kind.endswith(name) and kind not in COLOURS:
            kind = kind.removesuffix(name) + base
            for ending in ('', 's', '_bricks', '_planks'):
                if kind + ending in COLOURS:
                    return COLOURS[kind + ending]
    return COLOURS.get(kind, 0xFF00FF)


def boxes(block):
    """What a block roughly looks like: boxes from corner to corner."""
    kind, _, more = block.partition('[')
    if kind.endswith('_stairs'):
        facing = more.split('facing=')[1].split(',')[0].rstrip(']')
        flip = 'half=top' in more
        dx, dz = SIDES[facing]
        half = (0.5 if dx > 0 else 0, 0.5 if dz > 0 else 0, 0.5 if dx < 0 else 1, 0.5 if dz < 0 else 1)
        if 'outer_left' in more:
            ex, ez = SIDES[LEFT[facing]]
            half = (max(half[0], 0.5 if ex > 0 else 0), max(half[1], 0.5 if ez > 0 else 0),
                    min(half[2], 0.5 if ex < 0 else 1), min(half[3], 0.5 if ez < 0 else 1))
        slab, step = ((0, 0.5, 0, 1, 1, 1), 0) if flip else ((0, 0, 0, 1, 0.5, 1), 0.5)
        return [slab, (half[0], step, half[1], half[2], step + 0.5, half[3])]
    if kind.endswith('carpet'):
        return [(0, 0, 0, 1, 0.08, 1)]
    if kind.endswith('_slab'):
        return [(0, 0, 0, 1, 0.5, 1)]
    if kind == 'glass_pane':
        return [(0, 0, 0.44, 1, 1, 0.56)]
    if kind.endswith('door') and 'trap' not in kind:
        return [(0, 0, 0.81, 1, 1, 1)]
    if kind.endswith('trapdoor'):
        return [(0, 0.81, 0, 1, 1, 1)]
    if any(word in kind for word in THIN) and kind != 'sea_lantern':
        return [(0.3, 0, 0.3, 0.7, 0.9, 0.7)]
    return [(0, 0, 0, 1, 1, 1)]


def picture(house, path, cut=None, size=14):
    """From the south east and above. With {@code cut} everything south of that z is left out."""
    from PIL import Image, ImageDraw
    shown = {p: b for p, b in house.blocks.items() if b != AIR and (cut is None or p[2] <= cut)}
    flat = lambda x, y, z: ((x - z) * size, (x + z) * size * 0.5 - y * size * 1.1)
    corners = [flat(x + a, y + b, z + c) for x, y, z in shown for a in (0, 1) for b in (0, 1) for c in (0, 1)]
    left, top = min(c[0] for c in corners) - 10, min(c[1] for c in corners) - 10
    image = Image.new('RGB', (int(max(c[0] for c in corners) - left + 10), int(max(c[1] for c in corners) - top + 10)), (0x8F, 0xB6, 0xE0))
    pen = ImageDraw.Draw(image)

    def side(points, base, light):
        rgb = tuple(min(255, int((base >> shift & 255) * light)) for shift in (16, 8, 0))
        dark = tuple(int(part * 0.86) for part in rgb)
        pen.polygon([(px - left, py - top) for px, py in (flat(*point) for point in points)], fill=rgb, outline=dark)
    for (x, y, z), block in sorted(shown.items(), key=lambda entry: (entry[0][1], entry[0][0] + entry[0][2])):
        base = colour(block.partition('[')[0])
        full = lambda place: shown.get(place) and boxes(shown[place]) == [(0, 0, 0, 1, 1, 1)]
        if full((x + 1, y, z)) and full((x, y + 1, z)) and full((x, y, z + 1)):
            continue
        for a, b, c, d, e, f in boxes(block):
            x0, y0, z0, x1, y1, z1 = x + a, y + b, z + c, x + d, y + e, z + f
            side([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], base, 1.12)
            side([(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)], base, 0.9)
            side([(x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0)], base, 0.7)
    image.save(path)


def main():
    houses = [bunker(), pyramid(), keep(), longhouse(), cottage(), citadel()]
    for house in houses:
        house.write()
        if len(sys.argv) > 1:
            picture(house, Path(sys.argv[1]) / f'house-{house.name}.png')
            picture(house, Path(sys.argv[1]) / f'house-{house.name}-cut.png', cut=0)


main()
