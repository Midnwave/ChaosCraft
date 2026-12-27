package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * The swimming coach is a crab. It claps a wave across the sand (jump), pinches whatever is in front
 * of it (step round), and scuttles sideways straight across the beach (get out of its lane).
 */
class CoachCrab extends Teacher {
    private static final float BODY = 1.7f;

    private Bone beach, spray, arrows;
    private final Bone[] claws = new Bone[2];
    private Bone[] ring;

    @Override
    public String model() {
        return "lava_crab";
    }

    @Override
    protected float baseScale() {
        return 2.4f;
    }

    @Override
    protected Act[] acts() {
        return new Act[]{
                new Act("interact", 50, 1.3f, 40, 72, 4f),
                new Act("attack", 27, 0.8f, 20, 46, 2.6f),
                new Act("walk", 2000, 2f, 24, 34 + Math.round(stage.option("scuttle-ticks")), 6f)};
    }

    @Override
    protected void props() {
        beach = bone();
        for (Part part : Shapes.ring("smooth_sandstone", ARENA + 0.4f, 44, 0.8f, 0.12f, 0.06f)) beach.add(part.ghost());
        // The lifeguard's tall chair and some floats
        float z = ARENA + 2.4f;
        for (int k = -1; k <= 1; k += 2) {
            beach.add(Props.beam("stripped_birch_log", k * 1.4f, 0, z, k * 0.8f, 3.6f, z, 0.26f));
        }
        beach.add(Props.box("red_concrete", 0, 3.7f, z, 2.2f, 0.25f, 1.2f));
        beach.add(Props.box("red_concrete", 0, 4.5f, z + 0.5f, 2.2f, 1.4f, 0.2f));
        beach.add(Props.box("white_concrete", 0, 4.5f, z + 0.38f, 0.5f, 1.1f, 0.05f));
        beach.add(Props.box("white_concrete", 0, 4.5f, z + 0.38f, 1.1f, 0.5f, 0.04f));
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8 + 0.4;
            beach.add(Props.box(i % 2 == 0 ? "red_wool" : "white_wool", sin(a) * (ARENA + 1.4f), 0.4f,
                    cos(a) * (ARENA + 1.4f), 0.8f, 0.8f, 0.8f).rotY(a));
        }
        for (int k = 0; k < 2; k++) {
            claws[k] = effect();
            claws[k].add(Props.box("orange_concrete", 0, 0.9f, 2.4f, 0.55f, 0.9f, 2.2f));
            claws[k].add(Props.box("red_concrete", 0, 1.15f, 3.9f, 0.45f, 0.45f, 1.1f));
            claws[k].add(Props.box("red_concrete", 0, 0.6f, 3.8f, 0.35f, 0.3f, 0.9f));
            claws[k].add(Props.box("white_concrete", 0, 0.9f, 3.55f, 0.2f, 0.16f, 0.6f));
        }
        spray = effect();
        for (int i = 0; i < 18; i++) {
            double a = Math.PI * 2 * i / 18;
            spray.add(Props.box(i % 3 == 0 ? "sandstone" : "sand", cos(a) * BODY, 0.2f + i % 3 * 0.16f, sin(a) * BODY,
                    0.5f, 0.4f, 0.5f).rotY(-a));
        }
        arrows = effect();
        for (int i = 0; i < 5; i++) {
            for (int k = -1; k <= 1; k += 2) {
                arrows.add(Props.box("orange_concrete", k * 0.45f, 0.06f, i * 2f + 1, 0.3f, 0.08f, 1.3f).rotY(-k * 0.7f));
            }
        }
        ring = wave("magma_block", "orange_stained_glass", 36);
    }

    @Override
    protected void scenery(int t, Frame f) {
        f.bone(beach).at(0, -6 * (1 - smooth(t / 20f)), 0);
    }

    @Override
    protected void plan(Turn turn) {
        if (turn.kind != 2) return;
        // It runs on through the target and a little way past
        turn.other.set(turn.aim.x + sin(turn.yaw) * 3.5f, 0, turn.aim.z + cos(turn.yaw) * 3.5f);
        Fence.circle(0, 0, ARENA - 0.8f).hold(turn.other);
    }

    private int run() {
        return beat(stage.option("scuttle-ticks"), 20);
    }

    private float radius(Turn turn, int t) {
        return 2f + (t - turn.strike()) * 0.3f;
    }

    private float[] along(Turn turn, int t) {
        float u = clamp01((t - turn.strike()) / (float) run());
        return new float[]{lerp(turn.stand.x, turn.other.x, u), lerp(turn.stand.z, turn.other.z, u)};
    }

    @Override
    protected List<Hit> blow(Turn turn, int t) {
        int after = t - turn.strike();
        if (turn.kind == 0 && after >= 0 && radius(turn, t) <= 10) {
            return List.of(new Hit.Ring(turn.stand.x, turn.stand.z, radius(turn, t), 0.45f, 0, 0.5f));
        }
        if (turn.kind == 1 && after >= 0 && after < 3) {
            return List.of(new Hit.Sector(turn.stand.x, turn.stand.z, 0, 4.6f * size, turn.yaw - 0.8f,
                    turn.yaw + 0.8f, 0, 2.2f));
        }
        if (turn.kind == 2 && after >= 0 && after <= run()) {
            float[] at = along(turn, t);
            return List.of(new Hit.Circle(at[0], at[1], BODY, 0, 2.2f));
        }
        return List.of();
    }

    @Override
    protected void perform(Turn turn, int into, Frame f) {
        int after = into - turn.hit;
        float x = turn.stand.x;
        float z = turn.stand.z;
        int t = turn.go() + into;
        if (turn.kind == 0) {
            // A wiggle, then the clap: claws up six ticks in, down fifteen in
            int clap = turn.hit - Math.round(15 / (0.8f * stage.speed()));
            if (into == clap) play("attack", t, 0.8f);
            if (into == 0) {
                f.sound("block.note_block.cow_bell", x, 2, z, 3f, 1.4f);
                f.notice("Wave coming: jump!", 0xFFD040);
            }
            if (after == 0) {
                f.sound("block.piston.contract", x, 1, z, 3f, 0.6f);
                f.sound("entity.generic.splash", x, 0, z, 3f, 0.7f);
            }
            float r = after >= 0 ? radius(turn, t) : 0;
            if (after >= 0 && r <= 10) {
                ringOf(f, ring, x, 0.2f, z, r, 0.45f, 0.4f);
                if (into % 3 == 0) f.particle("LAVA", x + r, 0.3f, z, 3, 0.3f);
            }
        } else if (turn.kind == 1) {
            float open = 1 - smooth((into - turn.hit + 6) / 6f);
            if (after < 8) {
                for (int k = 0; k < 2; k++) {
                    float side = k == 0 ? 1 : -1;
                    put(f, claws[k]).at(x, 0, z).rotY(turn.yaw + side * (0.12f + 0.68f * open)).scale(size, 1, size);
                }
            }
            if (into == 0) f.sound("block.copper_door.open", x, 1, z, 3f, 0.6f);
            if (after == 0) {
                f.sound("block.copper_door.close", x, 1, z, 3f, 0.5f);
                f.sound("block.anvil.land", x, 1, z, 1f, 1.8f);
                f.particle("CRIT", x + sin(turn.yaw) * 2.6f, 1, z + cos(turn.yaw) * 2.6f, 30, 0.8f);
            }
        } else {
            float path = (float) Math.hypot(turn.other.x - x, turn.other.z - z);
            if (after < 0) {
                put(f, arrows).at(x, 0, z).rotY(turn.yaw).scale(1, 1, Math.max(0.2f, path / 10f));
                if (into % 4 == 0) f.warn(new Hit.Lane(x, z, turn.other.x, turn.other.z, BODY * 2, 0, 2), MARK);
                if (into % 5 == 0) f.sound("entity.spider.step", x, 0, z, 3f, 0.6f);
                if (into == 0) f.notice("Sideways scuttle: out of the lane!", 0xFFD040);
            }
            // Sideways, as a crab should
            yaw = turn.yaw + (float) Math.PI / 2 * smooth(into / 8f);
            float[] at = along(turn, t);
            pos.set(at[0], 0, at[1]);
            if (after == run() + 1) play("idle", t, 1);
            if (after >= 0 && after <= run()) {
                put(f, spray).at(at[0], 0, at[1]).rotY(t * 0.5);
                f.particle("CLOUD", at[0], 0.2f, at[1], 4, 0.8f);
                if (after % 3 == 0) f.sound("block.sand.break", at[0], 0, at[1], 3f, 0.7f);
            }
        }
    }
}
