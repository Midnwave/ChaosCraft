package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * An eye on a stalk keeps hopping round to get into your view. Keep your back to it, and side-step the
 * beam it lays along the floor through you.
 */
public class ShyEye extends Quick {
    private static final float AWAY = 7, REACH = 17;

    private int hops, open;
    private float width;
    private float[] bearing;
    private final float[][] beamTo = new float[16][];
    private Bone eye, stalk, upper, lower, shadow, ray;

    @Override
    protected void build() {
        hops = Math.round(stage.option("hops"));
        open = Math.max(30, ticks(stage.option("open-ticks")));
        width = stage.option("beam-width") * stage.size();
        bearing = new float[hops];
        // It starts in front of you
        for (int i = 1; i < hops; i++) {
            float jump = 1.8f + stage.random.nextFloat() * 1.3f;
            bearing[i] = bearing[i - 1] + (stage.random.nextBoolean() ? jump : -jump);
        }
        for (int i = 0; i < hops; i++) {
            float[] at = off(0, 0, bearing[i], AWAY);
            plan(opens(i), open, new Hit.Stare(at[0], at[1], 0, 0, 10));
        }
        eye = bone();
        eyeball(eye, "magenta_concrete", 1.1f * stage.size());
        stalk = make(box("purpur_pillar", 0, 1.0f, -0.3f, 0.45f, 2.0f, 0.45f),
                box("sculk", 0.25f, 0.5f, -0.2f, 0.3f, 1.0f, 0.3f).rotZ(0.4),
                box("sculk", -0.25f, 0.5f, -0.4f, 0.3f, 1.0f, 0.3f).rotZ(-0.4));
        float r = 1.1f * stage.size();
        upper = make(box("purpur_block", 0, r * 0.55f, r * 1.2f, r * 2.3f, r * 1.1f, 0.2f));
        lower = make(box("purpur_block", 0, -r * 0.55f, r * 1.2f, r * 2.3f, r * 1.1f, 0.2f));
        shadow = make(box("red_stained_glass", 0, 0.05f, REACH / 2, 1, 0.05f, REACH));
        ray = make(box("magenta_stained_glass", 0, 1.1f, REACH / 2, 1, 0.9f, REACH),
                box("white_concrete", 0, 1.1f, REACH / 2, 0.3f, 0.3f, REACH));
        yard(Fence.circle(0, 0, 6));
    }

    private int period() {
        return open + 12;
    }

    private int opens(int i) {
        return stage.warn() + i * period();
    }

    @Override
    public int duration() {
        return opens(hops - 1) + open + 16;
    }

    @Override
    protected void paint(int t, Frame f) {
        int i = Math.max(0, Math.min(hops - 1, (t - stage.warn() + 12) / period()));
        int into = t - opens(i);
        float[] at = off(0, 0, bearing[i], AWAY);
        float rise = smooth(t / 14f);
        float face = towards(at[0], at[1], 0, 0);
        float y = 2.8f - 6 * (1 - rise);
        boolean awake = into >= 0 && into < open;
        float part = awake ? smooth((into + 3) / 4f) : 0;
        float r = 1.1f * stage.size();
        pose(f, stalk).at(at[0], y - 2.8f, at[1]).rotY(face);
        pose(f, eye).at(at[0], y, at[1]).rotY(face);
        pose(f, upper).at(at[0], y + part * r * 1.1f, at[1]).rotY(face).scale(1, 1 - part * 0.75f, 1);
        pose(f, lower).at(at[0], y - part * r * 1.1f, at[1]).rotY(face).scale(1, 1 - part * 0.75f, 1);
        if (into == -12) {
            f.sound("entity.enderman.teleport", at[0], 3, at[1], 2.5f, 0.6f);
            f.particle("REVERSE_PORTAL", at[0], 2.8f, at[1], 40, 1);
        }
        if (into == 0) f.sound("entity.enderman.stare", at[0], 3, at[1], 2.5f, 1.3f);
        if (awake && t % 5 == 0) f.dust(0xFF20D0, at[0], y + 1.6f, at[1], 6, 0.4f, 1.6f);

        int lock = opens(i) + 2, hit = opens(i) + Math.min(notice() + 2, open - 6);
        if (t == lock) {
            float way = towards(at[0], at[1], px(), pz());
            float[] end = off(at[0], at[1], way, REACH);
            beamTo[i] = new float[]{way, at[0], at[1]};
            plan(hit, 4, new Hit.Lane(at[0], at[1], end[0], end[1], width, 0, FULL));
        }
        f.bone(shadow).hide();
        f.bone(ray).hide();
        if (beamTo[i] != null && t >= lock && t < hit) {
            pose(f, shadow).at(beamTo[i][1], 0, beamTo[i][2]).rotY(beamTo[i][0])
                    .scale(width * (t % 4 < 2 ? 1 : 0.7f), 1, 1);
        }
        if (beamTo[i] != null && t >= hit && t < hit + 5) {
            pose(f, ray).at(beamTo[i][1], 0, beamTo[i][2]).rotY(beamTo[i][0]).scale(width, 1, 1);
            if (t == hit) {
                f.sound("entity.warden.sonic_boom", at[0], 2, at[1], 1.5f, 1.4f);
                for (float far = 2; far < REACH; far += 2) {
                    float[] p = off(beamTo[i][1], beamTo[i][2], beamTo[i][0], far);
                    f.particle("ELECTRIC_SPARK", p[0], 1.1f, p[1], 4, 0.3f);
                }
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
