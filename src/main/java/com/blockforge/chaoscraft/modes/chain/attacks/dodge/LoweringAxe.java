package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A headsman's pendulum swings over a narrow scaffold and is let down a different amount each time. Held
 * high and broad: sneak. Skimming the floor: jump. Turned edge-on at your waist: get out of its path.
 */
public class LoweringAxe extends DodgeScript {
    private static final float PIVOT = 11;
    private static final double SWING = 1.0;
    private static final int HIGH = 0, WAIST = 1, LOW = 2;
    private static final float[] LENGTH = {9.1f, 10.0f, 10.75f};

    private Bone frameBone, arm, broad, edge, line;
    private int count, beat;
    private int[] kinds;
    private float plane;
    private int planeFor = -1;

    @Override
    protected void build() {
        count = Math.round(stage.option("swings"));
        beat = Math.max(26, Math.round(stage.option("swing-ticks") / stage.speed()));
        kinds = new int[count];
        int[] start = {HIGH, LOW, WAIST};
        for (int i = 0; i < count; i++) {
            kinds[i] = i < 3 ? start[i] : stage.random.nextInt(3);
            if (i >= 3 && kinds[i] == kinds[i - 1] && kinds[i] == kinds[i - 2]) kinds[i] = (kinds[i] + 1) % 3;
        }

        frameBone = bone();
        for (int side = -1; side <= 1; side += 2) {
            for (int end = -1; end <= 1; end += 2) {
                IronWorks.box(frameBone, "dark_oak_log", side * 10, PIVOT / 2, end * 3, 0.7f, PIVOT, 0.7f);
                IronWorks.beam(frameBone, "dark_oak_log", side * 10, PIVOT - 3, end * 3, side * 7, PIVOT + 0.4f, end * 3, 0.45f);
            }
            IronWorks.box(frameBone, "dark_oak_log[axis=z]", side * 10, PIVOT + 0.4f, 0, 0.7f, 0.7f, 6.8f);
        }
        IronWorks.box(frameBone, "dark_oak_log[axis=x]", 0, PIVOT + 0.4f, 0, 20.5f, 0.6f, 0.6f);
        IronWorks.box(frameBone, "iron_block", 0, PIVOT, 0, 1.0f, 0.8f, 1.0f);

        arm = bone();
        for (int i = 0; i < 10; i++) {
            IronWorks.box(arm, "iron_chain[axis=y]", 0, -(i + 0.5f) / 10, 0, 0.55f, 0.102f, 0.55f);
        }

        // Broad: a long blade across the whole scaffold
        broad = bone();
        IronWorks.box(broad, "iron_block", 0, 0.08f, 0, 0.8f, 0.45f, 12);
        IronWorks.box(broad, "netherite_block", 0, -0.24f, 0, 0.3f, 0.2f, 12.4f);
        IronWorks.box(broad, "polished_deepslate", 0, 0.38f, 0, 0.55f, 0.18f, 9);
        for (int i = -5; i <= 5; i += 2) IronWorks.box(broad, "gold_block", 0, 0.12f, i, 0.86f, 0.2f, 0.2f);
        // Edge-on: a narrow crescent
        edge = bone();
        for (int i = -3; i <= 3; i++) {
            float x = i * 0.62f;
            float y = i * i * 0.04f;
            IronWorks.box(edge, "iron_block", x, y, 0, 0.66f, 0.7f, 0.9f);
            IronWorks.box(edge, "netherite_block", x, y - 0.38f, 0, 0.66f, 0.14f, 0.35f);
        }
        IronWorks.box(edge, "polished_deepslate", 0, 0.55f, 0, 1.0f, 0.5f, 1.0f);
        line = bone();
        IronWorks.box(line, "red_stained_glass", 0, 0.06f, 0, 9, 0.08f, 1.1f);
        rail(fence(0));
    }

    private int startOf(int swing) {
        return stage.warn() + swing * beat;
    }

    private int swingAt(int t) {
        return Math.max(0, Math.min(count - 1, (t - stage.warn()) / beat));
    }

    private double angle(int t) {
        int swing = swingAt(t);
        float u = clamp01((t - startOf(swing)) / (float) beat);
        return SWING * (swing % 2 == 0 ? 1 : -1) * Math.cos(Math.PI * u);
    }

    /** The chain is paid out while the blade is high up at the end of its swing. */
    private float length(int t) {
        int swing = swingAt(t);
        float before = LENGTH[kinds[Math.max(0, swing - 1)]];
        return lerp(before, LENGTH[kinds[swing]], smooth((t - startOf(swing)) / (beat * 0.22f)));
    }

    private float headX(int t) {
        return length(t) * sin(angle(t));
    }

    private float headY(int t) {
        return PIVOT - length(t) * cos(angle(t));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 1.5f, 5);
    }

    @Override
    public int duration() {
        return startOf(count) + 16;
    }

    private Hit.Lane blade(int t) {
        int kind = kinds[swingAt(t)];
        float x = headX(t);
        float y = headY(t);
        if (kind == WAIST) return new Hit.Lane(x - 2, plane, x + 2, plane, 0.9f, y - 0.35f, y + 0.35f);
        return new Hit.Lane(x, -6, x, 6, 0.8f, y - 0.35f, y + 0.35f);
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        int swing = swingAt(t);
        int kind = kinds[swing];
        if (swing != planeFor && (t >= startOf(swing) || swing == 0)) {
            planeFor = swing;
            plane = Math.max(-4.2f, Math.min(4.2f, stage.target.pos.z));
        }
        float rise = smooth(t / (warn * 0.6f));
        float lift = 12 * (1 - rise);
        double a = angle(t);
        float length = length(t);
        float x = headX(t);
        float y = headY(t) + lift;
        boolean done = t >= startOf(count);

        f.bone(frameBone).at(0, lift, 0);
        f.bone(arm).at(0, PIVOT + lift, 0).rotZ(a).scale(1, length, 1);
        Frame.State wide = f.bone(broad).at(x, y, 0).rotZ(a * 0.3);
        Frame.State thin = f.bone(edge).at(x, y, plane).rotZ(a * 0.3);
        if (kind == WAIST) wide.hide();
        else thin.hide();
        Frame.State path = f.bone(line).at(0, 0, plane);
        if (kind != WAIST || done || t - startOf(swing) > beat * 0.65f) path.hide();

        if (t >= warn && !done) f.hit(blade(t));
        int tick = t - startOf(swing);
        if (!done && tick == 1) {
            f.sound(kind == HIGH ? "block.note_block.bell" : kind == LOW ? "block.note_block.basedrum"
                    : "block.note_block.pling", 0, PIVOT, 0, 3f, kind == HIGH ? 1.4f : 0.7f);
            f.notice(kind == HIGH ? "High and broad..." : kind == LOW ? "Along the floor..." : "Edge-on!",
                    kind == HIGH ? 0xAA44FF : kind == LOW ? 0xFF8800 : 0xFF3030);
        }
        if (!done && tick == beat / 2 - 5) f.sound("entity.player.attack.sweep", 0, 1, 0, 3f, 0.5f);
        if (!done && t % 2 == 0 && t >= warn) {
            int colour = kind == HIGH ? 0xAA44FF : kind == LOW ? 0xFF8800 : 0xFF3030;
            f.dust(colour, x, y, kind == WAIST ? plane : stage.random.nextFloat() * 10 - 5, 4, 0.2f, 1.3f);
        }
        if (t == 0) f.sound("block.chain.place", 0, PIVOT, 0, 3f, 0.5f);
        if (t == warn - 20) f.notice("Sneak high, jump low, step out of the edge", 0xFFA030);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }

    private boolean meets(int t, float x, float z, float yMin, float yMax) {
        if (t < stage.warn() || t >= startOf(count)) return false;
        Hit.Lane lane = blade(t);
        return fromLine(x, z, lane.x1(), lane.z1(), lane.x2(), lane.z2()) <= lane.width() / 2 + Actor.RADIUS
                && lane.yMin() < yMax && lane.yMax() > yMin;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int swing = t < stage.warn() ? 0 : swingAt(t);
        int kind = kinds[swing];
        float z = me.pos.z;
        if (kind == WAIST && Math.abs(z - plane) < 1.4f) z = plane + (plane > 0 ? -1.7f : 1.7f);
        Coach go = Coach.run(0, z, kind == HIGH ? "Sneak under it" : kind == LOW ? "Jump it" : "Out of its path");
        if (kind == HIGH) {
            for (int k = 0; k <= 4; k++) if (meets(t + k, me.pos.x, me.pos.z, 0, 1.8f)) return go.andSneak();
        }
        if (kind == LOW && me.air <= 0.001f) {
            if (meets(t + 1, me.pos.x, me.pos.z, 0, 1.8f) || meets(t + 2, me.pos.x, me.pos.z, 0, 1.8f)) {
                return go.andJump();
            }
        }
        return go;
    }
}
