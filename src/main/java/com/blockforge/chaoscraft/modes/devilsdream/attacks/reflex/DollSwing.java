package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A porcelain doll pumps a giant swing that keeps moving itself to have you in its path. Where the seat
 * comes past your head, duck; where the frame stands right over you it scrapes the floor, so step aside.
 */
final class DollSwing extends ReflexHunt {
    private static final float REACH = 7, TOP = 9.5f, STAND = 5.5f;

    private Bone frame, seat, left, right;
    private int pushes, follow, wait, first;
    private int[] starts, half;
    private boolean[] skims;
    private float[] heading, offset;
    private float wide, cx, cz;

    @Override
    protected void build() {
        pushes = count("pushes");
        wait = span(stage.option("tell-ticks"), 10);
        follow = span(18, 14);
        wide = stage.option("seat-width") * big();
        first = Math.max(2, stage.warn() - follow - wait);
        starts = new int[pushes + 1];
        half = new int[pushes];
        skims = new boolean[pushes];
        heading = new float[pushes];
        offset = new float[pushes];
        int flip = stage.random.nextInt(2);
        starts[0] = first;
        for (int i = 0; i < pushes; i++) {
            half[i] = span(26 - 2 * Math.min(i, 4), 16);
            skims[i] = i < 2 ? (i + flip) % 2 == 0 : stage.random.nextBoolean();
            heading[i] = roll(0, TAU);
            offset[i] = skims[i] ? 0 : stage.random.nextBoolean() ? STAND : -STAND;
            starts[i + 1] = starts[i] + follow + wait + half[i] * 2 + 8;
        }
        frame = bone();
        for (int side = -1; side <= 1; side += 2) {
            float x = side * (wide / 2 + 0.9f);
            beam(frame, "stripped_dark_oak_log", x, 0, -2.4f, x, TOP, 0, 0.4f);
            beam(frame, "stripped_dark_oak_log", x, 0, 2.4f, x, TOP, 0, 0.4f);
            box(frame, "gold_block", x, TOP, 0, 0.6f, 0.6f, 0.6f);
        }
        beam(frame, "dark_oak_log", -wide / 2 - 0.9f, TOP, 0, wide / 2 + 0.9f, TOP, 0, 0.35f);
        seat = bone();
        box(seat, "crimson_planks", 0, 0, 0, wide, 0.25f, 0.9f);
        box(seat, "red_concrete", 0, 0.55f, -0.1f, 0.85f, 0.75f, 0.55f);
        box(seat, "white_wool", 0, 0.28f, 0.05f, 1.1f, 0.25f, 0.75f);
        box(seat, "quartz_block", 0, 1.25f, -0.1f, 0.65f, 0.65f, 0.6f);
        box(seat, "black_wool", 0, 1.65f, -0.15f, 0.75f, 0.22f, 0.7f);
        for (int side = -1; side <= 1; side += 2) {
            box(seat, "black_wool", side * 0.4f, 1.2f, -0.15f, 0.18f, 0.75f, 0.55f);
            box(seat, "black_concrete", side * 0.15f, 1.3f, 0.21f, 0.13f, 0.17f, 0.03f);
            box(seat, "quartz_block", side * 0.22f, 0.05f, 0.7f, 0.2f, 0.2f, 0.8f);
            box(seat, "black_concrete", side * 0.22f, 0.05f, 1.15f, 0.24f, 0.26f, 0.22f);
        }
        box(seat, "red_concrete", 0, 1.08f, 0.21f, 0.22f, 0.07f, 0.03f);
        left = bone();
        box(left, "iron_chain[axis=z]", 0, 0, 0, 0.5f, 0.5f, 1);
        right = bone();
        box(right, "iron_chain[axis=z]", 0, 0, 0, 0.5f, 0.5f, 1);
        hold(Fence.circle(0, 0, 9.5f));
    }

    @Override
    public int duration() {
        return starts[pushes] + 12;
    }

    /** How high the seat rides at a place along its swing. */
    private static float height(float s) {
        float u = Math.min(1, Math.abs(s) / 4);
        return 0.3f + 1.7f * u * u;
    }

    private float along(int i, float ticks) {
        return -REACH * cos(PI * ticks / half[i]);
    }

    @Override
    protected void step(int t, Frame f) {
        int i = 0;
        while (i < pushes - 1 && t >= starts[i + 1]) i++;
        int into = t - starts[i];
        float h = heading[i];
        float dx = sin(h), dz = cos(h);
        Actor prey = victim(i);
        if (into <= follow) {
            int arrive = wait + (skims[i] ? half[i] / 2 : half[i] / 4);
            float[] aim = into == follow ? ahead(prey, arrive, 8.5f) : new float[]{prey.pos.x, prey.pos.z};
            float ease = into >= follow ? 1 : clamp01(0.15f + Math.max(0, into) / (float) follow);
            cx = lerp(cx, aim[0] - dx * offset[i], ease);
            cz = lerp(cz, aim[1] - dz * offset[i], ease);
        }
        int release = follow + wait;
        if (into == follow) {
            for (int k = 1; k <= half[i] * 2; k++) {
                float from = along(i, k - 1), to = along(i, k);
                float mid = (from + to) / 2;
                float y = height(mid);
                threats.addUnmarked(new Hit.Rect(cx + dx * mid, cz + dz * mid, wide / 2, Math.abs(to - from) / 2 + 0.25f,
                        h, Math.max(-1, y - 0.3f), y + 1.2f), starts[i] + release + k, 1);
            }
            f.sound("block.chain.place", cx, 4, cz, 4, 0.6f);
        }
        if (into >= 0 && into < release + half[i] * 2) {
            outline(t, f, new Hit.Lane(cx - dx * REACH, cz - dz * REACH, cx + dx * REACH, cz + dz * REACH, wide, 0, 3),
                    skims[i] ? 0xFF2020 : 0xFF60C0);
        }
        int swinging = into - release;
        float s = swinging <= 0 ? -REACH : along(i, Math.min(swinging, half[i] * 2));
        float y = height(s);
        float rise = -10 * (1 - smooth(t / 16f));
        put(f, frame, cx, rise, cz).rotY(h);
        float sx = cx + dx * s, sz = cz + dz * s;
        put(f, seat, sx, y + rise, sz).rotY(h).rotX(-s * 0.06f);
        float ax = cos(h) * wide / 2 * 0.9f, az = -sin(h) * wide / 2 * 0.9f;
        stretch(f, left, cx - ax, TOP + rise, cz - az, sx - ax, y + rise, sz - az);
        stretch(f, right, cx + ax, TOP + rise, cz + az, sx + ax, y + rise, sz + az);

        if (swinging >= 0 && swinging <= half[i] * 2) {
            f.particle("CRIT", sx, y, sz, 6, 0.7f);
            if (swinging == half[i] / 2 || swinging == half[i] * 3 / 2) {
                f.sound("entity.player.attack.sweep", sx, y, sz, 4, 0.5f);
                f.sound("entity.witch.celebrate", sx, y + 1, sz, 2, 1.9f);
            }
            if (swinging % half[i] == 0) f.sound("block.chain.step", cx, 6, cz, 3, 0.5f);
        }
        if (t == 4) f.notice("Swing at your head: sneak. Swing on the floor: step aside", 0xFF80C0);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
