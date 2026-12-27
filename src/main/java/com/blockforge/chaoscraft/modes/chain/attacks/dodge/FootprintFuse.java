package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A floor of fuses: every tile you tread on glows, and erupts a moment later. Keep walking, and do not
 * go back over your own steps until they have cooled.
 */
public class FootprintFuse extends DodgeScript {
    private static final int GRID = 10;
    private static final int ACTIVE = 240;
    private static final int BURN = 6;
    private static final int COOL = 10;

    private final Bone[] marks = new Bone[GRID * GRID];
    private final Bone[] flames = new Bone[GRID * GRID];
    private final int[] lit = new int[GRID * GRID];
    private Bone floor;
    private float tile;

    @Override
    protected void build() {
        tile = 1.5f * stage.size();
        java.util.Arrays.fill(lit, -1);
        floor = bone();
        float side = tile * GRID;
        for (int i = 0; i <= GRID; i++) {
            float at = -side / 2 + i * tile;
            floor.add(Part.box("polished_blackstone", at, 0.05f, 0, 0.12f, 0.1f, side).ghost());
            floor.add(Part.box("polished_blackstone", 0, 0.052f, at, side, 0.1f, 0.12f).ghost());
        }
        for (int c = 0; c < GRID * GRID; c++) {
            marks[c] = bone().add(Part.box("orange_stained_glass", 0, 0.14f, 0, tile * 0.86f, 0.08f, tile * 0.86f).ghost());
            flames[c] = bone().add(Part.box("shroomlight", 0, 0.9f, 0, tile * 0.9f, 1.8f, tile * 0.9f));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        // Just inside the floor, so there is no rim to stand on that never lights
        float half = GRID * tile / 2 - 0.4f;
        return Fence.box(0, 0, half, half);
    }

    private int delay() {
        return Math.max(14, Math.round(24 / stage.speed()));
    }

    @Override
    public int duration() {
        return stage.warn() + ACTIVE + delay() + BURN + 8;
    }

    private float centre(int index) {
        return (index - GRID / 2f + 0.5f) * tile;
    }

    /** The tile under a spot, or -1 when it is off the floor. */
    private int tileAt(float x, float z) {
        // A little past the edge still counts: the chain only pulls a runner back after they step over
        float half = GRID * tile / 2 + 0.6f;
        if (Math.abs(x) > half || Math.abs(z) > half) return -1;
        int column = Math.max(0, Math.min(GRID - 1, (int) Math.floor(x / tile + GRID / 2f)));
        int row = Math.max(0, Math.min(GRID - 1, (int) Math.floor(z / tile + GRID / 2f)));
        return row * GRID + column;
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        boolean lighting = t >= warn && t < warn + ACTIVE;
        if (lighting) {
            for (Actor actor : stage.actors) {
                int under = actor.air > 0.1f ? -1 : tileAt(actor.pos.x, actor.pos.z);
                if (under >= 0 && lit[under] < 0) {
                    lit[under] = t;
                    f.sound("block.lever.click", actor.pos.x, 0.5f, actor.pos.z, 0.8f, 1.6f);
                }
            }
        }
        float rise = smooth(t / (warn * 0.7f));
        f.bone(floor).at(0, -0.3f * (1 - rise), 0).scale(t >= duration() - 6 ? 0 : 1);

        int delay = delay();
        for (int c = 0; c < GRID * GRID; c++) {
            float x = centre(c % GRID);
            float z = centre(c / GRID);
            int age = lit[c] < 0 ? -1 : t - lit[c];
            boolean glowing = age >= 0 && age < delay;
            boolean burning = age >= delay && age < delay + BURN;
            Frame.State mark = f.bone(marks[c]).at(x, 0, z);
            if (!glowing || age > delay - 8 && age % 4 >= 2) mark.hide();
            Frame.State flame = f.bone(flames[c]).at(x, 0, z);
            if (burning) flame.scale(1, smooth((age - delay + 1) / 2f), 1).danger();
            else flame.hide();
            if (age == delay) {
                f.particle("FLAME", x, 1, z, 14, tile * 0.3f);
                f.sound("item.firecharge.use", x, 1, z, 1f, 1.1f);
            }
            if (age >= delay + BURN + COOL) lit[c] = -1;
        }
        if (t == 0) f.sound("block.blastfurnace.fire_crackle", 0, 1, 0, 3f, 0.6f);
        if (t == warn) f.notice("The floor remembers your steps. Keep moving", 0xFF9933);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float radius = 5 * stage.size();
        double next = Math.atan2(me.pos.x, me.pos.z) + 0.35;
        return Coach.run(sin(next) * radius, cos(next) * radius, "Walk a wide circle and do not stop");
    }
}
