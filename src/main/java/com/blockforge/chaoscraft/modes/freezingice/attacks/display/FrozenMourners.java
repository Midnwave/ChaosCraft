package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Hooded figures of ice stand round you, and one of them is not dead: only it breathes. Strike it.
 * Strike a statue and it wails, sending a ring of frost across the floor.
 */
public class FrozenMourners extends FrostJob {
    private static final float RING = 6.4f;
    private static final int SLIDE = 24;

    private int count, rounds, gap;
    private int found, real, movedAt;
    private float turn;
    private int[] slot, from;
    private final List<float[]> rings = new ArrayList<>();
    private Bone[] statues;

    @Override
    protected void make() {
        count = Math.round(stage.option("statues"));
        rounds = Math.round(stage.option("rounds"));
        gap = Math.max(26, Math.round(stage.option("ring-gap") / stage.speed()));
        turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        slot = new int[count];
        from = new int[count];
        for (int i = 0; i < count; i++) slot[i] = from[i] = i;
        real = stage.random.nextInt(count);
        movedAt = -SLIDE;
        float s = clamp(stage.size(), 0.85f, 1.2f);

        statues = new Bone[count];
        for (int i = 0; i < count; i++) {
            Bone body = statues[i] = bone();
            box(body, "stone_brick_slab", 0, 0.12f, 0, 1.4f * s, 0.24f, 1.4f * s);
            box(body, "packed_ice", 0, 0.65f * s, 0, 1.0f * s, 1.0f * s, 0.8f * s);
            box(body, "packed_ice", 0, 1.35f * s, 0, 0.85f * s, 0.7f * s, 0.65f * s);
            box(body, "blue_ice", 0, 1.8f * s, 0, 1.05f * s, 0.3f * s, 0.7f * s);
            box(body, "bone_block", 0, 2.2f * s, 0.05f, 0.5f * s, 0.55f * s, 0.45f * s);
            box(body, "black_concrete", -0.12f * s, 2.27f * s, 0.29f * s, 0.11f, 0.11f, 0.05f);
            box(body, "black_concrete", 0.12f * s, 2.27f * s, 0.29f * s, 0.11f, 0.11f, 0.05f);
            box(body, "light_gray_wool", 0, 2.56f * s, -0.05f, 0.7f * s, 0.22f * s, 0.7f * s);
            box(body, "light_gray_wool", 0, 2.2f * s, -0.28f * s, 0.68f * s, 0.6f * s, 0.14f * s);
            for (int side = -1; side <= 1; side += 2) {
                box(body, "light_gray_wool", side * 0.32f * s, 2.2f * s, 0, 0.12f * s, 0.55f * s, 0.55f * s);
                beam(body, "ice", side * 0.5f * s, 1.75f * s, 0, side * 0.12f * s, 1.3f * s, 0.45f * s, 0.2f);
            }
            box(body, "snow_block", 0, 1.98f * s, -0.12f, 0.9f * s, 0.1f, 0.5f * s);
        }
    }

    @Override
    protected int window() {
        return rounds * 110 + 120;
    }

    @Override
    protected String task() {
        return "One mourner breathes. Strike it";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private float[] spot(int slotIndex) {
        return around(slotIndex, count, RING, turn);
    }

    /** Where a statue stands this tick, sliding round the ring after a shuffle. */
    private float[] where(int i, int t) {
        float u = smooth((t - movedAt) / (float) SLIDE);
        float a = from[i] * (float) (Math.PI * 2 / count);
        float b = slot[i] * (float) (Math.PI * 2 / count);
        float at = turn + a + wrap(b - a) * u;
        float r = RING - 1.6f * sin(Math.PI * u);
        return new float[]{sin(at) * r, cos(at) * r};
    }

    private void shuffle(int t) {
        System.arraycopy(slot, 0, from, 0, count);
        for (int i = count - 1; i > 0; i--) {
            int k = stage.random.nextInt(i + 1);
            int swap = slot[i];
            slot[i] = slot[k];
            slot[k] = swap;
        }
        real = stage.random.nextInt(count);
        movedAt = t;
    }

    private void wail(int statue, int at) {
        float[] p = spot(slot[statue]);
        rings.add(new float[]{p[0], p[1], at});
        replan();
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] ring : rings) {
            float r = 0.8f + (t - ring[2]) * 0.3f;
            if (t >= ring[2] && r < 13) zones.add(new Hit.Ring(ring[0], ring[1], r, 0.4f, 0, 0.6f));
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() - 20 && Math.floorMod(t - stage.warn(), gap) == 0) {
            wail(stage.random.nextInt(count), t + 30);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (now - movedAt < SLIDE) return;
        int i = Integer.parseInt(id.substring(6));
        if (i == real) found++;
        else wail(i, now + 26);
        shuffle(now);
    }

    @Override
    protected boolean done() {
        return found >= rounds;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 22f);
        boolean still = t - movedAt >= SLIDE;
        for (int i = 0; i < count; i++) {
            float[] p = where(i, t);
            Frame.State state = f.bone(statues[i]).at(p[0], -3 * (1 - rise), p[1]).rotY(heading(-p[0], -p[1]));
            if (succeeded() && t > succeededAt() + i * 3) {
                state.hide();
                if (t == succeededAt() + i * 3 + 1) shatter(f, p[0], 1.4f, p[1]);
                continue;
            }
            if (!still && t % 3 == 0) frost(f, p[0], 0.3f, p[1], 4, 0.4f);
            if (still && !succeeded() && t > 4) f.target("statue" + i, p[0], 1.6f, p[1], 0.6f);
            if (i == real && still && !succeeded() && t % 18 < 8) {
                float len = Math.max(0.1f, length(p[0], p[1]));
                float mx = p[0] - p[0] / len * 0.55f, mz = p[1] - p[1] / len * 0.55f;
                f.particle("WHITE_SMOKE", mx, 2.1f, mz, 2, 0.06f);
                if (t % 18 == 0) {
                    f.particle("CLOUD", mx - p[0] / len * 0.3f, 2.05f, mz - p[1] / len * 0.3f, 3, 0.08f);
                    f.sound("entity.polar_bear.ambient_baby", p[0], 2, p[1], 0.5f, 0.5f);
                }
            }
        }
        for (float[] ring : rings) {
            int since = t - (int) ring[2];
            if (since < -26 || succeeded()) continue;
            if (since == -26) f.sound("entity.ghast.ambient", ring[0], 2, ring[1], 2f, 0.6f);
            if (since < 0 && t % 3 == 0) f.particle("SOUL", ring[0], 2.3f, ring[1], 3, 0.25f);
            if (since == 0) f.sound("entity.ghast.scream", ring[0], 2, ring[1], 1.5f, 0.6f);
            float r = 0.8f + since * 0.3f;
            if (since >= 0 && r < 13 && t % 2 == 0) dustRing(f, ring[0], ring[1], r, 0x9FE8FF, 36);
        }
        if (t == movedAt + 1 && t > 4) f.sound("block.grindstone.use", 0, 1, 0, 3f, 0.5f);
        if (t % 30 == 0 && !succeeded()) chill(f, 1, 0, 0, 10);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (t - movedAt < SLIDE || t < 12) return Coach.NONE;
        float[] p = spot(slot[real]);
        Coach go = Coach.run(p[0] * 0.65f, p[1] * 0.65f, "Strike the one that breathes").lookingAt(p[0], p[1]);
        return me.distanceXZ(p[0], p[1]) <= 3.5f ? go.striking("statue" + real) : go;
    }
}
