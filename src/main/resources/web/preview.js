/* The 3D view: draws a recorded attack with WebGL. No libraries. */
'use strict';
(() => {
  // ---------- How blocks look ----------

  const COLOURS = {
    ancient_debris: 0x5f4540, bedrock: 0x555555, chiseled_tuff_bricks: 0x65695f, crafting_table: 0x8b6437,
    dispenser: 0x7a7979, jukebox: 0x6b4a37, pumpkin: 0xc57618, smooth_basalt: 0x48484e, tuff_bricks: 0x626761,
    iron_block: 0xd6d6da, netherite_block: 0x4a4145, polished_blackstone: 0x3a3540,
    polished_blackstone_bricks: 0x423d47, chiseled_polished_blackstone: 0x3f3a44, gilded_blackstone: 0x6a5530,
    polished_deepslate: 0x505055, red_nether_bricks: 0x6a151b, lodestone: 0x8f9298, iron_chain: 0x767c8e,
    iron_bars: 0x9a9a9e, iron_trapdoor: 0xc6c6ca, gold_block: 0xf6cf3e, raw_gold_block: 0xdca62f,
    waxed_cut_copper: 0xc26c50, waxed_copper_block: 0xc36e52, weathered_copper: 0x6c9a70,
    weathered_cut_copper: 0x6d9c6e, exposed_copper: 0xa47f68, oxidized_copper: 0x52a485, oxidized_cut_copper: 0x4f9c7d,
    redstone_block: 0xc11e0c, red_concrete: 0x9b2524, orange_concrete: 0xf06d05, purple_concrete: 0x7a2bb5,
    lime_concrete: 0x66b51c, black_concrete: 0x16181d, gray_concrete: 0x43474b, light_gray_concrete: 0x8d8d82,
    red_wool: 0xb02c26, smooth_quartz: 0xeee7e0, pointed_dripstone: 0x94786a, magma_block: 0x9c4522,
    shroomlight: 0xf7a04a, sea_lantern: 0xd6ece6, soul_lantern: 0x63dbe4, dark_oak_log: 0x4a3620,
    stripped_dark_oak_log: 0x6b5232, lime_stained_glass: 0x86d81e, orange_stained_glass: 0xe98c2f,
    red_stained_glass: 0xc03a3a, black_stained_glass: 0x26252c, purple_stained_glass: 0x9a4cc8,
    // The rest: each block's average texture colour in 26.1.2
    amethyst_block: 0x8662bf, amethyst_cluster: 0xa47fcf, andesite: 0x888889, anvil: 0x454545,
    bamboo_block: 0x7f903a, barrel: 0x6c5132, basalt: 0x49494e, bee_nest: 0xc4974d, bell: 0xd9a72e,
    birch_planks: 0xc0af79, black_concrete_powder: 0x191b20, black_terracotta: 0x251710, black_wool: 0x15151a,
    blackstone: 0x2a2429, blackstone_wall: 0x2a2429, blast_furnace: 0x6c6b6c, blue_carpet: 0x35399d,
    blue_concrete: 0x2d2f8f, blue_ice: 0x74a8fd, blue_stained_glass: 0x334cb2, blue_terracotta: 0x4a3c5b,
    blue_wool: 0x35399d, bone_block: 0xe5e2d0, bookshelf: 0x755f3c, brick_wall: 0x976253, bricks: 0x976253,
    brown_concrete: 0x603c20, brown_concrete_powder: 0x7e5536, brown_mushroom: 0x9a755d,
    brown_mushroom_block: 0x957051, brown_stained_glass: 0x664c33, brown_terracotta: 0x4d3324,
    brown_wool: 0x724829, cake: 0xcb987a, calcite: 0xdfe0dd, campfire: 0x6f5836, carved_pumpkin: 0x965411,
    cauldron: 0x4a494b, chain_command_block: 0x84a597, cherry_leaves: 0xe5adc2, cherry_log: 0x37212c,
    cherry_planks: 0xe3b3ad, chest: 0x9a6b28, chiseled_deepslate: 0x363637, chiseled_quartz_block: 0xe8e3da,
    chiseled_stone_bricks: 0x787778, chiseled_tuff: 0x595e57, coal_block: 0x101010, coarse_dirt: 0x77563b,
    cobbled_deepslate: 0x4d4d51, cobbled_deepslate_slab: 0x4d4d51, cobblestone: 0x807f80, cobweb: 0xe5e9ea,
    command_block: 0xb5886c, copper_block: 0xc06c50, cornflower: 0x507993, cracked_deepslate_bricks: 0x414141,
    cracked_deepslate_tiles: 0x353535, cracked_polished_blackstone_bricks: 0x2c262c,
    cracked_stone_bricks: 0x767676, crimson_hyphae: 0x5d1a1e, crimson_planks: 0x653147, crimson_stem: 0x5d1a1e,
    crying_obsidian: 0x210a3c, cut_copper: 0xbf6b51, cut_sandstone: 0xdacea0, cyan_concrete: 0x157788,
    cyan_stained_glass: 0x4c7f99, cyan_terracotta: 0x575b5b, cyan_wool: 0x158a91, dandelion: 0x94ac2b,
    dark_oak_door: 0x493118, dark_oak_fence: 0x432b14, dark_oak_leaves: 0x46651b, dark_oak_planks: 0x432b14,
    dark_oak_slab: 0x432b14, dark_oak_trapdoor: 0x4b3217, dark_prismarine: 0x345c4c,
    dead_brain_coral_block: 0x7c7672, dead_bush: 0x6b4f29, dead_tube_coral_block: 0x827b78,
    decorated_pot: 0x8f4c3a, deepslate: 0x505053, deepslate_bricks: 0x474747, deepslate_tiles: 0x373737,
    diamond_block: 0x62ede4, diorite: 0xbdbcbd, dirt: 0x866043, dried_kelp_block: 0x26311e,
    dripstone_block: 0x866c5d, emerald_block: 0x2acb58, end_rod: 0xd0c6bb, end_stone: 0xdcdf9e,
    end_stone_bricks: 0xdae0a2, fire: 0xd48c36, frogspawn: 0x6e5f57, glass: 0xb0d6db, glass_pane: 0xaad2d9,
    glowstone: 0xac8354, grass_block: 0x536c33, gravel: 0x847f7f, gray_concrete_powder: 0x4d5155,
    gray_stained_glass: 0x4c4c4c, gray_wool: 0x3f4448, green_carpet: 0x556e1c, green_concrete: 0x495b24,
    green_stained_glass: 0x667f33, green_terracotta: 0x4c532a, green_wool: 0x556e1c, hay_block: 0xa68826,
    honey_block: 0xfbbc3a, honeycomb_block: 0xe5941e, ice: 0x92b8fe, jack_o_lantern: 0xd79835, lantern: 0x6a5b54,
    lapis_block: 0x1f438c, light_blue_concrete: 0x2489c7, light_blue_concrete_powder: 0x4ab5d5,
    light_blue_stained_glass: 0x6699d8, light_blue_terracotta: 0x716d8a, light_blue_wool: 0x3aafd9,
    light_gray_concrete_powder: 0x9b9b94, light_gray_stained_glass: 0x999999, light_gray_wool: 0x8e8e87,
    lightning_rod: 0xc56f53, lily_pad: 0x104319, lime_carpet: 0x70b91a, lime_terracotta: 0x687635,
    lime_wool: 0x70b91a, magenta_concrete: 0xa9309f, magenta_glazed_terracotta: 0xd064c0,
    magenta_stained_glass: 0xb24cd8, magenta_terracotta: 0x96586d, magenta_wool: 0xbe45b4,
    mangrove_roots: 0x4b3c26, melon: 0x72921e, moss_block: 0x596e2d, mossy_cobblestone: 0x6e775f,
    mossy_stone_bricks: 0x737969, mud: 0x3c393d, mud_bricks: 0x89684f, muddy_mangrove_roots: 0x443b30,
    mushroom_stem: 0xcbc5ba, mycelium: 0x6f6365, nether_brick_wall: 0x2c161a, nether_bricks: 0x2c161a,
    nether_wart_block: 0x730302, netherrack: 0x622626, note_block: 0x593b29, oak_leaves: 0x43601a,
    oak_log: 0x6d5533, oak_planks: 0xa2834f, observer: 0x686767, obsidian: 0x0f0b19, ochre_froglight: 0xf5e9b6,
    orange_carpet: 0xf17614, orange_terracotta: 0xa25426, orange_wool: 0xf17614, oxeye_daisy: 0xb3ca8f,
    packed_ice: 0x8eb4fa, packed_mud: 0x8e6b50, pale_oak_planks: 0xe4dad8, pearlescent_froglight: 0xece1e5,
    peony: 0x827f8b, pink_concrete: 0xd6658f, pink_stained_glass: 0xf27fa5, pink_terracotta: 0xa24e4f,
    pink_wool: 0xee8dac, piston: 0x6e6961, podzol: 0x5c3f18, polished_andesite: 0x848786,
    polished_basalt: 0x59585c, polished_blackstone_pressure_plate: 0x353139, polished_blackstone_slab: 0x353139,
    polished_blackstone_wall: 0x353139, polished_diorite: 0xc1c1c3, polished_tuff: 0x626864, poppy: 0x814126,
    powder_snow: 0xf8fdfd, prismarine: 0x639c97, prismarine_bricks: 0x63ac9e, prismarine_wall: 0x639c97,
    purple_terracotta: 0x764656, purple_wool: 0x7a2aad, purpur_block: 0xaa7eaa, purpur_pillar: 0xac82ac,
    quartz_block: 0xece6df, quartz_pillar: 0xece7e0, raw_iron_block: 0xa6886b, red_carpet: 0xa12723,
    red_glazed_terracotta: 0xb63c35, red_mushroom_block: 0xc82f2d, red_terracotta: 0x8f3d2f,
    redstone_lamp: 0x5f371e, reinforced_deepslate: 0x666d65, repeating_command_block: 0x816fb0,
    respawn_anchor: 0x28183f, rooted_dirt: 0x90684d, rose_bush: 0x834225, sand: 0xdbcfa3, sandstone: 0xd8cb9c,
    sculk: 0x0d1e24, sculk_catalyst: 0x4d5e5a, sculk_sensor: 0x0a272f, sculk_shrieker: 0x4b655f,
    sculk_vein: 0x08303a, short_grass: 0x536b32, skeleton_skull: 0xb4b4b4, slime_block: 0x70c05c,
    smooth_sandstone: 0xe0d6aa, smooth_stone: 0x9f9f9f, snow_block: 0xf9fefe, soul_campfire: 0x466b69,
    soul_fire: 0x33c1c5, soul_sand: 0x513e33, soul_soil: 0x4c3a2f, spruce_fence: 0x735531,
    spruce_leaves: 0x2f4b2f, spruce_log: 0x3b2611, spruce_planks: 0x735531, spruce_slab: 0x735531,
    spruce_trapdoor: 0x684f30, stone: 0x7e7e7e, stone_brick_slab: 0x7a7a7a, stone_bricks: 0x7a7a7a,
    stonecutter: 0x6b5a4e, stripped_bamboo_block: 0xc1ad50, stripped_birch_log: 0xc5b076,
    stripped_birch_wood: 0xc5b076, stripped_cherry_log: 0xd79195, stripped_crimson_hyphae: 0x89395a,
    stripped_crimson_stem: 0x89395a, stripped_dark_oak_wood: 0x493924, stripped_jungle_log: 0xab8555,
    stripped_oak_log: 0xb19056, stripped_oak_wood: 0xb19056, stripped_pale_oak_log: 0xf6eeed,
    stripped_spruce_log: 0x745a34, stripped_spruce_wood: 0x745a34, stripped_warped_hyphae: 0x3a9794,
    sunflower: 0xf6c536, target: 0xe5b0a8, terracotta: 0x985e44, tinted_glass: 0x2c262f, tnt: 0xb65854,
    tuff: 0x6c6d67, twisting_vines_plant: 0x14887a, verdant_froglight: 0xd3ebd0, warped_fungus: 0x4a6d58,
    warped_hyphae: 0x3a3b4e, warped_planks: 0x2b6963, warped_roots: 0x148a7c, warped_stem: 0x3a3b4e,
    warped_wart_block: 0x177879, waxed_exposed_copper: 0xa17e68, waxed_exposed_cut_copper: 0x9b7a65,
    waxed_oxidized_copper: 0x52a385, waxed_oxidized_cut_copper: 0x509a7e, waxed_weathered_copper: 0x6c996e,
    waxed_weathered_cut_copper: 0x6d916c, weeping_vines_plant: 0x85100c, white_concrete: 0xcfd5d6,
    white_concrete_powder: 0xe2e3e4, white_stained_glass: 0xffffff, white_terracotta: 0xd2b2a1,
    lava: 0xe0641a, water: 0x3f6fd0, oak_door: 0x8c6e41,
    white_wool: 0xeaeced, wither_skeleton_skull: 0x2e2e2e, yellow_carpet: 0xf9c628, yellow_concrete: 0xf1af15,
    yellow_stained_glass: 0xe5e533, yellow_terracotta: 0xba8523, yellow_wool: 0xf9c628,
  };
  const GLOWING = {
    shroomlight: 0.85, sea_lantern: 0.9, soul_lantern: 0.9, magma_block: 0.45, redstone_block: 0.3,
    lava: 0.85, glowstone: 0.85, lantern: 0.6, jack_o_lantern: 0.6, end_rod: 0.8, fire: 0.9, soul_fire: 0.9, campfire: 0.5,
    soul_campfire: 0.5, ochre_froglight: 0.85, verdant_froglight: 0.85, pearlescent_froglight: 0.85
  };

  const rgb = hex => [(hex >> 16 & 255) / 255, (hex >> 8 & 255) / 255, (hex & 255) / 255];
  const looks = new Map();

  function look(id) {
    let found = looks.get(id);
    if (found) return found;
    // A cube of a ModelEngine model arrives as its own colour: "#rrggbb", or "*rrggbb" when it glows
    if (id[0] === '#' || id[0] === '*') {
      found = { name: '', colour: rgb(parseInt(id.slice(1), 16)), alpha: 1, glow: id[0] === '*' ? 0.9 : 0, axis: 'y' };
      looks.set(id, found);
      return found;
    }
    const name = id.split('[')[0];
    let hex = COLOURS[name];
    if (hex === undefined) {
      let h = 0;
      for (const c of name) h = (h * 31 + c.charCodeAt(0)) | 0;
      hex = 0x505050 + (h & 0x7f7f7f);
    }
    found = {
      name,
      colour: rgb(hex),
      alpha: /glass(_pane)?$/.test(name) ? 0.42 : 1,
      glow: GLOWING[name] || (name.endsWith('_stained_glass') ? 0.55 : 0),
      axis: (id.match(/axis=([xyz])/) || [0, 'y'])[1]
    };
    looks.set(id, found);
    return found;
  }

  // ---------- Small maths ----------

  const mul = (a, b) => [
    a[3] * b[0] + a[0] * b[3] + a[1] * b[2] - a[2] * b[1],
    a[3] * b[1] - a[0] * b[2] + a[1] * b[3] + a[2] * b[0],
    a[3] * b[2] + a[0] * b[1] - a[1] * b[0] + a[2] * b[3],
    a[3] * b[3] - a[0] * b[0] - a[1] * b[1] - a[2] * b[2]];

  function axes(q) {
    const [x, y, z, w] = q;
    return [
      [1 - 2 * (y * y + z * z), 2 * (x * y + z * w), 2 * (x * z - y * w)],
      [2 * (x * y - z * w), 1 - 2 * (x * x + z * z), 2 * (y * z + x * w)],
      [2 * (x * z + y * w), 2 * (y * z - x * w), 1 - 2 * (x * x + y * y)]];
  }

  const apply = (m, x, y, z) => [
    m[0][0] * x + m[1][0] * y + m[2][0] * z,
    m[0][1] * x + m[1][1] * y + m[2][1] * z,
    m[0][2] * x + m[1][2] * y + m[2][2] * z];

  const lerp = (a, b, t) => a + (b - a) * t;

  function nlerp(a, b, t) {
    const sign = a[0] * b[0] + a[1] * b[1] + a[2] * b[2] + a[3] * b[3] < 0 ? -1 : 1;
    const q = [0, 1, 2, 3].map(i => lerp(a[i], b[i] * sign, t));
    const n = Math.hypot(...q) || 1;
    return q.map(v => v / n);
  }

  function perspective(fov, aspect, near, far) {
    const f = 1 / Math.tan(fov / 2);
    return [f / aspect, 0, 0, 0, 0, f, 0, 0, 0, 0, (far + near) / (near - far), -1, 0, 0, 2 * far * near / (near - far), 0];
  }

  function lookAt(eye, at) {
    const norm = v => { const n = Math.hypot(...v) || 1; return v.map(c => c / n); };
    const cross = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
    const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    const z = norm([eye[0] - at[0], eye[1] - at[1], eye[2] - at[2]]);
    const x = norm(cross([0, 1, 0], z));
    const y = cross(z, x);
    return [x[0], y[0], z[0], 0, x[1], y[1], z[1], 0, x[2], y[2], z[2], 0, -dot(x, eye), -dot(y, eye), -dot(z, eye), 1];
  }

  function times(a, b) {
    const out = new Array(16);
    for (let c = 0; c < 4; c++) {
      for (let r = 0; r < 4; r++) {
        out[c * 4 + r] = a[r] * b[c * 4] + a[4 + r] * b[c * 4 + 1] + a[8 + r] * b[c * 4 + 2] + a[12 + r] * b[c * 4 + 3];
      }
    }
    return out;
  }

  // ---------- Vertex buffers ----------

  const STRIDE = 15; // position 3, normal 3, colour 4, edge 4, glow 1
  const FOV = 0.85;

  class Mesh {
    constructor() { this.data = new Float32Array(STRIDE * 4096); this.n = 0; }
    reset() { this.n = 0; }
    get vertices() { return this.n / STRIDE; }
    room(count) {
      if (this.n + count * STRIDE <= this.data.length) return;
      const bigger = new Float32Array(Math.max(this.data.length * 2, this.n + count * STRIDE));
      bigger.set(this.data);
      this.data = bigger;
    }
    vertex(p, nrm, c, a, e, glow) {
      const d = this.data;
      let n = this.n;
      d[n++] = p[0]; d[n++] = p[1]; d[n++] = p[2];
      d[n++] = nrm[0]; d[n++] = nrm[1]; d[n++] = nrm[2];
      d[n++] = c[0]; d[n++] = c[1]; d[n++] = c[2]; d[n++] = a;
      d[n++] = e[0]; d[n++] = e[1]; d[n++] = e[2]; d[n++] = e[3];
      d[n++] = glow;
      this.n = n;
    }
    /** A box at a centre, turned by q, with half sizes. */
    box(centre, q, half, colour, alpha, glow) {
      if (half[0] < 1e-3 || half[1] < 1e-3 || half[2] < 1e-3) return;
      this.room(36);
      const m = axes(q);
      for (let axis = 0; axis < 3; axis++) {
        const u = (axis + 1) % 3, v = (axis + 2) % 3;
        for (const side of [-1, 1]) {
          const normal = [m[axis][0] * side, m[axis][1] * side, m[axis][2] * side];
          const corner = (su, sv) => {
            const p = [0, 0, 0];
            for (let k = 0; k < 3; k++) {
              p[k] = centre[k] + m[axis][k] * half[axis] * side + m[u][k] * half[u] * su + m[v][k] * half[v] * sv;
            }
            return p;
          };
          const du = half[u] * 2, dv = half[v] * 2;
          const quad = [[corner(-1, -1), [0, 0, du, dv]], [corner(1, -1), [du, 0, du, dv]],
            [corner(1, 1), [du, dv, du, dv]], [corner(-1, 1), [0, dv, du, dv]]];
          const order = side > 0 ? [0, 1, 2, 0, 2, 3] : [0, 2, 1, 0, 3, 2];
          for (const i of order) this.vertex(quad[i][0], normal, colour, alpha, quad[i][1], glow);
        }
      }
    }
    /** A flat triangle, lit fully and without block edges. */
    triangle(a, b, c, colour, alpha) {
      this.room(3);
      const up = [0, 1, 0], flat = [1, 1, 2, 2];
      this.vertex(a, up, colour, alpha, flat, 1);
      this.vertex(b, up, colour, alpha, flat, 1);
      this.vertex(c, up, colour, alpha, flat, 1);
    }
    quad(a, b, c, d, colour, alpha) {
      this.triangle(a, b, c, colour, alpha);
      this.triangle(a, c, d, colour, alpha);
    }
  }

  // ---------- Shaders ----------

  const BLOCK_VS = `
    attribute vec3 aPos, aNormal; attribute vec4 aColor, aEdge; attribute float aGlow;
    uniform mat4 uViewProj; uniform mediump vec3 uLight; uniform mediump float uShadow;
    varying vec3 vNormal, vWorld; varying vec4 vColor, vEdge; varying float vGlow;
    void main() {
      vec3 p = aPos;
      if (uShadow > 0.5) { p.xz -= uLight.xz / uLight.y * p.y; p.y = 0.012; }
      vNormal = aNormal; vColor = aColor; vEdge = aEdge; vGlow = aGlow; vWorld = p;
      gl_Position = uViewProj * vec4(p, 1.0);
    }`;
  const BLOCK_FS = `
    precision mediump float;
    uniform vec3 uLight, uAccent, uFog, uEye; uniform float uShadow, uFar, uBeat, uHalf;
    varying vec3 vNormal, vWorld; varying vec4 vColor, vEdge; varying float vGlow;
    void main() {
      if (uShadow > 0.5 && max(abs(vWorld.x - 0.5), abs(vWorld.z - 0.5)) > uHalf) discard;
      if (uShadow > 0.5) { gl_FragColor = vec4(0.0, 0.0, 0.0, 0.38); return; }
      vec3 n = normalize(vNormal);
      float sun = max(dot(n, uLight), 0.0);
      float rim = max(dot(n, normalize(vec3(-uLight.x, 0.2, -uLight.z))), 0.0);
      vec3 lit = vColor.rgb * (0.40 + 0.22 * max(n.y, 0.0) + 0.55 * sun) + uAccent * rim * 0.20;
      bool hot = vGlow < -0.5;
      vec3 col = mix(lit, vColor.rgb * 1.2, hot ? -vGlow - 1.0 : vGlow);
      float e = min(min(vEdge.x, vEdge.z - vEdge.x), min(vEdge.y, vEdge.w - vEdge.y));
      col *= mix(0.68, 1.0, smoothstep(0.0, 0.055, e));
      if (hot) {
        float w = min(0.08, 0.2 * min(vEdge.z, vEdge.w));
        col = mix(col, vec3(1.0, 0.16, 0.13), (1.0 - smoothstep(w * 0.6, w, e)) * uBeat);
      }
      float fog = smoothstep(uFar * 0.55, uFar, distance(vWorld, uEye));
      gl_FragColor = vec4(mix(col, uFog, fog), vColor.a * (1.0 - fog * 0.6));
    }`;
  const GROUND_VS = `
    attribute vec2 aPos; uniform mat4 uViewProj; uniform mediump float uSize; varying vec2 vWorld;
    void main() { vWorld = aPos * uSize; gl_Position = uViewProj * vec4(vWorld.x, 0.0, vWorld.y, 1.0); }`;
  const GROUND_FS = `
    precision mediump float;
    uniform vec3 uAccent; uniform float uSize, uTime; varying vec2 vWorld;
    void main() {
      vec2 g = abs(fract(vWorld + 0.5) - 0.5);
      float line = 1.0 - smoothstep(0.012, 0.035, min(g.x, g.y));
      vec2 b = abs(fract(vWorld / 5.0 + 0.5) - 0.5) * 5.0;
      float bold = 1.0 - smoothstep(0.02, 0.07, min(b.x, b.y));
      float d = length(vWorld);
      float fade = 1.0 - smoothstep(uSize * 0.35, uSize * 0.95, d);
      float checker = mod(floor(vWorld.x + 0.5) + floor(vWorld.y + 0.5), 2.0);
      vec3 col = vec3(0.075, 0.068, 0.098) + checker * 0.012;
      col += line * 0.055 + bold * uAccent * 0.20;
      col += uAccent * 0.07 * (1.0 - smoothstep(0.0, 9.0, d));
      float pulse = 1.0 - smoothstep(0.0, 0.25, abs(d - mod(uTime * 5.0, uSize)));
      col += uAccent * pulse * 0.05;
      gl_FragColor = vec4(col, fade);
    }`;
  const DOT_VS = `
    attribute vec3 aPos; attribute vec4 aColor; attribute float aSize;
    uniform mat4 uViewProj; uniform float uScale; varying vec4 vColor;
    void main() {
      vColor = aColor;
      gl_Position = uViewProj * vec4(aPos, 1.0);
      gl_PointSize = clamp(aSize * uScale / gl_Position.w, 1.0, 64.0);
    }`;
  const DOT_FS = `
    precision mediump float; varying vec4 vColor;
    void main() {
      float d = length(gl_PointCoord - 0.5);
      float a = smoothstep(0.5, 0.05, d);
      gl_FragColor = vec4(vColor.rgb, vColor.a * a);
    }`;

  function program(gl, vs, fs) {
    const make = (type, source) => {
      const shader = gl.createShader(type);
      gl.shaderSource(shader, source);
      gl.compileShader(shader);
      if (!gl.getShaderParameter(shader, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(shader));
      return shader;
    };
    const p = gl.createProgram();
    gl.attachShader(p, make(gl.VERTEX_SHADER, vs));
    gl.attachShader(p, make(gl.FRAGMENT_SHADER, fs));
    gl.linkProgram(p);
    if (!gl.getProgramParameter(p, gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(p));
    const found = { p, a: {}, u: {} };
    for (let i = 0; i < gl.getProgramParameter(p, gl.ACTIVE_ATTRIBUTES); i++) {
      const name = gl.getActiveAttrib(p, i).name;
      found.a[name] = gl.getAttribLocation(p, name);
    }
    for (let i = 0; i < gl.getProgramParameter(p, gl.ACTIVE_UNIFORMS); i++) {
      const name = gl.getActiveUniform(p, i).name;
      found.u[name] = gl.getUniformLocation(p, name);
    }
    return found;
  }

  // ---------- The view ----------

  function el(tag, cls, text) {
    const node = document.createElement(tag);
    node.className = cls;
    if (text) node.textContent = text;
    return node;
  }

  function create(screen, options = {}) {
    const canvas = document.createElement('canvas');
    const hud = el('div', 'hud');
    const phase = el('div', 'phase');
    const tip = el('div', 'tip');
    const flash = el('div', 'flash');
    const word = el('div', 'hit-word', 'HIT');
    const dusk = el('div', 'dusk');
    hud.append(dusk, flash, phase, word, tip);
    screen.replaceChildren(canvas, hud);

    const gl = canvas.getContext('webgl', { antialias: true, stencil: true, alpha: true, premultipliedAlpha: false });
    if (!gl) {
      screen.replaceChildren(el('div', 'nogl', 'This browser cannot draw 3D (WebGL is off).'));
      return { load() {}, play() {}, pause() {}, seek() {}, destroy() {}, playing: false, speed: 1 };
    }

    const block = program(gl, BLOCK_VS, BLOCK_FS);
    const ground = program(gl, GROUND_VS, GROUND_FS);
    const dot = program(gl, DOT_VS, DOT_FS);
    const landBuffers = [gl.createBuffer(), gl.createBuffer()];
    const buffer = gl.createBuffer(), dotBuffer = gl.createBuffer(), groundBuffer = gl.createBuffer();
    gl.bindBuffer(gl.ARRAY_BUFFER, groundBuffer);
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, 1, 1, -1, -1, 1, 1, -1, 1]), gl.STATIC_DRAW);

    const solid = new Mesh(), clear = new Mesh(), zones = new Mesh();
    // The camera follows the action on its own; dragging turns it and scrolling zooms on top of that
    const camera = { az: Math.PI + 0.62, el: 0.55, zoom: 1 };
    const shown = { az: camera.az, el: 0.9, zoom: 1, dist: 34, x: 0, y: 1.2, z: 0 };
    const goal = { dist: 20, x: 0, y: 1.2, z: 0 };
    let survey = null;
    let data = null, tick = 0, playing = false, speed = 1, alive = true, last = null, time = 0;
    let lastTick = -1, touched = 0, shake = 0, hold = 0, walk = [], heading = [], lastTip = '';
    let particles = [];
    const zoomBy = factor => { camera.zoom = Math.min(2.6, Math.max(0.35, camera.zoom * factor)); };

    // ---- Input ----

    const pointers = new Map();
    let pinch = 0;
    canvas.addEventListener('pointerdown', e => {
      canvas.setPointerCapture(e.pointerId);
      pointers.set(e.pointerId, [e.clientX, e.clientY]);
      touched = performance.now();
    });
    canvas.addEventListener('pointermove', e => {
      const before = pointers.get(e.pointerId);
      if (!before) return;
      pointers.set(e.pointerId, [e.clientX, e.clientY]);
      touched = performance.now();
      if (pointers.size === 2) {
        const [a, b] = [...pointers.values()];
        const apart = Math.hypot(a[0] - b[0], a[1] - b[1]);
        if (pinch) zoomBy(pinch / apart);
        pinch = apart;
        return;
      }
      camera.az -= (e.clientX - before[0]) * 0.009;
      camera.el = Math.min(1.5, Math.max(0.06, camera.el + (e.clientY - before[1]) * 0.006));
    });
    const lift = e => { pointers.delete(e.pointerId); pinch = 0; };
    canvas.addEventListener('pointerup', lift);
    canvas.addEventListener('pointercancel', lift);
    canvas.addEventListener('wheel', e => {
      e.preventDefault();
      touched = performance.now();
      zoomBy(Math.exp(e.deltaY * 0.0011));
    }, { passive: false });

    // ---- The land of a film ----

    // Real ground with a house on it, which the attack changes. Cells are x + z * WIDE + y * WIDE * WIDE.
    const WIDE = 64, DEEP = 8, HIGH = 48;
    const SIDES = [[1, 0, 0], [-1, 0, 0], [0, 1, 0], [0, -1, 0], [0, 0, 1], [0, 0, -1]];
    let land = null;

    const cell = (x, y, z) => (x < -32 || x > 31 || z < -32 || z > 31 || y < -DEEP || y >= HIGH - DEEP ? -1
      : x + 32 + (z + 32) * WIDE + (y + DEEP) * WIDE * WIDE);

    function layLand(stage) {
      land = {
        looks: stage.palette.map(name => {
          const l = look(name);
          const door = name.includes('door'), flame = /^(soul_)?fire$/.test(l.name);
          return { l, open: name.endsWith('[open]'), door, flame, full: !door && !flame && l.alpha === 1 };
        }),
        stage, cells: new Uint8Array(WIDE * WIDE * HIGH), heat: new Uint8Array(WIDE * WIDE * HIGH),
        thin: new Uint8Array(WIDE * WIDE * HIGH), upTo: -1, solid: new Mesh(), clear: new Mesh(), stale: true
      };
      for (const [x, y, z] of stage.house) if (stage.inside && y >= 0) land.thin[cell(x, y, z)] = 1;
      resetLand();
    }

    function resetLand() {
      const { stage, cells, heat } = land;
      cells.fill(0);
      heat.fill(0);
      stage.layers.forEach((kind, down) => {
        for (let x = -stage.half; x <= stage.half; x++) {
          for (let z = -stage.half; z <= stage.half; z++) cells[cell(x, -1 - down, z)] = kind;
        }
      });
      for (const [x, y, z, kind] of stage.house) cells[cell(x, y, z)] = kind;
      land.upTo = -1;
      land.stale = true;
    }

    /** Makes the land what it is in one picture of the film. */
    function landAt(index) {
      if (index < land.upTo) resetLand();
      while (land.upTo < index) {
        const frame = data.frames[++land.upTo];
        for (const [x, y, z, kind] of frame.l || []) {
          const i = cell(x, y, z);
          if (i < 0) continue;
          land.cells[i] = kind;
          land.heat[i] = 0;
          land.stale = true;
        }
        for (const [x, y, z, hot] of frame.c || []) {
          const i = cell(x, y, z);
          if (i < 0) continue;
          land.heat[i] = hot;
          land.stale = true;
        }
      }
      if (land.stale) buildLand();
    }

    function buildLand() {
      const { cells, heat, thin, looks: kinds } = land;
      land.stale = false;
      land.fresh = true;
      land.solid.reset();
      land.clear.reset();
      const still = [0, 0, 0, 1];
      for (let y = 0; y < HIGH; y++) {
        for (let z = 0; z < WIDE; z++) {
          for (let x = 0; x < WIDE; x++) {
            const i = x + z * WIDE + y * WIDE * WIDE;
            const kind = kinds[cells[i] - 1];
            if (!kind) continue;
            const { l } = kind, hot = heat[i] / 10;
            const at = [x - 32, y - DEEP, z - 32];
            const colour = hot ? l.colour.map((c, k) => lerp(c, [1, 0.42, 0.08][k], 0.2 + 0.6 * hot)) : l.colour;
            const glow = Math.max(l.glow, hot * 0.55);
            if (kind.door) {
              land.solid.box(kind.open ? [at[0] + 0.5, at[1] + 0.5, at[2] + 0.1] : [at[0] + 0.9, at[1] + 0.5, at[2] + 0.5], still,
                kind.open ? [0.5, 0.5, 0.1] : [0.1, 0.5, 0.5], colour, 1, glow);
              continue;
            }
            if (kind.flame) {
              land.clear.box([at[0] + 0.5, at[1] + 0.4, at[2] + 0.5], still, [0.36, 0.4, 0.36], colour, 0.6, 0.9);
              continue;
            }
            const alpha = thin[i] ? Math.min(0.3, l.alpha) : l.alpha;
            const mesh = alpha < 1 ? land.clear : land.solid;
            for (const [dx, dy, dz] of SIDES) {
              const inside = x + dx >= 0 && x + dx < WIDE && z + dz >= 0 && z + dz < WIDE && y + dy >= 0 && y + dy < HIGH;
              const j = inside ? i + dx + dz * WIDE + dy * WIDE * WIDE : -1;
              const next = j < 0 ? null : kinds[cells[j] - 1];
              // Nobody can see a side that another block covers
              if (next && (next.full && !thin[j] || alpha < 1 && (thin[j] && thin[i] || next === kind))) continue;
              face(mesh, at, [dx, dy, dz], colour, alpha, glow);
            }
          }
        }
      }
    }

    function face(mesh, at, side, colour, alpha, glow) {
      mesh.room(6);
      const axis = side[0] ? 0 : side[1] ? 1 : 2, u = (axis + 1) % 3, v = (axis + 2) % 3;
      const corner = (a, b) => {
        const p = [at[0], at[1], at[2]];
        if (side[axis] > 0) p[axis] += 1;
        p[u] += a;
        p[v] += b;
        mesh.vertex(p, side, colour, alpha, [a, b, 1, 1], glow);
      };
      for (const [a, b] of [[0, 0], [1, 0], [1, 1], [0, 0], [1, 1], [0, 1]]) corner(a, b);
    }

    // ---- Reading a frame ----

    function at(t) {
      const index = Math.min(data.frames.length - 1, t / data.every);
      const i = Math.floor(index);
      return { a: data.frames[i], b: data.frames[Math.min(i + 1, data.frames.length - 1)], f: index - i };
    }

    /** Where every block of one frame is, halfway between two recorded ones. */
    function pose(t, each) {
      const { a, b, f } = at(t);
      data.bones.forEach((parts, i) => {
        const s = a.b[i];
        if (!s) return;
        const n = b.b[i] || s;
        const pos = [0, 1, 2].map(k => lerp(s[k], n[k], f));
        const rot = nlerp(s.slice(3, 7), n.slice(3, 7), f);
        const scale = [7, 8, 9].map(k => lerp(s[k], n[k], f));
        const m = axes(rot);
        const danger = s.length > 10;
        for (const part of parts) {
          const c = apply(m, part.c[0] * scale[0], part.c[1] * scale[1], part.c[2] * scale[2]);
          each(part,
            [c[0] + pos[0], c[1] + pos[1], c[2] + pos[2]],
            mul(rot, part.q),
            [Math.abs(part.h[0] * scale[0]), Math.abs(part.h[1] * scale[1]), Math.abs(part.h[2] * scale[2])],
            danger && !part.ghost);
        }
      });
    }

    function drawPart(part, centre, q, half, danger) {
      const l = look(part.b);
      let colour = l.colour, glow = l.glow;
      if (part.glow !== undefined) {
        const g = rgb(part.glow);
        colour = colour.map((c, i) => c * 0.6 + g[i] * 0.4);
        glow = Math.max(glow, 0.55);
      }
      if (danger) {
        // A negative glow tells the shader to run a pulsing red edge round the block, like the outline in game
        glow = -(1 + glow);
        colour = [lerp(colour[0], 1, 0.08), colour[1] * 0.9, colour[2] * 0.9];
      }
      const mesh = l.alpha < 1 ? clear : solid;

      if (l.name === 'iron_chain') return links(centre, q, half, l, colour, glow);
      const m = axes(q);
      const shift = (x, y, z) => { const o = apply(m, x, y, z); return [centre[0] + o[0], centre[1] + o[1], centre[2] + o[2]]; };
      switch (l.name) {
        case 'iron_bars':
          return mesh.box(centre, q, [half[0], half[1], half[2] * 0.14], colour, 1, glow);
        case 'soul_lantern':
          return mesh.box(shift(0, -half[1] * 0.5, 0), q, [half[0] * 0.38, half[1] * 0.45, half[2] * 0.38], colour, 1, glow);
        case 'pointed_dripstone':
          mesh.box(shift(0, half[1] * 0.5, 0), q, [half[0] * 0.55, half[1] * 0.5, half[2] * 0.55], colour, 1, glow);
          return mesh.box(shift(0, -half[1] * 0.45, 0), q, [half[0] * 0.25, half[1] * 0.45, half[2] * 0.25], colour, 1, glow);
        case 'iron_trapdoor':
          return mesh.box(shift(0, -half[1] * 0.81, 0), q, [half[0], half[1] * 0.19, half[2]], colour, 1, glow);
        default:
          return mesh.box(centre, q, half, colour, l.alpha, glow);
      }
    }

    /** A chain is drawn as turned links along its axis, as it looks in game. */
    function links(centre, q, half, l, colour, glow) {
      const along = { x: 0, y: 1, z: 2 }[l.axis];
      const across = [0, 1, 2].filter(k => k !== along);
      const length = half[along] * 2;
      const count = Math.max(1, Math.min(28, Math.round(length / 0.42)));
      const m = axes(q);
      for (let i = 0; i < count; i++) {
        const offset = -half[along] + (i + 0.5) * length / count;
        const size = [0, 0, 0];
        size[along] = length / count * 0.62;
        size[across[0]] = half[across[0]] * (i % 2 ? 0.24 : 0.09);
        size[across[1]] = half[across[1]] * (i % 2 ? 0.09 : 0.24);
        solid.box([0, 1, 2].map(k => centre[k] + m[along][k] * offset), q, size, colour, 1, glow);
      }
    }

    // ---- The stand-in player ----

    function figure(pos, sneaking, phase, yaw, hurt, variant) {
      const q = [0, Math.sin(yaw / 2), 0, Math.cos(yaw / 2)];
      const m = axes(q);
      const skin = hurt ? [1, 0.25, 0.25] : [0.80, 0.59, 0.45];
      const shirt = hurt ? [1, 0.2, 0.22] : variant ? [0.62, 0.36, 0.78] : [0.20, 0.64, 0.70];
      const legs = hurt ? [0.8, 0.15, 0.18] : [0.24, 0.26, 0.56];
      const s = 0.9;
      const place = (x, y, z) => { const o = apply(m, x * s, y * s, z * s); return [pos[0] + o[0], pos[1] + o[1], pos[2] + o[2]]; };
      const limb = (x, pivot, angle, length, colour, lean) => {
        const half = length / 2;
        const turn = mul(q, [Math.sin(angle / 2), 0, 0, Math.cos(angle / 2)]);
        solid.box(place(x, pivot - Math.cos(angle) * half, lean - Math.sin(angle) * half), turn,
          [0.115 * s, half * s, 0.115 * s], colour, 1, hurt ? 0.6 : 0.12);
      };
      const drop = sneaking ? 0.3 : 0;
      const lean = sneaking ? 0.16 : 0;
      const swing = Math.sin(phase) * 0.75;
      limb(-0.13, 0.75 - drop * 0.35, swing, 0.75 - drop * 0.35, legs, -lean * 0.6);
      limb(0.13, 0.75 - drop * 0.35, -swing, 0.75 - drop * 0.35, legs, -lean * 0.6);
      const tilt = sneaking ? -0.45 : 0;
      solid.box(place(0, 1.125 - drop, lean * 0.4), mul(q, [Math.sin(-tilt / 2), 0, 0, Math.cos(tilt / 2)]),
        [0.25 * s, 0.375 * s, 0.13 * s], shirt, 1, hurt ? 0.6 : 0.12);
      limb(-0.37, 1.48 - drop, -swing, 0.72, shirt, lean);
      limb(0.37, 1.48 - drop, swing, 0.72, shirt, lean);
      solid.box(place(0, 1.75 - drop * 1.1, lean), q, [0.25 * s, 0.25 * s, 0.25 * s], skin, 1, hurt ? 0.6 : 0.16);
      for (const eye of [-0.11, 0.11]) {
        solid.box(place(eye, 1.77 - drop * 1.1, lean + 0.255), q, [0.04, 0.028, 0.012], [0.08, 0.08, 0.14], 1, 0.5);
      }
    }

    // ---- Danger zones ----

    const RED = [1, 0.24, 0.22], AMBER = [1, 0.62, 0.2], VIOLET = [0.72, 0.4, 1];

    function arc(x, z, inner, outer, from, to, y, colour, alpha) {
      const steps = Math.max(6, Math.ceil(Math.abs(to - from) / 0.14));
      const point = (r, a) => [x + Math.sin(a) * r, y, z + Math.cos(a) * r];
      for (let i = 0; i < steps; i++) {
        const a = lerp(from, to, i / steps), b = lerp(from, to, (i + 1) / steps);
        zones.quad(point(inner, a), point(outer, a), point(outer, b), point(inner, b), colour, alpha);
      }
    }

    function wall(x, z, r, from, to, y0, y1, colour, alpha) {
      const steps = Math.max(6, Math.ceil(Math.abs(to - from) / 0.14));
      for (let i = 0; i < steps; i++) {
        const a = lerp(from, to, i / steps), b = lerp(from, to, (i + 1) / steps);
        zones.quad([x + Math.sin(a) * r, y0, z + Math.cos(a) * r], [x + Math.sin(b) * r, y0, z + Math.cos(b) * r],
          [x + Math.sin(b) * r, y1, z + Math.cos(b) * r], [x + Math.sin(a) * r, y1, z + Math.cos(a) * r], colour, alpha);
      }
    }

    /** A four-cornered danger area between two heights. */
    function slab(corners, y0, y1, beat) {
      const colour = y0 > 1 ? VIOLET : y1 < 1.2 ? AMBER : RED;
      const low = Math.max(0.02, y0), high = Math.min(y1, 3);
      const at = (p, y) => [p[0], y, p[1]];
      zones.quad(at(corners[0], 0.04), at(corners[1], 0.04), at(corners[2], 0.04), at(corners[3], 0.04), colour, 0.34 * beat);
      for (let i = 0; i < 4; i++) {
        const a = corners[i], b = corners[(i + 1) % 4];
        zones.quad(at(a, low), at(b, low), at(b, high), at(a, high), colour, 0.16 * beat);
      }
    }

    /** What the floor shows before a hit: only the edge, in the attack's warning colour. */
    function warning(w) {
      const h = w.z, colour = rgb(w.c), y = 0.06, alpha = 0.55;
      const edge = (x, z, r, from, to) => arc(x, z, Math.max(0, r - 0.14), r, from, to, y, colour, alpha);
      const line = (a, b) => {
        const length = Math.hypot(b[0] - a[0], b[1] - a[1]) || 1;
        const sx = -(b[1] - a[1]) / length * 0.07, sz = (b[0] - a[0]) / length * 0.07;
        zones.quad([a[0] + sx, y, a[1] + sz], [b[0] + sx, y, b[1] + sz], [b[0] - sx, y, b[1] - sz],
          [a[0] - sx, y, a[1] - sz], colour, alpha);
      };
      if (h[0] === 'ring') {
        edge(h[1], h[2], h[3] + h[4] / 2, 0, Math.PI * 2);
        edge(h[1], h[2], Math.max(0.14, h[3] - h[4] / 2), 0, Math.PI * 2);
      } else if (h[0] === 'circle' || h[0] === 'motion' || h[0] === 'idle') {
        edge(h[1], h[2], h[3], 0, Math.PI * 2);
      } else if (h[0] === 'sector') {
        const [, x, z, r0, r1, from, to] = h;
        const outer = Math.min(r1, 24);
        edge(x, z, outer, from, to);
        if (r0 > 0) edge(x, z, r0 + 0.14, from, to);
        if (to - from < 6.2) {
          for (const a of [from, to]) {
            line([x + Math.sin(a) * r0, z + Math.cos(a) * r0], [x + Math.sin(a) * outer, z + Math.cos(a) * outer]);
          }
        }
      } else if (h[0] === 'lane') {
        const [, x1, z1, x2, z2, width] = h;
        const length = Math.hypot(x2 - x1, z2 - z1) || 1;
        const sx = -(z2 - z1) / length * width / 2, sz = (x2 - x1) / length * width / 2;
        line([x1 + sx, z1 + sz], [x2 + sx, z2 + sz]);
        line([x1 - sx, z1 - sz], [x2 - sx, z2 - sz]);
      } else if (h[0] === 'rect') {
        const [, x, z, halfX, halfZ, yaw] = h;
        const s = Math.sin(yaw), c = Math.cos(yaw);
        const corner = (a, b) => [x + a * c + b * s, z - a * s + b * c];
        const corners = [corner(-halfX, -halfZ), corner(halfX, -halfZ), corner(halfX, halfZ), corner(-halfX, halfZ)];
        for (let i = 0; i < 4; i++) line(corners[i], corners[(i + 1) % 4]);
      } else if (h[0] === 'stare' || h[0] === 'unseen') {
        edge(h[3], h[4], h[5], 0, Math.PI * 2);
      } else if (h[0] === 'gaze') {
        edge(h[4], h[5], h[6], 0, Math.PI * 2);
      }
    }

    function zone(h) {
      const beat = 0.75 + 0.25 * Math.sin(time * 10);
      const top = y => Math.min(y, 3);
      if (h[0] === 'ring') {
        const [, x, z, r, w, y0, y1] = h;
        const colour = y0 > 1 ? VIOLET : AMBER;
        arc(x, z, Math.max(0, r - w / 2), r + w / 2, 0, Math.PI * 2, 0.04, colour, 0.42 * beat);
        wall(x, z, r, 0, Math.PI * 2, Math.max(0.02, y0), top(y1), colour, 0.2 * beat);
      } else if (h[0] === 'circle') {
        const [, x, z, r, y0, y1] = h;
        arc(x, z, 0, r, 0, Math.PI * 2, 0.035, RED, 0.3 * beat);
        arc(x, z, Math.max(0, r - 0.12), r, 0, Math.PI * 2, 0.05, RED, 0.8);
        wall(x, z, r, 0, Math.PI * 2, Math.max(0.02, y0), top(y1), RED, 0.1);
      } else if (h[0] === 'sector') {
        const [, x, z, r0, r1, from, to, y0, y1] = h;
        const colour = y0 > 1 ? VIOLET : y1 < 1.2 ? AMBER : RED;
        arc(x, z, r0, r1, from, to, 0.04, colour, 0.34 * beat);
        arc(x, z, r0, r1, from, to, y0 > 1 ? y0 : top(y1), colour, 0.18);
        wall(x, z, r1, from, to, Math.max(0.02, y0), top(y1), colour, 0.2);
      } else if (h[0] === 'lane') {
        const [, x1, z1, x2, z2, width, y0, y1] = h;
        const length = Math.hypot(x2 - x1, z2 - z1) || 1;
        const sx = -(z2 - z1) / length * width / 2, sz = (x2 - x1) / length * width / 2;
        slab([[x1 + sx, z1 + sz], [x2 + sx, z2 + sz], [x2 - sx, z2 - sz], [x1 - sx, z1 - sz]], y0, y1, beat);
        const colour = y0 > 1 ? VIOLET : y1 < 1.2 ? AMBER : RED;
        arc(x1, z1, 0, width / 2, 0, Math.PI * 2, 0.036, colour, 0.2 * beat);
        arc(x2, z2, 0, width / 2, 0, Math.PI * 2, 0.036, colour, 0.2 * beat);
      } else if (h[0] === 'rect') {
        const [, x, z, halfX, halfZ, yaw, y0, y1] = h;
        const s = Math.sin(yaw), c = Math.cos(yaw);
        const corner = (a, b) => [x + a * c + b * s, z - a * s + b * c];
        slab([corner(-halfX, -halfZ), corner(halfX, -halfZ), corner(halfX, halfZ), corner(-halfX, halfZ)], y0, y1, beat);
      } else if (h[0] === 'idle') {
        // Keep moving: a warm ring that keeps turning
        const [, x, z, r] = h;
        arc(x, z, 0, r, 0, Math.PI * 2, 0.035, [1, 0.85, 0.3], 0.14 * beat);
        for (let i = 0; i < 8; i++) {
          const a = time * 2 + i / 8 * Math.PI * 2;
          arc(x, z, Math.max(0, r - 0.35), r, a, a + 0.4, 0.05, [1, 0.85, 0.3], 0.8);
        }
      } else if (h[0] === 'stare' || h[0] === 'unseen') {
        // A spot to look away from (violet) or to keep your eyes on (white)
        const [kind, atX, atZ, x, z, r] = h;
        const colour = kind === 'stare' ? VIOLET : [0.92, 0.92, 1];
        arc(x, z, 0, r, 0, Math.PI * 2, 0.035, colour, 0.1 * beat);
        arc(x, z, Math.max(0, r - 0.2), r, 0, Math.PI * 2, 0.05, colour, 0.7);
        wall(atX, atZ, 0.5, 0, Math.PI * 2, 0.02, 3, colour, 0.35 * beat);
      } else if (h[0] === 'motion') {
        // Do not move: a cold ring over the whole floor
        const [, x, z, r] = h;
        arc(x, z, 0, r, 0, Math.PI * 2, 0.035, [0.35, 0.7, 1], 0.22 * beat);
        arc(x, z, Math.max(0, r - 0.2), r, 0, Math.PI * 2, 0.05, [0.35, 0.7, 1], 0.8);
      } else if (h[0] === 'gaze') {
        const [, ex, ey, ez, x, z, r] = h;
        arc(x, z, 0, r, 0, Math.PI * 2, 0.045, RED, 0.36 * beat);
        for (let i = 0; i < 24; i++) {
          const a = i / 24 * Math.PI * 2, b = (i + 1) / 24 * Math.PI * 2;
          zones.triangle([ex, ey, ez], [x + Math.sin(a) * r, 0.05, z + Math.cos(a) * r],
            [x + Math.sin(b) * r, 0.05, z + Math.cos(b) * r], RED, 0.09 * beat);
        }
      }
    }

    // ---- Particles ----

    function spawnDots(frame) {
      for (const [x, y, z, spread, colour, count] of frame.d || []) {
        // A film shows what really was there, blasts and all, and from further off
        for (let i = 0; i < Math.min(land ? 24 : 6, count); i++) {
          if (particles.length > (land ? 4000 : 900)) particles.splice(0, 50);
          const r = () => (Math.random() - 0.5) * 2 * spread;
          particles.push({
            p: [x + r(), Math.max(land ? -DEEP : 0.02, y + r() * 0.6), z + r()],
            v: [(Math.random() - 0.5) * 0.02, Math.random() * 0.03, (Math.random() - 0.5) * 0.02],
            c: rgb(colour), age: 0, life: 10 + Math.random() * 10,
            size: (0.14 + Math.random() * 0.14) * (land ? 1.8 + Math.min(2, spread) * 1.6 : 1)
          });
        }
      }
    }

    // ---- Each animation frame ----

    function update(dt) {
      if (!data) return;
      if (playing) {
        if (hold > 0) {
          hold -= dt * 20;
          if (hold <= 0) restart();
        } else {
          tick += dt * 20 * speed;
          if (tick >= data.ticks - 1) {
            tick = data.ticks - 1;
            if (options.loop) hold = 24;
            else playing = false;
          }
        }
      }
      const whole = Math.floor(tick);
      if (whole !== lastTick) {
        const first = lastTick < 0 || whole < lastTick || whole - lastTick > 12 ? whole : lastTick + 1;
        for (let t = first; t <= whole; t++) {
          if (t % data.every === 0) spawnDots(data.frames[Math.min(data.frames.length - 1, t / data.every)]);
          if (playing && data.hitTicks.includes(t)) struck();
        }
        lastTick = whole;
      }
      particles = particles.filter(p => {
        p.age += dt * 20;
        for (let k = 0; k < 3; k++) p.p[k] += p.v[k] * dt * 20;
        return p.age < p.life;
      });
      shake = Math.max(0, shake - dt * 1.6);

      const { a, b } = at(tick);
      b.a.forEach((next, i) => {
        const dx = next[0] - a.a[i][0], dz = next[2] - a.a[i][2];
        const moved = Math.hypot(dx, dz) / data.every;
        if (moved > 0.02) {
          heading[i] = Math.atan2(dx, dz);
          if (playing) walk[i] = (walk[i] || 0) + dt * speed * moved * 62;
        } else {
          walk[i] = 0;
        }
      });

      const text = a.t || '';
      if (text !== lastTip) {
        lastTip = text;
        tip.textContent = text;
        tip.classList.remove('pop');
        void tip.offsetWidth;
        tip.classList.add('pop');
      }
      const warning = tick < data.warn;
      phase.textContent = warning ? 'Warning' : 'Live';
      phase.className = 'phase ' + (warning ? 'warn' : 'live-now');
      dusk.classList.toggle('on', Boolean(a.n));
      options.onTick?.({ tick, ticks: data.ticks, warn: data.warn, playing });
    }

    function struck() {
      shake = 0.45;
      for (const node of [flash, word]) {
        node.classList.remove('go');
        void node.offsetWidth;
        node.classList.add('go');
      }
    }

    function draw(dt) {
      const ratio = Math.min(2, window.devicePixelRatio || 1);
      const w = Math.round(canvas.clientWidth * ratio), h = Math.round(canvas.clientHeight * ratio);
      if (!w || !h) return;
      if (canvas.width !== w || canvas.height !== h) { canvas.width = w; canvas.height = h; }
      gl.viewport(0, 0, w, h);
      gl.clearColor(0, 0, 0, 0);
      gl.clearStencil(0);
      gl.depthMask(true);
      gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT | gl.STENCIL_BUFFER_BIT);

      if (data) aim(w / h);
      const quick = 1 - Math.exp(-dt * 10), slow = 1 - Math.exp(-dt * 2.6);
      for (const key of ['az', 'el', 'zoom']) shown[key] += (camera[key] - shown[key]) * quick;
      for (const key of ['dist', 'x', 'y', 'z']) shown[key] += (goal[key] - shown[key]) * slow;
      const jitter = () => (Math.random() - 0.5) * shake * 0.7;
      const target = [shown.x + jitter(), shown.y + jitter(), shown.z + jitter()];
      const range = shown.dist * shown.zoom;
      const eye = [
        target[0] + Math.sin(shown.az) * Math.cos(shown.el) * range,
        target[1] + Math.sin(shown.el) * range,
        target[2] + Math.cos(shown.az) * Math.cos(shown.el) * range];
      const viewProj = times(perspective(FOV, w / h, 0.1, 400), lookAt(eye, target));
      const accent = cssColour(getComputedStyle(document.documentElement).getPropertyValue('--accent'));
      const far = range + (land ? 160 : 55);

      gl.enable(gl.DEPTH_TEST);
      gl.enable(gl.BLEND);
      gl.blendFuncSeparate(gl.SRC_ALPHA, gl.ONE_MINUS_SRC_ALPHA, gl.ONE, gl.ONE_MINUS_SRC_ALPHA);

      // Floor
      if (!land) {
        gl.useProgram(ground.p);
        gl.uniformMatrix4fv(ground.u.uViewProj, false, viewProj);
        gl.uniform3fv(ground.u.uAccent, accent);
        gl.uniform1f(ground.u.uSize, 34);
        // The floor pulse repeats every 34 / 5 seconds; wrapping keeps it smooth on phones.
        gl.uniform1f(ground.u.uTime, time % 6.8);
        gl.bindBuffer(gl.ARRAY_BUFFER, groundBuffer);
        gl.enableVertexAttribArray(ground.a.aPos);
        gl.vertexAttribPointer(ground.a.aPos, 2, gl.FLOAT, false, 0, 0);
        gl.drawArrays(gl.TRIANGLES, 0, 6);
        gl.disableVertexAttribArray(ground.a.aPos);
      }

      solid.reset(); clear.reset(); zones.reset();
      if (land) landAt(Math.min(data.frames.length - 1, Math.floor(tick / data.every)));
      if (data) {
        pose(tick, drawPart);
        const { a, b, f } = at(tick);
        a.a.forEach((now, i) => {
          const next = b.a[i] || now;
          const pos = [lerp(now[0], next[0], f), lerp(now[1], next[1], f), lerp(now[2], next[2], f)];
          figure(pos, now[3] === 1, walk[i] || 0, now.length > 5 ? now[5] : heading[i] || 0, now[4] === 1, i);
        });
        for (const hit of a.h || []) zone(hit);
        for (const w of a.w || []) warning(w);
        // Floor blocks an attack has changed for a while
        for (const [x, z, name] of a.g || []) {
          zones.quad([x, 0.015, z], [x + 1, 0.015, z], [x + 1, 0.015, z + 1], [x, 0.015, z + 1], look(name).colour, 0.85);
        }
      }

      gl.useProgram(block.p);
      gl.uniformMatrix4fv(block.u.uViewProj, false, viewProj);
      const light = data?.sun || [0.45, 0.82, -0.36];
      const n = Math.hypot(...light);
      gl.uniform3fv(block.u.uLight, light.map(v => v / n));
      gl.uniform3fv(block.u.uAccent, accent);
      gl.uniform3fv(block.u.uFog, land ? [0.5, 0.36, 0.26] : [0.05, 0.045, 0.07]);
      gl.uniform1f(block.u.uHalf, land ? land.stage.half + 0.5 : 1e4);
      gl.uniform3fv(block.u.uEye, eye);
      gl.uniform1f(block.u.uFar, far);
      gl.uniform1f(block.u.uBeat, 0.7 + 0.3 * Math.sin(time * 9));
      gl.bindBuffer(gl.ARRAY_BUFFER, buffer);
      const attributes = [['aPos', 3, 0], ['aNormal', 3, 3], ['aColor', 4, 6], ['aEdge', 4, 10], ['aGlow', 1, 14]];
      for (const [name, size, offset] of attributes) {
        gl.enableVertexAttribArray(block.a[name]);
        gl.vertexAttribPointer(block.a[name], size, gl.FLOAT, false, STRIDE * 4, offset * 4);
      }
      const paint = mesh => {
        if (!mesh.n) return;
        gl.bufferData(gl.ARRAY_BUFFER, mesh.data.subarray(0, mesh.n), gl.DYNAMIC_DRAW);
        for (const [name, size, offset] of attributes) {
          gl.vertexAttribPointer(block.a[name], size, gl.FLOAT, false, STRIDE * 4, offset * 4);
        }
        gl.drawArrays(gl.TRIANGLES, 0, mesh.vertices);
      };

      const paintLand = (mesh, k) => {
        gl.bindBuffer(gl.ARRAY_BUFFER, landBuffers[k]);
        if (land.fresh) gl.bufferData(gl.ARRAY_BUFFER, mesh.data.subarray(0, mesh.n), gl.DYNAMIC_DRAW);
        for (const [name, size, offset] of attributes) {
          gl.vertexAttribPointer(block.a[name], size, gl.FLOAT, false, STRIDE * 4, offset * 4);
        }
        if (mesh.n) gl.drawArrays(gl.TRIANGLES, 0, mesh.vertices);
        gl.bindBuffer(gl.ARRAY_BUFFER, buffer);
      };
      if (land) {
        gl.uniform1f(block.u.uShadow, 0);
        paintLand(land.solid, 0);
      }

      // Shadows: the blocks flattened onto the floor, each pixel darkened once
      gl.enable(gl.STENCIL_TEST);
      gl.stencilFunc(gl.EQUAL, 0, 0xff);
      gl.stencilOp(gl.KEEP, gl.KEEP, gl.INCR);
      gl.depthMask(false);
      gl.uniform1f(block.u.uShadow, 1);
      paint(solid);
      gl.disable(gl.STENCIL_TEST);

      gl.depthMask(true);
      gl.uniform1f(block.u.uShadow, 0);
      paint(solid);
      gl.depthMask(false);
      paint(zones);
      paint(clear);
      if (land) {
        paintLand(land.clear, 1);
        land.fresh = false;
      }
      for (const [name] of attributes) gl.disableVertexAttribArray(block.a[name]);

      // Particles glow over everything behind them
      if (particles.length) {
        const points = new Float32Array(particles.length * 8);
        particles.forEach((p, i) => points.set([...p.p, ...p.c, 1 - p.age / p.life, p.size], i * 8));
        gl.useProgram(dot.p);
        gl.uniformMatrix4fv(dot.u.uViewProj, false, viewProj);
        gl.uniform1f(dot.u.uScale, h * 0.9);
        gl.bindBuffer(gl.ARRAY_BUFFER, dotBuffer);
        gl.bufferData(gl.ARRAY_BUFFER, points, gl.DYNAMIC_DRAW);
        const layout = [['aPos', 3, 0], ['aColor', 4, 3], ['aSize', 1, 7]];
        for (const [name, size, offset] of layout) {
          gl.enableVertexAttribArray(dot.a[name]);
          gl.vertexAttribPointer(dot.a[name], size, gl.FLOAT, false, 32, offset * 4);
        }
        // In daylight smoke has to darken what is behind it
        if (!land) gl.blendFunc(gl.SRC_ALPHA, gl.ONE);
        gl.drawArrays(gl.POINTS, 0, particles.length);
        for (const [name] of layout) gl.disableVertexAttribArray(dot.a[name]);
      }
      gl.depthMask(true);
    }

    function loop(now) {
      if (!alive) return;
      const dt = last === null ? 0 : Math.min(0.1, (now - last) / 1000);
      last = now;
      time += dt;
      if (options.autoRotate && now - touched > 3500) camera.az += dt * 0.09;
      update(dt);
      draw(dt);
      requestAnimationFrame(loop);
    }
    requestAnimationFrame(loop);

    function restart() {
      tick = 0; lastTick = -1; hold = 0; particles = []; walk = []; heading = [];
    }

    // ---- Where the camera should be ----

    /** Notes where the blocks and players are every few moments, so the camera can look ahead. */
    function scout() {
      const near = gather(15), far = land ? gather(28) : near;
      // What an attack does further off is worth a look when most of it is there
      const shown = survey => survey.samples.filter(s => s.blocks.length).length;
      return shown(far) > 2 * shown(near) ? far : near;
    }

    /** @param reach how far from the players something still counts in a film */
    function gather(reach) {
      const step = Math.max(data.every, 4);
      const samples = [];
      for (let t = 0; t < data.ticks; t += step) {
        const blocks = [], people = at(t).a.a.map(who => [who[0], 1, who[2], 1.2]);
        pose(t, (part, c, q, half) => {
          if (Math.hypot(c[0], c[2]) > 30 || c[1] > 26) return;
          // A film has a sky full of things on their way, and what counts is what comes near
          if (land && (c[1] > 11 || c[1] < -6 || people.every(who => Math.hypot(c[0] - who[0], c[2] - who[2]) > reach))) return;
          if (c[1] > 3 && look(part.b).name === 'iron_chain') return; // ropes up to the sky
          blocks.push([c[0], Math.max(0, c[1]), c[2], Math.min(2, Math.max(...half))]);
        });
        samples.push({ blocks, people });
      }
      return { step, samples };
    }

    /** Frames everything that is about where it is now, or will be in the next second or so. */
    function aim(aspect) {
      const i = Math.floor(tick / survey.step);
      const near = survey.samples.slice(Math.max(0, i - 3), i + 9);
      const blocks = near.flatMap(s => s.blocks), people = near.flatMap(s => s.people);
      if (!people.length) return;
      const middle = (list, k) => {
        let low = Infinity, high = -Infinity;
        for (const p of list) { low = Math.min(low, p[k]); high = Math.max(high, p[k]); }
        return (low + high) / 2;
      };
      const all = blocks.length ? blocks : people;
      const heights = all.map(p => p[1]).sort((a, b) => a - b);
      goal.x = (middle(all, 0) + middle(people, 0)) / 2;
      goal.z = (middle(all, 2) + middle(people, 2)) / 2;
      // Halfway up to the tall things, so both they and the floor stay in view
      goal.y = Math.min(10, Math.max(0.9, heights[Math.floor(heights.length * 0.9)] * 0.48));

      const tall = Math.tan(FOV / 2), wide = tall * aspect;
      const sa = Math.sin(shown.az), ca = Math.cos(shown.az), se = Math.sin(camera.el), ce = Math.cos(camera.el);
      const need = ([x, y, z, r]) => {
        const px = x - goal.x, py = y - goal.y, pz = z - goal.z;
        const depth = px * sa * ce + py * se + pz * ca * ce;
        const across = Math.abs(px * ca - pz * sa) + r;
        const up = Math.abs(-px * sa * se + py * ce - pz * ca * se) + r;
        return depth + Math.max(across / (wide * 0.84), up / (tall * 0.74));
      };
      // Players always fit; a few stray blocks may fall outside rather than push the camera far off
      const needs = blocks.map(need).sort((a, b) => a - b);
      const enough = needs.length ? needs[Math.floor((needs.length - 1) * 0.985)] : 0;
      goal.dist = Math.min(40, Math.max(10, enough, ...people.map(need)));
    }

    return {
      load(next) {
        const first = !data;
        data = next;
        // What has not moved since the picture before is only a 1 in the file
        if (data.film) {
          data.frames.forEach((frame, i) => frame.b.forEach((state, k) => { if (state === 1) frame.b[k] = data.frames[i - 1].b[k]; }));
        }
        land = null;
        if (data.land) layLand(data.land);
        screen.classList.toggle('dawn', Boolean(land));
        phase.hidden = Boolean(land);
        restart();
        survey = scout();
        if (first || options.reframe) {
          camera.az = land ? -0.7 : Math.PI + 0.62;
          camera.el = land ? 0.4 : 0.55;
          camera.zoom = 1;
        }
        aim(Math.max(0.5, canvas.clientWidth / Math.max(1, canvas.clientHeight)));
        if (first) Object.assign(shown, goal, { dist: goal.dist * 1.7, az: camera.az }); // swoop in
        playing = true;
      },
      play() {
        if (data && tick >= data.ticks - 1) restart();
        playing = true;
      },
      pause() { playing = false; hold = 0; },
      seek(t) {
        if (!data) return;
        tick = Math.min(data.ticks - 1, Math.max(0, t));
        lastTick = -1;
        hold = 0;
        particles = [];
      },
      restart() { restart(); playing = true; },
      get playing() { return playing; },
      get speed() { return speed; },
      set speed(v) { speed = v; },
      destroy() {
        alive = false;
        gl.getExtension('WEBGL_lose_context')?.loseContext();
        screen.replaceChildren();
      }
    };
  }

  function cssColour(text) {
    const value = text.trim();
    if (value.startsWith('#')) return rgb(parseInt(value.slice(1), 16));
    const numbers = value.match(/[\d.]+/g);
    if (!numbers) return [0.9, 0.53, 0.23];
    // color(srgb r g b) already counts from 0 to 1
    const scale = value.startsWith('color(') ? 1 : 255;
    return numbers.slice(0, 3).map(n => Number(n) / scale);
  }

  window.CCPreview = { create };
})();
