package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The whole stack comes down to head height and stays there. Stay ducked, and creep off the floor as it
 * cracks open under you.
 */
public class StackSmash extends Quick {
    private int smashes, bursts, held;
    private int[] down;
    private float radius;
    /** Each crack: x, z, the tick it was spotted and the tick it goes off. */
    private final List<float[]> cracks = new ArrayList<>();
    private final Map<UUID, float[]> way = new HashMap<>();
    private Bone frame, ceiling;
    private Bone[] mark;

    @Override
    protected void build() {
        smashes = Math.round(stage.option("smashes"));
        bursts = Math.round(stage.option("eruptions"));
        radius = stage.option("burst-radius") * stage.size();
        held = 16 + fuse() + (fuse() + 6) * (bursts - 1);
        down = new int[smashes];
        int at = stage.warn() + 6;
        for (int i = 0; i < smashes; i++) {
            down[i] = at;
            plan(at, held, new Hit.Rect(0, 0, 6, 6, 0, HEAD, ROOF));
            at += held + Math.max(14, ticks(20));
        }
        frame = bone();
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                frame.add(box("polished_blackstone", sx * 5.2f, 3.5f, sz * 5.2f, 0.7f, 7f, 0.7f));
                frame.add(box("iron_block", sx * 5.2f, 7.1f, sz * 5.2f, 1f, 0.3f, 1f));
            }
        }
        ceiling = bone();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                // Stacked frames, each a different colour
                ceiling.add(box((x + z) % 2 == 0 ? "cyan_stained_glass" : "purple_stained_glass",
                        x * 3.2f, 0.25f, z * 3.2f, 3.1f, 0.3f, 3.1f));
                ceiling.add(box("deepslate_tiles", x * 3.2f, 0.55f + (x * x + z) * 0.1f, z * 3.2f, 2.4f, 0.3f, 2.4f));
                for (int k = 0; k < 4; k++) {
                    ceiling.add(box("amethyst_block", x * 3.2f + (k % 2 - 0.5f) * 1.6f, -0.1f, z * 3.2f + (k / 2 - 0.5f) * 1.6f,
                            0.14f, 0.5f, 0.14f).rotY(0.78));
                }
            }
        }
        mark = new Bone[3];
        for (int i = 0; i < 3; i++) {
            mark[i] = bone();
            for (int k = 0; k < 4; k++) {
                mark[i].add(box("magenta_concrete", 0, 0.05f + k * 0.003f, 0, 2, 0.05f, 0.14f).rotY(k * 0.78f + 0.3f));
            }
            mark[i].add(box("shroomlight", 0, 0.08f, 0, 0.4f, 0.1f, 0.4f).rotY(0.78));
        }
        yard(Fence.box(0, 0, 4.5f, 4.5f));
    }

    /** How long from a crack showing to it going off: enough to creep out of it. */
    private int fuse() {
        return Math.max(Math.max(notice(), 36), (int) Math.ceil((radius + 0.65f) / Sim.SNEAK) + 4);
    }

    @Override
    public int duration() {
        return down[smashes - 1] + held + 18;
    }

    @Override
    protected void paint(int t, Frame f) {
        float rise = smooth(t / 14f);
        pose(f, frame).at(0, -8 * (1 - rise), 0);
        float y = 6;
        for (int i = 0; i < smashes; i++) {
            if (t >= down[i] - 10 && t < down[i]) y = lerp(6, 1.95f, smooth((t - down[i] + 10) / 10f));
            if (t >= down[i] && t < down[i] + held) y = 1.95f;
            if (t >= down[i] + held && t < down[i] + held + 10) y = lerp(1.95f, 6, smooth((t - down[i] - held) / 10f));
            if (t == down[i] - 10) {
                f.sound("block.piston.extend", 0, 4, 0, 3f, 0.5f);
                f.notice("DUCK", 0x20E0FF);
            }
            if (t == down[i]) f.sound("block.anvil.land", 0, 2, 0, 1.6f, 0.5f);
            for (int k = 0; k < bursts; k++) {
                // The next crack waits for the last one, so there is always a way out
                int spotted = down[i] + 2 + k * (fuse() + 6);
                if (t == spotted) {
                    cracks.add(new float[]{px(), pz(), spotted, spotted + fuse()});
                    plan(spotted + fuse(), 4, new Hit.Circle(px(), pz(), radius, 0, FULL));
                    f.sound("block.sculk_catalyst.bloom", px(), 0.2f, pz(), 2f, 0.7f);
                }
            }
        }
        pose(f, ceiling).at(0, y + (1 - rise) * 6, 0);
        if (y < 3 && t % 4 == 0) {
            for (int k = 0; k < 6; k++) {
                float a = t * 0.21f + k * 1.05f;
                f.dust(0x20E0FF, sin(a) * 3.5f, 1.65f, cos(a) * 3.5f, 1, 0, 1.2f);
            }
        }
        for (Bone bone : mark) f.bone(bone).hide();
        int n = 0;
        for (float[] crack : cracks) {
            n++;
            if (t >= crack[3] + 5) continue;
            boolean up = t >= crack[3];
            pose(f, mark[n % 3]).at(crack[0], 0, crack[1]).scale(radius, up ? 14 : 1, radius);
            if (t == (int) crack[3]) {
                f.sound("entity.generic.explode", crack[0], 0.5f, crack[1], 1.2f, 1.2f);
                f.particle("EXPLOSION", crack[0], 0.4f, crack[1], 2, 0.3f);
                f.particle("REVERSE_PORTAL", crack[0], 0.6f, crack[1], 25, radius * 0.5f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        boolean duck = duckSoon(t, me, 4);
        Spot clear = (x, z) -> clear(t, me, x, z);
        // Stick to one way out: dithering between two leaves neither
        float[] to = way.get(me.id);
        if (to == null || !clear.is(to[0], to[1])) to = nearest(me, clear, 8);
        way.put(me.id, to);
        boolean move = to != null && dist(to[0], to[1], me.pos.x, me.pos.z) > 0.01f;
        return new Coach(move ? to[0] : null, move ? to[1] : null, false, duck, !duck,
                duck ? move ? "Creep out!" : "Stay down!" : "");
    }

    /** Is a spot out of every crack, and can it be crept to without being caught on the way? */
    private boolean clear(int t, Actor me, float x, float z) {
        if (Math.abs(x) > 4.4f || Math.abs(z) > 4.4f) return false;
        float far = dist(x, z, me.pos.x, me.pos.z);
        for (float[] crack : cracks) {
            if (t >= crack[3] + 4) continue;
            if (dist(x, z, crack[0], crack[1]) < radius + 0.55f) return false;
            for (int k = Math.max(0, (int) crack[3] - t - 1); k < (int) crack[3] - t + 4; k++) {
                float u = far < 1e-3f ? 1 : Math.min(1, (k + 1) * Sim.SNEAK / far);
                if (dist(lerp(me.pos.x, x, u), lerp(me.pos.z, z, u), crack[0], crack[1]) < radius + 0.38f) return false;
            }
        }
        return true;
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
