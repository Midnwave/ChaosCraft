package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A hand of moonstone plays with a moon on a string. It flings it along the floor at you: step aside. It
 * spins there a moment, then snaps back at head height, aimed at where you have got to: duck.
 */
final class YoYoMoon extends Snap {
    private static final float AWAY = 7, PAST = 3.5f;
    /** The string draws tight before the moon starts back. */
    private static final int TAUT = 9;

    private static final class Throw {
        int at, flies, lands, returns, home;
        float hx, hz, fx, fz, out, ex, ez, back;
        boolean aimed, turned;
    }

    private Throw[] throwsMade;
    private float v, radius;
    private int lock, sleep;
    private Bone hand, string, moon;

    @Override
    protected void build() {
        v = clamp(0.55f * stage.speed(), 0.42f, 0.75f);
        radius = 0.65f * stage.size();
        lock = beat(stage.option("lock-ticks"), 12);
        sleep = Math.round(stage.option("sleep-ticks"));
        throwsMade = new Throw[Math.round(stage.option("throws"))];
        int t = stage.warn();
        int flight = Math.round((AWAY + PAST) / v);
        for (int i = 0; i < throwsMade.length; i++) {
            Throw one = new Throw();
            one.at = t;
            one.flies = t + lock;
            one.lands = one.flies + flight;
            one.returns = one.lands + sleep + TAUT;
            one.home = one.returns + Math.round((AWAY + PAST + 2) / (v * 0.85f));
            t = one.home + 4;
            throwsMade[i] = one;
        }
        hand = bone();
        hand.add(box("smooth_quartz", 0, 0, -0.5f, 1.7f, 0.45f, 1.5f));
        hand.add(box("calcite", 0, 0, -1.7f, 1.0f, 0.6f, 1.1f));
        hand.add(box("light_blue_stained_glass", 0, 0, -2.6f, 1.3f, 0.8f, 0.8f));
        for (int k = 0; k < 4; k++) {
            float x = -0.63f + k * 0.42f;
            hand.add(box("quartz_block", x, -0.05f, 0.55f, 0.34f, 0.36f, 0.7f));
            hand.add(box("quartz_block", x, -0.35f, 1.0f, 0.32f, 0.34f, 0.45f).rotX(0.5));
        }
        hand.add(box("quartz_block", 1.05f, -0.2f, -0.1f, 0.34f, 0.36f, 0.9f).rotY(0.45));
        hand.add(box("gold_block", -0.21f, -0.05f, 0.45f, 0.4f, 0.46f, 0.16f));
        string = link(bone(), "white_concrete", 0.07f);
        moon = moon(bone(), "sea_lantern", "blue_ice", radius, 0, 0, 0);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 5.5f);
    }

    @Override
    public int duration() {
        return throwsMade[throwsMade.length - 1].home + 14;
    }

    private Hit out(Throw one, int t) {
        float u = Math.min(1, v * Math.max(0, t - one.flies) / one.out);
        return new Hit.Circle(lerp(one.hx, one.fx, u), lerp(one.hz, one.fz, u), radius, 0, 2.2f);
    }

    private Hit back(Throw one, int t) {
        float u = Math.min(1, v * 0.85f * Math.max(0, t - one.returns) / one.back);
        return new Hit.Circle(lerp(one.fx, one.ex, u), lerp(one.fz, one.ez, u), radius, 1.55f, 2.7f);
    }

    @Override
    protected void play(int t, Frame f) {
        Throw one = null;
        for (Throw next : throwsMade) {
            if (t >= next.at) one = next;
        }
        if (one == null) {
            on(f, hand).at(0, 3 * smooth(t / 20f) - 1, AWAY + 2).rotY(PI);
            return;
        }
        Throw now = one;
        if (!now.aimed) {
            now.aimed = true;
            float side = stage.random.nextFloat() * TAU;
            now.hx = tx() + sin(side) * AWAY;
            now.hz = tz() + cos(side) * AWAY;
            now.fx = tx() - sin(side) * PAST;
            now.fz = tz() - cos(side) * PAST;
            now.out = far(now.hx, now.hz, now.fx, now.fz);
            sweep(now.at, now.flies, now.lands - now.flies + 1, new Hit.Lane(now.hx, now.hz, now.fx, now.fz, radius * 2, 0, 2.2f),
                    at -> out(now, at));
            f.sound("block.note_block.bass", now.hx, 2, now.hz, 2.5f, 1.2f);
        }
        if (t >= now.returns - TAUT && !now.turned) {
            now.turned = true;
            // Aimed again, at wherever you stepped to
            float gap = Math.max(0.1f, far(now.fx, now.fz, tx(), tz()));
            float dx = (tx() - now.fx) / gap, dz = (tz() - now.fz) / gap;
            now.ex = now.fx + dx * (gap + 4);
            now.ez = now.fz + dz * (gap + 4);
            now.back = gap + 4;
            sweep(t, now.returns, now.home - now.returns,
                    new Hit.Lane(now.fx, now.fz, now.ex, now.ez, radius * 2, 1.55f, 2.7f), at -> back(now, at));
            f.sound("block.chain.place", now.fx, 1, now.fz, 3, 1.6f);
            f.notice("Duck!", VIOLET);
        }
        float yaw = heading(now.fx - now.hx, now.fz - now.hz);
        float up = smooth(t / 16f);
        float x = now.hx, z = now.hz, y = 1.6f, spin;
        if (t < now.flies) {
            // Wound back behind the hand
            float u = (t - now.at) / (float) (now.flies - now.at);
            x -= sin(yaw) * sin(u * PI) * 1.2f;
            z -= cos(yaw) * sin(u * PI) * 1.2f;
            y = lerp(1.6f, radius, smooth(u));
            spin = -t * 0.3f;
        } else if (t < now.returns) {
            float[] p = centre(out(now, t));
            x = p[0];
            z = p[1];
            y = t < now.returns - TAUT ? radius : lerp(radius, 2.1f, (t - now.returns + TAUT) / (float) TAUT);
            spin = t * 0.9f;
            if (t >= now.lands && t % 4 == 0) f.sound("entity.breeze.shoot", x, y, z, 1.2f, 1.6f);
        } else {
            Hit.Circle c = (Hit.Circle) back(now, t);
            float u = v * 0.85f * (t - now.returns) / now.back;
            x = c.x();
            z = c.z();
            y = 2.1f;
            spin = -t * 0.9f;
            if (u > 1) {
                float home = clamp((u - 1) * 3, 0, 1);
                x = lerp(now.ex, now.hx, home);
                z = lerp(now.ez, now.hz, home);
            }
        }
        on(f, hand).at(now.hx - sin(yaw) * 1.1f, 2.5f - 4 * (1 - up), now.hz - cos(yaw) * 1.1f).rotY(yaw).rotX(0.2);
        on(f, moon).at(x, y, z).rotY(yaw).rotX(spin);
        stretch(f.bone(string), now.hx - sin(yaw) * 0.6f, 2.2f - 4 * (1 - up), now.hz - cos(yaw) * 0.6f, x, y, z);
        if (t % 2 == 0 && t >= now.flies) f.particle("END_ROD", x, y, z, 2, radius * 0.6f);
        if (t == now.flies) f.sound("item.trident.throw", x, 1, z, 3, 0.7f);
        if (t == now.returns) f.sound("item.trident.return", x, 2, z, 3, 1.1f);
        if (t >= now.returns - TAUT && t < now.returns + 6 && t % 2 == 0) {
            dustLine(f, VIOLET, now.fx, 2.1f, now.fz, now.ex, 2.1f, now.ez, 14);
        }
    }

    private static float[] centre(Hit hit) {
        Hit.Circle c = (Hit.Circle) hit;
        return new float[]{c.x(), c.z()};
    }
}
