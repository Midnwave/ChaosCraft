package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Six great eyes sit round the yard. Some of them open: whichever way you face, it must not be toward an
 * open one. Meanwhile things claw up out of the floor under you, so you have to move half blind.
 */
final class CouncilOfEyes extends DreamScript {
    private static final int EYES = 6;
    private static final float RADIUS = 11;
    private static final float HEIGHT = 2.8f;

    private final Bone[] balls = new Bone[EYES];
    private final Bone[] tops = new Bone[EYES];
    private final Bone[] bottoms = new Bone[EYES];
    private final Bone[] stalks = new Bone[EYES];
    private Bone[] claws;
    private boolean[][] opens;
    private float[][] grabs;
    private float turned, eyeSize;
    private int glances, period, stare, first;

    @Override
    protected void build() {
        eyeSize = 1.25f * stage.size();
        turned = roll(0, TAU);
        glances = Math.round(stage.option("glances"));
        stare = Math.max(16, ticks(stage.option("stare-ticks")));
        first = stage.warn() + 4;
        period = stare + Math.max(14, ticks(20));
        opens = new boolean[glances][EYES];
        for (int g = 0; g < glances; g++) {
            int start = stage.random.nextInt(EYES);
            int step = g % 3 == 2 ? 3 : 2;
            int count = step == 3 ? 2 : (g == 0 ? 2 : 3);
            for (int i = 0; i < count; i++) opens[g][(start + i * step) % EYES] = true;
        }
        for (int i = 0; i < EYES; i++) {
            balls[i] = bone();
            Dream.eyeball(balls[i], eyeSize, "redstone_block");
            tops[i] = bone();
            Dream.lid(tops[i], eyeSize, "blackstone");
            bottoms[i] = bone();
            Dream.lid(bottoms[i], eyeSize, "polished_blackstone");
            stalks[i] = bone();
            Dream.box(stalks[i], "crimson_hyphae", 0, HEIGHT / 2 - 0.5f, 0.6f, 0.6f, HEIGHT, 0.6f);
            Dream.box(stalks[i], "nether_wart_block", 0, 0.25f, 0.6f, 1.6f, 0.5f, 1.6f);
        }
        claws = bones(3);
        for (Bone claw : claws) {
            for (int i = 0; i < 4; i++) {
                double a = PI / 2 * i + 0.4;
                Dream.beam(claw, "bone_block", sin(a) * 1.3f, 0, cos(a) * 1.3f, sin(a) * 1.0f, 1.2f, cos(a) * 1.0f, 0.28f);
                Dream.beam(claw, "bone_block", sin(a) * 1.0f, 1.2f, cos(a) * 1.0f, sin(a) * 0.2f, 1.8f, cos(a) * 0.2f, 0.2f);
            }
            Dream.disc(claw, "soul_soil", 1.5f, 0.08f, 0.05f, 3);
        }
        grabs = new float[(glances * period) / ticks(34) + 1][];
        hold(Fence.circle(0, 0, 6.5f));
    }

    private int grabEvery() {
        return ticks(34);
    }

    private int grabAt(int i) {
        return first + i * grabEvery() + lead();
    }

    @Override
    public int duration() {
        return first + glances * period + 20;
    }

    private float[] eye(int i) {
        return polar(turned + TAU * i / EYES, RADIUS);
    }

    private boolean open(int eye, int t) {
        int since = t - first;
        return since >= 0 && since / period < glances && since % period < stare && opens[since / period][eye];
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < EYES; i++) {
            // The first moments of an open eye are a grace: the lids are still parting
            if (open(i, t) && open(i, t - 5)) {
                float[] at = eye(i);
                hits.add(new Hit.Stare(at[0], at[1], 0, 0, 10));
            }
        }
        for (int i = 0; i < grabs.length; i++) {
            if (grabs[i] != null && t >= grabAt(i) && t < grabAt(i) + 5) {
                hits.add(new Hit.Circle(grabs[i][0], grabs[i][1], 1.6f * stage.size(), 0, 2));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int i = 0; i < grabs.length; i++) {
            if (grabs[i] == null && t == grabAt(i) - lead()) {
                grabs[i] = new float[]{stage.target.pos.x, stage.target.pos.z};
                replan();
                f.sound("block.sculk.spread", grabs[i][0], 0.3f, grabs[i][1], 2, 0.6f);
            }
        }
        float rise = smooth(t / 14f);
        for (int i = 0; i < EYES; i++) {
            float[] at = eye(i);
            float yaw = (float) Math.atan2(at[0], at[1]);
            float y = -3 + (HEIGHT + 3) * rise;
            boolean soon = open(i, t + 10);
            boolean wide = open(i, t);
            float gap = wide ? smooth((t - first) % period / 5f) : 0;
            float twitch = !wide && soon && t % 4 < 2 ? 0.12f : 0;
            put(f, balls[i], at[0], y, at[1]).rotY(yaw);
            put(f, tops[i], at[0], y + eyeSize * (0.38f + 0.75f * gap) + twitch, at[1]).rotY(yaw);
            put(f, bottoms[i], at[0], y - eyeSize * (0.38f + 0.75f * gap) - twitch, at[1]).rotY(yaw);
            put(f, stalks[i], at[0], -3 + 3 * rise, at[1]).rotY(yaw);
            if (wide && t % 5 == 0) {
                for (int k = 2; k < 6; k++) {
                    float s = k / 9f;
                    f.dust(0xFF2020, lerp(at[0], 0, s), lerp(y, 1.4f, s), lerp(at[1], 0, s), 1, 0.1f, 1.6f);
                }
            }
        }
        for (int i = 0; i < claws.length; i++) {
            Frame.State claw = f.bone(claws[i]);
            claw.hide();
            for (int g = i; g < grabs.length; g += claws.length) {
                if (grabs[g] == null) continue;
                int into = t - grabAt(g);
                if (into < -8 || into >= 12) continue;
                float up = into < 0 ? 0.12f : into < 8 ? 1 : 1 - (into - 8) / 4f;
                claw.visible = true;
                claw.at(grabs[g][0], 0, grabs[g][1]).rotY(g).scale(stage.size(), Math.max(0.08f, up) * stage.size(), stage.size());
                if (into == 0) {
                    f.sound("entity.evoker_fangs.attack", grabs[g][0], 0.5f, grabs[g][1], 3, 0.6f);
                    f.particle("SOUL", grabs[g][0], 0.6f, grabs[g][1], 18, 0.8f);
                }
            }
        }
        if (t >= first - 10 && t < first + glances * period) {
            int tick = (t - first + 10) % period;
            if (tick == 0) f.sound("entity.enderman.stare", 0, 3, 0, 1.5f, 0.6f);
            if (tick == 8) f.notice("They are opening. Look away.", 0xFF4040);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = super.coach(t, me);
        List<float[]> open = new ArrayList<>();
        for (int i = 0; i < EYES; i++) {
            if (open(i, t) || open(i, t + 6)) open.add(eye(i));
        }
        if (open.isEmpty()) return coach;
        float a = away(me, open);
        return coach.lookingAt(me.pos.x + sin(a) * 4, me.pos.z + cos(a) * 4).saying("Don't look at the open eyes!");
    }
}
