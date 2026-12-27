package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The smith's giant tongs spin round you, then stop and pinch along whichever way they stopped. Step out
 * sideways, across the pinch and not along it.
 */
public class ForgeTongs extends Reflex {
    private static final float REACH = 4.5f, WIDTH = 1.2f;
    private static final int CLOSE = 4;

    private int spin, pinch;
    private int[] starts;
    private float[] angle;
    private float[][] at;
    private Bone one, other;

    @Override
    protected void build() {
        int pinches = Math.round(stage.option("pinches"));
        spin = beat(14, 9);
        pinch = beat(stage.option("pinch-ticks"), 14);
        starts = new int[pinches];
        angle = new float[pinches];
        at = new float[pinches][];
        int when = stage.warn();
        int last = -1;
        for (int i = 0; i < pinches; i++) {
            starts[i] = when;
            int way = stage.random.nextInt(last < 0 ? 4 : 3);
            if (last >= 0 && way >= last) way++;
            last = way;
            angle[i] = (float) (Math.PI / 4 * way);
            when += spin + pinch + beat(9, 8);
        }
        one = tong();
        other = tong();
    }

    /** A glowing jaw at the near end and the long handle running out along +z. */
    private Bone tong() {
        Bone tong = bone();
        float w = WIDTH * clampSize(0.8f, 1.15f);
        Gear.box(tong, "magma_block", 0, 1.0f, 0.18f, w, 0.5f, 0.35f).glow(0xFF7711);
        Gear.box(tong, "orange_concrete", 0, 1.0f, 0.45f, w * 0.85f, 0.4f, 0.25f);
        for (int s = -1; s <= 1; s += 2) {
            Gear.beam(tong, "netherite_block", s * w * 0.35f, 1.0f, 0.5f, 0, 1.0f, 1.8f, 0.3f);
        }
        Gear.box(tong, "iron_block", 0, 1.0f, 1.9f, 0.55f, 0.55f, 0.55f).rotY(Math.PI / 4);
        Gear.beam(tong, "netherite_block", 0, 1.0f, 1.8f, 0, 1.4f, 4.6f, 0.26f);
        Gear.box(tong, "dark_oak_log", 0, 1.45f, 5.0f, 0.36f, 0.36f, 1.0f);
        return tong;
    }

    @Override
    public int duration() {
        return starts[starts.length - 1] + spin + pinch + 18;
    }

    private int bite(int i) {
        return starts[i] + spin + pinch;
    }

    private float jaws(int i, int t) {
        return lerp(REACH, 0, clamp01((t - bite(i) + CLOSE) / (float) CLOSE));
    }

    private Hit strip(int i, float side, float inner) {
        float nx = sin(angle[i]) * side, nz = cos(angle[i]) * side;
        return new Hit.Lane(at[i][0] + nx * inner, at[i][1] + nz * inner, at[i][0] + nx * REACH,
                at[i][1] + nz * REACH, WIDTH, 0, 2.4f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < starts.length; i++) {
            if (at[i] != null && t >= bite(i) - CLOSE && t < bite(i) + 3) {
                hits.add(strip(i, 1, jaws(i, t)));
                hits.add(strip(i, -1, jaws(i, t)));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        int now = 0;
        while (now < starts.length - 1 && t >= starts[now + 1]) now++;
        int lock = starts[now] + spin;
        if (t == lock && at[now] == null) {
            at[now] = ahead(pinch + 1);
            replan();
            f.sound("block.iron_trapdoor.close", at[now][0], 1, at[now][1], 3f, 0.6f);
            f.sound("block.tripwire.click_on", at[now][0], 1, at[now][1], 3f, 0.8f);
        }
        float x, z, open;
        double turn;
        if (at[now] != null && t >= lock) {
            x = at[now][0];
            z = at[now][1];
            turn = angle[now];
            open = jaws(now, t) + 2 * smooth((t - bite(now) - 4) / 4f);
            if (t < bite(now)) {
                Hit whole = new Hit.Lane(x - sin(turn) * REACH, z - cos(turn) * REACH, x + sin(turn) * REACH,
                        z + cos(turn) * REACH, WIDTH, 0, 2.4f);
                mark(f, t, whole, 0xFF5010);
            }
            if (t % 3 == 0 && t < bite(now)) f.particle("FLAME", x, 1, z, 4, 0.3f);
        } else {
            x = stage.target.pos.x;
            z = stage.target.pos.z;
            turn = angle[now] + (lock - t) * 0.45;
            open = REACH;
            if (t % 4 == 0) f.sound("block.chain.step", x, 2, z, 2f, 1.4f);
        }
        float rise = smooth(t / 12f);
        put(f, one, x + sin(turn) * open, 5 * (1 - rise), z + cos(turn) * open).rotY(turn);
        put(f, other, x - sin(turn) * open, 5 * (1 - rise), z - cos(turn) * open).rotY(turn + Math.PI);
        if (t == bite(now)) {
            f.sound("block.anvil.land", x, 1, z, 3f, 0.8f);
            f.sound("block.smithing_table.use", x, 1, z, 3f, 0.7f);
            f.particle("LAVA", x, 1, z, 14, 0.4f);
            f.particle("CRIT", x, 1, z, 24, 0.6f);
        }
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
