package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * Rolo, a golem who loves bowling and is also the ball. It rolls down the alley (get out of the lane),
 * slams its fists (step back) and belly-flops, which sends out two waves (jump, then jump again).
 */
class RoloGolem extends Teacher {
    private static final float BALL = 1.7f;

    private final Bone[] pins = new Bone[12];
    private Bone rim, chalk, debris, gutter, dust;
    private Bone[] first, second;

    @Override
    public String model() {
        return "mob_cobble_golem";
    }

    @Override
    protected float baseScale() {
        return 1.45f;
    }

    @Override
    protected Act[] acts() {
        return new Act[]{
                new Act("roll_start", 11, 1f, 26, 70 + Math.round(stage.option("roll-ticks")), 6f),
                new Act("melee", 32, 1f, 16, 48, 2.8f),
                new Act("crash", 54, 1f, 18, 72, 3f)};
    }

    private static float pinX(int i) {
        return (float) Math.sin(Math.PI * 2 * i / 12) * (ARENA + 1.3f);
    }

    private static float pinZ(int i) {
        return (float) Math.cos(Math.PI * 2 * i / 12) * (ARENA + 1.3f);
    }

    @Override
    protected void props() {
        rim = bone();
        for (Part part : Shapes.ring("polished_andesite", ARENA + 0.3f, 48, 0.3f, 0.12f, 0.06f)) rim.add(part.ghost());
        for (int i = 0; i < 12; i++) {
            Bone pin = bone();
            pin.add(Props.box("white_concrete", 0, 0.7f, 0, 0.8f, 1.4f, 0.8f));
            pin.add(Props.box("white_concrete", 0, 0.7f, 0, 0.82f, 1.38f, 0.82f).rotY(Math.PI / 4));
            pin.add(Props.box("red_concrete", 0, 1.55f, 0, 0.5f, 0.3f, 0.5f));
            pin.add(Props.box("white_concrete", 0, 1.85f, 0, 0.4f, 0.35f, 0.4f));
            pin.add(Props.box("white_concrete", 0, 2.15f, 0, 0.55f, 0.35f, 0.55f));
            pins[i] = pin;
        }
        chalk = effect();
        for (Part part : Shapes.ring("red_concrete", 2.6f, 26, 0.22f, 0.09f, 0.06f)) chalk.add(part.ghost());
        debris = effect();
        for (int i = 0; i < 16; i++) {
            double a = i * 2.4;
            float r = 0.4f + i % 5 * 0.45f;
            debris.add(Props.box(i % 2 == 0 ? "cobblestone" : "mossy_cobblestone", cos(a) * r, 0.3f, sin(a) * r, 0.55f,
                    0.55f, 0.5f).rotY(a));
        }
        // The alley ahead of the roll, along +z, ten long
        gutter = effect();
        for (int k = -1; k <= 1; k += 2) {
            gutter.add(Props.box("dark_oak_planks", k * BALL, 0.08f, 5, 0.25f, 0.16f, 10));
        }
        for (int i = 0; i < 4; i++) {
            gutter.add(Props.box("yellow_concrete", 0, 0.05f, 1.5f + i * 2.4f, 0.3f, 0.08f, 1.2f));
        }
        dust = effect();
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            dust.add(Props.box("gravel", cos(a) * BALL, 0.2f + i % 2 * 0.25f, sin(a) * BALL, 0.4f, 0.4f, 0.4f).rotY(a));
        }
        first = wave("cobblestone", "andesite", 36);
        second = wave("mossy_cobblestone", "cobblestone", 36);
    }

    @Override
    protected void scenery(int t, Frame f) {
        float sink = -4 * (1 - smooth(t / 20f));
        f.bone(rim).at(0, sink, 0);
        for (int i = 0; i < 12; i++) {
            // A pin the golem came near wobbles
            float near = (float) Math.hypot(pos.x - pinX(i), pos.z - pinZ(i));
            float shake = near < 4.5f ? sin(t * 1.3 + i) * (4.5f - near) * 0.12f : 0;
            f.bone(pins[i]).at(pinX(i), sink, pinZ(i)).rotZ(shake);
        }
    }

    @Override
    protected void plan(Turn turn) {
        if (turn.kind != 0) return;
        turn.other.set(turn.aim.x + sin(turn.yaw) * 4, 0, turn.aim.z + cos(turn.yaw) * 4);
        Fence.circle(0, 0, ARENA - 0.8f).hold(turn.other);
    }

    private int roll() {
        return beat(stage.option("roll-ticks"), 22);
    }

    private float[] along(Turn turn, int t) {
        float u = clamp01((t - turn.strike()) / (float) roll());
        return new float[]{lerp(turn.stand.x, turn.other.x, u), lerp(turn.stand.z, turn.other.z, u)};
    }

    private float radius(Turn turn, int t, int delay) {
        return 1.8f + (t - turn.strike() - delay) * 0.3f;
    }

    @Override
    protected List<Hit> blow(Turn turn, int t) {
        int after = t - turn.strike();
        if (turn.kind == 0 && after >= 0 && after <= roll()) {
            float[] at = along(turn, t);
            return List.of(new Hit.Circle(at[0], at[1], BALL, 0, 2.6f));
        }
        if (turn.kind == 1 && after >= 0 && after < 3) {
            return List.of(new Hit.Circle(turn.aim.x, turn.aim.z, 2.6f, 0, 2.5f));
        }
        if (turn.kind == 2 && after >= 0) {
            Hit a = radius(turn, t, 0) <= 10
                    ? new Hit.Ring(turn.stand.x, turn.stand.z, radius(turn, t, 0), 0.45f, 0, 0.5f) : null;
            Hit b = after >= 18 && radius(turn, t, 18) <= 10
                    ? new Hit.Ring(turn.stand.x, turn.stand.z, radius(turn, t, 18), 0.45f, 0, 0.5f) : null;
            if (a != null && b != null) return List.of(a, b);
            if (a != null) return List.of(a);
            if (b != null) return List.of(b);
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
            float path = (float) Math.hypot(turn.other.x - x, turn.other.z - z);
            if (into == 0) f.notice("Rolo's bowling: out of the lane!", 0xFFD040);
            if (into == turn.hit - Math.round(11 / stage.speed())) play("roll_start", t, 1);
            else if (after == 0) play("roll_loop", t, 1.4f);
            else if (into == 0) play("idle", t, 1);
            else if (after == roll() + 1) {
                play("crash", t, 1);
                f.sound("entity.generic.explode", turn.other.x, 0, turn.other.z, 2f, 1.2f);
                f.sound("block.wood.fall", turn.other.x, 1, turn.other.z, 3f, 0.6f);
                f.particle("CLOUD", turn.other.x, 0.5f, turn.other.z, 30, 1.5f);
            }
            if (after < 0) {
                put(f, gutter).at(x, 0, z).rotY(turn.yaw).scale(1, 1, Math.max(0.2f, path / 10f));
                if (into % 4 == 0) f.warn(new Hit.Lane(x, z, turn.other.x, turn.other.z, BALL * 2, 0, 2), MARK);
                if (into % 6 == 0) f.sound("block.stone.step", x, 0, z, 3f, 0.5f);
            }
            float[] at = along(turn, t);
            pos.set(at[0], 0, at[1]);
            if (after >= 0 && after <= roll()) {
                put(f, dust).at(at[0], 0, at[1]).rotY(t * 0.6);
                f.particle("CAMPFIRE_COSY_SMOKE", at[0], 0.2f, at[1], 2, 0.8f);
                if (after % 4 == 0) f.sound("block.stone.break", at[0], 0, at[1], 3f, 0.5f);
            }
        } else if (turn.kind == 1) {
            float ax = turn.aim.x;
            float az = turn.aim.z;
            if (after < 3) put(f, chalk).at(ax, 0, az);
            if (into == 0) f.sound("entity.iron_golem.attack", x, 2, z, 3f, 0.7f);
            if (after >= 0 && after < 14) put(f, debris).at(ax, after < 8 ? 0 : -(after - 8) * 0.14f, az);
            if (after == 0) {
                f.sound("block.anvil.land", ax, 0, az, 1.5f, 0.6f);
                f.sound("entity.generic.explode", ax, 0, az, 1.5f, 1.4f);
                f.particle("EXPLOSION", ax, 0.5f, az, 4, 1.2f);
            }
        } else {
            if (into == 0) {
                f.sound("entity.ravager.ambient", x, 2, z, 3f, 0.8f);
                f.notice("Belly-flop: two waves, jump twice!", 0xFFD040);
            }
            if (after == 0) {
                f.sound("entity.generic.explode", x, 0, z, 2.5f, 0.7f);
                f.particle("CLOUD", x, 0.4f, z, 40, 1.8f);
            }
            if (after == 18) f.sound("entity.generic.explode", x, 0, z, 2f, 1f);
            if (after >= 0 && radius(turn, t, 0) <= 10) ringOf(f, first, x, 0.2f, z, radius(turn, t, 0), 0.45f, 0.4f);
            if (after >= 18 && radius(turn, t, 18) <= 10) {
                ringOf(f, second, x, 0.2f, z, radius(turn, t, 18), 0.45f, 0.4f);
            }
        }
    }
}
