package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A spiral turns under your feet and pulls the eye. Its three arms are walls of violet fire: keep
 * walking round inside the gap between them, and hop the pulse that the centre keeps sending out.
 */
final class HypnosisSpiral extends DreamScript {
    private static final int ARMS = 3, PIECES = 4;
    private static final float INNER = 1.4f;
    private static final float OUTER = 9.6f;
    private static final float TWIST = 0.2f;
    private static final float YARD = 8.5f;

    private final Bone[][] walls = new Bone[ARMS][PIECES];
    private final Bone[][] crests = new Bone[ARMS][PIECES];
    private Bone eye, floor;
    private Bone[] ripple;
    private int first, end, way, every;
    private float turned;

    @Override
    protected void build() {
        first = stage.warn();
        end = first + Math.round(stage.option("active-ticks"));
        way = stage.random.nextBoolean() ? 1 : -1;
        turned = roll(0, TAU);
        every = Math.max(36, ticks(stage.option("pulse-ticks")));
        for (int arm = 0; arm < ARMS; arm++) {
            for (int i = 0; i < PIECES; i++) {
                walls[arm][i] = bar("purple_stained_glass", 0.55f, 2.6f);
                crests[arm][i] = bar("amethyst_block", 0.35f, 0.25f);
            }
        }
        floor = bone();
        for (int arm = 0; arm < ARMS; arm++) {
            for (int i = 0; i < 22; i++) {
                float r = INNER + i * 0.38f;
                double a = TAU * (arm + 0.5) / ARMS + way * r * TWIST;
                floor.add(Dream.part(i % 2 == 0 ? "magenta_concrete" : "black_concrete",
                        sin(a) * r, 0.03f, cos(a) * r, 0.5f, 0.05f, 0.5f).rotY(a));
            }
        }
        eye = bone();
        Dream.eyeball(eye, 0.9f, "purple_concrete");
        ripple = wave(32, "magenta_stained_glass", "purpur_block", 0.4f, 0.5f);
        hold(Fence.circle(0, 0, YARD));
    }

    @Override
    public int duration() {
        return end + 14;
    }

    private float spin(int t) {
        return turned + way * 0.022f * Math.min(1.5f, stage.speed()) * t;
    }

    private float[] point(int arm, int i, int t) {
        float r = INNER + (OUTER - INNER) * i / PIECES;
        return polar(spin(t) + TAU * arm / ARMS + way * r * TWIST, r);
    }

    private float pulse(int t) {
        if (t < first + 16 || t >= end) return -1;
        return ((t - first - 16) % every) * 0.36f * stage.speed();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(ARMS * PIECES + 1);
        if (t >= end) return hits;
        for (int arm = 0; arm < ARMS; arm++) {
            for (int i = 0; i < PIECES; i++) {
                float[] a = point(arm, i, t), b = point(arm, i + 1, t);
                hits.add(new Hit.Lane(a[0], a[1], b[0], b[1], 0.6f, 0, 2.6f));
            }
        }
        float radius = pulse(t);
        hits.add(radius >= 0 && radius < OUTER + 1 ? new Hit.Ring(0, 0, radius, 0.45f, 0, 0.55f)
                : new Hit.Ring(0, -1000, 0, 0, 0, 0));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / (float) Math.max(12, first));
        float gone = t < end ? 0 : smooth((t - end) / 12f);
        float up = rise * (1 - gone);
        for (int arm = 0; arm < ARMS; arm++) {
            for (int i = 0; i < PIECES; i++) {
                float[] a = point(arm, i, t), b = point(arm, i + 1, t);
                float ripples = 1 + 0.06f * sin(t * 0.4 + i);
                span(f, walls[arm][i], a[0], a[1], b[0], b[1], 1.3f * up - 0.1f).scale(1, Math.max(0.05f, up) * ripples, 1);
                span(f, crests[arm][i], a[0], a[1], b[0], b[1], 2.65f * up * ripples);
            }
        }
        put(f, floor, 0, -0.2f * (1 - rise), 0).rotY(spin(t));
        put(f, eye, 0, 4.2f * rise, 0)
                .rotY(Math.atan2(-stage.target.pos.x, -stage.target.pos.z)).rotZ(sin(t * 0.1) * 0.3f);
        float radius = pulse(t);
        if (radius >= 0 && radius < OUTER + 1) {
            arc(f, ripple, 0, 0, radius, 0, TAU, 0.28f);
        } else {
            hide(f, ripple);
        }
        if (radius == 0) f.sound("block.conduit.attack.target", 0, 3, 0, 3, 0.5f);
        if (t % 40 == 0 && t < end) f.sound("block.portal.ambient", 0, 2, 0, 2, 0.8f);
        if (t >= first && t < end && t % 4 == 0) {
            float[] at = point(t / 4 % ARMS, 1 + t / 8 % PIECES, t);
            f.particle("WITCH", at[0], 1.5f, at[1], 8, 0.4f);
        }
        if (t == 4) f.notice("Walk with the spiral, and hop its pulse", 0xC77DFF);
    }

    @Override
    public Coach coach(int t, Actor me) {
        return steer(t, me, "Walk with the spiral");
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
