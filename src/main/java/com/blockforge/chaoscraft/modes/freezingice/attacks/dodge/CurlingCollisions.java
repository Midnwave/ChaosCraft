package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * A giants' game of curling. Stones slide in at you and come to rest; a stone that hits a resting one
 * stops dead and sends it off again. Sidestep them, and watch where the struck one will go.
 */
public class CurlingCollisions extends ZoneScript {
    private static final float YARD = 9.5f, SIZE = 0.95f;

    /** One leg of a stone's slide, from a start tick: position, direction, speed and how long. */
    private record Slide(int stone, int start, float x, float z, float dx, float dz, float speed, int ticks) {}

    private int count, gap;
    private final List<Slide> slides = new ArrayList<>();
    private Bone[] stones;
    private Bone house, rim;

    @Override
    protected void build() {
        count = Math.round(stage.option("stones"));
        gap = Math.max(20, Math.round(30 / stage.speed()));
        stones = new Bone[count];
        String[] handles = {"red_concrete", "yellow_concrete"};
        float s = clamp(stage.size(), 0.85f, 1.25f);
        for (int i = 0; i < count; i++) {
            Bone stone = stones[i] = bone();
            disc(stone, "polished_andesite", SIZE * s, 0.45f, 0.3f, 3);
            disc(stone, "smooth_stone", SIZE * s * 0.85f, 0.16f, 0.6f, 2);
            ring(stone, handles[i % 2], SIZE * s * 0.62f, 10, 0.2f, 0.1f, 0.72f);
            box(stone, handles[i % 2], 0, 0.9f, 0, 0.18f, 0.35f, 0.18f);
            box(stone, handles[i % 2], 0, 1.06f, 0.28f, 0.22f, 0.14f, 0.75f);
        }
        house = bone();
        ring(house, "red_concrete", 4.5f, 30, 0.4f, 0.04f, 0.03f);
        ring(house, "blue_concrete", 2.8f, 22, 0.4f, 0.04f, 0.035f);
        ring(house, "red_concrete", 1.1f, 12, 0.3f, 0.04f, 0.04f);
        rim = bone();
        FrostKit.rim(rim, YARD + 0.6f);
    }

    private int throwAt(int i) {
        return stage.warn() + i * gap;
    }

    @Override
    public int duration() {
        return throwAt(count - 1) + 70;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    /** Where a stone is at tick t, or null if it is not on the ice yet. */
    private float[] where(int stone, int t) {
        float[] at = null;
        for (Slide s : slides) {
            if (s.stone != stone || t < s.start) continue;
            float u = Math.min(t - s.start, s.ticks);
            // Friction: fast at first, gliding to a stop
            float far = s.speed * (u - u * u / (2.6f * s.ticks));
            at = new float[]{s.x + s.dx * far, s.z + s.dz * far, t - s.start < s.ticks ? 1 : 0};
        }
        return at;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            float[] p = where(i, t);
            // Too tall and slow to count on hopping: get out of its way
            if (p != null && p[2] > 0) hits.add(new Hit.Circle(p[0], p[1], SIZE * 0.95f, 0, 1.1f));
        }
        return hits;
    }

    /** Sends a new stone at a player and works out everything it will knock into. */
    private void deliver(int i, int t) {
        Actor prey = stage.actors.get(i % stage.actors.size());
        float tx = prey.pos.x, tz = prey.pos.z;
        float side = (float) (stage.random.nextDouble() * Math.PI * 2);
        float fx = sin(side) * (YARD + 1), fz = cos(side) * (YARD + 1);
        // Every other stone is thrown at a resting one, lined up to send it at the player
        if (i % 2 == 1) {
            for (int k = i - 1; k >= 0; k--) {
                float[] rest = where(k, t);
                if (rest == null || rest[2] > 0 || length(rest[0] - tx, rest[1] - tz) < 2.5f) continue;
                float nx = tx - rest[0], nz = tz - rest[1];
                float n = length(nx, nz);
                float ax = rest[0] - nx / n * 9, az = rest[1] - nz / n * 9;
                fx = ax;
                fz = az;
                tx = rest[0];
                tz = rest[1];
                break;
            }
        }
        float dx = tx - fx, dz = tz - fz;
        float d = length(dx, dz);
        dx /= d;
        dz /= d;
        float speed = 0.55f * clamp(stage.speed(), 0.7f, 1.35f);
        float reach = Math.min(d + 2.5f + stage.random.nextFloat() * 2, YARD * 2 - 1);
        int ticks = Math.max(8, Math.round(reach / (speed * (1 - 1 / 2.6f))));
        Slide mine = new Slide(i, t + 6, fx, fz, dx, dz, speed, ticks);
        slides.add(mine);
        // Does it run into one that is resting?
        for (int u = 1; u <= ticks; u++) {
            float[] p = where(i, mine.start + u);
            for (int k = 0; k < i; k++) {
                float[] other = where(k, mine.start + u);
                if (other == null || other[2] > 0 || length(p[0] - other[0], p[1] - other[1]) > SIZE * 1.9f) continue;
                float nx = other[0] - p[0], nz = other[1] - p[1];
                float n = Math.max(0.1f, length(nx, nz));
                nx /= n;
                nz /= n;
                // The thrown stone stops here; the other takes off along the line between them
                slides.remove(mine);
                slides.add(new Slide(i, mine.start, fx, fz, dx, dz, speed * ticks / Math.max(1f, u) > speed * 1.6f
                        ? speed : speed, u));
                float room = YARD + 0.5f;
                float along = other[0] * nx + other[1] * nz;
                float left = -along + (float) Math.sqrt(Math.max(0, along * along
                        - (other[0] * other[0] + other[1] * other[1] - room * room)));
                float on = Math.max(1, Math.min(left, 7));
                int glide = Math.max(8, Math.round(on / (speed * (1 - 1 / 2.6f))));
                slides.add(new Slide(k, mine.start + u, other[0], other[1], nx, nz, speed, glide));
                return;
            }
        }
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 18f);
        f.bone(house).at(0, -0.3f * (1 - rise), 0);
        f.bone(rim).at(0, -1.2f * (1 - rise), 0);
        for (int i = 0; i < count; i++) {
            if (t == throwAt(i) - 6) {
                deliver(i, t);
                replan();
                float[] from = where(i, t + 6);
                if (from != null) f.sound("block.grindstone.use", from[0], 0.5f, from[1], 3f, 0.6f);
            }
        }
        for (int i = 0; i < count; i++) {
            float[] p = where(i, t);
            Frame.State stone = f.bone(stones[i]);
            if (p == null) {
                stone.hide();
                continue;
            }
            stone.at(p[0], 0, p[1]).rotY(p[2] > 0 ? t * 0.2 : i);
            if (p[2] > 0) {
                if (t % 3 == 0) frost(f, p[0], 0.15f, p[1], 6, 0.6f);
                if (t % 7 == 0) f.sound("block.stone.step", p[0], 0.3f, p[1], 3f, 0.5f);
            }
            for (Slide slide : slides) {
                if (slide.stone == i && slide.start == t && slide.x * slide.x + slide.z * slide.z < YARD * YARD) {
                    f.sound("block.anvil.land", slide.x, 0.5f, slide.z, 2f, 1.3f);
                    f.particle("CRIT", slide.x, 0.6f, slide.z, 30, 0.6f);
                }
            }
        }
        if (t == 4) f.notice("Curling night: watch the ricochets", 0x9FE8FF);
    }
}
