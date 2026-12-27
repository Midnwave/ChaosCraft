package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A huge boiler about to burst. Stand on each valve wheel to bleed it, stepping off and back as its
 * rivets blow out and come down where you stand.
 */
public class PressureBoiler extends DoomJob {
    private static final float Z = 13.5f;
    private static final int FLIGHT = 30;

    private Bone tank, pipes, needle;
    private Bone[] wheels, rivets;
    private float[][] spots;
    private Tasks.Charge charge;
    private final List<float[]> shots = new ArrayList<>();
    private int valves, opened;

    @Override
    protected void make() {
        valves = Math.round(stage.option("valves"));
        tank = bone();
        for (int i = -3; i <= 3; i++) {
            float radius = Math.abs(i) == 3 ? 2.1f : 2.6f;
            for (int k = 0; k < 10; k++) {
                double a = TAU * k / 10;
                tank.add(block(i % 2 == 0 ? "waxed_cut_copper" : "iron_block", i * 1.15f, 4 + sin(a) * radius,
                        cos(a) * radius, 1.15f, 0.3f, radius * 0.66f).rotX(PI / 2 - a));
            }
        }
        for (float x : new float[]{-4f, 4f}) {
            tank.add(block("blackstone_wall", x, 2.4f, 0, 0.3f, 3, 3));
            tank.add(block("polished_blackstone_bricks", x * 0.7f, 0.9f, 0, 1.4f, 1.8f, 3.2f));
        }
        pipes = bone();
        for (float x : new float[]{-2.4f, 0, 2.4f}) {
            pipes.add(block("waxed_exposed_copper", x, 7.4f, 0.5f, 0.6f, 2, 0.6f));
            pipes.add(block("blackstone", x, 8.6f, 0.5f, 0.9f, 0.4f, 0.9f));
        }
        pipes.add(block("white_concrete", 0, 4.2f, -2.8f, 1.8f, 1.8f, 0.15f));
        pipes.add(block("red_concrete", 0.55f, 4.75f, -2.9f, 0.4f, 0.4f, 0.1f));
        needle = bone().add(block("black_concrete", 0, 0.4f, 0, 0.12f, 0.9f, 0.1f));

        wheels = new Bone[valves];
        spots = new float[valves][];
        float turn = stage.random.nextFloat() * TAU;
        for (int i = 0; i < valves; i++) {
            spots[i] = around(i, valves, 5.5f, turn);
            wheels[i] = band(bone(), "red_concrete", 1.5f, 12, 0.22f, 0.2f, 0.18f);
            wheels[i].add(block("iron_block", 0, 0.14f, 0, 3, 0.1f, 0.22f));
            wheels[i].add(block("iron_block", 0, 0.14f, 0, 0.22f, 0.1f, 3));
            wheels[i].add(block("iron_block", 0, 0.3f, 0, 0.5f, 0.4f, 0.5f));
        }
        rivets = new Bone[4];
        for (int i = 0; i < rivets.length; i++) {
            rivets[i] = ball(bone(), "iron_block", 0.35f, 0, 0, 0);
            rivets[i].add(block("waxed_copper_block", 0, 0.45f, 0, 0.7f, 0.2f, 0.7f));
        }
        charge = next(0);
    }

    private Tasks.Charge next(int i) {
        return new Tasks.Charge(spots[i][0], spots[i][1], 2.0f,
                Math.max(10, Math.round(stage.option("hold-ticks") / valves / stage.speed())));
    }

    @Override
    protected float yardRadius() {
        return 9.5f;
    }

    @Override
    protected int window() {
        return 190 + valves * 70 + Math.round(stage.option("hold-ticks")) * 2;
    }

    @Override
    protected String task() {
        return "Stand on the valve wheels!";
    }

    private float blastRadius() {
        return Math.min(2f, stage.option("rivet-size") * stage.size());
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] shot : shots) {
            int land = (int) shot[2] + FLIGHT;
            if (t >= land && t < land + 3) hits.add(new Hit.Circle(shot[0], shot[1], blastRadius(), 0, 2.5f));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        int every = ticks(stage.option("rivet-every"));
        if (t >= stage.warn() && (t - stage.warn()) % every == 0 && t < deadline() - FLIGHT) {
            float[] at = within(stage.target.pos.x, stage.target.pos.z, 0, 0, 9);
            shots.add(new float[]{at[0], at[1], t});
            f.sound("block.anvil.land", 0, 4, 10, 2f, 1.8f);
            f.particle("CLOUD", 0, 4, Z - 3, 16, 0.8f);
        }
        if (opened >= valves) return;
        if (charge.update(stage.actors) && t % 6 == 0) {
            f.sound("block.fire.extinguish", charge.x, 0, charge.z, 1.5f, 0.8f + charge.fraction());
            f.particle("CLOUD", charge.x, 0.6f, charge.z, 8, 0.6f);
        }
        if (charge.full()) {
            opened++;
            f.sound("block.iron_trapdoor.open", charge.x, 1, charge.z, 3f, 0.6f);
            f.sound("entity.breeze.wind_burst", charge.x, 1, charge.z, 2f, 0.7f);
            if (opened < valves) charge = next(opened);
        }
    }

    @Override
    protected boolean done() {
        return opened >= valves;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 18f);
        float heat = succeeded() ? 0 : urgency();
        float shake = heat * 0.12f * sin(t * 2.3f);
        float sunk = -9 * (1 - rise);
        f.bone(tank).at(shake, sunk, Z).scale(1 + heat * 0.06f);
        f.bone(pipes).at(shake, sunk, Z);
        f.bone(needle).at(shake, sunk + 4.2f, Z - 2.95f).rotZ(1.9f - heat * 3.8f + sin(t * 1.7f) * 0.1f * heat);
        for (int i = 0; i < valves; i++) {
            boolean live = i == opened && !succeeded();
            Frame.State wheel = f.bone(wheels[i]).at(spots[i][0], -0.4f * (1 - rise), spots[i][1])
                    .rotY(live ? charge.fraction() * 8 : 0);
            if (i < opened) wheel.at(spots[i][0], -0.12f, spots[i][1]);
            if (i > opened && !succeeded()) wheel.scale(0.55f);
        }
        if (!succeeded() && t % 4 == 0 && t < deadline()) {
            halo(f, 0x66FF66, charge.x, charge.z, 2, 0.2f, Math.max(1, Math.round(24 * charge.fraction())));
            halo(f, 0xFFFFFF, charge.x, charge.z, 2, 0.05f, 10);
        }
        for (Bone rivet : rivets) f.bone(rivet).hide();
        for (int i = 0; i < shots.size(); i++) {
            float[] shot = shots.get(i);
            int since = t - (int) shot[2];
            if (since >= 0 && since < FLIGHT && !succeeded()) {
                float u = since / (float) FLIGHT;
                f.bone(rivets[i % rivets.length]).at(lerp(0, shot[0], u), lerp(5, 0.5f, u) + 7 * u * (1 - u),
                        lerp(Z - 3, shot[1], u)).rotX(t * 0.5).rotZ(t * 0.3);
                if (since % 3 == 0) {
                    f.particle("SMOKE", lerp(0, shot[0], u), lerp(5, 0.5f, u) + 7 * u * (1 - u),
                            lerp(Z - 3, shot[1], u), 4, 0.2f);
                }
            } else if (since == FLIGHT && !succeeded()) {
                f.particle("EXPLOSION", shot[0], 0.5f, shot[1], 3, 0.8f);
                f.particle("CRIT", shot[0], 0.5f, shot[1], 20, 1f);
                f.sound("item.mace.smash_ground", shot[0], 0, shot[1], 2f, 0.9f);
            }
        }
        if (t % 3 == 0 && !succeeded()) f.particle("CAMPFIRE_COSY_SMOKE", 0, 9, Z, 2 + Math.round(heat * 6), 2f);
        if (t % 30 == 0 && !succeeded()) f.sound("block.lava.pop", 0, 3, 8, 3f, 0.5f + heat);
        if (succeeded() && t % 4 == 0) f.particle("CLOUD", 0, 8.5f, Z, 14, 1.6f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        return charge.coach("Hold the valve");
    }
}
