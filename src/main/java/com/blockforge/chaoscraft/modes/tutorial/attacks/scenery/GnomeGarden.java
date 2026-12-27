package com.blockforge.chaoscraft.modes.tutorial.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;

import java.util.ArrayList;
import java.util.List;

/**
 * Garden gnomes only move when nobody is looking. Keep them in view until they get bored, while
 * flower pots roll across the lawn and make you watch your feet at the same time.
 */
class GnomeGarden extends DodgeScript {
    private static final float YARD = 12f;
    private static final float SEEN = (float) Math.toRadians(52);
    private static final int BORED = 30;

    private static final class Gnome {
        float x, z;
        int from, till;
        boolean seen;
    }

    private Bone garden;
    private Bone[] bodies, pots;
    private Gnome[] gnomes;
    private final List<float[]> rolls = new ArrayList<>();
    private int waves, each, stay, potGap;
    private float creep, potSpeed;

    @Override
    protected void build() {
        rail(Fence.circle(0, 0, YARD));
        waves = Math.round(stage.option("waves"));
        each = Math.round(stage.option("gnomes"));
        creep = Math.min(0.17f, stage.option("creep-speed") * stage.speed());
        stay = Math.max(100, Math.round(stage.option("wave-ticks") / stage.speed()));
        potGap = Math.max(28, Math.round(stage.option("pot-gap") / stage.speed()));
        potSpeed = 0.22f * stage.speed();
        gnomes = new Gnome[waves * each];
        // The first lot sneaks up behind; after that each lot comes from somewhere else
        double arc = Math.PI;
        for (int w = 0; w < waves; w++) {
            for (int i = 0; i < each; i++) {
                Gnome g = new Gnome();
                double a = arc + (i - (each - 1) / 2.0) * 0.3 + (stage.random.nextDouble() - 0.5) * 0.15;
                float r = 9.6f + stage.random.nextFloat() * 1.6f;
                g.x = sin(a) * r;
                g.z = cos(a) * r;
                g.from = stage.warn() + w * stay;
                g.till = g.from + stay - BORED;
                gnomes[w * each + i] = g;
            }
            arc += (stage.random.nextBoolean() ? 1 : -1) * (1.7 + stage.random.nextDouble() * 1.2);
        }

        garden = bone();
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            float x = sin(a) * 12.8f;
            float z = cos(a) * 12.8f;
            garden.add(Toy.box("oak_leaves", x, 0.6f, z, 2.2f, 1.2f, 1.0f).rotY(a));
            garden.add(Toy.box(i % 3 == 0 ? "rose_bush[half=lower]" : i % 3 == 1 ? "sunflower[half=upper]" : "peony[half=upper]",
                    x, 1.6f, z, 1, 1, 1));
        }
        bodies = new Bone[each];
        for (int i = 0; i < each; i++) {
            Bone b = bone();
            String hat = i % 3 == 0 ? "red" : i % 3 == 1 ? "blue" : "purple";
            for (int k = -1; k <= 1; k += 2) b.add(Toy.box("black_concrete", k * 0.2f, 0.12f, 0.05f, 0.25f, 0.24f, 0.4f));
            b.add(Toy.box(hat + "_wool", 0, 0.55f, 0, 0.7f, 0.65f, 0.55f));
            b.add(Toy.box("white_terracotta", 0, 1.1f, 0, 0.55f, 0.5f, 0.5f));
            b.add(Toy.box("white_wool", 0, 0.92f, 0.24f, 0.6f, 0.45f, 0.18f));
            for (int k = -1; k <= 1; k += 2) b.add(Toy.box("black_concrete", k * 0.13f, 1.19f, 0.26f, 0.09f, 0.09f, 0.04f));
            b.add(Toy.box(hat + "_concrete", 0, 1.45f, 0, 0.64f, 0.22f, 0.64f));
            b.add(Toy.box(hat + "_concrete", 0, 1.66f, -0.03f, 0.42f, 0.24f, 0.42f));
            b.add(Toy.box(hat + "_concrete", 0, 1.87f, -0.08f, 0.22f, 0.22f, 0.22f));
            bodies[i] = b;
        }
        pots = new Bone[4];
        for (int i = 0; i < pots.length; i++) {
            pots[i] = bone();
            Toy.wheel(pots[i], "terracotta", 0, 0, 0, 0.45f, 0.8f);
            pots[i].add(Toy.box("decorated_pot", 0, 0, 0, 0.5f, 0.5f, 0.95f));
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return stage.warn() + waves * stay + 40;
    }

    private boolean watched(Gnome g) {
        for (Actor actor : stage.actors) {
            if (actor.looksAt(g.x, g.z, SEEN) && actor.distanceXZ(g.x, g.z) < 24) return true;
        }
        return false;
    }

    /** Where flower pot {@code p} is during tick t, or null when it is not rolling. */
    private float[] pot(float[] p, int t) {
        float d = (t - p[4]) * potSpeed;
        return d < 0 || d > 20 ? null : new float[]{p[0] + p[2] * d, p[1] + p[3] * d};
    }

    private Hit hitOf(float[] p, int t) {
        float[] at = pot(p, t);
        return at == null ? null : new Hit.Circle(at[0], at[1], 0.75f, 0, 1.0f);
    }

    @Override
    protected void frame(int t, Frame f) {
        float down = 6 * (1 - smooth(t / 18f)) + 7 * smooth((t - duration() + 16) / 16f);
        f.bone(garden).at(0, -down, 0);
        if (t >= stage.warn() && t < duration() - 70 && (t - stage.warn()) % potGap == potGap / 2) {
            Actor p = stage.actors.get(stage.random.nextInt(stage.actors.size()));
            double a = stage.random.nextDouble() * Math.PI * 2;
            float x = p.pos.x + sin(a) * 10;
            float z = p.pos.z + cos(a) * 10;
            rolls.add(new float[]{x, z, -sin(a), -cos(a), t + 24});
        }
        for (int i = 0; i < each; i++) f.bone(bodies[i]).hide();
        for (int n = 0; n < gnomes.length; n++) {
            Gnome g = gnomes[n];
            // They pop up a little before their turn, so there is time to turn round
            int since = t - (g.from - 24);
            // Gone before the next lot needs the same blocks
            if (since < 0 || t >= g.till + 6) continue;
            boolean awake = t >= g.from + 10 && t < g.till;
            boolean seen = watched(g);
            if (awake && !seen) {
                Actor near = stage.target;
                for (Actor actor : stage.actors) {
                    if (actor.distanceXZ(g.x, g.z) < near.distanceXZ(g.x, g.z)) near = actor;
                }
                float dx = near.pos.x - g.x;
                float dz = near.pos.z - g.z;
                float away = (float) Math.hypot(dx, dz);
                if (away > 0.5f) {
                    g.x += dx / away * creep;
                    g.z += dz / away * creep;
                }
            }
            if (awake && seen != g.seen) {
                f.sound(seen ? "block.wood.place" : "entity.villager.ambient", g.x, 1, g.z, 1.6f, seen ? 1.6f : 1.9f);
            }
            g.seen = seen;
            Actor face = stage.target;
            float yaw = (float) Math.atan2(face.pos.x - g.x, face.pos.z - g.z);
            float sink = t >= g.till ? smooth((t - g.till) / 6f) * 2.4f : 0;
            float up = since < 16 ? (1 - smooth(since / 16f)) * 2.2f : 0;
            float hop = awake && !seen ? Math.abs(sin(t * 0.8 + n)) * 0.3f : 0;
            f.bone(bodies[n % each]).at(g.x, hop - up - sink, g.z).rotY(yaw).rotZ(awake && !seen ? sin(t * 0.8 + n) * 0.15 : 0);
            if (since == 0) {
                f.particle("POOF", g.x, 0.4f, g.z, 15, 0.5f);
                f.sound("block.grass.break", g.x, 1, g.z, 2f, 0.6f);
            }
            if (t == g.from - 24 && n % each == 0) f.sound("entity.evoker.cast_spell", g.x, 1, g.z, 2f, 1.8f);
            if (awake) {
                if (t % 5 == 0) f.dust(seen ? 0x60E060 : 0xFF4030, g.x, 2.3f, g.z, 2, 0.1f, 1.4f);
                f.hit(new Hit.Circle(g.x, g.z, 0.65f, 0, 2.0f));
            }
            if (t == g.till) f.particle("HAPPY_VILLAGER", g.x, 1.6f, g.z, 10, 0.4f);
        }
        int shown = 0;
        for (int i = rolls.size() - 1; i >= 0 && shown < pots.length; i--) {
            float[] p = rolls.get(i);
            if (t - p[4] < 0) {
                if (t % 4 == 0) f.warn(new Hit.Lane(p[0], p[1], p[0] + p[2] * 18, p[1] + p[3] * 18, 0.75f, 0, 1), 0xFF8030);
                f.bone(pots[shown++]).at(p[0], 0.55f, p[1]).rotY((float) Math.atan2(p[2], p[3]) + Math.PI / 2);
                continue;
            }
            float[] at = pot(p, t);
            if (at == null) continue;
            f.hit(hitOf(p, t));
            f.bone(pots[shown++]).at(at[0], 0.55f, at[1]).rotY((float) Math.atan2(p[2], p[3]) + Math.PI / 2)
                    .rotZ((t - p[4]) * potSpeed * 2);
            if (t % 3 == 0) f.particle("POOF", at[0], 0.2f, at[1], 2, 0.2f);
            if (t % 10 == 0) f.sound("block.decorated_pot.step", at[0], 0.5f, at[1], 2f, 0.7f);
        }
        for (int i = shown; i < pots.length; i++) f.bone(pots[i]).hide();
        if (t == 4) f.notice("The gnomes only move when you are not looking", 0xFFD84A);
        if (t == duration() - 30) {
            f.notice("The gnomes have dozed off", 0x80FF80);
            f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
        }
    }

    /** The nearest gnome still awake or about to be, or null. */
    private Gnome nearest(int t, Actor me) {
        Gnome best = null;
        for (Gnome g : gnomes) {
            if (t < g.from - 24 || t >= g.till) continue;
            if (best == null || me.distanceXZ(g.x, g.z) < me.distanceXZ(best.x, best.z)) best = g;
        }
        return best;
    }

    /** Whether standing at a spot is clear of every gnome, and of every pot for the next while. */
    private boolean safe(int t, float x, float z) {
        for (float[] p : rolls) {
            for (int k = 0; k < 26; k++) {
                float[] at = pot(p, t + k);
                if (at != null && Math.hypot(x - at[0], z - at[1]) < 1.35f) return false;
            }
        }
        for (Gnome g : gnomes) {
            if (t >= g.from - 24 && t < g.till && Math.hypot(x - g.x, z - g.z) < 2) return false;
        }
        return true;
    }

    /** Whether the walk to a spot crosses no pot on the way there. */
    private boolean clearWay(int t, Actor me, float x, float z) {
        float px = me.pos.x;
        float pz = me.pos.z;
        for (int k = 0; k < 30; k++) {
            float dx = x - px;
            float dz = z - pz;
            float away = (float) Math.hypot(dx, dz);
            if (away < 1e-3f) return true;
            float step = Math.min(Sim.SPRINT, away) / away;
            px += dx * step;
            pz += dz * step;
            for (float[] p : rolls) {
                float[] at = pot(p, t + k);
                if (at != null && Math.hypot(px - at[0], pz - at[1]) < 1.15f) return false;
            }
            for (Gnome g : gnomes) {
                if (t >= g.from - 24 && t < g.till && Math.hypot(px - g.x, pz - g.z) < 1.3f) return false;
            }
        }
        return true;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float[] to = null;
        if (!safe(t, me.pos.x, me.pos.z)) {
            to = DodgeScript.nearest(me, (x, z) -> safe(t, x, z) && clearWay(t, me, x, z) && Math.hypot(x, z) < 7.5f, 7);
        }
        Coach go = to == null ? Coach.NONE : Coach.run(to[0], to[1], "Sidestep");
        // Drift back to the middle of the lawn, where there is room on every side
        if (to == null && Math.hypot(me.pos.x, me.pos.z) > 2.5f && safe(t, me.pos.x * 0.85f, me.pos.z * 0.85f)
                && clearWay(t, me, me.pos.x * 0.85f, me.pos.z * 0.85f)) {
            go = Coach.go(me.pos.x * 0.85f, me.pos.z * 0.85f, "Back to the middle");
        }
        Gnome g = nearest(t, me);
        if (g == null) return go;
        // All of a lot stand close together, so one look covers them
        float x = 0;
        float z = 0;
        int n = 0;
        for (Gnome other : gnomes) {
            if (t < other.from - 24 || t >= other.till) continue;
            x += other.x;
            z += other.z;
            n++;
        }
        return go.lookingAt(x / n, z / n).saying(to == null ? "Watch the gnomes!" : "Sidestep, still watching");
    }
}
