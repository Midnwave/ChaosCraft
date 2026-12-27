package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A giant mouse cursor drags a selection box across the floor and deletes what is in it. Now and then
 * it inverts the selection: then only the inside of the box survives.
 */
public class NullPointer extends Planned {
    private static final float YARD = 7;

    private record Pick(int start, int strike, float x, float z, float halfX, float halfZ, boolean invert,
                        int sx, int sz) {}

    private Bone cursor, fill;
    private final Bone[] edges = new Bone[4];
    private final Bone[] outer = new Bone[4];
    private final List<Pick> picks = new ArrayList<>();
    private int rounds, gap;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        gap = Math.round(stage.option("gap-ticks"));
        cursor = bone();
        // An arrow pointer drawn in pixels, white with a black edge
        String[] art = {"X......", "XX.....", "XoX....", "XooX...", "XoooX..", "XooooX.", "XooXXXX", "XoXoX..",
                "XX.XoX.", "X...XoX", ".....XX"};
        for (int row = 0; row < art.length; row++) {
            for (int col = 0; col < art[row].length(); col++) {
                char c = art[row].charAt(col);
                if (c == '.') continue;
                cursor.add(Glitch.box(c == 'X' ? "black_concrete" : "white_concrete", col * 0.3f, 0,
                        -row * 0.3f, 0.3f, c == 'X' ? 0.3f : 0.34f, 0.3f));
            }
        }
        for (int i = 0; i < 4; i++) {
            edges[i] = bone();
            for (int d = 0; d < 7; d++) {
                edges[i].add(Glitch.box(d % 2 == 0 ? "sea_lantern" : "black_concrete", (d - 3) / 7f, 0.08f, 0,
                        1 / 7f, 0.12f, 0.16f));
            }
            outer[i] = bone().add(Glitch.box("black_concrete", 0, 0, 0, 1, 1, 1));
        }
        fill = bone().add(Glitch.box("black_concrete", 0, 0, 0, 1, 1, 1));
        yard(Fence.box(0, 0, YARD, YARD));
    }

    private int period() {
        return stage.warn() + gap;
    }

    @Override
    public int duration() {
        return 2 + rounds * period() + 10;
    }

    private void choose(int t, int n) {
        boolean invert = n > 0 && (n == 1 || stage.random.nextFloat() < 0.35f);
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        float x, z, hx, hz;
        if (invert) {
            hx = hz = 1.7f * Math.max(0.9f, stage.size());
            // A few steps away, and inside the yard
            double a = stage.random.nextDouble() * Math.PI * 2;
            x = clampTo(px + sin(a) * 3.8f, YARD - hx);
            z = clampTo(pz + cos(a) * 3.8f, YARD - hz);
            if (Math.hypot(x - px, z - pz) < 2.5) {
                x = clampTo(px - Math.signum(px + 0.01f) * 3.6f, YARD - hx);
                z = clampTo(pz - Math.signum(pz + 0.01f) * 2f, YARD - hz);
            }
        } else {
            hx = Math.min(4.2f, (2.8f + stage.random.nextFloat() * 1.2f) * stage.size());
            hz = Math.min(4.2f, (2.8f + stage.random.nextFloat() * 1.2f) * stage.size());
            x = clampTo(px + (stage.random.nextFloat() - 0.5f) * 2, YARD - 1.5f);
            z = clampTo(pz + (stage.random.nextFloat() - 0.5f) * 2, YARD - 1.5f);
        }
        Pick pick = new Pick(t, t + stage.warn(), x, z, hx, hz, invert, stage.random.nextBoolean() ? 1 : -1,
                stage.random.nextBoolean() ? 1 : -1);
        picks.add(pick);
        if (!invert) {
            plan(pick.strike, 3, new Hit.Rect(x, z, hx, hz, 0, 0, 3));
        } else {
            float w = YARD + 1;
            plan(pick.strike, 3,
                    new Hit.Rect((-w + x - hx) / 2, 0, (x - hx + w) / 2, w, 0, 0, 3),
                    new Hit.Rect((w + x + hx) / 2, 0, (w - x - hx) / 2, w, 0, 0, 3),
                    new Hit.Rect(x, (-w + z - hz) / 2, hx, (z - hz + w) / 2, 0, 0, 3),
                    new Hit.Rect(x, (w + z + hz) / 2, hx, (w - z - hz) / 2, 0, 0, 3));
        }
    }

    @Override
    protected void paint(int t, Frame f) {
        if ((t - 2) % period() == 0 && t >= 2 && picks.size() < rounds) choose(t, picks.size());
        Pick pick = picks.isEmpty() ? null : picks.getLast();
        for (Bone bone : edges) f.bone(bone).hide();
        for (Bone bone : outer) f.bone(bone).hide();
        f.bone(fill).hide();
        if (pick == null) {
            f.bone(cursor).hide();
            return;
        }
        int into = t - pick.start;
        float drag = smooth(into / (stage.warn() * 0.6f));
        float cx = pick.x - pick.sx * pick.halfX, cz = pick.z - pick.sz * pick.halfZ;
        float ex = cx + pick.sx * 2 * pick.halfX * drag, ez = cz + pick.sz * 2 * pick.halfZ * drag;
        Glitch.pose(f, cursor).at(ex, 1.6f + 0.15f * sin(t * 0.3), ez);
        boolean done = t >= pick.strike + 3;
        if (!done) {
            float mx = (cx + ex) / 2, mz = (cz + ez) / 2;
            float wx = Math.max(0.1f, Math.abs(ex - cx)), wz = Math.max(0.1f, Math.abs(ez - cz));
            float flick = pick.invert && into % 6 < 3 ? 0.25f : 0;
            Glitch.pose(f, edges[0]).at(mx, flick, cz).scale(wx, 1, 1);
            Glitch.pose(f, edges[1]).at(mx, flick, ez).scale(wx, 1, 1);
            Glitch.pose(f, edges[2]).at(cx, flick, mz).rotY(Math.PI / 2).scale(wz, 1, 1);
            Glitch.pose(f, edges[3]).at(ex, flick, mz).rotY(Math.PI / 2).scale(wz, 1, 1);
        }
        if (into == 1) {
            f.sound("block.note_block.hat", cx, 1, cz, 2f, 0.6f);
            if (pick.invert) {
                f.notice("INVERT SELECTION", Glitch.RED);
                f.sound("block.respawn_anchor.deplete", pick.x, 1, pick.z, 2f, 1.4f);
            }
        }
        if (pick.invert && !done && t % 5 == 0) {
            f.dust(Glitch.GREEN, pick.x, 0.4f, pick.z, 12, pick.halfX * 0.5f, 1.4f);
        }
        if (t >= pick.strike && t < pick.strike + 5) {
            float h = 0.5f - (t - pick.strike) * 0.09f;
            if (!pick.invert) {
                Glitch.pose(f, fill).at(pick.x, h / 2, pick.z).scale(2 * pick.halfX, h, 2 * pick.halfZ);
            } else {
                float w = YARD + 0.5f;
                slab(f, outer[0], -w, pick.x - pick.halfX, -w, w, h);
                slab(f, outer[1], pick.x + pick.halfX, w, -w, w, h);
                slab(f, outer[2], pick.x - pick.halfX, pick.x + pick.halfX, -w, pick.z - pick.halfZ, h);
                slab(f, outer[3], pick.x - pick.halfX, pick.x + pick.halfX, pick.z + pick.halfZ, w, h);
            }
        }
        if (t == pick.strike) {
            f.sound("entity.enderman.teleport", pick.x, 1, pick.z, 2f, 0.5f);
            f.sound("block.glass.break", pick.x, 1, pick.z, 2f, 0.5f);
            Glitch.burst(f, pick.x, 0.6f, pick.z, pick.halfX * 0.7f);
        }
    }

    private void slab(Frame f, Bone bone, float x1, float x2, float z1, float z2, float h) {
        if (x2 - x1 < 0.05f || z2 - z1 < 0.05f) return;
        Glitch.pose(f, bone).at((x1 + x2) / 2, h / 2, (z1 + z2) / 2).scale(x2 - x1, h, z2 - z1);
    }
}
