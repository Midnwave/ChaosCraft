package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A warder the size of a house dozes on a stool, dropping keys off his belt onto you. Move from under them
 * while he sleeps. The moment his eyes open, do not move a muscle.
 */
public class SleepingWarder extends Reflex {
    private static final float SEAT = 9;

    private int awake, fall, cycle;
    private int[] starts;
    private float[][][] keys;
    private Bone body, head, lids, eyes, stool;
    private final Bone[] falling = new Bone[2];

    @Override
    protected void build() {
        int naps = Math.round(stage.option("stirrings"));
        awake = Math.round(stage.option("awake-ticks"));
        fall = beat(18, 16);
        cycle = beat(52, 2 * fall + 14);
        starts = new int[naps];
        keys = new float[naps][2][];
        for (int i = 0; i < naps; i++) starts[i] = stage.warn() + i * (cycle + awake + 4);
        float s = clampSize(0.8f, 1.2f);

        stool = bone();
        Gear.box(stool, "dark_oak_planks", 0, 1.3f, SEAT, 3.2f * s, 0.35f, 2.0f);
        for (int x = -1; x <= 1; x += 2) Gear.box(stool, "dark_oak_log", x * 1.3f * s, 0.6f, SEAT, 0.4f, 1.2f, 0.4f);
        body = bone();
        Gear.box(body, "gray_wool", 0, 2.9f * s, SEAT, 2.6f * s, 2.8f * s, 1.6f);
        Gear.box(body, "black_wool", 0, 1.75f * s, SEAT, 2.7f * s, 0.4f, 1.7f);
        Gear.box(body, "gold_block", 0, 1.75f * s, SEAT - 0.9f, 0.6f, 0.45f, 0.15f);
        for (int x = -1; x <= 1; x += 2) {
            Gear.beam(body, "gray_wool", x * 1.55f * s, 3.9f * s, SEAT, x * 1.1f * s, 1.9f * s, SEAT - 1.3f, 0.65f);
            Gear.box(body, "terracotta", x * 1.0f * s, 1.8f * s, SEAT - 1.4f, 0.6f, 0.45f, 0.6f);
            Gear.beam(body, "black_wool", x * 0.75f * s, 1.5f * s, SEAT, x * 0.9f * s, 1.4f, SEAT - 1.9f, 0.8f);
            Gear.box(body, "black_concrete", x * 0.9f * s, 0.35f, SEAT - 2.0f, 0.9f, 0.7f, 1.2f);
            Gear.box(body, "black_wool", x * 0.9f * s, 0.95f, SEAT - 1.85f, 0.7f, 1.0f, 0.7f);
        }
        // The key ring at his belt
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * 2 * i / 10;
            Gear.box(body, "iron_block", 1.35f * s + cos(a) * 0.4f, 1.4f * s + sin(a) * 0.4f, SEAT - 0.95f,
                    0.14f, 0.24f, 0.14f).rotZ(a);
        }
        head = bone();
        Gear.box(head, "terracotta", 0, 0, 0, 1.6f * s, 1.5f * s, 1.4f);
        Gear.box(head, "polished_blackstone", 0, 0.95f * s, 0, 1.8f * s, 0.45f, 1.6f);
        Gear.box(head, "polished_blackstone", 0, 0.8f * s, -0.85f, 1.3f * s, 0.14f, 0.4f);
        Gear.box(head, "gold_block", 0, 0.98f * s, -0.82f, 0.35f, 0.35f, 0.08f);
        Gear.box(head, "brown_wool", 0, -0.3f * s, -0.74f, 1.0f * s, 0.25f, 0.16f);
        Gear.box(head, "brown_concrete", 0, -0.05f * s, -0.78f, 0.35f, 0.35f, 0.2f);
        lids = bone();
        eyes = bone();
        for (int x = -1; x <= 1; x += 2) {
            Gear.box(lids, "black_concrete", x * 0.4f * s, 0.18f * s, -0.72f, 0.45f, 0.09f, 0.06f);
            Gear.box(eyes, "white_concrete", x * 0.4f * s, 0.2f * s, -0.72f, 0.45f, 0.36f, 0.06f);
            Gear.box(eyes, "redstone_block", x * 0.4f * s, 0.2f * s, -0.77f, 0.22f, 0.24f, 0.06f).glow(0xFF2020);
        }
        for (int i = 0; i < falling.length; i++) {
            falling[i] = bone();
            Gear.key(falling[i], 1.7f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 6);
    }

    @Override
    public int duration() {
        return starts[starts.length - 1] + cycle + awake + 14;
    }

    private int wakes(int i) {
        return starts[i] + cycle;
    }

    /** When key k of nap i is let go. The second lands just before he wakes. */
    private int drops(int i, int k) {
        return k == 0 ? starts[i] + 4 : wakes(i) - 5 - fall;
    }

    private boolean isAwake(int t) {
        for (int i = 0; i < starts.length; i++) {
            if (t >= wakes(i) && t < wakes(i) + awake) return true;
        }
        return false;
    }

    private Hit keyZone(int i, int k) {
        return new Hit.Circle(keys[i][k][0], keys[i][k][1], 1.2f, 0, 2.5f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < starts.length; i++) {
            for (int k = 0; k < 2; k++) {
                int land = drops(i, k) + fall;
                if (keys[i][k] != null && t >= land && t < land + 2) hits.add(keyZone(i, k));
            }
        }
        if (isAwake(t)) hits.add(new Hit.Motion(0, 0, 14));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        float rise = smooth(t / 20f);
        put(f, stool, 0, -6 * (1 - rise), 0);
        put(f, body, 0, -6 * (1 - rise) + (isAwake(t) ? 0 : 0.08f * sin(t * 0.14)), 0);
        float nod = 1, stir = 0;
        for (int i = 0; i < starts.length; i++) {
            int w = wakes(i);
            float up = smooth((t - w + 10) / 10f) * (1 - smooth((t - w - awake) / 8f));
            nod = Math.min(nod, 1 - up);
            if (t >= w - 12 && t < w) stir = 1;
            if (t == w - 12) {
                f.sound("entity.zombie.ambient", 0, 5, SEAT, 3f, 0.5f);
                f.notice("He is stirring... get ready to freeze", 0xFFCC40);
            }
            if (t == w) {
                f.sound("block.bell.use", 0, 5, SEAT, 3f, 0.6f);
                f.sound("entity.warden.listening", 0, 5, SEAT, 3f, 0.8f);
                f.notice("FREEZE!", 0xFF2020);
            }
            if (t == w + awake) f.sound("entity.villager.no", 0, 5, SEAT, 2f, 0.6f);
            for (int k = 0; k < 2; k++) {
                if (t == drops(i, k)) {
                    keys[i][k] = ahead(fall, 0, 0, 5.8f);
                    replan();
                    f.sound("block.chain.break", keys[i][k][0], 7, keys[i][k][1], 2.5f, 1.4f);
                }
                if (keys[i][k] == null) continue;
                int land = drops(i, k) + fall;
                if (t >= drops(i, k) && t < land + 4) {
                    float u = clamp01((t - drops(i, k)) / (float) fall);
                    put(f, falling[k], keys[i][k][0], 0.2f + 9 * (1 - u * u), keys[i][k][1])
                            .rotY(t < land ? t * 0.3 : 0);
                    if (t < land) mark(f, t, keyZone(i, k), 0xFFB020);
                }
                if (t == land) {
                    f.sound("block.anvil.land", keys[i][k][0], 0.3f, keys[i][k][1], 2f, 1.6f);
                    f.particle("CRIT", keys[i][k][0], 0.4f, keys[i][k][1], 20, 0.7f);
                }
            }
        }
        float s = clampSize(0.8f, 1.2f);
        float y = 5.0f * s - 0.55f * nod - 6 * (1 - rise);
        float hz = SEAT - 0.3f * nod;
        put(f, head, 0, y, hz).rotX(-0.3f * nod).rotZ(0.12f * nod);
        if (isAwake(t)) {
            put(f, eyes, 0, y, hz);
            if (t % 4 == 0) f.dust(0xFF2020, 0, y + 0.3f, hz - 1, 8, 0.8f, 1.4f);
        } else if (stir == 0 || t % 4 < 2) {
            put(f, lids, 0, y, hz).rotX(-0.3f * nod).rotZ(0.12f * nod);
        }
        if (!isAwake(t) && stir == 0 && t % 16 == 0) {
            f.particle("NOTE", 1.2f, y + 1.3f, hz - 0.8f, 2, 0.4f);
            f.sound("entity.ravager.ambient", 0, y, hz, 0.7f, 0.5f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int k = 0; k <= 2; k++) {
            if (isAwake(t + k)) return new Coach(null, null, false, false, false, "Freeze!");
        }
        if (clear(t, me.pos.x, me.pos.z)) return Coach.NONE;
        float[] spot = nearest(me, (x, z) -> clear(t, x, z), 6);
        return spot == null ? Coach.NONE : Coach.run(spot[0], spot[1], "Out from under the key");
    }

    private boolean clear(int t, float x, float z) {
        if (Math.hypot(x, z) > 5.6) return false;
        for (int i = 0; i < starts.length; i++) {
            for (int k = 0; k < 2; k++) {
                if (keys[i][k] == null || t >= drops(i, k) + fall + 2) continue;
                if (Math.hypot(x - keys[i][k][0], z - keys[i][k][1]) < 1.65f) return false;
            }
        }
        return true;
    }
}
