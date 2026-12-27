package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

import java.util.ArrayList;
import java.util.List;

/**
 * A heart balloon wants to be your friend. Needles rain everywhere except under it, so stay close as it
 * wanders, until it turns red: then get out before it bursts. A pink puff-up is only teasing.
 */
final class BalloonBuddy extends Reflex {
    private record Pop(int swell, int burst, int back) {}

    private final List<Pop> pops = new ArrayList<>();
    private final List<Integer> teases = new ArrayList<>();
    private Bone calm, angry, string, shade;
    private float[][] path;
    private float wide;
    private int known;

    @Override
    protected float yard() {
        return sized(6);
    }

    @Override
    protected void make() {
        wide = stage.option("shadow") * size;
        int count = Math.round(stage.option("pops"));
        int stay = Math.max(52, beat(64));
        int swell = Math.max(18, beat(20));
        int move = Math.max(26, beat(28));
        int at = stage.warn();
        for (int j = 0; j < count; j++) {
            pops.add(new Pop(at + stay, at + stay + swell, at + stay + swell + 3 + move));
            at += stay + swell + 3 + move;
        }
        end = at + 42;
        int fakes = Math.round(stage.option("teases"));
        for (int i = 0; i < fakes; i++) {
            Pop pop = pops.get(i % count);
            teases.add(pop.swell() - stay + 16 + stage.random.nextInt(Math.max(1, stay - 40)));
        }

        float speed = 0.085f * stage.option("drift") * stage.speed();
        path = new float[end + 1][];
        float x = 0, z = 0;
        float[] goal = somewhere(0, 0, 2.8f, 9);
        for (int t = 0; t <= end; t++) {
            Pop pop = null;
            for (Pop p : pops) {
                if (t >= p.swell() && t < p.back()) pop = p;
            }
            if (pop != null) {
                // Still while it swells, then a new one blows up close by
                if (t == pop.burst() + 3) {
                    float[] next = somewhere(x, z, 2.2f, 3.2f);
                    x = next[0];
                    z = next[1];
                    goal = somewhere(x, z, 2.5f, 9);
                }
            } else if (t > stage.warn()) {
                float dx = goal[0] - x, dz = goal[1] - z, far = (float) Math.hypot(dx, dz);
                if (far < speed * 2) {
                    goal = somewhere(x, z, 2.5f, 9);
                } else {
                    x += dx / far * speed;
                    z += dz / far * speed;
                }
            }
            path[t] = new float[]{x, z};
        }
        for (int t = stage.warn(); t < end - 8; t++) {
            boolean resting = false;
            for (Pop p : pops) resting |= t >= p.swell() && t < p.back();
            if (resting) continue;
            Hit outside = new Hit.Sector(path[t][0], path[t][1], wide, 2 * yard() + 2, (float) -Math.PI,
                    (float) Math.PI, 0, 3);
            // Only just ahead, or red rings would be drawn where the shadow has not got to yet
            dangers.add(t, t + 1, tick -> tick <= known ? outside : null);
        }
        for (Pop p : pops) {
            float[] spot = path[p.swell()];
            dangers.add(p.burst(), p.burst() + 3, new Hit.Circle(spot[0], spot[1], wide + 0.35f, 0, 4));
        }

        calm = heart("pink_concrete", "pink_wool");
        angry = heart("red_concrete", "red_wool");
        string = bone();
        FluffyShapes.add(string, "white_wool", 0, 1.9f, 0, 0.07f, 3.4f, 0.07f);
        FluffyShapes.add(string, "gold_block", 0, 3.55f, 0, 0.35f, 0.2f, 0.35f);
        shade = bone();
        FluffyShapes.disc(shade, "pink_stained_glass", 0, 0.04f, 0, wide - 0.15f, 0.05f);
    }

    /** A spot in the yard between two distances of another. */
    private float[] somewhere(float x, float z, float least, float most) {
        float[] spot = {0, 0};
        for (int i = 0; i < 40; i++) {
            double a = stage.random.nextFloat() * Math.PI * 2;
            float out = (float) Math.sqrt(stage.random.nextFloat()) * (yard() - 1.6f);
            spot = new float[]{sin(a) * out, cos(a) * out};
            double far = Math.hypot(spot[0] - x, spot[1] - z);
            if (far >= least && far <= most) break;
        }
        return spot;
    }

    private Bone heart(String skin, String shine) {
        Bone b = bone();
        FluffyShapes.ball(b, skin, -0.55f, 0.45f, 0, 0.72f);
        FluffyShapes.ball(b, skin, 0.55f, 0.45f, 0, 0.72f);
        b.add(FluffyShapes.box(skin, 0, -0.1f, 0, 1.45f, 1.45f, 0.95f).rotZ(Math.PI / 4));
        b.add(FluffyShapes.box(shine, -0.75f, 0.75f, 0.68f, 0.3f, 0.45f, 0.1f).rotZ(0.6));
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(b, "black_concrete", side * 0.42f, 0.35f, 0.75f, 0.2f, 0.28f, 0.08f);
        }
        FluffyShapes.add(b, "black_concrete", 0, -0.08f, 0.72f, 0.5f, 0.1f, 0.08f);
        return b;
    }

    @Override
    protected void play(int t, Frame f) {
        known = t + 4;
        replan();
        if (t == 4) f.notice("Stay under your balloon. Run when it turns RED!", 0xFF6FA8);
        int now = Math.min(end, t);
        float x = path[now][0], z = path[now][1];
        Pop pop = null;
        for (Pop p : pops) {
            if (t >= p.swell() && t < p.back()) pop = p;
        }
        float grow = smooth(t / 20f);
        float bob = 4.1f + 0.15f * sin(t * 0.13);
        boolean red = pop != null && t < pop.burst();
        boolean gone = pop != null && t >= pop.burst();
        if (gone && t >= pop.burst() + 8) {
            grow = smooth((t - pop.burst() - 8) / (float) Math.max(1, pop.back() - pop.burst() - 12));
            gone = false;
        }
        float tease = 0;
        for (int at : teases) {
            if (t >= at && t < at + 14) tease = sin(Math.PI * (t - at) / 14f);
        }
        Frame.State pink = f.bone(calm), crimson = f.bone(angry);
        Frame.State cord = f.bone(string), shadow = f.bone(shade);
        if (red) {
            pink.hide();
            float swollen = 1.1f + 0.5f * smooth((t - pop.swell()) / (float) (pop.burst() - pop.swell()));
            crimson.at(x + 0.08f * sin(t * 2.7), bob, z).scale(swollen);
            if (t % 3 == 0) ring(f, 0xFF2020, x, 0.15f, z, wide + 0.3f, 18);
            if ((t - pop.swell()) % 4 == 0) {
                f.sound("block.note_block.pling", x, 3, z, 3f, 0.9f + (t - pop.swell()) * 0.05f);
            }
        } else {
            crimson.hide();
            if (gone) pink.hide();
            else pink.at(x, bob, z).scale(grow * (1 + 0.25f * tease));
        }
        if (gone) {
            cord.hide();
            shadow.hide();
        } else {
            cord.at(x, 0, z).scale(1, grow, 1);
            shadow.at(x, 0, z).scale(grow, 1, grow);
        }
        for (int at : teases) {
            if (t == at) f.sound("entity.item.pickup", x, 3, z, 2f, 0.7f);
        }
        for (Pop p : pops) {
            if (t == p.swell()) f.sound("entity.puffer_fish.blow_up", x, 3, z, 4f, 0.8f);
            if (t == p.burst()) {
                f.sound("entity.firework_rocket.blast", x, 3, z, 4f, 1.2f);
                f.particle("EXPLOSION", x, 1.5f, z, 8, wide * 0.6f);
                FluffyShapes.confetti(f, x, 2, z, wide, 12);
            }
        }

        // The needle rain, everywhere the balloon is not
        if (t >= stage.warn() && pop == null && t < end - 8) {
            int shown = 0;
            for (int i = 0; i < 40 && shown < 14; i++) {
                double a = i * 2.399;
                float out = (float) Math.sqrt((i + 0.5f) / 40f) * yard();
                float px = sin(a) * out, pz = cos(a) * out;
                if (Math.hypot(px - x, pz - z) < wide + 0.3f) continue;
                float fall = 4.5f - ((t * 0.45f + i * 1.7f) % 4.5f);
                f.prop("needle" + i, "item:pointed_dripstone", px, fall, pz, 0, 1.1f);
                if ((t + i) % 5 == 0) f.particle("CRIT", px, 0.2f, pz, 2, 0.3f);
                shown++;
            }
            if (t % 5 == 0) f.sound("block.pointed_dripstone.land", x, 0, z + wide + 1, 1.5f, 1.6f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Pop pop = null;
        for (Pop p : pops) {
            if (t >= p.swell() && t < p.back()) pop = p;
        }
        if (pop == null) {
            float[] to = path[Math.min(end, Math.max(t + 4, stage.warn()))];
            return Coach.run(to[0], to[1], "Stay under it");
        }
        if (t >= pop.burst() + 3) {
            float[] to = path[Math.min(end, pop.back())];
            return Coach.run(to[0], to[1], "Over to the new one");
        }
        float[] spot = path[pop.swell()];
        float clear = wide + 0.75f;
        if (me.distanceXZ(spot[0], spot[1]) >= clear) return Coach.NONE;
        float[] out = nearest(me, (x, z) -> Math.hypot(x - spot[0], z - spot[1]) >= clear + 0.1f
                && Math.hypot(x, z) <= yard() - 0.2f, 12);
        return out == null ? Coach.NONE : Coach.run(out[0], out[1], "Red! Get out!");
    }
}
