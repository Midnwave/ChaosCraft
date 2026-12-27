package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * A dying core pulses radiation from the middle while dead slabs orbit it. Walk in the shadow of a
 * slab. Each time the core stutters, one slab drops out of existence and they may turn back.
 */
public class OrbitalShade extends DodgeScript {
    private static final float HUB = 8;
    private static final float ORBIT = 4;
    private static final int SLABS = 4;

    private final Bone[] slabs = new Bone[SLABS];
    private Bone core, iris, border;
    private int cycles, shine, stutter, pulse;
    private float[] turned;
    /** Which slab is missing in each cycle. */
    private int[] gone;

    @Override
    protected void build() {
        cycles = Math.round(stage.option("cycles"));
        shine = Math.round(stage.option("shine-ticks"));
        pulse = Math.round(stage.option("pulse-ticks"));
        stutter = Math.max(44, ticks(48));
        float omega = 0.016f * stage.speed();
        float way = stage.random.nextBoolean() ? 1 : -1;
        turned = new float[duration() + 8];
        gone = new int[cycles];
        double mine = Math.atan2(stage.target.pos.x, stage.target.pos.z - HUB);
        float a = (float) mine - way * 0.9f;
        for (int t = 0; t < turned.length; t++) {
            int since = t - stage.warn();
            if (since > 0 && since % (shine + stutter) == shine + 4 && stage.random.nextFloat() < 0.4f) way = -way;
            turned[t] = a;
            if (since > -20) a += way * omega;
        }
        for (int c = 0; c < cycles; c++) {
            int not = c == 0 ? -1 : gone[c - 1];
            do gone[c] = 1 + stage.random.nextInt(SLABS - 1);
            while (gone[c] == not);
        }
        float width = 2.7f * stage.size();
        for (int i = 0; i < SLABS; i++) {
            Bone b = bone();
            for (int y = 0; y < 3; y++) {
                for (int x = -1; x <= 1; x++) {
                    b.add(Glitch.box((x + y) % 2 == 0 ? "obsidian" : "reinforced_deepslate", x * width / 3,
                            0.55f + y * 1.05f, 0, width / 3, 1.05f, 0.6f));
                }
            }
            b.add(Glitch.box("crying_obsidian", 0, 3.35f, 0, width + 0.2f, 0.25f, 0.75f));
            slabs[i] = b;
        }
        core = bone();
        for (Part part : Shapes.sphere("crying_obsidian", 1.2f, 34)) core.add(part.ghost());
        core.add(Glitch.box("sea_lantern", 0, 0, 0, 1.1f, 1.1f, 1.1f).rotY(0.7).rotX(0.6));
        iris = bone();
        Glitch.hoop(iris, "magenta_concrete", 1.9f, 20, 0.22f, 0);
        border = bone();
        Glitch.border(border, fence(0));
        boundary(border);
    }

    private int ticks(float n) {
        return Math.max(1, Math.round(n / stage.speed()));
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone slab : slabs) {
            if (slab == bone) return true;
        }
        return false;
    }

    @Override
    public Fence fence(int t) {
        return Fence.ring(0, HUB, 5.5f, 12);
    }

    @Override
    public int duration() {
        return stage.warn() + cycles * (shine + stutter) + 10;
    }

    private float angle(int slab, int t) {
        return turned[Math.max(0, Math.min(turned.length - 1, t))] + (float) (2 * Math.PI * slab / SLABS);
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        int since = t - warn;
        int c = since < 0 ? 0 : Math.min(cycles - 1, since / (shine + stutter));
        int into = since < 0 ? since : since - c * (shine + stutter);
        boolean shining = since >= 0 && since / (shine + stutter) < cycles && into < shine;
        float rise = smooth(t / 18f);
        Glitch.pose(f, border).at(0, -1.6f * (1 - rise), HUB);
        for (int i = 0; i < SLABS; i++) {
            float a = angle(i, t);
            Frame.State slab = Glitch.pose(f, slabs[i]).at(sin(a) * ORBIT, -3.6f * (1 - rise), HUB + cos(a) * ORBIT).rotY(a);
            // Missing from the stutter before its cycle until the stutter after it
            boolean missing = i == gone[c] && !(since < shine);
            boolean leaving = !shining && since >= 0 && c + 1 < cycles && i == gone[c + 1] && into >= shine;
            if (c == 0 && since >= 0 && into < shine) missing = false;
            if (missing) slab.hide();
            else if (leaving) {
                if (into > shine + 22 || t % 4 < 2) slab.hide();
                if (into == shine + 1) f.sound("block.glass.break", sin(a) * ORBIT, 2, HUB + cos(a) * ORBIT, 3f, 0.5f);
                if (t % 5 == 0) f.particle("REVERSE_PORTAL", sin(a) * ORBIT, 1.5f, HUB + cos(a) * ORBIT, 16, 0.9f);
            }
        }
        boolean charging = shining && (t % pulse) >= pulse - 3;
        Glitch.pose(f, core).at(0, 1.5f * rise - 2 * (1 - rise), HUB).rotY(t * 0.05).scale(charging ? 1.15f : shining ? 1 : 0.75f);
        Glitch.pose(f, iris).at(0, 1.5f, HUB).rotY(t * 0.1).rotX(shining ? 0.25 * sin(t * 0.1) : 1.2)
                .scale(shining ? 1 + 0.06f * sin(t * 0.9) : 0.7f);
        if (t == 2) f.sound("block.beacon.activate", 0, 2, HUB, 3f, 0.5f);
        if (since >= 0 && into == 0) f.sound("entity.warden.sonic_charge", 0, 2, HUB, 3f, 0.7f);
        if (since >= 0 && into == shine) {
            f.sound("block.beacon.deactivate", 0, 2, HUB, 3f, 1.6f);
            f.notice("THE CORE STUTTERS", Glitch.CYAN);
        }
        if (since < 0 && t % 4 == 0) f.warn(new Hit.Circle(0, HUB, 12, 0, 1), Glitch.RED);
        if (shining && into > 2 && t % pulse == 0) {
            f.hit(new Hit.Gaze(new Vector3f(0, 1.4f, HUB), 0, HUB, 13));
            f.particle("SONIC_BOOM", 0, 1.5f, HUB, 1, 0);
            f.sound("block.conduit.attack.target", 0, 1.5f, HUB, 2f, 1.4f);
            for (int i = 0; i < 36; i++) {
                double a = Math.PI * 2 * i / 36;
                f.dust(Glitch.MAGENTA, sin(a) * 6, 1.2f, HUB + cos(a) * 6, 1, 0.1f, 1.6f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int since = t - stage.warn();
        int c = since < 0 ? 0 : Math.min(cycles - 1, since / (shine + stutter));
        int into = since < 0 ? since : since - c * (shine + stutter);
        boolean between = since >= 0 && into >= shine;
        int next = between ? Math.min(cycles - 1, c + 1) : c;
        int missing = next == 0 ? -1 : gone[next];
        double mine = Math.atan2(me.pos.x, me.pos.z - HUB);
        float best = 0;
        float bestAway = 100;
        for (int i = 0; i < SLABS; i++) {
            if (i == missing) continue;
            float a = angle(i, t + (between ? stutter - (into - shine) : 3));
            float away = wrap(a - mine);
            if (Math.abs(away) < bestAway) {
                bestAway = Math.abs(away);
                best = away;
            }
        }
        float r = Math.max(6.4f, Math.min(8.5f, me.distanceXZ(0, HUB)));
        double to = mine + Math.max(-0.35f, Math.min(0.35f, best));
        return Coach.run(sin(to) * r, HUB + cos(to) * r, "Stay in a slab's shadow");
    }
}
