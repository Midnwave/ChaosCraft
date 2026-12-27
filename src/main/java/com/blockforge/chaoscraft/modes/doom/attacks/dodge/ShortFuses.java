package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Doomsday bombs thud down all around you, each with a different number of fuse lamps. Their blasts
 * cover the whole patch, so punch them out in order: the shortest fuse first.
 */
public class ShortFuses extends DoomZones {
    private static final int LAMPS = 3;

    private Bone[] bombs;
    private Bone[][] lamps;
    private Bone marker;
    private float[][][] spots;
    private boolean[][] defused;
    private int[] slot;
    private int waves, count;

    @Override
    protected void build() {
        waves = Math.round(stage.option("waves"));
        count = Math.round(stage.option("bombs"));
        spots = new float[waves][][];
        defused = new boolean[waves][count];
        slot = new int[waves * count];
        for (int w = 0; w < waves; w++) {
            List<Integer> order = new ArrayList<>();
            for (int k = 0; k < count; k++) order.add(k);
            java.util.Collections.shuffle(order, stage.random);
            for (int k = 0; k < count; k++) slot[w * count + k] = order.get(k);
        }
        bombs = new Bone[count];
        lamps = new Bone[count][LAMPS];
        for (int k = 0; k < count; k++) {
            bombs[k] = bone();
            for (Part part : Shapes.orb("coal_block", 0.75f)) {
                part.center.set(0, 0.75f, 0);
                bombs[k].add(part.ghost());
            }
            bombs[k].add(Kit.block("iron_block", 0, 0.75f, 0, 1.6f, 0.18f, 1.6f));
            bombs[k].add(Kit.block("netherite_block", 0, 1.6f, 0, 0.6f, 0.3f, 0.6f));
            bombs[k].add(Kit.block("red_concrete", 0, 0.75f, 0.73f, 0.5f, 0.5f, 0.1f));
            for (int i = 0; i < LAMPS; i++) {
                lamps[k][i] = bone();
                lamps[k][i].add(Kit.block("shroomlight", 0, 1.95f + i * 0.5f, 0, 0.36f, 0.36f, 0.36f));
            }
        }
        marker = bone();
        marker.add(Kit.block("redstone_block", 0, 0, 0, 0.4f, 0.4f, 0.4f).rotZ(Math.PI / 4).glow(0xFF2222));
        marker.add(Kit.block("redstone_block", 0, 0.55f, 0, 0.2f, 0.45f, 0.2f).glow(0xFF2222));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9.5f);
    }

    private int lands(int wave) {
        return Math.max(1, stage.warn() - 15) + wave * ticks(110);
    }

    private int explodes(int wave, int k) {
        return lands(wave) + ticks(40) + k * ticks(24);
    }

    private float distance() {
        return 5.5f * Math.min(1.25f, stage.size());
    }

    private float radius() {
        return distance() + 1.5f;
    }

    @Override
    public int duration() {
        return explodes(waves - 1, count - 1) + 16;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int w = 0; w < waves; w++) {
            if (spots[w] == null) continue;
            for (int k = 0; k < count; k++) {
                if (defused[w][k] || t < explodes(w, k) || t >= explodes(w, k) + 3) continue;
                hits.add(new Hit.Circle(spots[w][k][0], spots[w][k][1], radius(), 0, 3));
            }
        }
        return hits;
    }

    private boolean armed(int w, int k, int t) {
        return spots[w] != null && !defused[w][k] && t >= lands(w) + 4 && t < explodes(w, k);
    }

    @Override
    public void onStrike(String id, Actor by) {
        int w = id.charAt(4) - '0';
        int k = id.charAt(6) - '0';
        defused[w][k] = true;
        replan();
    }

    @Override
    protected void draw(int t, Frame f) {
        int wave = 0;
        while (wave < waves - 1 && t >= lands(wave + 1)) wave++;
        if (t == lands(wave)) {
            double turn = stage.random.nextDouble() * Kit.TAU;
            spots[wave] = new float[count][];
            // Around you, but never where the chain would stop you reaching one
            float[] middle = Kit.within(stage.target.pos.x, stage.target.pos.z, 0, 0, 2);
            for (int k = 0; k < count; k++) {
                double a = turn + Kit.TAU * slot[wave * count + k] / count;
                spots[wave][k] = Kit.within(middle[0] + sin(a) * distance(), middle[1] + cos(a) * distance(), 0, 0, 8.8f);
            }
            replan();
            sound(f, "entity.tnt.primed", stage.target.pos.x, stage.target.pos.z, 3f, 0.6f);
            if (wave == 0) f.notice("Punch the bombs: fewest lamps first", 0xFFAA33);
        }
        int soonest = -1;
        for (int k = 0; k < count; k++) {
            boolean here = spots[wave] != null && t >= lands(wave) && t < explodes(wave, k) + 2;
            float x = here ? spots[wave][k][0] : 0, z = here ? spots[wave][k][1] : 0;
            float drop = here ? clamp01((t - lands(wave)) / 6f) : 0;
            float y = 10 * (1 - drop * drop);
            boolean off = here && defused[wave][k];
            Frame.State body = put(f, bombs[k], x, off ? -0.7f : y, z).rotZ(off ? 0.5f : 0);
            if (!here) body.hide();
            float left = here ? (explodes(wave, k) - t) / (float) (explodes(wave, k) - lands(wave)) : 0;
            for (int i = 0; i < LAMPS; i++) {
                Frame.State lamp = put(f, lamps[k][i], x, y, z);
                boolean lit = here && !off && i <= k && (i < k || left > 0.12f || t % 4 < 2);
                if (!lit) lamp.hide();
            }
            if (here && !off) {
                if (soonest < 0) soonest = k;
                if (t % 4 == 0) burst(f, "SMALL_FLAME", x, 1.9f, z, 3, 0.1f);
                if (armed(wave, k, t)) f.target("bomb" + wave + "_" + k, x, 1 + ground, z, 0.9f);
            }
            if (here && t == explodes(wave, k) && !defused[wave][k]) {
                burst(f, "EXPLOSION_EMITTER", x, 1, z, 2, 1.5f);
                burst(f, "FLAME", x, 0.5f, z, 80, 3.5f);
                sound(f, "entity.generic.explode", x, z, 3f, 0.55f);
            }
            if (here && off && t % 6 == 0) burst(f, "SMOKE", x, 1.2f, z, 2, 0.3f);
        }
        if (soonest >= 0) {
            float x = spots[wave][soonest][0], z = spots[wave][soonest][1];
            put(f, marker, x, 3.8f + 0.2f * sin(t * 0.4), z).rotY(t * 0.2);
            int left = explodes(wave, soonest) - t;
            if (t % Math.max(3, left / 4) == 0) sound(f, "block.note_block.hat", x, z, 2.5f, left > 14 ? 1f : 1.8f);
        } else {
            f.bone(marker).hide();
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int w = 0; w < waves; w++) {
            for (int k = 0; k < count; k++) {
                if (!armed(w, k, t)) continue;
                float x = spots[w][k][0], z = spots[w][k][1];
                float away = me.distanceXZ(x, z);
                if (away <= 3.8f) {
                    return new Coach(null, null, false, false, false, "Punch it!").striking("bomb" + w + "_" + k);
                }
                return Coach.run(x + (me.pos.x - x) / away * 3.2f, z + (me.pos.z - z) / away * 3.2f,
                        "Get to the bomb with the fewest lamps");
            }
        }
        return Coach.NONE;
    }
}
