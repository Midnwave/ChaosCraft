package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A spiked ceiling comes down to head height and stays there, so you can only creep. Then whole blocks of
 * it slam to the floor, shuddering first: crawl out from under them before they do.
 */
public class CrushChamber extends DodgeScript {
    private static final int PLATES = 9;
    private static final float HANG = 1.55f;
    private static final int HOLD = 4, REST = 16;

    private final Bone[] plates = new Bone[PLATES];
    private final Bone[] marks = new Bone[PLATES];
    private Bone walls;
    private float plate, cx, cz;
    private int slams, tell;
    private boolean[][] falling;
    private float[][] goals;

    @Override
    protected void build() {
        plate = 3 * stage.size();
        slams = Math.round(stage.option("slams"));
        // Long enough to creep out from the middle of a block at sneaking pace
        tell = (int) Math.ceil((plate / 2 + 0.5f) / Sim.SNEAK) + 14;
        falling = new boolean[slams][];
        goals = new float[slams][];

        for (int i = 0; i < PLATES; i++) {
            plates[i] = bone();
            float w = plate - 0.08f;
            IronWorks.box(plates[i], "polished_deepslate", 0, 0.7f, 0, w, 0.6f, w);
            IronWorks.box(plates[i], "iron_block", 0, 1.05f, 0, w * 0.6f, 0.14f, w * 0.6f);
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    IronWorks.box(plates[i], "pointed_dripstone[vertical_direction=down]", a * plate * 0.3f, 0.22f,
                            b * plate * 0.3f, 0.5f, 0.45f, 0.5f);
                }
            }
            IronWorks.box(plates[i], "iron_chain[axis=y]", 0, 4.1f, 0, 0.7f, 6, 0.7f);
            marks[i] = bone();
            IronWorks.box(marks[i], "red_stained_glass", 0, 0.05f, 0, plate - 0.3f, 0.07f, plate - 0.3f);
        }

        walls = bone();
        float half = plate * 1.5f;
        for (int side = -1; side <= 1; side += 2) {
            for (float along = -half; along <= half + 0.01f; along += plate / 4) {
                IronWorks.box(walls, "iron_block", side * (half + 0.2f), 1.4f, along, 0.14f, 2.8f, 0.14f);
                IronWorks.box(walls, "iron_block", along, 1.4f, side * (half + 0.2f), 0.14f, 2.8f, 0.14f);
            }
            IronWorks.box(walls, "polished_blackstone", side * (half + 0.2f), 2.9f, 0, 0.4f, 0.3f, half * 2 + 0.8f);
            IronWorks.box(walls, "polished_blackstone", 0, 2.9f, side * (half + 0.2f), half * 2 + 0.8f, 0.3f, 0.4f);
        }
    }

    private float plateX(int i) {
        return cx + (i % 3 - 1) * plate;
    }

    private float plateZ(int i) {
        return cz + (i / 3 - 1) * plate;
    }

    private int lowAt() {
        return stage.warn() + 14;
    }

    private int startOf(int slam) {
        return lowAt() + 10 + slam * (tell + HOLD + REST);
    }

    private int slamAt(int t) {
        int slam = 0;
        while (slam + 1 < slams && t >= startOf(slam + 1)) slam++;
        return slam;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(cx, cz, plate * 1.5f - 0.1f, plate * 1.5f - 0.1f);
    }

    @Override
    public int duration() {
        return startOf(slams) + 20;
    }

    /** Picks what falls: the block over you, a few more, and never the nearest one beside you. */
    private void pick(int slam, Actor me) {
        int column = Math.max(0, Math.min(2, Math.round((me.pos.x - cx) / plate) + 1));
        int row = Math.max(0, Math.min(2, Math.round((me.pos.z - cz) / plate) + 1));
        int mine = row * 3 + column;
        int safe = -1;
        float best = Float.MAX_VALUE;
        for (int i = 0; i < PLATES; i++) {
            if (Math.abs(i % 3 - column) + Math.abs(i / 3 - row) != 1) continue;
            float dx = Math.max(0, Math.abs(me.pos.x - plateX(i)) - (plate / 2 - 0.45f));
            float dz = Math.max(0, Math.abs(me.pos.z - plateZ(i)) - (plate / 2 - 0.45f));
            float distance = (float) Math.hypot(dx, dz);
            if (distance < best) {
                best = distance;
                safe = i;
            }
        }
        boolean[] down = new boolean[PLATES];
        down[mine] = true;
        int more = Math.round(stage.option("extra-blocks"));
        for (int n = 0; n < more; n++) {
            int i = stage.random.nextInt(PLATES);
            for (int k = 0; k < PLATES && (i == safe || down[i]); k++) i = (i + 1) % PLATES;
            if (i != safe) down[i] = true;
        }
        falling[slam] = down;
        float inset = plate / 2 - 0.45f;
        goals[slam] = new float[]{Math.max(plateX(safe) - inset, Math.min(plateX(safe) + inset, me.pos.x)),
                Math.max(plateZ(safe) - inset, Math.min(plateZ(safe) + inset, me.pos.z))};
    }

    @Override
    protected void frame(int t, Frame f) {
        if (t == 0) {
            cx = stage.target.pos.x;
            cz = stage.target.pos.z;
        }
        int warn = stage.warn();
        int slam = slamAt(t);
        int tick = t - startOf(slam);
        if (tick == 0 && falling[slam] == null) pick(slam, stage.target);
        boolean over = t >= startOf(slams);
        float come = smooth((t - 6) / (float) (lowAt() - 6));
        float gone = 9 * smooth((t - startOf(slams)) / 16f);

        for (int i = 0; i < PLATES; i++) {
            boolean down = !over && falling[slam] != null && falling[slam][i];
            float y = lerp(9, HANG, come) + gone;
            float x = plateX(i);
            float z = plateZ(i);
            if (down && tick >= 0 && tick < tell) {
                // It shudders harder as it is about to go
                float shake = 0.04f + 0.08f * tick / tell;
                x += sin(t * 2.3 + i) * shake;
                z += cos(t * 1.9 + i) * shake;
                y += 0.25f * smooth(tick / (float) tell);
                if (t % 5 == 0) f.particle("ASH", x, 1.6f, z, 8, plate * 0.35f);
            } else if (down && tick >= tell - 1) {
                float fall = smooth((tick - tell + 2) / 3f);
                float back = smooth((tick - tell - HOLD) / (float) (REST - 4));
                y = lerp(HANG + 0.25f, 0, fall * (1 - back)) + (fall >= 1 ? 0 : 0);
                if (back > 0) y = lerp(0, HANG, back);
            }
            f.bone(plates[i]).at(x, y, z);
            Frame.State mark = f.bone(marks[i]).at(plateX(i), 0, plateZ(i));
            if (!down || tick >= tell || tick < 0 || tick > tell - 12 && tick % 4 < 2) mark.hide();
            if (down && tick == tell) {
                f.hit(new Hit.Rect(plateX(i), plateZ(i), plate / 2, plate / 2, 0, 0, 3));
                f.particle("CLOUD", plateX(i), 0.3f, plateZ(i), 16, plate * 0.4f);
            }
            if (down && tick > tell && tick < tell + HOLD) {
                f.hit(new Hit.Rect(plateX(i), plateZ(i), plate / 2, plate / 2, 0, 0, 3));
            }
        }
        float rise = smooth(t / (warn * 0.6f));
        f.bone(walls).at(cx, -3.4f * (1 - rise) - 3.4f * smooth((t - startOf(slams) - 4) / 14f), cz);

        // The ceiling itself: anyone standing up meets the spikes
        if (t >= lowAt() && !over) f.hit(new Hit.Rect(cx, cz, plate * 1.5f, plate * 1.5f, 0, HANG, 3));

        if (t == 0) f.sound("block.iron_door.close", cx, 2, cz, 3f, 0.5f);
        if (t == 4) f.notice("The ceiling is coming down: SNEAK", 0xAA44FF);
        if (t < lowAt() && t % 6 == 0) f.sound("block.chain.step", cx, 4, cz, 3f, 0.5f);
        if (!over && tick == 0) f.sound("block.grindstone.use", cx, 2, cz, 3f, 0.5f);
        if (!over && tick > 0 && tick < tell && tick % 12 == 0) f.sound("block.chain.hit", cx, 2, cz, 3f, 0.6f);
        if (!over && tick == tell) {
            f.sound("item.mace.smash_ground_heavy", cx, 0, cz, 3f, 0.6f);
            f.sound("block.anvil.land", cx, 0, cz, 3f, 0.5f);
        }
    }

    @Override
    public int immunityTicks() {
        return 20;
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        int slam = slamAt(t);
        float[] goal = goals[slam];
        int tick = t - startOf(slam);
        Coach coach = goal != null && tick < tell + HOLD
                ? Coach.go(goal[0], goal[1], "Creep out from under the shaking blocks")
                : new Coach(null, null, false, false, false, "Stay low");
        return coach.andSneak().saying(coach.tip());
    }
}
