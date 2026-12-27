package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A walled run hung with swinging reaper blades, with a wall of fire at your back. Walk ahead of the
 * fire, slip past each blade as it swings away, and turn back when the fire comes from the far end.
 */
public class ReaperGauntlet extends DoomShow {
    private static final float NEAR = -4;
    private static final float FAR = 16;
    private static final float RUN = 22;

    private Bone walls, fire;
    private Bone[] gibbets, blades;
    private float[] rows, phases;
    private int passes;

    @Override
    protected void build() {
        passes = Math.round(stage.option("passes"));
        int count = Math.round(stage.option("scythes"));
        rows = new float[count];
        phases = new float[count];
        walls = bone();
        for (float x : new float[]{-4.8f, 4.8f}) {
            for (float z = NEAR + 2; z < FAR; z += 4) {
                walls.add(block("polished_blackstone_bricks", x, 0.8f, z, 0.6f, 1.6f, 4));
                walls.add(block("blackstone_wall", x, 2.1f, z, 0.7f, 1, 0.7f));
                walls.add(block("soul_lantern", x, 2.9f, z, 0.45f, 0.5f, 0.45f));
            }
        }
        gibbets = new Bone[count];
        blades = new Bone[count];
        for (int i = 0; i < count; i++) {
            rows[i] = 2.2f + i * 10.4f / Math.max(1, count - 1);
            phases[i] = stage.random.nextFloat() * TAU;
            gibbets[i] = bone();
            for (float x : new float[]{-4.8f, 4.8f}) {
                gibbets[i].add(block("stripped_crimson_stem", x, 4, 0, 0.5f, 8, 0.5f));
            }
            gibbets[i].add(block("stripped_crimson_stem[axis=x]", 0, 8, 0, 10.4f, 0.5f, 0.5f));
            gibbets[i].add(block("skeleton_skull", 0, 8.5f, 0, 0.9f, 0.9f, 0.9f));
            blades[i] = bone();
            blades[i].add(block("iron_chain[axis=y]", 0, -2.8f, 0, 0.5f, 5.6f, 0.5f));
            blades[i].add(block("netherite_block", 0, -5.9f, 0, 0.5f, 0.8f, 0.3f));
            for (int side = -1; side <= 1; side += 2) {
                blades[i].add(block("iron_block", side * 0.55f, -6.25f, 0, 1.1f, 0.6f, 0.18f).rotZ(-side * 0.25));
                blades[i].add(block("iron_block", side * 1.15f, -5.95f, 0, 0.55f, 0.4f, 0.16f).rotZ(side * 0.5));
            }
            blades[i].add(block("redstone_block", 0, -6.6f, 0, 1.4f, 0.14f, 0.2f));
        }
        fire = bone();
        for (int i = -4; i <= 4; i++) {
            float high = 1.2f + 0.8f * (float) Math.abs(Math.sin(i * 2.3));
            fire.add(block("magma_block", i * 1.05f, 0.2f, 0, 1.05f, 0.4f, 0.8f));
            fire.add(block("orange_stained_glass", i * 1.05f, 0.4f + high / 2, 0, 0.95f, high, 0.45f));
            fire.add(block("yellow_stained_glass", i * 1.05f, 0.4f + high * 0.3f, 0, 0.5f, high * 0.6f, 0.55f));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, (NEAR + FAR) / 2, 4, (FAR - NEAR) / 2);
    }

    private float fireSpeed() {
        return stage.option("fire-speed") * stage.speed();
    }

    private int pass() {
        return (int) Math.ceil(RUN / fireSpeed()) + 40;
    }

    @Override
    public int duration() {
        return stage.warn() + passes * pass() + 10;
    }

    /** Where the fire's front is, {z, direction}, or null between passes. */
    private float[] front(int t) {
        int since = t - stage.warn();
        if (since < 0 || since >= passes * pass()) return null;
        float gone = (since % pass()) * fireSpeed();
        if (gone > RUN) return null;
        return (since / pass()) % 2 == 0 ? new float[]{-8 + gone, 1} : new float[]{20 - gone, -1};
    }

    private float swing(int i, int t) {
        return 0.72f * sin(t * stage.option("swing-speed") * stage.speed() + phases[i]);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        float[] front = front(t);
        if (front != null) hits.add(new Hit.Rect(0, front[0] - front[1] * 15, 5, 15, 0, 0, 3));
        for (int i = 0; i < rows.length; i++) {
            float x = 6 * sin(swing(i, t));
            float half = 0.8f * stage.size();
            hits.add(new Hit.Lane(x - half, rows[i], x + half, rows[i], 0.5f, 0, 2.6f));
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(walls).at(0, -4 * (1 - rise), 0);
        for (int i = 0; i < rows.length; i++) {
            float a = swing(i, t);
            f.bone(gibbets[i]).at(0, -9 * (1 - rise), rows[i]);
            f.bone(blades[i]).at(0, 7.7f - 9 * (1 - rise), rows[i]).rotZ(a).scale(1, 1.02f, 1);
            if (t % 3 == 0) f.particle("CRIT", 6 * sin(a), 0.2f, rows[i], 3, 0.5f);
            if (t > stage.warn() / 2 && Math.abs(a) < 0.04f && t % 2 == 0) {
                f.sound("entity.player.attack.sweep", 0, 2, rows[i], 1.6f, 0.5f);
            }
        }
        float[] front = front(t);
        Frame.State wall = f.bone(fire).hide();
        if (front != null) {
            wall.visible = true;
            wall.at(0, 0, front[0] - front[1] * 0.4f).scale(1, 1 + 0.15f * sin(t * 0.8f), 1);
            if (t % 2 == 0) {
                for (float x = -4; x <= 4; x += 1.3f) {
                    f.particle("FLAME", x, 0.8f, front[0], 3, 0.35f);
                    f.particle("LARGE_SMOKE", x, 2.2f, front[0] - front[1], 1, 0.4f);
                }
            }
            if (t % 14 == 0) f.sound("block.fire.ambient", 0, 1, front[0], 3f, 0.6f);
        }
        if (t == 2) f.notice("Stay ahead of the fire!", 0xFF7722);
        int since = t - stage.warn();
        if (since > 0 && since % pass() == pass() - 40 && since / pass() < passes - 1) {
            f.notice("It comes back from the other end!", 0xFF7722);
            f.sound("entity.wither.shoot", 0, 3, 6, 2f, 0.5f);
        }
        if (t == 0) f.sound("block.iron_door.close", 0, 2, 2, 3f, 0.5f);
    }
}
