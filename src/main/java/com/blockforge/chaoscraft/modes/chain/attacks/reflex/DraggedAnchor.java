package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A ship's anchor is winched across the floor through where you stand, too broad to hop. Get out of its
 * furrow. Then its chain whips round at ankle height after you: jump.
 */
public class DraggedAnchor extends Reflex {
    private static final float BACK = 7;
    private static final int HOLD = 10, SWEEP = 14;

    private float width, pace;
    private int rest, whipAt;
    private int[] starts;
    /** Start x, z, heading and length of each drag. */
    private float[][] drag;
    private float[] side;
    private Bone anchor, winch;
    private Bone[] chain, whip;

    @Override
    protected void build() {
        int drags = Math.round(stage.option("drags"));
        width = stage.option("width") * clampSize(0.85f, 1.15f);
        pace = Math.min(0.75f, 0.55f * stage.speed());
        rest = beat(12, 10);
        whipAt = (int) Math.ceil((BACK * 2) / pace) + rest;
        starts = new int[drags];
        drag = new float[drags][];
        side = new float[drags];
        for (int i = 0; i < drags; i++) starts[i] = stage.warn() - 6 + i * (HOLD + whipAt + SWEEP + 10);

        anchor = bone();
        float w = width;
        Gear.box(anchor, "netherite_block", 0, 0.35f, 0, w, 0.55f, 0.6f);
        for (int s = -1; s <= 1; s += 2) {
            Gear.box(anchor, "iron_block", s * (w / 2 - 0.2f), 0.95f, 0.15f, 0.4f, 1.2f, 0.4f).rotZ(s * 0.35f);
            Gear.box(anchor, "iron_block", s * (w / 2 + 0.02f), 1.6f, 0.15f, 0.65f, 0.65f, 0.3f).rotZ(Math.PI / 4);
        }
        Gear.box(anchor, "iron_block", 0, 1.3f, -0.1f, 0.4f, 2.1f, 0.4f);
        Gear.box(anchor, "dark_oak_log", 0, 1.9f, -0.1f, w * 0.6f, 0.3f, 0.3f);
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * 2 * i / 10;
            Gear.box(anchor, "iron_block", cos(a) * 0.45f, 2.75f + sin(a) * 0.45f, -0.1f, 0.18f, 0.32f, 0.18f).rotZ(a);
        }
        winch = bone();
        for (int s = -1; s <= 1; s += 2) Gear.box(winch, "polished_blackstone", s * 0.9f, 0.8f, 0, 0.35f, 1.6f, 0.9f);
        Gear.box(winch, "dark_oak_log", 0, 1.0f, 0, 1.5f, 0.8f, 0.8f);
        Gear.box(winch, "dark_oak_log", 0, 1.0f, 0, 1.5f, 0.8f, 0.8f).rotX(Math.PI / 4);
        for (int i = -1; i <= 1; i++) Gear.box(winch, "iron_block", i * 0.45f, 1.0f, 0, 0.14f, 0.95f, 0.95f);
        chain = rope(14, 0.5f);
        whip = rope(14, 0.55f);
    }

    @Override
    public int duration() {
        return starts[starts.length - 1] + HOLD + whipAt + SWEEP + 12;
    }

    private float gone(int i, int t) {
        return Math.min(drag[i][3], (t - starts[i] - HOLD) * pace);
    }

    private float[] along(int i, float d, float turn) {
        float way = drag[i][2] + turn;
        return new float[]{drag[i][0] + sin(way) * d, drag[i][1] + cos(way) * d};
    }

    private float swing(int i, int t) {
        float u = clamp01((t - starts[i] - HOLD - whipAt) / (float) SWEEP);
        return side[i] * (-0.1f + 0.8f * u);
    }

    private boolean whipping(int i, int t) {
        int from = starts[i] + HOLD + whipAt;
        return side[i] != 0 && t >= from && t <= from + SWEEP;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < starts.length; i++) {
            float[] d = drag[i];
            if (d == null) continue;
            float gone = gone(i, t);
            if (t >= starts[i] + HOLD && gone < d[3]) {
                float[] head = along(i, gone, 0);
                hits.add(new Hit.Rect(head[0], head[1], width / 2, 0.45f, d[2], 0, 2.4f));
            }
            if (whipping(i, t)) {
                float[] from = along(i, 1.0f, swing(i, t));
                float[] to = along(i, d[3], swing(i, t));
                hits.add(new Hit.Lane(from[0], from[1], to[0], to[1], 0.35f, 0, 0.45f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        int i = 0;
        while (i < starts.length - 1 && t >= starts[i + 1]) i++;
        if (t == starts[i]) {
            float[] aim = ahead(HOLD + (int) (BACK / pace));
            double a = stage.random.nextDouble() * Math.PI * 2;
            float x = aim[0] - sin(a) * BACK, z = aim[1] - cos(a) * BACK;
            drag[i] = new float[]{x, z, (float) a, BACK * 2};
            replan();
            f.sound("block.chain.fall", x, 1, z, 3f, 0.5f);
            f.sound("block.bell.use", aim[0], 1, aim[1], 2f, 0.6f);
        }
        float[] d = drag[i];
        if (d == null) return;
        if (t == starts[i] + HOLD + whipAt - 12) {
            // The chain swings to whichever side you stepped to
            float cross = (stage.target.pos.x - d[0]) * cos(d[2]) - (stage.target.pos.z - d[1]) * sin(d[2]);
            side[i] = cross >= 0 ? 1 : -1;
            replan();
            f.sound("block.tripwire.attach", d[0], 1, d[1], 3f, 0.5f);
            f.notice("The chain is coming round: jump it", 0xFF8800);
        }
        float[] far = along(i, d[3] + 1.5f, 0);
        put(f, winch, far[0], -2 * (1 - smooth((t - starts[i]) / 6f)), far[1]).rotY(d[2]);
        float gone = Math.max(0, gone(i, t));
        float[] head = along(i, gone, 0);
        put(f, anchor, head[0], 5 * (1 - smooth((t - starts[i]) / 7f)), head[1]).rotY(d[2]);
        boolean moving = t >= starts[i] + HOLD && gone < d[3];
        if (t < starts[i] + HOLD + whipAt - 12) {
            stretch(f, chain, head[0], 1.6f, head[1], far[0], 1.4f, far[1]);
        }
        if (t < starts[i] + HOLD + (int) (d[3] / pace)) {
            float[] end = along(i, d[3], 0);
            mark(f, t, new Hit.Lane(head[0], head[1], end[0], end[1], width, 0, 0.5f), 0xFF3020);
        }
        if (moving) {
            f.particle("CRIT", head[0], 0.2f, head[1], 16, width * 0.3f);
            f.particle("LAVA", head[0], 0.2f, head[1], 2, width * 0.3f);
            if (t % 3 == 0) f.sound("block.grindstone.use", head[0], 0.3f, head[1], 2.5f, 0.5f);
        }
        if (t >= starts[i] + HOLD + whipAt - 12 && t <= starts[i] + HOLD + whipAt + SWEEP + 4) {
            float[] from = along(i, 0, 0);
            float[] to = along(i, d[3], swing(i, t));
            stretch(f, whip, from[0], 0.22f, from[1], to[0], 0.22f, to[1]);
            if (t < starts[i] + HOLD + whipAt) {
                float[] a = along(i, 1.0f, swing(i, t));
                mark(f, t, new Hit.Lane(a[0], a[1], to[0], to[1], 0.35f, 0, 0.45f), 0xFF8800);
                if (t % 3 == 0) f.particle("ELECTRIC_SPARK", head[0], 0.4f, head[1], 8, 0.8f);
            } else if (t == starts[i] + HOLD + whipAt) {
                f.sound("entity.player.attack.sweep", head[0], 0.4f, head[1], 3f, 0.5f);
                f.sound("block.chain.break", from[0], 0.4f, from[1], 3f, 0.6f);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
