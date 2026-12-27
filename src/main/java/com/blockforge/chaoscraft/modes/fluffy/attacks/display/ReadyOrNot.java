package com.blockforge.chaoscraft.modes.fluffy.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import org.joml.Vector3f;

/**
 * Hide and seek with a teddy the size of a tower. He counts with his paws over his eyes, then looks: be
 * behind a toy block stack. Every hiding place gets knocked over once he has seen it used, and he
 * stamps while he counts so you cannot sit still behind one.
 */
final class ReadyOrNot extends DodgeScript {
    private static final float SEEK = 12;
    private static final float BLOCKS = 4.6f;
    private static final float YARD = 9;
    private static final float WIDE = 1.9f;

    private Bone teddy, head, edge;
    private Bone[] paws, towers;
    private int towerCount, rounds, count;
    private float offset;
    private int[] peek, fallen;
    private float[] side;

    @Override
    protected void build() {
        towerCount = Math.round(stage.option("towers"));
        rounds = Math.min(Math.round(stage.option("rounds")), towerCount - 1);
        count = Math.max(40, Math.round(stage.option("count-ticks") / stage.speed()));
        offset = stage.random.nextFloat() * 6.28f;
        peek = new int[rounds];
        side = new float[rounds];
        int at = stage.warn() + count;
        int last = -1;
        for (int r = 0; r < rounds; r++) {
            peek[r] = at + stage.random.nextInt(13) - 4;
            at += count + 40;
            int k = stage.random.nextInt(towerCount);
            if (k == last) k = (k + 1 + stage.random.nextInt(towerCount - 1)) % towerCount;
            last = k;
            // He always looks from between two stacks, never straight down one
            side[r] = offset + (k + 0.5f) * 6.2832f / towerCount;
        }
        teddy = bone();
        FluffyShapes.ball(teddy, "brown_wool", 0, 2.4f, 0, 2.3f);
        FluffyShapes.ball(teddy, "white_wool", 0, 2.3f, 1.3f, 1.2f);
        for (int s = -1; s <= 1; s += 2) {
            FluffyShapes.ball(teddy, "brown_wool", s * 1.5f, 0.6f, 0.9f, 0.85f);
        }
        head = bone();
        FluffyShapes.teddyHead(head, 0, 1.7f, "brown_wool", "white_wool");
        paws = new Bone[2];
        for (int i = 0; i < 2; i++) {
            paws[i] = bone();
            FluffyShapes.ball(paws[i], "brown_wool", 0, 0, 0, 0.75f);
            FluffyShapes.add(paws[i], "white_wool", 0, 0, 0.7f, 0.7f, 0.7f, 0.25f);
        }
        String[] colours = {"red_concrete", "yellow_concrete", "lime_concrete", "light_blue_concrete",
                "orange_concrete", "magenta_concrete"};
        towers = new Bone[towerCount];
        fallen = new int[towerCount];
        for (int i = 0; i < towerCount; i++) {
            fallen[i] = Integer.MAX_VALUE;
            towers[i] = bone();
            for (int level = 0; level < 3; level++) {
                towers[i].add(FluffyShapes.box(colours[(i + level * 2) % 6], 0, 0.55f + level * 1.1f, 0, WIDE, 1.1f,
                        WIDE));
                towers[i].add(FluffyShapes.box("white_concrete", 0, 0.55f + level * 1.1f, 0, WIDE * 1.03f, 0.45f,
                        0.2f));
                towers[i].add(FluffyShapes.box("white_concrete", 0, 0.55f + level * 1.1f, 0, 0.2f, 0.45f,
                        WIDE * 1.03f));
            }
        }
        edge = bone();
        FluffyShapes.candyFence(edge, YARD);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return peek[rounds - 1] + 40;
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone tower : towers) if (tower == bone) return true;
        return false;
    }

    private float tx(int i) {
        return sin(offset + i * 6.2832 / towerCount) * BLOCKS;
    }

    private float tz(int i) {
        return cos(offset + i * 6.2832 / towerCount) * BLOCKS;
    }

    private int round(int t) {
        for (int r = 0; r < rounds; r++) if (t <= peek[r] + 4) return r;
        return rounds;
    }

    private Vector3f eye(int r) {
        return new Vector3f(sin(side[r]) * SEEK, 4.4f, cos(side[r]) * SEEK);
    }

    /** The stamp while counting: a ripple from his feet that has to be hopped. */
    private float ripple(int r, int t) {
        int start = peek[r] - count + 14;
        float radius = 1.5f + (t - start) * 0.3f;
        return t < start || radius > 24 ? -1 : radius;
    }

    @Override
    protected void frame(int t, Frame f) {
        int r = Math.min(rounds - 1, round(t));
        int left = peek[r] - t;
        float rise = smooth(t / 18f);
        // Stroll round to the next side during the first part of the count
        float from = r == 0 ? side[0] : side[r - 1];
        float walk = smooth(clamp01((t - (r == 0 ? 0 : peek[r - 1] + 8)) / 28f));
        float angle = from + wrap(side[r] - from) * walk;
        float x = sin(angle) * SEEK, z = cos(angle) * SEEK;
        float face = angle + (float) Math.PI;
        boolean looking = left <= 0 && left > -5;
        float open = left > 10 ? 0 : left > -10 ? clamp01((10 - left) / 10f) : 0;
        float step = walk > 0 && walk < 1 ? Math.abs(sin(t * 0.7)) * 0.4f : 0;

        f.bone(teddy).at(x, step - 7 * (1 - rise), z).rotY(face);
        f.bone(head).at(x, 5.0f + step - 7 * (1 - rise), z).rotY(face);
        for (int i = 0; i < 2; i++) {
            float s = i == 0 ? -1 : 1;
            float out = s * (0.75f + open * 1.7f);
            float fx = x + cos(face) * out + sin(face) * 1.9f;
            float fz = z - sin(face) * out + cos(face) * 1.9f;
            f.bone(paws[i]).at(fx, 5.3f - open * 1.6f + step - 7 * (1 - rise), fz).rotY(face);
        }
        for (int i = 0; i < towerCount; i++) {
            Frame.State tower = f.bone(towers[i]).at(tx(i), -4 * (1 - rise), tz(i));
            int into = t - fallen[i];
            if (into > 16) tower.hide();
            else if (into > 0) tower.rotX(into * 0.11).at(tx(i), -into * 0.12f, tz(i));
        }
        f.bone(edge).at(0, -1.4f * (1 - rise), 0);

        if (t < peek[rounds - 1] + 6) {
            float radius = ripple(r, t);
            if (radius > 0) {
                f.hit(new Hit.Ring(sin(side[r]) * SEEK, cos(side[r]) * SEEK, radius, 0.55f, 0, 0.55f));
                for (int i = 0; i < 40; i++) {
                    double a = Math.PI * 2 * i / 40;
                    float px = sin(side[r]) * SEEK + sin(a) * radius, pz = cos(side[r]) * SEEK + cos(a) * radius;
                    if (Math.hypot(px, pz) < YARD) f.dust(0xC08050, px, 0.2f, pz, 1, 0.1f, 1.5f);
                }
            }
            if (t == peek[r] - count + 14) {
                f.sound("entity.ravager.step", sin(side[r]) * SEEK, 0, cos(side[r]) * SEEK, 3f, 0.6f);
            }
        }
        if (round(t) < rounds) {
            if (left > 0 && left % (count / 4) == 0) {
                f.sound("block.note_block.bass", x, 5, z, 4f, 0.6f);
                f.notice(left > count / 2 ? "Three..." : left > count / 4 ? "Two..." : "One...", 0xFFD84A);
            }
            if (left == 10) f.sound("entity.panda.pre_sneeze", x, 5, z, 4f, 0.6f);
            if (looking) {
                f.hit(new Hit.Gaze(eye(r), 0, 0, YARD + 1));
                if (left == 0) {
                    f.sound("entity.warden.sonic_boom", x, 5, z, 2f, 1.6f);
                    f.notice("Peekaboo!", 0xFF4F9A);
                    for (int i = 0; i < 2; i++) f.particle("FLASH", x * 0.85f, 5, z * 0.85f, 1, 0);
                    // Knock over the stack the seeker saw being used
                    int used = -1;
                    for (int i = 0; i < towerCount; i++) {
                        if (fallen[i] == Integer.MAX_VALUE && (used < 0 || stage.target.distanceXZ(tx(i), tz(i))
                                < stage.target.distanceXZ(tx(used), tz(used)))) used = i;
                    }
                    if (used >= 0 && r < rounds - 1) fallen[used] = t + 8;
                }
            }
            if (left > 0 && t % 4 == 0) {
                // Sparkles mark the shadow behind each stack
                for (int i = 0; i < towerCount; i++) {
                    if (fallen[i] != Integer.MAX_VALUE) continue;
                    float[] spot = hiding(r, i);
                    f.dust(0x66FF99, spot[0], 0.2f, spot[1], 3, 0.25f, 1.2f);
                }
            }
        }
        for (int i = 0; i < towerCount; i++) {
            if (t == fallen[i] + 1) {
                f.sound("block.bamboo_wood.break", tx(i), 1, tz(i), 3f, 0.5f);
                f.particle("POOF", tx(i), 1.5f, tz(i), 30, 1.0f);
            }
        }
    }

    private float[] hiding(int r, int tower) {
        Vector3f eye = eye(r);
        float dx = tx(tower) - eye.x, dz = tz(tower) - eye.z, far = (float) Math.hypot(dx, dz);
        return new float[]{tx(tower) + dx / far * 1.6f, tz(tower) + dz / far * 1.6f};
    }

    @Override
    public Coach coach(int t, Actor me) {
        int r = round(t);
        if (r >= rounds) return Coach.NONE;
        float[] best = null;
        for (int i = 0; i < towerCount; i++) {
            // A stack still counts until he has finished looking
            if (fallen[i] != Integer.MAX_VALUE && fallen[i] <= t + 3) continue;
            float[] spot = hiding(r, i);
            if (best == null || me.distanceXZ(spot[0], spot[1]) < me.distanceXZ(best[0], best[1])) best = spot;
        }
        if (best == null) return Coach.NONE;
        Coach go = Coach.run(best[0], best[1], "Hide!");
        float radius = ripple(r, t + 2);
        float from = me.distanceXZ(sin(side[r]) * SEEK, cos(side[r]) * SEEK);
        if (radius > 0 && from - radius > -0.3f && from - radius < 0.9f && me.air <= 0.001f) go = go.andJump();
        return go;
    }
}
