package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomFree;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A wall of burning ash is on its way and the only shelter is inside a cooling tower, whose one door
 * turns round and round. The outside of the tower is red hot. Everyone in before the front arrives.
 */
class CoolingTower extends DoomFree {
    private static final float YARD = 14;
    private static final int RISE = 16;

    private Bone tower, rim, front;
    private int fronts;
    private float[][] at;
    private float[] door;
    private float radius;

    @Override
    protected void build() {
        fronts = Math.round(stage.option("fronts"));
        radius = 3.6f * Brands.limit(stage.size(), 0.9f, 1.25f);
        at = new float[fronts][];
        door = new float[fronts];
        tower = bone();
        rim = bone();
        float half = half();
        // Built with the middle of the doorway toward +z
        int pieces = 22;
        float[][] tiers = {{radius + 0.05f, 0.7f}, {radius - 0.2f, 2.0f}, {radius - 0.3f, 3.3f}, {radius - 0.1f, 4.6f}};
        for (float[] tier : tiers) {
            for (int i = 0; i < pieces; i++) {
                double a = half + (TAU - 2 * half) * (i + 0.5) / pieces;
                float wide = (TAU - 2 * half) * tier[0] / pieces * 1.08f;
                Part part = block(tier[1] < 1 ? "polished_deepslate" : "stone_bricks", sin(a) * tier[0], tier[1],
                        cos(a) * tier[0], wide, 1.36f, 0.45f);
                part.rotY(a);
                (tier[1] > 4 ? rim : tower).add(part);
            }
        }
        for (double a : new double[]{half, TAU - half}) {
            tower.add(block("iron_block", sin(a) * radius, 2.0f, cos(a) * radius, 0.5f, 4.0f, 0.5f));
            tower.add(block("sea_lantern", sin(a) * radius, 4.3f, cos(a) * radius, 0.55f, 0.55f, 0.55f));
        }
        front = bone();
        for (int i = 0; i < 20; i++) {
            float x = -14.25f + i * 1.5f;
            front.add(block("gray_stained_glass", x, 1.6f, 0, 1.5f, 3.2f, 0.9f));
            front.add(block(i % 2 == 0 ? "light_gray_stained_glass" : "black_stained_glass", x + 0.3f, 3.4f + (i % 3) * 0.3f, 0,
                    1.1f, 1.0f, 0.8f).rotZ(i));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    /** Half the width of the doorway, in radians. */
    private float half() {
        return (float) Math.toRadians(stage.option("door-width") / 2);
    }

    private int interval() {
        return Math.max(105, ticks(stage.option("front-every")));
    }

    private int arrives(int k) {
        return stage.warn() + 10 + (k + 1) * interval();
    }

    private int starts(int k) {
        return k == 0 ? 0 : arrives(k - 1) + 14;
    }

    @Override
    public int duration() {
        return arrives(fronts - 1) + 30;
    }

    private float turn() {
        return Math.min(0.022f, stage.option("turn-speed") * stage.speed());
    }

    private float angle(int k, int t) {
        return door[k] + (t - starts(k)) * turn();
    }

    private int current(int t) {
        int k = 0;
        while (k < fronts - 1 && t >= starts(k + 1)) k++;
        return k;
    }

    private void raise(int k) {
        float[] best = {0, 6};
        for (int tries = 0; tries < 60; tries++) {
            double a = stage.random.nextDouble() * TAU;
            float r = 5 + stage.random.nextFloat() * 2;
            float x = sin(a) * r, z = cos(a) * r;
            boolean clear = true;
            for (Actor actor : stage.actors) {
                clear &= actor.distanceXZ(0, 0) > 20 || actor.distanceXZ(x, z) > radius + 1.5f;
            }
            if (!clear) continue;
            best = new float[]{x, z};
            break;
        }
        at[k] = best;
        door[k] = stage.random.nextFloat() * TAU;
    }

    @Override
    protected void draw(int t, Frame f) {
        int k = current(t);
        if (at[k] == null) {
            raise(k);
            f.sound("block.piston.extend", at[k][0], 1, at[k][1], 4f, 0.5f);
            f.notice("Into the cooling tower - all of you!", 0x55CCFF);
        }
        int since = t - starts(k);
        float rise = smooth(since / (float) RISE);
        float x = at[k][0], z = at[k][1];
        float a = angle(k, t);
        float fallen = clamp01((t - arrives(k) - 2) / 10f);
        f.bone(tower).at(x, -5.4f * (1 - rise) - 5.4f * fallen, z).rotY(a);
        f.bone(rim).at(x, -5.4f * (1 - rise) - 5.4f * fallen, z).rotY(a);
        if (since >= RISE && t <= arrives(k)) {
            f.hit(new Hit.Sector(x, z, radius - 0.25f, radius + 0.25f, a + half(), a - half() + TAU, 0, 4));
            if (t % 5 == 0) {
                for (int i = 0; i < 14; i++) {
                    double p = a + half() + (TAU - 2 * half()) * (i + 0.5) / 14;
                    f.particle("SMALL_FLAME", x + sin(p) * (radius + 0.3f), 0.4f, z + cos(p) * (radius + 0.3f), 1, 0.1f);
                }
                halo(f, 0x55FF66, x + sin(a) * radius, z + cos(a) * radius, 0.7f, 0.2f, 8);
            }
        } else if (since < RISE && t % 4 == 0) {
            f.warn(new Hit.Ring(x, z, radius, 0.5f, 0, 3), Brands.HOT);
        }
        if (t % 4 == 0) f.particle("SNOWFLAKE", x, 4.5f * rise, z, 6, 1.6f);

        // The front rolls in from one side and crosses the yard
        int left = arrives(k) - t;
        Frame.State ash = f.bone(front);
        if (left > 45 || left < -20) ash.hide();
        else {
            ash.at(0, 0, 15 - (45 - left) * 0.5f);
            if (t % 2 == 0) f.particle("LARGE_SMOKE", 0, 2, 15 - (45 - left) * 0.5f, 30, 6);
        }
        if (left <= 60 && left > 0 && left % (left <= 24 ? 4 : 12) == 0) {
            f.sound("block.note_block.basedrum", 0, 1, 0, 4f, 0.6f);
        }
        if (left == 0 || left == -1) {
            int inside = 0, near = 0;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(0, 0) > 20) continue;
                near++;
                if (actor.distanceXZ(x, z) < radius - 0.2f) inside++;
                else Brands.burn(f, actor);
            }
            if (left == 0) {
                f.sound("entity.generic.explode", 0, 2, 0, 4f, 0.4f);
                f.sound("entity.ender_dragon.growl", 0, 2, 0, 2f, 0.5f);
                // All of you together and the tower's cold air takes a brand off each, every second front
                if (k % 2 == 1 && inside == near) {
                    for (Actor actor : stage.actors) if (actor.distanceXZ(x, z) < radius) stage.release(actor);
                }
            }
        }
        if (t % 3 == 0) f.particle("ASH", 0, 4, 0, 25, 9);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int k = current(t);
        if (at[k] == null || t > arrives(k)) return Coach.NONE;
        float x = at[k][0], z = at[k][1];
        float away = me.distanceXZ(x, z);
        if (away < radius - 0.7f) {
            float[] p = {x, z};
            return away < 1.2f ? Coach.NONE : Coach.go(p[0], p[1], "Stay inside");
        }
        if (t - starts(k) < RISE) {
            // Wait clear of where the wall is coming up
            float[] off = Brands.away(me, x, z, radius + 2.2f, YARD - 0.5f);
            return Coach.run(off[0], off[1], "The tower is rising");
        }
        float mine = DoomParts.angle(me.pos.x - x, me.pos.z - z);
        float aim = angle(k, t + 8);
        float off = wrap(aim - mine);
        if (Math.abs(wrap(angle(k, t) - mine)) < half() * 0.55f && away < radius + 2.8f) {
            return Coach.run(x, z, "Through the door!");
        }
        // Round the outside, well clear of the wall, toward the doorway
        float step = Brands.limit(off, -0.55f, 0.55f);
        float to = Math.abs(off) < 0.55f ? aim : mine + step;
        float r = radius + 1.7f;
        return Coach.run(x + sin(to) * r, z + cos(to) * r, "Round to the door");
    }
}
