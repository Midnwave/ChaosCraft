package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * The moon breaks apart overhead. First get out from under the falling pieces, then use them: the
 * burning core left behind flares, and only a fallen chunk between you and it keeps the light off.
 * It swings to another side before every flare.
 */
final class Shatterfall extends DodgeScript {
    private static final int CHUNKS = 5;
    private static final float RING = 5.6f, YARD = 9.5f, ORBIT = 14;

    private final Bone[] chunks = new Bone[CHUNKS];
    private final Bone[] marks = new Bone[CHUNKS];
    private final float[][] spot = new float[CHUNKS][2];
    private final float[][] sky = new float[CHUNKS][3];
    private Bone core, halo;
    private int flares, period;
    private float[] side;
    private final Vector3f eye = new Vector3f();
    private float[] hide = {0, 0};
    private int shardFrom = -100;
    private float shardX, shardZ;
    private Bone shard, shardMark;

    @Override
    protected void build() {
        flares = Math.round(stage.option("flares"));
        period = Math.max(56, Math.round(stage.option("flare-ticks") / stage.speed()));
        float turn = stage.random.nextFloat() * Lunar.TAU;
        for (int i = 0; i < CHUNKS; i++) {
            float a = turn + Lunar.TAU * i / CHUNKS;
            spot[i][0] = sin(a) * RING;
            spot[i][1] = cos(a) * RING;
            sky[i][0] = sin(a) * 2.2f;
            sky[i][1] = 14 + (i % 3) * 1.2f;
            sky[i][2] = cos(a) * 2.2f;
        }
        side = new float[flares];
        for (int i = 0; i < flares; i++) {
            // Each flare comes from a gap between chunks, so open ground always sees it
            int gap = (i * 2 + stage.random.nextInt(2)) % CHUNKS;
            side[i] = turn + Lunar.TAU * (gap + 0.5f) / CHUNKS;
        }
        float s = stage.size();
        for (int i = 0; i < CHUNKS; i++) {
            chunks[i] = bone();
            Lunar.orb(chunks[i], "calcite", 1.35f * s, 0, 1.3f * s, 0);
            Lunar.orb(chunks[i], "light_gray_concrete", 0.85f * s, 0.3f, 2.5f * s, -0.2f);
            Lunar.orb(chunks[i], "tuff", 0.7f * s, -0.6f, 0.6f, 0.5f);
            chunks[i].add(Lunar.box("calcite", 0, 0.9f * s, 0, 2.3f * s, 1.8f * s, 2.3f * s).rotY(i));
            marks[i] = bone();
            Lunar.floorRing(marks[i], "red_concrete", 2f * s, 18);
        }
        core = bone();
        Lunar.orb(core, "sea_lantern", 1.3f, 0, 0, 0);
        Lunar.orb(core, "light_blue_stained_glass", 1.9f, 0, 0, 0);
        halo = bone();
        for (int i = 0; i < 12; i++) {
            float a = Lunar.TAU * i / 12;
            halo.add(Lunar.box("blue_ice", sin(a) * 3f, cos(a) * 3f, 0, 0.3f, 1.3f, 0.3f).rotZ(-a));
        }
        shard = bone();
        Lunar.orb(shard, "tuff", 0.8f, 0, 0, 0);
        shard.add(Lunar.box("magma_block", 0, 0, 0, 0.9f, 0.9f, 0.9f).rotY(0.7).rotX(0.5));
        shardMark = bone();
        Lunar.floorRing(shardMark, "red_concrete", 1.5f * s, 14);
        rail(fence(0));
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone chunk : chunks) if (chunk == bone) return true;
        return false;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int lands(int i) {
        return stage.warn() + i * 7;
    }

    private int flare(int i) {
        return lands(CHUNKS - 1) + 50 + i * period;
    }

    @Override
    public int duration() {
        return flare(flares - 1) + 24;
    }

    /** The middle of the shadow a chunk throws, seen from a flare. */
    private float[] shadow(int chunk, int flare) {
        float dx = spot[chunk][0] - sin(side[flare]) * ORBIT, dz = spot[chunk][1] - cos(side[flare]) * ORBIT;
        float length = (float) Math.hypot(dx, dz);
        float behind = 1.8f * stage.size();
        return new float[]{spot[chunk][0] + dx / length * behind, spot[chunk][1] + dz / length * behind};
    }

    private int next(int t) {
        for (int i = 0; i < flares; i++) {
            if (t <= flare(i)) return i;
        }
        return flares - 1;
    }

    @Override
    protected void frame(int t, Frame f) {
        int now = next(t);
        float rise = smooth(t / 20f);
        for (int i = 0; i < CHUNKS; i++) {
            float fall = clamp01((t - lands(i) + 16) / 16f);
            float x = lerp(sky[i][0], spot[i][0], fall), z = lerp(sky[i][2], spot[i][1], fall);
            float y = lerp(sky[i][1], 0, fall * fall);
            f.bone(chunks[i]).at(x, y, z).rotY((1 - fall) * (t * 0.05 + i)).scale(rise);
            Frame.State mark = f.bone(marks[i]);
            if (t < lands(i) && t >= lands(i) - stage.warn()) {
                mark.at(spot[i][0], 0, spot[i][1]).rotY(t * 0.1);
                if (t % 5 == 0) f.dust(Lunar.BLOOD, spot[i][0], 0.2f, spot[i][1], 10, 1.2f, 1.4f);
            } else {
                mark.hide();
            }
            if (t == lands(i)) {
                Lunar.impact(f, spot[i][0], spot[i][1], 3f);
                f.hit(new Hit.Circle(spot[i][0], spot[i][1], 2f * stage.size(), 0, 3.5f));
            }
        }
        float breaking = clamp01((t - lands(0) + 16) / 16f);
        float from = now == 0 ? side[0] : side[now - 1];
        float swing = smooth((t - (now == 0 ? 0 : flare(now - 1) + 4)) / 16f);
        float a = from + wrap(side[now] - from) * swing;
        float height = lerp(14.5f, 5f, smooth((t - lands(CHUNKS - 1)) / 24f));
        float out = smooth((t - lands(CHUNKS - 1)) / 24f) * ORBIT;
        float cx = sin(a) * out, cz = cos(a) * out;
        float charge = smooth((t - flare(now) + 30) / 30f);
        f.bone(core).at(cx, height, cz).rotY(t * 0.07).scale((breaking > 0 ? 1 : 1.6f) * rise * (1 + charge * 0.5f));
        Frame.State ring = f.bone(halo).at(cx, height, cz).rotY(Lunar.heading(-cx, -cz)).rotZ(t * 0.04);
        ring.scale(1.1f - charge * 0.4f);
        eye.set(sin(side[now]) * ORBIT, 5, cos(side[now]) * ORBIT);

        boolean charging = t >= flare(now) - 30 && t < flare(now);
        if (charging && t % 2 == 0) {
            for (int i = 1; i <= 9; i++) {
                float u = i / 10f;
                f.dust(0xFFFFFF, lerp(cx, stage.target.pos.x, u), lerp(height, 0.3f, u), lerp(cz, stage.target.pos.z, u),
                        1, 0.05f, 0.6f + charge * 1.4f);
            }
        }
        if (t == flare(now) - 34) {
            f.notice("The core is flaring: get behind a fallen chunk", Lunar.FROST);
            f.sound("block.beacon.activate", cx, height, cz, 3f, 0.6f);
        }
        if (t == flare(now) - 14) f.sound("block.beacon.power_select", cx, height, cz, 3f, 1.6f);
        if (t == flare(now)) {
            f.hit(new Hit.Gaze(new Vector3f(eye), 0, 0, YARD + 3));
            f.sound("entity.warden.sonic_boom", 0, 2, 0, 3f, 1.2f);
            for (int i = 0; i < 20; i++) {
                float b = stage.random.nextFloat() * Lunar.TAU, r = stage.random.nextFloat() * YARD;
                f.particle("END_ROD", sin(b) * r, 1, cos(b) * r, 8, 0.6f);
            }
        }
        if (t == 2) f.sound("entity.lightning_bolt.thunder", 0, 14, 0, 3f, 0.5f);
        if (t == stage.warn() - 14) f.sound("block.deepslate.break", 0, 14, 0, 4f, 0.5f);
        shards(t, f);
    }

    /** Splinters rain on wherever you linger just after a flare. */
    private void shards(int t, Frame f) {
        for (int i = 0; i < flares - 1; i++) {
            if (t == flare(i) + 4) {
                shardFrom = t;
                shardX = stage.target.pos.x;
                shardZ = stage.target.pos.z;
                f.sound("entity.arrow.shoot", shardX, 6, shardZ, 3f, 0.4f);
            }
        }
        int since = t - shardFrom;
        Frame.State rock = f.bone(shard), mark = f.bone(shardMark);
        if (since < 0 || since > 26) {
            rock.hide();
            mark.hide();
            return;
        }
        float fall = clamp01(since / 22f);
        rock.at(shardX, 12 * (1 - fall * fall), shardZ).rotX(t * 0.3).rotZ(t * 0.2);
        mark.at(shardX, 0, shardZ);
        if (since == 22) {
            f.hit(new Hit.Circle(shardX, shardZ, 1.5f * stage.size(), 0, 3));
            Lunar.impact(f, shardX, shardZ, 2f);
        }
    }

    @Override
    public int immunityTicks() {
        return 10;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int now = next(t);
        if (t < lands(CHUNKS - 1) + 4) {
            // Stay in the middle while the pieces come down round the outside
            return me.distanceXZ(0, 0) > 1.2f ? Coach.run(0, 0, "Get clear of the falling pieces")
                    : new Coach(null, null, false, false, false, "Watch where they fall");
        }
        float best = Float.MAX_VALUE;
        if (t <= flare(now) && (now == 0 || t > flare(now - 1) + 1)) {
            for (int i = 0; i < CHUNKS; i++) {
                float[] s = shadow(i, now);
                float d = me.distanceXZ(s[0], s[1]);
                if (d < best && Math.hypot(s[0], s[1]) < YARD - 0.6f) {
                    best = d;
                    hide = s;
                }
            }
        }
        // Step aside until the splinter has landed, then carry on
        float clear = 1.5f * stage.size() + 0.9f;
        if (shardFrom >= 0 && t - shardFrom < 24 && (me.distanceXZ(shardX, shardZ) < clear
                || Math.hypot(hide[0] - shardX, hide[1] - shardZ) < clear)) {
            float a = me.distanceXZ(shardX, shardZ) < 0.2f ? Lunar.heading(-shardX, -shardZ)
                    : Lunar.heading(me.pos.x - shardX, me.pos.z - shardZ);
            return Coach.run(shardX + sin(a) * (clear + 0.3f), shardZ + cos(a) * (clear + 0.3f), "Splinter!");
        }
        return Coach.run(hide[0], hide[1], "Hide behind a chunk from the core");
    }
}
