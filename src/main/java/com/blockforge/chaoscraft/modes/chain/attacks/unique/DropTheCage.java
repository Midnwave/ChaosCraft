package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * The warder comes after you with their keys. Gibbet cages hang over the yard: draw them under one, then
 * punch its chain so it drops on them. They hurry after a prisoner who is heavy with irons.
 */
public class DropTheCage extends CellTask {
    private static final float CAGES = 5.5f;
    private static final int FALL = 6, STUN = 50;

    private final float[][] spot = new float[3][];
    private final Bone[] cage = new Bone[3], gantry = new Bone[3];
    private final Bone[][] chain = new Bone[3][];
    private final int[] droppedAt = {-1000, -1000, -1000};
    private Bone warder;
    private float x, z, yaw;
    private int traps, caught, stunned;

    @Override
    protected void make() {
        traps = Math.round(stage.option("traps"));
        double turned = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 3; i++) {
            double a = turned + Math.PI * 2 * i / 3;
            spot[i] = new float[]{sin(a) * CAGES, cos(a) * CAGES, (float) a};
            cage[i] = bone();
            for (int k = 0; k < 10; k++) {
                double b = Math.PI * 2 * k / 10;
                Irons.box(cage[i], "iron_block", sin(b) * 1.35f, 1.6f, cos(b) * 1.35f, 0.14f, 3.2f, 0.14f);
            }
            Irons.ring(cage[i], "netherite_block", 1.35f, 16, 0.22f, 0.22f, 3.2f);
            Irons.ring(cage[i], "netherite_block", 1.35f, 16, 0.18f, 0.18f, 0.12f);
            Irons.disc(cage[i], "polished_blackstone", 1.1f, 0.14f, 3.35f);
            gantry[i] = bone();
            Irons.post(gantry[i], 0, 3.0f, 7.4f, 0.4f);
            Irons.beam(gantry[i], "dark_oak_planks", 0, 7.4f, 3.0f, 0, 7.4f, -0.2f, 0.34f);
            chain[i] = Irons.rope(this::bone, 4, 0.2f);
        }
        x = -sin(turned) * 10;
        z = -cos(turned) * 10;
        warder = bone();
        Irons.warder(warder, 1.0f);
    }

    @Override
    protected int window() {
        return real(150 + traps * 170);
    }

    @Override
    protected String task() {
        return "Drop a cage on the warder!";
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    private boolean armed(int i, int t) {
        return t - droppedAt[i] > STUN + 24;
    }

    private float speed() {
        return Math.min(0.12f, (stage.option("warder-speed") + 0.01f * Math.min(2, stage.stacks(stage.target)))
                * stage.speed());
    }

    private float[] warderAt(int ahead) {
        float dx = stage.target.pos.x - x, dz = stage.target.pos.z - z;
        float far = (float) Math.hypot(dx, dz);
        float go = Math.min(far, speed() * Math.max(0, ahead - stunned));
        return far < 0.01f ? new float[]{x, z} : new float[]{x + dx / far * go, z + dz / far * go};
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        float[] next = warderAt(1);
        if (next[0] != x || next[1] != z) yaw = (float) Math.atan2(next[0] - x, next[1] - z);
        x = next[0];
        z = next[1];
        if (stunned > 0) stunned--;
        for (int i = 0; i < 3; i++) {
            if (armed(i, t)) f.target("cage" + i, spot[i][0], 2.6f, spot[i][1], 0.9f);
            if (t == droppedAt[i] + FALL && Math.hypot(x - spot[i][0], z - spot[i][1]) <= 1.45f) {
                caught++;
                stunned = STUN;
                x = spot[i][0];
                z = spot[i][1];
                f.sound("entity.iron_golem.hurt", x, 2, z, 4f, 0.6f);
                f.particle("ELECTRIC_SPARK", x, 2, z, 40, 1f);
            }
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.startsWith("cage")) return;
        int i = Integer.parseInt(id.substring(4));
        if (!armed(i, now)) return;
        droppedAt[i] = now;
        strike(new Hit.Circle(spot[i][0], spot[i][1], 1.5f, 0, 3), now, FALL, 3);
    }

    @Override
    protected boolean done() {
        return caught >= traps;
    }

    @Override
    protected void sweeps(int t, List<Hit> out) {
        if (stunned > 0 && t - now < stunned) return;
        float[] at = warderAt(t - now);
        out.add(new Hit.Circle(at[0], at[1], 1.0f * size(), 0, 2.8f));
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        float up = 8 * (1 - rise);
        for (int i = 0; i < 3; i++) {
            int since = t - droppedAt[i];
            float y = 4.4f;
            if (since >= 0 && since <= FALL) y = 4.4f * (1 - since / (float) FALL);
            else if (since > FALL && since <= STUN) y = 0;
            else if (since > STUN && since <= STUN + 24) y = 4.4f * (since - STUN) / 24f;
            float sway = y > 4.3f ? 0.1f * sin(t * 0.09 + i * 2) : 0;
            f.bone(cage[i]).at(spot[i][0] + sway, y + up, spot[i][1]).rotY(spot[i][2]);
            f.bone(gantry[i]).at(spot[i][0], -up, spot[i][1]).rotY(spot[i][2]);
            Irons.stretch(f, chain[i], spot[i][0] + sway, y + up + 3.4f, spot[i][1], spot[i][0], 7.4f - up, spot[i][1]);
            if (since == 1) f.sound("block.chain.fall", spot[i][0], 3, spot[i][1], 3f, 0.6f);
            if (since == FALL) {
                f.sound("block.anvil.land", spot[i][0], 0, spot[i][1], 3f, 0.6f);
                f.particle("CAMPFIRE_COSY_SMOKE", spot[i][0], 0.3f, spot[i][1], 16, 1.2f);
            }
            if (armed(i, t) && t % 8 == 0 && t >= stage.warn()) {
                for (int k = 0; k < 14; k++) {
                    double b = Math.PI * 2 * k / 14;
                    f.dust(0xFF9030, spot[i][0] + sin(b) * 1.4f, 0.15f, spot[i][1] + cos(b) * 1.4f, 1, 0, 1f);
                }
            }
        }
        float rattle = stunned > 0 ? 0.08f * sin(t * 2.1) : 0;
        f.bone(warder).at(x + rattle, -4 * (1 - rise), z).rotY(yaw).rotX(stunned > 0 ? 0.3 : 0);
        if (t >= stage.warn() && t % 14 == 0 && stunned == 0 && !succeeded()) {
            f.sound("entity.iron_golem.step", x, 0, z, 3f, 0.6f);
            f.sound("block.chain.place", x, 1, z, 2f, 1.4f);
        }
        if (stunned == 0 && t % 4 == 0 && t >= stage.warn() && !succeeded()) f.dust(0xFF3020, x, 0.2f, z, 6, 0.7f, 1.2f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        int best = -1;
        float cost = 1e9f;
        for (int i = 0; i < 3; i++) {
            if (!armed(i, t)) continue;
            float c = (float) Math.hypot(spot[i][0] - x, spot[i][1] - z) + 0.6f * me.distanceXZ(spot[i][0], spot[i][1]);
            if (c < cost) {
                cost = c;
                best = i;
            }
        }
        if (best < 0) return Coach.NONE;
        float dx = spot[best][0] - x, dz = spot[best][1] - z;
        float far = Math.max(0.1f, (float) Math.hypot(dx, dz));
        Coach go = Coach.run(spot[best][0] + dx / far * 2.7f, spot[best][1] + dz / far * 2.7f, "Draw them under a cage")
                .lookingAt(spot[best][0], spot[best][1]);
        for (int i = 0; i < 3; i++) {
            float[] soon = warderAt(FALL);
            if (armed(i, t) && stunned == 0 && Math.hypot(soon[0] - spot[i][0], soon[1] - spot[i][1]) <= 1.0f
                    && me.distanceXZ(spot[i][0], spot[i][1]) <= 4 && me.distanceXZ(spot[i][0], spot[i][1]) > 2) {
                return go.striking("cage" + i);
            }
        }
        return go;
    }
}
