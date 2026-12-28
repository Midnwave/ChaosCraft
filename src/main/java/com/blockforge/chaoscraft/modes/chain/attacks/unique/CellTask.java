package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.chain.attacks.dodge.Steer;

import java.util.ArrayList;
import java.util.List;

/**
 * A job in the prison yard while the gaolers get in the way. Strikes are outlined before they land, and
 * the coach keeps clear of them while it gets the job done. Making it takes a shackle off, failing adds one.
 */
abstract class CellTask extends TaskScript {
    /** Something that hurts from one tick to another. */
    static final class Strike {
        final Hit zone;
        final int from, to;

        Strike(Hit zone, int from, int to) {
            this.zone = zone;
            this.from = from;
            this.to = to;
        }
    }

    protected final List<Strike> strikes = new ArrayList<>();
    private Steer steer;
    private boolean loaded;

    /** Calls a strike that lands after a warning and lasts for some ticks. */
    protected final Strike strike(Hit zone, int now, int warning, int length) {
        Strike strike = new Strike(zone, now + warning, now + warning + length);
        strikes.add(strike);
        return strike;
    }

    /** Ticks a strike is outlined before it lands. */
    protected final int lead() {
        return Math.max(28, Math.min(40, stage.warn()));
    }

    /** Ticks at normal speed, at the chosen speed. */
    protected final int pace(float ticks) {
        return Math.max(1, Math.round(ticks / stage.speed()));
    }

    protected final float size() {
        return Math.max(0.8f, Math.min(1.3f, stage.size()));
    }

    /** A window of so many real ticks, whatever the speed knob does to it. */
    protected final int real(float ticks) {
        return (int) Math.ceil(ticks * stage.speed());
    }

    /** Things that hurt and move all the time, as a function of the tick. */
    protected void sweeps(int t, List<Hit> out) {}

    /** What the coach should keep out of the way of, where that is not simply what hurts. */
    protected void shun(int t, List<Hit> out) {
        sweeps(t, out);
    }

    private List<Hit> dangerAt(int t, boolean avoid) {
        List<Hit> out = new ArrayList<>();
        if (t < stage.warn() || t >= deadline() || succeeded()) return out;
        for (Strike strike : strikes) {
            if (t >= strike.from && t < strike.to) out.add(strike.zone);
        }
        if (avoid) shun(t, out);
        else sweeps(t, out);
        return out;
    }

    /** Draws the yard and everything in it. */
    protected abstract void scene(int t, Frame f);

    /** What to do about the job, taking no notice of the strikes. */
    protected abstract Coach job(int t, Actor me);

    @Override
    protected final void look(int t, Frame f) {
        scene(t, f);
        dangerAt(t, false).forEach(f::hit);
        if (succeeded()) return;
        for (Strike strike : strikes) {
            if (t % 4 == 0 && t < strike.from && t >= strike.from - lead()) f.warn(strike.zone, 0xFF4030);
            if (t == strike.from) crash(f, strike.zone);
        }
    }

    /** The sight and sound of a strike landing. */
    protected void crash(Frame f, Hit zone) {
        if (zone instanceof Hit.Circle c) {
            f.sound("block.anvil.land", c.x(), 0, c.z(), 2f, 0.7f);
            f.particle("EXPLOSION", c.x(), 0.4f, c.z(), 2, c.radius() * 0.4f);
        } else if (zone instanceof Hit.Lane l) {
            f.sound("item.trident.hit_ground", (l.x1() + l.x2()) / 2, 0.3f, (l.z1() + l.z2()) / 2, 3f, 0.6f);
            for (int i = 0; i <= 14; i++) {
                float u = i / 14f;
                f.particle("CRIT", lerp(l.x1(), l.x2(), u), 0.4f, lerp(l.z1(), l.z2(), u), 4, 0.3f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (steer == null) steer = new Steer(tick -> dangerAt(tick, true), lead());
        return steer.steer(t, me, succeeded() ? Coach.NONE : job(t, me), leash(t));
    }

    /**
     * The one extra shackle an attack puts on for getting it wrong. Only ever one: with the one that comes
     * with any hit, a single attack can then never set off the haul on a player who started free.
     */
    protected final void load(Frame f) {
        if (!loaded) f.affect("shackles", 1, 0, 0, yardRadius() + 1);
        loaded = true;
    }

    /** Called where an attack has already put shackles on by its own rules, so failing adds no more. */
    protected final void alreadyLoaded() {
        loaded = true;
    }

    /** Whether finishing the job takes a shackle off this player. */
    protected boolean earned(Actor actor) {
        return true;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        f.sound("block.chain.break", 0, 2, 0, 3f, 1.2f);
        for (Actor actor : stage.actors) if (earned(actor)) stage.release(actor);
    }

    @Override
    protected void blast(Frame f) {
        super.blast(f);
        f.sound("block.anvil.land", 0, 1, 0, 3f, 0.5f);
        load(f);
    }

    @Override
    public int immunityTicks() {
        return 18;
    }
}
