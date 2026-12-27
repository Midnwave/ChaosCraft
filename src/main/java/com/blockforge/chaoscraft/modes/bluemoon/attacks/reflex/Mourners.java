package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Four hooded mourners of moonstone stand round you. One at a time uncovers its eyes and comes for you,
 * and it can only reach you if you are not looking at it. Later they come two together, back and front.
 */
final class Mourners extends Snap {
    private static final float AWAY = 5.5f;
    private static final int RISE = 14, STRIKE = 6, BACK = 10, FOUR = 4;

    private static final class Rush {
        int who, at;
    }

    private final java.util.List<Rush> rushes = new java.util.ArrayList<>();
    private float base;
    private final Bone[] body = new Bone[FOUR], head = new Bone[FOUR], eyes = new Bone[FOUR], hands = new Bone[FOUR];

    @Override
    protected void build() {
        int count = Math.round(stage.option("rushes"));
        int gap = beat(stage.option("gap-ticks"), 16);
        float twin = stage.option("double-chance");
        base = heading(stage.target.facing.x, stage.target.facing.z);
        int t = stage.warn(), last = -1;
        for (int i = 0; i < count; i++) {
            Rush rush = new Rush();
            // The first comes from behind
            rush.who = i == 0 ? 2 : (last + 1 + stage.random.nextInt(FOUR - 1)) % FOUR;
            rush.at = t;
            last = rush.who;
            rushes.add(rush);
            add(rush);
            if (i > 1 && stage.random.nextFloat() < twin) {
                Rush other = new Rush();
                other.who = (rush.who + 2) % FOUR;
                other.at = t + 14;
                rushes.add(other);
                add(other);
                last = other.who;
                t = other.at;
            }
            t += STRIKE + gap + Math.max(0, 8 - i);
        }
        for (int i = 0; i < FOUR; i++) {
            body[i] = bone();
            body[i].add(box("deepslate_tiles", 0, 0.45f, 0, 1.15f, 0.9f, 0.9f));
            body[i].add(box("polished_deepslate", 0, 1.25f, 0, 0.9f, 0.8f, 0.65f));
            body[i].add(box("polished_deepslate", 0, 1.75f, 0, 1.2f, 0.3f, 0.7f));
            body[i].add(box("deepslate_tiles", 0, 1.1f, -0.42f, 0.7f, 1.6f, 0.14f).rotX(0.12));
            head[i] = bone();
            head[i].add(box("smooth_quartz", 0, 0, 0.05f, 0.46f, 0.52f, 0.4f));
            head[i].add(box("polished_deepslate", 0, 0.33f, -0.04f, 0.72f, 0.22f, 0.66f));
            for (int side = -1; side <= 1; side += 2) head[i].add(box("polished_deepslate", side * 0.32f, -0.02f, -0.04f, 0.18f, 0.66f, 0.6f));
            head[i].add(box("polished_deepslate", 0, 0, -0.3f, 0.6f, 0.66f, 0.18f));
            eyes[i] = bone();
            for (int side = -1; side <= 1; side += 2) {
                eyes[i].add(box("sea_lantern", side * 0.11f, 0.06f, 0.27f, 0.11f, 0.07f, 0.04f));
                eyes[i].add(box("light_blue_stained_glass", side * 0.11f, -0.14f, 0.27f, 0.05f, 0.3f, 0.04f));
            }
            hands[i] = bone();
            for (int side = -1; side <= 1; side += 2) {
                hands[i].add(box("polished_deepslate", side * 0.34f, -0.1f, 0, 0.22f, 0.22f, 0.6f));
                hands[i].add(box("smooth_quartz", side * 0.3f, -0.05f, 0.42f, 0.24f, 0.34f, 0.2f));
            }
        }
        rail(fence(0));
    }

    private void add(Rush rush) {
        float a = bearing(rush.who);
        blow(rush.at, rush.at + RISE, STRIKE, new Hit.Unseen(sin(a) * AWAY, cos(a) * AWAY, 0, 0, 5));
    }

    private float bearing(int who) {
        return base + who * PI / 2;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 2.6f);
    }

    @Override
    public int duration() {
        return rushes.getLast().at + RISE + STRIKE + BACK + 10;
    }

    @Override
    protected void play(int t, Frame f) {
        float up = smooth(t / 18f);
        for (int i = 0; i < FOUR; i++) {
            Rush mine = null;
            for (Rush rush : rushes) {
                if (rush.who == i && t >= rush.at && t < rush.at + RISE + STRIKE + BACK) mine = rush;
            }
            float a = bearing(i), sx = sin(a) * AWAY, sz = cos(a) * AWAY;
            float dist = AWAY, raise = 0, lean = 0;
            boolean awake = false;
            if (mine != null) {
                int in = t - mine.at;
                awake = in < RISE + STRIKE;
                raise = in < RISE ? smooth(in / (float) RISE) : in < RISE + STRIKE ? 1 : 1 - smooth((in - RISE - STRIKE) / (float) BACK);
                // It comes on, but stops short while you hold its eye
                float come = in < RISE - 4 ? 0 : smooth((in - RISE + 4) / 8f);
                if (in >= RISE + STRIKE) come = 1 - smooth((in - RISE - STRIKE) / (float) BACK);
                float nearest = watched(sx, sz) ? 3.6f : 1.1f;
                dist = lerp(AWAY, nearest, come);
                lean = come * 0.3f;
                if (in == 0) {
                    f.sound("entity.allay.ambient_with_item", sx, 2, sz, 3, 0.5f);
                    f.sound("block.deepslate.break", sx, 1, sz, 2.5f, 0.6f);
                }
                if (in == RISE) f.sound("entity.vex.charge", sx, 2, sz, 2.5f, 0.6f);
                if (t % 2 == 0 && awake) dustLine(f, FROST, sx, 2.4f, sz, sin(a) * 1.6f, 1.6f, cos(a) * 1.6f, 9);
            }
            float x = sin(a) * dist, z = cos(a) * dist, yaw = a + PI;
            float y = -3 * (1 - up);
            on(f, body[i]).at(x, y, z).rotY(yaw).rotX(lean);
            float hx = x - sin(a) * lean * 1.6f, hz = z - cos(a) * lean * 1.6f;
            on(f, head[i]).at(hx, y + 2.18f - lean * 0.3f, hz).rotY(yaw).rotX(0.45f * (1 - raise));
            if (awake) on(f, eyes[i]).at(hx, y + 2.18f - lean * 0.3f, hz).rotY(yaw).rotX(0.45f * (1 - raise));
            // Hands cover the face until it wakes, then reach out
            float reach = lerp(0.35f, 0.75f, raise);
            on(f, hands[i]).at(x - sin(a) * reach, y + lerp(2.1f, 1.6f, raise), z - cos(a) * reach).rotY(yaw);
        }
    }
}
