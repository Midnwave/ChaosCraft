package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A siege gun sweeps the whole field with shot. Only a sandbag wall stops it, and the wall you used is
 * blown apart by the volley that you used it for, so be running to the next one.
 */
class FiringLine extends Dart {
    private static final Vector3f MUZZLE = new Vector3f(0, 2.7f, 13);
    private static final float[][] SPOTS = {{-5.2f, 1}, {-1.65f, 2.8f}, {1.9f, 0.4f}, {5.2f, 2.2f}};

    private Bone gun, barrel;
    private Bone[] walls, rubble;
    private int broken = -1;

    @Override
    protected void build() {
        gun = bone();
        for (float side : new float[]{-1, 1}) {
            gun.add(block("dark_oak_log[axis=x]", side * 1.7f, 1.1f, 0, 0.5f, 2.2f, 2.2f));
            gun.add(block("dark_oak_log[axis=x]", side * 1.7f, 1.1f, 0, 0.48f, 2.2f, 2.2f).rotX(PI / 4));
            gun.add(block("iron_block", side * 2.0f, 1.1f, 0, 0.2f, 0.5f, 0.5f));
        }
        gun.add(block("polished_blackstone", 0, 1.2f, 0.5f, 2.6f, 0.9f, 2.6f));
        barrel = bone();
        barrel.add(block("black_concrete", 0, 0, 0, 1.6f, 1.6f, 4));
        barrel.add(block("black_concrete", 0, 0, 0, 1.58f, 1.58f, 4).rotZ(PI / 4));
        for (float z : new float[]{-1.9f, 0, 1.9f}) barrel.add(block("iron_block", 0, 0, z, 1.9f, 1.9f, 0.35f));
        barrel.add(block("bone_block", 0, 0.95f, -1.9f, 1.2f, 0.5f, 0.45f));
        barrel.add(block("bone_block", 0, -0.95f, -1.9f, 1.2f, 0.4f, 0.45f));
        barrel.add(block("shroomlight", 0, 0, -2.05f, 0.85f, 0.85f, 0.15f).glow(0xFF5500));
        walls = new Bone[SPOTS.length];
        rubble = new Bone[SPOTS.length];
        for (int k = 0; k < SPOTS.length; k++) {
            walls[k] = bone();
            for (int row = 0; row < 4; row++) {
                for (int bag = 0; bag < 3; bag++) {
                    float x = (bag - 1) * 0.82f + (row % 2 == 0 ? 0 : 0.12f);
                    walls[k].add(block((row + bag) % 3 == 0 ? "brown_terracotta" : "packed_mud", x,
                            0.24f + row * 0.48f, 0, 0.84f, 0.49f, 0.7f));
                }
            }
            walls[k].add(block("stripped_oak_log[axis=y]", -1.35f, 1, -0.1f, 0.22f, 2.1f, 0.22f));
            walls[k].add(block("stripped_oak_log[axis=y]", 1.35f, 1, -0.1f, 0.22f, 2.1f, 0.22f));
            rubble[k] = bone();
            for (int r = 0; r < 6; r++) {
                rubble[k].add(block("packed_mud", -1.2f + r * 0.48f, 0.14f, sin(r * 2.3) * 0.5f, 0.55f, 0.25f, 0.45f)
                        .rotY(r * 0.9));
            }
        }
        rail(fence(0));
    }

    private int every() {
        return ticks(stage.option("volley-ticks"), 30);
    }

    private int volley(int i) {
        return stage.warn() + ticks(40, 28) + i * every();
    }

    @Override
    public int duration() {
        return volley(count("volleys") - 1) + 30;
    }

    @Override
    protected int warningColour() {
        return 0xFF8822;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < count("volleys"); i++) {
            if (t >= volley(i) && t < volley(i) + 3) hits.add(new Hit.Gaze(MUZZLE, 0, 0, 30));
        }
        return hits;
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone wall : walls) {
            if (wall == bone) return true;
        }
        return false;
    }

    /** The standing wall nearest to a spot. */
    private int nearestWall(float x, float z) {
        int best = -1;
        double near = 1e9;
        for (int k = 0; k < SPOTS.length; k++) {
            double d = Math.hypot(SPOTS[k][0] - x, SPOTS[k][1] - z);
            if (k != broken && d < near) {
                near = d;
                best = k;
            }
        }
        return best;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 22f);
        int shots = count("volleys");
        float kick = 0;
        for (int i = 0; i < shots; i++) {
            int since = t - volley(i);
            if (since >= 0 && since < 8) kick = 0.8f * (1 - since / 8f);
            if (since >= -20 && since < 0) {
                if (t % 3 == 0) f.particle("LAVA", MUZZLE.x, MUZZLE.y, MUZZLE.z - 2.3f, 3, 0.3f);
                if (since % 5 == 0) f.sound("block.note_block.snare", 0, 3, 8, 4f, 1 + (20 + since) / 30f);
                if (since == -20) f.notice("Get behind a wall!", 0xFF8822);
            }
            if (since == 0) {
                f.sound("entity.generic.explode", 0, 3, 8, 4f, 0.6f);
                f.sound("entity.wither.shoot", 0, 3, 8, 3f, 0.5f);
                f.particle("EXPLOSION_EMITTER", MUZZLE.x, MUZZLE.y, MUZZLE.z - 2.6f, 1, 0);
                for (float z = 9; z > -8; z -= 2.5f) {
                    for (float x = -8; x <= 8; x += 3.2f) f.particle("CRIT", x + z % 3, 1.1f, z, 3, 0.6f);
                }
            }
            if (since == 5) {
                broken = nearestWall(stage.target.pos.x, stage.target.pos.z);
                f.sound("entity.zombie.break_wooden_door", SPOTS[broken][0], 1, SPOTS[broken][1], 3f, 0.6f);
                f.particle("LARGE_SMOKE", SPOTS[broken][0], 1, SPOTS[broken][1], 30, 1);
            }
        }
        f.bone(gun).at(0, -5 * (1 - rise), MUZZLE.z + 1 + kick);
        f.bone(barrel).at(0, MUZZLE.y - 5 * (1 - rise), MUZZLE.z + kick);
        for (int k = 0; k < SPOTS.length; k++) {
            float x = SPOTS[k][0], z = SPOTS[k][1];
            double yaw = angle(MUZZLE.x - x, MUZZLE.z - z);
            Frame.State wall = f.bone(walls[k]).at(x, -2.5f * (1 - rise), z).rotY(yaw);
            Frame.State heap = f.bone(rubble[k]).at(x, 0, z).rotY(yaw);
            if (k == broken) wall.hide();
            else heap.hide();
        }
        if (t == 0) f.sound("block.piston.contract", 0, 3, 8, 4f, 0.5f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int k = nearestWall(me.pos.x, me.pos.z);
        for (int i = 0; i < count("volleys"); i++) {
            // Sit tight while the shot is flying
            if (t >= volley(i) - 1 && t <= volley(i) + 5) return Coach.NONE;
        }
        float dx = SPOTS[k][0] - MUZZLE.x, dz = SPOTS[k][1] - MUZZLE.z;
        float d = (float) Math.hypot(dx, dz);
        return Coach.run(SPOTS[k][0] + dx / d * 1.1f, SPOTS[k][1] + dz / d * 1.1f, "Behind the sandbags");
    }
}
