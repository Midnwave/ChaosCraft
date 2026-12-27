package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;

/**
 * A plush octopus spreads its arms and turns for a cuddle: hop each arm as it comes round. Every hiccup
 * spins it the other way, and slaps a spare arm down on whoever is fullest.
 */
final class CuddleOctopus extends FluffyYard {
    private static final float OUT = 7;

    private Bone head, slapper;
    private Bone[] arms;
    private float[] angle;
    private int count, every, slapAt = -100;
    private float slapX, slapZ;

    @Override
    protected float yard() {
        return 11;
    }

    @Override
    protected void edge(Bone bone) {
        FluffyShapes.at(bone, Shapes.ring("pink_wool", yard(), 44, 0.25f, 0.6f, 0.3f), 0, 0, OUT);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, OUT, yard());
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("active-ticks")) + 20;
    }

    @Override
    protected void make() {
        count = Math.round(stage.option("arms"));
        every = Math.max(48, beat(stage.option("hic-every")));
        // Never so slow that the inner end of an arm cannot be cleared in one jump
        float spin = Math.max(0.022f, stage.option("spin") * stage.speed()) * (stage.random.nextBoolean() ? 1 : -1);

        // The whole turning is worked out ahead, hiccups and all
        angle = new float[duration() + 60];
        angle[0] = stage.random.nextFloat() * 6.28f;
        float way = 1;
        for (int t = 1; t < angle.length; t++) {
            int since = t - stage.warn();
            if (since > 0 && since % every == 0) way = -way;
            angle[t] = angle[t - 1] + (since > 0 ? spin * way : 0);
        }
        // The arms begin well away from where you stand
        float clear = (float) Math.PI + (float) Math.PI / count - angle[stage.warn()];
        for (int t = 0; t < angle.length; t++) angle[t] += clear;

        for (int i = 0; i < count; i++) {
            int arm = i;
            plan(stage.warn(), duration(), t -> {
                float a = angle[t] + arm * 6.2832f / count;
                return new Hit.Lane(sin(a) * 2.6f, OUT + cos(a) * 2.6f, sin(a) * 12, OUT + cos(a) * 12,
                        0.5f * size, 0, 0.7f);
            });
        }
        plan(stage.warn(), duration(), new Hit.Circle(0, OUT, 2.4f, 0, 5));

        head = bone();
        FluffyShapes.ball(head, "magenta_wool", 0, 2.4f, 0, 2.1f);
        FluffyShapes.ball(head, "pink_wool", 0, 1.2f, 0, 1.7f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(head, "white_concrete", side * 0.75f, 2.8f, 1.95f, 0.75f, 0.85f, 0.2f);
            FluffyShapes.add(head, "black_concrete", side * 0.75f, 2.72f, 2.07f, 0.42f, 0.5f, 0.1f);
            FluffyShapes.add(head, "pink_concrete", side * 1.3f, 2.1f, 1.75f, 0.45f, 0.25f, 0.15f);
        }
        FluffyShapes.add(head, "red_concrete", 0, 1.85f, 2.05f, 0.7f, 0.2f, 0.12f);
        arms = new Bone[count];
        for (int i = 0; i < count; i++) {
            arms[i] = bone();
            for (int n = 0; n < 12; n++) {
                float far = 2.6f + n * 0.82f;
                float fat = 0.62f - n * 0.025f;
                FluffyShapes.add(arms[i], n % 2 == 0 ? "magenta_wool" : "pink_wool", 0, fat / 2, far, fat * size, fat, 0.86f);
                if (n % 2 == 0) FluffyShapes.add(arms[i], "white_wool", 0, fat + 0.04f, far, 0.24f, 0.08f, 0.24f);
            }
        }
        slapper = bone();
        for (int n = 0; n < 7; n++) {
            FluffyShapes.ball(slapper, n % 2 == 0 ? "magenta_wool" : "pink_wool", 0, 0.7f + n * 0.95f, 0, 0.8f - n * 0.05f);
        }
        FluffyShapes.disc(slapper, "pink_concrete", 0, 0.2f, 0, 1.5f, 0.35f);
    }

    @Override
    protected void play(int t, Frame f) {
        float rise = smooth(t / 20f);
        int since = t - stage.warn();
        int left = since > 0 ? every - since % every : every - since;
        boolean building = left <= 20 && since > -20;
        float shake = building ? sin(t * 1.8) * 0.12f : 0;
        f.bone(head).at(shake, -6 * (1 - rise) + (since > 0 && since % every < 10 ? Hics.hop(since % every, 10) : 0), OUT)
                .rotY(Math.atan2(stage.target.pos.x, stage.target.pos.z - OUT));
        if (building && left == 20) {
            f.sound("entity.fox.sniff", 0, 4, OUT, 3f, 1.4f);
            f.notice("hic... it's turning round!", 0xFF9AD5);
        }
        for (int i = 0; i < count; i++) {
            float a = angle[Math.min(t, angle.length - 1)] + i * 6.2832f / count;
            f.bone(arms[i]).at(0, -1.5f * (1 - rise), OUT).rotY(a);
            if (since > 0 && t % 2 == 0) {
                f.particle("HEART", sin(a) * 11, 0.8f, OUT + cos(a) * 11, 1, 0.1f);
            }
        }
        if (since > 0 && since % every == 0 && t + 40 < duration()) {
            Hics.hic(f, 0, 4.5f, OUT);
            Actor prey = Hics.fullest(stage);
            slapX = prey.pos.x;
            slapZ = prey.pos.z;
            slapAt = t + Math.max(22, beat(30));
            plan(slapAt, slapAt + 3, new Hit.Circle(slapX, slapZ, 1.7f * size, 0, 3));
        }
        int down = slapAt - t;
        Frame.State arm = f.bone(slapper);
        if (down > beat(30) + 1 || down < -10) arm.hide();
        else {
            float tip = down > 6 ? 0.25f : Math.max(0, down) / 24f;
            arm.at(slapX, down > 6 ? 5 : down > 0 ? down * 5 / 6f : 0, slapZ).rotX(tip).scale(size);
            if (down == 0) {
                f.sound("entity.slime.squish", slapX, 0, slapZ, 3f, 0.5f);
                f.particle("CLOUD", slapX, 0.3f, slapZ, 30, 1.5f);
            }
        }
        if (since > 0 && t % 14 == 0) f.sound("entity.squid.ambient", 0, 3, OUT, 2f, 1.6f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        return rehearse(t, me);
    }
}
