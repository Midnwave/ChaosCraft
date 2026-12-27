package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Iron grates sweep the yard one after another. Each has one way through: a green doorway to walk, a
 * purple hatch to sneak under or an orange window to hop.
 */
public class LatticeWall extends DodgeScript {
    private static final int GRATES = 3;
    private static final float HALF = 7.5f;
    private static final float HEIGHT = 3.4f;
    private static final float HOLE = 1.8f;
    private static final float START = 10;
    private static final double SPEED = 0.28;
    private static final int DOOR = 0, LOW = 1, WINDOW = 2;

    private final Bone[] grates = new Bone[GRATES];
    private final float[] holes = new float[GRATES];
    private final int[] kinds = new int[GRATES];
    private float spacing;

    @Override
    protected void build() {
        float speed = stage.speed();
        spacing = (float) (SPEED * speed) * Math.max(24, Math.round(36 / speed));

        // The kinds are all different, in a random order
        for (int i = 0; i < GRATES; i++) kinds[i] = i;
        for (int i = GRATES - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1);
            int swap = kinds[i];
            kinds[i] = kinds[j];
            kinds[j] = swap;
        }
        float from = stage.target.pos.x;
        for (int i = 0; i < GRATES; i++) {
            float step = (2.5f + stage.random.nextFloat() * 1.5f) * (stage.random.nextBoolean() ? 1 : -1);
            if (Math.abs(from + step) > 4.5f) step = -step;
            holes[i] = Math.max(-4.5f, Math.min(4.5f, from + step));
            from = holes[i];
            grates[i] = grate(holes[i], kinds[i]);
        }
        rail(fence(0));
    }

    private Bone grate(float hole, int kind) {
        Bone bone = bone();
        float bottom = kind == WINDOW ? 0.85f : 0;
        float top = kind == DOOR ? 2.3f : kind == LOW ? 1.6f : HEIGHT;
        for (int i = 0; i <= Math.round(HALF * 2 / 0.45f); i++) {
            float x = -HALF + i * 0.45f;
            if (Math.abs(x - hole) < HOLE / 2) {
                if (bottom > 0) upright(bone, x, 0, bottom);
                if (top < HEIGHT) upright(bone, x, top, HEIGHT);
            } else {
                upright(bone, x, 0, HEIGHT);
            }
        }
        for (float y : new float[]{0.5f, 1.5f, 2.5f, HEIGHT - 0.1f}) {
            if (y + 0.08f > bottom && y - 0.08f < top) {
                rail(bone, -HALF, hole - HOLE / 2, y);
                rail(bone, hole + HOLE / 2, HALF, y);
            } else {
                rail(bone, -HALF, HALF, y);
            }
        }
        String colour = kind == DOOR ? "lime_concrete" : kind == LOW ? "purple_concrete" : "orange_concrete";
        int glow = kind == DOOR ? 0x55FF66 : kind == LOW ? 0xB15CFF : 0xFFA030;
        float tall = top - bottom;
        for (int side = -1; side <= 1; side += 2) {
            bone.add(Part.box(colour, hole + side * HOLE / 2, bottom + tall / 2, 0, 0.14f, tall, 0.26f)
                    .glow(glow).ghost());
        }
        if (top < HEIGHT) bone.add(Part.box(colour, hole, top + 0.07f, 0, HOLE, 0.14f, 0.26f).glow(glow).ghost());
        if (bottom > 0) bone.add(Part.box(colour, hole, bottom - 0.07f, 0, HOLE, 0.14f, 0.26f).glow(glow).ghost());
        return bone;
    }

    private static void upright(Bone bone, float x, float from, float to) {
        bone.add(Part.box("iron_block", x, (from + to) / 2, 0, 0.16f, to - from, 0.16f));
    }

    private static void rail(Bone bone, float from, float to, float y) {
        if (to - from > 0.05f) {
            bone.add(Part.box("polished_blackstone", (from + to) / 2, y, 0, to - from, 0.16f, 0.16f));
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 6, 6);
    }

    private float at(int grate, int t) {
        return START + grate * spacing - (float) (SPEED * stage.speed()) * Math.max(0, t - stage.warn());
    }

    @Override
    public int duration() {
        return stage.warn() + (int) Math.ceil((START + (GRATES - 1) * spacing + 9) / (SPEED * stage.speed())) + 5;
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.7f));
        boolean live = t >= stage.warn();
        for (int i = 0; i < GRATES; i++) {
            float z = at(i, t);
            Frame.State state = f.bone(grates[i]).at(0, -3.8f * (1 - rise), z);
            if (z < -9) {
                state.hide();
                continue;
            }
            if (live) state.danger();
            if (live && t % 4 == 0) f.particle("CRIT", stage.random.nextFloat() * 14 - 7, 0.1f, z, 3, 0.2f);
            if (live && at(i, t - 1) > 6 && z <= 6) f.sound("block.iron_door.open", holes[i], 1, z, 3f, 0.6f);
        }
        if (t == 0) f.sound("block.chain.place", 0, 2, START, 3f, 0.5f);
        if (t == stage.warn()) f.sound("block.iron_door.close", 0, 2, START, 3f, 0.5f);
        if (live && t % 8 == 0 && at(GRATES - 1, t) > -9) f.sound("block.chain.step", 0, 1, 0, 2f, 0.6f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float v = (float) (SPEED * stage.speed());
        for (int i = 0; i < GRATES; i++) {
            float ahead = at(i, t) - me.pos.z;
            if (ahead < -0.6f) continue;
            String tip = kinds[i] == DOOR ? "Walk through the green doorway"
                    : kinds[i] == LOW ? "Sneak through the purple hatch" : "Hop through the orange window";
            Coach go = Coach.run(holes[i], me.pos.z, tip);
            if (kinds[i] == LOW && ahead < 1.5f + 2 * v) return go.andSneak();
            if (kinds[i] == WINDOW && t >= stage.warn() && ahead <= 0.38f + 3 * v && ahead > 0.38f) return go.andJump();
            return go;
        }
        return Coach.NONE;
    }
}
