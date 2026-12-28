package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Boss move. The moon opens a lance of light and drags it after you, scoring the floor where it has
 * been. Keep running and curve away from your own trail. When it stops and swells, get far off.
 */
final class SeleneLance extends ZoneScript {
    private static final float YARD = 11, WIDE = 1.5f, NOVA = 6.5f;
    private static final int STEP = 8, COLUMN = 9;

    private Bone column, core, runes, moon, novaRing;
    private Bone[] scars;
    private int chase, swell, keep;
    private float[][] path;
    private int planned;
    private float pace;

    @Override
    protected void build() {
        chase = Math.round(stage.option("chase-ticks"));
        keep = Math.round(stage.option("scar-ticks"));
        scars = new Bone[keep / STEP + 2];
        swell = stage.warn() + chase;
        pace = 0.175f * Math.min(1.35f, stage.speed());
        path = new float[swell + 60][2];
        float a = stage.random.nextFloat() * Lunar.TAU;
        for (float[] p : path) {
            p[0] = sin(a) * 6;
            p[1] = cos(a) * 6;
        }
        planned = stage.warn();
        float s = stage.size();
        column = bone();
        core = bone();
        for (int i = 0; i < COLUMN; i++) {
            float y = 0.8f + i * 1.7f;
            core.add(Lunar.box("sea_lantern", 0, y, 0, 0.9f * s, 1.7f, 0.9f * s).rotY(i * 0.5f));
            for (int k = 0; k < 4; k++) {
                float b = Lunar.TAU * k / 4 + i * 0.4f;
                column.add(Lunar.box("light_blue_stained_glass", sin(b) * 1.1f * s, y, cos(b) * 1.1f * s, 0.7f, 1.7f, 0.2f).rotY(b));
            }
        }
        runes = bone();
        Lunar.floorRing(runes, "sea_lantern", WIDE * s, 16);
        for (int i = 0; i < 8; i++) {
            float b = Lunar.TAU * i / 8;
            runes.add(Lunar.box("amethyst_block", sin(b) * (WIDE * s + 0.4f), 0.2f, cos(b) * (WIDE * s + 0.4f), 0.3f, 0.4f, 0.3f).rotY(b));
        }
        for (int i = 0; i < scars.length; i++) {
            scars[i] = bone();
            Lunar.ghosts(scars[i], Shapes.disc("packed_ice", 1f * s, 0.1f, 0.06f, 3));
            scars[i].add(Lunar.box("sea_lantern", 0, 0.14f, 0, 1.2f, 0.06f, 0.16f).rotY(0.6));
            scars[i].add(Lunar.box("sea_lantern", 0, 0.14f, 0, 0.16f, 0.06f, 1.2f).rotY(0.9));
        }
        moon = bone();
        Lunar.moon(moon, "calcite", "light_gray_concrete", 2.6f, 36);
        novaRing = bone();
        Lunar.floorRing(novaRing, "red_concrete", NOVA * s, 44);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int bursts() {
        return swell + stage.warn() + 8;
    }

    @Override
    public int duration() {
        return bursts() + 20;
    }

    private float[] spot(int t) {
        return path[Math.max(0, Math.min(path.length - 1, t))];
    }

    /** Lays the next stretch of its way, toward where the player is standing now. */
    private void follow(int from) {
        float[] p = spot(from);
        float dx = stage.target.pos.x - p[0], dz = stage.target.pos.z - p[1];
        float far = (float) Math.hypot(dx, dz);
        float go = Math.min(far, pace * STEP * 2);
        float ex = far < 0.01f ? p[0] : p[0] + dx / far * go, ez = far < 0.01f ? p[1] : p[1] + dz / far * go;
        for (int i = from + 1; i < path.length; i++) {
            float u = Math.min(1, (i - from) / (float) (STEP * 2));
            path[i][0] = lerp(p[0], ex, u);
            path[i][1] = lerp(p[1], ez, u);
        }
        replan();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        float[] p = spot(t);
        if (t < swell) {
            hits.add(new Hit.Circle(p[0], p[1], WIDE * stage.size(), 0, 6));
        }
        // The scars it leaves burn for two seconds
        int first = stage.warn() + Math.max(0, (t - stage.warn() - keep) / STEP) * STEP;
        for (int made = first; made <= t - 12; made += STEP) {
            if (t >= made + keep || made >= swell) continue;
            float[] q = spot(made);
            hits.add(new Hit.Circle(q[0], q[1], 0.9f * stage.size(), 0, 0.95f));
        }
        if (t >= bursts() && t <= bursts() + 4) {
            float[] end = spot(swell);
            hits.add(new Hit.Circle(end[0], end[1], NOVA * stage.size(), 0, 5));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        if (t >= stage.warn() - STEP && t + STEP >= planned && planned < swell) {
            follow(planned);
            planned += STEP;
        }
        float[] p = spot(Math.min(t, swell));
        float appear = smooth(t / Math.max(10f, stage.warn()));
        float puff = smooth((t - swell) / Math.max(10f, stage.warn()));
        float after = smooth((t - bursts()) / 10f);
        Frame.State beam = Lunar.on(f,column), heart = Lunar.on(f,core);
        if (t < stage.warn()) {
            beam.hide();
            heart.at(p[0], 14 * (1 - appear), p[1]).scale(0.2f, 0.2f + appear * 0.8f, 0.2f);
        } else {
            float wide = Math.max(0.05f, (1 + puff * 1.6f + 0.08f * sin(t * 1.3f)) * (1 - after));
            beam.at(p[0], 0, p[1]).rotY(t * 0.14).scale(wide, 1, wide);
            heart.at(p[0], 0, p[1]).rotY(-t * 0.2).scale(wide, 1, wide);
        }
        Lunar.on(f,runes).at(p[0], 0, p[1]).rotY(t * 0.09).scale(Math.max(0.05f, appear * (1 - after)));
        Lunar.on(f,moon).at(p[0] * 0.5f, 18, p[1] * 0.5f).rotY(t * 0.02).scale(appear);
        for (Bone scar : scars) Lunar.on(f,scar).hide();
        int first = stage.warn() + Math.max(0, (t - stage.warn() - keep) / STEP) * STEP;
        for (int made = first; made <= t; made += STEP) {
            if (made < stage.warn() || t >= made + keep || made >= swell) continue;
            float[] q = spot(made);
            float set = smooth((t - made) / 10f);
            float melt = 1 - smooth((t - made - keep + 8) / 8f);
            Lunar.on(f,scars[(made - stage.warn()) / STEP % scars.length]).at(q[0], 0, q[1]).rotY(made)
                    .scale(Math.max(0.05f, set * melt), 1 + set, Math.max(0.05f, set * melt));
        }
        Frame.State ring = Lunar.on(f,novaRing);
        if (t >= swell && t < bursts()) ring.at(p[0], 0, p[1]).rotY(t * 0.02);
        else ring.hide();
        if (t == stage.warn()) {
            f.sound("entity.warden.sonic_boom", p[0], 2, p[1], 4f, 0.5f);
            f.notice("It has seen you. RUN", Lunar.BLOOD);
        }
        if (t > stage.warn() && t < swell) {
            if (t % 10 == 0) f.sound("block.beacon.ambient", p[0], 2, p[1], 4f, 1.8f);
            f.particle("END_ROD", p[0], 0.5f, p[1], 10, 1f);
            if (t % 4 == 0) f.particle("ELECTRIC_SPARK", p[0], 3, p[1], 12, 1.2f);
        }
        if (t == swell) {
            f.notice("It is swelling. Get FAR away", Lunar.VIOLET);
            f.sound("entity.warden.sonic_charge", p[0], 2, p[1], 5f, 0.5f);
        }
        if (t == bursts()) {
            f.sound("entity.generic.explode", p[0], 2, p[1], 6f, 0.6f);
            f.sound("entity.lightning_bolt.thunder", p[0], 6, p[1], 6f, 1.2f);
            f.particle("EXPLOSION_EMITTER", p[0], 1, p[1], 3, 2f);
            for (int i = 0; i < 24; i++) {
                float a = Lunar.TAU * i / 24;
                f.particle("END_ROD", p[0] + sin(a) * NOVA * 0.7f, 1.5f, p[1] + cos(a) * NOVA * 0.7f, 8, 0.8f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= duration()) return Coach.NONE;
        float[] p = spot(Math.min(t, swell));
        float a;
        if (t >= swell - 10) {
            a = Lunar.heading(me.pos.x - p[0], me.pos.z - p[1]);
            float x = p[0] + sin(a) * (NOVA * stage.size() + 1.5f), z = p[1] + cos(a) * (NOVA * stage.size() + 1.5f);
            if (Math.hypot(x, z) > YARD - 0.6f) {
                a = Lunar.heading(-p[0] + 0.01f, -p[1]);
                x = p[0] + sin(a) * (NOVA * stage.size() + 1.5f);
                z = p[1] + cos(a) * (NOVA * stage.size() + 1.5f);
            }
            return Lunar.plan(this::at, t, me, leash(t), x, z, "Far away!");
        }
        // Round and round the yard keeps the lance and its scars behind
        a = Lunar.heading(me.pos.x, me.pos.z) + 0.7f;
        return Lunar.plan(this::at, t, me, leash(t), sin(a) * 7.5f, cos(a) * 7.5f, "Keep running, in a wide curve");
    }

    @Override
    protected int warningColour() {
        return Lunar.FROST;
    }
}
