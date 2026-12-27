package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The room is shrinking from above. Where the ceiling is bare beams it stops at your shoulders, so duck;
 * where it is hung with spikes they reach the floor, so be somewhere else first.
 */
final class CeilingPress extends DreamScript {
    private static final float TILE = 3.5f;

    private final Bone[] beams = new Bone[16];
    private final Bone[] spikes = new Bone[16];
    private Bone walls;
    private int presses, first, period;
    private boolean[][] spiked;

    @Override
    protected void build() {
        presses = Math.round(stage.option("presses"));
        first = stage.warn();
        period = lead() + ticks(40) + rest();
        spiked = new boolean[presses][];
        for (int i = 0; i < 16; i++) {
            beams[i] = bone();
            for (int k = -1; k <= 1; k++) {
                Dream.box(beams[i], "dark_oak_log[axis=x]", 0, 0.2f, k * 1.2f, TILE, 0.4f, 0.4f);
                Dream.box(beams[i], "nether_bricks", k * 1.2f, 0.55f, 0, 0.35f, 0.3f, TILE);
            }
            spikes[i] = bone();
            Dream.box(spikes[i], "polished_blackstone_bricks", 0, 2.35f, 0, TILE - 0.1f, 0.5f, TILE - 0.1f);
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    spikes[i].add(Dream.part("iron_block", x * 1.15f, 1.45f, z * 1.15f, 0.34f, 1.4f, 0.34f).rotY(PI / 4));
                    Dream.box(spikes[i], "iron_block", x * 1.15f, 0.45f, z * 1.15f, 0.2f, 0.7f, 0.2f);
                    Dream.box(spikes[i], "redstone_block", x * 1.15f, 0.06f, z * 1.15f, 0.09f, 0.14f, 0.09f);
                }
            }
        }
        walls = bone();
        for (int side = -1; side <= 1; side += 2) {
            for (int k = -1; k <= 1; k += 2) {
                Dream.box(walls, "crimson_hyphae", side * 7.3f, 4, k * 7.3f, 0.8f, 8, 0.8f);
                Dream.box(walls, "iron_chain[axis=y]", side * 7.3f, 8.6f, k * 7.3f, 0.6f, 1.4f, 0.6f);
            }
            Dream.box(walls, "crimson_stem", side * 7.3f, 8, 0, 0.5f, 0.5f, 15);
            Dream.box(walls, "crimson_stem", 0, 8, side * 7.3f, 15, 0.5f, 0.5f);
        }
        hold(Fence.box(0, 0, 6.7f, 6.7f));
    }

    private int pressAt(int i) {
        return first + lead() + i * period;
    }

    private int heldTicks() {
        return Math.max(8, ticks(14));
    }

    private static float[] centre(int tile) {
        return new float[]{(tile % 4 - 1.5f) * TILE, (tile / 4 - 1.5f) * TILE};
    }

    private static int tileOf(float x, float z) {
        int column = Math.max(0, Math.min(3, (int) Math.floor(x / TILE + 2)));
        int row = Math.max(0, Math.min(3, (int) Math.floor(z / TILE + 2)));
        return row * 4 + column;
    }

    /** Spikes over you and over half the room, with bare beam right next door. */
    private void arrange(int press) {
        int mine = tileOf(stage.target.pos.x, stage.target.pos.z);
        List<Integer> beside = new ArrayList<>();
        for (int tile = 0; tile < 16; tile++) {
            if (Math.abs(tile % 4 - mine % 4) + Math.abs(tile / 4 - mine / 4) == 1) beside.add(tile);
        }
        int safe = beside.get(stage.random.nextInt(beside.size()));
        List<Integer> rest = new ArrayList<>();
        for (int tile = 0; tile < 16; tile++) if (tile != mine && tile != safe) rest.add(tile);
        Collections.shuffle(rest, stage.random);
        spiked[press] = new boolean[16];
        spiked[press][mine] = true;
        int more = Math.min(12, 5 + press);
        for (int i = 0; i < more; i++) spiked[press][rest.get(i)] = true;
        replan();
    }

    @Override
    public int duration() {
        return pressAt(presses - 1) + heldTicks() + 18;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(16);
        for (int i = 0; i < presses; i++) {
            int into = t - pressAt(i);
            if (spiked[i] == null || into < 0 || into >= heldTicks()) continue;
            for (int tile = 0; tile < 16; tile++) {
                float[] c = centre(tile);
                float low = spiked[i][tile] ? 0 : 1.65f;
                if (spiked[i][tile] && into >= 5) continue;
                hits.add(new Hit.Rect(c[0], c[1], TILE / 2 - 0.05f, TILE / 2 - 0.05f, 0, low, 3));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int press = 0;
        while (press + 1 < presses && t >= pressAt(press + 1) - lead()) press++;
        if (t == pressAt(press) - lead()) arrange(press);
        float rise = smooth(t / 16f);
        put(f, walls, 0, -9 * (1 - rise), 0);
        int into = t - pressAt(press);
        boolean set = spiked[press] != null;
        // 0 up, 1 pressed
        float down = !set ? 0 : into < -10 ? 0.12f * smooth((into + lead()) / 10f)
                : into < 0 ? 0.12f + 0.88f * smooth((into + 10) / 10f)
                : into < heldTicks() ? 1 : 1 - smooth((into - heldTicks()) / 12f);
        for (int tile = 0; tile < 16; tile++) {
            float[] c = centre(tile);
            boolean spike = set && spiked[press][tile];
            float shudder = set && into < 0 && into > -lead() && spike ? sin(t * 2.8 + tile) * 0.05f : 0;
            Frame.State beam = put(f, beams[tile], c[0] + shudder, lerp(7.5f, 1.66f, down) + 9 * (1 - rise), c[1]);
            Frame.State spiky = put(f, spikes[tile], c[0] + shudder, lerp(6.0f, 0, down) + 9 * (1 - rise), c[1]);
            if (spike) beam.hide();
            else spiky.hide();
            if (spike && into == 0) f.particle("CRIT", c[0], 0.3f, c[1], 8, 1.2f);
        }
        if (set && t == pressAt(press) - lead()) {
            f.sound("block.piston.extend", 0, 6, 0, 3, 0.5f);
            f.notice("Spikes: move. Beams: duck", 0xC0C0D0);
        }
        if (set && into < 0 && into > -lead() && t % 7 == 0) f.sound("block.chain.place", 0, 6, 0, 3, 0.5f);
        if (into == 0) {
            f.sound("block.anvil.land", 0, 1, 0, 3, 0.5f);
            f.sound("block.piston.contract", 0, 1, 0, 3, 0.5f);
        }
        if (into == heldTicks()) f.sound("block.chain.break", 0, 3, 0, 3, 0.6f);
    }

    @Override
    public int immunityTicks() {
        return 18;
    }
}
