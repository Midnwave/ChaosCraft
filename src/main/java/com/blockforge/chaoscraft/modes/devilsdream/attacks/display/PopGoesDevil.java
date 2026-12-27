package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Giant jack-in-the-boxes crank the same tune and their jesters leap out at you. Only one is the devil:
 * its handle turns the wrong way. Punch it, watch them trade places, and find it again.
 */
final class PopGoesDevil extends NightTask {
    private static final float RING = 6.8f;
    private static final int SHUFFLE = 26;
    private static final String[] PAINT = {"red_concrete", "blue_concrete", "yellow_concrete", "green_concrete",
            "purple_concrete", "orange_concrete"};

    private Bone[] boxes, lids, cranks, jesters, springs;
    private int count, finds, every, found, popAt = -1000, pops, shuffledAt = -1000, devil, previous;
    private float turn;
    private float[][] landing;
    private int[] burstAt;

    @Override
    protected void make() {
        count = Math.round(stage.option("boxes"));
        finds = Math.round(stage.option("finds"));
        every = Math.max(36, ticks(stage.option("pop-ticks")));
        turn = roll(0, TAU);
        devil = stage.random.nextInt(count);
        landing = new float[count][];
        burstAt = new int[count];
        float s = Math.max(0.8f, Math.min(1.25f, stage.size()));

        boxes = bones(count);
        lids = bones(count);
        cranks = bones(count);
        jesters = bones(count);
        springs = bones(count);
        for (int i = 0; i < count; i++) {
            burstAt[i] = -100;
            String paint = PAINT[i % PAINT.length];
            box(boxes[i], paint, 0, 0.9f * s, 0, 1.8f * s, 1.8f * s, 1.8f * s);
            box(boxes[i], "gold_block", 0, 0.08f, 0, 1.95f * s, 0.16f, 1.95f * s);
            box(boxes[i], "gold_block", 0, 1.78f * s, 0, 1.95f * s, 0.12f, 1.95f * s);
            boxes[i].add(part("white_concrete", 0, 0.9f * s, -0.92f * s, 0.8f * s, 0.8f * s, 0.05f).rotZ(PI / 4));
            box(boxes[i], "black_concrete", -0.2f * s, 1.05f * s, -0.96f * s, 0.14f, 0.14f, 0.04f);
            box(boxes[i], "black_concrete", 0.2f * s, 1.05f * s, -0.96f * s, 0.14f, 0.14f, 0.04f);
            box(boxes[i], "black_concrete", 0, 0.7f * s, -0.96f * s, 0.5f * s, 0.1f, 0.04f);
            box(lids[i], paint, 0, 0.1f, -0.9f * s, 1.85f * s, 0.2f, 1.85f * s);
            box(lids[i], "gold_block", 0, 0.24f, -0.9f * s, 0.4f, 0.14f, 0.4f);
            box(cranks[i], "iron_block", 0.1f, 0, 0, 0.3f, 0.14f, 0.14f);
            box(cranks[i], "iron_block", 0.22f, 0.3f, 0, 0.12f, 0.75f, 0.12f);
            box(cranks[i], "red_concrete", 0.4f, 0.62f, 0, 0.4f, 0.24f, 0.24f);
            box(jesters[i], "white_concrete", 0, 0, 0, 1.2f, 1.2f, 1.1f);
            box(jesters[i], "red_concrete", 0, -0.05f, -0.6f, 0.3f, 0.3f, 0.16f);
            box(jesters[i], "black_concrete", -0.28f, 0.22f, -0.57f, 0.2f, 0.3f, 0.05f);
            box(jesters[i], "black_concrete", 0.28f, 0.22f, -0.57f, 0.2f, 0.3f, 0.05f);
            box(jesters[i], "red_concrete", 0, -0.36f, -0.57f, 0.75f, 0.14f, 0.05f);
            for (int side = -1; side <= 1; side += 2) {
                beam(jesters[i], paint, side * 0.3f, 0.55f, 0, side * 1.0f, 1.15f, 0, 0.3f);
                box(jesters[i], "gold_block", side * 1.05f, 1.2f, 0, 0.26f, 0.26f, 0.26f);
            }
            box(jesters[i], "white_wool", 0, -0.72f, 0, 1.5f, 0.24f, 1.4f);
            for (int k = 0; k < 6; k++) {
                box(springs[i], "iron_block", 0, k / 6f, 0, k % 2 == 0 ? 0.55f : 0.4f, 0.07f, k % 2 == 0 ? 0.4f : 0.55f);
            }
        }
    }

    @Override
    protected int window() {
        return finds * 110 + 220;
    }

    @Override
    protected String task() {
        return "Punch the box whose handle turns backwards";
    }

    @Override
    protected float yardRadius() {
        return 10.5f;
    }

    /** Where box {@code i} stands after {@code moved} shuffles. */
    private float[] place(int i, int moved) {
        return polar(turn + TAU * i / count + moved * (PI / count), RING);
    }

    private float[] place(int i, float t) {
        float share = smooth((t - shuffledAt) / SHUFFLE);
        double a = turn + TAU * i / count + (previous + (found - previous) * share) * (PI / count);
        return polar(a, RING + (share < 1 ? sin(share * PI) * (i % 2 == 0 ? 1.2f : -1.6f) : 0));
    }

    private boolean shuffling(int t) {
        return t < shuffledAt + SHUFFLE;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && !shuffling(t) && found < finds) {
            for (int i = 0; i < count; i++) {
                float[] at = place(i, found);
                f.target("box" + i, at[0], 1.2f, at[1], 0.9f);
            }
        }
        if (!roomFor(t) || t < popAt + every || shuffling(t)) return;
        popAt = t;
        Actor prey = victim(pops++);
        float spin = roll(0, TAU);
        for (int i = 0; i < count; i++) {
            float[] offset = i == devil ? new float[]{0, 0} : polar(spin + TAU * i / count, roll(2.6f, 3.6f));
            landing[i] = within(prey.pos.x + offset[0], prey.pos.z + offset[1], 10);
            threats.add(new Hit.Circle(landing[i][0], landing[i][1], 1.3f, 0, 3), t + lead(), 4);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.startsWith("box")) return;
        int i = id.charAt(3) - '0';
        if (shuffling(now)) return;
        if (i == devil) {
            previous = found;
            found++;
            shuffledAt = now;
            devil = stage.random.nextInt(count);
        } else if (now - burstAt[i] > 30) {
            // A false one: it bursts where it stands
            burstAt[i] = now;
            float[] at = place(i, found);
            threats.add(new Hit.Circle(at[0], at[1], 3.0f, 0, 4), now + 14, 4);
        }
    }

    @Override
    protected boolean done() {
        return found >= finds;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 22f);
        boolean beaten = succeeded();
        boolean popping = !beaten && popAt > 0 && t >= popAt && t < popAt + lead() + 16 && t < deadline();
        if (shuffledAt == t - 1 && !beaten) {
            f.sound("entity.evoker.prepare_wololo", 0, 2, 0, 2, 1.6f);
            f.particle("WITCH", 0, 1, 0, 20, 2);
        }
        for (int i = 0; i < count; i++) {
            float[] at = place(i, (float) t);
            double facing = Math.atan2(at[0], at[1]);
            float y = -3.5f * (1 - rise);
            float hop = shuffling(t) ? Math.abs(sin(t * 0.5f)) * 0.4f : 0;
            put(f, boxes[i], at[0], y + hop, at[1]).rotY(facing);
            float s = Math.max(0.8f, Math.min(1.25f, stage.size()));
            float hingeX = sin(facing) * 0.9f * s, hingeZ = cos(facing) * 0.9f * s;
            boolean open = popping || beaten;
            put(f, lids[i], at[0] + hingeX, y + hop + 1.85f * s, at[1] + hingeZ).rotY(facing).rotX(open ? 2.0 : 0);
            // The handle: the true box winds the other way
            double wind = (i == devil && !beaten ? -1 : 1) * t * 0.22;
            float sideX = cos(facing) * 1.05f * s, sideZ = -sin(facing) * 1.05f * s;
            put(f, cranks[i], at[0] + sideX, y + hop + 0.95f * s, at[1] + sideZ).rotY(facing).rotX(wind);

            if (popping && landing[i] != null) {
                int when = popAt + lead();
                float fly = smooth((t - popAt) / (float) lead());
                float back = smooth((t - when - 6) / 10f);
                float share = fly * (1 - back);
                float x = lerp(at[0], landing[i][0], share);
                float z = lerp(at[1], landing[i][1], share);
                float up = 2.2f + sin(share * PI) * 4.5f - (t >= when && back == 0 ? 1.5f : 0);
                put(f, jesters[i], x, up, z).rotY(Math.atan2(at[0], at[1])).rotZ(sin(t * 0.5f + i) * 0.3f);
                org.joml.Vector3f reach = new org.joml.Vector3f(x - at[0], up - 2.4f, z - at[1]);
                float length = Math.max(0.1f, reach.length());
                Frame.State spring = put(f, springs[i], at[0], 1.6f, at[1]).scale(1, length, 1);
                spring.rot.rotationTo(new org.joml.Vector3f(0, 1, 0), reach.normalize());
                if (t == when) {
                    f.particle("FIREWORK", landing[i][0], 1, landing[i][1], 10, 0.6f);
                    f.sound("entity.witch.celebrate", landing[i][0], 1, landing[i][1], 1.5f, 1.4f);
                }
            } else {
                hide(f, jesters[i], springs[i]);
            }
            if (t - burstAt[i] >= 14 && t - burstAt[i] < 16) {
                f.particle("EXPLOSION", at[0], 1.5f, at[1], 6, 1.4f);
                f.sound("entity.generic.explode", at[0], 1.5f, at[1], 3, 1.1f);
            } else if (t - burstAt[i] < 14 && t % 2 == 0) {
                f.particle("LARGE_SMOKE", at[0], 2.2f, at[1], 5, 0.5f);
            }
        }
        if (t == popAt && !beaten) f.sound("block.note_block.bell", 0, 2, 0, 3, 0.5f);
        if (!beaten && t % 5 == 0 && !popping) {
            float[] tune = {0.7f, 0.94f, 0.94f, 1.06f, 1.19f, 0.94f, 1.19f, 0.89f};
            f.sound("block.note_block.harp", 0, 3, 0, 2, tune[(t / 5) % tune.length]);
            int which = (t / 5) % count;
            float[] at = place(which, (float) t);
            f.particle("NOTE", at[0], 3.2f, at[1], 2, 0.3f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn() || found >= finds) return Coach.NONE;
        float[] at = place(devil, found);
        float length = (float) Math.hypot(at[0], at[1]);
        float back = 2.2f / Math.max(0.5f, length);
        Coach go = Coach.run(at[0] - at[0] * back, at[1] - at[1] * back, "Find the backwards handle")
                .lookingAt(at[0], at[1]);
        return !shuffling(t) && me.distanceXZ(at[0], at[1]) <= 3.5f ? go.striking("box" + devil) : go;
    }
}
