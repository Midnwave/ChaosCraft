package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The Hunt has marked whoever is most moonsick. The silver wolf takes aim, sets its line and cannot turn
 * from it, so put a standing stone between you and the wolf and let it break its head.
 */
final class MarkedPrey extends MoonJob {
    private static final float EDGE = 12;
    private static final float STONE = 5.6f;
    private static final float WIDE = 1.3f;
    private static final float WAVE = 0.3f;

    private static final class Charge {
        int born, lock, go;
        float fromX, fromZ, dirX, dirZ, far;
        int stone = -1;
        boolean counted;
        Actor prey;
    }

    private final float[][] stones = new float[4][];
    private final List<Charge> charges = new ArrayList<>();
    private final List<float[]> pulses = new ArrayList<>();
    private final Bone[] menhirs = new Bone[4];
    private Bone wolf, mark, henge;
    private int need, crashes, aim;
    private float pace, turn;

    @Override
    protected void make() {
        need = Math.round(stage.option("crashes"));
        aim = ticks(stage.option("aim-ticks"), 46);
        pace = 1f * stage.option("charge-speed") * clamp(stage.speed(), 0.8f, 1.25f);
        turn = stage.random.nextFloat() * TAU;
        float size = stage.size();
        for (int i = 0; i < 4; i++) {
            stones[i] = around(i, 4, STONE, turn);
            menhirs[i] = bone();
            menhirs[i].add(box("deepslate", 0, 1.3f, 0, 1.3f, 2.6f, 1.1f).rotY(0.2));
            menhirs[i].add(box("cobbled_deepslate", 0, 2.9f, 0, 1f, 0.7f, 0.9f).rotY(-0.3));
            menhirs[i].add(box("sea_lantern", 0, 1.8f, -0.58f, 0.2f, 0.9f, 0.08f));
        }
        wolf = bone();
        wolf.add(box("light_gray_concrete", 0, 1.1f, -0.1f, 1.2f * size, 1.1f * size, 2f * size));
        wolf.add(box("white_concrete", 0, 1.45f, 0.95f * size, 1.35f * size, 1.3f * size, 0.6f));
        wolf.add(box("light_gray_concrete", 0, 1.75f, 1.55f * size, 0.85f * size, 0.75f * size, 0.7f));
        wolf.add(box("gray_concrete", 0, 1.55f, 2.05f * size, 0.4f * size, 0.35f * size, 0.5f));
        for (int side = -1; side <= 1; side += 2) {
            wolf.add(box("light_gray_concrete", side * 0.3f * size, 2.35f, 1.45f * size, 0.22f, 0.55f, 0.2f));
            wolf.add(box("sea_lantern", side * 0.22f * size, 1.9f, 1.92f * size, 0.14f, 0.12f, 0.08f));
            wolf.add(box("white_concrete", side * 0.45f * size, 0.35f, 0.75f * size, 0.3f, 0.8f, 0.32f));
            wolf.add(box("white_concrete", side * 0.45f * size, 0.35f, -0.85f * size, 0.3f, 0.8f, 0.32f));
        }
        wolf.add(box("white_concrete", 0, 1.55f, -1.45f * size, 0.35f, 0.35f, 1.1f).rotX(0.5));
        mark = bone();
        for (int i = 0; i < 3; i++) {
            mark.add(box("iron_block", 0, 0, 0, 0.9f, 0.12f, 0.12f).rotY(PI * i / 3).rotZ(0.3));
        }
        henge = UniqueKit.henge(bone(), 13.6f, 12);
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    private int cycle() {
        return aim + 12 + 44;
    }

    @Override
    protected int window() {
        return Math.round(((need + 2) * cycle() + 40) * stage.speed());
    }

    @Override
    protected String task() {
        return "The wolf marks the most moonsick. Get a stone between you, so it crashes";
    }

    /** A wolf at the edge between two stones, well round from where the last one stood. */
    private void rise(int t) {
        Charge c = new Charge();
        c.born = t;
        c.lock = t + aim;
        c.go = c.lock + 12;
        c.prey = UniqueKit.heaviest(stage);
        float a = turn + PI / 4 + stage.random.nextInt(4) * PI / 2;
        c.fromX = sin(a) * EDGE;
        c.fromZ = cos(a) * EDGE;
        aimAt(c, c.prey.pos.x, c.prey.pos.z);
        charges.add(c);
    }

    private void aimAt(Charge c, float x, float z) {
        float dx = x - c.fromX, dz = z - c.fromZ;
        float length = (float) Math.max(0.01, Math.hypot(dx, dz));
        c.dirX = dx / length;
        c.dirZ = dz / length;
        c.far = 2 * EDGE;
        c.stone = -1;
        for (int i = 0; i < 4; i++) {
            float sx = stones[i][0] - c.fromX, sz = stones[i][1] - c.fromZ;
            float along = sx * c.dirX + sz * c.dirZ;
            float beside = Math.abs(sx * c.dirZ - sz * c.dirX);
            // It goes round a stone its prey is nowhere near: only one sheltered close behind catches it out
            if (along > 0 && beside < 1.15f && along - 1.2f < c.far && far(x, z, stones[i][0], stones[i][1]) < 4.5f) {
                c.far = along - 1.2f;
                c.stone = i;
            }
        }
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        Charge c = charges.isEmpty() ? null : charges.get(charges.size() - 1);
        if (c == null || t >= c.born + cycle()) {
            rise(t);
            f.sound("entity.wolf.angry_growl", 0, 2, 0, 5f, 0.6f);
            return;
        }
        if (t < c.lock) {
            aimAt(c, c.prey.pos.x, c.prey.pos.z);
        } else if (t == c.lock) {
            replan();
            f.sound("entity.wolf.ambient", c.fromX, 2, c.fromZ, 6f, 0.5f);
        }
        if (!c.counted && c.stone >= 0 && t >= c.go && (t - c.go) * pace >= c.far) {
            c.counted = true;
            crashes++;
            stage.release(c.prey);
            float x = stones[c.stone][0], z = stones[c.stone][1];
            pulses.add(new float[]{t + 4, x, z});
            replan();
            f.sound("block.anvil.land", x, 2, z, 6f, 0.6f);
            f.sound("entity.wolf.growl", x, 2, z, 5f, 1.6f);
            burst(f, x, 1.5f, z, 2.2f);
            f.notice("It broke on the stone: " + crashes + " of " + need, SILVER);
        }
    }

    @Override
    protected boolean done() {
        // Let the last wave roll out before it counts
        return crashes >= need && now >= pulses.get(pulses.size() - 1)[0] + 40;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Charge c : charges) {
            if (t < c.go || (c.lock > now && t >= c.go)) continue;
            float gone = (t - c.go) * pace;
            if (gone <= c.far) {
                hits.add(new Hit.Circle(c.fromX + c.dirX * gone, c.fromZ + c.dirZ * gone, WIDE, 0, 2.6f));
            }
        }
        for (float[] pulse : pulses) {
            float radius = (t - pulse[0]) * WAVE;
            // It starts clear of the stone, so nobody sheltering there is under it at once
            if (radius >= 1.4f && radius < 11) hits.add(new Hit.Ring(pulse[1], pulse[2], radius, 0.75f, 0, 0.55f));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float up = smooth(t / 24f);
        f.bone(henge).at(0, -4.5f * (1 - up), 0);
        for (int i = 0; i < 4; i++) {
            f.bone(menhirs[i]).at(stones[i][0], -3.5f * (1 - up), stones[i][1]).rotY(heading(stones[i][0], stones[i][1]));
        }
        Charge c = charges.isEmpty() ? null : charges.get(charges.size() - 1);
        if (c == null || succeeded()) {
            f.bone(wolf).hide();
            f.bone(mark).hide();
        } else {
            float gone = t < c.go ? 0 : Math.min(c.far, (t - c.go) * pace);
            float x = c.fromX + c.dirX * gone, z = c.fromZ + c.dirZ * gone;
            boolean stunned = c.counted;
            float grown = smooth((t - c.born) / 10f);
            float spent = !stunned && gone >= c.far ? smooth((t - c.go - c.far / pace) / 8f) : 0;
            f.bone(wolf).at(x, -2.5f * (1 - grown) + (t >= c.go && !stunned && gone < c.far
                            ? 0.4f * Math.abs(sin(t * 0.9f)) : 0), z)
                    .rotY((float) Math.atan2(c.dirX, c.dirZ)).rotZ(stunned ? 0.7f : 0)
                    .rotX(t >= c.lock && t < c.go ? -0.18f : 0).scale(1 - spent);
            f.bone(mark).at(c.prey.pos.x, 3.1f + 0.15f * sin(t * 0.2f), c.prey.pos.z).rotY(t * 0.1);
            if (t < c.go && t % 3 == 0) {
                float reach = Math.min(c.far, 2 * EDGE - 2);
                dustLine(f, t >= c.lock ? BLOOD : SILVER, c.fromX, 0.3f, c.fromZ,
                        c.fromX + c.dirX * reach, 0.3f, c.fromZ + c.dirZ * reach, 26);
                if (t >= c.lock) {
                    f.warn(new Hit.Lane(c.fromX, c.fromZ, c.fromX + c.dirX * reach, c.fromZ + c.dirZ * reach, WIDE * 2,
                            0, 2.6f), BLOOD);
                }
            }
            if (t == c.go) f.sound("entity.wolf.angry_growl", x, 2, z, 6f, 1.1f);
            if (t >= c.go && gone < c.far) {
                f.particle("CLOUD", x, 0.4f, z, 8, 0.4f);
                f.particle("END_ROD", x, 1.5f, z, 3, 0.4f);
            }
        }
        for (float[] pulse : pulses) {
            float radius = (t - pulse[0]) * WAVE;
            if (radius >= 1.4f && radius < 11 && t % 2 == 0) {
                dustRing(f, FROST, pulse[1], 0.2f, pulse[2], radius, Math.min(40, Math.round(radius * 5) + 6));
            }
        }
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 11, 4);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        Charge c = charges.isEmpty() ? null : charges.get(charges.size() - 1);
        if (c == null || c.prey != me && !c.prey.id.equals(me.id)) return Coach.NONE;
        float[] best = null;
        for (float[] stone : stones) {
            float dx = stone[0] - c.fromX, dz = stone[1] - c.fromZ;
            float length = (float) Math.hypot(dx, dz);
            float x = stone[0] + dx / length * 2.3f, z = stone[1] + dz / length * 2.3f;
            if (far(x, z, 0, 0) > 11 || length > 14) continue;
            float cost = me.distanceXZ(x, z);
            if (best == null || cost < best[0]) best = new float[]{cost, x, z};
        }
        return best == null ? Coach.NONE : Coach.run(best[1], best[2], "Behind a stone from the wolf");
    }
}
