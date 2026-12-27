package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A moon with a face hangs before you and weeps. Its tears flood long rivers across the floor, and now
 * and then it opens its eyes: look into them and it takes you. Step out of the rivers with your back to it.
 */
final class WeepingMoon extends ZoneScript {
    private static final float MX = 0, MZ = 13, YARD = 8;
    private static final float HIGH = 7;
    private static final int FLOOD = 6;

    private Bone face, mouth;
    private final Bone[] lids = new Bone[2];
    private final Bone[] irises = new Bone[2];
    private Bone[][] rivers;
    private final Bone[] tears = new Bone[2];
    private int count, gap;
    private float[] angle;
    private int[] side;
    private boolean[] aimed;

    @Override
    protected void build() {
        count = Math.round(stage.option("tears"));
        gap = Math.max(20, Math.round(stage.option("gap-ticks") / stage.speed()));
        angle = new float[count];
        side = new int[count];
        aimed = new boolean[count];
        for (int i = 0; i < count; i++) side[i] = stage.random.nextBoolean() ? 1 : -1;

        face = bone();
        Lunar.moon(face, "calcite", "light_gray_concrete", 3f, 44);
        for (int k = -1; k <= 1; k += 2) {
            face.add(Lunar.box("black_concrete", k * 1.1f, 0.6f, -2.85f, 1.3f, 0.95f, 0.3f));
            face.add(Lunar.box("blue_concrete", k * 1.1f, -0.4f, -3f, 0.22f, 1.3f, 0.2f));
            face.add(Lunar.box("light_blue_stained_glass", k * 1.25f, -1.5f, -2.8f, 0.3f, 1.1f, 0.3f));
        }
        mouth = bone();
        for (int i = -3; i <= 3; i++) {
            float droop = i * i * 0.07f;
            mouth.add(Lunar.box("black_concrete", i * 0.34f, -1.35f - droop, -2.75f + Math.abs(i) * 0.06f, 0.36f, 0.4f, 0.3f));
        }
        for (int k = 0; k < 2; k++) {
            irises[k] = bone();
            irises[k].add(Lunar.box("sea_lantern", 0, 0, 0, 0.55f, 0.55f, 0.2f));
            irises[k].add(Lunar.box("redstone_block", 0, 0, -0.12f, 0.24f, 0.24f, 0.1f));
            lids[k] = bone();
            lids[k].add(Lunar.box("calcite", 0, -0.5f, 0, 1.42f, 1.05f, 0.24f));
            lids[k].add(Lunar.box("light_gray_concrete", 0, -1.04f, -0.05f, 1.42f, 0.14f, 0.3f));
        }
        rivers = new Bone[2][22];
        for (int r = 0; r < 2; r++) {
            for (int i = 0; i < 22; i++) {
                rivers[r][i] = bone();
                rivers[r][i].add(Lunar.box("blue_stained_glass", 0, 0.1f, 0, 1.6f * stage.size(), 0.2f, 1.05f));
                rivers[r][i].add(Lunar.box("light_blue_stained_glass", (i % 3 - 1) * 0.4f, 0.55f, 0, 0.45f, 0.9f, 0.45f).rotY(i));
            }
            tears[r] = bone();
            Lunar.orb(tears[r], "blue_ice", 0.55f, 0, 0, 0);
            tears[r].add(Lunar.box("light_blue_stained_glass", 0, 0.7f, 0, 0.45f, 0.8f, 0.45f).rotY(0.8));
            tears[r].add(Lunar.box("light_blue_stained_glass", 0, 1.3f, 0, 0.22f, 0.6f, 0.22f));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int strikes(int i) {
        return i * gap + stage.warn();
    }

    @Override
    public int duration() {
        return strikes(count - 1) + 30;
    }

    /** Every second tear comes with the eyes open. */
    private boolean open(int t) {
        for (int i = 1; i < count; i += 2) {
            if (t >= strikes(i) - 16 && t <= strikes(i) + 12) return true;
        }
        return false;
    }

    /** Two rivers from under the moon: one through where you stood, one beside it. */
    private float[] river(int i, int which) {
        float a = angle[i] + (which == 0 ? 0 : side[i] * 0.34f);
        float fx = MX, fz = MZ - 2;
        return new float[]{fx, fz, fx + sin(a) * 22, fz + cos(a) * 22};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            if (!aimed[i] || t < strikes(i) || t >= strikes(i) + FLOOD) continue;
            for (int which = 0; which < 2; which++) {
                float[] r = river(i, which);
                hits.add(new Hit.Lane(r[0], r[1], r[2], r[3], 1.6f * stage.size(), 0, 2.4f));
            }
        }
        if (open(t)) hits.add(new Hit.Stare(MX, MZ, 0, 0, 40));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int i = 0; i < count; i++) {
            if (t == i * gap && !aimed[i]) {
                angle[i] = Lunar.heading(stage.target.pos.x - MX, stage.target.pos.z - (MZ - 2));
                aimed[i] = true;
                replan();
                f.sound("entity.ghast.scream", MX, HIGH, MZ, 1.6f, 0.5f);
            }
        }
        float rise = smooth(t / Math.max(10f, stage.warn() - 4f));
        float y = HIGH * rise + 0.25f * sin(t * 0.07);
        boolean open = open(t);
        // The lids lift for a moment before the eyes can hurt
        float lift = 0;
        for (int i = 1; i < count; i += 2) {
            int from = strikes(i) - 16;
            lift = Math.max(lift, Math.min(smooth((t - from + 12) / 12f), 1 - smooth((t - strikes(i) - 12) / 6f)));
        }
        f.bone(face).at(MX, y, MZ);
        f.bone(mouth).at(MX, y - (open ? 0.2f : 0), MZ).scale(1, 1 + lift * 0.9f, 1);
        for (int k = 0; k < 2; k++) {
            float x = MX + (k * 2 - 1) * 1.1f;
            f.bone(irises[k]).at(x, y + 0.6f, MZ - 3.02f).scale(lift > 0.3f ? 1 + 0.15f * sin(t * 0.9) : 0.2f);
            f.bone(lids[k]).at(x, y + 1.12f, MZ - 3.2f).scale(1, Math.max(0.08f, 1 - lift), 1);
        }
        if (open && t % 4 == 0) {
            f.dust(Lunar.BLOOD, MX, y + 0.6f, MZ - 4, 6, 1.2f, 2f);
        }
        for (int i = 1; i < count; i += 2) {
            if (t == strikes(i) - 28) {
                f.notice("Its eyes are opening. Look away!", Lunar.BLOOD);
                f.sound("entity.warden.heartbeat", MX, HIGH, MZ, 3f, 0.6f);
            }
            if (t == strikes(i) - 16) f.sound("entity.elder_guardian.curse", 0, 2, 0, 0.7f, 1.4f);
        }

        int now = -1;
        for (int i = 0; i < count; i++) {
            if (aimed[i] && t >= i * gap && t < strikes(i) + FLOOD) {
                now = i;
                break;
            }
        }
        for (int which = 0; which < 2; which++) {
            Frame.State tear = f.bone(tears[which]);
            float[] r = now < 0 ? null : river(now, which);
            boolean flooding = now >= 0 && t >= strikes(now);
            if (r == null || flooding) {
                tear.hide();
            } else {
                // A drop swells under an eye and falls where the river will start
                float fall = smooth((t - strikes(now) + 10) / 10f);
                float x = MX + (which * 2 - 1) * 1.1f;
                tear.at(x, (y - 0.4f) * (1 - fall) + 0.4f, MZ - 3).scale(0.4f + 0.8f * smooth((t - now * gap) / 20f));
            }
            for (int k = 0; k < 22; k++) {
                Frame.State piece = f.bone(rivers[which][k]);
                if (!flooding) {
                    piece.hide();
                    continue;
                }
                float along = k + 0.5f;
                float dx = (r[2] - r[0]) / 22, dz = (r[3] - r[1]) / 22;
                float surge = smooth((t - strikes(now) - k * 0.12f + 2) / 2f);
                piece.at(r[0] + dx * along, 0, r[1] + dz * along).rotY(Lunar.heading(dx, dz)).scale(1, Math.max(0.05f, surge), 1);
            }
            if (flooding && t == strikes(now)) {
                for (int k = 2; k < 22; k += 2) {
                    float u = k / 22f;
                    f.particle("SPLASH", lerp(r[0], r[2], u), 0.4f, lerp(r[1], r[3], u), 20, 0.7f);
                }
                Lunar.frost(f, lerp(r[0], r[2], 0.5f), 0.5f, lerp(r[1], r[3], 0.5f), 2.5f);
                f.sound("entity.generic.explode", lerp(r[0], r[2], 0.5f), 0.5f, lerp(r[1], r[3], 0.5f), 1f, 1.6f);
            }
        }
    }

    @Override
    protected int warningColour() {
        return Lunar.TIDE;
    }
}
