package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A crane at the end of a narrow gaol passage flings a giant manacle down it and yanks it back. It flies
 * out at one height and comes home at the other: jump the orange pass, sneak under the purple one.
 */
public class FlungShackles extends DodgeScript {
    private static final float FAR = 11, NEAR = -7;
    private static final int HANG = 6;
    private static final float RADIUS = 1.4f;

    private int count;
    private int[] throwAt;
    private boolean[] lowOut;
    private Bone[] lows, highs, tethers;
    private Bone crane, arm, passage;

    @Override
    protected void build() {
        count = Math.round(stage.option("throws"));
        throwAt = new int[count];
        lowOut = new boolean[count];
        // Only two are ever in the air at once, so they take turns with three sets of blocks
        lows = new Bone[Math.min(3, count)];
        highs = new Bone[lows.length];
        tethers = new Bone[lows.length];
        int at = stage.warn();
        for (int i = 0; i < count; i++) {
            throwAt[i] = at;
            at += (int) Math.ceil(14 / pace()) + 28 + stage.random.nextInt(10);
            lowOut[i] = i == 0 || stage.random.nextBoolean();
        }
        for (int i = 0; i < lows.length; i++) {
            lows[i] = cuff("orange_concrete", 0xFF8800);
            highs[i] = cuff("purple_concrete", 0xAA44FF);
            tethers[i] = bone();
            for (int k = 0; k < 8; k++) {
                IronWorks.box(tethers[i], "iron_chain[axis=z]", 0, 0, (k + 0.5f) / 8, 0.45f, 0.45f, 0.127f);
            }
        }

        passage = bone();
        float wall = 2.0f;
        for (int side = -1; side <= 1; side += 2) {
            for (float z = -6; z <= 8; z += 1.4f) {
                IronWorks.box(passage, "iron_block", side * wall, 1.5f, z, 0.14f, 3, 0.14f);
            }
            IronWorks.box(passage, "polished_blackstone", side * wall, 3.1f, 1, 0.35f, 0.25f, 15);
            IronWorks.box(passage, "polished_blackstone", side * wall, 0.15f, 1, 0.35f, 0.3f, 15);
        }
        crane = bone();
        for (int side = -1; side <= 1; side += 2) {
            IronWorks.box(crane, "dark_oak_log", side * 2.2f, 2.8f, FAR + 0.8f, 0.6f, 5.6f, 0.6f);
        }
        IronWorks.box(crane, "dark_oak_log[axis=x]", 0, 5.8f, FAR + 0.8f, 5.6f, 0.6f, 0.6f);
        IronWorks.ring(crane, "iron_block", 0.6f, 8, 0.2f, 0.2f, 5.0f);
        arm = bone();
        IronWorks.box(arm, "stripped_dark_oak_log[axis=y]", 0, -1.6f, 0, 0.4f, 3.2f, 0.4f);
        IronWorks.box(arm, "iron_block", 0, -3.3f, 0, 0.9f, 0.45f, 0.9f);
        rail(fence(0));
    }

    /** A manacle lying flat: a hinged iron band with a lock. */
    private Bone cuff(String colour, int glow) {
        Bone bone = bone();
        IronWorks.ring(bone, "iron_block", RADIUS - 0.2f, 16, 0.4f, 0.4f, 0);
        IronWorks.ring(bone, colour, RADIUS - 0.45f, 14, 0.14f, 0.2f, 0);
        bone.parts.subList(16, bone.parts.size()).forEach(part -> part.glow(glow));
        IronWorks.box(bone, "netherite_block", RADIUS - 0.1f, 0, 0, 0.55f, 0.55f, 0.7f);
        IronWorks.box(bone, "gold_block", -RADIUS + 0.15f, 0, 0, 0.45f, 0.5f, 0.5f);
        return bone;
    }

    private float pace() {
        // Never so slow that the manacle takes longer to pass than a jump lasts
        return Math.max(0.45f, stage.option("flight-speed") * stage.speed());
    }

    private int leg() {
        return (int) Math.ceil((FAR - NEAR) / pace());
    }

    /** Where manacle i is along the passage, or NaN when it is not in the air. */
    private float along(int i, int t) {
        int since = t - throwAt[i];
        if (since < 0) return Float.NaN;
        if (since <= leg()) return FAR - pace() * since;
        if (since <= leg() + HANG) return NEAR;
        float back = NEAR + pace() * (since - leg() - HANG);
        return back > FAR ? Float.NaN : back;
    }

    private boolean low(int i, int t) {
        return t - throwAt[i] <= leg() + HANG / 2 ? lowOut[i] : !lowOut[i];
    }

    private Hit.Circle zone(int i, int t) {
        float z = along(i, t);
        boolean low = low(i, t);
        return new Hit.Circle(0, z, RADIUS, low ? 0 : 1.55f, low ? 0.45f : 2.1f);
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 1.1f, 4.5f);
    }

    @Override
    public int duration() {
        return throwAt[count - 1] + leg() * 2 + HANG + 12;
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.7f));
        f.bone(passage).at(0, -3.4f * (1 - rise), 0);
        f.bone(crane).at(0, -6.2f * (1 - rise), 0);
        double swing = 0;
        for (int k = 0; k < lows.length; k++) {
            f.bone(lows[k]).hide();
            f.bone(highs[k]).hide();
            f.bone(tethers[k]).hide();
        }
        for (int i = 0; i < count; i++) {
            float z = along(i, t);
            int since = t - throwAt[i];
            if (since > -20 && since < 0) swing = -1.2 * smooth((since + 20) / 14f);
            else if (since >= 0 && since < 8) swing = lerp(-1.2f, 1.2f, since / 8f);
            if (since >= -16 && since < 0 && t % 4 == 0) {
                f.dust(lowOut[i] ? 0xFF8800 : 0xAA44FF, 0, lowOut[i] ? 0.4f : 1.9f, FAR - 0.5f, 10, 0.6f, 1.6f);
            }
            if (since == -16) {
                f.sound(lowOut[i] ? "block.note_block.basedrum" : "block.note_block.bell", 0, 2, FAR, 3f,
                        lowOut[i] ? 0.7f : 1.4f);
            }
            if (Float.isNaN(z)) continue;
            boolean low = low(i, t);
            float y = low ? 0.22f : 1.82f;
            Frame.State cuff = f.bone((low ? lows : highs)[i % lows.length]).at(0, y, z).rotY(since * 0.35);
            cuff.visible = true;
            float from = FAR + 0.8f;
            Frame.State tether = f.bone(tethers[i % lows.length]).at(0, y, z).scale(1, 1, from - z);
            tether.visible = true;
            f.hit(zone(i, t));
            if (t % 2 == 0) f.particle("CRIT", 0, y, z, 4, 0.7f);
            if (since == 0) f.sound("item.trident.throw", 0, 2, FAR, 3f, 0.6f);
            if (since == leg() + HANG / 2) {
                f.sound("block.chain.break", 0, 1, NEAR, 3f, 0.6f);
                f.sound(!lowOut[i] ? "block.note_block.basedrum" : "block.note_block.bell", 0, 2, NEAR, 3f,
                        !lowOut[i] ? 0.7f : 1.4f);
            }
        }
        f.bone(arm).at(0, 5.5f - 6 * (1 - rise), FAR + 0.8f).rotX(swing);
        if (t == stage.warn() - 24) f.notice("Out one way, home the other: watch its colour", 0xFFA030);
    }

    @Override
    public int immunityTicks() {
        return 10;
    }

    private boolean meets(int i, int t, Actor me) {
        float z = along(i, t);
        return !Float.isNaN(z) && me.distanceXZ(0, z) <= RADIUS + Actor.RADIUS;
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach go = Coach.run(0, 0, "Jump the orange pass, sneak under the purple");
        for (int i = 0; i < count; i++) {
            for (int k = 0; k <= 3; k++) {
                if (meets(i, t + k, me) && !low(i, t + k)) return go.andSneak();
            }
        }
        for (int i = 0; i < count; i++) {
            if (me.air > 0.001f || meets(i, t, me)) continue;
            for (int k = 1; k <= 2; k++) {
                if (meets(i, t + k, me) && low(i, t + k)) return go.andJump();
            }
        }
        return go;
    }
}
