package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Lock-up call. One of the four cells shows a green lamp: dash into it before the yard floor bursts. The
 * warder is not above changing their mind and lighting the cell next door instead.
 */
public class LightsOut extends Reflex {
    private static final float OUT = 3.6f, ROOM = 1.5f;
    private static final int SWITCH = 10, STAKES = 24;

    private int open;
    private int[] call, first, second, shown;
    private final Bone[] cells = new Bone[4], green = new Bone[4], dark = new Bone[4];
    private final Bone[] stakes = new Bone[STAKES];
    private final float[][] spots = new float[STAKES][];

    @Override
    protected void build() {
        int rounds = Math.round(stage.option("rounds"));
        open = beat(stage.option("open-ticks"), 36);
        call = new int[rounds];
        first = new int[rounds];
        second = new int[rounds];
        shown = new int[rounds];
        int last = -1;
        for (int i = 0; i < rounds; i++) {
            call[i] = stage.warn() + 6 + i * (SWITCH + open + beat(16, 12));
            int pick = stage.random.nextInt(last < 0 ? 4 : 3);
            if (last >= 0 && pick >= last) pick++;
            first[i] = pick;
            second[i] = stage.random.nextFloat() < 0.35f ? (pick + (stage.random.nextBoolean() ? 1 : 3)) % 4 : pick;
            last = second[i];
            shown[i] = -1;
        }
        for (int c = 0; c < 4; c++) {
            double a = Math.PI / 2 * c;
            float nx = sin(a), nz = cos(a), px = nz, pz = -nx;
            float cx = nx * OUT, cz = nz * OUT;
            cells[c] = bone();
            float back = 1.6f, side = 1.6f;
            Gear.bars(cells[c], cx + nx * back - px * side, cz + nz * back - pz * side, cx + nx * back + px * side,
                    cz + nz * back + pz * side, 2.6f, 0.55f);
            for (int s = -1; s <= 1; s += 2) {
                Gear.bars(cells[c], cx + nx * back + px * side * s, cz + nz * back + pz * side * s,
                        cx - nx * 0.9f + px * side * s, cz - nz * 0.9f + pz * side * s, 2.6f, 0.62f);
            }
            green[c] = lamp(cx + nx * 1.6f, cz + nz * 1.6f, "verdant_froglight", 0x30FF50);
            dark[c] = lamp(cx + nx * 1.6f, cz + nz * 1.6f, "black_concrete", -1);
        }
        for (int i = 0; i < STAKES; i++) {
            double a = Math.PI * 2 * i / STAKES;
            float r = i % 3 == 0 ? 1.2f : i % 3 == 1 ? 3.4f : 5.2f;
            spots[i] = new float[]{sin(a) * r, cos(a) * r};
            stakes[i] = bone();
            Gear.stake(stakes[i], 0, 0, 1.7f);
            Gear.stake(stakes[i], 0.45f, 0.3f, 1.2f);
            Gear.stake(stakes[i], -0.3f, 0.45f, 1.0f);
        }
        rail(fence(0));
    }

    private Bone lamp(float x, float z, String block, int glow) {
        Bone lamp = bone();
        Gear.box(lamp, "polished_blackstone", x, 2.85f, z, 0.75f, 0.18f, 0.75f);
        Gear.box(lamp, block, x, 3.25f, z, 0.55f, 0.6f, 0.55f).glow(glow);
        Gear.box(lamp, "polished_blackstone", x, 3.65f, z, 0.75f, 0.18f, 0.75f);
        return lamp;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 6);
    }

    @Override
    public int duration() {
        return call[call.length - 1] + SWITCH + open + 18;
    }

    private int burst(int i) {
        return call[i] + SWITCH + open;
    }

    private Hit yard(int cell) {
        double a = Math.PI / 2 * cell;
        return new Hit.Sector(sin(a) * OUT, cos(a) * OUT, ROOM, 14, (float) -Math.PI, (float) Math.PI, 0, 2.5f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < call.length; i++) {
            if (shown[i] >= 0 && t >= burst(i) && t < burst(i) + 3) hits.add(yard(shown[i]));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        float rise = smooth(t / 16f);
        int lit = -1;
        float up = 0;
        int where = -1;
        for (int i = 0; i < call.length; i++) {
            if (t == call[i] || t == call[i] + SWITCH && second[i] != first[i]) {
                boolean changed = t != call[i];
                shown[i] = changed ? second[i] : first[i];
                replan();
                double a = Math.PI / 2 * shown[i];
                f.sound("block.note_block.pling", sin(a) * OUT, 3, cos(a) * OUT, 3f, changed ? 1.9f : 1.4f);
                f.sound("block.iron_door.open", sin(a) * OUT, 1, cos(a) * OUT, 3f, 0.7f);
                f.notice(changed ? "No: THAT one!" : "Lock up! Into the green cell", 0x40FF60);
            }
            if (t >= call[i] && t < burst(i) + 3) {
                lit = shown[i];
                mark(f, t, new Hit.Ring(sin(Math.PI / 2 * lit) * OUT, cos(Math.PI / 2 * lit) * OUT, ROOM, 0.3f, 0, 0.5f),
                        0x30FF50);
                int left = burst(i) - t;
                if (left > 0 && left % (left > 14 ? 8 : 4) == 0) f.sound("block.note_block.hat", 0, 2, 0, 2f, 1f);
            }
            float u = smooth((t - burst(i) + 1) / 2f) * (1 - smooth((t - burst(i) - 6) / 4f));
            if (u > up) {
                up = u;
                where = shown[i];
            }
            if (t == burst(i)) {
                f.sound("item.trident.hit_ground", 0, 0.5f, 0, 3f, 0.5f);
                f.sound("block.anvil.land", 0, 0.5f, 0, 2f, 0.6f);
                for (int k = 0; k < STAKES; k += 3) f.particle("CRIT", spots[k + 1][0], 0.8f, spots[k + 1][1], 10, 0.5f);
            }
        }
        for (int c = 0; c < 4; c++) {
            put(f, cells[c], 0, -3 * (1 - rise), 0);
            put(f, c == lit ? green[c] : dark[c], 0, -4 * (1 - rise), 0);
        }
        if (up > 0.01f && where >= 0) {
            float cx = sin(Math.PI / 2 * where) * OUT, cz = cos(Math.PI / 2 * where) * OUT;
            for (int i = 0; i < STAKES; i++) {
                if (Math.hypot(spots[i][0] - cx, spots[i][1] - cz) < ROOM + 0.4f) continue;
                put(f, stakes[i], spots[i][0], 0, spots[i][1]).scale(1, up, 1);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 20;
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int i = 0; i < call.length; i++) {
            if (shown[i] < 0 || t >= burst(i) + 3) continue;
            double a = Math.PI / 2 * shown[i];
            float x = sin(a) * OUT, z = cos(a) * OUT;
            if (me.distanceXZ(x, z) < 0.5f) return Coach.NONE;
            return Coach.run(x, z, "Into the green cell");
        }
        return Coach.NONE;
    }
}
