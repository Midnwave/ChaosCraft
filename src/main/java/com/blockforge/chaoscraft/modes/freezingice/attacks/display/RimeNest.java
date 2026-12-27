package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A spider of ice hangs over you on eight long legs. Burst its egg sacs before it finishes feeding,
 * while its legs keep spearing the spot you stand on.
 */
public class RimeNest extends FrostJob {
    private static final int LEGS = 8, FUSE = 30;
    private static final float FOOT = 5.2f, HIGH = 4.6f;

    private final Tasks.WeakPoints weak = new Tasks.WeakPoints();
    private int count, health, gap;
    private float turn;
    private float[][] sacs;
    private final List<float[]> stabs = new ArrayList<>();
    private Bone body, threads;
    private Bone[] sacBones, thigh, shin, tip;
    private final boolean[] burst = new boolean[6];

    @Override
    protected void make() {
        count = Math.round(stage.option("sacs"));
        health = Math.round(stage.option("sac-health"));
        gap = Math.max(14, Math.round(stage.option("stab-gap") / stage.speed()));
        turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        float s = clamp(stage.size(), 0.85f, 1.25f);

        body = bone();
        orb(body, "packed_ice", 0, 0, -1.0f * s, 1.25f * s);
        orb(body, "blue_ice", 0, -0.1f, 0.55f * s, 0.75f * s);
        box(body, "snow_block", 0, 1.1f * s, -1.0f * s, 1.3f * s, 0.2f, 1.3f * s).rotY(0.6);
        for (int i = 0; i < 4; i++) {
            box(body, "redstone_block", (i - 1.5f) * 0.3f * s, (i % 2) * 0.2f, 1.28f * s, 0.18f, 0.18f, 0.1f).glow(0xFF2222);
        }
        for (int side = -1; side <= 1; side += 2) {
            beam(body, "white_concrete", side * 0.3f * s, -0.3f, 1.2f * s, side * 0.2f * s, -1.0f, 1.45f * s, 0.18f);
            icicle(body, side * 0.2f * s, -1.0f, 1.45f * s, 0.5f, 0.14f);
        }
        for (int i = 0; i < 9; i++) {
            icicle(body, sin(i * 2.4) * 0.8f * s, -0.9f * s, -1.0f * s + cos(i * 2.4) * 0.8f * s, 0.5f + i % 3 * 0.2f, 0.16f);
        }
        threads = bone();
        for (int i = 0; i < 3; i++) {
            double a = i * Math.PI * 2 / 3;
            beam(threads, "white_stained_glass", sin(a) * 0.6f, 0, cos(a) * 0.6f, sin(a) * 2.5f, 7, cos(a) * 2.5f, 0.07f);
        }

        thigh = new Bone[LEGS];
        shin = new Bone[LEGS];
        tip = new Bone[LEGS];
        for (int i = 0; i < LEGS; i++) {
            bar(thigh[i] = bone(), "packed_ice", 0.32f * s);
            bar(shin[i] = bone(), "blue_ice", 0.24f * s);
            icicle(tip[i] = bone(), 0, 1.3f, 0, 1.3f, 0.34f * s);
        }

        sacs = new float[count][];
        sacBones = new Bone[count];
        for (int i = 0; i < count; i++) {
            sacs[i] = around(i, count, 7.2f, turn + 0.35f);
            Bone sac = sacBones[i] = bone();
            orb(sac, "white_stained_glass", 0, 0.9f, 0, 0.75f);
            orb(sac, "sculk", 0, 0.8f, 0, 0.3f);
            box(sac, "cobweb", 0, 1.0f, 0, 1.5f, 1.5f, 1.5f);
            for (int leg = 0; leg < 4; leg++) {
                double a = leg * Math.PI / 2;
                beam(sac, "white_wool", 0, 1.2f, 0, sin(a) * 1.2f, 0.05f, cos(a) * 1.2f, 0.07f);
            }
            weak.add("sac" + i, sacs[i][0], 0.9f, sacs[i][1], 0.75f, health);
        }
    }

    @Override
    protected int window() {
        return count * (40 + health * 10) + 130;
    }

    @Override
    protected String task() {
        return "Burst every egg sac. Keep out from under her legs";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] stab : stabs) {
            if (t >= stab[2] && t < stab[2] + 4) zones.add(new Hit.Circle(stab[0], stab[1], 1.35f, 0, 3));
        }
        return zones;
    }

    private float legAngle(int i) {
        return turn + (i + 0.5f) * (float) (Math.PI * 2 / LEGS);
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn() || (t - stage.warn()) % gap != 0) return;
        Actor prey = stage.actors.get(stabs.size() % stage.actors.size());
        // The leg on that side does it, or its neighbour if it is still busy
        float way = heading(prey.pos.x, prey.pos.z);
        int best = -1;
        for (int i = 0; i < LEGS; i++) {
            boolean busy = false;
            for (float[] stab : stabs) busy |= stab[3] == i && t < stab[2] + 14;
            if (!busy && (best < 0 || Math.abs(wrap(legAngle(i) - way)) < Math.abs(wrap(legAngle(best) - way)))) best = i;
        }
        if (best < 0) return;
        stabs.add(new float[]{prey.pos.x, prey.pos.z, t + FUSE, best});
        replan();
    }

    @Override
    public void onStrike(String id, Actor by) {
        weak.strike(id, now);
    }

    @Override
    protected boolean done() {
        return weak.allBroken();
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        float fall = succeeded() ? smooth((t - succeededAt()) / 14f) : 0;
        float by = lerp(12, HIGH, rise) - fall * 3.6f + 0.2f * sin(t * 0.12);
        float face = heading(stage.target.pos.x, stage.target.pos.z);
        f.bone(body).at(0, by, 0).rotY(face);
        Frame.State silk = f.bone(threads).at(0, by + 0.8f, 0);
        if (succeeded()) silk.hide();

        for (int i = 0; i < LEGS; i++) {
            float a = legAngle(i);
            float x = sin(a) * FOOT, y = 0, z = cos(a) * FOOT;
            for (float[] stab : stabs) {
                if ((int) stab[3] != i || succeeded()) continue;
                int left = (int) stab[2] - t;
                if (left > FUSE || left < -14) continue;
                float out = left > 0 ? smooth((FUSE - left) / 14f) : 1 - smooth((-left - 6) / 8f);
                float up = left > 8 ? 4.0f * smooth((FUSE - left) / 14f) : left > 0 ? 4.0f * left / 8f : 0;
                x = lerp(x, stab[0], out);
                z = lerp(z, stab[1], out);
                y = up;
            }
            float kx = x * 0.55f + sin(a) * 0.9f, kz = z * 0.55f + cos(a) * 0.9f;
            float ky = Math.max(by, y) + 1.6f - fall * 2.5f;
            stretch(f, thigh[i], sin(a) * 0.6f, by, cos(a) * 0.6f, kx, ky, kz);
            stretch(f, shin[i], kx, ky, kz, x, y + 1.0f, z);
            f.bone(tip[i]).at(x, y - 3 * (1 - rise), z);
        }
        for (float[] stab : stabs) {
            int left = (int) stab[2] - t;
            if (succeeded()) break;
            if (left > 0 && left <= FUSE && t % 4 == 0) {
                f.dust(0x99DDFF, stab[0], 0.2f, stab[1], 6, 0.8f, 1.3f);
                f.particle("ITEM_COBWEB", stab[0], 0.4f, stab[1], 2, 0.3f);
            }
            if (left == FUSE) f.sound("entity.spider.ambient", stab[0], 3, stab[1], 3f, 0.5f);
            if (left == 0) {
                thud(f, stab[0], stab[1]);
                chill(f, 2, stab[0], stab[1], 2.2f);
            }
        }

        for (int i = 0; i < count; i++) {
            boolean broken = weak.broken("sac" + i);
            float pulse = 1 + 0.07f * sin(t * 0.25 + i) - 0.12f * (health - weak.health("sac" + i)) / health;
            Frame.State sac = f.bone(sacBones[i]).at(sacs[i][0], -2 * (1 - rise), sacs[i][1]).scale(pulse);
            if (broken) {
                sac.hide();
                if (!burst[i]) {
                    burst[i] = true;
                    f.particle("ITEM_SLIME", sacs[i][0], 1, sacs[i][1], 30, 0.7f);
                    f.particle("SQUID_INK", sacs[i][0], 1, sacs[i][1], 12, 0.5f);
                    f.sound("entity.turtle.egg_crack", sacs[i][0], 1, sacs[i][1], 3f, 0.5f);
                    f.sound("entity.spider.hurt", 0, by, 0, 3f, 0.6f);
                }
            } else if (t % 16 == i * 3 % 16) {
                f.particle("SCULK_CHARGE_POP", sacs[i][0], 1.6f, sacs[i][1], 4, 0.3f);
            }
        }
        if (!succeeded() && t > 4) weak.declare(f);
        if (t == 2) f.sound("entity.spider.ambient", 0, 5, 0, 4f, 0.4f);
        if (t == succeededAt()) f.sound("entity.spider.death", 0, 2, 0, 4f, 0.4f);
        if (t % 8 == 0) frost(f, 0, by, 0, 6, 1.4f);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        // Nearest sac first
        int best = -1;
        for (int i = 0; i < count; i++) {
            if (!weak.broken("sac" + i)
                    && (best < 0 || me.distanceXZ(sacs[i][0], sacs[i][1]) < me.distanceXZ(sacs[best][0], sacs[best][1]))) {
                best = i;
            }
        }
        return best < 0 ? Coach.NONE : weak.coach(me, "sac" + best, "Burst the egg sacs");
    }
}
