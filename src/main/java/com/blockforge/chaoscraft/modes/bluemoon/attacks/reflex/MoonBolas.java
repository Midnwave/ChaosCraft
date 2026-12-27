package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Two small moons on one chain, slung flat along the floor at you from any side: jump the chain. Some
 * stop short and hang there spinning before they come on, faster than before.
 */
final class MoonBolas extends Snap {
    private static final float HALF = 4.8f, FROM = 9, HANG_AT = 5.5f;
    private static final int WIND = 10, HANG = 14;

    private static final class Throw {
        int at, flies;
        boolean hangs, aimed;
        float sx, sz, dx, dz;
    }

    private Throw[] throwsMade;
    private Bone chain, left, right;
    private float v;

    @Override
    protected void build() {
        v = clamp(0.42f * stage.speed(), 0.27f, 0.58f);
        float chance = stage.option("feint-chance");
        int gap = beat(stage.option("gap-ticks"), 24);
        throwsMade = new Throw[Math.round(stage.option("throws"))];
        int at = stage.warn() - WIND, arrived = 0;
        for (int i = 0; i < throwsMade.length; i++) {
            Throw one = new Throw();
            one.hangs = stage.random.nextFloat() < chance;
            // Never two arriving so close that one jump cannot be followed by another
            int reach = arrives(one.hangs);
            if (i > 0) at = Math.max(at + gap, arrived + 18 - reach - WIND);
            one.at = Math.max(at, stage.warn() - WIND);
            one.flies = WIND + reach + Math.round(7 / v);
            at = one.at;
            arrived = one.at + WIND + reach;
            throwsMade[i] = one;
        }
        chain = link(bone(), "iron_chain[axis=z]", 0.3f);
        left = moon(bone(), "sea_lantern", "blue_ice", 0.42f, 0, 0, 0);
        right = moon(bone(), "pearlescent_froglight", "blue_ice", 0.42f, 0, 0, 0);
        rail(fence(0));
    }

    /** Ticks of flight until it is where it was aimed. */
    private int arrives(boolean hangs) {
        if (!hangs) return Math.round(FROM / v);
        return Math.round(HANG_AT / v) + HANG + Math.round((FROM - HANG_AT) / Math.min(0.6f, v * 1.25f));
    }

    private float travelled(Throw one, int t) {
        float u = t - one.at - WIND;
        if (!one.hangs) return v * u;
        float there = HANG_AT / v;
        if (u < there) return v * u;
        if (u < there + HANG) return HANG_AT;
        return HANG_AT + Math.min(0.6f, v * 1.25f) * (u - there - HANG);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 4.5f);
    }

    @Override
    public int duration() {
        Throw last = throwsMade[throwsMade.length - 1];
        return last.at + last.flies + 16;
    }

    private Hit.Lane line(Throw one, float along) {
        float x = one.sx + one.dx * along, z = one.sz + one.dz * along;
        return new Hit.Lane(x - one.dz * HALF, z + one.dx * HALF, x + one.dz * HALF, z - one.dx * HALF,
                0.4f + 0.1f * stage.size(), 0, 0.55f);
    }

    @Override
    protected void play(int t, Frame f) {
        for (Throw one : throwsMade) {
            if (t == one.at && !one.aimed) {
                float side = stage.random.nextFloat() * TAU;
                one.sx = tx() + sin(side) * FROM;
                one.sz = tz() + cos(side) * FROM;
                one.dx = -sin(side);
                one.dz = -cos(side);
                one.aimed = true;
                sweep(one.at, one.at + WIND, one.flies - WIND, line(one, FROM), at -> line(one, travelled(one, at)));
                f.sound("item.trident.throw", one.sx, 1, one.sz, 2.5f, 0.6f);
            }
        }
        // Only the newest throw is shown, or the one still on its way
        Throw shown = null;
        for (Throw one : throwsMade) {
            if (one.aimed && t >= one.at && t < one.at + one.flies) {
                shown = one;
                break;
            }
        }
        if (shown == null) return;
        boolean winding = t < shown.at + WIND;
        float along = winding ? 0 : travelled(shown, t);
        Hit.Lane at = line(shown, along);
        float spin = t * (winding ? 0.9f : 0.5f);
        float y = winding ? 0.3f + (1 - (t - shown.at) / (float) WIND) * 1.4f : 0.3f;
        stretch(f.bone(chain), at.x1(), y, at.z1(), at.x2(), y, at.z2());
        float yaw = heading(shown.dx, shown.dz);
        on(f, left).at(at.x1(), y + 0.15f, at.z1()).rotY(yaw).rotX(spin);
        on(f, right).at(at.x2(), y + 0.15f, at.z2()).rotY(yaw).rotX(-spin);
        if (t % 2 == 0) {
            float x = (at.x1() + at.x2()) / 2, z = (at.z1() + at.z2()) / 2;
            dustLine(f, FROST, at.x1(), 0.25f, at.z1(), at.x2(), 0.25f, at.z2(), 14);
            f.particle("END_ROD", x, y, z, 3, 0.3f);
        }
        if (winding && t % 4 == 0) f.sound("entity.phantom.flap", at.x1(), 1, at.z1(), 1.5f, 1.6f);
        if (shown.hangs && t == shown.at + WIND + Math.round(HANG_AT / v)) {
            f.sound("block.chain.place", shown.sx + shown.dx * HANG_AT, 1, shown.sz + shown.dz * HANG_AT, 2.5f, 0.5f);
        }
        if (shown.hangs && t == shown.at + WIND + Math.round(HANG_AT / v) + HANG - 4) {
            f.sound("item.trident.riptide_1", shown.sx + shown.dx * HANG_AT, 1, shown.sz + shown.dz * HANG_AT, 2, 1.3f);
        }
    }
}
