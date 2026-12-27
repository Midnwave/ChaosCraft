package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * Mr. Splinter, the woodshop teacher. A chop that splits the floor in a line (step aside), a flying
 * hatchet at head height that comes back (sneak), and a horn blast that only a workbench will stop.
 */
class MrSplinter extends Teacher {
    private static final float BENCH_X = 3.6f, BENCH_Z = 1f;
    private static final float LANE = 9f;

    private final Bone[] benches = new Bone[2];
    private Bone shop, axe, splits, chalk;
    private Bone[] echo;

    @Override
    public String model() {
        return "ero_vindicator";
    }

    @Override
    protected float baseScale() {
        return 1.45f;
    }

    @Override
    protected Act[] acts() {
        return new Act[]{
                new Act("attack", 20, 0.65f, 19, 48, 3.5f),
                new Act("axe_throwing", 25, 0.7f, 14, 28 + Math.round(stage.option("hatchet-ticks")), 5f),
                new Act("blow_the_horn", 80, 1.2f, 62, 80, 6f)};
    }

    @Override
    protected void props() {
        shop = bone();
        for (Part part : Shapes.ring("stripped_oak_wood", ARENA + 0.3f, 48, 0.3f, 0.1f, 0.05f)) shop.add(part.ghost());
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + Math.PI / 2 * i;
            float x = sin(a) * (ARENA + 1.5f);
            float z = cos(a) * (ARENA + 1.5f);
            for (int k = 0; k < 3; k++) {
                shop.add(Props.box("oak_log[axis=x]", x, 0.3f + k * 0.55f, z + (k - 1) * 0.1f, 2.6f - k * 0.3f, 0.55f, 0.55f));
            }
            shop.add(Props.box("stripped_spruce_log", x, 2f, z, 0.3f, 0.8f, 0.3f));
            shop.add(Props.box("iron_block", x, 2.55f, z, 0.9f, 0.35f, 0.3f));
        }
        for (int i = 0; i < 2; i++) {
            float x = (i == 0 ? -1 : 1) * BENCH_X;
            Bone bench = bone();
            bench.add(Part.box("oak_planks", x, 1.15f, BENCH_Z, 2.4f, 2.3f, 0.5f).ghost());
            bench.add(Props.box("stripped_oak_log[axis=x]", x, 2.4f, BENCH_Z, 2.7f, 0.25f, 0.8f));
            bench.add(Props.box("stripped_dark_oak_log", x - 1.3f, 1.2f, BENCH_Z, 0.25f, 2.4f, 0.65f));
            bench.add(Props.box("stripped_dark_oak_log", x + 1.3f, 1.2f, BENCH_Z, 0.25f, 2.4f, 0.65f));
            bench.add(Props.box("iron_block", x - 0.6f, 2.65f, BENCH_Z, 0.35f, 0.25f, 0.35f));
            bench.add(Props.box("red_concrete", x + 0.5f, 2.62f, BENCH_Z, 0.8f, 0.18f, 0.25f));
            benches[i] = bench;
        }
        // Spins about its own middle
        axe = effect();
        axe.add(Props.box("stripped_spruce_log[axis=x]", -0.1f, 0, 0, 1.7f, 0.2f, 0.2f));
        axe.add(Props.box("iron_block", 0.75f, 0, 0.28f, 0.55f, 0.16f, 0.75f));
        axe.add(Props.box("light_gray_concrete", 0.75f, 0, 0.72f, 0.75f, 0.12f, 0.16f));
        axe.add(Props.box("red_wool", -0.8f, 0, 0, 0.3f, 0.26f, 0.26f));
        splits = effect();
        for (int i = 0; i < 16; i++) {
            float z = 0.6f + i * (LANE - 0.6f) / 16;
            splits.add(Props.box(i % 2 == 0 ? "oak_planks" : "spruce_planks", (i % 3 - 1) * 0.5f, 0.5f, z,
                    0.3f, 1.1f, 0.3f).rotZ((i % 3 - 1) * 0.45f));
        }
        chalk = effect();
        for (int k = -1; k <= 1; k += 2) {
            chalk.add(Props.box("red_concrete", k * 0.9f, 0.05f, LANE / 2, 0.16f, 0.08f, LANE));
        }
        echo = wave("white_stained_glass", "light_gray_stained_glass", 30);
    }

    @Override
    public boolean givesCover(Bone bone) {
        return bone == benches[0] || bone == benches[1];
    }

    @Override
    protected void scenery(int t, Frame f) {
        float sink = -4 * (1 - smooth(t / 20f));
        f.bone(shop).at(0, sink, 0);
        for (Bone bench : benches) f.bone(bench).at(0, sink, 0);
    }

    private float reachOfAxe(Turn turn) {
        float far = (float) Math.hypot(turn.aim.x - turn.stand.x, turn.aim.z - turn.stand.z);
        return Math.max(7, Math.min(12, far + 3));
    }

    private int flight() {
        return beat(stage.option("hatchet-ticks"), 40);
    }

    private float[] axeAt(Turn turn, int t) {
        float u = clamp01((t - turn.strike()) / (float) flight());
        float out = sin(u * Math.PI) * reachOfAxe(turn);
        // It curves on the way back
        float side = u > 0.5f ? sin((u - 0.5f) * Math.PI * 2) * 1.8f : 0;
        return new float[]{turn.stand.x + sin(turn.yaw) * out + cos(turn.yaw) * side,
                turn.stand.z + cos(turn.yaw) * out - sin(turn.yaw) * side};
    }

    @Override
    protected void plan(Turn turn) {
        if (turn.kind != 2) return;
        // Not so close to a bench that there is no getting behind it
        for (int i = 0; i < 2; i++) {
            float x = (i == 0 ? -1 : 1) * BENCH_X;
            float far = (float) Math.hypot(turn.stand.x - x, turn.stand.z - BENCH_Z);
            if (far >= 3.5f) continue;
            turn.stand.set(0, 0, turn.stand.z > BENCH_Z ? 5.5f : -3.5f);
        }
        turn.yaw = (float) Math.atan2(turn.aim.x - turn.stand.x, turn.aim.z - turn.stand.z);
    }

    @Override
    protected List<Hit> blow(Turn turn, int t) {
        int after = t - turn.strike();
        if (turn.kind == 0 && after >= 0 && after < 3) {
            return List.of(new Hit.Lane(turn.stand.x, turn.stand.z, turn.stand.x + sin(turn.yaw) * LANE,
                    turn.stand.z + cos(turn.yaw) * LANE, 1.8f, 0, 2.5f));
        }
        if (turn.kind == 1 && after >= 0 && after < flight()) {
            float[] at = axeAt(turn, t);
            return List.of(new Hit.Circle(at[0], at[1], 1.1f, 1.65f, 2.6f));
        }
        if (turn.kind == 2 && after >= 0 && after < 3) {
            return List.of(new Hit.Gaze(new Vector3f(turn.stand.x, 2.7f, turn.stand.z), turn.stand.x, turn.stand.z, 20));
        }
        return List.of();
    }

    @Override
    protected void perform(Turn turn, int into, Frame f) {
        int after = into - turn.hit;
        float x = turn.stand.x;
        float z = turn.stand.z;
        if (turn.kind == 0) {
            if (after < 0) put(f, chalk).at(x, 0, z).rotY(turn.yaw);
            if (into == 0) f.sound("entity.vindicator.ambient", x, 2, z, 3f, 0.8f);
            if (after >= 0 && after < 14) {
                float up = smooth(after / 3f) - smooth((after - 8) / 6f);
                put(f, splits).at(x, -1.2f * (1 - up), z).rotY(turn.yaw);
            }
            if (after == 0) {
                f.sound("item.axe.strip", x, 1, z, 3f, 0.6f);
                f.sound("block.wood.break", x, 0, z, 3f, 0.5f);
                for (int i = 1; i < 9; i++) {
                    f.particle("CRIT", x + sin(turn.yaw) * i, 0.6f, z + cos(turn.yaw) * i, 8, 0.4f);
                }
            }
        } else if (turn.kind == 1) {
            if (into == 0) {
                f.sound("entity.vindicator.celebrate", x, 2, z, 3f, 1f);
                f.notice("Flying hatchet: sneak!", 0xFFD040);
            }
            if (after >= 0 && after < flight()) {
                float[] at = axeAt(turn, turn.go() + into);
                put(f, axe).at(at[0], 2.1f, at[1]).rotY(into * 0.9);
                f.particle("CRIT", at[0], 2.1f, at[1], 3, 0.3f);
                if (after % 4 == 0) f.sound("entity.player.attack.sweep", at[0], 2, at[1], 2f, 1.4f);
            }
            if (after == flight()) f.sound("item.axe.wax_off", x, 2, z, 3f, 1f);
        } else {
            if (into == 0) f.notice("The horn! Get behind a workbench!", 0xFFD040);
            if (into % 12 == 0 && after < -6) f.sound("block.note_block.didgeridoo", x, 3, z, 3f, 0.6f + into / 80f);
            if (after == 0) {
                f.sound("item.goat_horn.sound.1", x, 3, z, 4f, 0.8f);
                f.particle("SONIC_BOOM", x + sin(turn.yaw) * 2, 2.4f, z + cos(turn.yaw) * 2, 1, 0);
            }
            if (after >= 0 && after < 10) ringOf(f, echo, x, 2.7f, z, 1 + after * 1.8f, 0.25f, 0.25f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Turn turn = turn(t);
        if (turn == null || turn.kind != 2 || !turn.locked || t >= turn.strike() + 3) return super.coach(t, me);
        float px = 0;
        float pz = 0;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < 2; i++) {
            float bx = (i == 0 ? -1 : 1) * BENCH_X;
            float far = (float) Math.hypot(bx - turn.stand.x, BENCH_Z - turn.stand.z);
            float sx = bx + (bx - turn.stand.x) / far * 1.1f;
            float sz = BENCH_Z + (BENCH_Z - turn.stand.z) / far * 1.1f;
            double away = me.distanceXZ(sx, sz);
            if (Math.hypot(sx, sz) < ARENA && away < best) {
                best = away;
                px = sx;
                pz = sz;
            }
        }
        return Coach.run(px, pz, "Get behind a workbench");
    }
}
