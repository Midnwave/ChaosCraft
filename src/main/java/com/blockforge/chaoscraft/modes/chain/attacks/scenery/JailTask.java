package com.blockforge.chaoscraft.modes.chain.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.chain.attacks.dodge.Steer;

import java.util.ArrayList;
import java.util.List;

/**
 * A job to do while the yard works against you. Strikes are called with a warning, outlined on the floor
 * before they land, and the coach keeps clear of them while it gets the job done.
 */
abstract class JailTask extends TaskScript {
    /** Something that hurts from one tick to another. {@code avoid} is false for what should be met head on. */
    static final class Strike {
        final Hit zone;
        final int from, to;
        final boolean avoid;

        Strike(Hit zone, int from, int to, boolean avoid) {
            this.zone = zone;
            this.from = from;
            this.to = to;
            this.avoid = avoid;
        }
    }

    protected final List<Strike> strikes = new ArrayList<>();
    private Steer steer;

    /** Calls a strike that lands after a warning and lasts for some ticks. */
    protected final Strike strike(Hit zone, int now, int warning, int length) {
        Strike strike = new Strike(zone, now + warning, now + warning + length, true);
        strikes.add(strike);
        return strike;
    }

    /** Ticks a strike is outlined before it lands. */
    protected final int lead() {
        return Math.max(22, Math.min(36, stage.warn()));
    }

    /** Ticks at normal speed, at the chosen speed. */
    protected final int pace(float ticks) {
        return Math.max(1, Math.round(ticks / stage.speed()));
    }

    /** Things that move all the time, as a function of the tick. */
    protected void sweeps(int t, List<Hit> out) {}

    /** What the coach should keep out of the way of, where that is not simply what hurts. */
    protected void shun(int t, List<Hit> out) {
        sweeps(t, out);
    }

    private List<Hit> dangerAt(int t, boolean avoidOnly) {
        List<Hit> out = new ArrayList<>();
        if (t < stage.warn() || t >= deadline() || succeeded()) return out;
        for (Strike strike : strikes) {
            if (t >= strike.from && t < strike.to && (strike.avoid || !avoidOnly)) out.add(strike.zone);
        }
        if (avoidOnly) shun(t, out);
        else sweeps(t, out);
        return out;
    }

    /** Draws the yard and its furniture. */
    protected abstract void scene(int t, Frame f);

    /** What to do about the job, taking no notice of the strikes. */
    protected abstract Coach job(int t, Actor me);

    @Override
    protected final void look(int t, Frame f) {
        scene(t, f);
        List<Hit> now = dangerAt(t, false);
        now.forEach(f::hit);
        if (t % 4 == 0 && !succeeded()) {
            for (Strike strike : strikes) {
                if (t < strike.from && t >= strike.from - lead()) f.warn(strike.zone, 0xFF4030);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (steer == null) steer = new Steer(tick -> dangerAt(tick, true), lead());
        return steer.steer(t, me, succeeded() ? Coach.NONE : job(t, me), leash(t));
    }

    @Override
    public int immunityTicks() {
        return 18;
    }

    /** A burst of sparks and dust round the rim of a circle. */
    protected static void puff(Frame f, String particle, float x, float y, float z, float radius, int points) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            f.particle(particle, x + sin(a) * radius, y, z + cos(a) * radius, 2, 0.15f);
        }
    }
}
