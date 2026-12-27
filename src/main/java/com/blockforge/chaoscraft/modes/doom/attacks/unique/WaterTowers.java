package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomFree;
import org.joml.Vector3f;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Heat floods the whole floor. Knock a leg out from a water tower and the ground under its spill is
 * the only cool spot when the next flood comes, then it steams dry. Brands make your blows heavier,
 * and spending one that way burns it off.
 */
class WaterTowers extends DoomFree {
    private static final float YARD = 13;
    private static final float RING = 9.5f;

    private Bone[] legs, tanks, pools;
    private float[][] at, pool;
    private int[] tipped, hurt;
    private int surges, towers, punches;
    private final int[] struck = new int[6];
    private int now;

    @Override
    protected void build() {
        surges = Math.round(stage.option("surges"));
        punches = Math.round(stage.option("punches"));
        towers = surges + 1;
        at = new float[towers][];
        pool = new float[towers][];
        tipped = new int[towers];
        hurt = new int[towers];
        legs = new Bone[towers];
        tanks = new Bone[towers];
        pools = new Bone[towers];
        float turn = stage.random.nextFloat() * TAU;
        for (int i = 0; i < towers; i++) {
            double a = turn + TAU * i / towers;
            at[i] = new float[]{sin(a) * RING, cos(a) * RING};
            pool[i] = new float[]{sin(a) * (RING - 3), cos(a) * (RING - 3)};
            tipped[i] = -1;
            struck[i] = -100;
            legs[i] = bone();
            for (int c = 0; c < 4; c++) {
                float x = c % 2 == 0 ? -0.9f : 0.9f, z = c < 2 ? -0.9f : 0.9f;
                legs[i].add(Shapes.beam("stripped_spruce_log", new Vector3f(x * 1.2f, 0, z * 1.2f),
                        new Vector3f(x, 3.2f, z), 0.28f).ghost());
            }
            legs[i].add(block("iron_chain[axis=x]", 0, 1.6f, -0.95f, 2.0f, 0.3f, 0.3f));
            legs[i].add(block("waxed_copper_block", 0, 1.1f, -1.05f, 0.55f, 0.55f, 0.25f).glow(0x66CCFF));
            tanks[i] = bone();
            for (float y : new float[]{0.3f, 1.0f, 1.7f}) band(tanks[i], "spruce_planks", 1.25f, 10, 0.3f, 0.68f, y);
            for (float y : new float[]{0.1f, 1.9f}) band(tanks[i], "iron_block", 1.36f, 10, 0.18f, 0.14f, y);
            add(tanks[i], Shapes.disc("blue_stained_glass", 1.15f, 1.6f, 1.0f, 3));
            add(tanks[i], Shapes.disc("dark_oak_planks", 1.4f, 0.25f, 2.2f, 3));
            pools[i] = bone();
            add(pools[i], Shapes.disc("light_blue_stained_glass", 2.8f, 0.08f, 0.06f, 4));
            band(pools[i], "blue_ice", 2.75f, 18, 0.35f, 0.1f, 0.07f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int interval() {
        return Math.max(115, ticks(stage.option("surge-every")));
    }

    private int surge(int k) {
        return stage.warn() + 10 + (k + 1) * interval();
    }

    @Override
    public int duration() {
        return surge(surges - 1) + 30;
    }

    private float reach() {
        return Brands.limit(3 * stage.size(), 2.4f, 3.6f);
    }

    private int next(int t) {
        int k = 0;
        while (k < surges && t > surge(k) + 2) k++;
        return k;
    }

    /** A pool holds until the surge after its tower fell has passed. */
    private boolean wet(int i, int t) {
        return tipped[i] >= 0 && t <= surge(next(tipped[i])) + 2;
    }

    @Override
    public void onStrike(String id, Actor by) {
        for (int i = 0; i < towers; i++) {
            if (!id.equals("tower" + i) || tipped[i] >= 0 || now - struck[i] < 8) continue;
            struck[i] = now;
            hurt[i]++;
            int brands = stage.stacks(by);
            if (hurt[i] >= Math.max(1, punches - brands)) {
                tipped[i] = now;
                // The extra weight behind the blow came out of a brand
                if (brands > 0 && punches > 1) stage.release(by);
            }
        }
    }

    @Override
    protected void draw(int t, Frame f) {
        now = t;
        float rise = smooth(t / 24f);
        int k = next(t);
        if (t == 2) f.notice("Topple a tower and stand in the water!", 0x55CCFF);
        for (int i = 0; i < towers; i++) {
            float yaw = angle(at[i][0], at[i][1]);
            boolean down = tipped[i] >= 0;
            float fall = down ? clamp01((t - tipped[i]) / 9f) : 0;
            float shake = !down && t - struck[i] < 6 ? sin(t * 3) * 0.12f : 0;
            f.bone(legs[i]).at(at[i][0] + shake, -5 * (1 - rise) - fall * 1.5f, at[i][1]).rotY(yaw).rotX(-fall * 0.9);
            Frame.State tank = f.bone(tanks[i])
                    .at(at[i][0] * (1 - fall * 0.14f) + shake, 3.2f - 2.4f * fall - 6 * (1 - rise), at[i][1] * (1 - fall * 0.14f))
                    .rotY(yaw).rotX(-fall * 1.7);
            if (down && t - tipped[i] > 50) tank.hide();
            Frame.State water = f.bone(pools[i]).at(pool[i][0], 0, pool[i][1]);
            if (!wet(i, t)) water.hide();
            else {
                water.scale(smooth((t - tipped[i]) / 6f) * reach() / 2.8f, 1, smooth((t - tipped[i]) / 6f) * reach() / 2.8f);
                if (t % 4 == 0) f.particle("SPLASH", pool[i][0], 0.3f, pool[i][1], 12, reach() * 0.4f);
                if (t % 5 == 0) halo(f, Brands.COOL, pool[i][0], pool[i][1], reach(), 0.25f, 18);
            }
            if (t == tipped[i]) {
                f.sound("block.wood.break", at[i][0], 3, at[i][1], 4f, 0.5f);
                f.sound("entity.generic.splash", pool[i][0], 1, pool[i][1], 4f, 0.6f);
                f.particle("SPLASH", pool[i][0], 0.8f, pool[i][1], 80, 1.6f);
            }
            if (!down && t >= struck[i] && t - struck[i] == 0) f.sound("block.wood.hit", at[i][0], 1, at[i][1], 3f, 0.6f);
            if (!down) f.target("tower" + i, at[i][0] * ((RING - 1.2f) / RING), 1.1f, at[i][1] * ((RING - 1.2f) / RING), 0.7f);
        }
        if (k < surges) {
            int left = surge(k) - t;
            if (left <= 60 && left >= 0) {
                if (left % 4 == 0) halo(f, Brands.HOT, 0, 0, YARD * left / 60f + 0.5f, 0.2f, 60);
                if (left % (left < 24 ? 4 : 12) == 0) f.sound("block.note_block.basedrum", 0, 1, 0, 4f, 0.6f);
            }
        }
        for (int s = 0; s < surges; s++) {
            int since = t - surge(s);
            if (since < 0 || since > 2) continue;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(0, 0) > 20) continue;
                boolean cool = false;
                for (int i = 0; i < towers; i++) {
                    cool |= wet(i, t) && actor.distanceXZ(pool[i][0], pool[i][1]) <= reach();
                }
                if (!cool) Brands.burn(f, actor);
                // Still standing in the water after the last surge washes a brand off
                else if (since == 0 && s == surges - 1) stage.release(actor);
            }
            if (since == 0) {
                f.sound("entity.generic.explode", 0, 1, 0, 4f, 0.5f);
                f.sound("entity.blaze.shoot", 0, 1, 0, 4f, 0.5f);
                for (int i = 0; i < 40; i++) {
                    double a = i * 2.4;
                    float r = YARD * (float) Math.sqrt(i / 40f);
                    f.particle("FLAME", sin(a) * r, 0.4f, cos(a) * r, 8, 0.8f);
                }
                for (int i = 0; i < towers; i++) if (wet(i, t)) Brands.hiss(f, pool[i][0], 0.5f, pool[i][1]);
            }
        }
        if (t % 3 == 0) f.particle("ASH", 0, 3, 0, 20, 8);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int k = next(t);
        if (k >= surges) return Coach.NONE;
        for (int i = 0; i < towers; i++) {
            if (wet(i, t) && tipped[i] >= 0) {
                return me.distanceXZ(pool[i][0], pool[i][1]) < 1.2f ? Coach.NONE
                        : Coach.run(pool[i][0], pool[i][1], "Into the water");
            }
        }
        int best = -1;
        for (int i = 0; i < towers; i++) {
            if (tipped[i] < 0 && (best < 0 || me.distanceXZ(at[i][0], at[i][1]) < me.distanceXZ(at[best][0], at[best][1]))) {
                best = i;
            }
        }
        if (best < 0) return Coach.NONE;
        float near = (RING - 2.6f) / RING;
        Coach go = Coach.run(at[best][0] * near, at[best][1] * near, "Knock that tower over")
                .lookingAt(at[best][0], at[best][1]);
        return me.distanceXZ(at[best][0] * near, at[best][1] * near) < 2.5f ? go.striking("tower" + best) : go;
    }
}
