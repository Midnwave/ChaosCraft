package com.blockforge.chaoscraft.modes.doom.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomShow;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Something huge swims under the floor and hunts by movement. Freeze while its fin goes by, then get
 * off the ground it is about to burst through.
 */
public class LeviathanBelow extends DoomShow {
    private static final float REACH = 11;
    private static final int WARN = 32;

    private Bone fin, spine, head;
    private float[][] passes, breaches;

    @Override
    protected void build() {
        int sweeps = Math.round(stage.option("sweeps"));
        passes = new float[sweeps][];
        breaches = new float[sweeps][];
        fin = bone();
        float[][] tiers = {{0.3f, 3.2f}, {0.9f, 2.4f}, {1.5f, 1.6f}, {2.1f, 0.9f}, {2.6f, 0.4f}};
        for (float[] tier : tiers) {
            fin.add(block("blackstone", 0, tier[0], -tier[0] * 0.45f, 0.32f, 0.62f, tier[1]));
            fin.add(block("magma_block", 0, tier[0], -tier[0] * 0.45f + tier[1] / 2, 0.36f, 0.56f, 0.2f));
        }
        spine = bone();
        for (int i = 1; i <= 7; i++) {
            float size = 1.1f - i * 0.12f;
            spine.add(block("polished_basalt", 0, size * 0.25f, -1.6f - i * 1.1f, size, size * 0.7f, size).rotZ(PI / 4));
            spine.add(block("magma_block", 0, size * 0.55f, -1.6f - i * 1.1f, 0.2f, 0.3f, 0.5f));
        }
        head = bone();
        head.add(block("blackstone", 0, 0, 0, 2.6f, 3.4f, 2.6f));
        for (float side : new float[]{-1, 1}) {
            head.add(block("polished_blackstone", side * 1.0f, 2.6f, 0, 0.8f, 2.6f, 2.4f).rotZ(-side * 0.45));
            for (float z = -0.9f; z <= 1; z += 0.6f) {
                head.add(block("bone_block", side * 0.65f, 2.9f, z, 0.25f, 0.9f, 0.25f).rotZ(side * 0.3));
            }
            head.add(block("shroomlight", side * 1.32f, 0.8f, 0.5f, 0.1f, 0.6f, 0.6f).glow(0xFF4411));
        }
        head.add(block("magma_block", 0, 1.75f, 0, 1.8f, 0.3f, 1.8f));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 10);
    }

    private float speed() {
        return stage.option("fin-speed") * stage.speed();
    }

    private int swim() {
        return (int) Math.ceil(REACH * 2 / speed());
    }

    private int period() {
        return swim() + 10 + WARN + 20;
    }

    private int begin(int i) {
        return stage.warn() + i * period();
    }

    private int burst(int i) {
        return begin(i) + swim() + 10 + WARN;
    }

    @Override
    public int duration() {
        return burst(passes.length - 1) + 24;
    }

    private float hearing() {
        return stage.option("hearing") * Math.min(1.3f, stage.size());
    }

    private float burstSize() {
        return Math.min(4, stage.option("breach-size") * stage.size());
    }

    /** Where the fin is on pass i, {x, z}, or null. */
    private float[] at(int i, int t) {
        float[] p = passes[i];
        float gone = (t - begin(i)) * speed();
        if (p == null || gone < 0 || gone > REACH * 2) return null;
        return new float[]{p[0] + sin(p[2]) * (gone - REACH), p[1] + cos(p[2]) * (gone - REACH)};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < passes.length; i++) {
            float[] now = at(i, t);
            if (now != null) hits.add(new Hit.Motion(now[0], now[1], hearing()));
            if (breaches[i] != null && t >= burst(i) && t < burst(i) + 4) {
                hits.add(new Hit.Circle(breaches[i][0], breaches[i][1], burstSize(), 0, 4));
            }
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return 0x9944FF;
    }

    @Override
    protected void draw(int t, Frame f) {
        Frame.State blade = f.bone(fin).hide();
        Frame.State back = f.bone(spine).hide();
        Frame.State maw = f.bone(head).hide();
        for (int i = 0; i < passes.length; i++) {
            if (t == begin(i)) {
                passes[i] = new float[]{stage.target.pos.x, stage.target.pos.z, stage.random.nextFloat() * TAU};
                replan();
                f.notice("Freeze as it passes!", 0xBB77FF);
                f.sound("entity.warden.heartbeat", passes[i][0], 1, passes[i][1], 4f, 0.5f);
                f.sound("entity.elder_guardian.curse", 0, 1, 0, 1.5f, 0.6f);
            }
            if (t == burst(i) - WARN) {
                breaches[i] = within(stage.target.pos.x, stage.target.pos.z, 0, 0, 9);
                replan();
                f.notice("It is coming up - move!", 0xFF5533);
                f.sound("entity.warden.sonic_charge", breaches[i][0], 1, breaches[i][1], 3f, 0.6f);
            }
            float[] now = at(i, t);
            if (now != null) {
                float a = passes[i][2];
                blade.visible = true;
                blade.at(now[0], sin(t * 0.3) * 0.1f, now[1]).rotY(a);
                back.visible = true;
                back.at(now[0], sin(t * 0.3 + 1) * 0.1f - 0.1f, now[1]).rotY(a + sin(t * 0.25) * 0.1f);
                if (t % 3 == 0) {
                    halo(f, 0x9944FF, now[0], now[1], hearing(), 0.2f, Math.round(hearing() * 10));
                    f.particle("LAVA", now[0] - sin(a), 0.2f, now[1] - cos(a), 6, 0.8f);
                }
                if (t % 9 == 0) f.sound("entity.warden.heartbeat", now[0], 1, now[1], 3f, 0.8f);
            }
            if (breaches[i] == null) continue;
            float x = breaches[i][0], z = breaches[i][1];
            int since = t - burst(i);
            if (since >= -WARN && since < 0 && t % 4 == 0) {
                halo(f, 0xFF3311, x, z, burstSize(), 0.15f, Math.round(burstSize() * 9));
                f.particle("DUST_PLUME", x, 0.2f, z, 10, burstSize() * 0.6f);
            }
            if (since >= 0 && since < 20) {
                float up = since < 5 ? since / 5f : since < 10 ? 1 : 1 - (since - 10) / 10f;
                maw.visible = true;
                maw.at(x, -6 + 7.6f * up, z).rotY(i * 1.3).scale(burstSize() / 2.8f);
                if (since == 0) {
                    f.sound("entity.ravager.roar", x, 2, z, 4f, 0.5f);
                    f.sound("entity.generic.explode", x, 1, z, 3f, 0.6f);
                    f.particle("EXPLOSION", x, 1, z, 10, 1.6f);
                    f.particle("LAVA", x, 0.5f, z, 60, 2f);
                }
            }
        }
        for (int i = 0; i < 6; i++) {
            double a = t * 0.02 + TAU * i / 6;
            float hop = Math.max(0, sin(t * 0.09 + i * 2));
            if (hop > 0.05f) {
                f.prop("spit" + i, "item:fire_charge", sin(a) * 11, hop * 2.5f - 0.2f, cos(a) * 11, 0, 1.3f);
            }
            if (t % 6 == 0) f.particle("LAVA", sin(a) * 11, 0.2f, cos(a) * 11, 2, 0.5f);
        }
        if (t % 4 == 0) f.particle("ASH", 0, 4, 0, 30, 8);
    }
}
