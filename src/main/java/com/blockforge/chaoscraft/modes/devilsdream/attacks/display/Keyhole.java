package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Three doors, and something looking through whichever keyhole starts to glow. Get a toy block between
 * yourself and that door before the eye opens. The block you hid behind is smashed, so read it all again.
 */
final class Keyhole extends NightHunt {
    private static final float[][] DOORS = {{0, 11}, {-11, 0}, {11, 0}};
    private static final float[] CORNERS = {0.75f, -0.75f, 2.35f, -2.35f, 3.14f, 1.95f};
    private static final String[] PAINT = {"red_terracotta", "blue_terracotta", "lime_terracotta",
            "yellow_terracotta", "magenta_terracotta", "cyan_terracotta"};

    private Bone[] doors, eyes, glows, blocks;
    private int looks, count, warnFor, period, first, smashed = -1;
    private int[] which;
    private float[][] places;
    private int[] back;

    @Override
    protected void build() {
        looks = Math.round(stage.option("looks"));
        count = Math.round(stage.option("blocks"));
        warnFor = Math.max(46, ticks(stage.option("notice-ticks")));
        period = warnFor + 12 + ticks(40);
        first = stage.warn();
        which = new int[looks];
        int last = -1;
        for (int i = 0; i < looks; i++) {
            int door = stage.random.nextInt(3);
            if (door == last) door = (door + 1) % 3;
            which[i] = last = door;
        }
        float s = Math.max(0.9f, Math.min(1.3f, stage.size()));

        doors = bones(3);
        eyes = bones(3);
        glows = bones(3);
        for (int i = 0; i < 3; i++) {
            box(doors[i], "crimson_planks", -1.45f, 3, 0, 1.7f, 6, 0.4f);
            box(doors[i], "crimson_planks", 1.45f, 3, 0, 1.7f, 6, 0.4f);
            box(doors[i], "crimson_planks", 0, 4.9f, 0, 1.2f, 2.2f, 0.4f);
            box(doors[i], "crimson_planks", 0, 0.75f, 0, 1.2f, 1.5f, 0.4f);
            box(doors[i], "stripped_crimson_hyphae", -2.55f, 3.1f, 0, 0.5f, 6.2f, 0.6f);
            box(doors[i], "stripped_crimson_hyphae", 2.55f, 3.1f, 0, 0.5f, 6.2f, 0.6f);
            box(doors[i], "stripped_crimson_hyphae", 0, 6.25f, 0, 5.6f, 0.5f, 0.6f);
            box(doors[i], "black_concrete", 0, 2.65f, 0.5f, 1.4f, 2.4f, 0.1f);
            disc(doors[i], "gold_block", 0.18f, 0.18f, 3.85f, 3);
            box(doors[i], "gold_block", -0.62f, 2.9f, -0.22f, 0.12f, 1.9f, 0.08f);
            box(doors[i], "gold_block", 0.62f, 2.9f, -0.22f, 0.12f, 1.9f, 0.08f);
            wheel(eyes[i], "smooth_quartz", 0, 0, 0, 0.62f, 0.2f);
            wheel(eyes[i], "red_concrete", 0, 0, -0.14f, 0.32f, 0.1f);
            box(eyes[i], "black_concrete", 0, 0, -0.22f, 0.12f, 0.45f, 0.06f);
            box(glows[i], "shroomlight", 0, 2.65f, 0.32f, 1.2f, 2.3f, 0.1f);
        }
        blocks = bones(count);
        places = new float[count][];
        back = new int[count];
        int turn = stage.random.nextInt(CORNERS.length);
        for (int i = 0; i < count; i++) {
            places[i] = polar(CORNERS[(i + turn) % CORNERS.length], 5.6f);
            Bone b = blocks[i];
            box(b, PAINT[i % PAINT.length], 0, 1.3f, 0, 2.1f * s, 2.6f, 2.1f * s);
            box(b, "oak_planks", 0, 0.1f, 0, 2.2f * s, 0.2f, 2.2f * s);
            box(b, "oak_planks", 0, 2.55f, 0, 2.2f * s, 0.2f, 2.2f * s);
            for (int side = -1; side <= 1; side += 2) {
                box(b, "white_concrete", 0, 1.75f, side * 1.09f * s, 0.9f * s, 0.18f, 0.05f);
                box(b, "white_concrete", -0.36f * s, 1.3f, side * 1.09f * s, 0.18f, 1.0f, 0.05f);
                box(b, "white_concrete", 0.36f * s, 1.3f, side * 1.09f * s, 0.18f, 1.0f, 0.05f);
                box(b, "white_concrete", 0, 1.3f, side * 1.09f * s, 0.9f * s, 0.18f, 0.05f);
            }
        }
        hold(Fence.circle(0, 0, 9.5f));
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone block : blocks) if (block == bone) return true;
        return false;
    }

    private int knocks(int i) {
        return first + i * period;
    }

    private int opens(int i) {
        return knocks(i) + warnFor;
    }

    private int round(int t) {
        return t < first ? 0 : Math.min(looks - 1, (t - first) / period);
    }

    @Override
    public int duration() {
        return knocks(looks) + 10;
    }

    private boolean standing(int block, int t) {
        return t >= back[block];
    }

    private Vector3f eye(int door) {
        return new Vector3f(DOORS[door][0], 2.65f, DOORS[door][1]);
    }

    /** Where to stand so that a block is between you and the keyhole. */
    private float[] shadow(int block, int door) {
        float dx = places[block][0] - DOORS[door][0], dz = places[block][1] - DOORS[door][1];
        float length = (float) Math.hypot(dx, dz);
        return new float[]{places[block][0] + dx / length * 1.9f, places[block][1] + dz / length * 1.9f};
    }

    @Override
    protected void run(int t, Frame f) {
        int i = round(t);
        int door = which[i];
        int since = t - knocks(i);
        boolean looking = since >= warnFor && since < warnFor + 12;
        if (looking) f.hit(new Hit.Gaze(eye(door), 0, 0, 16));

        // While the keyhole is dark, long fingers reach under the doors
        if (since == warnFor + 14 && i < looks - 1) {
            Actor prey = victim(i);
            int from = (door + 1 + stage.random.nextInt(2)) % 3;
            float dx = prey.pos.x - DOORS[from][0], dz = prey.pos.z - DOORS[from][1];
            float length = Math.max(1, (float) Math.hypot(dx, dz));
            threats.add(new Hit.Lane(DOORS[from][0], DOORS[from][1], DOORS[from][0] + dx / length * 24,
                    DOORS[from][1] + dz / length * 24, 1.1f, 0, 0.7f), t + Math.min(lead(), ticks(24)), 4);
        }
        // The block someone hid behind is smashed
        if (since == warnFor + 12) {
            double nearest = 3.5;
            smashed = -1;
            Actor prey = victim(i);
            for (int k = 0; k < count; k++) {
                if (standing(k, t) && prey.distanceXZ(places[k][0], places[k][1]) < nearest) {
                    nearest = prey.distanceXZ(places[k][0], places[k][1]);
                    smashed = k;
                }
            }
            if (smashed >= 0 && count > 3) {
                back[smashed] = t + period + warnFor;
                f.sound("block.wood.break", places[smashed][0], 1, places[smashed][1], 4, 0.5f);
                f.particle("EXPLOSION", places[smashed][0], 1.5f, places[smashed][1], 6, 1);
            }
        }

        float rise = smooth(t / 22f);
        for (int d = 0; d < 3; d++) {
            double heading = Math.atan2(DOORS[d][0], DOORS[d][1]);
            boolean chosen = d == door && since >= 0 && since < warnFor + 12;
            float shake = chosen && since < warnFor && since % 14 < 4 ? sin(t * 2.6f) * 0.03f : 0;
            put(f, doors[d], DOORS[d][0], -7 * (1 - rise), DOORS[d][1]).rotY(heading + shake);
            float lid = chosen ? smooth((since - warnFor + 6) / 6f) : 0;
            float inX = -DOORS[d][0] / 11f, inZ = -DOORS[d][1] / 11f;
            put(f, eyes[d], DOORS[d][0] - inX * 0.3f, 2.65f - 7 * (1 - rise), DOORS[d][1] - inZ * 0.3f)
                    .rotY(heading).scale(1, Math.max(0.05f, lid), 1);
            if (!chosen || since < 6) hide(f, glows[d]);
            else put(f, glows[d], DOORS[d][0], 0, DOORS[d][1]).rotY(heading);
        }
        for (int k = 0; k < count; k++) {
            Frame.State block = put(f, blocks[k], places[k][0], -3 * (1 - rise), places[k][1]);
            if (!standing(k, t)) block.hide();
            else if (back[k] == t) f.particle("POOF", places[k][0], 1, places[k][1], 20, 0.8f);
        }

        float inX = -DOORS[door][0] / 11f, inZ = -DOORS[door][1] / 11f;
        float kx = DOORS[door][0] + inX * 0.5f, kz = DOORS[door][1] + inZ * 0.5f;
        if (since == 0) {
            f.sound("entity.zombie.attack_wooden_door", kx, 3, kz, 3, 0.5f);
            f.notice("Hide from the glowing keyhole", 0xFFB040);
        }
        if (since > 0 && since < warnFor) {
            if (since % 8 == 0) f.sound("block.note_block.basedrum", kx, 2, kz, 3, 0.5f + since / (float) warnFor);
            if (since % 4 == 0) {
                float reach = since / (float) warnFor * 10;
                for (int k = -2; k <= 2; k++) {
                    f.dust(0xFF9030, kx + inX * reach - inZ * k * reach * 0.3f, 2.2f, kz + inZ * reach + inX * k * reach * 0.3f,
                            1, 0.1f, 1.2f);
                }
            }
        }
        if (since == warnFor) {
            f.sound("entity.elder_guardian.curse", kx, 3, kz, 3, 1.2f);
            f.sound("entity.warden.sonic_charge", kx, 3, kz, 3, 1.6f);
        }
        if (looking) {
            for (int k = 1; k <= 8; k++) {
                for (int a = -3; a <= 3; a++) {
                    double heading = Math.atan2(inX, inZ) + a * 0.22;
                    f.dust(0xFF2020, kx + sin(heading) * k * 2.2f, 1.2f, kz + cos(heading) * k * 2.2f, 1, 0.3f, 1.4f);
                }
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 24;
    }

    @Override
    protected Coach wish(int t, Actor me) {
        int i = round(t);
        int since = t - knocks(i);
        if (since < 0 || since >= warnFor + 12) {
            return Coach.NONE;
        }
        int door = which[i];
        float[] best = null;
        double near = Double.MAX_VALUE;
        for (int k = 0; k < count; k++) {
            if (!standing(k, t)) continue;
            float[] spot = shadow(k, door);
            if (Math.hypot(spot[0], spot[1]) > 9.4f) continue;
            double away = me.distanceXZ(spot[0], spot[1]);
            if (away < near) {
                near = away;
                best = spot;
            }
        }
        return best == null ? Coach.NONE : Coach.run(best[0], best[1], "Hide behind the block");
    }
}
