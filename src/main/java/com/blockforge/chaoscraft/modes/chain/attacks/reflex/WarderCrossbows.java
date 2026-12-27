package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Four tower crossbows take turns at you and show their aim first. A purple line is at your head: duck it. An
 * orange one is at your waist, too low to duck and too high to jump: get off the line.
 */
public class WarderCrossbows extends Reflex {
    private static final float RING = 9;

    private int draw;
    private int[] fire, tower;
    private boolean[] high;
    private float[][] line;
    private final Bone[] bows = new Bone[4], posts = new Bone[4];
    private final Bone[] bolts = new Bone[3];
    private final float[] aim = new float[4];

    @Override
    protected void build() {
        int shots = Math.round(stage.option("bolts"));
        draw = beat(stage.option("draw-ticks"), 15);
        fire = new int[shots];
        tower = new int[shots];
        high = new boolean[shots];
        line = new float[shots][];
        int when = stage.warn() + draw;
        for (int i = 0; i < shots; i++) {
            fire[i] = when;
            tower[i] = i == 0 ? stage.random.nextInt(4) : (tower[i - 1] + 1 + stage.random.nextInt(3)) % 4;
            high[i] = i == 1 || (i > 1 && stage.random.nextBoolean());
            when += beat(24 - i, 13);
        }
        for (int i = 0; i < 4; i++) {
            float x = sin(Math.PI / 2 * i) * RING, z = cos(Math.PI / 2 * i) * RING;
            posts[i] = bone();
            Gear.post(posts[i], "dark_oak_log", x, z, 1.2f, 0.6f);
            bows[i] = crossbow();
            aim[i] = (float) (Math.PI / 2 * i + Math.PI);
        }
        for (int i = 0; i < bolts.length; i++) {
            bolts[i] = bone();
            Gear.box(bolts[i], "dark_oak_planks", 0, 0, 0, 0.12f, 0.12f, 1.5f);
            Gear.box(bolts[i], "iron_block", 0, 0, 0.85f, 0.26f, 0.26f, 0.35f).rotZ(Math.PI / 4);
            Gear.box(bolts[i], "white_wool", 0, 0, -0.7f, 0.4f, 0.04f, 0.35f);
            Gear.box(bolts[i], "white_wool", 0, 0, -0.7f, 0.04f, 0.4f, 0.35f);
        }
    }

    /** Stock, two swept arms, string and a loaded head, pointing along +z. */
    private Bone crossbow() {
        Bone bow = bone();
        Gear.box(bow, "dark_oak_planks", 0, 0, 0, 0.35f, 0.3f, 2.0f);
        for (int s = -1; s <= 1; s += 2) {
            Gear.beam(bow, "iron_block", 0, 0, 0.9f, s * 1.0f, 0, 0.55f, 0.2f);
            Gear.beam(bow, "iron_block", s * 1.0f, 0, 0.55f, s * 1.45f, 0, 0.05f, 0.16f);
            Gear.beam(bow, "iron_chain[axis=z]", s * 1.45f, 0, 0.05f, 0, 0.05f, -0.4f, 0.14f);
        }
        Gear.box(bow, "netherite_block", 0, 0.1f, 1.15f, 0.2f, 0.2f, 0.3f).rotZ(Math.PI / 4);
        return bow;
    }

    private float yOf(int i) {
        return high[i] ? 1.75f : 0.9f;
    }

    @Override
    public int duration() {
        return fire[fire.length - 1] + 18;
    }

    private Hit zone(int i) {
        float[] l = line[i];
        return high[i] ? new Hit.Lane(l[0], l[1], l[2], l[3], 0.8f, 1.55f, 2.1f)
                : new Hit.Lane(l[0], l[1], l[2], l[3], 1.5f, 0.55f, 1.35f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < fire.length; i++) {
            if (line[i] != null && t >= fire[i] && t < fire[i] + 2) hits.add(zone(i));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        for (int i = 0; i < fire.length; i++) {
            float tx = sin(Math.PI / 2 * tower[i]) * RING, tz = cos(Math.PI / 2 * tower[i]) * RING;
            if (t == fire[i] - draw) {
                float[] to = ahead(draw + 1);
                float dx = to[0] - tx, dz = to[1] - tz;
                float far = Math.max(1, (float) Math.hypot(dx, dz));
                line[i] = new float[]{tx, tz, to[0] + dx / far * 6, to[1] + dz / far * 6};
                aim[tower[i]] = (float) Math.atan2(dx, dz);
                replan();
                f.sound("item.crossbow.loading_start", tx, 1.8f, tz, 3f, high[i] ? 1.4f : 0.6f);
                f.sound(high[i] ? "block.note_block.bell" : "block.note_block.basedrum", to[0], 1, to[1], 2f,
                        high[i] ? 1.6f : 0.6f);
            }
            if (line[i] == null) continue;
            if (t < fire[i]) {
                mark(f, t, zone(i), high[i] ? 0xAA44FF : 0xFF8800);
                if (t % 3 == 0) {
                    for (int k = 2; k <= 8; k++) {
                        float u = k / 9f;
                        f.dust(high[i] ? 0xAA44FF : 0xFF8800, lerp(line[i][0], line[i][2], u), yOf(i),
                                lerp(line[i][1], line[i][3], u), 1, 0.03f, 1.1f);
                    }
                }
                if (t == fire[i] - 6) f.sound("item.crossbow.loading_end", tx, 1.8f, tz, 3f, 1f);
            }
            if (t >= fire[i] - 1 && t < fire[i] + 3) {
                float u = clamp01((t - fire[i] + 1) / 3f);
                float x = lerp(line[i][0], line[i][2], u), z = lerp(line[i][1], line[i][3], u);
                put(f, bolts[i % bolts.length], x, yOf(i), z).rotY(aim[tower[i]]);
                f.particle("CRIT", x, yOf(i), z, 8, 0.15f);
            }
            if (t == fire[i]) f.sound("item.crossbow.shoot", tx, 1.8f, tz, 3f, 0.7f);
        }
        float rise = smooth(t / 14f);
        for (int i = 0; i < 4; i++) {
            float x = sin(Math.PI / 2 * i) * RING, z = cos(Math.PI / 2 * i) * RING;
            put(f, posts[i], 0, -1.6f * (1 - rise), 0);
            // Height of the bow follows the shot it is drawing
            float y = 1.5f;
            for (int k = 0; k < fire.length; k++) {
                if (tower[k] == i && t >= fire[k] - draw && t < fire[k] + 4) y = yOf(k);
            }
            put(f, bows[i], x, y - 2 * (1 - rise), z).rotY(aim[i]);
        }
    }

    @Override
    public int immunityTicks() {
        return 10;
    }
}
