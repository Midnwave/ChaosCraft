package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomFree;

import java.util.*;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Walls march across the yard, each with two ways through. The wide arch is easy and brands whoever
 * walks under it. The narrow door costs nothing but a neat hop over its sill, and pays a brand back.
 */
class BrandingArches extends DoomFree {
    private static final float FAR = 14;
    private static final float DOOR = 1.7f;
    private static final float ARCH = 3.4f;

    private Bone[][] walls;
    private int count;
    private float[] door, arch;
    private final Map<UUID, boolean[]> passed = new HashMap<>();
    private final Map<UUID, Integer> clean = new HashMap<>();
    private final Brands.Debt debt = new Brands.Debt();

    @Override
    protected void build() {
        count = Math.round(stage.option("walls"));
        door = new float[count];
        arch = new float[count];
        walls = new Bone[count][];
        int side = stage.random.nextBoolean() ? 1 : -1;
        for (int k = 0; k < count; k++) {
            door[k] = side * (2 + stage.random.nextFloat() * 2.5f);
            arch[k] = -side * (2.6f + stage.random.nextFloat() * 1.8f);
            side = -side;
            walls[k] = new Bone[]{wall(k)};
        }
        rail(fence(0));
    }

    private Bone wall(int k) {
        Bone bone = bone();
        for (float[] piece : solid(k)) {
            float middle = (piece[0] + piece[1]) / 2, wide = piece[1] - piece[0];
            bone.add(block("polished_blackstone_bricks", middle, 1.4f, 0, wide, 2.8f, 0.6f));
            bone.add(block("blackstone", middle, 3.0f, 0, wide, 0.4f, 0.75f));
        }
        // The plain door: a low sill to hop
        bone.add(block("iron_block", door[k], 0.3f, 0, DOOR, 0.55f, 0.4f));
        bone.add(block("sea_lantern", door[k], 3.0f, 0, DOOR, 0.35f, 0.7f));
        // The wide arch, hung with branding irons
        bone.add(block("orange_concrete", arch[k], 3.0f, 0, ARCH, 0.35f, 0.7f));
        for (float x = -1.2f; x <= 1.2f; x += 0.8f) {
            bone.add(block("iron_chain[axis=y]", arch[k] + x, 2.55f, 0, 0.3f, 0.6f, 0.3f));
            bone.add(block("shroomlight", arch[k] + x, 2.15f, 0, 0.3f, 0.25f, 0.3f).glow(0xFF4400));
        }
        return bone;
    }

    /** The solid stretches of a wall, as from and to along x. */
    private List<float[]> solid(int k) {
        float[][] holes = {{door[k] - DOOR / 2, door[k] + DOOR / 2}, {arch[k] - ARCH / 2, arch[k] + ARCH / 2}};
        if (holes[0][0] > holes[1][0]) holes = new float[][]{holes[1], holes[0]};
        List<float[]> pieces = new ArrayList<>();
        float from = -8;
        for (float[] hole : holes) {
            if (hole[0] - from > 0.1f) pieces.add(new float[]{from, hole[0]});
            from = hole[1];
        }
        if (8 - from > 0.1f) pieces.add(new float[]{from, 8});
        return pieces;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 7, 6);
    }

    private float speed() {
        return Brands.limit(stage.option("wall-speed") * stage.speed(), 0.14f, 0.3f);
    }

    private int every() {
        return Math.max(52, ticks(stage.option("wall-every")));
    }

    private int starts(int k) {
        return Math.max(4, stage.warn() - 14) + k * every();
    }

    private float z(int k, int t) {
        return FAR - (t - starts(k)) * speed();
    }

    @Override
    public int duration() {
        return starts(count - 1) + (int) ((FAR + 8) / speed()) + 20;
    }

    private boolean there(int k, int t) {
        return t >= starts(k) && z(k, t) > -8;
    }

    @Override
    protected void draw(int t, Frame f) {
        if (t == 3) f.notice("Wide arch brands you. The narrow door pays one back", 0xFFAA33);
        for (int k = 0; k < count; k++) {
            Frame.State wall = f.bone(walls[k][0]);
            if (!there(k, t)) {
                wall.hide();
                continue;
            }
            float z = z(k, t);
            float up = smooth((t - starts(k)) / 12f);
            float fade = clamp01((z + 8) / 2);
            wall.at(0, -3.4f * (1 - Math.min(up, fade)), z);
            if (t >= stage.warn()) {
                for (float[] piece : solid(k)) {
                    f.hit(new Hit.Rect((piece[0] + piece[1]) / 2, z, (piece[1] - piece[0]) / 2, 0.3f, 0, 0, 3.2f));
                }
                f.hit(new Hit.Rect(door[k], z, DOOR / 2, 0.2f, 0, 0, 0.55f));
            }
            if (t == starts(k)) f.sound("entity.iron_golem.step", 0, 1, FAR, 5f, 0.5f);
            if (t % 3 == 0) {
                f.particle("SMOKE", 0, 0.2f, z + 0.6f, 12, 3.5f);
                f.particle("FLAME", arch[k], 2.0f, z, 3, 1.0f);
            }
            if (t % 4 == 0 && z > -1) {
                for (float d = 1; d <= 3; d += 1) f.dust(Brands.COOL, door[k], 0.15f, z - d, 1, 0, 1.4f);
            }
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(0, 0) > 16) continue;
                boolean[] through = passed.computeIfAbsent(actor.id, id -> new boolean[count]);
                if (through[k] || actor.pos.z < z) continue;
                through[k] = true;
                if (Math.abs(actor.pos.x - arch[k]) < ARCH / 2) {
                    debt.brand(f, actor);
                } else if (Math.abs(actor.pos.x - door[k]) < DOOR / 2) {
                    f.sound("block.note_block.chime", actor.pos.x, 2, actor.pos.z, 3f, 1.6f);
                    // Three neat doors and one brand is paid off
                    if (clean.merge(actor.id, 1, Integer::sum) % 3 == 0) {
                        stage.release(actor);
                        Brands.hiss(f, actor.pos.x, 1.5f, actor.pos.z);
                    }
                }
            }
        }
        if (t % 4 == 0) f.particle("ASH", 0, 3, 0, 20, 7);
    }

    @Override
    public Coach coach(int t, Actor me) {
        float z = Brands.limit(me.pos.z, -3.5f, 2);
        for (int k = 0; k < count; k++) {
            if (t >= starts(k) && z(k, t) < me.pos.z - 0.9f) continue;
            float away = t < starts(k) ? FAR : z(k, t) - me.pos.z;
            float x = door[k];
            boolean lined = Math.abs(me.pos.x - x) < 0.25f;
            Coach coach = Coach.run(x, z, "Line up with the narrow door");
            // Hop as the sill is about to reach your feet
            if (lined && me.air <= 0.001f && t >= stage.warn() - 2 && away <= 0.55f + 1.5f * speed() && away > -0.5f) {
                coach = coach.andJump();
            }
            return coach;
        }
        return Coach.NONE;
    }
}
