package com.blockforge.chaoscraft.modes.bluemoon.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The night opens its eyes, always where you happen to be looking. Look anywhere else, while its shadow
 * reaches along the floor for your feet.
 */
final class ThousandEyes extends ZoneScript {
    private static final float FAR = 13.5f, YARD = 9f;

    private final List<float[]> open = new ArrayList<>();
    private final List<float[]> lanes = new ArrayList<>();
    private final Bone[] balls = new Bone[4];
    private final Bone[] uppers = new Bone[4];
    private final Bone[] lowers = new Bone[4];
    private final Bone[] shadows = new Bone[3];
    private Bone stems;
    private int total, hold, pause, made, grasp;

    @Override
    protected void build() {
        total = Math.round(stage.option("eyes"));
        hold = Math.max(14, Math.round(stage.option("open-ticks") / stage.speed()));
        pause = 22;
        for (int i = 0; i < balls.length; i++) {
            balls[i] = bone();
            balls[i].add(box("white_concrete", 0, 0, 0, 3.2f, 2f, 0.6f));
            balls[i].add(box("white_concrete", 0, 0, 0.1f, 2.4f, 2.6f, 0.5f));
            balls[i].add(box("purple_concrete", 0, 0, -0.4f, 1.4f, 1.4f, 0.2f).rotZ(PI / 4));
            balls[i].add(box("crying_obsidian", 0, 0, -0.42f, 1.3f, 1.3f, 0.2f));
            balls[i].add(box("black_concrete", 0, 0, -0.55f, 0.35f, 1.2f, 0.2f));
            balls[i].add(box("sea_lantern", -0.35f, 0.4f, -0.58f, 0.22f, 0.22f, 0.1f));
            uppers[i] = bone();
            uppers[i].add(box("black_concrete", 0, 0.7f, -0.7f, 3.5f, 1.4f, 0.2f));
            uppers[i].add(box("purple_concrete", 0, 1.5f, -0.6f, 3.1f, 0.3f, 0.3f));
            lowers[i] = bone();
            lowers[i].add(box("black_concrete", 0, -0.7f, -0.71f, 3.5f, 1.4f, 0.2f));
            lowers[i].add(box("purple_concrete", 0, -1.5f, -0.6f, 3.1f, 0.3f, 0.3f));
        }
        for (int i = 0; i < shadows.length; i++) {
            shadows[i] = bone();
            shadows[i].add(box("black_concrete", 0, 0.05f, 0, 0.7f, 0.08f, 11f));
            for (int k = -4; k <= 4; k += 2) {
                shadows[i].add(box("sculk", 0.45f, 0.1f, k * 1.15f, 0.7f, 0.1f, 0.25f).rotY(0.7));
                shadows[i].add(box("sculk", -0.45f, 0.1f, k * 1.15f + 1, 0.7f, 0.1f, 0.25f).rotY(-0.7));
            }
        }
        stems = bone();
        for (int i = 0; i < 16; i++) {
            float a = TAU * i / 16, x = sin(a) * 15, z = cos(a) * 15, high = 3 + i % 4;
            stems.add(box("sculk", x, high / 2, z, 0.6f, high, 0.6f).rotY(a));
            stems.add(box("sea_lantern", x * 0.98f, high + 0.2f, z * 0.98f, 0.35f, 0.25f, 0.35f).rotY(a));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int openAt(int i) {
        return stage.warn() + 36 + i * (hold + pause);
    }

    @Override
    public int duration() {
        return openAt(total) + 30;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] eye : open) {
            if (t >= eye[0] && t < eye[0] + hold) hits.add(new Hit.Stare(eye[1], eye[2], 0, 0, 14));
        }
        for (float[] lane : lanes) {
            if (t >= lane[0] && t < lane[0] + 3) {
                hits.add(new Hit.Lane(lane[1], lane[2], lane[3], lane[4], 0.9f, 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return VIOLET;
    }

    @Override
    protected void show(int t, Frame f) {
        if (made < total && t == openAt(made) - lead() - 2) {
            // It opens where the target is looking now
            float a = heading(stage.target.facing.x, stage.target.facing.z);
            open.add(new float[]{openAt(made), sin(a) * FAR, cos(a) * FAR});
            if (made % 3 == 2) {
                float b = a + (stage.random.nextBoolean() ? 1 : -1) * PI * 0.72f;
                open.add(new float[]{openAt(made), sin(b) * FAR, cos(b) * FAR});
            }
            made++;
            replan();
            f.sound("entity.enderman.stare", sin(a) * FAR, 6, cos(a) * FAR, 8f, 0.6f);
        }
        if (t >= stage.warn() && (t - stage.warn()) % 46 == 0 && t < openAt(total)) {
            float[] aim = Frostland.ahead(stage.target, lanes.size() % 2 == 0 ? 0 : 20, YARD - 1);
            float a = stage.random.nextFloat() * TAU, dx = sin(a) * 5.5f, dz = cos(a) * 5.5f;
            lanes.add(new float[]{t + 36, aim[0] - dx, aim[1] - dz, aim[0] + dx, aim[1] + dz, a});
            replan();
            f.sound("entity.warden.tendril_clicks", aim[0], 0, aim[1], 6f, 0.6f);
        }
        float rise = smooth(t / 26f);
        f.bone(stems).at(0, -6 * (1 - rise), 0);
        int slot = 0;
        for (float[] eye : open) {
            float to = eye[0] - t;
            if (to > lead() + 2 || t > eye[0] + hold + 6 || slot >= balls.length) continue;
            float lid = t < eye[0] ? 0.25f * smooth(1 - to / (lead() + 2f)) : t < eye[0] + hold ? 1
                    : 1 - smooth((t - eye[0] - hold) / 6f);
            float x = eye[1], z = eye[2], face = heading(x, z), y = 6 + 0.3f * sin(t * 0.1 + slot);
            f.bone(balls[slot]).at(x, y, z).rotY(face);
            f.bone(uppers[slot]).at(x, y + 1.25f * lid, z).rotY(face).scale(1, Math.max(0.05f, 1 - lid * 0.95f), 1);
            f.bone(lowers[slot]).at(x, y - 1.25f * lid, z).rotY(face).scale(1, Math.max(0.05f, 1 - lid * 0.95f), 1);
            if (t >= eye[0] && t < eye[0] + hold) {
                if (t % 3 == 0) {
                    f.particle("SQUID_INK", x * 0.93f, y, z * 0.93f, 6, 1.4f);
                    dustLine(f, VIOLET, x * 0.9f, y, z * 0.9f, x * 0.55f, y - 2, z * 0.55f, 6);
                }
                f.prop("vex" + slot, "mob:vex", x * 0.86f, y + 2.2f + sin(t * 0.2), z * 0.86f, face + PI, 1.4f);
            }
            if (t == (int) eye[0]) f.sound("entity.elder_guardian.curse", x, y, z, 5f, 1.4f);
            slot++;
        }
        for (int i = slot; i < balls.length; i++) {
            f.bone(balls[i]).hide();
            f.bone(uppers[i]).hide();
            f.bone(lowers[i]).hide();
        }
        grasp = 0;
        for (float[] lane : lanes) {
            float to = lane[0] - t;
            if (to < -10 || grasp >= shadows.length) continue;
            float grown = clamp(1 - to / 36f, 0.03f, 1);
            f.bone(shadows[grasp++]).at((lane[1] + lane[3]) / 2, 0, (lane[2] + lane[4]) / 2).rotY(lane[5])
                    .scale(to > 0 ? 0.35f : 1, to > 0 ? 1 : 3, grown);
            if (to == 0) {
                f.sound("entity.phantom.swoop", (lane[1] + lane[3]) / 2, 1, (lane[2] + lane[4]) / 2, 6f, 0.5f);
                for (int k = 0; k <= 10; k++) {
                    float x = lerp(lane[1], lane[3], k / 10f), z = lerp(lane[2], lane[4], k / 10f);
                    f.particle("SCULK_SOUL", x, 0.6f, z, 4, 0.3f);
                    f.particle("SQUID_INK", x, 1.2f, z, 6, 0.3f);
                }
            }
        }
        for (int i = grasp; i < shadows.length; i++) f.bone(shadows[i]).hide();
        for (int k = 0; k < 3; k++) {
            float a = t * 0.025f + TAU * k / 3;
            f.prop("watcher" + k, "mob:phantom", sin(a) * 11, 10 + k, cos(a) * 11, a + PI / 2, 2f);
        }
        if (t % 5 == 0) f.particle("REVERSE_PORTAL", 0, 1, 0, 14, 5f);
        if (t == 2) f.notice("Do not look at what looks at you", VIOLET);
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach way = MoonKit.plan(k -> {
            List<Hit> ground = new ArrayList<>();
            for (Hit hit : at(k)) {
                if (!(hit instanceof Hit.Stare)) ground.add(hit);
            }
            return ground;
        }, t, me, fence(t), me.pos.x * 0.6f, me.pos.z * 0.6f, "");
        List<Float> watched = new ArrayList<>();
        for (int k = 0; k <= 8; k += 2) {
            for (Hit hit : at(t + k)) {
                if (hit instanceof Hit.Stare eye) watched.add(heading(eye.atX() - me.pos.x, eye.atZ() - me.pos.z));
            }
        }
        if (watched.isEmpty()) return way;
        float best = 0, widest = -1;
        for (int i = 0; i < 36; i++) {
            float a = TAU * i / 36, nearest = PI;
            for (float eye : watched) nearest = Math.min(nearest, Math.abs((float) Math.IEEEremainder(a - eye, TAU)));
            if (nearest > widest) {
                widest = nearest;
                best = a;
            }
        }
        return way.lookingAt(me.pos.x + sin(best) * 6, me.pos.z + cos(best) * 6).saying("Don't look at it!");
    }
}
