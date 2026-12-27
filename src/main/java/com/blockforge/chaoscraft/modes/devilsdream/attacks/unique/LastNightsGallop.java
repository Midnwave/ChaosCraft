package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.HashMap;
import java.util.Map;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The night mare runs at whoever she smells and everywhere she runs stays alight. Some of last night's
 * tracks are still burning: lead her across a fire she has already laid and she throws a shoe.
 */
final class LastNightsGallop extends Vigil {
    private static final float RIM = 10.5f;
    private static final int TELL = 28;
    private static final int RUN = 16;
    private static final int KEPT = 4;

    private Bone mare, legs, mane;
    private Bone[] fires, shoes;
    private int needed, stare, thrown, begins = -1;
    private float width, hx, hz, ex, ez;
    private boolean locked, stumbles;
    private final List<float[]> tracks = new ArrayList<>();
    private final Map<UUID, float[]> bait = new HashMap<>();

    @Override
    protected void make() {
        needed = count("shoes");
        stare = timed(stage.option("stare-ticks"), 40);
        width = stage.option("charge-width") * Math.max(0.9f, Math.min(1.2f, stage.size()));
        float turn = roll(0, TAU);
        // Last night's two tracks, either side of the dreamer
        for (int side = 0; side < 2; side++) {
            float a = turn + side * PI;
            float[] middle = polar(a, 4.6f);
            float dx = cos(a) * 6.5f;
            float dz = -sin(a) * 6.5f;
            tracks.add(new float[]{middle[0] - dx, middle[1] - dz, middle[0] + dx, middle[1] + dz});
        }
        float[] start = polar(turn + PI / 2, RIM);
        hx = start[0];
        hz = start[1];

        mare = bone();
        box(mare, "black_concrete", 0, 1.9f, 0, 1.1f, 1.2f, 2.6f);
        beam(mare, "black_concrete", 0, 2.2f, 1.1f, 0, 3.4f, 1.9f, 0.6f);
        box(mare, "black_concrete", 0, 3.6f, 2.1f, 0.65f, 0.7f, 0.8f);
        box(mare, "black_wool", 0, 3.4f, 2.7f, 0.5f, 0.45f, 0.6f);
        box(mare, "redstone_block", -0.34f, 3.75f, 2.3f, 0.06f, 0.16f, 0.2f);
        box(mare, "redstone_block", 0.34f, 3.75f, 2.3f, 0.06f, 0.16f, 0.2f);
        beam(mare, "black_wool", -0.22f, 3.9f, 1.95f, -0.3f, 4.45f, 1.85f, 0.18f);
        beam(mare, "black_wool", 0.22f, 3.9f, 1.95f, 0.3f, 4.45f, 1.85f, 0.18f);
        mane = bone();
        for (int i = 0; i < 6; i++) {
            box(mane, i % 2 == 0 ? "shroomlight" : "orange_stained_glass", 0, 4.0f - i * 0.27f, 1.65f - i * 0.28f,
                    0.2f, 0.6f, 0.3f);
        }
        beam(mane, "orange_stained_glass", 0, 2.3f, -1.3f, 0, 1.0f, -2.2f, 0.45f);
        legs = bone();
        for (int i = -1; i <= 1; i += 2) {
            for (int j = -1; j <= 1; j += 2) {
                box(legs, "black_concrete", i * 0.4f, 0.75f, j * 0.95f, 0.3f, 1.3f, 0.34f);
                box(legs, "iron_block", i * 0.4f, 0.12f, j * 0.95f, 0.38f, 0.22f, 0.42f);
            }
        }
        fires = bones(KEPT);
        for (Bone fire : fires) box(fire, "magma_block", 0, 0, 0, 0.5f, 0.1f, 1);
        shoes = bones(needed);
        for (Bone shoe : shoes) {
            box(shoe, "iron_block", -0.3f, 0, 0, 0.18f, 0.7f, 0.18f);
            box(shoe, "iron_block", 0.3f, 0, 0, 0.18f, 0.7f, 0.18f);
            box(shoe, "iron_block", 0, -0.35f, 0, 0.78f, 0.18f, 0.18f);
        }
    }

    @Override
    protected int window() {
        return Math.round((needed + 2) * (stare + TELL + RUN + 16) * stage.speed()) + 100;
    }

    @Override
    protected String task() {
        return "Lead the night mare across her own fire";
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    private int lockAt() {
        return begins + stare;
    }

    @Override
    protected List<Hit> live(int t) {
        List<Hit> burning = new ArrayList<>();
        for (float[] track : tracks) {
            burning.add(new Hit.Lane(track[0], track[1], track[2], track[3], 0.45f, 0, 0.35f));
        }
        return burning;
    }

    /** Does a run from the mare through this spot cross a fire? */
    private boolean crosses(float toX, float toZ) {
        float[] end = through(toX, toZ);
        for (float[] track : tracks) {
            if (cross(hx, hz, end[0], end[1], track)) return true;
        }
        return false;
    }

    private float[] through(float x, float z) {
        float dx = x - hx;
        float dz = z - hz;
        float far = Math.max(0.1f, (float) Math.hypot(dx, dz));
        // Where that heading leaves the room
        float ux = dx / far;
        float uz = dz / far;
        float b = hx * ux + hz * uz;
        float c = hx * hx + hz * hz - RIM * RIM;
        float out = -b + (float) Math.sqrt(Math.max(0, b * b - c));
        return new float[]{hx + ux * out, hz + uz * out};
    }

    private static boolean cross(float ax, float az, float bx, float bz, float[] s) {
        float rx = bx - ax;
        float rz = bz - az;
        float qx = s[2] - s[0];
        float qz = s[3] - s[1];
        float d = rx * qz - rz * qx;
        if (Math.abs(d) < 1e-4f) return false;
        float t = ((s[0] - ax) * qz - (s[1] - az) * qx) / d;
        float u = ((s[0] - ax) * rz - (s[1] - az) * rx) / d;
        return t > 0.1f && t < 0.94f && u > 0.07f && u < 0.93f;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        if (begins < 0) begins = t;
        if (!locked && t == lockAt() && t + TELL + RUN + 2 < deadline()) {
            locked = true;
            Actor prey = fear().prey();
            float[] end = through(prey.pos.x, prey.pos.z);
            ex = end[0];
            ez = end[1];
            stumbles = crosses(prey.pos.x, prey.pos.z);
            threats.add(new Hit.Lane(hx, hz, ex, ez, width, 0, 3), t + TELL, RUN);
            f.sound("entity.horse.angry", hx, 3, hz, 4f, 0.5f);
        }
        if (!locked) return;
        if (t == lockAt() + TELL) f.sound("entity.horse.gallop", hx, 1, hz, 4f, 0.6f);
        if (t == lockAt() + TELL + RUN) {
            if (stumbles) {
                thrown++;
                fear().soothe(fear().prey());
                f.sound("block.anvil.place", ex, 1, ez, 4f, 1.4f);
                f.sound("entity.horse.death", ex, 2, ez, 3f, 1.3f);
                f.particle("CRIT", ex, 2, ez, 40, 1.2f);
            }
            tracks.add(new float[]{hx, hz, ex, ez});
            while (tracks.size() > KEPT) tracks.removeFirst();
            hx = ex;
            hz = ez;
            locked = false;
            begins = t + 14;
            bait.clear();
        }
    }

    @Override
    protected boolean done() {
        return thrown >= needed;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        fear().sootheAll();
    }

    @Override
    protected void blast(Frame f) {
        super.blast(f);
        fear().frightenAll(f);
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / 24f);
        float x = hx;
        float z = hz;
        boolean running = false;
        float yaw;
        if (locked) {
            float share = clamp01((t - lockAt() - TELL) / (float) RUN);
            x = lerp(hx, ex, share);
            z = lerp(hz, ez, share);
            yaw = (float) Math.atan2(ex - hx, ez - hz);
            running = share > 0 && share < 1;
        } else {
            Actor prey = fear().prey();
            yaw = (float) Math.atan2(prey.pos.x - hx, prey.pos.z - hz);
        }
        boolean paw = !locked && t % 24 < 10 && playing(t);
        float sunk = -5 * (1 - rise);
        float bob = running ? Math.abs(sin(t * 0.8f)) * 0.5f : 0;
        put(f, mare, x, sunk + bob, z).rotY(yaw).scale(big());
        put(f, mane, x, sunk + bob + sin(t * 0.5f) * 0.06f, z).rotY(yaw).scale(big());
        put(f, legs, x, sunk + bob * 0.4f, z).rotY(yaw).scale(big()).rotX(running ? sin(t * 1.6f) * 0.25f : 0);
        if (succeeded()) {
            f.bone(mare).rotZ(PI / 2);
            f.bone(mane).rotZ(PI / 2);
            f.bone(legs).rotZ(PI / 2);
        }
        if (paw && t % 4 == 0) f.particle("CAMPFIRE_COSY_SMOKE", x + sin(yaw) * 1.4f, 0.3f, z + cos(yaw) * 1.4f, 2, 0.3f);
        if (t % 3 == 0 && !succeeded()) f.particle("FLAME", x - sin(yaw) * 0.5f, 3.6f, z - cos(yaw) * 0.5f, 3, 0.4f);
        for (int i = 0; i < KEPT; i++) {
            if (i >= tracks.size() || succeeded()) {
                hide(f, fires[i]);
                continue;
            }
            float[] track = tracks.get(i);
            span(f, fires[i], track[0], track[1], track[2], track[3], t < stage.warn() ? -0.04f : 0.05f);
            if (t % 5 == i && t >= stage.warn()) {
                for (int k = 0; k <= 10; k++) {
                    f.particle("SMALL_FLAME", lerp(track[0], track[2], k / 10f), 0.2f,
                            lerp(track[1], track[3], k / 10f), 2, 0.12f);
                }
            }
        }
        if (locked && playing(t) && t < lockAt() + TELL && t % 3 == 0) {
            for (int k = 1; k <= 14; k++) {
                f.dust(stumbles ? 0xFFD040 : 0xFF2020, lerp(hx, ex, k / 14f), 0.4f, lerp(hz, ez, k / 14f), 1, 0, 1.6f);
            }
        }
        for (int i = 0; i < needed; i++) {
            float a = t * 0.04f + TAU * i / needed;
            Frame.State shoe = put(f, shoes[i], x + sin(a) * 1.5f, 5.0f + sunk, z + cos(a) * 1.5f).rotY(a);
            if (i < thrown) shoe.hide();
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (begins < 0 || locked) return Coach.NONE;
        float[] spot = bait.get(me.id);
        if (spot == null || !crosses(spot[0], spot[1])) {
            spot = null;
            float best = Float.MAX_VALUE;
            for (int i = 0; i < 24; i++) {
                for (float r = 1; r <= 7; r += 1.5f) {
                    float[] at = polar(TAU * i / 24, r);
                    float far = me.distanceXZ(at[0], at[1]);
                    if (far >= best || near(at[0], at[1]) || !crosses(at[0], at[1])) continue;
                    best = far;
                    spot = at;
                }
            }
            if (spot == null) return Coach.NONE;
            bait.put(me.id, spot);
        }
        return Coach.run(spot[0], spot[1], "Draw her across a fire");
    }

    private boolean near(float x, float z) {
        for (float[] track : tracks) {
            if (fromLine(x, z, track[0], track[1], track[2], track[3]) < 1.3f) return true;
        }
        return false;
    }
}
