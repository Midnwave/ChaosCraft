package com.blockforge.chaoscraft.modes.fluffy.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.Rehearsal;

/**
 * The candyfloss machine has run wild: a pink twister wanders the fairground, tugging at your feet and
 * flinging the sheep it picked up on the way.
 */
final class FlossTwister extends FluffyYard {
    private static final int LAYERS = 7;
    private static final int THROWN = 8;

    private Bone machine;
    private Bone[] layers, puffs;
    private final float[][] thrown = new float[THROWN][];
    private float phaseX, phaseZ, rate, pull, radius;
    private int every, end, sent;

    @Override
    protected float yard() {
        return 12;
    }

    @Override
    protected void make() {
        every = Math.max(10, beat(stage.option("throw-every")));
        end = stage.warn() + beat(stage.option("active-ticks"));
        pull = stage.option("pull");
        radius = 1.6f * size;
        rate = 0.019f * Math.min(1.5f, stage.speed());
        // Born a good way from where you stand
        for (int tries = 0; tries < 40; tries++) {
            phaseX = stage.random.nextFloat() * 6.28f;
            phaseZ = stage.random.nextFloat() * 6.28f;
            float[] p = eye(stage.warn());
            if (Math.hypot(p[0], p[1]) > 5.5) break;
        }
        dangers.add(stage.warn(), end, t -> {
            float[] p = eye(t);
            return new Hit.Circle(p[0], p[1], radius, 0, 4);
        });

        machine = bone();
        FluffyShapes.add(machine, "red_concrete", 0, 0.8f, 0, 3.2f, 1.6f, 2.4f);
        FluffyShapes.add(machine, "white_concrete", 0, 1.65f, 0, 3.4f, 0.14f, 2.6f);
        FluffyShapes.ring(machine, "iron_block", 0, 2.0f, 0, 1.4f, 18, 0.2f, 0.7f);
        FluffyShapes.add(machine, "gold_block", 0, 2.1f, 0, 0.5f, 0.7f, 0.5f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(machine, "black_concrete", side * 1.3f, 0.3f, 1.25f, 0.6f, 0.6f, 0.2f);
        }
        layers = new Bone[LAYERS];
        puffs = new Bone[LAYERS];
        for (int i = 0; i < LAYERS; i++) {
            layers[i] = bone();
            puffs[i] = bone();
            float r = (0.45f + i * 0.28f) * size;
            String wool = i % 2 == 0 ? "pink_wool" : "light_blue_wool";
            for (int k = 0; k < 7; k++) {
                double a = Math.PI * 2 * k / 7;
                layers[i].add(FluffyShapes.box(wool, sin(a) * r, 0, cos(a) * r, r * 0.6f, 0.28f, r * 0.34f).rotY(a));
            }
            FluffyShapes.ball(puffs[i], wool, r * 1.15f, 0, 0, 0.22f + 0.04f * i);
        }
    }

    private float[] eye(int t) {
        float a = (t - stage.warn()) * rate;
        return new float[]{sin(a + phaseX) * 7.5f, sin(a * 1.43f + phaseZ) * 7.5f};
    }

    private Rehearsal roomy;

    /** The tug drags you off any spot close to the twister, so the dodge gives it a wide berth. */
    @Override
    public Coach coach(int t, Actor me) {
        if (roomy == null) roomy = new Rehearsal(k -> at(k).stream().map(this::wide).toList());
        return roomy.coach(t, me, fence(t));
    }

    private Hit wide(Hit hit) {
        if (!(hit instanceof Hit.Circle c)) return hit;
        // The twister itself is the tall one; a flung sheep only needs a little to spare
        float room = c.yMax() > 3 ? 14 * pull : 2 * pull + 0.05f;
        return new Hit.Circle(c.x(), c.z(), c.radius() + room, c.yMin(), c.yMax());
    }

    @Override
    public int duration() {
        return end + 30;
    }

    @Override
    protected void play(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(machine).at(0, -3 * (1 - rise), 13.6f);
        float grow = smooth((t - 6) / 24f) * (1 - smooth((t - end) / 20f));
        float[] p = eye(Math.max(t, stage.warn()));
        for (int i = 0; i < LAYERS; i++) {
            float sway = sin(t * 0.09 + i * 0.7) * 0.1f * i;
            float y = 0.3f + i * 0.62f;
            f.bone(layers[i]).at(p[0] + sway, y, p[1] + sway * 0.5f).rotY(t * (0.34 - i * 0.02) + i).scale(grow);
            f.bone(puffs[i]).at(p[0] + sway, y + 0.2f, p[1] + sway * 0.5f).rotY(-t * 0.21 + i * 1.9).scale(grow);
        }
        if (t > 4 && t < end) {
            f.particle("CHERRY_LEAVES", p[0], 2.5f, p[1], 10, 1.8f);
            f.particle("CLOUD", p[0], 0.2f, p[1], 3, 0.6f);
            f.dust(0xFF8FD0, p[0], 4.8f, p[1], 8, 1.4f, 1.8f);
            if (t % 12 == 0) f.sound("entity.breeze.idle_air", p[0], 2, p[1], 3f, 0.7f);
            if (t % 4 == 0 && t < stage.warn()) f.warn(new Hit.Circle(p[0], p[1], radius, 0, 4), 0xFF4FA0);
        }
        // Anything close gets drawn in
        if (t >= stage.warn() && t < end && pull > 0) {
            for (Actor actor : stage.actors) {
                float dx = p[0] - actor.pos.x, dz = p[1] - actor.pos.z;
                float far = (float) Math.hypot(dx, dz);
                if (far < 0.3f || far > 4.5f) continue;
                f.push(actor.pos.x, actor.pos.z, 0.5f, dx / far * pull, 0, dz / far * pull);
            }
        }

        int since = t - stage.warn();
        if (since >= 0 && since % every == 0 && t + 36 < end) {
            Actor who = stage.actors.get(sent % stage.actors.size());
            float[] spot = aim(who, 0.5f);
            int lands = t + 30;
            thrown[sent++ % THROWN] = new float[]{spot[0], spot[1], p[0], p[1], lands};
            plan(lands, lands + 3, new Hit.Circle(spot[0], spot[1], 1.2f * size, 0, 2.5f));
            f.sound("entity.sheep.hurt", p[0], 3, p[1], 2f, 1.5f);
        }
        for (int i = 0; i < THROWN; i++) {
            float[] s = thrown[i];
            if (s == null || t > s[4] + 8) continue;
            float gone = clamp01(1 - (s[4] - t) / 30f);
            float x = lerp(s[2], s[0], gone), z = lerp(s[3], s[1], gone);
            float y = lerp(3.5f, 0, gone) + sin(gone * Math.PI) * 4;
            f.prop("flung" + i, "mob:sheep", x, y, z, t * 0.7f * (gone < 1 ? 1 : 0), 1.1f);
            if (gone < 1) f.dust(0xFF8FD0, x, y + 0.5f, z, 2, 0.3f, 1.4f);
            if (t == (int) s[4]) {
                f.particle("POOF", s[0], 0.3f, s[1], 18, 0.8f);
                f.sound("block.wool.break", s[0], 0, s[1], 3f, 0.7f);
            }
        }
    }
}
