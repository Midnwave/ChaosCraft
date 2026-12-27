package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A spiked wall grinds up the gatehouse behind you, and every portcullis ahead slams and rises in its
 * own time. Wait just short of each gate and dash through the moment it lifts.
 */
class PortcullisRun extends Dart {
    private static final float FIRST = 3.8f, APART = 4, WIDE = 2.2f, WALL_FROM = -4.5f;

    private Bone hall, wall;
    private Bone[] gates;
    private int[] opens;

    @Override
    protected void build() {
        int n = count("gates");
        opens = new int[n];
        for (int i = 0; i < n; i++) {
            opens[i] = stage.warn() + 16 + i * ticks(26, 16) + stage.random.nextInt(8);
        }
        hall = bone();
        float end = end();
        for (float side : new float[]{-1, 1}) {
            for (float z = -5.5f; z < end + 1; z += 2) {
                hall.add(block("polished_blackstone_bricks", side * (WIDE + 0.75f), 0.7f, z, 0.7f, 1.4f, 2));
            }
            for (int i = 0; i < n; i++) {
                hall.add(block("deepslate_bricks", side * (WIDE + 0.6f), 2.2f, gate(i), 0.8f, 4.4f, 0.9f));
            }
        }
        for (int i = 0; i < n; i++) {
            hall.add(block("deepslate_tiles", 0, 4.7f, gate(i), WIDE * 2 + 2, 0.7f, 1));
            hall.add(block("redstone_lamp", 0, 5.3f, gate(i), 0.5f, 0.5f, 0.5f));
        }
        hall.add(block("soul_lantern", -1.2f, 2.6f, end + 1, 0.7f, 0.8f, 0.7f));
        hall.add(block("soul_lantern", 1.2f, 2.6f, end + 1, 0.7f, 0.8f, 0.7f));
        gates = new Bone[n];
        for (int i = 0; i < n; i++) {
            gates[i] = bone();
            for (float x = -WIDE + 0.25f; x <= WIDE - 0.2f; x += 0.63f) {
                gates[i].add(block("iron_bars", x, 1.55f, 0, 0.14f, 3, 0.14f));
                gates[i].add(block("netherite_block", x, 0.08f, 0, 0.2f, 0.25f, 0.2f).rotZ(PI / 4));
            }
            for (float y : new float[]{0.5f, 1.6f, 2.8f}) {
                gates[i].add(block("iron_block", 0, y, 0, WIDE * 2, 0.16f, 0.2f));
            }
        }
        wall = bone();
        wall.add(block("blackstone", 0, 1.5f, -0.45f, WIDE * 2, 3, 0.7f));
        for (float x = -1.8f; x <= 1.8f; x += 0.9f) {
            for (float y = 0.4f; y < 3; y += 0.85f) {
                wall.add(block("pointed_dripstone", x, y, 0.15f, 0.55f, 0.7f, 0.55f).rotX(PI / 2));
            }
        }
        wall.add(block("magma_block", 0, 3.15f, -0.45f, WIDE * 2, 0.3f, 0.8f));
        rail(fence(0));
    }

    private float gate(int i) {
        return FIRST + APART * i;
    }

    private float end() {
        return gate(count("gates") - 1) + 3.5f;
    }

    @Override
    public Fence fence(int t) {
        float end = end();
        return Fence.box(0, (end - 6) / 2, WIDE, (end + 6) / 2);
    }

    private int period() {
        return ticks(stage.option("cycle"), 30);
    }

    private boolean open(int i, int t) {
        return t >= opens[i] && (t - opens[i]) % period() < Math.round(period() * 0.55f);
    }

    private float speedOfWall() {
        return stage.option("wall-speed") * stage.speed();
    }

    private float wallAt(int t) {
        float stop = gate(opens.length - 1) + 0.6f;
        return Math.min(stop, WALL_FROM + speedOfWall() * Math.max(0, t - stage.warn() - 10));
    }

    @Override
    public int duration() {
        float stop = gate(count("gates") - 1) + 0.6f;
        return stage.warn() + 10 + (int) Math.ceil((stop - WALL_FROM) / speedOfWall()) + 30;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        float z = wallAt(t);
        // Everything the wall has passed over is crushed
        hits.add(new Hit.Rect(0, (z - 9) / 2, WIDE + 0.6f, (z + 9) / 2, 0, 0, 3));
        for (int i = 0; i < opens.length; i++) {
            if (!open(i, t)) hits.add(new Hit.Lane(-WIDE, gate(i), WIDE, gate(i), 0.6f * stage.size(), 0, 3));
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 18f);
        f.bone(hall).at(0, -5 * (1 - rise), 0);
        for (int i = 0; i < opens.length; i++) {
            float lift = 0;
            if (t >= opens[i]) {
                int p = (t - opens[i]) % period();
                int up = Math.round(period() * 0.55f);
                if (p < up) lift = Math.min(clamp01((p + 1) / 4f), clamp01((up - p) / 3f));
                if (p == 0) f.sound("block.iron_door.open", 0, 2, gate(i), 1.5f, 0.6f);
                if (p == up) {
                    f.sound("block.anvil.land", 0, 1, gate(i), 1.2f, 1.2f);
                    f.particle("CRIT", 0, 0.2f, gate(i), 14, 1.4f);
                }
            }
            f.bone(gates[i]).at(0, 3.1f * lift - 5 * (1 - rise), gate(i));
            if (t % 5 == 0) f.dust(lift > 0.5f ? 0x55FF66 : 0xFF3322, 0, 5.8f, gate(i), 2, 0.15f, 1.6f);
        }
        float z = wallAt(t);
        f.bone(wall).at(0, -4 * (1 - rise), z - 0.1f);
        if (t % 6 == 0) {
            f.particle("LARGE_SMOKE", 0, 0.3f, z, 10, 1.4f);
            f.sound("block.grindstone.use", 0, 1, z, 1.5f, 0.5f);
        }
        if (t == 0) f.sound("block.iron_door.close", 0, 2, 0, 3f, 0.5f);
        if (t == stage.warn() / 2) f.notice("Run the gates!", 0xFFAA33);
    }

    @Override
    public Coach coach(int t, Actor me) {
        float x = me.pos.x, z = me.pos.z;
        int g = 0;
        while (g < opens.length && z > gate(g) + 0.9f) g++;
        if (g == opens.length) return Coach.run(0, end() - 0.8f, "Out of the gatehouse");
        float wait = gate(g) - 1.3f;
        boolean in = Math.abs(x) < 1.5f;
        if (in && z > gate(g) - 0.9f) return Coach.run(0, gate(g) + 1.6f, "Through!");
        if (!in || z < wait - 0.2f) return Coach.run(0, wait, "Up to the gate");
        for (int k = 0; k < 10; k++) {
            if (!open(g, t + k)) return Coach.run(0, wait, "Wait");
        }
        return Coach.run(0, gate(g) + 1.6f, "Through!");
    }
}
