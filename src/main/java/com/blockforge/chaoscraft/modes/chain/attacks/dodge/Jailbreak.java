package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A gaol corridor with three barred gates. The furnace wall behind you creeps forward: punch each gate's
 * lever to raise it, and get past the crossbows that fire across the passage.
 */
public class Jailbreak extends DodgeScript {
    private static final float[] GATES = {5, 12, 19};
    private static final float[] BOLTS = {8.5f, 15.5f};

    private final Bone[] gates = new Bone[3];
    private final Bone[] handles = new Bone[3];
    private final Bone[] stands = new Bone[3];
    private final Bone[] bolts = new Bone[2];
    private final Bone[] launchers = new Bone[2];
    private Bone walls, furnace, exit;
    private final float[] leverX = new float[3];
    private final int[] pulled = new int[3];
    private final int[] openAt = {-1, -1, -1};
    private final int[] firstShot = new int[2];
    private float creep;
    private int period, now;

    @Override
    protected void build() {
        creep = stage.option("furnace-speed") * stage.speed();
        period = Math.max(36, Math.round(44 / stage.speed()));
        walls = bone();
        for (int side = -1; side <= 1; side += 2) {
            for (float z = -4.5f; z <= 25; z += 1.3f) {
                IronWorks.box(walls, "iron_block", side * 3.15f, 1.6f, z, 0.13f, 3.2f, 0.13f);
            }
            IronWorks.box(walls, "polished_blackstone_bricks", side * 3.15f, 3.35f, 10.25f, 0.4f, 0.35f, 30);
            IronWorks.box(walls, "polished_blackstone_bricks", side * 3.15f, 0.2f, 10.25f, 0.45f, 0.4f, 30);
        }
        for (int i = 0; i < 3; i++) {
            leverX[i] = stage.random.nextBoolean() ? 2.35f : -2.35f;
            gates[i] = bone();
            for (float x = -2.7f; x <= 2.8f; x += 0.9f) {
                IronWorks.box(gates[i], "iron_block", x, 1.6f, 0, 0.17f, 3.1f, 0.17f);
                IronWorks.box(gates[i], "netherite_block", x, 0.12f, 0, 0.1f, 0.24f, 0.1f).rotY(Math.PI / 4);
            }
            IronWorks.box(gates[i], "polished_blackstone", 0, 1.0f, 0, 6, 0.18f, 0.22f);
            IronWorks.box(gates[i], "polished_blackstone", 0, 2.3f, 0, 6, 0.18f, 0.22f);
            IronWorks.box(gates[i], "gold_block", 0, 1.65f, -0.14f, 0.55f, 0.65f, 0.12f);
            stands[i] = bone();
            IronWorks.box(stands[i], "polished_blackstone", 0, 0.45f, 0, 0.45f, 0.9f, 0.45f);
            IronWorks.box(stands[i], "iron_block", 0, 0.95f, 0, 0.6f, 0.14f, 0.6f);
            handles[i] = bone();
            IronWorks.box(handles[i], "stripped_dark_oak_log", 0, 0.35f, 0, 0.14f, 0.7f, 0.14f);
            IronWorks.box(handles[i], "redstone_block", 0, 0.75f, 0, 0.3f, 0.3f, 0.3f).glow(0xFF5030);
        }
        for (int b = 0; b < 2; b++) {
            firstShot[b] = stage.warn() + 16 + stage.random.nextInt(period);
            int side = b == 0 ? -1 : 1;
            launchers[b] = bone();
            IronWorks.box(launchers[b], "dark_oak_planks", side * 3.6f, 1.1f, BOLTS[b], 0.8f, 0.5f, 0.6f);
            IronWorks.box(launchers[b], "iron_block", side * 3.3f, 1.1f, BOLTS[b], 0.2f, 0.2f, 1.6f);
            IronWorks.box(launchers[b], "polished_blackstone", side * 3.7f, 0.45f, BOLTS[b], 0.4f, 0.9f, 0.4f);
            IronWorks.box(launchers[b], "red_stained_glass", 0, 0.05f, BOLTS[b], 6, 0.05f, 0.4f);
            bolts[b] = bone();
            IronWorks.box(bolts[b], "stripped_dark_oak_log[axis=x]", 0, 0, 0, 1.6f, 0.14f, 0.14f);
            IronWorks.box(bolts[b], "iron_block", -side * 0.85f, 0, 0, 0.35f, 0.3f, 0.3f);
            IronWorks.box(bolts[b], "red_wool", side * 0.75f, 0, 0, 0.25f, 0.45f, 0.06f);
        }
        furnace = bone();
        for (int x = 0; x < 5; x++) {
            for (int y = 0; y < 3; y++) {
                boolean mouth = y == 0 && x % 2 == 1 || y == 1 && x == 2;
                IronWorks.box(furnace, mouth ? "magma_block" : "polished_blackstone_bricks", -2.4f + x * 1.2f,
                        0.55f + y * 1.1f, -0.6f, 1.2f, 1.1f, 1.0f);
                if (mouth) {
                    IronWorks.box(furnace, "shroomlight", -2.4f + x * 1.2f, 0.55f + y * 1.1f, -0.1f, 0.7f, 0.5f, 0.1f)
                            .glow(0xFF7020);
                }
            }
        }
        for (float x = -2.4f; x <= 2.5f; x += 0.8f) IronWorks.stake(furnace, x, 0.05f, 0.8f);
        exit = bone();
        for (int side = -1; side <= 1; side += 2) {
            IronWorks.box(exit, "stone_bricks", side * 2.4f, 2, 24.5f, 1, 4, 0.8f);
            IronWorks.lantern(exit, "sea_lantern", 0x60FF90, 4.7f, 0.5f);
        }
        IronWorks.box(exit, "stone_bricks", 0, 4.4f, 24.5f, 5.8f, 0.8f, 0.8f);
        IronWorks.key(exit, 0, 5.8f, 24.5f, 1);
        rail(fence(0));
    }

    private float front(int t) {
        return Math.min(22, -4.5f + creep * Math.max(0, t - stage.warn() - 10));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 10, 2.8f, 15);
    }

    @Override
    public int duration() {
        return stage.warn() + 10 + (int) Math.ceil(26.5f / creep) + 20;
    }

    @Override
    public void onStrike(String id, Actor by) {
        for (int i = 0; i < 3; i++) {
            if (id.equals("lever" + i) && openAt[i] < 0 && ++pulled[i] >= Math.round(stage.option("pulls"))) {
                openAt[i] = now;
            }
        }
    }

    /** The tick bow b next fires, or is firing. */
    private int shot(int b, int t) {
        int since = t - firstShot[b] - 2;
        return firstShot[b] + (since <= 0 ? 0 : (since + period - 1) / period * period);
    }

    @Override
    protected void frame(int t, Frame f) {
        now = t;
        int warn = stage.warn();
        float rise = smooth(t / (warn * 0.6f));
        f.bone(walls).at(0, -3.6f * (1 - rise), 0);
        f.bone(exit).at(0, -7 * (1 - rise), 0);
        for (int i = 0; i < 3; i++) {
            float up = openAt[i] < 0 ? 0 : smooth((t - openAt[i]) / 8f);
            f.bone(gates[i]).at(0, up * 3.3f - 3.4f * (1 - rise), GATES[i]);
            f.bone(stands[i]).at(leverX[i], -1.2f * (1 - rise), GATES[i] - 1.2f);
            double tip = openAt[i] < 0 ? -0.7 + 0.35 * pulled[i] : -0.7 + 1.5 * smooth((t - openAt[i]) / 4f);
            f.bone(handles[i]).at(leverX[i], 0.95f - 1.2f * (1 - rise), GATES[i] - 1.2f).rotX(tip);
            if (openAt[i] < 0) {
                if (t >= warn) f.hit(new Hit.Lane(-3, GATES[i], 3, GATES[i], 0.4f, 0, 3));
                f.target("lever" + i, leverX[i], 1.3f, GATES[i] - 1.2f, 0.5f);
                if (t % 6 == 0) f.dust(0xFF5030, leverX[i], 2.0f, GATES[i] - 1.2f, 3, 0.15f, 1.2f);
            } else if (openAt[i] == t - 1) {
                f.sound("block.lever.click", leverX[i], 1, GATES[i], 3f, 0.8f);
                f.sound("block.iron_door.open", 0, 2, GATES[i], 3f, 0.6f);
                f.sound("block.chain.break", 0, 3, GATES[i], 3f, 0.8f);
            }
        }
        for (int b = 0; b < 2; b++) {
            f.bone(launchers[b]).at(0, -2 * (1 - rise), 0);
            int next = shot(b, t);
            Hit.Lane lane = new Hit.Lane(-3, BOLTS[b], 3, BOLTS[b], 0.5f, 0.5f, 1.9f);
            Frame.State bolt = f.bone(bolts[b]);
            int side = b == 0 ? -1 : 1;
            if (t >= next && t < next + 3) {
                f.hit(lane);
                bolt.at(side * (3.2f - 3.2f * (t - next)), 1.1f, BOLTS[b]);
            } else if (t >= next - 16 && t < next) {
                bolt.at(side * 3.2f, 1.1f, BOLTS[b]);
                if (t % 4 == 0) f.warn(lane, 0xFF4030);
                if (t == next - 16) f.sound("item.crossbow.loading_middle", side * 3, 1, BOLTS[b], 3f, 0.8f);
            } else {
                bolt.hide();
            }
            if (t == next) f.sound("item.crossbow.shoot", side * 3, 1, BOLTS[b], 3f, 0.8f);
        }

        float wall = front(t);
        f.bone(furnace).at(0, -3.6f * (1 - rise), wall - 0.2f);
        if (t >= warn) f.hit(new Hit.Rect(0, wall - 4, 3, 4, 0, 0, 3));
        if (t % 3 == 0) {
            for (int k = -2; k <= 2; k++) f.particle("FLAME", k * 1.2f, 0.4f, wall + 0.1f, 5, 0.4f);
            f.particle("LARGE_SMOKE", 0, 3, wall - 0.5f, 10, 2);
        }
        if (t % 24 == 0) f.sound("block.blastfurnace.fire_crackle", 0, 1, wall, 3f, 0.6f);
        if (t == 0) f.sound("block.iron_door.close", 0, 2, -4, 3f, 0.5f);
        if (t == warn) f.sound("entity.blaze.shoot", 0, 1, -4, 3f, 0.5f);
        if (t == warn - 18) f.notice("Punch the levers and break out!", 0xFF8040);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int gate = 0;
        while (gate < 3 && openAt[gate] >= 0) gate++;
        float x = gate < 3 ? Math.signum(leverX[gate]) * 1.5f : 0;
        float z = gate < 3 ? GATES[gate] - 1.4f : 23.5f;
        Coach coach = Coach.run(x, z, gate < 3 ? "Punch the lever" : "Out!");
        for (int b = 0; b < 2; b++) {
            float line = BOLTS[b];
            if (z > line && me.pos.z < line - 0.65f && me.pos.z > line - 2.2f && shot(b, t) - t < 10) {
                coach = Coach.run(me.pos.x, line - 1.4f, "Wait for the bolt");
            }
        }
        if (gate < 3 && me.distanceXZ(leverX[gate], GATES[gate] - 1.2f) <= 3.2f) return coach.striking("lever" + gate);
        return coach;
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
