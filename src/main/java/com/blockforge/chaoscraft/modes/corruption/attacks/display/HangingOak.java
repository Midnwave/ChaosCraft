package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A dead oak drops its last clean apples while the things wrapped in its branches swing on their
 * ropes. Gather every apple: duck under the high cocoons and keep clear of the low ones.
 */
public class HangingOak extends BlightJob {
    private static final float TZ = 9.5f, TOP = 11;

    private final Tasks.Pickups apples = new Tasks.Pickups();
    private Bone trunk, crown;
    private Bone[] cocoons, ropes;
    private float[][] swing;
    private boolean[] high;
    private int count, period, last = -100;

    @Override
    protected void make() {
        int fruit = Math.round(stage.option("apples"));
        count = Math.round(stage.option("cocoons"));
        period = Math.max(34, ticks(stage.option("swing-ticks")));
        float turn = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < fruit; i++) {
            float[] at = around(i, fruit, i % 2 == 0 ? 7.8f : 5.4f, turn);
            apples.add(at[0], at[1]);
        }
        trunk = bone();
        trunk.add(Rot.box("dark_oak_log", 0, 2.5f, 0, 2.2f, 5, 2.2f).rotY(0.3));
        trunk.add(Rot.box("dark_oak_log", 0.2f, 6.4f, 0.1f, 1.7f, 3.4f, 1.7f).rotY(0.8).rotZ(-0.08));
        trunk.add(Rot.box("stripped_dark_oak_log", 0, 9.3f, 0.2f, 1.2f, 2.8f, 1.2f).rotZ(0.1));
        trunk.add(Rot.box("black_concrete", 0, 3.2f, -1.15f, 0.8f, 1.6f, 0.2f));
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i + 0.4;
            trunk.add(Rot.beam("dark_oak_log", sin(a) * 0.9f, 1.3f, cos(a) * 0.9f, sin(a) * 2.8f, 0, cos(a) * 2.8f, 0.55f));
        }
        crown = bone();
        for (int i = 0; i < 9; i++) {
            double a = 2 * Math.PI * i / 9;
            float y = 9.4f + (i % 3) * 0.8f;
            float reach = 4 + (i % 2) * 2.2f;
            crown.add(Rot.beam("stripped_dark_oak_log", 0, y - 1.6f, 0, sin(a) * reach, y + 1, cos(a) * reach, 0.4f));
            crown.add(Rot.beam("dark_oak_log", sin(a) * reach * 0.6f, y, cos(a) * reach * 0.6f,
                    sin(a + 0.5) * reach, y + 1.8f, cos(a + 0.5) * reach, 0.2f));
            crown.add(Rot.box("sculk_vein[down=true]", sin(a) * reach, y + 0.9f, cos(a) * reach, 0.9f, 0.05f, 0.9f));
        }
        cocoons = new Bone[count];
        ropes = new Bone[count];
        swing = new float[count][5];
        high = new boolean[count];
        for (int i = 0; i < count; i++) {
            high[i] = i % 2 == 0;
            double a = turn + 2.4 * i;
            // {centre x, centre z, direction x, direction z, phase}
            swing[i] = new float[]{sin(a) * 2.2f, cos(a) * 2.2f, cos(a), -sin(a), i * 1.9f};
            cocoons[i] = bone();
            Rot.orb(cocoons[i], "cobweb", 0, 0, 0, 0.75f);
            cocoons[i].add(Rot.box(high[i] ? "soul_lantern" : "redstone_block", 0, 0, 0, 0.55f, 0.55f, 0.55f));
            cocoons[i].add(Rot.box(high[i] ? "gray_wool" : "brown_wool", 0, high[i] ? -0.1f : -0.55f, 0,
                    0.7f, high[i] ? 0.8f : 1.5f, 0.7f));
            ropes[i] = bone();
            ropes[i].add(Rot.box("iron_chain[axis=y]", 0, -0.5f, 0, 0.22f, 1, 0.22f));
        }
        for (int t = stage.warn() + 8; t < deadline(); t++) {
            for (int i = 0; i < count; i++) {
                float[] p = pos(i, t);
                // Only the bottom of the swing is low enough to strike
                if (Math.abs(p[3]) < 0.75f) {
                    plan(t, 1, new Hit.Circle(p[0], p[1], 1.1f * stage.size(), high[i] ? 1.55f : 0, high[i] ? 2.8f : 2.4f));
                }
            }
        }
    }

    /** {x, z, height, how far out along the swing -1..1}. */
    private float[] pos(int i, int t) {
        float s = sin(2 * Math.PI * t / period + swing[i][4]);
        float out = s * 7.5f;
        float low = high[i] ? 2.2f : 0.9f;
        return new float[]{swing[i][0] + swing[i][2] * out, swing[i][1] + swing[i][3] * out, low + s * s * 3, s};
    }

    @Override
    protected int window() {
        return 110 + Math.round(stage.option("apples")) * 55;
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected String task() {
        return "Gather the apples. Watch the cocoons.";
    }

    @Override
    protected void work(int t, Frame f) {
        int took = apples.take(stage.actors);
        if (took >= 0) {
            last = t;
            f.sound("entity.player.levelup", apples.x(took), 1, apples.z(took), 1.5f, 1.8f);
            f.particle("HAPPY_VILLAGER", apples.x(took), 1, apples.z(took), 12, 0.6f);
        }
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float rise = smooth(t / 20f);
        float sink = -10 * (1 - rise);
        Rot.pose(f, trunk).at(0, sink, TZ);
        Rot.pose(f, crown).at(0, sink, TZ).rotY(0.04 * sin(t * 0.05));
        for (int i = 0; i < apples.size(); i++) {
            if (apples.taken(i)) continue;
            float drop = 1 - smooth((t - 4 - i * 2) / 14f);
            f.prop("apple" + i, "item:golden_apple", apples.x(i), 0.35f + drop * 8, apples.z(i), t * 0.08f + i, 1.3f);
            if (t % 6 == i % 6) f.dust(Rot.AMBER, apples.x(i), 0.8f, apples.z(i), 3, 0.3f, 1f);
        }
        for (int i = 0; i < count; i++) {
            float[] p = pos(i, t);
            float away = succeeded() ? smooth((t - succeededAt()) / 20f) * 9 : 0;
            float y = p[2] + (1 - rise) * 9 + away;
            Rot.pose(f, cocoons[i]).at(p[0], y, p[1]).rotY(t * 0.05 + i);
            float ax = 0, az = TZ;
            float dx = p[0] - ax, dy = y - TOP, dz = p[1] - az;
            float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            Frame.State rope = Rot.pose(f, ropes[i]).at(ax, TOP, az);
            rope.rot.rotationTo(0, -1, 0, dx / length, dy / length, dz / length);
            rope.scale(1, length, 1);
            if (t % 3 == 0 && Math.abs(p[3]) < 0.75f && !succeeded()) {
                f.dust(high[i] ? Rot.SOUL : Rot.BLOOD, p[0], y, p[1], 3, 0.4f, 1.3f);
                f.dust(high[i] ? Rot.SOUL : Rot.BLOOD, p[0], 0.1f, p[1], 2, 0.4f, 1.3f);
            }
            if (!succeeded() && Math.abs(p[3]) < 0.1f && t % 4 == 0) f.sound("block.chain.step", p[0], 2, p[1], 2f, 0.6f);
        }
        if (t % 20 == 0) f.particle("PALE_OAK_LEAVES", 0, 9, TZ - 2, 14, 3f);
        if (t == last + 6) f.sound("block.note_block.chime", 0, 1, 0, 2f, 1.6f);
        if (t == 1) f.sound("block.wood.break", 0, 3, TZ, 3f, 0.5f);
    }

    @Override
    protected boolean done() {
        return apples.all();
    }

    @Override
    protected Coach job(int t, Actor me) {
        return apples.coach(me, "Gather the apples");
    }
}
