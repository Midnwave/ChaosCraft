package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A cyclone of cinders prowls the yard, swinging long arms of burning rubble and now and then
 * yanking you toward its heart. Walk round with the gap between two arms and fight the pull.
 */
public class CinderCyclone extends DoomZones {
    private static final float ARM = 14;

    private Bone[] rings, arms;
    private float phase, spin;
    private int turn;
    private Dodger wary;

    @Override
    protected void build() {
        spin = (float) (stage.random.nextDouble() * Kit.TAU);
        phase = (float) (stage.random.nextDouble() * 0.6 - 0.3);
        turn = stage.random.nextBoolean() ? 1 : -1;
        rings = new Bone[6];
        for (int i = 0; i < rings.length; i++) {
            float r = 0.6f + i * 0.34f;
            rings[i] = bone();
            for (int k = 0; k < 7; k++) {
                double a = Kit.TAU * k / 7;
                String block = k % 3 == 0 ? "magma_block" : (i + k) % 2 == 0 ? "gray_concrete_powder" : "light_gray_concrete_powder";
                rings[i].add(Kit.block(block, sin(a) * r, 0, cos(a) * r, r * 0.75f, 0.55f, 0.35f).rotY(a));
            }
        }
        arms = new Bone[Math.round(stage.option("arms"))];
        String[] rubble = {"netherrack", "blackstone", "magma_block", "cobbled_deepslate"};
        for (int k = 0; k < arms.length; k++) {
            arms[k] = bone();
            for (int i = 0; i < 9; i++) {
                float d = 2 + i * 1.45f;
                float size = 0.75f - i * 0.02f;
                arms[k].add(Kit.block(rubble[(i + k) % 4], stage.random.nextFloat() * 0.2f - 0.1f, 0.45f, d, size, size, size)
                        .rotY(i).rotX(i * 0.7));
                arms[k].add(Kit.block(rubble[(i + k + 2) % 4], stage.random.nextFloat() * 0.3f - 0.15f, 1.4f, d + 0.7f,
                        size * 0.6f, size * 0.6f, size * 0.6f).rotZ(i).rotY(i * 0.4));
                arms[k].add(Kit.block("orange_stained_glass", 0, 0.9f, d + 0.4f, 0.14f, 0.14f, 1.3f).rotX(i % 2 == 0 ? 0.5 : -0.5));
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9.5f);
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("active-ticks"));
    }

    /** Where the cyclone stands: it starts ahead of you and circles the middle of the yard. */
    private float[] eye(int t) {
        double a = phase + turn * Math.max(0, t - stage.warn()) * 0.014 * stage.speed();
        return new float[]{sin(a) * 4.5f, cos(a) * 4.5f};
    }

    private float armAngle(int k, int t) {
        // Capped, so that walking round with the gap stays possible
        return spin + Kit.TAU * k / arms.length + turn * Math.max(0, t - stage.warn()) * Math.min(0.042f, 0.033f * stage.speed());
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        float[] eye = eye(t);
        hits.add(new Hit.Circle(eye[0], eye[1], 1.8f * stage.size(), 0, 3));
        for (int k = 0; k < arms.length; k++) {
            hits.add(Kit.lane(eye[0], eye[1], armAngle(k, t), 1.8f, ARM, 0.75f * stage.size(), 0, 2.2f));
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float[] eye = eye(t);
        float grow = smooth(t / (stage.warn() * 0.8f));
        for (int i = 0; i < rings.length; i++) {
            float sway = sin(t * 0.12 + i) * 0.12f * i;
            put(f, rings[i], eye[0] + sway, 0.4f + i * 0.85f, eye[1] + cos(t * 0.1 + i) * 0.1f * i)
                    .rotY(t * turn * (0.3 - i * 0.025)).scale(Math.max(0.05f, grow) * stage.size());
        }
        for (int k = 0; k < arms.length; k++) {
            Frame.State arm = put(f, arms[k], eye[0], 0, eye[1]).rotY(armAngle(k, t)).scale(1, 1, Math.max(0.05f, grow));
            if (grow <= 0.05f) arm.hide();
        }
        if (t % 2 == 0) {
            burst(f, "LARGE_SMOKE", eye[0], 2.5f, eye[1], 6, 1.2f);
            burst(f, "FLAME", eye[0], 1, eye[1], 6, 0.8f);
        }
        for (int k = 0; k < arms.length && t % 3 == 0; k++) {
            float a = armAngle(k, t);
            for (int d = 3; d < 12; d += 3) burst(f, "ASH", eye[0] + sin(a) * d, 1, eye[1] + cos(a) * d, 3, 0.5f);
        }
        if (t % 9 == 0) sound(f, "entity.breeze.whirl", eye[0], eye[1], 3f, 0.5f);
        // A yank toward the heart, announced by the dust streaming in
        int since = t - stage.warn() - 20;
        int every = every();
        if (since >= -16) {
            int beat = Math.floorMod(since, every);
            float dx = eye[0] - stage.target.pos.x, dz = eye[1] - stage.target.pos.z;
            float away = (float) Math.sqrt(dx * dx + dz * dz);
            if (beat >= every - 16 && away > 1) {
                for (int i = 1; i <= 4; i++) {
                    dust(f, 0xFFFFFF, stage.target.pos.x + dx * i / 5f, 1, stage.target.pos.z + dz * i / 5f, 2, 0.3f, 1.2f);
                }
                if (beat == every - 16) {
                    sound(f, "entity.breeze.inhale", stage.target.pos.x, stage.target.pos.z, 3f, 0.6f);
                }
            }
            if (since >= 0 && beat == 0 && away > 2.5f) {
                float pull = stage.option("pull");
                f.push(eye[0], eye[1], 16, dx / away * pull, 0, dz / away * pull);
                sound(f, "entity.breeze.wind_burst", stage.target.pos.x, stage.target.pos.z, 3f, 0.6f);
            }
        }
    }

    private int every() {
        return Math.max(46, ticks(58));
    }

    /** The coach keeps well clear of the core when a yank is coming, as the zones alone do not show it. */
    @Override
    public Coach coach(int t, Actor me) {
        if (wary == null) {
            wary = new Dodger(at -> {
                List<Hit> hits = at(at);
                int since = at - stage.warn() - 20;
                if (hits.isEmpty() || since < -8 || Math.floorMod(since + 8, every()) > 20) return hits;
                List<Hit> more = new ArrayList<>(hits);
                float[] eye = eye(at);
                more.add(new Hit.Circle(eye[0], eye[1], 1.8f * stage.size() + stage.option("pull") * 3.2f, 0, 3));
                return more;
            }, lead());
        }
        return wary.coach(t, me, fence(t));
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
