package com.blockforge.chaoscraft.modes.doom.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomShow;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * The arena is a volcano's mouth with a heart above it. On every beat three of its four circles erupt
 * and one stays cold; find it. Some beats also send a low wave out from the middle to jump.
 */
public class CalderaPulse extends DoomShow {
    private static final float WIDE = 2.8f;

    private Bone heart;
    private Bone[] marks, flames;
    private int[] cold;

    @Override
    protected void build() {
        cold = new int[Math.round(stage.option("beats"))];
        int last = 0;
        for (int k = 0; k < cold.length; k++) {
            int next = (last + 1 + stage.random.nextInt(3)) % 4;
            cold[k] = next;
            last = next;
        }
        heart = bone();
        ball(heart, "red_nether_bricks", 1.3f, -0.9f, 0.6f, 0);
        ball(heart, "nether_wart_block", 1.3f, 0.9f, 0.6f, 0);
        heart.add(block("red_nether_bricks", 0, -0.55f, 0, 2.2f, 2.2f, 1.7f).rotZ(PI / 4));
        heart.add(block("polished_basalt", -0.6f, 2.4f, 0, 0.5f, 1.8f, 0.5f).rotZ(0.4));
        heart.add(block("polished_basalt", 0.8f, 2.3f, 0, 0.4f, 1.6f, 0.4f).rotZ(-0.5));
        heart.add(block("shroomlight", 0, 0.2f, -1.2f, 0.4f, 1.4f, 0.2f).rotZ(0.5));
        marks = new Bone[4];
        flames = new Bone[4];
        for (int b = 0; b < 4; b++) {
            marks[b] = bone();
            flames[b] = bone();
            if (b == 0) {
                add(marks[b], Shapes.disc("magma_block", 2.5f, 0.06f, 0.05f, 4));
                for (int i = 0; i < 6; i++) {
                    double a = TAU * i / 6;
                    flames[b].add(block("orange_stained_glass", sin(a) * 1.5f, 1.1f, cos(a) * 1.5f, 0.5f, 2.2f, 0.5f));
                }
                continue;
            }
            float mid = b * WIDE + 0.1f * b;
            int n = 10 + b * 6;
            band(marks[b], "magma_block", mid, n, WIDE - 0.6f, 0.06f, 0.05f);
            for (int i = 0; i < n; i++) {
                double a = TAU * i / n;
                flames[b].add(block(i % 2 == 0 ? "orange_stained_glass" : "red_stained_glass", sin(a) * mid,
                        0.7f + (i % 3) * 0.25f, cos(a) * mid, 0.6f, 1.4f + (i % 3) * 0.5f, 0.6f).rotY(a));
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 11.5f);
    }

    private int beat() {
        return ticks(stage.option("beat-ticks"));
    }

    private int erupt(int k) {
        return stage.warn() + 40 + k * beat();
    }

    @Override
    public int duration() {
        return erupt(cold.length - 1) + 30;
    }

    private boolean waved(int k) {
        return k % Math.round(stage.option("wave-every")) == 1;
    }

    private int waveStart(int k) {
        return erupt(k) + 9;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int k = 0; k < cold.length; k++) {
            if (t >= erupt(k) && t < erupt(k) + 4) {
                for (int b = 0; b < 4; b++) {
                    if (b == cold[k]) continue;
                    if (b == 0) hits.add(new Hit.Circle(0, 0, 2.4f, 0, 3));
                    else hits.add(new Hit.Ring(0, 0, b * WIDE + 0.1f * b, b == 3 ? WIDE : WIDE - 0.5f, 0, 3));
                }
            }
            int since = t - waveStart(k);
            if (waved(k) && since >= 0 && since * 0.36f * stage.speed() <= 12) {
                hits.add(new Hit.Ring(0, 0, since * 0.36f * stage.speed(), 0.55f * stage.size(), 0, 0.7f));
            }
        }
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int k = 0; k < cold.length; k++) {
            if (t >= erupt(k) + 4) continue;
            // The safe stretch of each circle, measured out from the middle
            float from = new float[]{0, 2.9f, 4.6f, 7.6f}[cold[k]];
            float to = new float[]{1.1f, 4.0f, 6.7f, 10.5f}[cold[k]];
            float far = me.distanceXZ(0, 0);
            float r = Math.max(from, Math.min(to, far));
            float x = far < 0.1f ? 0 : me.pos.x / far * r, z = far < 0.1f ? r : me.pos.z / far * r;
            return DoomParts.weave(t, me, Coach.run(x, z, "Into the cold circle"), this::at, leash(t));
        }
        return super.coach(t, me);
    }

    @Override
    protected void draw(int t, Frame f) {
        int next = -1, burning = -1;
        for (int k = 0; k < cold.length; k++) {
            if (next < 0 && t < erupt(k)) next = k;
            if (t >= erupt(k) && t < erupt(k) + 9) burning = k;
        }
        float until = next < 0 ? 99 : erupt(next) - t;
        boolean told = until <= Math.min(34, beat() - 8);
        float throb = 1 + 0.18f * (float) Math.max(0, Math.sin(t * PI * 2 / Math.max(8, Math.min(20, until / 2))));
        f.bone(heart).at(0, 8 - 6 * (1 - smooth(t / 30f)), 0).rotY(sin(t * 0.03) * 0.5).scale(throb);
        for (int b = 0; b < 4; b++) {
            boolean warm = told && next >= 0 && b != cold[next];
            boolean up = burning >= 0 && b != cold[burning];
            Frame.State mark = f.bone(marks[b]).at(0, warm && until < 10 && t % 4 < 2 ? 0.05f : 0, 0);
            if (!warm && !up) mark.hide();
            Frame.State flame = f.bone(flames[b]).at(0, 0, 0);
            if (!up) flame.hide();
            else flame.scale(1, 1 - (t - erupt(burning)) / 11f, 1);
            if (up && t == erupt(burning)) {
                float mid = b * WIDE + 0.1f * b;
                for (int i = 0; i < 16; i++) {
                    double a = TAU * i / 16;
                    f.particle("FLAME", sin(a) * mid, 1, cos(a) * mid, 4, 0.7f);
                    if (i % 2 == 0) f.particle("LAVA", sin(a) * mid, 0.4f, cos(a) * mid, 3, 0.6f);
                }
            }
        }
        for (int k = 0; k < cold.length; k++) {
            if (t == erupt(k) - Math.min(34, beat() - 8)) f.sound("entity.warden.heartbeat", 0, 5, 0, 4f, 0.6f);
            if (t == erupt(k) - 12) f.sound("entity.warden.heartbeat", 0, 5, 0, 4f, 1.2f);
            if (t == erupt(k)) {
                f.sound("entity.generic.explode", 0, 1, 0, 4f, 0.6f);
                f.sound("item.firecharge.use", 0, 1, 0, 3f, 0.5f);
            }
            int since = t - waveStart(k);
            float radius = since * 0.36f * stage.speed();
            if (waved(k) && since >= 0 && radius <= 12 && t % 2 == 0) {
                halo(f, 0xFFEE55, 0, 0, radius, 0.35f, Math.max(10, Math.round(radius * 5)));
            }
            if (waved(k) && since == 0) f.sound("block.basalt.break", 0, 1, 0, 4f, 0.6f);
        }
        for (int i = 0; i < 8; i++) {
            double a = -t * 0.025 + TAU * i / 8;
            f.prop("vein" + i, "item:fire_charge", sin(a) * 3, 8 + sin(t * 0.12 + i) * 1.2f, cos(a) * 3, 0, 1);
        }
        if (t % 5 == 0) f.particle("ASH", 0, 4, 0, 30, 9);
        if (t % 3 == 0) f.particle("DRIPPING_LAVA", 0, 6.5f, 0, 3, 0.8f);
        if (t == 2) f.notice("Find the cold circle!", 0xFFAA33);
    }
}
